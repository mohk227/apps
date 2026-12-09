package com.mohk227.glassdepth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

/** Draws a phone home screen with the real widget drawing code placed on it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeTest {

    private val out = File(System.getProperty("glassdepth.render.dir") ?: "/tmp/render")

    private fun ctx() = WidgetCtx(
        now = Calendar.getInstance().apply { set(2026, 11, 9, 17, 52, 0) },
        tint = 0xFFE8B15C.toInt(),
        opacity = 92,
        battery = 75,
        temp = "23°",
        condition = "مشمس",
        city = "سوهاج",
        note = "خلص المكالمات وذاكر ساعة",
        torchOn = true,
        font = "sans-serif-condensed"
    )

    @Test
    fun renderHomeScreen() {
        out.mkdirs()
        val W = 1080
        val H = 2400
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        bg.shader = LinearGradient(
            0f, 0f, 0f, H.toFloat(),
            intArrayOf(0xFF121A26.toInt(), 0xFF1C2B3C.toInt(), 0xFF0B0D12.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader = RadialGradient(
            820f, 420f, 760f,
            intArrayOf(0x40E8B15C, 0x00000000), null, Shader.TileMode.CLAMP
        )
        c.drawCircle(820f, 420f, 760f, glow)

        // faint huge clock behind the widgets, like the live wallpaper
        BigClock.draw(
            c, W.toFloat(), H.toFloat(),
            Calendar.getInstance().apply { set(2026, 11, 9, 17, 52, 0) },
            0x2EFFFFFF, "sans-serif-condensed",
            BigClock.STYLE_SPLIT, BigClock.POS_TOP, 1f, false
        )

        val k = ctx()
        fun place(shape: WidgetShape, x: Float, y: Float, w: Float) {
            val h = w / shape.ratio
            c.save()
            c.translate(x, y)
            WidgetArt.draw(c, w, h, shape, k)
            c.restore()
        }

        val m = 36f
        val gap = 24f
        val full = W - 2 * m
        val half = (full - gap) / 2f

        var y = 300f
        place(WidgetShape.DIGITAL, m, y, full)
        y += full / WidgetShape.DIGITAL.ratio + gap
        place(WidgetShape.ANALOG, m, y, half)
        place(WidgetShape.COMPASS, m + half + gap, y, half)
        y += half / WidgetShape.ANALOG.ratio + gap
        place(WidgetShape.WEATHER, m, y, half)
        place(WidgetShape.BATTERY, m + half + gap, y, half)
        y += half / WidgetShape.BATTERY.ratio + gap
        place(WidgetShape.MUSIC, m, y, full)

        // status bar
        val sb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEFF3FA.toInt(); textSize = 32f
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }
        c.drawText("5:52", 54f, 92f, sb)
        val bat = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEFF3FA.toInt() }
        bat.style = Paint.Style.STROKE; bat.strokeWidth = 4f
        c.drawRoundRect(RectF(W - 96f, 66f, W - 58f, 96f), 6f, 6f, bat)
        bat.style = Paint.Style.FILL
        c.drawRect(W - 54f, 75f, W - 50f, 87f, bat)
        c.drawRoundRect(RectF(W - 91f, 71f, W - 66f, 91f), 3f, 3f, bat)
        // wifi
        val wifi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEFF3FA.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f
        }
        val cx = W - 140f
        c.drawArc(RectF(cx - 26f, 62f, cx + 26f, 108f), 215f, 110f, false, wifi)
        c.drawArc(RectF(cx - 15f, 72f, cx + 15f, 102f), 215f, 110f, false, wifi)
        c.drawCircle(cx, 96f, 4f, wifi)

        // page dots
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF }
        val on = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE8B15C.toInt() }
        val cy = H - 70f
        c.drawCircle(W / 2f, cy, 7f, on)
        c.drawCircle(W / 2f - 34f, cy, 7f, dot)
        c.drawCircle(W / 2f + 34f, cy, 7f, dot)

        FileOutputStream(File(out, "home-screen.png")).use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
