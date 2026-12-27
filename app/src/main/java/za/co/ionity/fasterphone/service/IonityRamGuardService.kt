package za.co.ionity.fasterphone.service

import android.app.ActivityManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import za.co.ionity.fasterphone.FasterPhoneApp
import za.co.ionity.fasterphone.R
import za.co.ionity.fasterphone.data.PreferencesRepository
import za.co.ionity.fasterphone.data.RamGuardLiveState
import za.co.ionity.fasterphone.engine.AndroidCompatAuditor
import za.co.ionity.fasterphone.engine.MasterBoostOrchestrator
import za.co.ionity.fasterphone.engine.MemoryAndProcessEngine
import za.co.ionity.fasterphone.ui.MainActivity

/**
 * User-Opt-In Background RAM Boost & Permanent End-Task Service.
 * Runs cleanly on a configurable interval (down to 30 seconds!) to reclaim RAM
 * and automatically terminate draining non-official apps in the user's Permanent End-Task list.
 */
class IonityRamGuardService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopGuard()
            return START_NOT_STICKY
        }
        val repo = PreferencesRepository(this)
        val intervalSec = repo.ramGuardIntervalSeconds.value.coerceIn(30, 3600)
        startForegroundGuard(intervalSec)
        startLoop(repo, intervalSec)
        return START_STICKY
    }

    private fun startForegroundGuard(intervalSec: Int) {
        val openIntent = PendingIntent.getActivity(
            this,
            9870,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            9871,
            Intent(this, IonityRamGuardService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = NotificationCompat.Builder(this, FasterPhoneApp.CHANNEL_SHIELD)
            .setSmallIcon(R.drawable.ic_stat_ionity_shield)
            .setContentTitle("Ionity RAM Guard · Every ${intervalSec}s")
            .setContentText("Monitoring RAM & permanently ending marked draining non-official apps.")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Pause Guard", stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }
    }

    private fun startLoop(repo: PreferencesRepository, intervalSec: Int) {
        loopJob?.cancel()
        loopJob = scope.launch {
            var cycles = _liveState.value.cyclesCompleted
            var endedTotal = _liveState.value.totalTasksEnded
            var freedTotal = _liveState.value.totalRamReclaimedBytes

            while (isActive) {
                val before = MemoryAndProcessEngine.readMemorySnapshot(this@IonityRamGuardService)
                val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val protected = repo.protectedAppPackages.value
                val permanentTargets = repo.permanentEndTaskPackages.value.filter { it !in protected && it != packageName }
                val hasRoot = AndroidCompatAuditor.isRootAvailable()

                var endedThisCycle = 0
                for (pkg in permanentTargets) {
                    if (hasRoot) {
                        val (ok, _) = AndroidCompatAuditor.runPrivilegedShell("am force-stop $pkg")
                        if (ok) endedThisCycle++
                        AndroidCompatAuditor.runPrivilegedShell("am set-standby-bucket $pkg restricted")
                    } else {
                        runCatching { am?.killBackgroundProcesses(pkg) }
                        endedThisCycle++
                    }
                }

                // Trigger Accessibility queue automatically if enabled & permanent targets exist on Android 14+
                if (!hasRoot && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    permanentTargets.isNotEmpty() && AndroidCompatAuditor.isAccessibilityActive(this@IonityRamGuardService)
                ) {
                    IonityAutomationAccessibilityService.enqueueBatch(
                        permanentTargets.take(6),
                        IonityAutomationAccessibilityService.QueueMode.FORCE_STOP
                    )
                }

                System.gc()
                val after = MemoryAndProcessEngine.readMemorySnapshot(this@IonityRamGuardService)
                val reclaimed = (after.availableBytes - before.availableBytes).coerceAtLeast(0L)
                cycles++
                endedTotal += endedThisCycle
                freedTotal += reclaimed

                _liveState.value = RamGuardLiveState(
                    isRunning = true,
                    intervalSeconds = intervalSec,
                    cyclesCompleted = cycles,
                    totalTasksEnded = endedTotal,
                    totalRamReclaimedBytes = freedTotal,
                    lastRunSummary = "Cycle #$cycles · ${permanentTargets.size} permanent end-task targets · ${MasterBoostOrchestrator.formatBytes(reclaimed)} reclaimed"
                )
                delay(intervalSec * 1000L)
            }
        }
    }

    private fun stopGuard() {
        loopJob?.cancel()
        loopJob = null
        _liveState.value = _liveState.value.copy(
            isRunning = false,
            lastRunSummary = "RAM Guard paused by user."
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        loopJob?.cancel()
        scope.cancel()
        _liveState.value = _liveState.value.copy(isRunning = false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "za.co.ionity.fasterphone.action.START_RAM_GUARD"
        const val ACTION_STOP = "za.co.ionity.fasterphone.action.STOP_RAM_GUARD"
        private const val NOTIFICATION_ID = 9872

        private val _liveState = MutableStateFlow(RamGuardLiveState())
        val liveState: StateFlow<RamGuardLiveState> = _liveState.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, IonityRamGuardService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, IonityRamGuardService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
