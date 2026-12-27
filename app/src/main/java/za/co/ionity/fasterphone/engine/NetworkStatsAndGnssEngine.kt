package za.co.ionity.fasterphone.engine

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import za.co.ionity.fasterphone.data.AppUsageUsageItem
import za.co.ionity.fasterphone.data.NetworkStatsSnapshot
import java.util.concurrent.TimeUnit

class NetworkStatsAndGnssEngine(private val context: Context) {

    private var lastSampleTimeMs: Long = System.currentTimeMillis()
    private var lastTotalRx: Long = safeTotalRx()
    private var lastTotalTx: Long = safeTotalTx()
    private val sessionStartRx: Long = lastTotalRx
    private val sessionStartTx: Long = lastTotalTx

    private val rxHistory = ArrayDeque<Float>(30)
    private val txHistory = ArrayDeque<Float>(30)

    private var cachedCloudflareMs: Long = -1L
    private var cachedGoogleMs: Long = -1L
    private var cachedGoogleDohMs: Long = -1L
    private var cachedAdGuardMs: Long = -1L

    private fun safeTotalRx(): Long = TrafficStats.getTotalRxBytes().let { if (it < 0) 0L else it }
    private fun safeTotalTx(): Long = TrafficStats.getTotalTxBytes().let { if (it < 0) 0L else it }
    private fun safeMobileRx(): Long = TrafficStats.getMobileRxBytes().let { if (it < 0) 0L else it }
    private fun safeMobileTx(): Long = TrafficStats.getMobileTxBytes().let { if (it < 0) 0L else it }

    fun sampleSnapshot(): NetworkStatsSnapshot {
        val now = System.currentTimeMillis()
        val elapsedMs = (now - lastSampleTimeMs).coerceAtLeast(250L)
        val curRx = safeTotalRx()
        val curTx = safeTotalTx()

        val rxPerSec = ((curRx - lastTotalRx).coerceAtLeast(0L) * 1000L) / elapsedMs
        val txPerSec = ((curTx - lastTotalTx).coerceAtLeast(0L) * 1000L) / elapsedMs

        lastSampleTimeMs = now
        lastTotalRx = curRx
        lastTotalTx = curTx

        if (rxHistory.size >= 24) rxHistory.removeFirst()
        if (txHistory.size >= 24) txHistory.removeFirst()
        rxHistory.addLast(rxPerSec / 1024f)
        txHistory.addLast(txPerSec / 1024f)

        val mobRx = safeMobileRx()
        val mobTx = safeMobileTx()
        val wifiRx = (curRx - mobRx).coerceAtLeast(0L)
        val wifiTx = (curTx - mobTx).coerceAtLeast(0L)

        val (transport, downKbps, upKbps) = readActiveTransport()
        val (locOn, gnssOn) = readGnssStatus()
        val sockets = countActiveSockets()

        return NetworkStatsSnapshot(
            rxBytesPerSec = rxPerSec,
            txBytesPerSec = txPerSec,
            sessionRxBytes = (curRx - sessionStartRx).coerceAtLeast(0L),
            sessionTxBytes = (curTx - sessionStartTx).coerceAtLeast(0L),
            totalMobileRxBytes = mobRx,
            totalMobileTxBytes = mobTx,
            totalWifiRxBytes = wifiRx,
            totalWifiTxBytes = wifiTx,
            transportLabel = transport,
            linkDownKbps = downKbps,
            linkUpKbps = upKbps,
            dnsCloudflareMs = cachedCloudflareMs,
            dnsGoogleMs = cachedGoogleMs,
            dnsGoogleDohMs = cachedGoogleDohMs,
            dnsAdGuardMs = cachedAdGuardMs,
            activeSocketsCount = sockets,
            isLocationEnabled = locOn,
            isGnssProviderEnabled = gnssOn,
            historyRxKb = rxHistory.toList(),
            historyTxKb = txHistory.toList()
        )
    }

    suspend fun refreshDnsLatencies(): Pair<Long, Long> {
        val cf = DnsAndTelemetryEngine.measureDnsLatencyMs("1.1.1.1")
        val gg = DnsAndTelemetryEngine.measureDnsLatencyMs("8.8.8.8")
        val ggDoh = DnsAndTelemetryEngine.measureDohLatencyMs("https://dns.google/dns-query")
        val ag = DnsAndTelemetryEngine.measureDnsLatencyMs("94.140.14.14")
        cachedCloudflareMs = cf
        cachedGoogleMs = gg
        cachedGoogleDohMs = ggDoh
        cachedAdGuardMs = ag
        return cf to gg
    }

    private fun countActiveSockets(): Int {
        var count = 0
        listOf("/proc/net/tcp", "/proc/net/tcp6", "/proc/net/udp").forEach { path ->
            runCatching {
                val f = java.io.File(path)
                if (f.canRead()) {
                    count += (f.readLines().size - 1).coerceAtLeast(0)
                }
            }
        }
        return count
    }

    private fun readActiveTransport(): Triple<String, Int, Int> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return Triple("Offline", 0, 0)
        val network = cm.activeNetwork ?: return Triple("Offline", 0, 0)
        val caps = cm.getNetworkCapabilities(network) ?: return Triple("Offline", 0, 0)
        val label = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi + Ionity Shield"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular + Ionity Shield"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "Ionity Shield VPN"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
        return Triple(label, caps.linkDownstreamBandwidthKbps, caps.linkUpstreamBandwidthKbps)
    }

    private fun readGnssStatus(): Pair<Boolean, Boolean> {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false to false
        val locEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
        val gpsEnabled = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        return locEnabled to gpsEnabled
    }

    /**
     * Reads per-app Wi-Fi data usage over the past 7 days via NetworkStatsManager
     * (requires PACKAGE_USAGE_STATS on Android 6–16).
     */
    suspend fun queryTopNetworkApps(): List<AppUsageUsageItem> = withContext(Dispatchers.IO) {
        val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
            ?: return@withContext emptyList()
        val pm = context.packageManager
        val end = System.currentTimeMillis()
        val start = end - TimeUnit.DAYS.toMillis(7)

        val uidTotals = HashMap<Int, Pair<Long, Long>>()
        runCatching {
            @Suppress("DEPRECATION")
            val stats = nsm.querySummary(ConnectivityManager.TYPE_WIFI, "", start, end)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val prev = uidTotals[bucket.uid] ?: (0L to 0L)
                uidTotals[bucket.uid] = (prev.first + bucket.rxBytes) to (prev.second + bucket.txBytes)
            }
            stats.close()
        }

        uidTotals.entries
            .filter { it.value.first + it.value.second > 0L && it.key >= 10000 }
            .mapNotNull { (uid, pair) ->
                val pkgs = pm.getPackagesForUid(uid) ?: return@mapNotNull null
                val pkg = pkgs.firstOrNull() ?: return@mapNotNull null
                val appName = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)
                AppUsageUsageItem(pkg, appName, pair.first, pair.second)
            }
            .sortedByDescending { it.totalBytes }
            .take(15)
    }
}
