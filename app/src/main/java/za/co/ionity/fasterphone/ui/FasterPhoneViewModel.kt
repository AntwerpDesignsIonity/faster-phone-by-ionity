package za.co.ionity.fasterphone.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.VpnService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import za.co.ionity.fasterphone.data.AnimationPreset
import za.co.ionity.fasterphone.data.AppSleepState
import za.co.ionity.fasterphone.data.AppUsageUsageItem
import za.co.ionity.fasterphone.data.BatteryThermalSnapshot
import za.co.ionity.fasterphone.data.BoostDeltaSummary
import za.co.ionity.fasterphone.data.BoostStepLog
import za.co.ionity.fasterphone.data.CompatFeatureRow
import za.co.ionity.fasterphone.data.DiagnosticIssue
import za.co.ionity.fasterphone.data.DnsPreset
import za.co.ionity.fasterphone.data.DuplicateGroup
import za.co.ionity.fasterphone.data.ExecutionTier
import za.co.ionity.fasterphone.data.LargeFileItem
import za.co.ionity.fasterphone.data.ManagedAppInfo
import za.co.ionity.fasterphone.data.MemorySnapshot
import za.co.ionity.fasterphone.data.NetworkStatsSnapshot
import za.co.ionity.fasterphone.data.PreferencesRepository
import za.co.ionity.fasterphone.data.ResidualFileItem
import za.co.ionity.fasterphone.data.StorageSnapshot
import za.co.ionity.fasterphone.data.TelemetryCategory
import za.co.ionity.fasterphone.engine.AndroidCompatAuditor
import za.co.ionity.fasterphone.engine.DnsAndTelemetryEngine
import za.co.ionity.fasterphone.engine.MasterBoostOrchestrator
import za.co.ionity.fasterphone.engine.MemoryAndProcessEngine
import za.co.ionity.fasterphone.engine.NetworkStatsAndGnssEngine
import za.co.ionity.fasterphone.engine.PowerAndDiagnosticsEngine
import za.co.ionity.fasterphone.engine.StorageAndCleanerEngine
import za.co.ionity.fasterphone.service.AutoBoostWorker
import za.co.ionity.fasterphone.service.IonityAutomationAccessibilityService
import za.co.ionity.fasterphone.service.IonityShieldVpnService
import za.co.ionity.fasterphone.widget.IonityBoostWidgetProvider
import java.io.File

class FasterPhoneViewModel(application: Application) : AndroidViewModel(application) {

    private val ctx: Context = application.applicationContext
    val repo = PreferencesRepository(ctx)
    private val networkEngine = NetworkStatsAndGnssEngine(ctx)

    val shieldState = IonityShieldVpnService.liveState
    val accessibilityConnected = IonityAutomationAccessibilityService.isConnected
    val accessibilityStatus = IonityAutomationAccessibilityService.statusText

    private val _memory = MutableStateFlow(MemoryAndProcessEngine.readMemorySnapshot(ctx))
    val memory: StateFlow<MemorySnapshot> = _memory.asStateFlow()

    private val _storage = MutableStateFlow(StorageAndCleanerEngine.readStorageSnapshot())
    val storage: StateFlow<StorageSnapshot> = _storage.asStateFlow()

    private val _battery = MutableStateFlow(PowerAndDiagnosticsEngine.readBatteryThermalSnapshot(ctx))
    val battery: StateFlow<BatteryThermalSnapshot> = _battery.asStateFlow()

    private val _network = MutableStateFlow(networkEngine.sampleSnapshot())
    val network: StateFlow<NetworkStatsSnapshot> = _network.asStateFlow()

    private val _topNetworkApps = MutableStateFlow<List<AppUsageUsageItem>>(emptyList())
    val topNetworkApps: StateFlow<List<AppUsageUsageItem>> = _topNetworkApps.asStateFlow()

    private val _managedApps = MutableStateFlow<List<ManagedAppInfo>>(emptyList())
    val managedApps: StateFlow<List<ManagedAppInfo>> = _managedApps.asStateFlow()

    private val _duplicates = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicates: StateFlow<List<DuplicateGroup>> = _duplicates.asStateFlow()

