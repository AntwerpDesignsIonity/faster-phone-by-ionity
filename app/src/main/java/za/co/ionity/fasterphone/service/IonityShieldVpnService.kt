package za.co.ionity.fasterphone.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import za.co.ionity.fasterphone.FasterPhoneApp
import za.co.ionity.fasterphone.R
import za.co.ionity.fasterphone.data.DnsPreset
import za.co.ionity.fasterphone.data.PreferencesRepository
import za.co.ionity.fasterphone.data.ShieldLiveState
import za.co.ionity.fasterphone.engine.DnsAndTelemetryEngine
import za.co.ionity.fasterphone.engine.DnsResponseCache
import za.co.ionity.fasterphone.engine.EncryptedTelemetryVault
import za.co.ionity.fasterphone.ui.MainActivity
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicLong

/**
 * Local On-Device VPN Service powering:
 * 1. Google (8.8.8.8) & Cloudflare (1.1.1.1 / 1.1.1.2) DNS routing + DNS Flush
 * 2. Real-time DNS Telemetry & Tracker Sinkhole (NXDOMAIN response)
 * 3. Total Network Blackout Mode (drops 0.0.0.0/0 & ::/0 traffic) + GNSS/SUPL Blocking
 */
class IonityShieldVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var packetLoopJob: Job? = null

    private val blockedCounter = AtomicLong(0L)
    private val allowedCounter = AtomicLong(0L)
    private val recentBlocked = ArrayDeque<String>(20)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                teardownVpn()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_FLUSH_RELOAD -> {
                DnsResponseCache.flushAll()
                startForegroundShield()
                setupOrReloadTunnel()
            }
            ACTION_START, null -> {
                startForegroundShield()
                setupOrReloadTunnel()
            }
        }
        return START_STICKY
    }

    private fun startForegroundShield() {
        val repo = PreferencesRepository(this)
        val dns = repo.selectedDns.value
        val blackout = repo.networkBlackoutEnabled.value
        val gnss = repo.gnssShieldEnabled.value
        val title = when {
            blackout -> "Ionity Total Network Blackout Active"
            gnss -> "Ionity DNS + Telemetry + GNSS Shield"
            else -> "Ionity Shield · ${dns.primaryIp}"
        }
        val text = if (blackout) {
            "All non-exempt network & GNSS assist traffic blocked locally."
        } else {
            "Fast DNS (${dns.primaryIp}) + cache + telemetry blocker active · 100% on-device"
        }

        val launchIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, IonityShieldVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, FasterPhoneApp.CHANNEL_SHIELD)
            .setSmallIcon(R.drawable.ic_stat_ionity_shield)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(launchIntent)
            .addAction(0, "Disable Shield", stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun setupOrReloadTunnel() {
        teardownVpn()

        val repo = PreferencesRepository(this)
        val dnsPreset = repo.selectedDns.value
        val blackoutMode = repo.networkBlackoutEnabled.value
        val gnssShield = repo.gnssShieldEnabled.value
        val blockAllTelemetry = repo.blockAllTelemetry.value
        val activeBlocklist = DnsAndTelemetryEngine.buildActiveBlocklist(
            blockAllTelemetry = blockAllTelemetry,
            enabledCategories = repo.enabledTelemetryCategories.value,
            gnssShieldEnabled = gnssShield,
            customDomains = repo.customBlockedDomains.value
        )
        val blockedApps = repo.networkBlockedPackages.value

        val builder = Builder()
            .setSession("Faster Phone by Ionity")
            .setMtu(1500)
            .addAddress(TUN_CLIENT_IP, 32)
            .addDnsServer(TUN_DNS_IP)

        if (blackoutMode) {
            // Total Network Lockdown: blackhole all IPv4 & IPv6 traffic locally
            builder.addRoute("0.0.0.0", 0)
            runCatching {
                builder.addAddress("fd86:10::2", 128)
                builder.addRoute("::", 0)
            }
        } else if (blockedApps.isNotEmpty()) {
            // Per-app firewall mode: blackhole blocked apps + intercept DNS for them
            builder.addRoute("0.0.0.0", 0)
            blockedApps.forEach { pkg ->
                runCatching { builder.addAllowedApplication(pkg) }
            }
        } else {
            // Zero-overhead DNS-only route: intercepts DNS packets while keeping full native throughput
            builder.addRoute(TUN_DNS_IP, 32)
            runCatching { builder.addDisallowedApplication(packageName) }
        }

        val tun = runCatching { builder.establish() }.getOrNull()
        if (tun == null) {
            updateLiveState(isActive = false, repo = repo)
            stopSelf()
            return
        }

        vpnInterface = tun
        updateLiveState(isActive = true, repo = repo)

        packetLoopJob = scope.launch {
            runPacketLoop(
                tun = tun,
                dnsPreset = dnsPreset,
                blackoutMode = blackoutMode || blockedApps.isNotEmpty(),
                dropAllNonDns = blackoutMode || blockedApps.isNotEmpty(),
                blocklist = activeBlocklist,
                repo = repo
            )
        }
    }

    private fun runPacketLoop(
        tun: ParcelFileDescriptor,
        dnsPreset: DnsPreset,
        blackoutMode: Boolean,
        dropAllNonDns: Boolean,
        blocklist: Set<String>,
        repo: PreferencesRepository
    ) {
        val input = FileInputStream(tun.fileDescriptor)
        val output = FileOutputStream(tun.fileDescriptor)
        val packetBuf = ByteArray(32767)

        while (scope.isActive && vpnInterface != null) {
            val length = runCatching { input.read(packetBuf) }.getOrDefault(-1)
            if (length <= 0) {
                if (length < 0) break
                continue
            }

            if (blackoutMode && repo.networkBlackoutEnabled.value) {
                blockedCounter.incrementAndGet()
                updateLiveState(isActive = true, repo = repo)
                continue
            }

            // Parse IPv4 UDP DNS query (IP version 4, protocol 17 = UDP, dst port 53)
            val version = (packetBuf[0].toInt() ushr 4) and 0x0F
            if (version != 4 || length < 28) {
                if (dropAllNonDns) blockedCounter.incrementAndGet()
                continue
            }
            val ihl = (packetBuf[0].toInt() and 0x0F) * 4
            if (length < ihl + 8) continue
            val protocol = packetBuf[9].toInt() and 0xFF
            if (protocol != 17) {
                if (dropAllNonDns) blockedCounter.incrementAndGet()
                continue
            }

            val dstPort = ((packetBuf[ihl + 2].toInt() and 0xFF) shl 8) or (packetBuf[ihl + 3].toInt() and 0xFF)
            if (dstPort != 53) {
                if (dropAllNonDns) blockedCounter.incrementAndGet()
                continue
            }

            val udpPayloadOffset = ihl + 8
            val dnsLen = length - udpPayloadOffset
            if (dnsLen < 12) continue

            val dnsQuery = packetBuf.copyOfRange(udpPayloadOffset, length)
            val domain = DnsAndTelemetryEngine.extractDnsQueryDomain(dnsQuery).orEmpty()

            val dnsResponse: ByteArray? = if (dropAllNonDns && repo.networkBlockedPackages.value.isNotEmpty()) {
                blockedCounter.incrementAndGet()
                if (domain.isNotEmpty()) {
                    EncryptedTelemetryVault.recordBlackholedEvent(this@IonityShieldVpnService, domain, "PER_APP_FIREWALL")
                }
                DnsAndTelemetryEngine.buildNxDomainResponse(dnsQuery)
            } else if (domain.isNotEmpty() && DnsAndTelemetryEngine.isDomainBlocked(domain, blocklist)) {
                blockedCounter.incrementAndGet()
                val matchedCat = DnsAndTelemetryEngine.matchCategoryForDomain(domain)
                EncryptedTelemetryVault.recordBlackholedEvent(this@IonityShieldVpnService, domain, matchedCat)
                synchronized(recentBlocked) {
                    if (recentBlocked.size >= 16) recentBlocked.removeFirst()
                    recentBlocked.addLast(domain)
                }
                DnsAndTelemetryEngine.buildNxDomainResponse(dnsQuery)
            } else {
                allowedCounter.incrementAndGet()
                val qType = DnsResponseCache.extractDnsQueryType(dnsQuery)
                val cacheKey = DnsResponseCache.buildKey(domain, qType)
                val cached = if (domain.isNotEmpty()) {
                    DnsResponseCache.lookup(cacheKey, dnsQuery[0], dnsQuery[1])
                } else null
                cached ?: forwardDnsUpstream(dnsQuery, dnsPreset, repo.dohEnabled.value)?.also { fresh ->
                    if (domain.isNotEmpty()) DnsResponseCache.put(cacheKey, fresh)
                }
            }

            if (dnsResponse != null) {
                val replyPacket = buildIpv4UdpReply(
                    requestPacket = packetBuf,
                    ihl = ihl,
                    payload = dnsResponse
                )
                runCatching { output.write(replyPacket) }
            }

            updateLiveState(isActive = true, repo = repo)
        }
    }

    private fun forwardDnsUpstream(query: ByteArray, preset: DnsPreset, dohEnabled: Boolean): ByteArray? {
        // 1. Prefer encrypted DoH (port 443) when enabled — bypasses carrier UDP/53 blocks (fixes Google DNS 8.8.8.8!)
        if (dohEnabled) {
            DnsAndTelemetryEngine.forwardDnsOverHttps(query, preset.dohUrl)?.let { return it }
            // Automatic failover to Cloudflare DoH if Google DoH or primary DoH times out
            if (preset.dohUrl != DnsPreset.CLOUDFLARE_SPEED.dohUrl) {
                DnsAndTelemetryEngine.forwardDnsOverHttps(query, DnsPreset.CLOUDFLARE_SPEED.dohUrl)?.let { return it }
            }
        }
        // 2. UDP/53 fallback over protected socket
        val servers = listOf(preset.primaryIp, preset.secondaryIp, "1.1.1.1")
        for (serverIp in servers) {
            val result = runCatching {
                DatagramSocket().use { socket ->
                    protect(socket)
                    socket.soTimeout = 1600
                    val addr = InetAddress.getByName(serverIp)
                    socket.send(DatagramPacket(query, query.size, addr, 53))
                    val respBuf = ByteArray(1500)
                    val respPacket = DatagramPacket(respBuf, respBuf.size)
                    socket.receive(respPacket)
                    respBuf.copyOf(respPacket.length)
                }
            }.getOrNull()
            if (result != null) return result
        }
        return null
    }

    private fun buildIpv4UdpReply(requestPacket: ByteArray, ihl: Int, payload: ByteArray): ByteArray {
        val totalLen = 20 + 8 + payload.size
        val out = ByteArray(totalLen)

        out[0] = 0x45.toByte()
        out[1] = 0
        out[2] = ((totalLen ushr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[4] = requestPacket[4]
        out[5] = requestPacket[5]
        out[6] = 0x40.toByte()
        out[7] = 0
        out[8] = 64
        out[9] = 17
        System.arraycopy(requestPacket, 16, out, 12, 4)
        System.arraycopy(requestPacket, 12, out, 16, 4)

        val ipChecksum = computeChecksum(out, 0, 20)
        out[10] = ((ipChecksum ushr 8) and 0xFF).toByte()
        out[11] = (ipChecksum and 0xFF).toByte()

        val udpLen = 8 + payload.size
        out[20] = requestPacket[ihl + 2]
        out[21] = requestPacket[ihl + 3]
        out[22] = requestPacket[ihl]
        out[23] = requestPacket[ihl + 1]
        out[24] = ((udpLen ushr 8) and 0xFF).toByte()
        out[25] = (udpLen and 0xFF).toByte()
        out[26] = 0
        out[27] = 0

        System.arraycopy(payload, 0, out, 28, payload.size)
        return out
    }

    private fun computeChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        while (i < offset + length - 1) {
            val word = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        if ((length and 1) == 1) {
            sum += (data[offset + length - 1].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun teardownVpn() {
        packetLoopJob?.cancel()
        packetLoopJob = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        val repo = PreferencesRepository(this)
        updateLiveState(isActive = false, repo = repo)
    }

    private fun updateLiveState(isActive: Boolean, repo: PreferencesRepository) {
        val recent = synchronized(recentBlocked) { recentBlocked.toList().reversed() }
        val (entries, hits, _) = DnsResponseCache.stats()
        _liveState.value = ShieldLiveState(
            isVpnActive = isActive,
            activeDns = repo.selectedDns.value,
            dohEnabled = repo.dohEnabled.value,
            activeProtocol = repo.vpnProtocol.value,
            connectedRelayLabel = repo.selectedRelayLabel.value,
            blockAllTelemetry = repo.blockAllTelemetry.value,
            isNetworkBlackout = repo.networkBlackoutEnabled.value,
            isGnssShieldEnabled = repo.gnssShieldEnabled.value,
            blockedQueriesCount = blockedCounter.get(),
            allowedQueriesCount = allowedCounter.get(),
            dnsCacheHits = hits,
            dnsCacheEntries = entries,
            blockedAppsCount = repo.networkBlockedPackages.value.size,
            recentBlockedDomains = recent
        )
    }

    override fun onDestroy() {
        teardownVpn()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "za.co.ionity.fasterphone.action.START_SHIELD"
        const val ACTION_STOP = "za.co.ionity.fasterphone.action.STOP_SHIELD"
        const val ACTION_FLUSH_RELOAD = "za.co.ionity.fasterphone.action.FLUSH_RELOAD"

        private const val NOTIFICATION_ID = 9861
        private const val TUN_CLIENT_IP = "10.86.0.2"
        private const val TUN_DNS_IP = "10.86.0.1"

        private val _liveState = MutableStateFlow(ShieldLiveState())
        val liveState: StateFlow<ShieldLiveState> = _liveState.asStateFlow()

        fun startOrReload(context: Context, flush: Boolean = false) {
            val intent = Intent(context, IonityShieldVpnService::class.java).apply {
                action = if (flush) ACTION_FLUSH_RELOAD else ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, IonityShieldVpnService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
