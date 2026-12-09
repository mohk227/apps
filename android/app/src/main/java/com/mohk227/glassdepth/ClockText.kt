package com.mohk227.glassdepth

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.util.Calendar

/** Time, date and battery text shared by the app, the wallpaper and the widget. */
object ClockText {

    private val days = arrayOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val months = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun time(): String {
        val c = Calendar.getInstance()
        return pad(c.get(Calendar.HOUR_OF_DAY)) + ":" + pad(c.get(Calendar.MINUTE))
    }

    fun date(): String {
        val c = Calendar.getInstance()
        val day = days[c.get(Calendar.DAY_OF_WEEK) - 1]
        return day + "، " + c.get(Calendar.DAY_OF_MONTH) + " " + months[c.get(Calendar.MONTH)]
    }

    fun dayName(now: Calendar): String = days[now.get(Calendar.DAY_OF_WEEK) - 1]

    fun monthName(now: Calendar): String = months[now.get(Calendar.MONTH)]

    fun battery(context: Context): Int {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) level * 100 / scale else -1
        } catch (t: Throwable) {
            -1
        }
    }

    fun batteryText(context: Context): String {
        val value = battery(context)
        return if (value >= 0) context.getString(R.string.widget_battery, value) else ""
    }

    private fun pad(value: Int): String = if (value < 10) "0" + value else value.toString()
}