    private val _residuals = MutableStateFlow<List<ResidualFileItem>>(emptyList())
    val residuals: StateFlow<List<ResidualFileItem>> = _residuals.asStateFlow()

    private val _largeFiles = MutableStateFlow<List<LargeFileItem>>(emptyList())
    val largeFiles: StateFlow<List<LargeFileItem>> = _largeFiles.asStateFlow()

    private val _diagnostics = MutableStateFlow<List<DiagnosticIssue>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticIssue>> = _diagnostics.asStateFlow()

    private val _compatMatrix = MutableStateFlow<List<CompatFeatureRow>>(AndroidCompatAuditor.buildCompatibilityMatrix(ctx))
    val compatMatrix: StateFlow<List<CompatFeatureRow>> = _compatMatrix.asStateFlow()

    private val _executionTier = MutableStateFlow(AndroidCompatAuditor.detectExecutionTier(ctx))
    val executionTier: StateFlow<ExecutionTier> = _executionTier.asStateFlow()

    private val _speedScore = MutableStateFlow(82)
    val speedScore: StateFlow<Int> = _speedScore.asStateFlow()

    private val _isBoosting = MutableStateFlow(false)
    val isBoosting: StateFlow<Boolean> = _isBoosting.asStateFlow()

    private val _boostProgress = MutableStateFlow(0f)
    val boostProgress: StateFlow<Float> = _boostProgress.asStateFlow()

    private val _boostSteps = MutableStateFlow<List<BoostStepLog>>(emptyList())
    val boostSteps: StateFlow<List<BoostStepLog>> = _boostSteps.asStateFlow()

    private val _lastBoostDelta = MutableStateFlow<BoostDeltaSummary?>(null)
    val lastBoostDelta: StateFlow<BoostDeltaSummary?> = _lastBoostDelta.asStateFlow()

    private val _isScanningStorage = MutableStateFlow(false)
    val isScanningStorage: StateFlow<Boolean> = _isScanningStorage.asStateFlow()

    private val _isBenchmarking = MutableStateFlow(false)
    val isBenchmarking: StateFlow<Boolean> = _isBenchmarking.asStateFlow()

    private val _statusBanner = MutableStateFlow("Ionity Engine Ready · Tap BOOST ALL for full automated optimization.")
    val statusBanner: StateFlow<String> = _statusBanner.asStateFlow()

    private val _pendingVpnPermissionEvent = MutableStateFlow(false)
    val pendingVpnPermissionEvent: StateFlow<Boolean> = _pendingVpnPermissionEvent.asStateFlow()

    init {
        startLiveTelemetryLoop()
        refreshAppsAndDiagnostics()
        viewModelScope.launch {
            networkEngine.refreshDnsLatencies()
            _topNetworkApps.value = networkEngine.queryTopNetworkApps()
        }
    }

