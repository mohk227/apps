package com.mohk227.glassdepth

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences

object Prefs {

    private const val FILE = "glassdepth"

    /** بيتبعت كل ما المستخدم يغيّر إعداد، عشان الخلفية الحية تحدّث نفسها وهي شغالة. */
    const val ACTION_CHANGED = "com.mohk227.glassdepth.SETTINGS_CHANGED"

    fun notifyChanged(context: Context) {
        try {
            context.applicationContext.sendBroadcast(Intent(ACTION_CHANGED).setPackage(context.packageName))
        } catch (t: Throwable) {
            // ignore
        }
    }

    const val EFFECT_NONE = 0
    const val EFFECT_RAIN = 1
    const val EFFECT_SNOW = 2
    const val EFFECT_STARS = 3

    private fun sp(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun effect(context: Context): Int = sp(context).getInt("effect", EFFECT_NONE)

    fun setEffect(context: Context, value: Int) {
        sp(context).edit().putInt("effect", value).apply()
    }

    fun showClock(context: Context): Boolean = sp(context).getBoolean("clock", true)

    fun setShowClock(context: Context, value: Boolean) {
        sp(context).edit().putBoolean("clock", value).apply()
    }

    fun styleId(context: Context): String = sp(context).getString("style", "classic") ?: "classic"

    fun setStyleId(context: Context, value: String) {
        sp(context).edit().putString("style", value).apply()
    }

    fun style(context: Context): ClockStyle = ClockStyles.byId(styleId(context))

    fun tint(context: Context): Int = sp(context).getInt("tint", 0xFFE8B15C.toInt())

    fun setTint(context: Context, value: Int) {
        sp(context).edit().putInt("tint", value).apply()
    }

    fun font(context: Context): String = sp(context).getString("font", "sans-serif") ?: "sans-serif"

    fun setFont(context: Context, value: String) {
        sp(context).edit().putString("font", value).apply()
    }

    fun size(context: Context): Float = sp(context).getFloat("size", 1f)

    fun setSize(context: Context, value: Float) {
        sp(context).edit().putFloat("size", value).apply()
    }

    fun showDate(context: Context): Boolean = sp(context).getBoolean("showDate", true)

    fun setShowDate(context: Context, value: Boolean) {
        sp(context).edit().putBoolean("showDate", value).apply()
    }

    fun showSeconds(context: Context): Boolean = sp(context).getBoolean("showSeconds", false)

    fun setShowSeconds(context: Context, value: Boolean) {
        sp(context).edit().putBoolean("showSeconds", value).apply()
    }

    fun effectiveStyle(context: Context): ClockStyle {
        val base = style(context)
        val factor = size(context)
        return base.copy(
            showDate = showDate(context),
            showSeconds = showSeconds(context),
            timeScale = base.timeScale * factor,
            dateScale = base.dateScale * factor
        )
    }

    fun parallax(context: Context): Boolean = sp(context).getBoolean("parallax", true)

    fun isParallaxOn(context: Context): Boolean = parallax(context)

    fun setParallax(context: Context, value: Boolean) {
        sp(context).edit().putBoolean("parallax", value).apply()
    }

    fun opacity(context: Context): Int = sp(context).getInt("opacity", 82)

    fun setOpacity(context: Context, value: Int) {
        sp(context).edit().putInt("opacity", value).apply()
    }

    fun numberStyle(context: Context): Int = sp(context).getInt("numberStyle", BigClock.STYLE_SPLIT)

    fun setNumberStyle(context: Context, value: Int) {
        sp(context).edit().putInt("numberStyle", value).apply()
    }

    fun clockPos(context: Context): Int = sp(context).getInt("clockPos", BigClock.POS_TOP)

    fun setClockPos(context: Context, value: Int) {
        sp(context).edit().putInt("clockPos", value).apply()
    }

    fun note(context: Context): String = sp(context).getString("note", "") ?: ""

    fun setNote(context: Context, value: String) {
        sp(context).edit().putString("note", value).apply()
    }

    fun weatherTemp(context: Context): String = sp(context).getString("wTemp", "--°") ?: "--°"

    fun weatherText(context: Context): String = sp(context).getString("wText", "") ?: ""

    fun weatherAt(context: Context): Long = sp(context).getLong("wAt", 0L)

    fun weatherFailedAt(context: Context): Long = sp(context).getLong("wFail", 0L)

    fun setWeatherFailedAt(context: Context, value: Long) {
        sp(context).edit().putLong("wFail", value).apply()
    }

    fun weatherFailed(context: Context): Boolean = sp(context).getLong("wFail", 0L) > 0L

    fun setWeather(context: Context, temp: String, text: String) {
        sp(context).edit().putString("wTemp", temp).putString("wText", text).putLong("wAt", System.currentTimeMillis()).apply()
    }

    fun torch(context: Context): Boolean = sp(context).getBoolean("torch", false)

    fun setTorch(context: Context, value: Boolean) {
        sp(context).edit().putBoolean("torch", value).apply()
    }
}
