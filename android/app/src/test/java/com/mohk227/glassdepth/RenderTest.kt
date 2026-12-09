package com.mohk227.glassdepth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RenderTest {

    private val out = File(System.getProperty("glassdepth.render.dir") ?: "/tmp/render")

    private fun ctx(tint: Int = 0xFFE8B15C.toInt()) = WidgetCtx(
        now = Calendar.getInstance().apply { set(2026, 0, 31, 2, 30, 0) },
        tint = tint,
        opacity = 90,
        battery = 75,
        temp = "23°",
        condition = "مشمس",
        city = "سوهاج",
        note = "خلص المكالمات وذاكر ساعة",
        torchOn = true,
        font = "sans-serif-condensed"
    )

    @Test
    fun renderWidgetShapes() {
        out.mkdirs()
        WidgetShape.values().forEach { shape ->
            val w = 520
            val h = (w / shape.ratio).toInt().coerceAtLeast(180)
            val bitmap = WidgetArt.render(shape, w, h, ctx())
            FileOutputStream(File(out, "widget-" + shape.name + ".png")).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    @Test
    fun renderWidgetShapesOtherTint() {
        out.mkdirs()
        listOf(WidgetShape.BATTERY, WidgetShape.WEATHER, WidgetShape.QUICK).forEach { shape ->
            val w = 520
            val h = (w / shape.ratio).toInt().coerceAtLeast(180)
            val bitmap = WidgetArt.render(shape, w, h, ctx(0xFF3FC8E4.toInt()))
            FileOutputStream(File(out, "tint-" + shape.name + ".png")).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    @Test
    fun renderWallpaperNumbers() {
        out.mkdirs()
        val now = Calendar.getInstance().apply { set(2026, 0, 31, 2, 30, 0) }
        for (style in 0..2) {
            for (pos in 0..3) {
                val bitmap = Bitmap.createBitmap(540, 1000, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.parseColor("#1B2A3A"))
                BigClock.draw(
                    canvas, 540f, 1000f, now, 0xFFE8B15C.toInt(),
                    "sans-serif-condensed", style, pos, 1f, true
                )
                FileOutputStream(File(out, "wall-style" + style + "-pos" + pos + ".png")).use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    @Test
    fun renderGlassIcons() {
        out.mkdirs()
        val tints = listOf(0xFFE8B15C.toInt(), 0xFF3FC8E4.toInt(), 0xFFB69CFF.toInt())
        tints.forEachIndexed { index, tint ->
            val size = 192
            val source = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(source)
            c.drawColor(Color.parseColor("#1F6FEB"))
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = size * 0.55f
                textAlign = Paint.Align.CENTER
            }
            c.drawText("A", size / 2f, size * 0.72f, p)
            val icon = GlassIcon.render(
                android.graphics.drawable.BitmapDrawable(null, source),
                288,
                tint,
                if (index == 2) 55 else 82
            )
            FileOutputStream(File(out, "glass-icon-" + index + ".png")).use {
                icon.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            // نفس الأيقونة على خلفية غامقة وفاتحة عشان نشوف الشفافية
            val board = Bitmap.createBitmap(600, 300, Bitmap.Config.ARGB_8888)
            val bc = Canvas(board)
            bc.drawColor(Color.parseColor("#101826"))
            bc.drawRect(300f, 0f, 600f, 300f, Paint().apply { color = Color.parseColor("#E8ECF2") })
            bc.drawBitmap(icon, 6f, 6f, null)
            bc.drawBitmap(icon, 306f, 6f, null)
            FileOutputStream(File(out, "glass-icon-board-" + index + ".png")).use {
                board.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }
}
