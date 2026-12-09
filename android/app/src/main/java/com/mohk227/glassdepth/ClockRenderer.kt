package com.mohk227.glassdepth

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import java.util.Calendar

/** Draws a styled clock inside a rectangle. Shared by the preview, the wallpaper and the thumbnails. */
object ClockRenderer {

    fun timeText(now: Calendar, seconds: Boolean): String {
        val h = two(now.get(Calendar.HOUR_OF_DAY))
        val m = two(now.get(Calendar.MINUTE))
        return if (seconds) h + ":" + m + ":" + two(now.get(Calendar.SECOND)) else h + ":" + m
    }

    fun dateText(now: Calendar): String {
        val day = ClockText.dayName(now)
        return day + "، " + now.get(Calendar.DAY_OF_MONTH) + " " + ClockText.monthName(now)
    }

    fun draw(canvas: Canvas, area: RectF, style: ClockStyle, tint: Int, now: Calendar = Calendar.getInstance()) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val timeSize = area.width() * style.timeScale
        val dateSize = area.width() * style.dateScale

        paint.typeface = style.typeface()
        paint.textSize = timeSize
        paint.letterSpacing = style.tracking
        val time = timeText(now, style.showSeconds)
        val timeWidth = paint.measureText(time)
        val timeHeight = paint.fontMetrics.let { it.descent - it.ascent }

        paint.textSize = dateSize
        val date = dateText(now)
        val dateWidth = paint.measureText(date)
        val dateHeight = paint.fontMetrics.let { it.descent - it.ascent }

        val blockWidth = maxOf(timeWidth, if (style.showDate) dateWidth else 0f)
        val gap = if (style.showDate) dateSize * 0.75f else 0f
        val blockHeight = timeHeight + gap + (if (style.showDate) dateHeight else 0f)

        val padX = area.width() * 0.055f
        val padY = area.height() * 0.035f
        val panelWidth = blockWidth + padX * 2f
        val panelHeight = blockHeight + padY * 2f

        val left: Float = when (style.align) {
            ClockStyle.Align.START -> area.left + area.width() * 0.06f
            ClockStyle.Align.CENTER -> area.centerX() - panelWidth / 2f
            ClockStyle.Align.END -> area.right - area.width() * 0.06f - panelWidth
        }
        val top: Float = when (style.vPos) {
            ClockStyle.VPos.TOP -> area.top + area.height() * 0.10f
            ClockStyle.VPos.CENTER -> area.centerY() - panelHeight / 2f
            ClockStyle.VPos.BOTTOM -> area.bottom - area.height() * 0.16f - panelHeight
        }
        val panel = RectF(left, top, left + panelWidth, top + panelHeight)
        val radius = minOf(panelHeight * 0.34f, area.width() * 0.09f)

        when (style.panel) {
            ClockStyle.Panel.GLASS -> {
                paint.shader = LinearGradient(
                    panel.left, panel.top, panel.left, panel.bottom,
                    0x40FFFFFF, 0x12FFFFFF, Shader.TileMode.CLAMP
                )
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(panel, radius, radius, paint)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = maxOf(1f, area.width() * 0.0035f)
                paint.color = 0x55FFFFFF
                canvas.drawRoundRect(panel, radius, radius, paint)
                paint.style = Paint.Style.FILL
            }
            ClockStyle.Panel.STROKE -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = maxOf(1.5f, area.width() * 0.005f)
                paint.color = withAlpha(tint, 190)
                canvas.drawRoundRect(panel, radius * 0.6f, radius * 0.6f, paint)
                paint.style = Paint.Style.FILL
            }
            ClockStyle.Panel.BAR -> {
                paint.color = withAlpha(tint, 60)
                canvas.drawRoundRect(panel, radius * 0.5f, radius * 0.5f, paint)
                paint.color = withAlpha(tint, 230)
                val barHeight = maxOf(2f, area.width() * 0.006f)
                canvas.drawRect(panel.left + padX * 0.4f, panel.bottom, panel.right - padX * 0.4f, panel.bottom + barHeight, paint)
            }
            ClockStyle.Panel.DOT -> {
                paint.color = withAlpha(tint, 220)
                val dotRadius = maxOf(2f, area.width() * 0.008f)
                canvas.drawCircle(panel.left + padX * 0.3f, panel.centerY(), dotRadius, paint)
            }
            ClockStyle.Panel.NONE -> Unit
        }

        val textLeft: Float = when (style.align) {
            ClockStyle.Align.START -> panel.left + padX
            ClockStyle.Align.CENTER -> panel.centerX()
            ClockStyle.Align.END -> panel.right - padX
        }
        paint.textAlign = when (style.align) {
            ClockStyle.Align.START -> Paint.Align.LEFT
            ClockStyle.Align.CENTER -> Paint.Align.CENTER
            ClockStyle.Align.END -> Paint.Align.RIGHT
        }

        paint.color = tint
        paint.textSize = timeSize
        paint.typeface = style.typeface()
        val timeBaseline = panel.top + padY - paint.fontMetrics.ascent
        canvas.drawText(time, textLeft, timeBaseline, paint)

        if (style.showDate) {
            paint.textSize = dateSize
            paint.typeface = android.graphics.Typeface.create(style.font, android.graphics.Typeface.NORMAL)
            paint.color = withAlpha(tint, 205)
            val dateBaseline = timeBaseline + paint.fontMetrics.ascent * -0.35f + gap + dateSize
            canvas.drawText(date, textLeft, timeBaseline + gap + dateHeight, paint)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)

    private fun two(value: Int): String = if (value < 10) "0" + value else value.toString()
}
