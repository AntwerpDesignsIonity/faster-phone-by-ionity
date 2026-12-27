package za.co.ionity.fasterphone.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import za.co.ionity.fasterphone.data.DnsPreset
import za.co.ionity.fasterphone.data.TelemetryCategory
import za.co.ionity.fasterphone.engine.MasterBoostOrchestrator
import za.co.ionity.fasterphone.ui.FasterPhoneViewModel
import za.co.ionity.fasterphone.ui.theme.IonityColors
import za.co.ionity.fasterphone.ui.theme.IonityGlassCard
import za.co.ionity.fasterphone.ui.theme.IonityPill
import za.co.ionity.fasterphone.ui.theme.IonitySectionHeader

@Composable
fun NetworkAndShieldScreen(vm: FasterPhoneViewModel) {
    val ctx = LocalContext.current
    val shield by vm.shieldState.collectAsState()
    val net by vm.network.collectAsState()
    val topApps by vm.topNetworkApps.collectAsState()
    val selectedDns by vm.repo.selectedDns.collectAsState()
    val blockAll by vm.repo.blockAllTelemetry.collectAsState()
    val enabledCats by vm.repo.enabledTelemetryCategories.collectAsState()
    val customDomains by vm.repo.customBlockedDomains.collectAsState()
    val blackout by vm.repo.networkBlackoutEnabled.collectAsState()
    val gnssShield by vm.repo.gnssShieldEnabled.collectAsState()

    var newDomainText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IonitySectionHeader(
                kicker = "03 · DNS · TELEMETRY · GNSS · TRAFFIC",
                title = "Network Shield & Live Stats",
                badge = if (shield.isVpnActive) "VPN ON · ${shield.dnsCacheHits} HITS" else "STANDBY"
            )
        }

        // 1. Real-Time Network Stats + Live Sparkline Graph
        item {
            IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Live Network Telemetry", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${net.transportLabel} · Link ↓${net.linkDownKbps / 1000} Mbps / ↑${net.linkUpKbps / 1000} Mbps",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp)
                            )
                        }
                    }
                    IconButton(onClick = { vm.refreshNetworkStatsNow() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = IonityColors.Cyan)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("DOWNLOAD", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IonityColors.Cyan)
                        Text(
                            "${MasterBoostOrchestrator.formatBytes(net.rxBytesPerSec)}/s",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = IonityColors.Text
                        )
                    }
                    Column {
                        Text("UPLOAD", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IonityColors.Orange)
                        Text(
                            "${MasterBoostOrchestrator.formatBytes(net.txBytesPerSec)}/s",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = IonityColors.Text
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("DNS RTT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IonityColors.Good)
                        Text(
                            "1.1.1.1: ${if (net.dnsCloudflareMs > 0) "${net.dnsCloudflareMs}ms" else "—"} | 8.8.8.8: ${if (net.dnsGoogleMs > 0) "${net.dnsGoogleMs}ms" else "—"}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = IonityColors.Ice
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live RX/TX Sparkline Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                ) {
                    val rx = net.historyRxKb.ifEmpty { listOf(0f, 0f) }
                    val tx = net.historyTxKb.ifEmpty { listOf(0f, 0f) }
                    val maxVal = (rx.maxOrNull() ?: 1f).coerceAtLeast(tx.maxOrNull() ?: 1f).coerceAtLeast(10f)

                    // Subtle grid baseline
                    drawLine(
                        color = IonityColors.LineStrong.copy(alpha = 0.25f),
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 1f
                    )

                    fun drawSeries(values: List<Float>, color: androidx.compose.ui.graphics.Color) {
                        if (values.size < 2) return
                        val path = Path()
                        val stepX = size.width / (values.size - 1).coerceAtLeast(1)
                        values.forEachIndexed { idx, v ->
                            val x = idx * stepX
                            val y = size.height - ((v / maxVal).coerceIn(0f, 1f) * (size.height - 8f)) - 4f
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                    }

                    drawSeries(rx, IonityColors.Cyan)
                    drawSeries(tx, IonityColors.Orange)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Wi-Fi: ↓${MasterBoostOrchestrator.formatBytes(net.totalWifiRxBytes)} ↑${MasterBoostOrchestrator.formatBytes(net.totalWifiTxBytes)}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = IonityColors.Muted
                    )
                    Text(
                        "Cell: ↓${MasterBoostOrchestrator.formatBytes(net.totalMobileRxBytes)} ↑${MasterBoostOrchestrator.formatBytes(net.totalMobileTxBytes)}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = IonityColors.Muted
                    )
                }

                if (topApps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("TOP 7-DAY DATA APPS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                    topApps.take(5).forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(app.appName, fontSize = 11.sp, color = IonityColors.Text)
                            Text(
                                MasterBoostOrchestrator.formatBytes(app.totalBytes),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IonityColors.Cyan
                            )
                        }
                    }
                }
            }
        }

        // 2. Google & Cloudflare DNS Optimizer + Flush DNS
        item {
            IonityGlassCard(accentColor = IonityColors.Blue.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = IonityColors.Blue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Google & Cloudflare DNS", style = MaterialTheme.typography.titleMedium)
                            Text("Security + low-latency DNS routing & cache flush", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp))
                        }
                    }
                    Switch(
                        checked = shield.isVpnActive,
                        onCheckedChange = { vm.toggleShieldVpn() },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Cyan)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                DnsPreset.entries.forEach { preset ->
                    val isSelected = selectedDns == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(
                                if (isSelected) IonityColors.Blue.copy(alpha = 0.22f) else IonityColors.Surface2,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { vm.selectDnsPreset(preset) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text(
                                "${preset.primaryIp} / ${preset.secondaryIp} · DoT: ${preset.privateDnsHostname}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IonityColors.Cyan
                            )
                            Text(preset.subtitle, fontSize = 10.sp, color = IonityColors.Muted)
                        }
                        if (isSelected) {
                            IonityPill(text = "ACTIVE", color = IonityColors.Good)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.flushDnsNow() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Flush DNS Cache", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { ctx.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
                        },
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Private DNS Settings", fontSize = 11.sp, color = IonityColors.Cyan)
                    }
                }
            }
        }

        // 3. Total Network Blackout & GNSS / Location Shield
        item {
            IonityGlassCard(accentColor = if (blackout || gnssShield) IonityColors.Bad else IonityColors.Orange.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WifiOff, contentDescription = null, tint = IonityColors.Orange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Total Network & GNSS Radio Shield", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Block all Wi-Fi/Cellular outbound traffic via local VPN blackhole and block GNSS satellite assist (SUPL/XTRA) + quick radio kill switches.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp)
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Network Blackout (0.0.0.0/0 Drop)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                        Text("Drops every network packet across Wi-Fi & Cellular", fontSize = 10.sp, color = IonityColors.Muted)
                    }
                    Switch(
                        checked = blackout,
                        onCheckedChange = { vm.toggleNetworkBlackout(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Text, checkedTrackColor = IonityColors.Bad)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GNSS / A-GPS & Location Shield", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                        Text(
                            "GPS Hardware: ${if (net.isGnssProviderEnabled) "ON" else "OFF"} · SUPL/XTRA assist ${if (gnssShield) "BLOCKED" else "Allowed"}",
                            fontSize = 10.sp,
                            color = if (gnssShield) IonityColors.Orange else IonityColors.Muted
                        )
                    }
                    Switch(
                        checked = gnssShield,
                        onCheckedChange = { vm.toggleGnssShield(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Orange)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Orange),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.GpsOff, contentDescription = null, tint = IonityColors.Orange, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Toggle GNSS/GPS", fontSize = 11.sp, color = IonityColors.Orange)
                    }
                    OutlinedButton(
                        onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) } },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Bad.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Airplane Radio Kill", fontSize = 11.sp, color = IonityColors.Bad)
                    }
                }
            }
        }

        // 4. Telemetry & Tracker Blocker (Block All OR Chosen Categories + Custom Domains)
        item {
            IonityGlassCard(accentColor = IonityColors.Violet.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = IonityColors.Violet)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Telemetry & Tracker Blocker", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Blocked: ${shield.blockedQueriesCount} · Allowed: ${shield.allowedQueriesCount} · Cache: ${shield.dnsCacheEntries} (${shield.dnsCacheHits} hits) · App FW: ${shield.blockedAppsCount}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IonityColors.Good
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ALL", fontSize = 10.sp, color = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = blockAll,
                            onCheckedChange = { vm.setBlockAllTelemetry(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Violet)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TelemetryCategory.entries.forEach { cat ->
                    val checked = blockAll || cat in enabledCats
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.toggleTelemetryCategory(cat) }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { vm.toggleTelemetryCategory(cat) },
                            colors = CheckboxDefaults.colors(checkedColor = IonityColors.Cyan, checkmarkColor = IonityColors.Bg)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.label, fontSize = 13.sp, color = IonityColors.Text, fontWeight = FontWeight.Medium)
                            Text(cat.description, fontSize = 10.sp, color = IonityColors.Muted)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newDomainText,
                        onValueChange = { newDomainText = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("Add custom telemetry domain", fontSize = 11.sp) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (newDomainText.isNotBlank()) {
                                vm.addCustomBlockedDomain(newDomainText)
                                newDomainText = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Domain", tint = IonityColors.Cyan)
                    }
                }

                if (customDomains.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("CUSTOM BLOCKLIST (tap to remove):", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                    customDomains.forEach { dom ->
                        Text(
                            text = "✕ $dom",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = IonityColors.Orange,
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .clickable { vm.removeCustomBlockedDomain(dom) }
                        )
                    }
                }

                if (shield.recentBlockedDomains.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("LIVE BLOCKED TELEMETRY FEED:", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IonityColors.Good)
                    shield.recentBlockedDomains.take(6).forEach { dom ->
                        Text(
                            text = "BLOCKED → $dom",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = IonityColors.Muted
                        )
                    }
                }
            }
        }
    }
}
