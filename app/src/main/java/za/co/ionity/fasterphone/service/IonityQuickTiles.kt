package za.co.ionity.fasterphone.service

import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import za.co.ionity.fasterphone.ui.MainActivity
import za.co.ionity.fasterphone.widget.IonityBoostWidgetProvider

/**
 * Android Quick Settings Tile #1: One-Tap Ionity Automated Boost from the notification shade.
 * Uses Android 14+ PendingIntent startActivityAndCollapse API cleanly.
 */
@RequiresApi(Build.VERSION_CODES.N)
class IonityBoostTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "Ionity Boost"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = "1-Tap Optimize"
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(IonityBoostWidgetProvider.EXTRA_AUTO_BOOST, true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                9866,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

/**
 * Android Quick Settings Tile #2: One-Tap Ionity DNS + Telemetry Shield toggle.
 */
@RequiresApi(Build.VERSION_CODES.N)
class IonityShieldTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val live = IonityShieldVpnService.liveState.value
        if (live.isVpnActive) {
            IonityShieldVpnService.stop(this)
        } else if (VpnService.prepare(this) == null) {
            IonityShieldVpnService.startOrReload(this, flush = false)
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(
                    this,
                    9867,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
        syncTileState()
    }

    private fun syncTileState() {
        val live = IonityShieldVpnService.liveState.value
        qsTile?.apply {
            state = if (live.isVpnActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "Ionity Shield"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = if (live.isVpnActive) live.activeDns.primaryIp else "Off"
            }
            updateTile()
        }
    }
}
