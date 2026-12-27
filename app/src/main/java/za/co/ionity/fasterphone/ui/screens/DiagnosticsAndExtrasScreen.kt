package za.co.ionity.fasterphone.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import za.co.ionity.fasterphone.data.AnimationPreset
import za.co.ionity.fasterphone.engine.AndroidCompatAuditor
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
    val animPreset by vm.repo.animationPreset.collectAsState()
    val chargeGuardOn by vm.repo.chargeGuardEnabled.collectAsState()
    val chargeGuardLimit by vm.repo.chargeGuardLimit.collectAsState()
    val scheduleOn by vm.repo.autoScheduleEnabled.collectAsState()
    val scheduleHours by vm.repo.autoScheduleHours.collectAsState()
    val benchmarks by vm.repo.benchmarkHistory.collectAsState()
    val isBenchmarking by vm.isBenchmarking.collectAsState()
    val smartPower by vm.repo.smartPowerSaverEnabled.collectAsState()
    val gameTurbo by vm.repo.gameTurboEnabled.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. System Diagnostics & Auto-Repair + Brand-New Flush
        item {
            IonitySectionHeader(
                kicker = "04 · DIAGNOSE · REPAIR · FLUSH BRAND NEW",
                title = "System Doctor & Auto-Repair",
                badge = "${diagnostics.count { it.isFixed }}/${diagnostics.size} OK"
            )
            IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.5f)) {
                diagnostics.forEach { issue ->
                    val tint = when (issue.severity) {
                        "CRITICAL" -> IonityColors.Bad
                        "WARN" -> IonityColors.Orange
                        else -> IonityColors.Good
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (issue.isFixed) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(issue.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text(issue.detail, fontSize = 11.sp, color = IonityColors.Muted)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.runDiagnosticsAndAutoRepair() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Auto-Repair All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { vm.runBrandNewFlush() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, tint = IonityColors.Cyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Brand-New Flush", fontSize = 12.sp, color = IonityColors.Cyan)
                    }
                }
            }
        }

        // 2. Zero-Throttle Smart Power + Bonus Features #1 (Thermal Guard), #2 (Animation Scale Turbo), #3 (Game & Focus Turbo)
        item {
            IonitySectionHeader(
                kicker = "POWER & 9 BONUS IONITY TOOLS",
                title = "Performance Lab & Longevity",
                badge = "Zero CPU Throttle"
            )
            IonityGlassCard(accentColor = IonityColors.Orange.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Zero-Throttle Smart Power Saver", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = IonityColors.Text)
                        Text("Cuts sync & tracker wakeups while keeping 100% CPU/GPU speed", fontSize = 11.sp, color = IonityColors.Muted)
                    }
                    Switch(
                        checked = smartPower,
                        onCheckedChange = { vm.toggleSmartPowerSaver(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Good)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bonus #3: Game & Focus Turbo Mode", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                        Text("Silences interruptions, pauses sync & locks Cloudflare 1.1.1.1 DNS", fontSize = 11.sp, color = IonityColors.Muted)
                    }
                    Switch(
                        checked = gameTurbo,
                        onCheckedChange = { vm.toggleGameFocusTurbo(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Orange)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bonus #1: Thermal Guard
                Text(
                    "Bonus #1: Thermal Guard · ${"%.1f".format(battery.temperatureC)}°C (${battery.thermalStatusLabel}) · ${battery.voltageMv}mV",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = if (battery.temperatureC >= 39f) IonityColors.Orange else IonityColors.Good
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Bonus #2: Animation Scale Turbo
                Text("Bonus #2: Animation Scale Turbo (2× Snappier UI)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimationPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = animPreset == preset,
                            onClick = { vm.selectAnimationPreset(preset) },
                            label = { Text(preset.label.substringAfter(" "), fontSize = 10.sp) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } },
                    border = BorderStroke(1.dp, IonityColors.LineStrong),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Open Developer Options (Animation Scale)", fontSize = 11.sp, color = IonityColors.Ice)
                }
            }
        }

        // 3. Bonus #6 (Auto-Boost Scheduler), #7 (80% Charge Guard), #8 (Clipboard & EXIF Scrubber)
        item {
            IonityGlassCard(accentColor = IonityColors.Good.copy(alpha = 0.45f)) {
                // Bonus #7: Battery 80% Charge Guard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = IonityColors.Good)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Bonus #7: Battery Charge Guard ($chargeGuardLimit%)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text("Health: ${battery.healthLabel} · Alerts at $chargeGuardLimit% to extend Li-Ion life", fontSize = 10.sp, color = IonityColors.Muted)
                        }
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

                Spacer(modifier = Modifier.height(6.dp))

                // Bonus #6: Smart Auto-Boost Scheduler
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Bonus #6: Smart Auto-Boost (Every ${scheduleHours}h)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text("Automated background TRIM, cache sweep & health check", fontSize = 10.sp, color = IonityColors.Muted)
                        }
                    }
                    Switch(
                        checked = scheduleOn,
                        onCheckedChange = { vm.updateAutoScheduler(it, scheduleHours) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Cyan)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bonus #8: Clipboard & Photo EXIF Privacy Scrubber
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = IonityColors.Violet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bonus #8: Privacy Scrubber (Clipboard & Photo EXIF)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { vm.scrubClipboardNow() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Violet),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Wipe Clipboard", fontSize = 11.sp, color = IonityColors.Violet)
                    }
                    OutlinedButton(
                        onClick = { vm.scrubPhotoExifNow() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Strip Photo GPS EXIF", fontSize = 11.sp, color = IonityColors.Cyan)
                    }
                }
            }
        }

        // 4. Bonus #9: Before / After Performance Micro-Benchmark
        item {
            IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = IonityColors.Cyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Bonus #9: Before/After Speed Benchmark", style = MaterialTheme.typography.titleMedium)
                        Text("Measures real CPU, RAM bandwidth, Storage R/W MB/s & DNS RTT", fontSize = 11.sp, color = IonityColors.Muted)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.runBenchmark("Before Boost") },
                        enabled = !isBenchmarking,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Surface2),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (isBenchmarking) "Running..." else "Run Baseline", fontSize = 11.sp, color = IonityColors.Ice)
                    }
                    Button(
                        onClick = { vm.runBenchmark("After Boost") },
                        enabled = !isBenchmarking,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (isBenchmarking) "Running..." else "Run Post-Boost", fontSize = 11.sp)
                    }
                }

                if (benchmarks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    benchmarks.take(4).forEach { b ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(IonityColors.Surface2, RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(b.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IonityColors.Text)
                                Text(
                                    "IO R:${"%.0f".format(b.storageReadMbPerSec)} W:${"%.0f".format(b.storageWriteMbPerSec)} MB/s · DNS ${b.dnsLatencyMs}ms",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = IonityColors.Muted
                                )
                            }
                            IonityPill(text = "${b.overallScore}/1000", color = IonityColors.Good)
                        }
                    }
                }
            }
        }

        // 5. Older vs Newer Android (6–16) Compatibility Audit & 1-Line ADB Power Pack
        item {
            IonitySectionHeader(
                kicker = "ANDROID 6–16 ENGINEERING AUDIT",
                title = "Compatibility & ADB Power Pack"
            )
            IonityGlassCard(accentColor = IonityColors.LineStrong) {
                Text(
                    AndroidCompatAuditor.androidEraSummary(),
                    fontSize = 11.sp,
                    color = IonityColors.Ice
                )
                Spacer(modifier = Modifier.height(8.dp))
                compatMatrix.forEach { row ->
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(row.feature, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IonityColors.Cyan)
                        Text("Active: ${row.activeStrategy}", fontSize = 10.sp, color = IonityColors.Good)
                        Text("Android 6–10: ${row.legacyAndroid6To10}", fontSize = 10.sp, color = IonityColors.Muted)
                        Text("Android 11–16: ${row.modernAndroid11To16}", fontSize = 10.sp, color = IonityColors.Muted)
                    }
                }
            }
        }

        item {
            IonityGlassCard(accentColor = IonityColors.Blue.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = IonityColors.Cyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("1-Line ADB / Shizuku Power Pack (Tap to Copy)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                AndroidCompatAuditor.generateAdbPowerPackCommands().forEach { (title, cmd) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(IonityColors.Surface2, RoundedCornerShape(10.dp))
                            .clickable { vm.copyToClipboard(title, cmd) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text(cmd, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = IonityColors.Cyan)
                        }
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = IonityColors.Muted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Ionity Global Brand & Policy 986 AED Footer
        item {
            IonityGlassCard(accentColor = IonityColors.Line) {
                Text(
                    "FASTER PHONE BY IONITY · v1.1.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = IonityColors.Cyan
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Engineered by Ionity Global (Pty) Ltd · Centurion, South Africa · CIPC 2026/276325/07 · www.ionity.co.za · index.ionity.co.za · Policy 986 AED. 100% local on-device execution — zero telemetry uploaded.",
                    fontSize = 11.sp,
                    color = IonityColors.Muted
                )
            }
        }
    }
}
