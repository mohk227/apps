package com.mohk227.glassdepth

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.view.KeyEvent
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews

/** Shared base for every widget shape: renders the shape into a bitmap and keeps it ticking. */
abstract class BaseWidgetProvider : AppWidgetProvider() {

    abstract val shape: WidgetShape

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { renderOne(context, manager, it) }
        schedule(context)
        if (shape == WidgetShape.WEATHER) WidgetData.refreshWeather(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        when (action) {
            ACTION_TICK, ACTION_REFRESH, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
                ids.forEach { renderOne(context, manager, it) }
                if (action == ACTION_TICK) schedule(context)
                if (shape == WidgetShape.WEATHER) WidgetData.refreshWeather(context)
            }
            ACTION_TORCH -> {
                WidgetData.toggleTorch(context)
                val manager = AppWidgetManager.getInstance(context)
                manager.getAppWidgetIds(ComponentName(context, javaClass)).forEach { renderOne(context, manager, it) }
            }
            ACTION_MEDIA_PREV -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            ACTION_MEDIA_PLAY -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            ACTION_MEDIA_NEXT -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    protected open fun renderOne(context: Context, manager: AppWidgetManager, id: Int) {
        val options = manager.getAppWidgetOptions(id)
        var widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        var heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        if (widthDp <= 0) widthDp = 220
        if (heightDp <= 0) heightDp = 110
        val density = context.resources.displayMetrics.density
        val w = (widthDp * density).toInt().coerceIn(150, 1600)
        val h = (heightDp * density).toInt().coerceIn(90, 1600)

        val views = RemoteViews(context.packageName, R.layout.widget_image)
        views.setImageViewBitmap(R.id.widget_image, WidgetArt.render(shape, w, h, WidgetData.snapshot(context)))
        views.setOnClickPendingIntent(R.id.widget_image, openApp(context))
        if (shape == WidgetShape.QUICK) {
            views.setViewVisibility(R.id.widget_hotspots, View.VISIBLE)
            views.setOnClickPendingIntent(R.id.widget_wifi, settingsPending(context, wifiAction()))
            views.setOnClickPendingIntent(R.id.widget_bt, settingsPending(context, Settings.ACTION_BLUETOOTH_SETTINGS))
            views.setOnClickPendingIntent(R.id.widget_torch, torchPending(context))
        } else {
            views.setViewVisibility(R.id.widget_hotspots, View.GONE)
        }
        if (shape == WidgetShape.MUSIC) {
            views.setViewVisibility(R.id.music_hotspots, View.VISIBLE)
            views.setOnClickPendingIntent(R.id.widget_prev, mediaPending(context, ACTION_MEDIA_PREV, 1))
            views.setOnClickPendingIntent(R.id.widget_play, mediaPending(context, ACTION_MEDIA_PLAY, 2))
            views.setOnClickPendingIntent(R.id.widget_next, mediaPending(context, ACTION_MEDIA_NEXT, 3))
        } else {
            views.setViewVisibility(R.id.music_hotspots, View.GONE)
        }
        manager.updateAppWidget(id, views)
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        return PendingIntent.getActivity(
            context, 100 + shape.ordinal, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun wifiAction(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI
        else Settings.ACTION_WIFI_SETTINGS

    private fun settingsPending(context: Context, action: String): PendingIntent {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context, 500 + action.hashCode().and(0xFFFF), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** بتبعت أمر تشغيل/إيقاف للمشغل الشغال من غير أي صلاحية. */
    private fun sendMediaKey(context: Context, keyCode: Int) {
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        } catch (t: Throwable) {
            // مفيش مشغل شغال.
        }
    }

    private fun mediaPending(context: Context, action: String, slot: Int): PendingIntent {
        val intent = Intent(context, javaClass).setAction(action)
        return PendingIntent.getBroadcast(
            context, 600 + shape.ordinal * 10 + slot, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun torchPending(context: Context): PendingIntent {
        val intent = Intent(context, javaClass).setAction(ACTION_TORCH)
        return PendingIntent.getBroadcast(
            context, 200 + shape.ordinal, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun schedule(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val next = (now / 60000L + 1L) * 60000L
        val intent = Intent(context, javaClass).setAction(ACTION_TICK)
        val pending = PendingIntent.getBroadcast(
            context, 300 + shape.ordinal, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
                manager.set(AlarmManager.RTC, next, pending)
            } else {
                manager.setExact(AlarmManager.RTC, next, pending)
            }
        } catch (t: Throwable) {
            // لو النظام رفض الجدولة، الودجت بيتحدث عند أقرب فرصة تانية.
        }
    }

    companion object {
        const val ACTION_TICK = "com.mohk227.glassdepth.TICK"
        const val ACTION_REFRESH = "com.mohk227.glassdepth.REFRESH"
        const val ACTION_TORCH = "com.mohk227.glassdepth.TORCH"
        const val ACTION_MEDIA_PREV = "com.mohk227.glassdepth.MEDIA_PREV"
        const val ACTION_MEDIA_PLAY = "com.mohk227.glassdepth.MEDIA_PLAY"
        const val ACTION_MEDIA_NEXT = "com.mohk227.glassdepth.MEDIA_NEXT"
    }
}

class DigitalWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.DIGITAL
}

class AnalogWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.ANALOG
}

class BatteryWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.BATTERY
}

class WeatherWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.WEATHER
}

class CompassWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.COMPASS
}

class MusicWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.MUSIC
}

class NotesWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.NOTES
}

class QuickWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.QUICK
}

class QuoteWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.QUOTE
}

class DateWidget : BaseWidgetProvider() {
    override val shape = WidgetShape.DATE
}

/** Redraws every widget the user has on the home screen. */
object Widgets {

    private val classes = listOf(
        GlassClockWidget::class.java,
        AnalogWidget::class.java,
        BatteryWidget::class.java,
        WeatherWidget::class.java,
        CompassWidget::class.java,
        MusicWidget::class.java,
        NotesWidget::class.java,
        QuickWidget::class.java,
        QuoteWidget::class.java,
        DateWidget::class.java
    )

    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        classes.forEach { cls ->
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, cls)
                    .setAction(BaseWidgetProvider.ACTION_REFRESH)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                context.sendBroadcast(intent)
            }
        }
    }
}
