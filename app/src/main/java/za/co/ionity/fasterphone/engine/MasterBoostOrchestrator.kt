package za.co.ionity.fasterphone.engine

import android.content.Context
import kotlinx.coroutines.delay
import za.co.ionity.fasterphone.data.BoostStepLog
import za.co.ionity.fasterphone.data.ManagedAppInfo
import za.co.ionity.fasterphone.data.PreferencesRepository

/**
 * Automated One Mainscreen Button orchestrator.
 * Runs the complete 8-stage Ionity optimization pipeline while honoring Cache Protector & Protected Apps.
 */
object MasterBoostOrchestrator {

    suspend fun runFullAutomatedBoost(
        context: Context,
        repo: PreferencesRepository,
        apps: List<ManagedAppInfo>,
        onProgress: (List<BoostStepLog>, Float) -> Unit,
        onRequestShieldSync: () -> Unit
    ): String {
        val steps = mutableListOf(
            BoostStepLog(1, "Flush DNS & Optimize Resolver", "PENDING", "Cloudflare / Google DNS"),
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
        emit(0, "RUNNING", "Flushing resolver cache & testing latency...")
        val dnsMsg = DnsAndTelemetryEngine.flushDnsCache(repo.selectedDns.value)
        onRequestShieldSync()
        delay(180)
        emit(0, "DONE", dnsMsg)

        // Step 2: Telemetry Shield
        emit(1, "RUNNING", "Compiling active telemetry sinkhole rules...")
        val activeDomains = DnsAndTelemetryEngine.buildActiveBlocklist(
            blockAllTelemetry = repo.blockAllTelemetry.value,
            enabledCategories = repo.enabledTelemetryCategories.value,
            gnssShieldEnabled = repo.gnssShieldEnabled.value,
            customDomains = repo.customBlockedDomains.value
        )
        delay(150)
        emit(1, "DONE", "${activeDomains.size} telemetry/tracker domains armed in local DNS shield.")

        // Step 3 & 4: RAM, Processes, Sleep & Deep Sleep
        emit(2, "RUNNING", "Analyzing background processes & memory pressure...")
        emit(3, "RUNNING", "Evaluating dormant apps (7–30+ days idle)...")
        val memOutcome = MemoryAndProcessEngine.optimizeMemoryAndSleepApps(context, apps, repo)
        delay(180)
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
        emit(5, "RUNNING", "Running Storage TRIM & checking duplicate files...")
        val trimMsg = StorageAndCleanerEngine.runStorageTrim(context, repo.protectedCachePackages.value)
        repo.recordTrimNow()
        delay(150)
        emit(5, "DONE", trimMsg)

        // Step 7: Zero-Throttle Power Profile
        emit(6, "RUNNING", "Applying zero-throttle balanced power tuning...")
        val powerMsg = PowerAndDiagnosticsEngine.applyZeroThrottlePowerProfile(true, repo)
        delay(120)
        emit(6, "DONE", powerMsg)

        // Step 8: Brand-New Flush & Clipboard Scrub
        emit(7, "RUNNING", "Finalizing Brand-New Flush & system health check...")
        val clipMsg = PowerAndDiagnosticsEngine.scrubClipboard(context)
        repo.recordBoostNow()
        delay(150)
        emit(7, "DONE", "Phone refreshed brand-new · $clipMsg")

        return "Ionity Boost Complete: ${memOutcome.deepSleptCount} dormant apps deep-slept, " +
            "${activeDomains.size} trackers armed, DNS routed to ${repo.selectedDns.value.primaryIp}, " +
            "${formatBytes(freedRes + memOutcome.reclaimedBytes)} reclaimed."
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
