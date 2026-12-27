package za.co.ionity.fasterphone.service

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import za.co.ionity.fasterphone.FasterPhoneApp
import za.co.ionity.fasterphone.R
import za.co.ionity.fasterphone.engine.MalwareSpywareScannerEngine
import java.util.concurrent.TimeUnit

/**
 * Interval Malware & Spyware Security Scanner powered by WorkManager.
 * Runs cleanly on user-configured intervals (6h / 12h / 24h / Weekly).
 */
class SecurityScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val findings = MalwareSpywareScannerEngine.runFullSecurityScan(applicationContext)
        val highOrMedium = findings.filter { it.severity == "HIGH" || it.severity == "MEDIUM" }
        if (highOrMedium.isNotEmpty()) {
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val notif = NotificationCompat.Builder(applicationContext, FasterPhoneApp.CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_stat_ionity_shield)
                .setContentTitle("Ionity Security Guard: ${highOrMedium.size} Suspicious App(s)")
                .setContentText("Flagged: ${highOrMedium.take(3).joinToString { it.appName }}. Open Doctor & Lab to inspect.")
                .setAutoCancel(true)
                .build()
            runCatching { nm?.notify(9869, notif) }
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "ionity_malware_spyware_scan"

        fun syncInterval(context: Context, enabled: Boolean, intervalHours: Int) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val req = PeriodicWorkRequestBuilder<SecurityScanWorker>(
                intervalHours.toLong().coerceAtLeast(6L),
                TimeUnit.HOURS
            ).build()
            wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
