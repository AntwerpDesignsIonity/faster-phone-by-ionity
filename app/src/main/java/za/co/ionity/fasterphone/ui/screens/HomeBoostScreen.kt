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
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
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
import za.co.ionity.fasterphone.ui.theme.IonityGradientButton
import za.co.ionity.fasterphone.ui.theme.IonityPill
import kotlin.math.cos
import kotlin.math.sin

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
    val lastDelta by vm.lastBoostDelta.collectAsState()
    val statusBanner by vm.statusBanner.collectAsState()
    val tier by vm.executionTier.collectAsState()
    val smartPower by vm.repo.smartPowerSaverEnabled.collectAsState()
    val gameTurbo by vm.repo.gameTurboEnabled.collectAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "orbit")
    val pulseAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulseAngle"
    )

    val grade = when {
        score >= 92 -> "A+"
        score >= 82 -> "A"
        score >= 70 -> "B"
        score >= 55 -> "C"
        else -> "D"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Top Bar matching www.ionity.co.za glass nav with official wordmark
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x9907080D))
                    .border(1.dp, IonityColors.LineStrong.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ionity_faster_logo),
                    contentDescription = "Faster Phone by Ionity",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, IonityColors.Cyan.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(id = R.drawable.ionity_wordmark_official),
                        contentDescription = "Ionity Global",
                        modifier = Modifier.height(20.dp)
                    )
                    Text(
                        text = "FASTER PHONE v2.0 · IONITY.CO.ZA",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
                        color = IonityColors.Cyan
                    )
                }
                IonityPill(
                    text = if (shield.isVpnActive) "SHIELD ON" else "SHIELD OFF",
                    color = if (shield.isVpnActive) IonityColors.Good else IonityColors.Orange
                )
            }
        }

        // Giant Automated One Mainscreen Button (Ionity Orbital Dot-Sphere + Speed Core)
        item {
            IonityGlassCard(
                accentColor = if (isBoosting) IonityColors.Cyan else IonityColors.Blue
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
                            text = "01 · AUTOMATED ONE-TAP CORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = IonityColors.Cyan
                        )
                        IonityPill(text = "GRADE $grade · ${tier.label.substringBefore(" ")}", color = IonityColors.Ice)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .size(226.dp)
                            .clickable(enabled = !isBoosting) { vm.runOneTapMasterBoost() },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 10.dp.toPx()
                            val inset = strokeW + 8.dp.toPx()
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            // Ambient multi-radial Ionity glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        IonityColors.Blue.copy(alpha = 0.38f),
                                        IonityColors.Cyan.copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.54f
                                )
                            )
                            // Outer orbital dot-nodes (inspired by www.ionity.co.za dot-sphere)
                            val dotRingRadius = size.minDimension * 0.47f
                            for (i in 0 until 24) {
                                val deg = i * 15f + pulseAngle * 0.4f
                                val rad = Math.toRadians(deg.toDouble())
                                val dx = center.x + (cos(rad) * dotRingRadius).toFloat()
                                val dy = center.y + (sin(rad) * dotRingRadius).toFloat()
                                drawCircle(
                                    color = if (i % 6 == 0) IonityColors.Orange.copy(alpha = 0.85f) else IonityColors.Cyan.copy(alpha = 0.35f),
                                    radius = if (i % 6 == 0) 3.dp.toPx() else 1.8.dp.toPx(),
                                    center = Offset(dx, dy)
                                )
                            }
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
                            val sweep = if (isBoosting) (boostProgress * 360f).coerceAtLeast(40f) else (score / 100f) * 360f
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
                                    Brush.radialGradient(
                                        listOf(IonityColors.Surface2, IonityColors.Bg)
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
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = IonityColors.Text
                                )
                                Text(
                                    text = if (isBoosting) "OPTIMIZING..." else "BOOST ALL",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.4.sp,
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

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IonityColors.Ice
                    )

                    // Measurable Before / After Boost Delta Ribbon
                    if (lastDelta != null) {
                        val d = lastDelta!!
                        val gain = d.scoreAfter - d.scoreBefore
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(IonityColors.Good.copy(alpha = 0.10f))
                                .border(1.dp, IonityColors.Good.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LAST BOOST: ${d.scoreBefore}→${d.scoreAfter} (${if (gain >= 0) "+$gain" else "$gain"})",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = IonityColors.Good
                            )
                            Text(
                                text = "${MasterBoostOrchestrator.formatBytes(d.ramReclaimedBytes + d.junkFreedBytes)} · ${d.deepSleptApps} slept",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = IonityColors.Ice
                            )
                        }
                    }
                }
            }
        }

        // Live 8-Stage Boost Progress Console
        if (boostSteps.isNotEmpty()) {
            item {
                IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.55f)) {
                    Text(
                        text = "02 · AUTOMATED BOOST PIPELINE",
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
                                    text = "0${step.stepIndex} · ${step.title}",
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
                    label = "THERMAL & POWER",
                    value = "${"%.1f".format(battery.temperatureC)}°C · ${battery.levelPercent}%",
                    sub = "${"%.1f".format(battery.powerWatts)}W · ${if (battery.cpuFreqMhz > 0) "${battery.cpuFreqMhz}MHz" else battery.thermalStatusLabel}",
                    accent = if (battery.temperatureC >= 39f) IonityColors.Orange else IonityColors.Good
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Speed,
                    label = "LIVE NET & DOH",
                    value = "↓${MasterBoostOrchestrator.formatBytes(network.rxBytesPerSec)}/s",
                    sub = "${shield.activeDns.primaryIp} · ${network.activeSocketsCount} sockets",
                    accent = IonityColors.Cyan
                )
            }
        }

        // Quick Action Row: Brand-New Flush + Diagnose & Repair + Fast Switches + Panic Lockdown
        item {
            IonityGlassCard(accentColor = IonityColors.LineStrong) {
                Text(
                    text = "03 · RAPID COMMANDS & PANIC LOCKDOWN",
                    style = MaterialTheme.typography.labelSmall,
                    color = IonityColors.Cyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IonityGradientButton(
                        text = "BRAND-NEW FLUSH",
                        onClick = { vm.runBrandNewFlush() },
                        modifier = Modifier.weight(1f)
                    )
                    IonityGradientButton(
                        text = "DIAGNOSE & FIX",
                        onClick = {
                            vm.runDiagnosticsAndAutoRepair()
                            onJumpToDoctor()
                        },
                        modifier = Modifier.weight(1f),
                        brush = IonityColors.WarmGradient
                    )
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
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (smartPower) IonityColors.Good else IonityColors.Muted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (smartPower) "Smart Power ON" else "Smart Power",
                            fontSize = 11.sp,
                            color = if (smartPower) IonityColors.Good else IonityColors.Text
                        )
                    }

                    OutlinedButton(
                        onClick = { vm.toggleGameFocusTurbo(!gameTurbo) },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            1.dp,
                            if (gameTurbo) IonityColors.Orange else IonityColors.LineStrong
                        ),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = if (gameTurbo) IonityColors.Orange else IonityColors.Muted,
                            modifier = Modifier.size(15.dp)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            vm.toggleShieldVpn()
                            onJumpToShield()
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Cyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = IonityColors.Cyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (shield.isVpnActive) "Shield (${shield.blockedQueriesCount})" else "Arm Gravity Shield",
                            fontSize = 11.sp,
                            color = IonityColors.Cyan
                        )
                    }
                    OutlinedButton(
                        onClick = { vm.engageEmergencyPanicLockdown() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, IonityColors.Bad.copy(alpha = 0.75f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Panic Lockdown", fontSize = 11.sp, color = IonityColors.Bad, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tip: Pin the 'Faster Phone · 1-Tap Boost' Home Widget or 'Ionity Boost' / 'Ionity Shield' Quick Settings tiles.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
                    color = IonityColors.Faint
                )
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
        accentColor = accent.copy(alpha = 0.45f)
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
                fontSize = 15.sp,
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
