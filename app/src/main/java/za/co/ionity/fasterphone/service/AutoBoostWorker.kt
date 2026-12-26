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
import za.co.ionity.fasterphone.data.PreferencesRepository
import za.co.ionity.fasterphone.engine.MemoryAndProcessEngine
import za.co.ionity.fasterphone.engine.PowerAndDiagnosticsEngine
import za.co.ionity.fasterphone.engine.StorageAndCleanerEngine
import java.util.concurrent.TimeUnit

/**
 * Bonus Feature #6 & #7: Smart Auto-Boost Scheduler + 80% Charge Guard / Thermal Watchdog.
 */
class AutoBoostWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = PreferencesRepository(applicationContext)
        val battery = PowerAndDiagnosticsEngine.readBatteryThermalSnapshot(applicationContext)

        // 1. Safe cache & temp maintenance respecting Cache Protector
        StorageAndCleanerEngine.runStorageTrim(applicationContext, repo.protectedCachePackages.value)

        // 2. Optimize background memory if permitted
        val apps = MemoryAndProcessEngine.scanManagedApps(applicationContext, repo)
        MemoryAndProcessEngine.optimizeMemoryAndSleepApps(applicationContext, apps, repo)
        repo.recordBoostNow()

        // 3. Charge Guard (80% battery longevity alert) & Thermal Guard notification
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm != null) {
            val alertMsg = when {
                repo.chargeGuardEnabled.value && battery.isCharging && battery.levelPercent >= repo.chargeGuardLimit.value ->
                    "Battery reached ${battery.levelPercent}% (Charge Guard limit ${repo.chargeGuardLimit.value}%). Unplug to extend battery lifespan."
                battery.temperatureC >= 41.0f ->
                    "Thermal Guard Warning: Device is ${"%.1f".format(battery.temperatureC)}°C. Open Faster Phone by Ionity to cool down."
                else -> null
            }
            if (alertMsg != null) {
                val notif = NotificationCompat.Builder(applicationContext, FasterPhoneApp.CHANNEL_ALERTS)
                    .setSmallIcon(R.drawable.ic_stat_ionity_shield)
                    .setContentTitle("Faster Phone by Ionity · Health Guard")
                    .setContentText(alertMsg)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(alertMsg))
                    .setAutoCancel(true)
                    .build()
                runCatching { nm.notify(9862, notif) }
            }
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "ionity_auto_boost_periodic"

        fun syncSchedule(context: Context, enabled: Boolean, intervalHours: Int) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val request = PeriodicWorkRequestBuilder<AutoBoostWorker>(
                intervalHours.toLong().coerceAtLeast(1L),
                TimeUnit.HOURS
            ).build()
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
