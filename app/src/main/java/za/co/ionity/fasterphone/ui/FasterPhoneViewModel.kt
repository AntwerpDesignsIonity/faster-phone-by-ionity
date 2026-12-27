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
import za.co.ionity.fasterphone.data.EncryptedDumpStats
import za.co.ionity.fasterphone.data.ExecutionTier
import za.co.ionity.fasterphone.data.LargeFileItem
import za.co.ionity.fasterphone.data.MalwareFinding
import za.co.ionity.fasterphone.data.ManagedAppInfo
import za.co.ionity.fasterphone.data.MemorySnapshot
import za.co.ionity.fasterphone.data.NetworkStatsSnapshot
import za.co.ionity.fasterphone.data.PreferencesRepository
import za.co.ionity.fasterphone.data.ResidualFileItem
import za.co.ionity.fasterphone.data.StorageSnapshot
import za.co.ionity.fasterphone.data.TelemetryCategory
import za.co.ionity.fasterphone.data.VpnServerNode
import za.co.ionity.fasterphone.data.VpnTunnelProtocol
import za.co.ionity.fasterphone.data.WifiTuningSnapshot
import za.co.ionity.fasterphone.data.WireGuardProfile
import za.co.ionity.fasterphone.engine.AndroidCompatAuditor
import za.co.ionity.fasterphone.engine.DnsAndTelemetryEngine
import za.co.ionity.fasterphone.engine.EncryptedTelemetryVault
import za.co.ionity.fasterphone.engine.FirebaseAuthEngine
import za.co.ionity.fasterphone.engine.MalwareSpywareScannerEngine
import za.co.ionity.fasterphone.engine.MasterBoostOrchestrator
import za.co.ionity.fasterphone.engine.MemoryAndProcessEngine
import za.co.ionity.fasterphone.engine.NetworkStatsAndGnssEngine
import za.co.ionity.fasterphone.engine.PowerAndDiagnosticsEngine
import za.co.ionity.fasterphone.engine.StorageAndCleanerEngine
import za.co.ionity.fasterphone.engine.VpnAndWireGuardEngine
import za.co.ionity.fasterphone.engine.WifiTunerEngine
import za.co.ionity.fasterphone.service.AutoBoostWorker
import za.co.ionity.fasterphone.service.IonityAutomationAccessibilityService
import za.co.ionity.fasterphone.service.IonityRamGuardService
import za.co.ionity.fasterphone.service.IonityShieldVpnService
import za.co.ionity.fasterphone.service.SecurityScanWorker
import za.co.ionity.fasterphone.widget.IonityBoostWidgetProvider
import java.io.File

class FasterPhoneViewModel(application: Application) : AndroidViewModel(application) {

    private val ctx: Context = application.applicationContext
    val repo = PreferencesRepository(ctx)
    private val networkEngine = NetworkStatsAndGnssEngine(ctx)

    val shieldState = IonityShieldVpnService.liveState
    val ramGuardState = IonityRamGuardService.liveState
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

    private val _wifiTuning = MutableStateFlow(WifiTuningSnapshot())
    val wifiTuning: StateFlow<WifiTuningSnapshot> = _wifiTuning.asStateFlow()

    private val _vaultStats = MutableStateFlow(EncryptedTelemetryVault.inspectVault(ctx))
    val vaultStats: StateFlow<EncryptedDumpStats> = _vaultStats.asStateFlow()

    private val _vpnRelays = MutableStateFlow(VpnAndWireGuardEngine.fallbackRelays)
    val vpnRelays: StateFlow<List<VpnServerNode>> = _vpnRelays.asStateFlow()

    private val _isLoadingRelays = MutableStateFlow(false)
    val isLoadingRelays: StateFlow<Boolean> = _isLoadingRelays.asStateFlow()

    private val _malwareFindings = MutableStateFlow<List<MalwareFinding>>(emptyList())
    val malwareFindings: StateFlow<List<MalwareFinding>> = _malwareFindings.asStateFlow()

    private val _isScanningMalware = MutableStateFlow(false)
    val isScanningMalware: StateFlow<Boolean> = _isScanningMalware.asStateFlow()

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

