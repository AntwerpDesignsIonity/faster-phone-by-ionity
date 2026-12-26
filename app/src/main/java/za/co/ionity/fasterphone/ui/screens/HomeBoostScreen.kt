package za.co.ionity.fasterphone.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import za.co.ionity.fasterphone.R
import za.co.ionity.fasterphone.engine.MasterBoostOrchestrator
import za.co.ionity.fasterphone.ui.FasterPhoneViewModel
import za.co.ionity.fasterphone.ui.theme.IonityColors
import za.co.ionity.fasterphone.ui.theme.IonityGlassCard
import za.co.ionity.fasterphone.ui.theme.IonityPill

@Composable
fun HomeBoostScreen(
    vm: FasterPhoneViewModel,
    onJumpToShield: () -> Unit,
    onJumpToDoctor: () -> Unit
) {
    val memory by vm.memory.collectAsState()
    val storage by vm.storage.collectAsState()
    val battery by vm.battery.collectAsState()
    val network by vm.network.collectAsState()
    val shield by vm.shieldState.collectAsState()
    val score by vm.speedScore.collectAsState()
    val isBoosting by vm.isBoosting.collectAsState()
    val boostProgress by vm.boostProgress.collectAsState()
    val boostSteps by vm.boostSteps.collectAsState()
    val statusBanner by vm.statusBanner.collectAsState()
    val tier by vm.executionTier.collectAsState()
    val smartPower by vm.repo.smartPowerSaverEnabled.collectAsState()
    val gameTurbo by vm.repo.gameTurboEnabled.collectAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "orbit")
    val pulseAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulseAngle"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IonityColors.Bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Top Bar matching www.ionity.co.za
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ionity_faster_logo),
                    contentDescription = "Faster Phone by Ionity",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, IonityColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FASTER PHONE",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp, letterSpacing = 2.sp),
                        color = IonityColors.Text
                    )
                    Text(
                        text = "BY IONITY · IONITY.CO.ZA",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = IonityColors.Cyan
                    )
                }
                IonityPill(
                    text = if (shield.isVpnActive) "SHIELD ON" else "SHIELD OFF",
                    color = if (shield.isVpnActive) IonityColors.Good else IonityColors.Orange
                )
            }
        }

        // Giant Automated One Mainscreen Button (Orbital Speed Core)
        item {
            IonityGlassCard(
                accentColor = if (isBoosting) IonityColors.Cyan else IonityColors.LineStrong
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ONE-TAP AUTOMATED ENGINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = IonityColors.Cyan
                        )
                        IonityPill(text = tier.label, color = IonityColors.Ice)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .size(214.dp)
                            .clickable(enabled = !isBoosting) { vm.runOneTapMasterBoost() },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 10.dp.toPx()
                            val inset = strokeW
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            // Ambient radial glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        IonityColors.Blue.copy(alpha = 0.32f),
                                        IonityColors.Cyan.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.52f
                                )
                            )
                            // Track arc
                            drawArc(
                                color = IonityColors.LineStrong.copy(alpha = 0.25f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            // Active Speed Score ring
                            val sweep = if (isBoosting) (boostProgress * 360f).coerceAtLeast(35f) else (score / 100f) * 360f
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(IonityColors.Blue, IonityColors.Cyan, IonityColors.Orange, IonityColors.Blue)
                                ),
                                startAngle = if (isBoosting) pulseAngle else -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }

                        // Center Orbital Button Core
                        Box(
                            modifier = Modifier
                                .size(164.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            IonityColors.Surface2,
                                            IonityColors.Bg
                                        )
                                    )
                                )
                                .border(
                                    width = 1.5.dp,
                                    brush = IonityColors.BiAccentGradient,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Boost All",
                                    tint = if (isBoosting) IonityColors.Orange else IonityColors.Cyan,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (isBoosting) "${(boostProgress * 100).toInt()}%" else "$score",
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = IonityColors.Text
                                )
                                Text(
                                    text = if (isBoosting) "BOOSTING..." else "TAP TO BOOST ALL",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = IonityColors.Cyan
                                )
                                Text(
                                    text = "DNS · RAM · SLEEP · TRIM",
                                    fontSize = 9.sp,
                                    color = IonityColors.Muted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IonityColors.Ice
                    )
                }
            }
        }

        // Live 8-Stage Boost Progress Console (visible once boost starts or finishes)
        if (boostSteps.isNotEmpty()) {
            item {
                IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.4f)) {
                    Text(
                        text = "AUTOMATED BOOST PIPELINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = IonityColors.Cyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (isBoosting) {
                        LinearProgressIndicator(
                            progress = { boostProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = IonityColors.Cyan,
                            trackColor = IonityColors.Surface2
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    boostSteps.forEach { step ->
                        val tint = when (step.status) {
                            "DONE" -> IonityColors.Good
                            "RUNNING" -> IonityColors.Orange
                            else -> IonityColors.Faint
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${step.stepIndex}. ${step.title}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                    color = IonityColors.Text
                                )
                                Text(
                                    text = step.detail,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                    color = IonityColors.Muted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Hardware & Network Telemetry Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Memory,
                    label = "RAM USAGE",
                    value = "${memory.usedPercent}%",
                    sub = "${MasterBoostOrchestrator.formatBytes(memory.availableBytes)} free",
                    accent = if (memory.usedPercent > 80) IonityColors.Orange else IonityColors.Cyan
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Storage,
                    label = "STORAGE",
                    value = "${storage.usedPercent}%",
                    sub = "${MasterBoostOrchestrator.formatBytes(storage.freeBytes)} free",
                    accent = if (storage.usedPercent > 85) IonityColors.Bad else IonityColors.Blue
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Thermostat,
                    label = "THERMAL & BATTERY",
                    value = "${"%.1f".format(battery.temperatureC)}°C · ${battery.levelPercent}%",
                    sub = battery.thermalStatusLabel,
                    accent = if (battery.temperatureC >= 39f) IonityColors.Orange else IonityColors.Good
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Speed,
                    label = "LIVE NET & DNS",
                    value = "↓${MasterBoostOrchestrator.formatBytes(network.rxBytesPerSec)}/s",
                    sub = "DNS: ${shield.activeDns.primaryIp} (${if (network.dnsCloudflareMs > 0) "${network.dnsCloudflareMs}ms" else "—"})",
                    accent = IonityColors.Cyan
                )
            }
        }

        // Quick Action Row: Brand-New Flush + Diagnose & Repair + Fast Switches
        item {
            IonityGlassCard {
                Text(
                    text = "RAPID COMMANDS",
                    style = MaterialTheme.typography.labelSmall,
                    color = IonityColors.Cyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { vm.runBrandNewFlush() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IonityColors.Blue,
                            contentColor = IonityColors.Text
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Brand-New Flush", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            vm.runDiagnosticsAndAutoRepair()
                            onJumpToDoctor()
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = IonityColors.Cyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Diagnose & Fix", fontSize = 12.sp, color = IonityColors.Cyan, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { vm.toggleSmartPowerSaver(!smartPower) },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            1.dp,
                            if (smartPower) IonityColors.Good else IonityColors.LineStrong
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (smartPower) IonityColors.Good else IonityColors.Muted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (smartPower) "Smart Power ON" else "Smart Power",
                            fontSize = 11.sp,
                            color = if (smartPower) IonityColors.Good else IonityColors.Text
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            vm.toggleGameFocusTurbo(!gameTurbo)
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            1.dp,
                            if (gameTurbo) IonityColors.Orange else IonityColors.LineStrong
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = if (gameTurbo) IonityColors.Orange else IonityColors.Muted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (gameTurbo) "Game Turbo ON" else "Game Turbo",
                            fontSize = 11.sp,
                            color = if (gameTurbo) IonityColors.Orange else IonityColors.Text
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        vm.toggleShieldVpn()
                        onJumpToShield()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, IonityColors.Cyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (shield.isVpnActive) {
                            "Shield Active · ${shield.blockedQueriesCount} Telemetry Trackers Blocked"
                        } else {
                            "Arm DNS (1.1.1.1 / 8.8.8.8) + Telemetry & GNSS Shield"
                        },
                        fontSize = 12.sp,
                        color = IonityColors.Cyan
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    accent: Color
) {
    IonityGlassCard(
        modifier = modifier,
        accentColor = accent.copy(alpha = 0.35f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = accent)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            ),
            color = IonityColors.Text
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
            color = IonityColors.Muted
        )
    }
}
