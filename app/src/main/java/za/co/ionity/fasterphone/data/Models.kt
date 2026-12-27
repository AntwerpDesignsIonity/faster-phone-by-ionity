package za.co.ionity.fasterphone.data

enum class DnsPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val primaryIp: String,
    val secondaryIp: String,
    val privateDnsHostname: String
) {
    CLOUDFLARE_SPEED(
        id = "cloudflare_speed",
        title = "Cloudflare 1.1.1.1 (Speed)",
        subtitle = "Fastest global anycast resolver for low-latency browsing & gaming",
        primaryIp = "1.1.1.1",
        secondaryIp = "1.0.0.1",
        privateDnsHostname = "1dot1dot1dot1.cloudflare-dns.com"
    ),
    CLOUDFLARE_SECURITY(
        id = "cloudflare_security",
        title = "Cloudflare 1.1.1.2 (Malware Shield)",
        subtitle = "Blocks malware & phishing domains at the DNS layer + high speed",
        primaryIp = "1.1.1.2",
        secondaryIp = "1.0.0.2",
        privateDnsHostname = "security.cloudflare-dns.com"
    ),
    GOOGLE_DNS(
        id = "google_dns",
        title = "Google Public DNS 8.8.8.8",
        subtitle = "Ultra-reliable DNSSEC-validated security & speed worldwide",
        primaryIp = "8.8.8.8",
        secondaryIp = "8.8.4.4",
        privateDnsHostname = "dns.google"
    ),
    IONITY_DUAL_STACK(
        id = "ionity_dual",
        title = "Ionity Dual-Stack (Cloudflare + Google)",
        subtitle = "Primary 1.1.1.1 speed with 8.8.8.8 high-availability failover",
        primaryIp = "1.1.1.1",
        secondaryIp = "8.8.8.8",
        privateDnsHostname = "1dot1dot1dot1.cloudflare-dns.com"
    )
}

enum class TelemetryCategory(val id: String, val label: String, val description: String) {
    GOOGLE_ANDROID("google_android", "Google & Android Telemetry", "Firebase Analytics, Crashlytics, Play diagnostics & metrics"),
    OEM_VENDOR("oem_vendor", "OEM Bloat Telemetry", "Samsung, Xiaomi/MIUI, Huawei, OPPO, Vivo & OnePlus beacons"),
    AD_ANALYTICS("ad_analytics", "Ads & Tracking SDKs", "DoubleClick, AppLovin, Adjust, AppsFlyer, Unity Ads, Taboola"),
    SOCIAL_TRACKERS("social_trackers", "Social Trackers", "Meta Graph pixels, TikTok telemetry, Snap & ByteDance beacons"),
    CRASH_METRICS("crash_metrics", "Crash & Diagnostics", "Sentry, Bugsnag, Mixpanel, Amplitude, Flurry, Segment"),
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
    STANDARD("Standard Zero-Root", "Android VpnService, TrafficStats, Storage Scanner & Diagnostics"),
    ACCESSIBILITY("Accessibility Auto-Engine", "Adds automated unrooted Clear Cache & Force Stop on Android 6–16"),
    PRIVILEGED("Privileged Shell (Root/ADB)", "Unlocks direct sm fstrim, pm trim-caches, standby buckets & GNSS kill")
}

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
    val currentMicroAmps: Int = 0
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
    val isLocationEnabled: Boolean = false,
    val isGnssProviderEnabled: Boolean = false,
    val historyRxKb: List<Float> = emptyList(),
    val historyTxKb: List<Float> = emptyList()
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
    val isNetworkBlocked: Boolean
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
    val severity: String, // "GOOD", "WARN", "CRITICAL"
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
    val status: String, // "PENDING", "RUNNING", "DONE", "PARTIAL"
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
