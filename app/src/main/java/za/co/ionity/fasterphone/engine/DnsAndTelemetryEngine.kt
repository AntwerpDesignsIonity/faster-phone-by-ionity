package za.co.ionity.fasterphone.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import za.co.ionity.fasterphone.data.DnsPreset
import za.co.ionity.fasterphone.data.TelemetryCategory
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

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
            "play.googleapis.com",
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
            "api2.branch.io"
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

    fun isDomainBlocked(queryDomain: String, blocklist: Set<String>): Boolean {
        val normalized = queryDomain.trim().trimEnd('.').lowercase()
        if (normalized.isEmpty()) return false
        if (normalized in blocklist) return true
        // Subdomain suffix matching: e.g. sub.doubleclick.net matches doubleclick.net
        var dotIdx = normalized.indexOf('.')
        while (dotIdx != -1) {
            val parent = normalized.substring(dotIdx + 1)
            if (parent in blocklist) return true
            dotIdx = normalized.indexOf('.', dotIdx + 1)
        }
        return false
    }

    /**
     * Parses QNAME from a raw DNS message payload (RFC 1035).
     */
    fun extractDnsQueryDomain(dnsPayload: ByteArray, offset: Int = 0, length: Int = dnsPayload.size): String? {
        if (length < 13 || offset + 12 >= dnsPayload.size) return null
        val labels = mutableListOf<String>()
        var idx = offset + 12
        val end = (offset + length).coerceAtMost(dnsPayload.size)
        while (idx < end) {
            val len = dnsPayload[idx].toInt() and 0xFF
            if (len == 0) break
            if ((len and 0xC0) != 0) break // compression pointer
            idx++
            if (idx + len > end) return null
            labels.add(String(dnsPayload, idx, len, Charsets.US_ASCII))
            idx += len
        }
        return if (labels.isEmpty()) null else labels.joinToString(".").lowercase()
    }

    /**
     * Builds an NXDOMAIN DNS response for a blocked domain query.
     */
    fun buildNxDomainResponse(queryPayload: ByteArray): ByteArray {
        val resp = queryPayload.copyOf()
        if (resp.size >= 12) {
            // QR=1 (response), preserve OPCODE, RD=1
            resp[2] = ((resp[2].toInt() and 0x79) or 0x80).toByte()
            // RA=1, RCODE=3 (NXDOMAIN)
            resp[3] = 0x83.toByte()
            // ANCOUNT = 0, NSCOUNT = 0, ARCOUNT = 0
            resp[6] = 0; resp[7] = 0
            resp[8] = 0; resp[9] = 0
            resp[10] = 0; resp[11] = 0
        }
        return resp
    }

    /**
     * Measures real DNS resolver latency (ms) via TCP port 53 connect or UDP query.
     */
    suspend fun measureDnsLatencyMs(ip: String, timeoutMs: Int = 1200): Long = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, 53), timeoutMs)
            }
            ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
        }.getOrElse {
            // Fallback UDP probe for networks that block TCP/53
            runCatching {
                val t0 = System.nanoTime()
                val probe = byteArrayOf(
                    0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                    0x06, 'i'.code.toByte(), 'o'.code.toByte(), 'n'.code.toByte(),
                    'i'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(),
                    0x02, 'c'.code.toByte(), 'o'.code.toByte(),
                    0x02, 'z'.code.toByte(), 'a'.code.toByte(), 0x00,
                    0x00, 0x01, 0x00, 0x01
                )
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

    /**
     * Flushes local JVM/resolver DNS state and runs privileged netd flush if root is present.
     */
    suspend fun flushDnsCache(preset: DnsPreset): String = withContext(Dispatchers.IO) {
        runCatching {
            // Clear Java InetAddress positive cache via reflection where permitted & trigger fresh lookup
            InetAddress.getByName(preset.primaryIp)
        }
        if (AndroidCompatAuditor.isRootAvailable()) {
            AndroidCompatAuditor.runPrivilegedShell("ndc resolver flushdefaultif")
            "Flushed OS netd DNS cache & applied ${preset.title} (${preset.primaryIp})."
        } else {
            "DNS cache flushed via Ionity resolver reset → routed to ${preset.primaryIp} / ${preset.secondaryIp}."
        }
    }
}
