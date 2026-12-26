package za.co.ionity.fasterphone.engine

import android.content.Context
import android.os.Build
import android.provider.Settings
import za.co.ionity.fasterphone.data.CompatFeatureRow
import za.co.ionity.fasterphone.data.ExecutionTier
import za.co.ionity.fasterphone.service.IonityAutomationAccessibilityService
import java.io.File

object AndroidCompatAuditor {

    fun isRootAvailable(): Boolean {
        val paths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su"
        )
        return paths.any { File(it).exists() }
    }

    fun isAccessibilityActive(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabledServices.contains(context.packageName) &&
            enabledServices.contains(IonityAutomationAccessibilityService::class.java.simpleName)
    }

    fun detectExecutionTier(context: Context): ExecutionTier {
        return when {
            isRootAvailable() -> ExecutionTier.PRIVILEGED
            isAccessibilityActive(context) -> ExecutionTier.ACCESSIBILITY
            else -> ExecutionTier.STANDARD
        }
    }

    fun androidEraSummary(): String {
        val sdk = Build.VERSION.SDK_INT
        return when {
            sdk <= 28 -> "Legacy Android (API $sdk / Android ${Build.VERSION.RELEASE}) — Direct storage & background kill available; prioritize RAM, animations & eMMC TRIM."
            sdk in 29..33 -> "Transitional Android (API $sdk / Android ${Build.VERSION.RELEASE}) — Scoped Storage & Private DNS active; VPN sinkhole + All-Files Access recommended."
            else -> "Hardened Modern Android (API $sdk / Android ${Build.VERSION.RELEASE}) — killBackgroundProcesses restricted & typed FGS enforced; Accessibility/ADB unlocks deep force-stop & fstrim."
        }
    }

    fun buildCompatibilityMatrix(context: Context): List<CompatFeatureRow> {
        val tier = detectExecutionTier(context)
        val sdk = Build.VERSION.SDK_INT
        return listOf(
            CompatFeatureRow(
                feature = "DNS Optimizer & Cache Flush",
                legacyAndroid6To10 = "Local VpnService DNS routing (1.1.1.1 / 8.8.8.8) + tunnel recycle flush",
                modernAndroid11To16 = "Typed specialUse VpnService + Android Private DNS (DoT) quick config",
                activeStrategy = "Active via IonityShieldVpnService (API $sdk)"
            ),
            CompatFeatureRow(
                feature = "Telemetry & Tracker Blocker",
                legacyAndroid6To10 = "Local VPN UDP/53 DNS sinkhole (0.0.0.0 / NXDOMAIN)",
                modernAndroid11To16 = "Local VPN DNS sinkhole + Private DNS awareness (no root needed)",
                activeStrategy = "100% On-Device DNS Sinkhole"
            ),
            CompatFeatureRow(
                feature = "RAM & Background Process Stop",
                legacyAndroid6To10 = "ActivityManager.killBackgroundProcesses() works on other apps",
                modernAndroid11To16 = "Android 14+ restricts killBackgroundProcesses() to own app only",
                activeStrategy = when {
                    tier == ExecutionTier.PRIVILEGED -> "Direct privileged am force-stop"
                    tier == ExecutionTier.ACCESSIBILITY -> "Automated Settings Force-Stop Queue"
                    sdk < 34 -> "ActivityManager background trimmer"
                    else -> "Enable Accessibility or ADB/Shizuku for deep force-stop"
                }
            ),
            CompatFeatureRow(
                feature = "Dormant Deep Sleep & Sleep",
                legacyAndroid6To10 = "UsageStats dormancy audit + background kill + Doze tune",
                modernAndroid11To16 = "App Standby Buckets (rare/restricted) via ADB/Shizuku + Accessibility",
                activeStrategy = "UsageStats dormancy + ${tier.label}"
            ),
            CompatFeatureRow(
                feature = "App Cache Clean & Cache Protector",
                legacyAndroid6To10 = "External cache + Accessibility / pm trim-caches with whitelist",
                modernAndroid11To16 = "Scoped /Android/data sandboxed; Accessibility or pm trim-caches used",
                activeStrategy = "Protected Whitelist + ${tier.label}"
            ),
            CompatFeatureRow(
                feature = "Storage TRIM (fstrim)",
                legacyAndroid6To10 = "eMMC flash wear high; sm fstrim / vdc fstrim critical for speed",
                modernAndroid11To16 = "Auto-TRIM runs on idle charge; manual sm fstrim requires ADB/Root",
                activeStrategy = if (tier == ExecutionTier.PRIVILEGED) "Direct sm fstrim" else "Storage GC + 1-line ADB sm fstrim"
            ),
            CompatFeatureRow(
                feature = "Duplicates & Residual Leftovers",
                legacyAndroid6To10 = "Direct external storage scan (READ/WRITE_EXTERNAL_STORAGE)",
                modernAndroid11To16 = "All Files Access (MANAGE_EXTERNAL_STORAGE) + PackageManager cross-check",
                activeStrategy = "2-Pass SHA-256 + Orphaned Folder Scanner"
            ),
            CompatFeatureRow(
                feature = "Total Network + GNSS Blackout",
                legacyAndroid6To10 = "VPN 0.0.0.0/0 drop + SUPL/AGPS block + Location toggle",
                modernAndroid11To16 = "VPN blackhole + SUPL/XTRA block + Sensors Off / Location quick lock",
                activeStrategy = "VPN Blackhole + SUPL Block + Location/Sensors Shortcut"
            )
        )
    }

    fun generateAdbPowerPackCommands(): List<Pair<String, String>> = listOf(
        "Trigger Kernel Flash FSTRIM" to "adb shell sm fstrim",
        "System-Wide Cache Trim (Instant)" to "adb shell pm trim-caches 9999999999",
        "Set Cloudflare 1.1.1.1 Private DNS" to "adb shell settings put global private_dns_mode hostname && adb shell settings put global private_dns_specifier 1dot1dot1dot1.cloudflare-dns.com",
        "Set Google 8.8.8.8 Private DNS" to "adb shell settings put global private_dns_mode hostname && adb shell settings put global private_dns_specifier dns.google",
        "Enable 0.5x Animation Turbo" to "adb shell settings put global window_animation_scale 0.5 && adb shell settings put global transition_animation_scale 0.5 && adb shell settings put global animator_duration_scale 0.5",
        "Disable GNSS / Location Radio" to "adb shell settings put secure location_mode 0",
        "Force Instant Doze Idle" to "adb shell dumpsys deviceidle force-idle",
        "Deep-Sleep a Dormant App" to "adb shell am set-standby-bucket <package.name> restricted && adb shell am force-stop <package.name>"
    )

    fun runPrivilegedShell(command: String): Pair<Boolean, String> {
        if (!isRootAvailable()) {
            return false to "Root shell not present; use ADB command or Accessibility Engine."
        }
        return runCatching {
            val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val out = proc.inputStream.bufferedReader().readText().trim()
            val err = proc.errorStream.bufferedReader().readText().trim()
            val code = proc.waitFor()
            (code == 0) to (out.ifBlank { err.ifBlank { if (code == 0) "OK" else "Exit $code" } })
        }.getOrElse { ex ->
            false to (ex.message ?: "Shell execution error")
        }
    }
}
