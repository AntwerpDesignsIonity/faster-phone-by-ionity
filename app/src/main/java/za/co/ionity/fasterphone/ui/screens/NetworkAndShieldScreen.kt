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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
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
import androidx.compose.ui.graphics.Color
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
    val wifi by vm.wifiTuning.collectAsState()
    val vault by vm.vaultStats.collectAsState()
    val topApps by vm.topNetworkApps.collectAsState()
    val selectedDns by vm.repo.selectedDns.collectAsState()
    val dohEnabled by vm.repo.dohEnabled.collectAsState()
    val blockAll by vm.repo.blockAllTelemetry.collectAsState()
    val enabledCats by vm.repo.enabledTelemetryCategories.collectAsState()
    val customDomains by vm.repo.customBlockedDomains.collectAsState()
    val blackout by vm.repo.networkBlackoutEnabled.collectAsState()
    val gnssShield by vm.repo.gnssShieldEnabled.collectAsState()

    var newDomainText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IonitySectionHeader(
                kicker = "03 · DOH DNS · WI-FI TUNER · GRAVITY VAULT",
                title = "Network Monitor & Shield",
                badge = if (shield.isVpnActive) "ACTIVE · ${shield.dnsCacheHits} HITS" else "STANDBY"
            )
        }

        // 1. Real-Time Network Monitor + Live Sparkline + Active Sockets
        item {
            IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Live Network Monitor", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${net.transportLabel} · ↓${net.linkDownKbps / 1000} / ↑${net.linkUpKbps / 1000} Mbps · ${net.activeSocketsCount} sockets",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp)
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
                            fontSize = 15.sp,
                            color = IonityColors.Text
                        )
                    }
                    Column {
                        Text("UPLOAD", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IonityColors.Orange)
                        Text(
                            "${MasterBoostOrchestrator.formatBytes(net.txBytesPerSec)}/s",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = IonityColors.Text
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("DNS / DOH RTT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IonityColors.Good)
                        Text(
                            "CF:${fmtMs(net.dnsCloudflareMs)} · AG:${fmtMs(net.dnsAdGuardMs)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = IonityColors.Ice
                        )
                        Text(
                            "8.8.8.8:${fmtMs(net.dnsGoogleMs)} · DoH:${fmtMs(net.dnsGoogleDohMs)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = if (net.dnsGoogleMs < 0) IonityColors.Orange else IonityColors.Good
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    val rx = net.historyRxKb.ifEmpty { listOf(0f, 0f) }
                    val tx = net.historyTxKb.ifEmpty { listOf(0f, 0f) }
                    val maxVal = (rx.maxOrNull() ?: 1f).coerceAtLeast(tx.maxOrNull() ?: 1f).coerceAtLeast(10f)
                    drawLine(
                        color = IonityColors.LineStrong.copy(alpha = 0.25f),
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 1f
                    )
                    fun drawSeries(values: List<Float>, color: Color) {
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

                Spacer(modifier = Modifier.height(6.dp))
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
                    topApps.take(4).forEach { app ->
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

        // 2. Real Wi-Fi RF Analyzer & Low-Latency Fine-Tuner
        item {
            IonityGlassCard(accentColor = if (wifi.isLowLatencyLockHeld) IonityColors.Good else IonityColors.Blue.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Wi-Fi RF & Low-Latency Fine-Tuner", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${wifi.ssid} · ${wifi.bandLabel} Ch ${wifi.channel} · ${wifi.standardLabel}",
                                fontSize = 10.sp,
                                color = IonityColors.Muted
                            )
                        }
                    }
                    IconButton(onClick = { vm.refreshWifiDiagnostics() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan Wi-Fi", tint = IonityColors.Cyan)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Signal: ${wifi.rssiDbm} dBm (${wifi.signalPercent}%) · Link: ${wifi.linkSpeedMbps} Mbps · GW ${wifi.gatewayIp} (${fmtMs(wifi.gatewayPingMs)})",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = IonityColors.Ice
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(wifi.advice, fontSize = 11.sp, color = IonityColors.Muted)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("802.11 Low-Latency Lock (No Wi-Fi Doze)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                        Text("Slashes ping spikes on Wi-Fi 4/5/6/7 (Android 10–16 official HAL)", fontSize = 10.sp, color = IonityColors.Muted)
                    }
                    Switch(
                        checked = wifi.isLowLatencyLockHeld,
                        onCheckedChange = { vm.toggleWifiLowLatency(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Good)
                    )
                }
            }
        }

        // 3. Autonomous DNS Optimizer (Cloudflare / AdGuard / Quad9 / Google DoH Auto-Fix)
        item {
            IonityGlassCard(accentColor = IonityColors.Blue.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = IonityColors.Blue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Encrypted DoH & Autonomous DNS", style = MaterialTheme.typography.titleMedium)
                            Text("Fixes blocked Google DNS 8.8.8.8 via HTTPS/443 DoH failover", fontSize = 10.sp, color = IonityColors.Orange)
                        }
                    }
                    Switch(
                        checked = shield.isVpnActive,
                        onCheckedChange = { vm.toggleShieldVpn() },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Cyan)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Encrypt Upstream via DoH/443 (Fixes 8.8.8.8 Carrier Blocks)", fontSize = 11.sp, color = IonityColors.Good, modifier = Modifier.weight(1f))
                    Switch(
                        checked = dohEnabled,
                        onCheckedChange = { vm.toggleDohEnabled(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Good)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                DnsPreset.entries.forEach { preset ->
                    val isSelected = selectedDns == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(
                                if (isSelected) IonityColors.Blue.copy(alpha = 0.24f) else IonityColors.Surface2,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { vm.selectDnsPreset(preset) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                            Text(
                                "${preset.primaryIp} · DoH: ${preset.dohUrl.removePrefix("https://")}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IonityColors.Cyan
                            )
                            Text(preset.subtitle, fontSize = 10.sp, color = IonityColors.Muted)
                        }
                        if (isSelected) IonityPill(text = "ACTIVE", color = IonityColors.Good)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.flushDnsNow() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Flush DNS Cache", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) } },
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Private DNS", fontSize = 11.sp, color = IonityColors.Cyan)
                    }
                }
            }
        }

        // 4. Pi-hole Gravity Encrypted `cachdumptelemetry` Vault (AES-256-GCM)
        item {
            IonityGlassCard(accentColor = IonityColors.Violet.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.EnhancedEncryption, contentDescription = null, tint = IonityColors.Violet)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Encrypted Gravity Vault (cachdumptelemetry)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${vault.cipherSpec} · ${vault.fileCount} files · ${MasterBoostOrchestrator.formatBytes(vault.encryptedBytes)} · ${vault.totalEventsLogged} events",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IonityColors.Good
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "All Pi-hole/AdGuard blackholed telemetry, ad & spyware beacons are quarantined & AES-256-GCM encrypted in `cachdumptelemetry/`.",
                    fontSize = 11.sp,
                    color = IonityColors.Muted
                )

                if (vault.latestDecryptedPreview.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("DECRYPTED QUARANTINE FEED (LOCAL ONLY):", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IonityColors.Cyan)
                    vault.latestDecryptedPreview.take(5).forEach { line ->
                        Text(line, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = IonityColors.Ice)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { vm.testAndLogGravityBlackhole() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Test Blackhole", fontSize = 11.sp, color = IonityColors.Cyan)
                    }
                    OutlinedButton(
                        onClick = { vm.shredTelemetryVault() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Bad),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = IonityColors.Bad, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Shred Vault", fontSize = 11.sp, color = IonityColors.Bad)
                    }
                }
            }
        }

        // 5. Total Network Blackout & GNSS Shield
        item {
            IonityGlassCard(accentColor = if (blackout || gnssShield) IonityColors.Bad else IonityColors.Orange.copy(alpha = 0.55f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WifiOff, contentDescription = null, tint = IonityColors.Orange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Total Network & GNSS Radio Shield", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Network Blackout (0.0.0.0/0 Drop)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                        Text("Drops every outbound Wi-Fi & Cellular packet", fontSize = 10.sp, color = IonityColors.Muted)
                    }
                    Switch(
                        checked = blackout,
                        onCheckedChange = { vm.toggleNetworkBlackout(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Text, checkedTrackColor = IonityColors.Bad)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GNSS / A-GPS & Location Shield", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IonityColors.Text)
                        Text(
                            "GPS Hardware: ${if (net.isGnssProviderEnabled) "ON" else "OFF"} · SUPL/XTRA ${if (gnssShield) "BLOCKED" else "Allowed"}",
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
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Orange),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Default.GpsOff, contentDescription = null, tint = IonityColors.Orange, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Toggle GNSS", fontSize = 11.sp, color = IonityColors.Orange)
                    }
                    OutlinedButton(
                        onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) } },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Bad.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Airplane Kill", fontSize = 11.sp, color = IonityColors.Bad)
                    }
                }
            }
        }

        // 6. Autonomous AdGuard / Gravity Telemetry Blocker Categories
        item {
            IonityGlassCard(accentColor = IonityColors.Violet.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = IonityColors.Violet)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Autonomous Gravity & Ad Blocker", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Blocked: ${shield.blockedQueriesCount} · Cache: ${shield.dnsCacheEntries} (${shield.dnsCacheHits} hits) · AppFW: ${shield.blockedAppsCount}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IonityColors.Good
                            )
                        }
                    }
                    Switch(
                        checked = blockAll,
                        onCheckedChange = { vm.setBlockAllTelemetry(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = IonityColors.Bg, checkedTrackColor = IonityColors.Violet)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                TelemetryCategory.entries.forEach { cat ->
                    val checked = blockAll || cat in enabledCats
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.toggleTelemetryCategory(cat) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { vm.toggleTelemetryCategory(cat) },
                            colors = CheckboxDefaults.colors(checkedColor = IonityColors.Cyan, checkmarkColor = IonityColors.Bg)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.label, fontSize = 12.sp, color = IonityColors.Text, fontWeight = FontWeight.Medium)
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
                        label = { Text("Add custom Gravity domain", fontSize = 11.sp) }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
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
                    customDomains.forEach { dom ->
                        Text(
                            text = "✕ $dom",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = IonityColors.Orange,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .clickable { vm.removeCustomBlockedDomain(dom) }
                        )
                    }
                }
            }
        }
    }
}

private fun fmtMs(ms: Long): String = if (ms > 0) "${ms}ms" else "blocked"
