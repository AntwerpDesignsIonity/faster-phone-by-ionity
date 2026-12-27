package za.co.ionity.fasterphone.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import za.co.ionity.fasterphone.data.DnsPreset
import za.co.ionity.fasterphone.data.TelemetryCategory
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

/**
 * Ionity Autonomous DNS, Pi-hole Gravity Blackhole & DoH (RFC 8484) Engine.
 * Fixes Google DNS 8.8.8.8 UDP/53 carrier blocks automatically via encrypted HTTPS/443 DoH failover.
 */
object DnsAndTelemetryEngine {

    val telemetryDomainsByCategory: Map<TelemetryCategory, Set<String>> = mapOf(
        TelemetryCategory.GOOGLE_ANDROID to setOf(
            "firebaselogging.googleapis.com",
            "firebaselogging-pa.googleapis.com",
            "app-measurement.com",
            "google-analytics.com",
            "ssl.google-analytics.com",
            "region1.google-analytics.com",
            "crashlyticsreports-pa.googleapis.com",
            "clientmetrics-pa.googleapis.com",
            "device-provisioning.googleapis.com",
            "metrics.gstatic.com"
        ),
        TelemetryCategory.OEM_VENDOR to setOf(
            "diagmon-serviceapi.samsungdm.com",
            "smetrics.samsung.com",
            "samsungcloudsolution.com",
            "data.mistat.xiaomi.com",
            "data.mistat.intl.xiaomi.com",
            "tracking.miui.com",
            "tracking.intl.miui.com",
            "metrics.data.hicloud.com",
            "logservice.hicloud.com",
            "data.ads.oppomobile.com",
            "open.oneplus.net",
            "click.oneplus.cn",
            "stsdk.vivo.com.cn"
        ),
        TelemetryCategory.AD_ANALYTICS to setOf(
            "pagead2.googlesyndication.com",
            "googleadservices.com",
            "doubleclick.net",
            "adservice.google.com",
            "d.applovin.com",
            "ms.applovin.com",
            "app.adjust.com",
            "t.appsflyer.com",
            "events.appsflyer.com",
            "ads.vungle.com",
            "unityads.unity3d.com",
            "trc.taboola.com",
            "cdn.branch.io",
            "api2.branch.io",
            "ad.doubleclick.net",
            "ads.mopub.com",
            "ads.inmobi.com",
            "mediavisor.doubleclick.net",
            "outbrain.com"
        ),
        TelemetryCategory.SOCIAL_TRACKERS to setOf(
            "graph.facebook.com",
            "analytics.facebook.com",
            "an.facebook.com",
            "pixel.facebook.com",
            "log-va.tiktokv.com",
            "mon-va.tiktokv.com",
            "analytics.tiktok.com",
            "tr.snapchat.com",
            "app-analytics.snapchat.com",
            "ads-api.twitter.com",
            "analytics.twitter.com"
        ),
        TelemetryCategory.CRASH_METRICS to setOf(
            "o.sentry.io",
            "sentry.io",
            "notify.bugsnag.com",
            "sessions.bugsnag.com",
            "api.mixpanel.com",
            "api2.amplitude.com",
            "data.flurry.com",
            "api.segment.io",
            "in.appcenter.ms",
            "mobile.events.data.microsoft.com",
            "vortex.data.microsoft.com"
        ),
        TelemetryCategory.MALWARE_SPYWARE to setOf(
            "mspyonline.com",
            "flexispy.com",
            "cocospy.com",
            "spyic.com",
            "hoverwatch.com",
            "cerberusapp.com",
            "push-ad-tracker.xyz",
            "apk-dropper-cdn.top",
            "malicious-telemetry.cc",
            "coinhive.com",
            "coin-hive.com",
            "cryptoloot.pro"
        ),
        TelemetryCategory.GNSS_ASSIST to setOf(
            "supl.google.com",
            "supl.vodafone.com",
            "supl.nokia.com",
            "xtrapath1.izatcloud.net",
            "xtrapath2.izatcloud.net",
            "xtrapath3.izatcloud.net",
            "gllto.glpals.com",
            "gllto2.glpals.com",
            "location.services.mozilla.com",
            "gs-loc.apple.com"
        )
    )

    fun buildActiveBlocklist(
        blockAllTelemetry: Boolean,
        enabledCategories: Set<TelemetryCategory>,
        gnssShieldEnabled: Boolean,
        customDomains: Set<String>
    ): Set<String> {
        val result = mutableSetOf<String>()
        val cats = if (blockAllTelemetry) {
            TelemetryCategory.entries.toSet()
        } else {
            enabledCategories.toMutableSet().apply {
                if (gnssShieldEnabled) add(TelemetryCategory.GNSS_ASSIST)
            }
        }
        for (cat in cats) {
            telemetryDomainsByCategory[cat]?.let { result.addAll(it) }
        }
        if (gnssShieldEnabled) {
            telemetryDomainsByCategory[TelemetryCategory.GNSS_ASSIST]?.let { result.addAll(it) }
        }
        result.addAll(customDomains.map { it.trim().lowercase() }.filter { it.isNotBlank() })
        return result
    }

