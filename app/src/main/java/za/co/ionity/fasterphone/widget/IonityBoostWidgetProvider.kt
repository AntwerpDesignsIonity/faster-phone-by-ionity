package za.co.ionity.fasterphone.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import za.co.ionity.fasterphone.R
import za.co.ionity.fasterphone.engine.MasterBoostOrchestrator
import za.co.ionity.fasterphone.engine.MemoryAndProcessEngine
import za.co.ionity.fasterphone.service.IonityShieldVpnService
import za.co.ionity.fasterphone.ui.MainActivity

/**
 * Android Home Screen 1-Tap Boost Widget ("Automated One Mainscreen Button").
 * Displays live RAM headroom & Shield status and triggers an immediate automated Boost on tap.
 */
class IonityBoostWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        const val EXTRA_AUTO_BOOST = "za.co.ionity.fasterphone.EXTRA_AUTO_BOOST"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, IonityBoostWidgetProvider::class.java))
            ids.forEach { updateSingleWidget(context, manager, it) }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val mem = MemoryAndProcessEngine.readMemorySnapshot(context)
            val shield = IonityShieldVpnService.liveState.value
            val statusText = "RAM ${mem.usedPercent}% (${MasterBoostOrchestrator.formatBytes(mem.availableBytes)} free) · " +
                if (shield.isVpnActive) "DNS ${shield.activeDns.primaryIp}" else "Shield Standby"

            val boostIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_AUTO_BOOST, true)
            }
            val boostPending = PendingIntent.getActivity(
                context,
                9865,
                boostIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_ionity_boost).apply {
                setTextViewText(R.id.widget_stats, statusText)
                setOnClickPendingIntent(R.id.widget_boost_btn, boostPending)
                setOnClickPendingIntent(R.id.widget_root, boostPending)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
