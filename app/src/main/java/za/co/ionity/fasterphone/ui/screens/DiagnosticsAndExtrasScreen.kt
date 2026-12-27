package za.co.ionity.fasterphone.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import za.co.ionity.fasterphone.R
import za.co.ionity.fasterphone.data.AnimationPreset
import za.co.ionity.fasterphone.engine.AndroidCompatAuditor
import za.co.ionity.fasterphone.engine.LegalAndLicensesRegistry
import za.co.ionity.fasterphone.ui.FasterPhoneViewModel
import za.co.ionity.fasterphone.ui.theme.IonityColors
import za.co.ionity.fasterphone.ui.theme.IonityGlassCard
import za.co.ionity.fasterphone.ui.theme.IonityPill
import za.co.ionity.fasterphone.ui.theme.IonitySectionHeader

@Composable
fun DiagnosticsAndExtrasScreen(vm: FasterPhoneViewModel) {
    val ctx = LocalContext.current
    val diagnostics by vm.diagnostics.collectAsState()
    val battery by vm.battery.collectAsState()
    val compatMatrix by vm.compatMatrix.collectAsState()
    val malwareFindings by vm.malwareFindings.collectAsState()
    val isScanningMalware by vm.isScanningMalware.collectAsState()
    val malwareEnabled by vm.repo.malwareScanEnabled.collectAsState()
    val malwareHours by vm.repo.malwareScanIntervalHours.collectAsState()
    val authSession by vm.repo.authSession.collectAsState()
    val animPreset by vm.repo.animationPreset.collectAsState()
    val chargeGuardOn by vm.repo.chargeGuardEnabled.collectAsState()
    val chargeGuardLimit by vm.repo.chargeGuardLimit.collectAsState()
    val scheduleOn by vm.repo.autoScheduleEnabled.collectAsState()
    val scheduleHours by vm.repo.autoScheduleHours.collectAsState()
    val benchmarks by vm.repo.benchmarkHistory.collectAsState()
    val isBenchmarking by vm.isBenchmarking.collectAsState()
    val smartPower by vm.repo.smartPowerSaverEnabled.collectAsState()
    val gameTurbo by vm.repo.gameTurboEnabled.collectAsState()

    var showFullTerms by remember { mutableStateOf(false) }
    var showDeepLicenses by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Malware & Spyware Interval Scanner
        item {
            IonitySectionHeader(
                kicker = "05 · MALWARE · BATTERY · DOCTOR · LICENSES",
                title = "Security & System Lab",
                badge = "${malwareFindings.size} Alerts"
            )
            IonityGlassCard(accentColor = if (malwareFindings.any { it.severity == "HIGH" }) IonityColors.Bad else IonityColors.Cyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.BugReport, contentDescription = null, tint = IonityColors.Orange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Malware & Spyware Interval Scanner", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Detects stalkerware, hidden icons, sideloads & spy permissions",
                                fontSize = 10.sp,
                                color = IonityColors.Muted
                            )
                        }
                    }
                    Switch(
                        checked = malwareEnabled,
                        onCheckedChange = { vm.updateMalwareScanInterval(it, malwareHours) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Cyan)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(6 to "6h", 12 to "12h", 24 to "24h", 168 to "Weekly").forEach { (hrs, lbl) ->
                        FilterChip(
                            selected = malwareHours == hrs,
                            onClick = { vm.updateMalwareScanInterval(malwareEnabled, hrs) },
                            label = { Text(lbl, fontSize = 10.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { vm.runMalwareSpywareScanNow() },
                    enabled = !isScanningMalware,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(if (isScanningMalware) "Scanning All Packages..." else "Scan Malware & Spyware Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (malwareFindings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    malwareFindings.take(6).forEach { f ->
                        val col = when (f.severity) {
                            "HIGH" -> IonityColors.Bad
                            "MEDIUM" -> IonityColors.Orange
                            else -> IonityColors.Amber
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(IonityColors.Surface2, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(f.appName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IonityColors.Text)
                                IonityPill(text = "${f.severity} ${f.riskScore}/100", color = col)
                            }
                            Text(f.packageName, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = IonityColors.Muted)
                            f.reasons.forEach { r ->
                                Text("• $r", fontSize = 10.sp, color = col)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { vm.toggleAppNetworkBlock(f.packageName) },
                                    border = BorderStroke(1.dp, IonityColors.Orange),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text("Cut Network", fontSize = 10.sp, color = IonityColors.Orange)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.parse("package:${f.packageName}")
                                        }
                                        runCatching { ctx.startActivity(intent) }
                                    },
                                    border = BorderStroke(1.dp, IonityColors.Bad),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text("Inspect / Uninstall", fontSize = 10.sp, color = IonityColors.Bad)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. System Diagnostics & Auto-Repair + Brand-New Flush
        item {
            IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.5f)) {
                Text("SYSTEM DOCTOR & AUTO-REPAIR", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(6.dp))
                diagnostics.forEach { issue ->
                    val tint = when (issue.severity) {
                        "CRITICAL" -> IonityColors.Bad
                        "WARN" -> IonityColors.Orange
                        else -> IonityColors.Good
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (issue.isFixed) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .size(17.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(issue.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text(issue.detail, fontSize = 10.sp, color = IonityColors.Muted)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.runDiagnosticsAndAutoRepair() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Auto-Repair All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { vm.runBrandNewFlush() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, tint = IonityColors.Cyan, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Brand-New Flush", fontSize = 11.sp, color = IonityColors.Cyan)
                    }
                }
            }
        }

        // 3. Top-App Battery Management (AccuBattery / Greenify / Hail Techniques) + Power Lab
        item {
            IonityGlassCard(accentColor = IonityColors.Good.copy(alpha = 0.55f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = IonityColors.Good)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Top-App Battery Management Engine", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${battery.levelPercent}% · ${"%.2f".format(battery.powerWatts)}W · ${"%.1f".format(battery.temperatureC)}°C · ~${"%.1f".format(battery.estimatedHoursRemaining)}h left",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = IonityColors.Good
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Zero-Throttle Smart Power Saver", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IonityColors.Text)
                        Text("Cuts sync & radio wakeups without CPU downclocking", fontSize = 10.sp, color = IonityColors.Muted)
                    }
                    Switch(
                        checked = smartPower,
                        onCheckedChange = { vm.toggleSmartPowerSaver(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Good)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Charge Guard Limit ($chargeGuardLimit%)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                        Text("Health: ${battery.healthLabel} · ${battery.voltageMv}mV · Protects Li-Ion cycles", fontSize = 10.sp, color = IonityColors.Muted)
                    }
                    Switch(
                        checked = chargeGuardOn,
                        onCheckedChange = { vm.updateChargeGuard(it, chargeGuardLimit) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Good)
                    )
                }
                Slider(
                    value = chargeGuardLimit.toFloat(),
                    onValueChange = { vm.updateChargeGuard(chargeGuardOn, it.toInt()) },
                    valueRange = 70f..95f,
                    colors = SliderDefaults.colors(thumbColor = IonityColors.Good, activeTrackColor = IonityColors.Good)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Game & Focus Turbo (+ Wi-Fi Low-Latency)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                        Text("DND + 1.1.1.1 DNS + Wi-Fi 802.11 low-latency lock", fontSize = 10.sp, color = IonityColors.Muted)
                    }
                    Switch(
                        checked = gameTurbo,
                        onCheckedChange = { vm.toggleGameFocusTurbo(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Orange)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("Animation Scale Turbo (2× Snappier UI)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimationPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = animPreset == preset,
                            onClick = { vm.selectAnimationPreset(preset) },
                            label = { Text(preset.label.substringAfter(" "), fontSize = 10.sp) }
                        )
                    }
                }
            }
        }

        // 4. Auto-Boost Scheduler, Privacy Scrubber & Micro-Benchmark
        item {
            IonityGlassCard(accentColor = IonityColors.Violet.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Smart Auto-Boost Scheduler (${scheduleHours}h)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text("Periodic cache sweep, TRIM & thermal check", fontSize = 10.sp, color = IonityColors.Muted)
                        }
                    }
                    Switch(
                        checked = scheduleOn,
                        onCheckedChange = { vm.updateAutoScheduler(it, scheduleHours) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Cyan)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = IonityColors.Violet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clipboard & Photo EXIF Privacy Scrubber", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { vm.scrubClipboardNow() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Violet),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Wipe Clipboard", fontSize = 11.sp, color = IonityColors.Violet) }
                    OutlinedButton(
                        onClick = { vm.scrubPhotoExifNow() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Strip Photo EXIF", fontSize = 11.sp, color = IonityColors.Cyan) }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = IonityColors.Cyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Before/After Performance Benchmark", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.runBenchmark("Before Boost") },
                        enabled = !isBenchmarking,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Surface2),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text(if (isBenchmarking) "Running..." else "Baseline", fontSize = 11.sp, color = IonityColors.Ice) }
                    Button(
                        onClick = { vm.runBenchmark("After Boost") },
                        enabled = !isBenchmarking,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text(if (isBenchmarking) "Running..." else "Post-Boost", fontSize = 11.sp) }
                }
                if (benchmarks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    benchmarks.take(3).forEach { b ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .background(IonityColors.Surface2, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${b.label} · R:${"%.0f".format(b.storageReadMbPerSec)}MB/s · DNS ${b.dnsLatencyMs}ms", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = IonityColors.Muted)
                            IonityPill(text = "${b.overallScore}/1000", color = IonityColors.Good)
                        }
                    }
                }
            }
        }

        // 5. Ionity Local Privilege Bridge (Autonomous Wireless ADB / Shizuku-Style Self-Engine) & Android 6-16 Matrix
        item {
            IonityGlassCard(accentColor = IonityColors.Blue.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = IonityColors.Cyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Ionity Privilege Bridge (Built-In Local Engine)", style = MaterialTheme.typography.titleMedium)
                        Text(AndroidCompatAuditor.androidEraSummary(), fontSize = 10.sp, color = IonityColors.Ice)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Wireless Debugging", fontSize = 11.sp, color = IonityColors.Cyan) }
                    OutlinedButton(
                        onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Good),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Ionity Auto-Engine", fontSize = 11.sp, color = IonityColors.Good) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                AndroidCompatAuditor.generateAdbPowerPackCommands().forEach { (title, cmd) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(IonityColors.Surface2, RoundedCornerShape(10.dp))
                            .clickable { vm.copyToClipboard(title, cmd) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text(cmd, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = IonityColors.Cyan)
                        }
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = IonityColors.Muted, modifier = Modifier.size(15.dp))
                    }
                }
                if (compatMatrix.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("ANDROID 6–16 COMPATIBILITY MATRIX (${compatMatrix.size} subsystems verified)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                }
            }
        }

        // 6. Firebase Auth Account Card
        item {
            IonityGlassCard(accentColor = IonityColors.LineStrong) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(authSession.displayName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IonityColors.Text)
                            Text(
                                "${authSession.providerLabel}${if (authSession.email.isNotBlank()) " · ${authSession.email}" else ""}",
                                fontSize = 10.sp,
                                color = IonityColors.Muted
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { vm.signOutAccount() },
                        border = BorderStroke(1.dp, IonityColors.Orange),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(if (authSession.isSignedIn) "Sign Out" else "Sign In", fontSize = 10.sp, color = IonityColors.Orange)
                    }
                }
            }
        }

        // 7. About Ionity Global, Terms & Conditions, and Deep Open-Source Licenses
        item {
            IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.45f)) {
                Image(
                    painter = painterResource(id = R.drawable.ionity_wordmark_official),
                    contentDescription = "Ionity Global",
                    modifier = Modifier.height(22.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "FASTER PHONE BY IONITY · v2.0.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = IonityColors.Cyan
                )
                Text(
                    "Engineered by Ionity Global (Pty) Ltd · Centurion, South Africa · CIPC 2026/276325/07 · www.ionity.co.za · index.ionity.co.za · Policy 986 AED.",
                    fontSize = 11.sp,
                    color = IonityColors.Muted
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showFullTerms = !showFullTerms },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = null, tint = IonityColors.Cyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showFullTerms) "Hide Terms" else "Terms & Privacy", fontSize = 11.sp, color = IonityColors.Cyan)
                    }
                    OutlinedButton(
                        onClick = { showDeepLicenses = !showDeepLicenses },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Orange),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(if (showDeepLicenses) "Hide Licenses" else "Open-Source Licenses", fontSize = 11.sp, color = IonityColors.Orange)
                    }
                }

                if (showFullTerms) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = LegalAndLicensesRegistry.termsAndConditionsText,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = IonityColors.Ice
                    )
                }

                if (showDeepLicenses) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("THIRD-PARTY & OPEN-SOURCE LICENSES", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IonityColors.Orange)
                    LegalAndLicensesRegistry.deepOpenSourceLicenses.forEach { lic ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .background(IonityColors.Surface2, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lic.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IonityColors.Text, modifier = Modifier.weight(1f))
                                IonityPill(text = lic.spdx, color = IonityColors.Cyan)
                            }
                            Text(lic.owner, fontSize = 10.sp, color = IonityColors.Ice)
                            Text(lic.purpose, fontSize = 10.sp, color = IonityColors.Muted)
                            Text(lic.referenceUrl, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = IonityColors.Faint)
                        }
                    }
                }
            }
        }
    }
}