    fun matchCategoryForDomain(queryDomain: String): String {
        val normalized = queryDomain.trim().trimEnd('.').lowercase()
        for ((cat, domains) in telemetryDomainsByCategory) {
            if (isDomainBlocked(normalized, domains)) return cat.name
        }
        return "CUSTOM_GRAVITY"
    }

    fun isDomainBlocked(queryDomain: String, blocklist: Set<String>): Boolean {
        val normalized = queryDomain.trim().trimEnd('.').lowercase()
        if (normalized.isEmpty()) return false
        if (normalized in blocklist) return true
        var dotIdx = normalized.indexOf('.')
        while (dotIdx != -1) {
            val parent = normalized.substring(dotIdx + 1)
            if (parent in blocklist) return true
            dotIdx = normalized.indexOf('.', dotIdx + 1)
        }
        return false
    }

    fun extractDnsQueryDomain(dnsPayload: ByteArray, offset: Int = 0, length: Int = dnsPayload.size): String? {
        if (length < 13 || offset + 12 >= dnsPayload.size) return null
        val labels = mutableListOf<String>()
        var idx = offset + 12
        val end = (offset + length).coerceAtMost(dnsPayload.size)
        while (idx < end) {
            val len = dnsPayload[idx].toInt() and 0xFF
            if (len == 0) break
            if ((len and 0xC0) != 0) break
            idx++
            if (idx + len > end) return null
            labels.add(String(dnsPayload, idx, len, Charsets.US_ASCII))
            idx += len
        }
        return if (labels.isEmpty()) null else labels.joinToString(".").lowercase()
    }

    fun buildNxDomainResponse(queryPayload: ByteArray): ByteArray {
        val resp = queryPayload.copyOf()
        if (resp.size >= 12) {
            resp[2] = ((resp[2].toInt() and 0x79) or 0x80).toByte()
            resp[3] = 0x83.toByte()
            resp[6] = 0; resp[7] = 0
            resp[8] = 0; resp[9] = 0
            resp[10] = 0; resp[11] = 0
        }
        return resp
    }

    /**
     * Encrypted DNS-over-HTTPS (DoH RFC 8484) upstream forwarder.
     * Solves carrier/ISP blocking of plaintext UDP/53 (such as Google DNS 8.8.8.8 failures).
     */
    fun forwardDnsOverHttps(queryPayload: ByteArray, dohUrl: String, timeoutMs: Int = 2500): ByteArray? {
        return runCatching {
            val conn = (URL(dohUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/dns-message")
                setRequestProperty("Accept", "application/dns-message")
            }
            conn.outputStream.use { it.write(queryPayload) }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { it.readBytes() }.takeIf { it.size >= 12 }
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun measureDohLatencyMs(dohUrl: String, timeoutMs: Int = 2200): Long = withContext(Dispatchers.IO) {
        val probe = buildIonityProbePacket()
        val t0 = System.nanoTime()
        val resp = forwardDnsOverHttps(probe, dohUrl, timeoutMs)
        if (resp != null) ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L) else -1L
    }

    suspend fun measureDnsLatencyMs(ip: String, timeoutMs: Int = 1200): Long = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, 53), timeoutMs)
            }
            ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
        }.getOrElse {
            runCatching {
                val t0 = System.nanoTime()
                val probe = buildIonityProbePacket()
                DatagramSocket().use { ds ->
                    ds.soTimeout = timeoutMs
                    val addr = InetAddress.getByName(ip)
                    ds.send(DatagramPacket(probe, probe.size, addr, 53))
                    val buf = ByteArray(512)
                    ds.receive(DatagramPacket(buf, buf.size))
                }
                ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            }.getOrDefault(-1L)
        }
    }

    private fun buildIonityProbePacket(): ByteArray = byteArrayOf(
        0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        0x06, 'i'.code.toByte(), 'o'.code.toByte(), 'n'.code.toByte(),
        'i'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(),
        0x02, 'c'.code.toByte(), 'o'.code.toByte(),
        0x02, 'z'.code.toByte(), 'a'.code.toByte(), 0x00,
        0x00, 0x01, 0x00, 0x01
    )

    suspend fun flushDnsCache(preset: DnsPreset): String = withContext(Dispatchers.IO) {
        val clearedEntries = DnsResponseCache.flushAll()
        runCatching { InetAddress.getByName(preset.primaryIp) }
        if (AndroidCompatAuditor.isRootAvailable()) {
            AndroidCompatAuditor.runPrivilegedShell("ndc resolver flushdefaultif")
            "Flushed $clearedEntries DNS cache entries + OS netd → ${preset.title} (DoH ready)."
        } else {
            "Flushed $clearedEntries DNS cache entries → ${preset.primaryIp} + DoH (${preset.privateDnsHostname})."
        }
    }
}
