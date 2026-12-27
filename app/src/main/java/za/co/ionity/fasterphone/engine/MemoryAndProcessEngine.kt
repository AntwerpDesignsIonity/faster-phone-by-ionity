package za.co.ionity.fasterphone.engine

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import za.co.ionity.fasterphone.data.AppSleepState
import za.co.ionity.fasterphone.data.ManagedAppInfo
import za.co.ionity.fasterphone.data.MemorySnapshot
import za.co.ionity.fasterphone.data.PreferencesRepository
import java.io.File
import java.util.concurrent.TimeUnit

object MemoryAndProcessEngine {

    private val knownBloatPrefixes = listOf(
        "com.facebook.appmanager",
        "com.facebook.system",
        "com.facebook.services",
        "com.samsung.android.bixby",
        "com.samsung.android.game.gos",
        "com.miui.analytics",
        "com.miui.msa.global",
        "com.xiaomi.joyose",
        "com.huawei.hifolder",
        "com.heytap.market",
        "com.ironsource.appcloud",
        "com.aura.oobe"
    )

    fun readMemorySnapshot(context: Context): MemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)

        var swapTotal = 0L
        var swapFree = 0L
        runCatching {
            val file = File("/proc/meminfo")
            if (file.canRead()) {
                file.forEachLine { line ->
                    when {
                        line.startsWith("SwapTotal:") -> swapTotal = parseKbLine(line)
                        line.startsWith("SwapFree:") -> swapFree = parseKbLine(line)
                    }
                }
            }
        }

        val total = mi.totalMem.coerceAtLeast(1L)
        val avail = mi.availMem.coerceAtMost(total)
        return MemorySnapshot(
            totalBytes = total,
            availableBytes = avail,
            usedBytes = (total - avail).coerceAtLeast(0L),
            swapTotalBytes = swapTotal,
            swapFreeBytes = swapFree,
            isLowMemory = mi.lowMemory
        )
    }

    private fun parseKbLine(line: String): Long {
        val digits = line.substringAfter(":").trim().substringBefore(" ").toLongOrNull() ?: 0L
        return digits * 1024L
    }

    suspend fun scanManagedApps(
        context: Context,
        repo: PreferencesRepository
    ): List<ManagedAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val now = System.currentTimeMillis()
        val lastUsedMap = queryLastUsedMap(context, now)
        val bootPackages = queryBootAutoStartPackages(pm)

        val protectedApps = repo.protectedAppPackages.value
        val deepSleepApps = repo.deepSleepPackages.value
        val sleepApps = repo.sleepPackages.value
        val protectedCaches = repo.protectedCachePackages.value
        val netBlocked = repo.networkBlockedPackages.value
        val permEndTask = repo.permanentEndTaskPackages.value

        val installed = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
        }.getOrDefault(emptyList())

        installed.asSequence()
            .filter { it.packageName != context.packageName }
            .mapNotNull { info ->
                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isBloat = knownBloatPrefixes.any { info.packageName.startsWith(it, ignoreCase = true) }
                if (isSystem && !isBloat) return@mapNotNull null

                val label = runCatching { pm.getApplicationLabel(info).toString() }
                    .getOrDefault(info.packageName)
                val lastUsed = lastUsedMap[info.packageName] ?: 0L
                val dormantDays = if (lastUsed > 0L) {
                    TimeUnit.MILLISECONDS.toDays((now - lastUsed).coerceAtLeast(0L)).toInt()
                } else {
                    30
                }
                val sleepState = when (info.packageName) {
                    in protectedApps -> AppSleepState.PROTECTED
                    in deepSleepApps -> AppSleepState.DEEP_SLEEP
                    in sleepApps -> AppSleepState.SLEEP
                    else -> when {
                        dormantDays >= 14 -> AppSleepState.DEEP_SLEEP
                        dormantDays >= 3 -> AppSleepState.SLEEP
                        else -> AppSleepState.ACTIVE
                    }
                }
                ManagedAppInfo(
                    packageName = info.packageName,
                    appName = label,
                    isSystemApp = isSystem,
                    lastUsedMillis = lastUsed,
                    dormantDays = dormantDays,
                    sleepState = sleepState,
                    isCacheProtected = info.packageName in protectedCaches,
                    hasBootAutoStart = info.packageName in bootPackages,
                    isPotentialBloat = isBloat,
                    isNetworkBlocked = info.packageName in netBlocked,
                    isPermanentEndTask = !isSystem && info.packageName in permEndTask
                )
            }
            .sortedWith(
                compareByDescending<ManagedAppInfo> { it.dormantDays }
                    .thenBy { it.appName.lowercase() }
            )
            .toList()
    }

    private fun queryLastUsedMap(context: Context, now: Long): Map<String, Long> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()
        val start = now - TimeUnit.DAYS.toMillis(60)
        return runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, start, now)
                ?.associate { it.packageName to it.lastTimeUsed }
                ?: emptyMap()
        }.getOrDefault(emptyMap())
    }

    private fun queryBootAutoStartPackages(pm: PackageManager): Set<String> {
        val intent = Intent(Intent.ACTION_BOOT_COMPLETED)
        return runCatching {
            val receivers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryBroadcastReceivers(intent, 0)
            }
            receivers.mapNotNull { it.activityInfo?.packageName }.toSet()
        }.getOrDefault(emptySet())
    }

    data class RamCleanOutcome(
        val reclaimedBytes: Long,
        val stoppedAppsCount: Int,
        val deepSleptCount: Int,
        val sleptCount: Int,
        val summary: String,
        val packagesForAccessibilityQueue: List<String>
    )

    /**
     * Stops unneeded background apps, moves dormant apps to Deep Sleep and idle apps to Sleep,
     * strictly honoring Protected Apps whitelist across Android 6–16.
     */
    suspend fun optimizeMemoryAndSleepApps(
        context: Context,
        apps: List<ManagedAppInfo>,
        repo: PreferencesRepository
    ): RamCleanOutcome = withContext(Dispatchers.IO) {
        val before = readMemorySnapshot(context)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val protected = repo.protectedAppPackages.value
        val hasRoot = AndroidCompatAuditor.isRootAvailable()

        val targets = apps.filter { it.packageName !in protected && it.sleepState != AppSleepState.PROTECTED }
        val deepTargets = targets.filter { it.sleepState == AppSleepState.DEEP_SLEEP || it.dormantDays >= 14 }
        val sleepTargets = targets.filter { it.packageName !in deepTargets.map { d -> d.packageName } && it.sleepState == AppSleepState.SLEEP }

        var stopped = 0
        for (app in targets) {
            if (hasRoot) {
                val (ok, _) = AndroidCompatAuditor.runPrivilegedShell("am force-stop ${app.packageName}")
                if (ok) stopped++
                val bucket = if (app in deepTargets) "restricted" else "rare"
                AndroidCompatAuditor.runPrivilegedShell("am set-standby-bucket ${app.packageName} $bucket")
            } else {
                // Works directly on Android 6–13; Android 14+ safely no-ops for third-party packages
                runCatching { am?.killBackgroundProcesses(app.packageName) }
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    stopped++
                }
            }
        }

        // Persist categorized deep-sleep / sleep lists so user sees & controls them
        deepTargets.take(40).forEach { repo.setAppSleepState(it.packageName, AppSleepState.DEEP_SLEEP) }
        sleepTargets.take(40).forEach { repo.setAppSleepState(it.packageName, AppSleepState.SLEEP) }

        // Release own JVM heap pressure cleanly
        System.gc()
        val after = readMemorySnapshot(context)
        val reclaimed = (after.availableBytes - before.availableBytes).coerceAtLeast(0L)

        val accessibilityQueue = if (!hasRoot && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            deepTargets.take(12).map { it.packageName }
        } else {
            emptyList()
        }

        val summary = when {
            hasRoot -> "Privileged force-stop halted $stopped apps (${deepTargets.size} Deep Sleep, ${sleepTargets.size} Sleep)."
            Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                "Trimmed $stopped background processes (${deepTargets.size} marked Deep Sleep, ${sleepTargets.size} Sleep)."
            else ->
                "Categorized ${deepTargets.size} dormant apps for Deep Sleep & ${sleepTargets.size} for Sleep. " +
                    if (AndroidCompatAuditor.isAccessibilityActive(context)) {
                        "Accessibility Auto-Engine ready to force-stop."
                    } else {
                        "Android ${Build.VERSION.RELEASE} restricts silent kills — enable Ionity Accessibility Engine or ADB pack for hard force-stop."
                    }
        }

        RamCleanOutcome(
            reclaimedBytes = reclaimed,
            stoppedAppsCount = stopped,
            deepSleptCount = deepTargets.size,
            sleptCount = sleepTargets.size,
            summary = summary,
            packagesForAccessibilityQueue = accessibilityQueue
        )
    }
}
