package za.co.ionity.fasterphone.data

enum class DnsPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val primaryIp: String,
    val secondaryIp: String,
    val privateDnsHostname: String,
    val dohUrl: String
) {
    CLOUDFLARE_SPEED(
        id = "cloudflare_speed",
        title = "Cloudflare 1.1.1.1 (Speed + DoH)",
        subtitle = "Fastest global anycast resolver + encrypted HTTPS/443 failover",
        primaryIp = "1.1.1.1",
        secondaryIp = "1.0.0.1",
        privateDnsHostname = "1dot1dot1dot1.cloudflare-dns.com",
        dohUrl = "https://cloudflare-dns.com/dns-query"
    ),
    CLOUDFLARE_SECURITY(
        id = "cloudflare_security",
        title = "Cloudflare 1.1.1.2 (Malware Shield)",
        subtitle = "Blocks malware & phishing domains + encrypted DoH transport",
        primaryIp = "1.1.1.2",
        secondaryIp = "1.0.0.2",
        privateDnsHostname = "security.cloudflare-dns.com",
        dohUrl = "https://security.cloudflare-dns.com/dns-query"
    ),
    ADGUARD_DNS(
        id = "adguard_dns",
        title = "AdGuard Autonomous DNS (94.140.14.14)",
        subtitle = "Zero-ad & tracker upstream paired with Ionity local Pi-hole Gravity",
        primaryIp = "94.140.14.14",
        secondaryIp = "94.140.15.15",
        privateDnsHostname = "dns.adguard-dns.com",
        dohUrl = "https://dns.adguard-dns.com/dns-query"
    ),
    QUAD9_SECURITY(
        id = "quad9_security",
        title = "Quad9 Threat-Block (9.9.9.9)",
        subtitle = "Swiss non-profit malware & spyware threat intelligence DNS",
        primaryIp = "9.9.9.9",
        secondaryIp = "149.112.112.112",
        privateDnsHostname = "dns.quad9.net",
        dohUrl = "https://dns.quad9.net/dns-query"
    ),
    GOOGLE_DNS(
        id = "google_dns",
        title = "Google DNS 8.8.8.8 (Auto-DoH Fix)",
        subtitle = "Auto-upgrades blocked UDP/53 to encrypted dns.google DoH/443 + 1.1.1.1 failover",
        primaryIp = "8.8.8.8",
        secondaryIp = "1.1.1.1",
        privateDnsHostname = "dns.google",
        dohUrl = "https://dns.google/dns-query"
    ),
    IONITY_DUAL_STACK(
        id = "ionity_dual",
        title = "Ionity Dual-Stack (Cloudflare + AdGuard)",
        subtitle = "Primary 1.1.1.1 ultra-low latency with 94.140.14.14 + DoH failover",
        primaryIp = "1.1.1.1",
        secondaryIp = "94.140.14.14",
        privateDnsHostname = "1dot1dot1dot1.cloudflare-dns.com",
        dohUrl = "https://cloudflare-dns.com/dns-query"
    )
}

enum class TelemetryCategory(val id: String, val label: String, val description: String) {
    GOOGLE_ANDROID("google_android", "Google & Android Telemetry", "Firebase Analytics, Crashlytics, Play diagnostics & metrics"),
    OEM_VENDOR("oem_vendor", "OEM Bloat Telemetry", "Samsung, Xiaomi/MIUI, Huawei, OPPO, Vivo & OnePlus beacons"),
    AD_ANALYTICS("ad_analytics", "Ads & Tracking SDKs (AdGuard/Gravity)", "DoubleClick, AppLovin, Adjust, AppsFlyer, Unity Ads, Taboola"),
    SOCIAL_TRACKERS("social_trackers", "Social Trackers", "Meta Graph pixels, TikTok telemetry, Snap & ByteDance beacons"),
    CRASH_METRICS("crash_metrics", "Crash & Diagnostics", "Sentry, Bugsnag, Mixpanel, Amplitude, Flurry, Segment"),
    MALWARE_SPYWARE("malware_spyware", "Spyware & Malware C2 Domains", "Known stalkerware beacons, adware drop-sites & phishing sinks"),
    GNSS_ASSIST("gnss_assist", "GNSS / A-GPS & SUPL", "SUPL, XTRA satellite assist, Qualcomm IZat & location beacons")
}

enum class AppSleepState(val label: String) {
    ACTIVE("Active"),
    SLEEP("Sleep"),
    DEEP_SLEEP("Deep Sleep"),
    PROTECTED("Protected")
}