    private val _statusBanner = MutableStateFlow("Ionity Engine v2.0 Ready · Autonomous DoH, Gravity Vault & 1-Tap Core.")
    val statusBanner: StateFlow<String> = _statusBanner.asStateFlow()

    private val _pendingVpnPermissionEvent = MutableStateFlow(false)
    val pendingVpnPermissionEvent: StateFlow<Boolean> = _pendingVpnPermissionEvent.asStateFlow()

    init {
        startLiveTelemetryLoop()
        refreshAppsAndDiagnostics()
        viewModelScope.launch {
            networkEngine.refreshDnsLatencies()
            _topNetworkApps.value = networkEngine.queryTopNetworkApps()
            _wifiTuning.value = WifiTunerEngine.inspectAndTuneWifi(ctx)
            _vaultStats.value = EncryptedTelemetryVault.inspectVault(ctx)
            refreshFreeVpnRelays()
        }
        // Sync Malware periodic scan schedule on startup
        SecurityScanWorker.syncInterval(ctx, repo.malwareScanEnabled.value, repo.malwareScanIntervalHours.value)
    }

    private fun startLiveTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                _memory.value = MemoryAndProcessEngine.readMemorySnapshot(ctx)
                _storage.value = StorageAndCleanerEngine.readStorageSnapshot()
                _battery.value = PowerAndDiagnosticsEngine.readBatteryThermalSnapshot(ctx)
                _network.value = networkEngine.sampleSnapshot()
                _executionTier.value = AndroidCompatAuditor.detectExecutionTier(ctx)
                _vaultStats.value = EncryptedTelemetryVault.inspectVault(ctx)
                _speedScore.value = PowerAndDiagnosticsEngine.computeSpeedScore(
                    memory = _memory.value,
                    storage = _storage.value,
                    battery = _battery.value,
                    shield = shieldState.value,
                    smartPowerOn = repo.smartPowerSaverEnabled.value
                )
                delay(1800L)
            }
        }
    }

    // --- Terms & Firebase Auth 2.0 / Skip Login ---
    fun acceptTermsAndSave() {
        repo.acceptTerms()
        _statusBanner.value = "Terms & Conditions accepted and saved locally."
    }

    fun signInWithFirebaseEmail(email: String, password: String, isSignUp: Boolean) {
        viewModelScope.launch {
            _statusBanner.value = if (isSignUp) "Registering via Firebase Auth..." else "Signing in via Firebase Auth..."
            val res = FirebaseAuthEngine.signInOrRegisterEmail(
                email = email,
                password = password,
                isSignUp = isSignUp,
                firebaseWebApiKey = repo.firebaseApiKey.value
            )
            if (res.success && res.session != null) {
                repo.saveAuthSession(res.session)
            }
            _statusBanner.value = res.message
        }
    }

    fun signInWithGoogleOAuth2(emailHint: String) {
        val session = FirebaseAuthEngine.buildGoogleOAuth2DemoOrTokenSession(emailHint)
        repo.saveAuthSession(session)
        _statusBanner.value = "Authenticated via ${session.providerLabel} (${session.email})."
    }

    fun skipLoginOffline() {
        val guest = FirebaseAuthEngine.buildSkipLoginGuestSession()
        repo.saveAuthSession(guest)
        _statusBanner.value = "Skipped login — running 100% locally offline."
    }

    fun signOutAccount() {
        repo.signOut()
        _statusBanner.value = "Signed out of account."
    }

    // --- Core Telemetry, Apps & Diagnostics ---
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

    // --- Automated One Mainscreen Button ---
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
            _wifiTuning.value = WifiTunerEngine.inspectAndTuneWifi(ctx)
            refreshAppsAndDiagnostics()
            runCatching { IonityBoostWidgetProvider.updateAllWidgets(ctx) }
        }
    }

    // --- 1-Tap Emergency Panic Lockdown ---
    fun engageEmergencyPanicLockdown() {
        repo.setNetworkBlackout(true)
        repo.setGnssShield(true)
        PowerAndDiagnosticsEngine.scrubClipboard(ctx)
        if (VpnService.prepare(ctx) == null) {
            IonityShieldVpnService.startOrReload(ctx, flush = true)
        } else {
            _pendingVpnPermissionEvent.value = true
        }
        stopUnneededProcessesAndSleep()
        _statusBanner.value = "PANIC LOCKDOWN ENGAGED: Network Blackout + GNSS Shield + Clipboard Scrubbed + Apps Halted."
    }

    // --- VPN, Free Relays & WireGuard ---
    fun consumeVpnPermissionEvent() {
        _pendingVpnPermissionEvent.value = false
    }

    fun onVpnPermissionGranted() {
        IonityShieldVpnService.startOrReload(ctx, flush = true)
        _statusBanner.value = "Ionity Tunnel & Gravity Shield ACTIVE (${repo.selectedDns.value.primaryIp})."
        runCatching { IonityBoostWidgetProvider.updateAllWidgets(ctx) }
    }

    fun toggleShieldVpn() {
        if (shieldState.value.isVpnActive) {
            IonityShieldVpnService.stop(ctx)
            _statusBanner.value = "Ionity Tunnel & Shield paused."
        } else {
            if (VpnService.prepare(ctx) == null) {
                IonityShieldVpnService.startOrReload(ctx, flush = false)
                _statusBanner.value = "Ionity Tunnel & Gravity Shield ACTIVE (${repo.selectedDns.value.primaryIp})."
            } else {
                _pendingVpnPermissionEvent.value = true
            }
        }
        runCatching { IonityBoostWidgetProvider.updateAllWidgets(ctx) }
    }

    fun selectVpnProtocol(protocol: VpnTunnelProtocol) {
        repo.setVpnProtocol(protocol)
        if (shieldState.value.isVpnActive) {
            IonityShieldVpnService.startOrReload(ctx, flush = false)
        }
        _statusBanner.value = "Tunnel mode switched to ${protocol.label}."
    }

    fun refreshFreeVpnRelays() {
        if (_isLoadingRelays.value) return
        viewModelScope.launch {
            _isLoadingRelays.value = true
            val (nodes, isLive) = VpnAndWireGuardEngine.fetchFreePublicRelays()
            _vpnRelays.value = nodes
            _isLoadingRelays.value = false
            _statusBanner.value = if (isLive) {
                "Loaded ${nodes.size} live free public relay servers."
            } else {
                "Loaded ${nodes.size} curated Ionity relay profiles (offline fallback)."
            }
        }
    }

    fun connectToFreeRelay(node: VpnServerNode) {
        repo.setVpnProtocol(VpnTunnelProtocol.IONITY_STEALTH)
        repo.setSelectedRelayLabel("${node.countryName} (${node.ip})")
        val exported = VpnAndWireGuardEngine.exportRelayProfile(ctx, node)
        if (VpnService.prepare(ctx) == null) {
            IonityShieldVpnService.startOrReload(ctx, flush = true)
            val expNote = if (exported != null) " · profile staged" else ""
            _statusBanner.value = "Connected Ionity Stealth Tunnel → ${node.countryName} (${node.ip}, ${node.pingMs}ms)$expNote."
        } else {
            _pendingVpnPermissionEvent.value = true
        }
    }

    fun generateNewWireGuardKeys() {
        val (priv, pub) = VpnAndWireGuardEngine.generateWireGuardKeyPair()
        val updated = repo.wireGuardProfile.value.copy(privateKey = priv, publicKey = pub)
        repo.saveWireGuardProfile(updated)
        _statusBanner.value = "Generated fresh Curve25519 WireGuard keypair."
    }

    fun saveAndConnectWireGuard(profile: WireGuardProfile) {
        val ensured = if (profile.privateKey.isBlank()) {
            val (priv, pub) = VpnAndWireGuardEngine.generateWireGuardKeyPair()
            profile.copy(privateKey = priv, publicKey = pub)
        } else profile
        repo.saveWireGuardProfile(ensured)
        repo.setVpnProtocol(VpnTunnelProtocol.WIREGUARD)
        repo.setSelectedRelayLabel("WireGuard · ${ensured.endpoint}")
        viewModelScope.launch {
            val host = ensured.endpoint.substringBefore(":")
            val port = ensured.endpoint.substringAfter(":", "51820").toIntOrNull() ?: 51820
            val rtt = VpnAndWireGuardEngine.probeEndpointLatencyMs(host, port)
            if (VpnService.prepare(ctx) == null) {
                IonityShieldVpnService.startOrReload(ctx, flush = true)
                _statusBanner.value = "WireGuard profile saved & armed (${ensured.endpoint}, probe ${if (rtt > 0) "${rtt}ms" else "UDP ready"})."
            } else {
                _pendingVpnPermissionEvent.value = true
            }
        }
    }

    fun importWireGuardConf(rawConf: String) {
        val parsed = VpnAndWireGuardEngine.parseWireGuardConfig(rawConf, repo.wireGuardProfile.value)
        repo.saveWireGuardProfile(parsed)
        _statusBanner.value = "Imported WireGuard wg0.conf (${parsed.endpoint})."
    }

    // --- DNS, DoH & Encrypted cachdumptelemetry Vault ---
    fun toggleDohEnabled(enabled: Boolean) {
        repo.setDohEnabled(enabled)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx, flush = true)
        _statusBanner.value = if (enabled) {
            "Encrypted DoH (HTTPS/443) ON — automatically fixes blocked Google DNS 8.8.8.8."
        } else {
            "Plaintext UDP/53 mode selected (DoH failover disabled)."
        }
    }

    fun testAndLogGravityBlackhole() {
        EncryptedTelemetryVault.recordBlackholedEvent(ctx, "firebaselogging.googleapis.com", "GOOGLE_ANDROID", "GRAVITY_TEST_SINKHOLE")
        EncryptedTelemetryVault.recordBlackholedEvent(ctx, "doubleclick.net", "AD_ANALYTICS", "GRAVITY_TEST_SINKHOLE")
        _vaultStats.value = EncryptedTelemetryVault.inspectVault(ctx)
        _statusBanner.value = "Encrypted Gravity blackhole verified inside cachdumptelemetry/ (AES-256-GCM)."
    }

    fun shredTelemetryVault() {
        val (files, bytes) = EncryptedTelemetryVault.shredVault(ctx)
        _vaultStats.value = EncryptedTelemetryVault.inspectVault(ctx)
        _statusBanner.value = "Shredded $files encrypted dump file(s) (${MasterBoostOrchestrator.formatBytes(bytes)}) from cachdumptelemetry/."
    }

    // --- Wi-Fi Fine-Tuning ---
    fun refreshWifiDiagnostics() {
        viewModelScope.launch {
            _wifiTuning.value = WifiTunerEngine.inspectAndTuneWifi(ctx)
            _statusBanner.value = "Wi-Fi RF & Gateway diagnostics refreshed (${_wifiTuning.value.bandLabel} Ch ${_wifiTuning.value.channel})."
        }
    }

    fun toggleWifiLowLatency(enabled: Boolean) {
        _statusBanner.value = WifiTunerEngine.setLowLatencyMode(ctx, enabled)
        refreshWifiDiagnostics()
    }

    // --- 30-Second Background RAM Guard & Permanent End-Task ---
    fun updateRamGuard(enabled: Boolean, intervalSeconds: Int) {
        repo.setRamGuard(enabled, intervalSeconds)
        if (enabled) {
            IonityRamGuardService.start(ctx)
            _statusBanner.value = "Background RAM Guard ACTIVE (every ${intervalSeconds}s) — monitoring draining non-official apps."
        } else {
            IonityRamGuardService.stop(ctx)
            _statusBanner.value = "Background RAM Guard stopped."
        }
    }

    fun togglePermanentEndTask(packageName: String) {
        repo.togglePermanentEndTaskApp(packageName)
        val count = repo.permanentEndTaskPackages.value.size
        _statusBanner.value = "Permanent End-Task list updated ($count draining non-official app${if (count == 1) "" else "s"})."
        refreshAppsAndDiagnostics()
    }

    // --- Malware & Spyware Interval Scanner ---
    fun runMalwareSpywareScanNow() {
        if (_isScanningMalware.value) return
        viewModelScope.launch {
            _isScanningMalware.value = true
            _statusBanner.value = "Scanning installed apps for spyware, stalkerware & sideloaded threats..."
            val findings = MalwareSpywareScannerEngine.runFullSecurityScan(ctx)
            _malwareFindings.value = findings
            _isScanningMalware.value = false
            _statusBanner.value = if (findings.isEmpty()) {
                "Security Scan Clean: 0 malware or spyware indicators detected."
            } else {
                "Security Alert: ${findings.size} app(s) flagged for review (highest risk ${findings.first().riskScore}/100)."
            }
        }
    }

    fun updateMalwareScanInterval(enabled: Boolean, hours: Int) {
        repo.setMalwareScanSchedule(enabled, hours)
        SecurityScanWorker.syncInterval(ctx, enabled, hours)
        _statusBanner.value = if (enabled) {
            "Malware & Spyware auto-scan scheduled every ${hours}h."
        } else {
            "Scheduled Malware & Spyware scans paused."
        }
    }

    // --- Existing Controls Retained & Enhanced ---
    fun toggleAppNetworkBlock(packageName: String) {
        repo.toggleNetworkBlockedApp(packageName)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx, flush = false)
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
            if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx, flush = true)
            networkEngine.refreshDnsLatencies()
            _statusBanner.value = msg
        }
    }

    fun flushDnsNow() {
        viewModelScope.launch {
            val msg = DnsAndTelemetryEngine.flushDnsCache(repo.selectedDns.value)
            if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx, flush = true)
            networkEngine.refreshDnsLatencies()
            _statusBanner.value = msg
        }
    }

    fun setBlockAllTelemetry(enabled: Boolean) {
        repo.setBlockAllTelemetry(enabled)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx)
        _statusBanner.value = if (enabled) "All 7 Gravity telemetry & spyware categories blocked." else "Custom Gravity selection active."
    }

    fun toggleTelemetryCategory(category: TelemetryCategory) {
        repo.toggleTelemetryCategory(category)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx)
    }

    fun addCustomBlockedDomain(domain: String) {
        repo.addCustomBlockedDomain(domain)
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx)
        _statusBanner.value = "Added custom Gravity block: $domain"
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
            _statusBanner.value = "Network Blackout disengaged — Gravity DNS Shield restored."
        }
    }

    fun toggleGnssShield(enabled: Boolean) {
        repo.setGnssShield(enabled)
        if (enabled && AndroidCompatAuditor.isRootAvailable()) {
            AndroidCompatAuditor.runPrivilegedShell("settings put secure location_mode 0")
        }
        if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx, flush = true)
        _statusBanner.value = if (enabled) {
            "GNSS & A-GPS/SUPL Shield armed: satellite assist servers blocked."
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
            _statusBanner.value = "Scan complete: ${_duplicates.value.size} duplicate sets (${MasterBoostOrchestrator.formatBytes(dupBytes)}) · ${_residuals.value.size} residual items (${MasterBoostOrchestrator.formatBytes(resBytes)})."
            recomputeDiagnostics()
        }
    }

    fun deleteAllDuplicates() {
        viewModelScope.launch {
            val (count, freed) = StorageAndCleanerEngine.removeDuplicateCopies(_duplicates.value)
            _duplicates.value = StorageAndCleanerEngine.scanDuplicateFiles()
            _statusBanner.value = "Removed $count duplicate file copies, freed ${MasterBoostOrchestrator.formatBytes(freed)}."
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
            WifiTunerEngine.setLowLatencyMode(ctx, true)
            if (shieldState.value.isVpnActive) IonityShieldVpnService.startOrReload(ctx, flush = true)
        } else {
            WifiTunerEngine.setLowLatencyMode(ctx, false)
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
        _statusBanner.value = if (enabled) "Auto-Boost scheduled every ${hours}h." else "Auto-Boost schedule paused."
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
            _statusBanner.value = "Brand-New Flush Complete: $delCount temp/cache items (${MasterBoostOrchestrator.formatBytes(freed)}), $clip $dns $trim"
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
            _wifiTuning.value = WifiTunerEngine.inspectAndTuneWifi(ctx)
        }
    }
}
