package za.co.ionity.fasterphone

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class FasterPhoneApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val shieldChannel = NotificationChannel(
                CHANNEL_SHIELD,
                "Ionity DNS & Telemetry Shield",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active local VPN DNS optimizer, telemetry blocker, and network blackout shield."
                setShowBadge(false)
            }
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Ionity Health & Charge Guard",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Thermal guard, 80% battery charge guard, and scheduled boost alerts."
            }
            nm.createNotificationChannel(shieldChannel)
            nm.createNotificationChannel(alertsChannel)
        }
    }

    companion object {
        const val CHANNEL_SHIELD = "ionity_shield_vpn"
        const val CHANNEL_ALERTS = "ionity_health_alerts"
    }
}
