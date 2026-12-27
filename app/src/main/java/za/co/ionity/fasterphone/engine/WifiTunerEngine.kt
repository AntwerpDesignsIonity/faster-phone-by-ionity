package za.co.ionity.fasterphone.engine

import android.content.Context
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import za.co.ionity.fasterphone.data.WifiTuningSnapshot
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Real Android Wi-Fi RF Analyzer & Fine-Tuning Engine:
 * - Acquires/releases Android's official WIFI_MODE_FULL_LOW_LATENCY lock (API 29+) or
 *   WIFI_MODE_FULL_HIGH_PERF lock (API 23–28) to disable IEEE 802.11 power-save jitter.
 * - Analyzes RSSI dBm, Band (2.4/5/6 GHz), Channel, Wi-Fi 4/5/6/6E/7 standard, Link Speed,
 *   Gateway IP & live Gateway ping RTT.
 */
object WifiTunerEngine {

    private var activeLowLatencyLock: WifiManager.WifiLock? = null

    fun isLowLatencyLockHeld(): Boolean = activeLowLatencyLock?.isHeld == true

    fun setLowLatencyMode(context: Context, enabled: Boolean): String {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return "Wi-Fi Manager unavailable."

        return if (enabled) {
            runCatching {
                if (activeLowLatencyLock?.isHeld == true) return "Wi-Fi Low-Latency Lock already active."
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                val lock = wm.createWifiLock(mode, "IonityFasterPhone:LowLatency")
                lock.setReferenceCounted(false)
                lock.acquire()
                activeLowLatencyLock = lock
                if (AndroidCompatAuditor.isRootAvailable()) {
                    AndroidCompatAuditor.runPrivilegedShell("cmd wifi force-low-latency-mode enabled")
                }
                "Wi-Fi Low-Latency Mode ENGAGED: 802.11 power-save doze disabled for minimal ping jitter."
            }.getOrElse { "Wi-Fi lock error: ${it.message}" }
        } else {
            runCatching {
                activeLowLatencyLock?.let { if (it.isHeld) it.release() }
                activeLowLatencyLock = null
                if (AndroidCompatAuditor.isRootAvailable()) {
                    AndroidCompatAuditor.runPrivilegedShell("cmd wifi force-low-latency-mode disabled")
                }
                "Wi-Fi Low-Latency Mode released (normal Wi-Fi power management restored)."
            }.getOrElse { "Wi-Fi lock release error: ${it.message}" }
        }
    }

    suspend fun inspectAndTuneWifi(context: Context): WifiTuningSnapshot = withContext(Dispatchers.IO) {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return@withContext WifiTuningSnapshot()

        @Suppress("DEPRECATION")
        val info: WifiInfo? = runCatching { wm.connectionInfo }.getOrNull()
        @Suppress("DEPRECATION")
        val dhcp = runCatching { wm.dhcpInfo }.getOrNull()

        if (info == null || info.networkId == -1 && info.rssi <= -127) {
            return@withContext WifiTuningSnapshot(
                isLowLatencyLockHeld = isLowLatencyLockHeld(),
                advice = "Wi-Fi disconnected or Location permission required for SSID. Connect to Wi-Fi to optimize RF & latency."
            )
        }

        val rawSsid = info.ssid?.removePrefix("\"")?.removeSuffix("\"") ?: "Connected Wi-Fi"
        val ssid = if (rawSsid == "<unknown ssid>") "Connected Wi-Fi (SSID Protected)" else rawSsid
        val rssi = info.rssi
        val signalPct = ((rssi + 100).coerceIn(0, 55) * 100 / 55).coerceIn(0, 100)
        val freq = info.frequency
        val (band, channel) = frequencyToBandAndChannel(freq)
        val linkSpeed = info.linkSpeed
        val standard = readWifiStandard(info)

        val gwIp = dhcp?.gateway?.takeIf { it != 0 }?.let { intToIp(it) } ?: "—"
        val gwPing = if (gwIp != "—") measureGatewayPingMs(gwIp) else -1L

        val advice = buildString {
            when {
                band.startsWith("2.4") -> append("On 2.4 GHz Ch $channel (higher interference). Switch to 5 GHz if router supports it. ")
                band.startsWith("5") || band.startsWith("6") -> append("Optimal $band Ch $channel band active. ")
            }
            if (rssi < -72) append("Weak signal ($rssi dBm) — move closer to AP or avoid DFS edges. ")
            if (!isLowLatencyLockHeld()) append("Enable Wi-Fi Low-Latency Lock below to cut gaming/VoIP jitter.")
            else append("Low-Latency Lock active — 802.11 power-save suppressed.")
        }.trim()

        WifiTuningSnapshot(
            ssid = ssid,
            rssiDbm = rssi,
            signalPercent = signalPct,
            frequencyMhz = freq,
            channel = channel,
            bandLabel = band,
            linkSpeedMbps = linkSpeed,
            standardLabel = standard,
            gatewayIp = gwIp,
            gatewayPingMs = gwPing,
            isLowLatencyLockHeld = isLowLatencyLockHeld(),
            advice = advice
        )
    }

    private fun frequencyToBandAndChannel(freqMhz: Int): Pair<String, Int> = when (freqMhz) {
        in 2412..2484 -> "2.4 GHz" to (if (freqMhz == 2484) 14 else (freqMhz - 2407) / 5)
        in 5170..5825 -> "5 GHz" to ((freqMhz - 5000) / 5)
        in 5955..7115 -> "6 GHz" to ((freqMhz - 5950) / 5)
        else -> "Wi-Fi" to 0
    }

    private fun readWifiStandard(info: WifiInfo): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return "802.11ac/n"
        return when (info.wifiStandard) {
            4 -> "Wi-Fi 4 (802.11n)"
            5 -> "Wi-Fi 5 (802.11ac)"
            6 -> "Wi-Fi 6 (802.11ax)"
            8 -> "Wi-Fi 7 (802.11be)"
            else -> "Wi-Fi"
        }
    }

    private fun intToIp(ip: Int): String =
        "${ip and 0xFF}.${(ip ushr 8) and 0xFF}.${(ip ushr 16) and 0xFF}.${(ip ushr 24) and 0xFF}"

    private fun measureGatewayPingMs(gwIp: String): Long {
        val t0 = System.nanoTime()
        val reachable = runCatching { InetAddress.getByName(gwIp).isReachable(1200) }.getOrDefault(false)
        if (reachable) return ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
        return runCatching {
            val s0 = System.nanoTime()
            Socket().use { s -> s.connect(InetSocketAddress(gwIp, 80), 900) }
            ((System.nanoTime() - s0) / 1_000_000L).coerceAtLeast(1L)
        }.getOrDefault(-1L)
    }
}
