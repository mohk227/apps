package com.mohk227.glassdepth

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.util.Calendar
import kotlin.math.max

/** The huge numbers that sit behind the cut-out subject on the wallpaper. */
object BigClock {

    const val STYLE_SOLID = 0
    const val STYLE_OUTLINE = 1
    const val STYLE_SPLIT = 2

    const val POS_TOP = 0
    const val POS_CENTER = 1
    const val POS_BOTTOM = 2
    const val POS_COLUMN = 3

    private val DAYS = arrayOf("الأحد", "الاتنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val MONTHS = arrayOf("يناير", "فبراير", "مارس", "إبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")

    fun two(v: Int): String = if (v < 10) "0$v" else v.toString()

    fun dayName(now: Calendar): String = DAYS[(now.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]

    fun monthName(now: Calendar): String = MONTHS[now.get(Calendar.MONTH).coerceIn(0, 11)]

    fun dateLine(now: Calendar): String = dayName(now) + " " + now.get(Calendar.DAY_OF_MONTH) + " " + monthName(now)

    fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        now: Calendar,
        tint: Int,
        font: String,
        style: Int,
        pos: Int,
        scale: Float,
        showDate: Boolean
    ) {
        if (w <= 0f || h <= 0f) return
        val hh = two(now.get(Calendar.HOUR_OF_DAY))
        val mm = two(now.get(Calendar.MINUTE))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.typeface = Typeface.create(font, Typeface.BOLD)
        paint.textAlign = Paint.Align.CENTER

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        datePaint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        datePaint.color = 0xF2FFFFFF.toInt()
        datePaint.textAlign = Paint.Align.CENTER
        datePaint.letterSpacing = 0.10f
        datePaint.textSize = max(10f, w * 0.046f * max(0.7f, scale))

        if (pos == POS_COLUMN) {
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = w * 0.46f * scale
            val x = w * 0.07f
            val maxW = w * 0.62f
            val widest = max(paint.measureText(hh), paint.measureText(mm))
            if (widest > maxW) paint.textSize *= maxW / widest
            drawNumber(canvas, paint, hh, x, h * 0.36f, style, tint)
            drawNumber(canvas, paint, mm, x, h * 0.70f, style, tint)
            if (showDate) {
                datePaint.textAlign = Paint.Align.LEFT
                canvas.drawText(dateLine(now), x, h * 0.16f, datePaint)
            }
            return
        }

        val text = "$hh:$mm"
        paint.textSize = h * 0.44f * scale
        val maxWidth = w * 0.94f
        val measured = paint.measureText(text)
        if (measured > maxWidth && measured > 0f) paint.textSize *= maxWidth / measured

        val baseline = when (pos) {
            POS_TOP -> h * 0.34f
            POS_BOTTOM -> h * 0.90f
            else -> h * 0.60f
        }
        val cx = w / 2f

        if (style == STYLE_SPLIT) {
            val hoursW = paint.measureText(hh)
            val colonW = paint.measureText(":")
            val minsW = paint.measureText(mm)
            val startX = cx - (hoursW + colonW + minsW) / 2f
            val left = Paint(paint)
            left.textAlign = Paint.Align.LEFT
            left.color = tint
            left.setShadowLayer(paint.textSize * 0.06f, 0f, paint.textSize * 0.02f, 0x55000000)
            canvas.drawText(hh, startX, baseline, left)
            left.color = Color.WHITE
            canvas.drawText(":", startX + hoursW, baseline, left)
            canvas.drawText(mm, startX + hoursW + colonW, baseline, left)
        } else {
            drawNumber(canvas, paint, text, cx, baseline, style, tint)
        }

        if (showDate) {
            val dy = if (pos == POS_BOTTOM) baseline - paint.textSize * 1.15f else baseline + paint.textSize * 0.42f
            canvas.drawText(dateLine(now), cx, dy, datePaint)
        }
    }

    private fun drawNumber(c: Canvas, paint: Paint, text: String, x: Float, baseline: Float, style: Int, tint: Int) {
        val p = Paint(paint)
        if (style == STYLE_OUTLINE) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = max(2f, p.textSize * 0.030f)
            p.color = Color.WHITE
            p.setShadowLayer(p.textSize * 0.05f, 0f, p.textSize * 0.015f, 0x44000000)
        } else {
            p.style = Paint.Style.FILL
            p.color = Color.WHITE
            p.setShadowLayer(p.textSize * 0.07f, 0f, p.textSize * 0.02f, 0x66000000)
        }
        c.drawText(text, x, baseline, p)
    }
}