enum class AnimationPreset(val label: String, val scale: Float, val description: String) {
    STOCK("Stock 1.0x", 1.0f, "Default Android animation timing"),
    TURBO("Turbo 0.5x", 0.5f, "2× snappier UI transitions — ideal for older & newer phones"),
    ULTRA("Ultra 0.25x", 0.25f, "Ultra-crisp near-instant window response"),
    INSTANT("Instant 0x", 0.0f, "Zero animation overhead for maximum legacy device speed")
}

enum class ExecutionTier(val label: String, val description: String) {
    STANDARD("Standard Zero-Root", "Ionity Local Tunnel, DoH Gravity, Storage Cleaner & Diagnostics"),
    ACCESSIBILITY("Ionity Auto-Engine", "Automated unrooted Clear Cache & Permanent Force-Stop on Android 6–16"),
    PRIVILEGED("Ionity Bridge (Root/ADB)", "Direct sm fstrim, pm trim-caches, standby buckets, Wi-Fi & GNSS control")
}

enum class VpnTunnelProtocol(val label: String, val badge: String) {
    IONITY_STEALTH("Ionity Stealth Tunnel (Free Relays)", "TLS/UDP"),
    WIREGUARD("WireGuard Quantum-Fast Tunnel", "WG-25519")
}

data class AuthSessionState(
    val isSignedIn: Boolean = false,
    val isSkippedGuest: Boolean = false,
    val providerLabel: String = "Offline Guest",
    val email: String = "",
    val displayName: String = "Local Device User",
    val uid: String = ""
)

