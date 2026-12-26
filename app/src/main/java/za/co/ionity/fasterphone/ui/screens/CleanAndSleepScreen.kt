package za.co.ionity.fasterphone.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import za.co.ionity.fasterphone.data.AppSleepState
import za.co.ionity.fasterphone.engine.MasterBoostOrchestrator
import za.co.ionity.fasterphone.engine.StorageAndCleanerEngine
import za.co.ionity.fasterphone.ui.FasterPhoneViewModel
import za.co.ionity.fasterphone.ui.theme.IonityColors
import za.co.ionity.fasterphone.ui.theme.IonityGlassCard
import za.co.ionity.fasterphone.ui.theme.IonityPill
import za.co.ionity.fasterphone.ui.theme.IonitySectionHeader

@Composable
fun CleanAndSleepScreen(vm: FasterPhoneViewModel) {
    val ctx = LocalContext.current
    val memory by vm.memory.collectAsState()
    val storage by vm.storage.collectAsState()
    val apps by vm.managedApps.collectAsState()
    val duplicates by vm.duplicates.collectAsState()
    val residuals by vm.residuals.collectAsState()
    val largeFiles by vm.largeFiles.collectAsState()
    val isScanning by vm.isScanningStorage.collectAsState()
    val protectedCaches by vm.repo.protectedCachePackages.collectAsState()
    val accessibilityOn by vm.accessibilityConnected.collectAsState()

    var appFilter by remember { mutableStateOf("ALL") }

    val filteredApps = remember(apps, appFilter) {
        when (appFilter) {
            "DEEP" -> apps.filter { it.sleepState == AppSleepState.DEEP_SLEEP }
            "SLEEP" -> apps.filter { it.sleepState == AppSleepState.SLEEP }
            "PROTECTED" -> apps.filter { it.sleepState == AppSleepState.PROTECTED || it.isCacheProtected }
            "BLOAT" -> apps.filter { it.isPotentialBloat || it.hasBootAutoStart }
            else -> apps
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IonityColors.Bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IonitySectionHeader(
                kicker = "MEMORY · SLEEP · STORAGE",
                title = "RAM, Deep Sleep & Cleaner",
                badge = "${protectedCaches.size} Caches Protected"
            )
        }

        // RAM & Process Stopper + Dormant Deep Sleep Card
        item {
            IonityGlassCard(accentColor = IonityColors.Cyan.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = IonityColors.Cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("RAM & Process Trimmer", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${MasterBoostOrchestrator.formatBytes(memory.usedBytes)} / ${MasterBoostOrchestrator.formatBytes(memory.totalBytes)} · ZRAM ${MasterBoostOrchestrator.formatBytes(memory.swapTotalBytes)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp)
                            )
                        }
                    }
                    IonityPill(text = "${memory.usedPercent}%", color = if (memory.usedPercent > 80) IonityColors.Orange else IonityColors.Good)
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { memory.usedPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = IonityColors.Cyan,
                    trackColor = IonityColors.Surface2
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.stopUnneededProcessesAndSleep() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Close & Sleep Apps", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        },
                        border = BorderStroke(1.dp, if (accessibilityOn) IonityColors.Good else IonityColors.Cyan),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (accessibilityOn) "Auto-Engine ON" else "Enable Auto-Stop",
                            fontSize = 11.sp,
                            color = if (accessibilityOn) IonityColors.Good else IonityColors.Cyan
                        )
                    }
                }
            }
        }

        // Storage TRIM, Duplicates (SHA-256), Residual Leftovers & Large Files Card
        item {
            IonityGlassCard(accentColor = IonityColors.Blue.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = IonityColors.Blue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Storage Cleaner & TRIM", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${MasterBoostOrchestrator.formatBytes(storage.freeBytes)} free of ${MasterBoostOrchestrator.formatBytes(storage.totalBytes)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp)
                            )
                        }
                    }
                    IonityPill(text = "TRIM READY", color = IonityColors.Good)
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!StorageAndCleanerEngine.hasAllFilesAccess() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                data = Uri.parse("package:${ctx.packageName}")
                            }
                            runCatching { ctx.startActivity(intent) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, IonityColors.Orange),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "Grant All-Files Access for Deep Duplicate & Leftover Scan",
                            fontSize = 11.sp,
                            color = IonityColors.Orange
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.scanAllStorage() },
                        enabled = !isScanning,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Blue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.FolderCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isScanning) "Scanning..." else "Scan Duplicates & Junk", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { vm.runStorageTrimNow() },
                        border = BorderStroke(1.dp, IonityColors.Cyan),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, tint = IonityColors.Cyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run TRIM", fontSize = 12.sp, color = IonityColors.Cyan)
                    }
                }

                if (duplicates.isNotEmpty() || residuals.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (duplicates.isNotEmpty()) {
                            Button(
                                onClick = { vm.deleteAllDuplicates() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Orange),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = IonityColors.Bg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Remove ${duplicates.size} Dup Sets (${MasterBoostOrchestrator.formatBytes(duplicates.sumOf { it.reclaimableBytes })})",
                                    fontSize = 11.sp,
                                    color = IonityColors.Bg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (residuals.isNotEmpty()) {
                            Button(
                                onClick = { vm.deleteAllResiduals() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = IonityColors.Cyan),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    "Clean ${residuals.size} Leftovers",
                                    fontSize = 11.sp,
                                    color = IonityColors.Bg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (largeFiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "LARGE FILE HUNTER (>25 MB): ${largeFiles.size} found",
                        style = MaterialTheme.typography.labelSmall,
                        color = IonityColors.Amber
                    )
                    largeFiles.take(4).forEach { lf ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                lf.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = IonityColors.Text
                            )
                            Text(
                                MasterBoostOrchestrator.formatBytes(lf.sizeBytes),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = IonityColors.Amber
                            )
                        }
                    }
                }
            }
        }

        // App Sleep / Deep Sleep / Cache Protector / Bloatware Manager
        item {
            IonitySectionHeader(
                kicker = "CACHE PROTECTOR · DEEP SLEEP · BLOATWARE",
                title = "Apps & Auto-Start Control (${filteredApps.size})",
                badge = "Tap Lock = Protect Cache"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("ALL" to "All", "DEEP" to "Deep Sleep", "SLEEP" to "Sleep", "PROTECTED" to "Protected", "BLOAT" to "Bloat/Boot").forEach { (key, label) ->
                    FilterChip(
                        selected = appFilter == key,
                        onClick = { appFilter = key },
                        label = { Text(label, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IonityColors.Cyan.copy(alpha = 0.22f),
                            selectedLabelColor = IonityColors.Cyan
                        )
                    )
                }
            }
        }

        items(filteredApps.take(45), key = { it.packageName }) { app ->
            IonityGlassCard(
                accentColor = when {
                    app.isCacheProtected || app.sleepState == AppSleepState.PROTECTED -> IonityColors.Good.copy(alpha = 0.45f)
                    app.isPotentialBloat -> IonityColors.Orange.copy(alpha = 0.45f)
                    else -> IonityColors.Line
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${app.packageName} · Idle ${app.dormantDays}d" +
                                (if (app.hasBootAutoStart) " · AUTO-START" else "") +
                                (if (app.isPotentialBloat) " · BLOAT" else ""),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Cache Protector Toggle
                    IconButton(onClick = { vm.toggleCacheProtected(app.packageName) }) {
                        Icon(
                            imageVector = if (app.isCacheProtected) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Protect Cache",
                            tint = if (app.isCacheProtected) IonityColors.Good else IonityColors.Faint
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppSleepState.entries.forEach { state ->
                        val selected = app.sleepState == state
                        FilterChip(
                            selected = selected,
                            onClick = { vm.setAppSleepState(app.packageName, state) },
                            label = { Text(state.label, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (state) {
                                    AppSleepState.DEEP_SLEEP -> IonityColors.Violet.copy(alpha = 0.30f)
                                    AppSleepState.SLEEP -> IonityColors.Blue.copy(alpha = 0.30f)
                                    AppSleepState.PROTECTED -> IonityColors.Good.copy(alpha = 0.28f)
                                    AppSleepState.ACTIVE -> IonityColors.Cyan.copy(alpha = 0.25f)
                                },
                                selectedLabelColor = IonityColors.Text
                            )
                        )
                    }
                }
            }
        }
    }
}