    private fun startLiveTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                _memory.value = MemoryAndProcessEngine.readMemorySnapshot(ctx)
                _storage.value = StorageAndCleanerEngine.readStorageSnapshot()
                _battery.value = PowerAndDiagnosticsEngine.readBatteryThermalSnapshot(ctx)
                _network.value = networkEngine.sampleSnapshot()
                _executionTier.value = AndroidCompatAuditor.detectExecutionTier(ctx)
                _speedScore.value = PowerAndDiagnosticsEngine.computeSpeedScore(
                    memory = _memory.value,
                    storage = _storage.value,
                    battery = _battery.value,
                    shield = shieldState.value,
                    smartPowerOn = repo.smartPowerSaverEnabled.value
                )
                delay(1500L)
            }
        }
    }

    fun refreshAppsAndDiagnostics() {
        viewModelScope.launch {
            val apps = MemoryAndProcessEngine.scanManagedApps(ctx, repo)
            _managedApps.value = apps
            _compatMatrix.value = AndroidCompatAuditor.buildCompatibilityMatrix(ctx)
            recomputeDiagnostics()
        }
    }

    fun recomputeDiagnostics() {
        val dormant = _managedApps.value.count { it.dormantDays >= 7 && it.sleepState != AppSleepState.PROTECTED }
        _diagnostics.value = PowerAndDiagnosticsEngine.runDiagnostics(
            memory = _memory.value,
            storage = _storage.value,
            battery = _battery.value,
            network = _network.value,
            shield = shieldState.value,
            dormantAppsCount = dormant,
            residualsCount = _residuals.value.size,
            duplicatesCount = _duplicates.value.size
        )
    }

    /**
     * Automated One Mainscreen Button!
     */
    fun runOneTapMasterBoost() {
        if (_isBoosting.value) return
        viewModelScope.launch {
            _isBoosting.value = true
            _boostProgress.value = 0.05f
            val scoreBefore = _speedScore.value
            val apps = if (_managedApps.value.isEmpty()) {
                MemoryAndProcessEngine.scanManagedApps(ctx, repo).also { _managedApps.value = it }
            } else _managedApps.value

            val runResult = MasterBoostOrchestrator.runFullAutomatedBoost(
                context = ctx,
                repo = repo,
                apps = apps,
                scoreBefore = scoreBefore,
                onProgress = { steps, progress ->
                    _boostSteps.value = steps
                    _boostProgress.value = progress
                },
                onRequestShieldSync = {
                    if (VpnService.prepare(ctx) == null) {
                        IonityShieldVpnService.startOrReload(ctx, flush = true)
                    } else {
                        _pendingVpnPermissionEvent.value = true
                    }
                },
                computeScoreAfter = {
                    val freshMem = MemoryAndProcessEngine.readMemorySnapshot(ctx)
                    val freshStorage = StorageAndCleanerEngine.readStorageSnapshot()
                    val freshBat = PowerAndDiagnosticsEngine.readBatteryThermalSnapshot(ctx)
                    PowerAndDiagnosticsEngine.computeSpeedScore(
                        memory = freshMem,
                        storage = freshStorage,
                        battery = freshBat,
                        shield = shieldState.value,
                        smartPowerOn = repo.smartPowerSaverEnabled.value
                    )
                }
            )
            _lastBoostDelta.value = runResult.delta
            _statusBanner.value = runResult.summaryText
            _isBoosting.value = false
            networkEngine.refreshDnsLatencies()
            refreshAppsAndDiagnostics()
            runCatching { IonityBoostWidgetProvider.updateAllWidgets(ctx) }
        }
    }

    fun consumeVpnPermissionEvent() {
        _pendingVpnPermissionEvent.value = false
    }

    fun onVpnPermissionGranted() {
        IonityShieldVpnService.startOrReload(ctx, flush = true)
        _statusBanner.value = "Ionity DNS & Telemetry Shield ACTIVE (${repo.selectedDns.value.primaryIp})."
        runCatching { IonityBoostWidgetProvider.updateAllWidgets(ctx) }
    }

    fun toggleShieldVpn() {
        if (shieldState.value.isVpnActive) {
            IonityShieldVpnService.stop(ctx)
            _statusBanner.value = "Ionity Local VPN Shield paused."
        } else {
            if (VpnService.prepare(ctx) == null) {
                IonityShieldVpnService.startOrReload(ctx, flush = false)
                _statusBanner.value = "Ionity Local VPN Shield activated (${repo.selectedDns.value.primaryIp})."
            } else {
                _pendingVpnPermissionEvent.value = true
            }
        }
        runCatching { IonityBoostWidgetProvider.updateAllWidgets(ctx) }
    }

    fun toggleAppNetworkBlock(packageName: String) {
        repo.toggleNetworkBlockedApp(packageName)
        if (shieldState.value.isVpnActive) {
            IonityShieldVpnService.startOrReload(ctx, flush = false)
        }
        val count = repo.networkBlockedPackages.value.size
        _statusBanner.value = "Per-App Firewall updated ($count app${if (count == 1) "" else "s"} blocked)."
        refreshAppsAndDiagnostics()
    }

    fun deleteSingleDuplicateGroup(group: DuplicateGroup) {
        viewModelScope.launch {
            val (count, freed) = StorageAndCleanerEngine.removeDuplicateCopies(listOf(group))
            _duplicates.value = _duplicates.value.filterNot { it.sha256 == group.sha256 }
            _statusBanner.value = "Removed $count duplicate copy (${MasterBoostOrchestrator.formatBytes(freed)}) — original kept."
            recomputeDiagnostics()
        }
    }

    fun deleteSingleResidual(item: ResidualFileItem) {
        viewModelScope.launch {
            val (count, freed) = StorageAndCleanerEngine.deleteResidualItems(
                items = listOf(item),
                protectedCachePackages = repo.protectedCachePackages.value
            )
            _residuals.value = _residuals.value.filterNot { it.path == item.path }
            _statusBanner.value = if (count > 0) {
                "Deleted residual ${item.name} (${MasterBoostOrchestrator.formatBytes(freed)})."
            } else {
                "Skipped ${item.name} (protected or inaccessible)."
            }
            recomputeDiagnostics()
        }
    }

    fun deleteSingleLargeFile(item: LargeFileItem) {
        viewModelScope.launch {
            val f = File(item.path)
            if (f.exists() && f.delete()) {
                _largeFiles.value = _largeFiles.value.filterNot { it.path == item.path }
                _statusBanner.value = "Deleted ${item.name} — freed ${MasterBoostOrchestrator.formatBytes(item.sizeBytes)}."
                recomputeDiagnostics()
            } else {
                _statusBanner.value = "Could not delete ${item.name} — grant All-Files Access first."
            }
        }
    }

    fun selectDnsPreset(preset: DnsPreset) {
        repo.setDnsPreset(preset)
        viewModelScope.launch {
            val msg = DnsAndTelemetryEngine.flushDnsCache(preset)
            if (shieldState.value.isVpnActive) {
                IonityShieldVpnService.startOrReload(ctx, flush = true)
            }
            networkEngine.refreshDnsLatencies()
            _statusBanner.value = msg
        }
    }

    fun flushDnsNow() {
        viewModelScope.launch {
            val msg = DnsAndTelemetryEngine.flushDnsCache(repo.selectedDns.value)
            if (shieldState.value.isVpnActive) {
                IonityShieldVpnService.startOrReload(ctx, flush = true)
            }
            networkEngine.refreshDnsLatencies()
            _statusBanner.value = msg
        }
    }

    fun setBlockAllTelemetry(enabled: Boolean) {
        repo.setBlockAllTelemetry(enabled)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx)
        _statusBanner.value = if (enabled) "All 6 telemetry & tracker categories blocked." else "Custom telemetry selection mode active."
    }

    fun toggleTelemetryCategory(category: TelemetryCategory) {
        repo.toggleTelemetryCategory(category)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx)
    }

    fun addCustomBlockedDomain(domain: String) {
        repo.addCustomBlockedDomain(domain)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx)
        _statusBanner.value = "Added custom telemetry/domain block: $domain"
    }

    fun removeCustomBlockedDomain(domain: String) {
        repo.removeCustomBlockedDomain(domain)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx)
    }

    fun toggleNetworkBlackout(enabled: Boolean) {
        repo.setNetworkBlackout(enabled)
        if (enabled) {
            if (VpnService.prepare(ctx) == null) {
                IonityShieldVpnService.startOrReload(ctx, flush = true)
                _statusBanner.value = "TOTAL NETWORK BLACKOUT ENGAGED: all outbound IPv4/IPv6 traffic dropped."
            } else {
                _pendingVpnPermissionEvent.value = true
            }
        } else if (shieldState.value.isVpnActive) {
            IonityShieldVpnService.startOrReload(ctx, flush = true)
            _statusBanner.value = "Network Blackout disengaged — normal fast DNS Shield restored."
        }
    }

    fun toggleGnssShield(enabled: Boolean) {
        repo.setGnssShield(enabled)
        if (enabled && AndroidCompatAuditor.isRootAvailable()) {
            AndroidCompatAuditor.runPrivilegedShell("settings put secure location_mode 0")
        }
        if (shieldState.value.isVpnActive) {
            IonityShieldVpnService.startOrReload(ctx, flush = true)
        }
        _statusBanner.value = if (enabled) {
            "GNSS & A-GPS/SUPL Shield armed: satellite assist servers blocked. Tap 'Location Settings' to toggle hardware GPS off."
        } else {
            "GNSS Shield disabled."
        }
    }

    fun setAppSleepState(packageName: String, state: AppSleepState) {
        repo.setAppSleepState(packageName, state)
        refreshAppsAndDiagnostics()
    }

    fun toggleCacheProtected(packageName: String) {
        repo.toggleCacheProtected(packageName)
        refreshAppsAndDiagnostics()
    }

    fun stopUnneededProcessesAndSleep() {
        viewModelScope.launch {
            val outcome = MemoryAndProcessEngine.optimizeMemoryAndSleepApps(ctx, _managedApps.value, repo)
            if (outcome.packagesForAccessibilityQueue.isNotEmpty() && AndroidCompatAuditor.isAccessibilityActive(ctx)) {
                IonityAutomationAccessibilityService.enqueueBatch(
                    outcome.packagesForAccessibilityQueue,
                    IonityAutomationAccessibilityService.QueueMode.FORCE_STOP
                )
            }
            _statusBanner.value = outcome.summary
            refreshAppsAndDiagnostics()
        }
    }

    fun scanAllStorage() {
        if (_isScanningStorage.value) return
        viewModelScope.launch {
            _isScanningStorage.value = true
            _statusBanner.value = "Scanning SHA-256 duplicates, uninstalled app leftovers & large files..."
            _duplicates.value = StorageAndCleanerEngine.scanDuplicateFiles()
            _residuals.value = StorageAndCleanerEngine.scanResidualAndLeftoverFiles(
                context = ctx,
                protectedCachePackages = repo.protectedCachePackages.value
            )
            _largeFiles.value = StorageAndCleanerEngine.scanLargeFiles()
            _isScanningStorage.value = false
            val dupBytes = _duplicates.value.sumOf { it.reclaimableBytes }
            val resBytes = _residuals.value.sumOf { it.sizeBytes }
            _statusBanner.value = "Scan complete: ${_duplicates.value.size} duplicate groups (${MasterBoostOrchestrator.formatBytes(dupBytes)}) · ${_residuals.value.size} residual items (${MasterBoostOrchestrator.formatBytes(resBytes)})."
            recomputeDiagnostics()
        }
    }

    fun deleteAllDuplicates() {
        viewModelScope.launch {
            val (count, freed) = StorageAndCleanerEngine.removeDuplicateCopies(_duplicates.value)
            _duplicates.value = StorageAndCleanerEngine.scanDuplicateFiles()
            _statusBanner.value = "Removed $count duplicate file copies, freed ${MasterBoostOrchestrator.formatBytes(freed)} (originals preserved)."
            recomputeDiagnostics()
        }
    }

    fun deleteAllResiduals() {
        viewModelScope.launch {
            val (count, freed) = StorageAndCleanerEngine.deleteResidualItems(
                items = _residuals.value,
                protectedCachePackages = repo.protectedCachePackages.value
            )
            _residuals.value = StorageAndCleanerEngine.scanResidualAndLeftoverFiles(
                context = ctx,
                protectedCachePackages = repo.protectedCachePackages.value
            )
            _statusBanner.value = "Removed $count leftover/junk items, freed ${MasterBoostOrchestrator.formatBytes(freed)}."
            recomputeDiagnostics()
        }
    }

    fun runStorageTrimNow() {
        viewModelScope.launch {
            val msg = StorageAndCleanerEngine.runStorageTrim(ctx, repo.protectedCachePackages.value)
            repo.recordTrimNow()
            _statusBanner.value = msg
        }
    }

    fun toggleSmartPowerSaver(enabled: Boolean) {
        _statusBanner.value = PowerAndDiagnosticsEngine.applyZeroThrottlePowerProfile(enabled, repo)
    }

    fun toggleGameFocusTurbo(enabled: Boolean) {
        if (enabled) {
            repo.setDnsPreset(DnsPreset.CLOUDFLARE_SPEED)
            if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx, flush = true)
        }
        _statusBanner.value = PowerAndDiagnosticsEngine.applyGameFocusTurbo(ctx, enabled, repo)
    }

    fun selectAnimationPreset(preset: AnimationPreset) {
        _statusBanner.value = PowerAndDiagnosticsEngine.applyAnimationPreset(preset, repo)
    }

    fun updateChargeGuard(enabled: Boolean, limit: Int) {
        repo.setChargeGuard(enabled, limit)
        _statusBanner.value = if (enabled) "Battery Charge Guard armed at $limit%." else "Battery Charge Guard paused."
    }

    fun updateAutoScheduler(enabled: Boolean, hours: Int) {
        repo.setAutoSchedule(enabled, hours)
        AutoBoostWorker.syncSchedule(ctx, enabled, hours)
        _statusBanner.value = if (enabled) "Auto-Boost scheduled every ${hours}h via WorkManager." else "Auto-Boost schedule paused."
    }

    fun scrubClipboardNow() {
        _statusBanner.value = PowerAndDiagnosticsEngine.scrubClipboard(ctx)
    }

    fun scrubPhotoExifNow() {
        viewModelScope.launch {
            _statusBanner.value = "Scrubbing GPS & device EXIF tags from JPEG photos..."
            val (scanned, scrubbed) = StorageAndCleanerEngine.scrubPhotoExifMetadata()
            _statusBanner.value = "Privacy Scrubber: checked $scanned photos, stripped EXIF metadata from $scrubbed files."
        }
    }

    fun runBrandNewFlush() {
        viewModelScope.launch {
            _statusBanner.value = "Running Brand-New Flush (zero personal data loss)..."
            val dns = DnsAndTelemetryEngine.flushDnsCache(repo.selectedDns.value)
            val clip = PowerAndDiagnosticsEngine.scrubClipboard(ctx)
            val trim = StorageAndCleanerEngine.runStorageTrim(ctx, repo.protectedCachePackages.value)
            val res = StorageAndCleanerEngine.scanResidualAndLeftoverFiles(ctx, repo.protectedCachePackages.value)
            val (delCount, freed) = StorageAndCleanerEngine.deleteResidualItems(
                res.filter { it.category != "Uninstalled App Leftover" },
                repo.protectedCachePackages.value
            )
            MemoryAndProcessEngine.optimizeMemoryAndSleepApps(ctx, _managedApps.value, repo)
            if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx, flush = true)
            repo.recordBoostNow()
            _statusBanner.value = "Brand-New Flush Complete: $delCount temp/cache files (${MasterBoostOrchestrator.formatBytes(freed)}), $clip $dns $trim"
            refreshAppsAndDiagnostics()
        }
    }

    fun runDiagnosticsAndAutoRepair() {
        viewModelScope.launch {
            recomputeDiagnostics()
            val fixable = _diagnostics.value.filter { !it.isFixed }
            if (fixable.isEmpty()) {
                _statusBanner.value = "Diagnostics Passed: All subsystems nominal."
                return@launch
            }
            runOneTapMasterBoost()
        }
    }

    fun runBenchmark(label: String) {
        if (_isBenchmarking.value) return
        viewModelScope.launch {
            _isBenchmarking.value = true
            _statusBanner.value = "Running CPU + RAM + Storage R/W + DNS benchmark..."
            val result = PowerAndDiagnosticsEngine.runMicroBenchmark(ctx, label)
            repo.appendBenchmark(result)
            _isBenchmarking.value = false
            _statusBanner.value = "Benchmark ($label) Score: ${result.overallScore}/1000 · Read ${"%.0f".format(result.storageReadMbPerSec)} MB/s · DNS ${result.dnsLatencyMs} ms."
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        _statusBanner.value = "Copied to clipboard: $label"
    }

    fun refreshNetworkStatsNow() {
        viewModelScope.launch {
            networkEngine.refreshDnsLatencies()
            _topNetworkApps.value = networkEngine.queryTopNetworkApps()
            _network.value = networkEngine.sampleSnapshot()
        }
    }
}
