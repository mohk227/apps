package com.mohk227.glassdepth

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews

private const val ACTION_TICK = "com.mohk227.glassdepth.WIDGET_TICK"
private const val TICK_REQUEST = 4201

/** Glass clock widget: time, date and battery, refreshed every minute. */
class GlassClockWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) update(context, manager, id)
        if (appWidgetIds.isNotEmpty()) scheduleTick(context)
    }

    override fun onReceive(context: Context, intent: Intent?) {
        super.onReceive(context, intent)
        val action = intent?.action ?: return
        val refresh = action == ACTION_TICK ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (!refresh) return
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, GlassClockWidget::class.java))
        for (id in ids) update(context, manager, id)
        if (ids.isNotEmpty()) scheduleTick(context)
    }

    override fun onDisabled(context: Context) {
        cancelTick(context)
        super.onDisabled(context)
    }

    private fun update(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_glass_clock)
        views.setTextViewText(R.id.w_time, ClockText.time())
        views.setTextViewText(R.id.w_date, ClockText.date())
        views.setTextViewText(R.id.w_battery, ClockText.batteryText(context))
        val open = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context, 0, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.w_root, pending)
        manager.updateAppWidget(id, views)
    }

    private fun scheduleTick(context: Context) {
        try {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            manager.setRepeating(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + 60000L,
                60000L,
                tickIntent(context)
            )
        } catch (t: Throwable) {
            // widgets still refresh on the system's half-hour update
        }
    }

    private fun cancelTick(context: Context) {
        try {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            manager.cancel(tickIntent(context))
        } catch (t: Throwable) {
            // ignore
        }
    }

    private fun tickIntent(context: Context): PendingIntent {
        val intent = Intent(context, GlassClockWidget::class.java)
        intent.action = ACTION_TICK
        return PendingIntent.getBroadcast(
            context, TICK_REQUEST, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
