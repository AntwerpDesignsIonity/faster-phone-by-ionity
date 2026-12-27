package za.co.ionity.fasterphone.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // First-Load Terms & Conditions Gate (saved permanently on accept)
    private val _termsAccepted = MutableStateFlow(prefs.getBoolean(KEY_TERMS_ACCEPTED, false))
    val termsAccepted: StateFlow<Boolean> = _termsAccepted.asStateFlow()

    private val _termsAcceptedAt = MutableStateFlow(prefs.getLong(KEY_TERMS_ACCEPTED_AT, 0L))
    val termsAcceptedAt: StateFlow<Long> = _termsAcceptedAt.asStateFlow()

    // Firebase Auth 2.0 / Skip Login Session
    private val _authSession = MutableStateFlow(loadAuthSession())
    val authSession: StateFlow<AuthSessionState> = _authSession.asStateFlow()

    private val _firebaseApiKey = MutableStateFlow(prefs.getString(KEY_FIREBASE_API_KEY, "").orEmpty())
    val firebaseApiKey: StateFlow<String> = _firebaseApiKey.asStateFlow()

    // DNS, DoH & Telemetry Gravity
    private val _selectedDns = MutableStateFlow(loadDnsPreset())
    val selectedDns: StateFlow<DnsPreset> = _selectedDns.asStateFlow()

    private val _dohEnabled = MutableStateFlow(prefs.getBoolean(KEY_DOH_ENABLED, true))
    val dohEnabled: StateFlow<Boolean> = _dohEnabled.asStateFlow()

    private val _blockAllTelemetry = MutableStateFlow(prefs.getBoolean(KEY_BLOCK_ALL_TELEMETRY, true))
    val blockAllTelemetry: StateFlow<Boolean> = _blockAllTelemetry.asStateFlow()

    private val _enabledTelemetryCategories = MutableStateFlow(loadTelemetryCategories())
    val enabledTelemetryCategories: StateFlow<Set<TelemetryCategory>> = _enabledTelemetryCategories.asStateFlow()

    private val _customBlockedDomains = MutableStateFlow(loadStringSet(KEY_CUSTOM_DOMAINS))
    val customBlockedDomains: StateFlow<Set<String>> = _customBlockedDomains.asStateFlow()

    // Cache Protector, Sleep, Deep Sleep, Per-App Firewall & Permanent End-Task Drainers
    private val _protectedCachePackages = MutableStateFlow(loadStringSet(KEY_PROTECTED_CACHE))
    val protectedCachePackages: StateFlow<Set<String>> = _protectedCachePackages.asStateFlow()

    private val _protectedAppPackages = MutableStateFlow(loadStringSet(KEY_PROTECTED_APPS))
    val protectedAppPackages: StateFlow<Set<String>> = _protectedAppPackages.asStateFlow()

    private val _deepSleepPackages = MutableStateFlow(loadStringSet(KEY_DEEP_SLEEP_APPS))
    val deepSleepPackages: StateFlow<Set<String>> = _deepSleepPackages.asStateFlow()

    private val _sleepPackages = MutableStateFlow(loadStringSet(KEY_SLEEP_APPS))
    val sleepPackages: StateFlow<Set<String>> = _sleepPackages.asStateFlow()

    private val _networkBlockedPackages = MutableStateFlow(loadStringSet(KEY_NET_BLOCKED_APPS))
    val networkBlockedPackages: StateFlow<Set<String>> = _networkBlockedPackages.asStateFlow()

    private val _permanentEndTaskPackages = MutableStateFlow(loadStringSet(KEY_PERM_END_TASK))
    val permanentEndTaskPackages: StateFlow<Set<String>> = _permanentEndTaskPackages.asStateFlow()

    // Network Blackout, GNSS Shield, VPN Protocol & WireGuard Profile
    private val _networkBlackoutEnabled = MutableStateFlow(prefs.getBoolean(KEY_NET_BLACKOUT, false))
    val networkBlackoutEnabled: StateFlow<Boolean> = _networkBlackoutEnabled.asStateFlow()

    private val _gnssShieldEnabled = MutableStateFlow(prefs.getBoolean(KEY_GNSS_SHIELD, false))
    val gnssShieldEnabled: StateFlow<Boolean> = _gnssShieldEnabled.asStateFlow()

    private val _vpnProtocol = MutableStateFlow(loadVpnProtocol())
    val vpnProtocol: StateFlow<VpnTunnelProtocol> = _vpnProtocol.asStateFlow()

    private val _selectedRelayLabel = MutableStateFlow(prefs.getString(KEY_SELECTED_RELAY, "Local Ionity Gravity Shield").orEmpty())
    val selectedRelayLabel: StateFlow<String> = _selectedRelayLabel.asStateFlow()

    private val _wireGuardProfile = MutableStateFlow(loadWireGuardProfile())
    val wireGuardProfile: StateFlow<WireGuardProfile> = _wireGuardProfile.asStateFlow()

    // 30s Background RAM Guard & Malware Scan Intervals
    private val _ramGuardEnabled = MutableStateFlow(prefs.getBoolean(KEY_RAM_GUARD_ENABLED, false))
    val ramGuardEnabled: StateFlow<Boolean> = _ramGuardEnabled.asStateFlow()

    private val _ramGuardIntervalSeconds = MutableStateFlow(prefs.getInt(KEY_RAM_GUARD_INTERVAL_SEC, 30))
    val ramGuardIntervalSeconds: StateFlow<Int> = _ramGuardIntervalSeconds.asStateFlow()

    private val _malwareScanEnabled = MutableStateFlow(prefs.getBoolean(KEY_MALWARE_SCAN_ENABLED, true))
    val malwareScanEnabled: StateFlow<Boolean> = _malwareScanEnabled.asStateFlow()

    private val _malwareScanIntervalHours = MutableStateFlow(prefs.getInt(KEY_MALWARE_SCAN_HOURS, 12))
    val malwareScanIntervalHours: StateFlow<Int> = _malwareScanIntervalHours.asStateFlow()

    // Power, Game Turbo, Animations, Charge Guard, Scheduler, Benchmarks
    private val _smartPowerSaverEnabled = MutableStateFlow(prefs.getBoolean(KEY_SMART_POWER, false))
    val smartPowerSaverEnabled: StateFlow<Boolean> = _smartPowerSaverEnabled.asStateFlow()

    private val _gameTurboEnabled = MutableStateFlow(prefs.getBoolean(KEY_GAME_TURBO, false))
    val gameTurboEnabled: StateFlow<Boolean> = _gameTurboEnabled.asStateFlow()

    private val _animationPreset = MutableStateFlow(loadAnimationPreset())
    val animationPreset: StateFlow<AnimationPreset> = _animationPreset.asStateFlow()

    private val _chargeGuardLimit = MutableStateFlow(prefs.getInt(KEY_CHARGE_GUARD_LIMIT, 80))
    val chargeGuardLimit: StateFlow<Int> = _chargeGuardLimit.asStateFlow()

    private val _chargeGuardEnabled = MutableStateFlow(prefs.getBoolean(KEY_CHARGE_GUARD_ENABLED, true))
    val chargeGuardEnabled: StateFlow<Boolean> = _chargeGuardEnabled.asStateFlow()

    private val _autoScheduleEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SCHEDULE, false))
    val autoScheduleEnabled: StateFlow<Boolean> = _autoScheduleEnabled.asStateFlow()

    private val _autoScheduleHours = MutableStateFlow(prefs.getInt(KEY_AUTO_SCHEDULE_HOURS, 12))
    val autoScheduleHours: StateFlow<Int> = _autoScheduleHours.asStateFlow()

    private val _lastBoostTimestamp = MutableStateFlow(prefs.getLong(KEY_LAST_BOOST_TS, 0L))
    val lastBoostTimestamp: StateFlow<Long> = _lastBoostTimestamp.asStateFlow()

    private val _lastTrimTimestamp = MutableStateFlow(prefs.getLong(KEY_LAST_TRIM_TS, 0L))
    val lastTrimTimestamp: StateFlow<Long> = _lastTrimTimestamp.asStateFlow()

    private val _benchmarkHistory = MutableStateFlow(loadBenchmarks())
    val benchmarkHistory: StateFlow<List<BenchmarkResult>> = _benchmarkHistory.asStateFlow()

    fun acceptTerms() {
        val now = System.currentTimeMillis()
        prefs.edit()
            .putBoolean(KEY_TERMS_ACCEPTED, true)
            .putLong(KEY_TERMS_ACCEPTED_AT, now)
            .apply()
        _termsAccepted.value = true
        _termsAcceptedAt.value = now
    }

    fun saveAuthSession(session: AuthSessionState) {
        prefs.edit()
            .putBoolean(KEY_AUTH_SIGNED_IN, session.isSignedIn)
            .putBoolean(KEY_AUTH_SKIPPED, session.isSkippedGuest)
            .putString(KEY_AUTH_PROVIDER, session.providerLabel)
            .putString(KEY_AUTH_EMAIL, session.email)
            .putString(KEY_AUTH_NAME, session.displayName)
            .putString(KEY_AUTH_UID, session.uid)
            .apply()
        _authSession.value = session
    }

    fun signOut() {
        saveAuthSession(AuthSessionState())
    }

    fun setFirebaseApiKey(key: String) {
        val clean = key.trim()
        prefs.edit().putString(KEY_FIREBASE_API_KEY, clean).apply()
        _firebaseApiKey.value = clean
    }

    fun setDnsPreset(preset: DnsPreset) {
        prefs.edit().putString(KEY_DNS_PRESET, preset.id).apply()
        _selectedDns.value = preset
    }

    fun setDohEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DOH_ENABLED, enabled).apply()
        _dohEnabled.value = enabled
    }

    fun setBlockAllTelemetry(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_ALL_TELEMETRY, enabled).apply()
        _blockAllTelemetry.value = enabled
        if (enabled) {
            val all = TelemetryCategory.entries.toSet()
            prefs.edit().putStringSet(KEY_TELEMETRY_CATS, all.map { it.id }.toSet()).apply()
            _enabledTelemetryCategories.value = all
        }
    }

    fun toggleTelemetryCategory(category: TelemetryCategory) {
        val next = _enabledTelemetryCategories.value.toMutableSet()
        if (!next.add(category)) next.remove(category)
        prefs.edit().putStringSet(KEY_TELEMETRY_CATS, next.map { it.id }.toSet()).apply()
        _enabledTelemetryCategories.value = next
        val allEnabled = next.size == TelemetryCategory.entries.size
        prefs.edit().putBoolean(KEY_BLOCK_ALL_TELEMETRY, allEnabled).apply()
        _blockAllTelemetry.value = allEnabled
    }

    fun addCustomBlockedDomain(domain: String) {
        val clean = domain.trim().lowercase().removePrefix("http://").removePrefix("https://").substringBefore("/")
        if (clean.isBlank() || !clean.contains(".")) return
        val next = _customBlockedDomains.value + clean
        prefs.edit().putStringSet(KEY_CUSTOM_DOMAINS, next).apply()
        _customBlockedDomains.value = next
    }

    fun removeCustomBlockedDomain(domain: String) {
        val next = _customBlockedDomains.value - domain
        prefs.edit().putStringSet(KEY_CUSTOM_DOMAINS, next).apply()
        _customBlockedDomains.value = next
    }

    fun toggleCacheProtected(packageName: String) {
        val next = _protectedCachePackages.value.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        prefs.edit().putStringSet(KEY_PROTECTED_CACHE, next).apply()
        _protectedCachePackages.value = next
    }

    fun setAppSleepState(packageName: String, state: AppSleepState) {
        val prot = _protectedAppPackages.value.toMutableSet()
        val deep = _deepSleepPackages.value.toMutableSet()
        val sleep = _sleepPackages.value.toMutableSet()
        prot.remove(packageName)
        deep.remove(packageName)
        sleep.remove(packageName)
        when (state) {
            AppSleepState.PROTECTED -> prot.add(packageName)
            AppSleepState.DEEP_SLEEP -> deep.add(packageName)
            AppSleepState.SLEEP -> sleep.add(packageName)
            AppSleepState.ACTIVE -> Unit
        }
        prefs.edit()
            .putStringSet(KEY_PROTECTED_APPS, prot)
            .putStringSet(KEY_DEEP_SLEEP_APPS, deep)
            .putStringSet(KEY_SLEEP_APPS, sleep)
            .apply()
        _protectedAppPackages.value = prot
        _deepSleepPackages.value = deep
        _sleepPackages.value = sleep
    }

    fun toggleNetworkBlockedApp(packageName: String) {
        val next = _networkBlockedPackages.value.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        prefs.edit().putStringSet(KEY_NET_BLOCKED_APPS, next).apply()
        _networkBlockedPackages.value = next
    }

    fun togglePermanentEndTaskApp(packageName: String) {
        val next = _permanentEndTaskPackages.value.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        prefs.edit().putStringSet(KEY_PERM_END_TASK, next).apply()
        _permanentEndTaskPackages.value = next
    }

    fun setNetworkBlackout(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NET_BLACKOUT, enabled).apply()
        _networkBlackoutEnabled.value = enabled
    }

    fun setGnssShield(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GNSS_SHIELD, enabled).apply()
        _gnssShieldEnabled.value = enabled
    }

    fun setVpnProtocol(protocol: VpnTunnelProtocol) {
        prefs.edit().putString(KEY_VPN_PROTOCOL, protocol.name).apply()
        _vpnProtocol.value = protocol
    }

    fun setSelectedRelayLabel(label: String) {
        prefs.edit().putString(KEY_SELECTED_RELAY, label).apply()
        _selectedRelayLabel.value = label
    }

    fun saveWireGuardProfile(profile: WireGuardProfile) {
        prefs.edit()
            .putString(KEY_WG_NAME, profile.name)
            .putString(KEY_WG_PRIV, profile.privateKey)
            .putString(KEY_WG_PUB, profile.publicKey)
            .putString(KEY_WG_ADDR, profile.addressCidr)
            .putString(KEY_WG_DNS, profile.dns)
            .putString(KEY_WG_PEER_PUB, profile.peerPublicKey)
            .putString(KEY_WG_ENDPOINT, profile.endpoint)
            .putString(KEY_WG_ALLOWED, profile.allowedIps)
            .putInt(KEY_WG_KEEPALIVE, profile.persistentKeepalive)
            .apply()
        _wireGuardProfile.value = profile
    }

    fun setRamGuard(enabled: Boolean, intervalSec: Int) {
        val clamped = intervalSec.coerceIn(30, 3600)
        prefs.edit()
            .putBoolean(KEY_RAM_GUARD_ENABLED, enabled)
            .putInt(KEY_RAM_GUARD_INTERVAL_SEC, clamped)
            .apply()
        _ramGuardEnabled.value = enabled
        _ramGuardIntervalSeconds.value = clamped
    }

    fun setMalwareScanSchedule(enabled: Boolean, intervalHours: Int) {
        val clamped = intervalHours.coerceIn(6, 168)
        prefs.edit()
            .putBoolean(KEY_MALWARE_SCAN_ENABLED, enabled)
            .putInt(KEY_MALWARE_SCAN_HOURS, clamped)
            .apply()
        _malwareScanEnabled.value = enabled
        _malwareScanIntervalHours.value = clamped
    }

    fun setSmartPowerSaver(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SMART_POWER, enabled).apply()
        _smartPowerSaverEnabled.value = enabled
    }

    fun setGameTurbo(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GAME_TURBO, enabled).apply()
        _gameTurboEnabled.value = enabled
    }

    fun setAnimationPreset(preset: AnimationPreset) {
        prefs.edit().putString(KEY_ANIM_PRESET, preset.name).apply()
        _animationPreset.value = preset
    }

    fun setChargeGuard(enabled: Boolean, limitPercent: Int) {
        val clamped = limitPercent.coerceIn(70, 95)
        prefs.edit()
            .putBoolean(KEY_CHARGE_GUARD_ENABLED, enabled)
            .putInt(KEY_CHARGE_GUARD_LIMIT, clamped)
            .apply()
        _chargeGuardEnabled.value = enabled
        _chargeGuardLimit.value = clamped
    }

    fun setAutoSchedule(enabled: Boolean, intervalHours: Int) {
        val clamped = intervalHours.coerceIn(4, 48)
        prefs.edit()
            .putBoolean(KEY_AUTO_SCHEDULE, enabled)
            .putInt(KEY_AUTO_SCHEDULE_HOURS, clamped)
            .apply()
        _autoScheduleEnabled.value = enabled
        _autoScheduleHours.value = clamped
    }

    fun recordBoostNow() {
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST_BOOST_TS, now).apply()
        _lastBoostTimestamp.value = now
    }

    fun recordTrimNow() {
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST_TRIM_TS, now).apply()
        _lastTrimTimestamp.value = now
    }

    fun appendBenchmark(result: BenchmarkResult) {
        val updated = (listOf(result) + _benchmarkHistory.value).take(12)
        val encoded = updated.joinToString("\n") { r ->
            listOf(
                r.timestampMillis,
                r.label.replace("|", " "),
                r.cpuOpsPerSec,
                "%.2f".format(r.storageReadMbPerSec),
                "%.2f".format(r.storageWriteMbPerSec),
                "%.2f".format(r.ramBandwidthMbPerSec),
                r.dnsLatencyMs,
                r.overallScore
            ).joinToString("|")
        }
        prefs.edit().putString(KEY_BENCHMARKS, encoded).apply()
        _benchmarkHistory.value = updated
    }

    private fun loadAuthSession(): AuthSessionState = AuthSessionState(
        isSignedIn = prefs.getBoolean(KEY_AUTH_SIGNED_IN, false),
        isSkippedGuest = prefs.getBoolean(KEY_AUTH_SKIPPED, false),
        providerLabel = prefs.getString(KEY_AUTH_PROVIDER, "Offline Guest").orEmpty(),
        email = prefs.getString(KEY_AUTH_EMAIL, "").orEmpty(),
        displayName = prefs.getString(KEY_AUTH_NAME, "Local Device User").orEmpty(),
        uid = prefs.getString(KEY_AUTH_UID, "").orEmpty()
    )

    private fun loadDnsPreset(): DnsPreset {
        val id = prefs.getString(KEY_DNS_PRESET, DnsPreset.CLOUDFLARE_SPEED.id)
        return DnsPreset.entries.firstOrNull { it.id == id } ?: DnsPreset.CLOUDFLARE_SPEED
    }

    private fun loadVpnProtocol(): VpnTunnelProtocol {
        val name = prefs.getString(KEY_VPN_PROTOCOL, VpnTunnelProtocol.IONITY_STEALTH.name)
        return VpnTunnelProtocol.entries.firstOrNull { it.name == name } ?: VpnTunnelProtocol.IONITY_STEALTH
    }

    private fun loadWireGuardProfile(): WireGuardProfile = WireGuardProfile(
        name = prefs.getString(KEY_WG_NAME, "Ionity WG-01").orEmpty(),
        privateKey = prefs.getString(KEY_WG_PRIV, "").orEmpty(),
        publicKey = prefs.getString(KEY_WG_PUB, "").orEmpty(),
        addressCidr = prefs.getString(KEY_WG_ADDR, "10.66.66.2/32").orEmpty(),
        dns = prefs.getString(KEY_WG_DNS, "1.1.1.1, 94.140.14.14").orEmpty(),
        peerPublicKey = prefs.getString(KEY_WG_PEER_PUB, "").orEmpty(),
        endpoint = prefs.getString(KEY_WG_ENDPOINT, "wg-za.ionity.example:51820").orEmpty(),
        allowedIps = prefs.getString(KEY_WG_ALLOWED, "0.0.0.0/0, ::/0").orEmpty(),
        persistentKeepalive = prefs.getInt(KEY_WG_KEEPALIVE, 25)
    )

    private fun loadTelemetryCategories(): Set<TelemetryCategory> {
        val stored = prefs.getStringSet(KEY_TELEMETRY_CATS, null)
            ?: return TelemetryCategory.entries.toSet()
        return TelemetryCategory.entries.filter { it.id in stored }.toSet()
    }

    private fun loadAnimationPreset(): AnimationPreset {
        val name = prefs.getString(KEY_ANIM_PRESET, AnimationPreset.TURBO.name)
        return AnimationPreset.entries.firstOrNull { it.name == name } ?: AnimationPreset.TURBO
    }

    private fun loadStringSet(key: String): Set<String> =
        prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    private fun loadBenchmarks(): List<BenchmarkResult> {
        val raw = prefs.getString(KEY_BENCHMARKS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 8) return@mapNotNull null
            runCatching {
                BenchmarkResult(
                    timestampMillis = p[0].toLong(),
                    label = p[1],
                    cpuOpsPerSec = p[2].toLong(),
                    storageReadMbPerSec = p[3].toDouble(),
                    storageWriteMbPerSec = p[4].toDouble(),
                    ramBandwidthMbPerSec = p[5].toDouble(),
                    dnsLatencyMs = p[6].toLong(),
                    overallScore = p[7].toInt()
                )
            }.getOrNull()
        }
    }

    companion object {
        private const val PREFS_NAME = "ionity_faster_phone_prefs"
        private const val KEY_TERMS_ACCEPTED = "terms_accepted"
        private const val KEY_TERMS_ACCEPTED_AT = "terms_accepted_at"
        private const val KEY_AUTH_SIGNED_IN = "auth_signed_in"
        private const val KEY_AUTH_SKIPPED = "auth_skipped"
        private const val KEY_AUTH_PROVIDER = "auth_provider"
        private const val KEY_AUTH_EMAIL = "auth_email"
        private const val KEY_AUTH_NAME = "auth_name"
        private const val KEY_AUTH_UID = "auth_uid"
        private const val KEY_FIREBASE_API_KEY = "firebase_api_key"
        private const val KEY_DNS_PRESET = "dns_preset"
        private const val KEY_DOH_ENABLED = "doh_enabled"
        private const val KEY_BLOCK_ALL_TELEMETRY = "block_all_telemetry"
        private const val KEY_TELEMETRY_CATS = "telemetry_cats"
        private const val KEY_CUSTOM_DOMAINS = "custom_domains"
        private const val KEY_PROTECTED_CACHE = "protected_cache"
        private const val KEY_PROTECTED_APPS = "protected_apps"
        private const val KEY_DEEP_SLEEP_APPS = "deep_sleep_apps"
        private const val KEY_SLEEP_APPS = "sleep_apps"
        private const val KEY_NET_BLOCKED_APPS = "net_blocked_apps"
        private const val KEY_PERM_END_TASK = "perm_end_task_apps"
        private const val KEY_NET_BLACKOUT = "net_blackout"
        private const val KEY_GNSS_SHIELD = "gnss_shield"
        private const val KEY_VPN_PROTOCOL = "vpn_protocol"
        private const val KEY_SELECTED_RELAY = "selected_relay"
        private const val KEY_WG_NAME = "wg_name"
        private const val KEY_WG_PRIV = "wg_priv"
        private const val KEY_WG_PUB = "wg_pub"
        private const val KEY_WG_ADDR = "wg_addr"
        private const val KEY_WG_DNS = "wg_dns"
        private const val KEY_WG_PEER_PUB = "wg_peer_pub"
        private const val KEY_WG_ENDPOINT = "wg_endpoint"
        private const val KEY_WG_ALLOWED = "wg_allowed"
        private const val KEY_WG_KEEPALIVE = "wg_keepalive"
        private const val KEY_RAM_GUARD_ENABLED = "ram_guard_enabled"
        private const val KEY_RAM_GUARD_INTERVAL_SEC = "ram_guard_interval_sec"
        private const val KEY_MALWARE_SCAN_ENABLED = "malware_scan_enabled"
        private const val KEY_MALWARE_SCAN_HOURS = "malware_scan_hours"
        private const val KEY_SMART_POWER = "smart_power"
        private const val KEY_GAME_TURBO = "game_turbo"
        private const val KEY_ANIM_PRESET = "anim_preset"
        private const val KEY_CHARGE_GUARD_LIMIT = "charge_guard_limit"
        private const val KEY_CHARGE_GUARD_ENABLED = "charge_guard_enabled"
        private const val KEY_AUTO_SCHEDULE = "auto_schedule"
        private const val KEY_AUTO_SCHEDULE_HOURS = "auto_schedule_hours"
        private const val KEY_LAST_BOOST_TS = "last_boost_ts"
        private const val KEY_LAST_TRIM_TS = "last_trim_ts"
        private const val KEY_BENCHMARKS = "benchmarks"
    }
}
