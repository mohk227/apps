package com.mohk227.glassdepth

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

/** Phone-shaped live preview of the wallpaper: background, cut-out subject, huge clock numbers. */
class PreviewView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private var bg: Bitmap? = null
    private var fg: Bitmap? = null
    private val frame = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        load()
    }

    fun refresh() {
        load()
        invalidate()
    }

    private fun load() {
        bg = try {
            ImageStore.loadBg(context)
        } catch (t: Throwable) {
            null
        }
        fg = try {
            ImageStore.loadFg(context)
        } catch (t: Throwable) {
            null
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val radius = min(w, h) * 0.12f
        val rect = RectF(0f, 0f, w, h)

        canvas.save()
        val clip = Path()
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
        canvas.clipPath(clip)

        val image = bg
        if (image != null) {
            drawCrop(canvas, image, rect)
        } else {
            val shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(0xFF1D3348.toInt(), 0xFF0A0F16.toInt(), 0xFF1A2430.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            val sky = Paint()
            sky.shader = shader
            canvas.drawRect(rect, sky)
        }

        val subject = fg
        if (subject != null) {
            drawCrop(canvas, subject, rect)
        } else {
            drawSilhouette(canvas, w, h)
        }

        BigClock.draw(
            canvas, w, h, Calendar.getInstance(),
            Prefs.tint(context), Prefs.font(context), Prefs.numberStyle(context),
            Prefs.clockPos(context), Prefs.size(context), Prefs.showDate(context)
        )
        canvas.restore()

        frame.style = Paint.Style.STROKE
        frame.strokeWidth = max(2f, min(w, h) * 0.010f)
        frame.color = 0x33FFFFFF
        canvas.drawRoundRect(rect, radius, radius, frame)
    }

    private fun drawCrop(canvas: Canvas, bitmap: Bitmap, rect: RectF) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        if (bw <= 0f || bh <= 0f) return
        val scale = max(rect.width() / bw, rect.height() / bh)
        val dw = bw * scale
        val dh = bh * scale
        val left = rect.left + (rect.width() - dw) / 2f
        val top = rect.top + (rect.height() - dh) / 2f
        val dest = RectF(left, top, left + dw, top + dh)
        canvas.drawBitmap(bitmap, null, dest, null)
    }

    private fun drawSilhouette(canvas: Canvas, w: Float, h: Float) {
        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.color = 0x33000000
        val headR = w * 0.13f
        val cx = w * 0.5f
        val cy = h * 0.52f
        canvas.drawCircle(cx, cy, headR, body)
        val shoulders = RectF(cx - w * 0.34f, cy + headR * 0.75f, cx + w * 0.34f, h + headR)
        canvas.drawRoundRect(shoulders, w * 0.18f, w * 0.18f, body)
        val hint = Paint(Paint.ANTI_ALIAS_FLAG)
        hint.color = 0x66FFFFFF
        hint.textAlign = Paint.Align.CENTER
        hint.textSize = w * 0.038f
        canvas.drawText("قص صورة لتفعيل الخلفية", cx, h * 0.94f, hint)
        val line = Paint(Paint.ANTI_ALIAS_FLAG)
        line.color = Color.TRANSPARENT
        line.strokeWidth = 0f
        canvas.drawPoint(0f, 0f, line)
    }
}
