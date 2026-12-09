package com.mohk227.glassdepth

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View

/** A small card that draws one clock style, so every style shows itself. */
class StyleThumbView(
    context: Context,
    private val style: ClockStyle,
    private val tint: Int
) : View(context) {

    var isChosen = false
        set(value) {
            field = value
            invalidate()
        }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val rect = RectF(0f, 0f, w, h)
        val radius = w * 0.12f

        bgPaint.color = Color.parseColor("#141922")
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        if (isChosen) {
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = maxOf(2f, w * 0.012f)
            strokePaint.color = tint
            canvas.drawRoundRect(rect, radius, radius, strokePaint)
        }

        val clockArea = RectF(w * 0.06f, h * 0.06f, w * 0.94f, h * 0.72f)
        ClockRenderer.draw(canvas, clockArea, style.copy(timeScale = style.timeScale * 1.6f, dateScale = style.dateScale * 1.6f), tint)

        labelPaint.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        labelPaint.textSize = h * 0.11f
        labelPaint.color = if (isChosen) tint else Color.parseColor("#9AA7B8")
        labelPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(style.name, w / 2f, h * 0.93f, labelPaint)
    }
}