data class MemorySnapshot(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val swapTotalBytes: Long = 0L,
    val swapFreeBytes: Long = 0L,
    val isLowMemory: Boolean = false
) {
    val usedPercent: Int
        get() = if (totalBytes > 0) ((usedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
}

data class StorageSnapshot(
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val usedBytes: Long = 0L
) {
    val usedPercent: Int
        get() = if (totalBytes > 0) ((usedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
}

data class BatteryThermalSnapshot(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false,
    val temperatureC: Float = 30.0f,
    val voltageMv: Int = 4000,
    val healthLabel: String = "Good",
    val thermalStatusLabel: String = "Nominal",
    val currentMicroAmps: Int = 0,
    val powerWatts: Float = 0f,
    val estimatedHoursRemaining: Float = 0f,
    val cpuFreqMhz: Int = 0
)

data class NetworkStatsSnapshot(
    val rxBytesPerSec: Long = 0L,
    val txBytesPerSec: Long = 0L,
    val sessionRxBytes: Long = 0L,
    val sessionTxBytes: Long = 0L,
    val totalMobileRxBytes: Long = 0L,
    val totalMobileTxBytes: Long = 0L,
    val totalWifiRxBytes: Long = 0L,
    val totalWifiTxBytes: Long = 0L,
    val transportLabel: String = "Unknown",
    val linkDownKbps: Int = 0,
    val linkUpKbps: Int = 0,
    val dnsCloudflareMs: Long = -1L,
    val dnsGoogleMs: Long = -1L,
    val dnsGoogleDohMs: Long = -1L,
    val dnsAdGuardMs: Long = -1L,
    val activeSocketsCount: Int = 0,
    val isLocationEnabled: Boolean = false,
    val isGnssProviderEnabled: Boolean = false,
    val historyRxKb: List<Float> = emptyList(),
    val historyTxKb: List<Float> = emptyList()
)

data class WifiTuningSnapshot(
    val ssid: String = "Not Connected",
    val rssiDbm: Int = -100,
    val signalPercent: Int = 0,
    val frequencyMhz: Int = 0,
    val channel: Int = 0,
    val bandLabel: String = "—",
    val linkSpeedMbps: Int = 0,
    val standardLabel: String = "Wi-Fi",
    val gatewayIp: String = "—",
    val gatewayPingMs: Long = -1L,
    val isLowLatencyLockHeld: Boolean = false,
    val advice: String = "Connect to Wi-Fi to run RF & latency diagnostics."
)

data class VpnServerNode(
    val id: String,
    val hostName: String,
    val ip: String,
    val countryName: String,
    val countryCode: String,
    val pingMs: Int,
    val speedMbps: Double,
    val sessions: Int,
    val configBase64: String = ""
)

data class WireGuardProfile(
    val name: String = "Ionity WG-01",
    val privateKey: String = "",
    val publicKey: String = "",
    val addressCidr: String = "10.66.66.2/32",
    val dns: String = "1.1.1.1, 94.140.14.14",
    val peerPublicKey: String = "",
    val endpoint: String = "wg-za.ionity.example:51820",
    val allowedIps: String = "0.0.0.0/0, ::/0",
    val persistentKeepalive: Int = 25
)

data class EncryptedDumpStats(
    val folderPath: String = "",
    val fileCount: Int = 0,
    val encryptedBytes: Long = 0L,
    val totalEventsLogged: Long = 0L,
    val cipherSpec: String = "AES-256-GCM",
    val latestDecryptedPreview: List<String> = emptyList()
)

data class MalwareFinding(
    val packageName: String,
    val appName: String,
    val riskScore: Int,
    val severity: String, // "CLEAN", "LOW", "MEDIUM", "HIGH"
    val reasons: List<String>,
    val isSideloaded: Boolean,
    val hasHiddenLauncher: Boolean
)

data class RamGuardLiveState(
    val isRunning: Boolean = false,
    val intervalSeconds: Int = 30,
    val cyclesCompleted: Long = 0L,
    val totalTasksEnded: Long = 0L,
    val totalRamReclaimedBytes: Long = 0L,
    val lastRunSummary: String = "Standby — enable for 30s automatic background RAM boost"
)

data class LicenseEntry(
    val name: String,
    val spdx: String,
    val owner: String,
    val purpose: String,
    val referenceUrl: String
)

data class AppUsageUsageItem(
    val packageName: String,
    val appName: String,
    val rxBytes: Long,
    val txBytes: Long
) {
    val totalBytes: Long get() = rxBytes + txBytes
}

data class ManagedAppInfo(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val lastUsedMillis: Long,
    val dormantDays: Int,
    val sleepState: AppSleepState,
    val isCacheProtected: Boolean,
    val hasBootAutoStart: Boolean,
    val isPotentialBloat: Boolean,
    val isNetworkBlocked: Boolean,
    val isPermanentEndTask: Boolean = false
)

data class DuplicateGroup(
    val sha256: String,
    val fileSizeBytes: Long,
    val paths: List<String>
) {
    val reclaimableBytes: Long get() = fileSizeBytes * (paths.size - 1).coerceAtLeast(0)
}

data class ResidualFileItem(
    val path: String,
    val name: String,
    val category: String,
    val sizeBytes: Long,
    val reason: String
)

data class LargeFileItem(
    val path: String,
    val name: String,
    val extension: String,
    val sizeBytes: Long
)

data class DiagnosticIssue(
    val id: String,
    val title: String,
    val severity: String,
    val detail: String,
    val repairActionLabel: String,
    val isFixed: Boolean = false
)

data class CompatFeatureRow(
    val feature: String,
    val legacyAndroid6To10: String,
    val modernAndroid11To16: String,
    val activeStrategy: String
)

data class BoostStepLog(
    val stepIndex: Int,
    val title: String,
    val status: String,
    val detail: String
)

data class BenchmarkResult(
    val timestampMillis: Long,
    val label: String,
    val cpuOpsPerSec: Long,
    val storageReadMbPerSec: Double,
    val storageWriteMbPerSec: Double,
    val ramBandwidthMbPerSec: Double,
    val dnsLatencyMs: Long,
    val overallScore: Int
)

data class ShieldLiveState(
    val isVpnActive: Boolean = false,
    val activeDns: DnsPreset = DnsPreset.CLOUDFLARE_SPEED,
    val dohEnabled: Boolean = true,
    val activeProtocol: VpnTunnelProtocol = VpnTunnelProtocol.IONITY_STEALTH,
    val connectedRelayLabel: String = "Local Ionity Gravity Shield",
    val blockAllTelemetry: Boolean = true,
    val isNetworkBlackout: Boolean = false,
    val isGnssShieldEnabled: Boolean = false,
    val blockedQueriesCount: Long = 0L,
    val allowedQueriesCount: Long = 0L,
    val dnsCacheHits: Long = 0L,
    val dnsCacheEntries: Int = 0,
    val blockedAppsCount: Int = 0,
    val recentBlockedDomains: List<String> = emptyList()
)

data class BoostDeltaSummary(
    val scoreBefore: Int,
    val scoreAfter: Int,
    val ramReclaimedBytes: Long,
    val junkFreedBytes: Long,
    val deepSleptApps: Int,
    val dnsFlushedEntries: Int,
    val timestampMillis: Long
)
