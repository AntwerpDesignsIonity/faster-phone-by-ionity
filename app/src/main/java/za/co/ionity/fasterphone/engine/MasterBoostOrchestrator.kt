package za.co.ionity.fasterphone.engine

import android.content.Context
import kotlinx.coroutines.delay
import za.co.ionity.fasterphone.data.BoostDeltaSummary
import za.co.ionity.fasterphone.data.BoostStepLog
import za.co.ionity.fasterphone.data.ManagedAppInfo
import za.co.ionity.fasterphone.data.PreferencesRepository

/**
 * Automated One Mainscreen Button orchestrator.
 * Runs the complete 8-stage Ionity optimization pipeline while honoring Cache Protector & Protected Apps,
 * and returns a measurable Before/After BoostDeltaSummary.
 */
object MasterBoostOrchestrator {

    data class BoostRunResult(
        val summaryText: String,
        val delta: BoostDeltaSummary
    )

    suspend fun runFullAutomatedBoost(
        context: Context,
        repo: PreferencesRepository,
        apps: List<ManagedAppInfo>,
        scoreBefore: Int,
        onProgress: (List<BoostStepLog>, Float) -> Unit,
        onRequestShieldSync: () -> Unit,
        computeScoreAfter: () -> Int
    ): BoostRunResult {
        val steps = mutableListOf(
            BoostStepLog(1, "Flush DNS & Optimize Resolver", "PENDING", "Cloudflare / Google DNS + cache wipe"),
            BoostStepLog(2, "Engage Telemetry & Tracker Shield", "PENDING", "Applying chosen blocklists"),
            BoostStepLog(3, "Stop Unneeded Processes & Reclaim RAM", "PENDING", "Honoring protected apps"),
            BoostStepLog(4, "Deep-Sleep Dormant & Sleep Idle Apps", "PENDING", "Reducing background wakeups"),
            BoostStepLog(5, "Clean Caches & Leftover App Files", "PENDING", "Cache Protector active"),
            BoostStepLog(6, "Scan Duplicates & Run Storage TRIM", "PENDING", "SHA-256 + NAND TRIM"),
            BoostStepLog(7, "Enable Zero-Throttle Smart Power", "PENDING", "Full CPU performance preserved"),
            BoostStepLog(8, "Brand-New Flush & Final Diagnostics", "PENDING", "Scrubbing temp & clipboard")
        )

        fun emit(index: Int, status: String, detail: String) {
            steps[index] = steps[index].copy(status = status, detail = detail)
            val doneCount = steps.count { it.status == "DONE" || it.status == "PARTIAL" }
            onProgress(steps.toList(), doneCount / steps.size.toFloat())
        }

        // Step 1: DNS Flush & Optimize
        emit(0, "RUNNING", "Flushing on-device DNS cache & verifying resolver...")
        val cachedBeforeFlush = DnsResponseCache.stats().first
        val dnsMsg = DnsAndTelemetryEngine.flushDnsCache(repo.selectedDns.value)
        onRequestShieldSync()
        delay(160)
        emit(0, "DONE", dnsMsg)

        // Step 2: Telemetry Shield
        emit(1, "RUNNING", "Compiling active telemetry sinkhole rules...")
        val activeDomains = DnsAndTelemetryEngine.buildActiveBlocklist(
            blockAllTelemetry = repo.blockAllTelemetry.value,
            enabledCategories = repo.enabledTelemetryCategories.value,
            gnssShieldEnabled = repo.gnssShieldEnabled.value,
            customDomains = repo.customBlockedDomains.value
        )
        delay(140)
        emit(1, "DONE", "${activeDomains.size} telemetry & GNSS-assist domains armed in local DNS shield.")

        // Step 3 & 4: RAM, Processes, Sleep & Deep Sleep
        emit(2, "RUNNING", "Analyzing background processes & memory pressure...")
        emit(3, "RUNNING", "Evaluating dormant apps (7–30+ days idle)...")
        val memOutcome = MemoryAndProcessEngine.optimizeMemoryAndSleepApps(context, apps, repo)
        delay(160)
        emit(2, "DONE", "Stopped ${memOutcome.stoppedAppsCount} processes · ${formatBytes(memOutcome.reclaimedBytes)} RAM freed.")
        emit(3, "DONE", "${memOutcome.deepSleptCount} apps Deep Sleep · ${memOutcome.sleptCount} apps Sleep.")

        // Step 5: Residual & Cache Clean (Protected Caches skipped!)
        emit(4, "RUNNING", "Scanning uninstalled app leftovers & junk...")
        val residuals = StorageAndCleanerEngine.scanResidualAndLeftoverFiles(
            context = context,
            protectedCachePackages = repo.protectedCachePackages.value
        )
        val (deletedRes, freedRes) = StorageAndCleanerEngine.deleteResidualItems(
            items = residuals.filter { it.category != "Uninstalled App Leftover" },
            protectedCachePackages = repo.protectedCachePackages.value
        )
        val orphanCount = residuals.count { it.category == "Uninstalled App Leftover" }
        emit(
            4,
            "DONE",
            "Cleaned $deletedRes junk/cache items (${formatBytes(freedRes)}). $orphanCount orphan app folders flagged for review."
        )

        // Step 6: Duplicates & Storage TRIM
        emit(5, "RUNNING", "Running Storage TRIM & NAND flash optimization...")
        val trimMsg = StorageAndCleanerEngine.runStorageTrim(context, repo.protectedCachePackages.value)
        repo.recordTrimNow()
        delay(140)
        emit(5, "DONE", trimMsg)

        // Step 7: Zero-Throttle Power Profile
        emit(6, "RUNNING", "Applying zero-throttle balanced power tuning...")
        val powerMsg = PowerAndDiagnosticsEngine.applyZeroThrottlePowerProfile(true, repo)
        delay(120)
        emit(6, "DONE", powerMsg)

        // Step 8: Brand-New Flush & Clipboard Scrub
        emit(7, "RUNNING", "Finalizing Brand-New Flush & computing Speed Score delta...")
        val clipMsg = PowerAndDiagnosticsEngine.scrubClipboard(context)
        repo.recordBoostNow()
        delay(140)
        val scoreAfter = computeScoreAfter()
        emit(7, "DONE", "Phone refreshed brand-new · Score $scoreBefore → $scoreAfter · $clipMsg")

        val delta = BoostDeltaSummary(
            scoreBefore = scoreBefore,
            scoreAfter = scoreAfter,
            ramReclaimedBytes = memOutcome.reclaimedBytes,
            junkFreedBytes = freedRes,
            deepSleptApps = memOutcome.deepSleptCount,
            dnsFlushedEntries = cachedBeforeFlush,
            timestampMillis = System.currentTimeMillis()
        )
        val summary = "Ionity Boost Complete: Score $scoreBefore → $scoreAfter · ${memOutcome.deepSleptCount} apps deep-slept · " +
            "${activeDomains.size} trackers armed · ${formatBytes(freedRes + memOutcome.reclaimedBytes)} reclaimed."
        return BoostRunResult(summaryText = summary, delta = delta)
    }

    fun formatBytes(bytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> "%.2f GB".format(bytes / gb)
            bytes >= mb -> "%.1f MB".format(bytes / mb)
            bytes >= kb -> "%.0f KB".format(bytes / kb)
            else -> "$bytes B"
        }
    }
}
