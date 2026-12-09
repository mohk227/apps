package com.mohk227.glassdepth

import android.content.Context
import android.content.SharedPreferences

object Prefs {

    private const val FILE = "glassdepth"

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
}
