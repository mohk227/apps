package com.mohk227.glassdepth

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

/** Live data behind the widgets: battery, weather, torch. */
object WidgetData {

    private const val LAT = 26.5591
    private const val LON = 31.6948
    private const val CITY = "سوهاج"
    private const val FRESH_MS = 30 * 60 * 1000L

    fun battery(context: Context): Int {
        return try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        } catch (t: Throwable) {
            -1
        }
    }

    fun snapshot(context: Context): WidgetCtx = WidgetCtx(
        now = Calendar.getInstance(),
        tint = Prefs.tint(context),
        opacity = Prefs.opacity(context),
        battery = battery(context),
        temp = Prefs.weatherTemp(context),
        condition = Prefs.weatherText(context),
        city = CITY,
        note = Prefs.note(context),
        torchOn = Prefs.torch(context),
        font = Prefs.font(context)
    )

    fun refreshWeather(context: Context) {
        if (System.currentTimeMillis() - Prefs.weatherAt(context) < FRESH_MS) return
        val app = context.applicationContext
        Thread {
            try {
                val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$LAT&longitude=$LON&current=temperature_2m,weather_code")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.requestMethod = "GET"
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val current = JSONObject(body).getJSONObject("current")
                val temp = Math.round(current.getDouble("temperature_2m")).toString() + "°"
                Prefs.setWeather(app, temp, condition(current.getInt("weather_code")))
                Widgets.refreshAll(app)
            } catch (t: Throwable) {
                // بدون شبكة: الودجت بيفضل يعرض آخر قراءة محفوظة.
            }
        }.start()
    }

    fun condition(code: Int): String = when (code) {
        0 -> "صافي"
        1, 2 -> "غائم جزئي"
        3 -> "غائم"
        45, 48 -> "شبورة"
        in 51..57 -> "رذاذ"
        in 61..67 -> "مطر"
        in 71..77 -> "تلج"
        in 80..82 -> "زخات مطر"
        in 85..86 -> "زخات تلج"
        in 95..99 -> "عاصفة رعدية"
        else -> "—"
    }

    fun toggleTorch(context: Context): Boolean {
        val want = !Prefs.torch(context)
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull { cameraId ->
                cm.getCameraCharacteristics(cameraId).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (id != null) {
                cm.setTorchMode(id, want)
                Prefs.setTorch(context, want)
            }
        } catch (t: Throwable) {
            // مفيش فلاش متاح أو الكاميرا مشغولة.
        }
        return Prefs.torch(context)
    }
}
