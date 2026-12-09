package com.mohk227.glassdepth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The different widget shapes the app ships. Each one is its own home-screen widget. */
enum class WidgetShape(val title: String, val info: Int, val ratio: Float) {
    DIGITAL("ساعة رقمية", R.xml.widget_info_wide, 2.1f),
    ANALOG("ساعة أنالوج", R.xml.widget_info_square, 1f),
    BATTERY("البطارية", R.xml.widget_info_small, 1.6f),
    WEATHER("الطقس", R.xml.widget_info_wide, 1.9f),
    COMPASS("البوصلة", R.xml.widget_info_square, 1f),
    MUSIC("الموسيقى", R.xml.widget_info_wide, 2.0f),
    NOTES("الملاحظات", R.xml.widget_info_tall, 1.15f),
    QUICK("اختصارات سريعة", R.xml.widget_info_wide, 2.0f),
    QUOTE("اقتباس", R.xml.widget_info_tall, 1.1f),
    DATE("التاريخ", R.xml.widget_info_square, 1f)
}

data class WidgetCtx(
    val now: Calendar = Calendar.getInstance(),
    val tint: Int = 0xFFE8B15C.toInt(),
    val opacity: Int = 82,
    val battery: Int = -1,
    val temp: String = "--°",
    val condition: String = "",
    val city: String = "سوهاج",
    val note: String = "",
    val torchOn: Boolean = false,
    val font: String = "sans-serif",
    val density: Float = 1f,
    val weatherOffline: Boolean = false
)

/** Draws every widget shape, used both for the real widgets and for the in-app gallery. */
object WidgetArt {

    private const val WHITE = 0xFFF4F7FC.toInt()
    private const val MUTED = 0x99FFFFFF.toInt()

    fun render(shape: WidgetShape, w: Int, h: Int, ctx: WidgetCtx): Bitmap {
        val bmp = Bitmap.createBitmap(max(1, w), max(1, h), Bitmap.Config.ARGB_8888)
        draw(Canvas(bmp), w.toFloat(), h.toFloat(), shape, ctx)
        return bmp
    }

    fun draw(canvas: Canvas, w: Float, h: Float, shape: WidgetShape, ctx: WidgetCtx) {
        drawCard(canvas, w, h, ctx)
        val pad = min(w, h) * 0.085f
        when (shape) {
            WidgetShape.DIGITAL -> digital(canvas, w, h, ctx, pad)
            WidgetShape.ANALOG -> analog(canvas, w, h, ctx)
            WidgetShape.BATTERY -> battery(canvas, w, h, ctx, pad)
            WidgetShape.WEATHER -> weather(canvas, w, h, ctx, pad)
            WidgetShape.COMPASS -> compass(canvas, w, h, ctx)
            WidgetShape.MUSIC -> music(canvas, w, h, ctx, pad)
            WidgetShape.NOTES -> notes(canvas, w, h, ctx, pad)
            WidgetShape.QUICK -> quick(canvas, w, h, ctx, pad)
            WidgetShape.QUOTE -> quote(canvas, w, h, ctx, pad)
            WidgetShape.DATE -> date(canvas, w, h, ctx, pad)
        }
    }

    private fun drawCard(c: Canvas, w: Float, h: Float, ctx: WidgetCtx) {
        val r = min(w, h) * 0.17f
        val rect = RectF(0f, 0f, w, h)
        val alpha = (ctx.opacity.coerceIn(0, 100) * 2.55f).toInt().coerceIn(0, 255)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.color = Color.argb(alpha, 0x12, 0x16, 0x1E)
        c.drawRoundRect(rect, r, r, fill)

        val edge = Paint(Paint.ANTI_ALIAS_FLAG)
        edge.style = Paint.Style.STROKE
        edge.strokeWidth = max(1.5f, h * 0.010f)
        edge.color = Color.argb((alpha * 0.22f).toInt().coerceIn(0, 255), 255, 255, 255)
        c.drawRoundRect(rect, r, r, edge)
    }

    private fun p(size: Float, color: Int, bold: Boolean = true, font: String = "sans-serif", align: Paint.Align = Paint.Align.LEFT): Paint {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = color
        paint.textSize = max(6f, size)
        paint.textAlign = align
        paint.typeface = Typeface.create(font, if (bold) Typeface.BOLD else Typeface.NORMAL)
        return paint
    }

    private fun fit(paint: Paint, text: String, maxWidth: Float) {
        val m = paint.measureText(text)
        if (m > maxWidth && m > 0f) paint.textSize *= maxWidth / m
    }

    private fun digital(c: Canvas, w: Float, h: Float, ctx: WidgetCtx, pad: Float) {
        val hh = BigClock.two(ctx.now.get(Calendar.HOUR_OF_DAY))
        val mm = BigClock.two(ctx.now.get(Calendar.MINUTE))
        val time = "$hh:$mm"
        val paint = p(h * 0.50f, WHITE, true, ctx.font, Paint.Align.CENTER)
        fit(paint, time, w - pad * 2f)
        c.drawText(time, w / 2f, h * 0.63f, paint)
        val dp = p(h * 0.13f, ctx.tint, false, "sans-serif", Paint.Align.CENTER)
        val date = BigClock.dayName(ctx.now) + " " + ctx.now.get(Calendar.DAY_OF_MONTH) + " " + BigClock.monthName(ctx.now)
        fit(dp, date, w - pad * 2f)
        c.drawText(date, w / 2f, h * 0.88f, dp)
    }

    private fun analog(c: Canvas, w: Float, h: Float, ctx: WidgetCtx) {
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) / 2f * 0.86f
        val ring = Paint(Paint.ANTI_ALIAS_FLAG)
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = max(1.5f, r * 0.05f)
        ring.color = 0x22FFFFFF
        c.drawCircle(cx, cy, r, ring)

        val tick = Paint(Paint.ANTI_ALIAS_FLAG)
        tick.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 60) {
            val long = i % 5 == 0
            tick.color = if (long) 0x88FFFFFF.toInt() else 0x33FFFFFF
            tick.strokeWidth = if (long) max(2f, r * 0.035f) else max(1f, r * 0.016f)
            val a = Math.toRadians(i * 6.0 - 90.0)
            val r1 = r * if (long) 0.76f else 0.87f
            val r2 = r * 0.95f
            c.drawLine(cx + cos(a).toFloat() * r1, cy + sin(a).toFloat() * r1, cx + cos(a).toFloat() * r2, cy + sin(a).toFloat() * r2, tick)
        }

        val hour = ctx.now.get(Calendar.HOUR)
        val minute = ctx.now.get(Calendar.MINUTE)
        val ha = Math.toRadians((hour % 12) * 30.0 + minute * 0.5 - 90.0)
        val ma = Math.toRadians(minute * 6.0 - 90.0)
        val hand = Paint(Paint.ANTI_ALIAS_FLAG)
        hand.strokeCap = Paint.Cap.ROUND
        hand.color = WHITE
        hand.strokeWidth = r * 0.085f
        c.drawLine(cx, cy, cx + cos(ha).toFloat() * r * 0.48f, cy + sin(ha).toFloat() * r * 0.48f, hand)
        hand.color = ctx.tint
        hand.strokeWidth = r * 0.055f
        c.drawLine(cx, cy, cx + cos(ma).toFloat() * r * 0.72f, cy + sin(ma).toFloat() * r * 0.72f, hand)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        dot.color = ctx.tint
        c.drawCircle(cx, cy, r * 0.06f, dot)
    }

    private fun battery(c: Canvas, w: Float, h: Float, ctx: WidgetCtx, pad: Float) {
        val pct = ctx.battery.coerceIn(-1, 100)
        val label = p(h * 0.13f, MUTED, false)
        c.drawText("البطارية", pad, h * 0.32f, label)
        val big = p(h * 0.36f, WHITE, true, "sans-serif-condensed")
        c.drawText(if (pct < 0) "--%" else "$pct%", pad, h * 0.76f, big)

        val bw = w * 0.24f
        val bh = h * 0.44f
        val bx = w - pad - bw * 1.12f
        val by = h / 2f - bh / 2f
        val body = RectF(bx, by, bx + bw, by + bh)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
        stroke.style = Paint.Style.STROKE
        stroke.strokeWidth = max(2f, h * 0.022f)
        stroke.color = 0x66FFFFFF
        c.drawRoundRect(body, bh * 0.20f, bh * 0.20f, stroke)
        val cap = RectF(body.right + bw * 0.03f, body.centerY() - bh * 0.10f, body.right + bw * 0.10f, body.centerY() + bh * 0.10f)
        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        capPaint.color = 0x66FFFFFF
        c.drawRoundRect(cap, bh * 0.05f, bh * 0.05f, capPaint)
        if (pct > 0) {
            val fillW = (bw * 0.84f) * pct / 100f
            val fill = RectF(body.left + bw * 0.08f, body.top + bh * 0.09f, body.left + bw * 0.08f + fillW, body.bottom - bh * 0.09f)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            fillPaint.color = if (pct <= 20) 0xFFE2564A.toInt() else ctx.tint
            c.drawRoundRect(fill, bh * 0.12f, bh * 0.12f, fillPaint)
        }
    }

    private fun weather(c: Canvas, w: Float, h: Float, ctx: WidgetCtx, pad: Float) {
        val r = h * 0.13f
        val cx = w - pad - r * 1.5f
        val cy = h * 0.40f
        val sun = Paint(Paint.ANTI_ALIAS_FLAG)
        sun.color = ctx.tint
        c.drawCircle(cx, cy, r, sun)
        val cloud = Paint(Paint.ANTI_ALIAS_FLAG)
        cloud.color = 0xFFE9F1FA.toInt()
        c.drawCircle(cx - r * 0.85f, cy + r * 0.55f, r * 0.78f, cloud)
        c.drawCircle(cx + r * 0.25f, cy + r * 0.45f, r * 0.95f, cloud)
        val body = RectF(cx - r * 1.7f, cy + r * 0.35f, cx + r * 1.3f, cy + r * 1.4f)
        c.drawRoundRect(body, r * 0.5f, r * 0.5f, cloud)

        val temp = p(h * 0.42f, WHITE, true, "sans-serif-condensed")
        c.drawText(ctx.temp, pad, h * 0.54f, temp)
        val cond = p(h * 0.13f, ctx.tint, false)
        val line = ctx.condition.ifBlank { if (ctx.weatherOffline) "محتاج نت" else "بيتحدّث…" }
        c.drawText(line, pad, h * 0.76f, cond)
        val city = p(h * 0.12f, MUTED, false)
        c.drawText(ctx.city, pad, h * 0.92f, city)
    }

    private fun compass(c: Canvas, w: Float, h: Float, ctx: WidgetCtx) {
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) / 2f * 0.84f
        val face = Paint(Paint.ANTI_ALIAS_FLAG)
        face.color = 0x18FFFFFF
        c.drawCircle(cx, cy, r, face)
        val tick = Paint(Paint.ANTI_ALIAS_FLAG)
        tick.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 72) {
            val major = i % 9 == 0
            tick.color = if (major) 0xAAFFFFFF.toInt() else 0x33FFFFFF
            tick.strokeWidth = if (major) max(2f, r * 0.03f) else max(1f, r * 0.014f)
            val a = Math.toRadians(i * 5.0 - 90.0)
            val r1 = r * 0.80f
            val r2 = r * if (major) 0.94f else 0.88f
            c.drawLine(cx + cos(a).toFloat() * r1, cy + sin(a).toFloat() * r1, cx + cos(a).toFloat() * r2, cy + sin(a).toFloat() * r2, tick)
        }
        val letters = arrayOf("ش", "ق", "ج", "غ")
        val lp = p(r * 0.18f, WHITE, true, "sans-serif", Paint.Align.CENTER)
        for (i in 0 until 4) {
            val a = Math.toRadians(i * 90.0 - 90.0)
            val lx = cx + cos(a).toFloat() * r * 0.62f
            val ly = cy + sin(a).toFloat() * r * 0.62f + lp.textSize * 0.35f
            lp.color = if (i == 0) ctx.tint else 0xCCFFFFFF.toInt()
            c.drawText(letters[i], lx, ly, lp)
        }
        val north = android.graphics.Path()
        north.moveTo(cx, cy - r * 0.62f)
        north.lineTo(cx + r * 0.09f, cy)
        north.lineTo(cx - r * 0.09f, cy)
        north.close()
        val needle = Paint(Paint.ANTI_ALIAS_FLAG)
        needle.color = ctx.tint
        c.drawPath(north, needle)
        val south = android.graphics.Path()
        south.moveTo(cx, cy + r * 0.62f)
        south.lineTo(cx + r * 0.09f, cy)
        south.lineTo(cx - r * 0.09f, cy)
        south.close()
        needle.color = 0x55FFFFFF
        c.drawPath(south, needle)
        val hub = Paint(Paint.ANTI_ALIAS_FLAG)
        hub.color = 0xFF141922.toInt()
        c.drawCircle(cx, cy, r * 0.12f, hub)
        val hubEdge = Paint(Paint.ANTI_ALIAS_FLAG)
        hubEdge.style = Paint.Style.STROKE
        hubEdge.strokeWidth = max(1.5f, r * 0.02f)
        hubEdge.color = 0x88FFFFFF.toInt()
        c.drawCircle(cx, cy, r * 0.12f, hubEdge)
    }

    private fun music(c: Canvas, w: Float, h: Float, ctx: WidgetCtx, pad: Float) {
        val d = ctx.density.coerceAtLeast(1f)
        val band = 36f * d
        val art = min(h * 0.40f, w * 0.24f)
        val artRect = RectF(pad, pad, pad + art, pad + art)
        val grad = Paint(Paint.ANTI_ALIAS_FLAG)
        grad.color = 0x33FFFFFF
        c.drawRoundRect(artRect, art * 0.22f, art * 0.22f, grad)
        val note = p(art * 0.5f, ctx.tint, true, "sans-serif", Paint.Align.CENTER)
        c.drawText("♪", artRect.centerX(), artRect.centerY() + note.textSize * 0.36f, note)

        val titleX = artRect.right + pad * 0.9f
        val textWidth = w - pad - titleX
        val title = p(h * 0.15f, WHITE, true)
        val sub = p(h * 0.11f, MUTED, false)
        fit(title, "تحكم المشغل", textWidth)
        fit(sub, "شغّل أو وقف من هنا", textWidth)
        c.drawText("تحكم المشغل", titleX, artRect.centerY() - h * 0.01f, title)
        c.drawText("شغّل أو وقف من هنا", titleX, artRect.centerY() + h * 0.13f, sub)

        val cy = h - band
        val r = min(20f * d, h * 0.16f)
        val centers = floatArrayOf(w / 6f, w / 2f, w * 5f / 6f)
        val circle = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 3) {
            circle.color = if (i == 1) ctx.tint else 0x22FFFFFF
            c.drawCircle(centers[i], cy, if (i == 1) r else r * 0.86f, circle)
        }
        val glyph = Paint(Paint.ANTI_ALIAS_FLAG)
        glyph.color = if (true) 0xFF0B0E14.toInt() else 0xCCFFFFFF.toInt()
        val play = android.graphics.Path()
        play.moveTo(centers[1] - r * 0.30f, cy - r * 0.42f)
        play.lineTo(centers[1] + r * 0.42f, cy)
        play.lineTo(centers[1] - r * 0.30f, cy + r * 0.42f)
        play.close()
        c.drawPath(play, glyph)
        glyph.color = 0xCCFFFFFF.toInt()
        val pr = r * 0.86f
        val prev = android.graphics.Path()
        prev.moveTo(centers[0] + pr * 0.34f, cy - pr * 0.36f)
        prev.lineTo(centers[0] - pr * 0.30f, cy)
        prev.lineTo(centers[0] + pr * 0.34f, cy + pr * 0.36f)
        prev.close()
        c.drawPath(prev, glyph)
        val next = android.graphics.Path()
        next.moveTo(centers[2] - pr * 0.34f, cy - pr * 0.36f)
        next.lineTo(centers[2] + pr * 0.30f, cy)
        next.lineTo(centers[2] - pr * 0.34f, cy + pr * 0.36f)
        next.close()
        c.drawPath(next, glyph)
    }

    private fun notes(c: Canvas, w: Float, h: Float, ctx: WidgetCtx, pad: Float) {
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        dot.color = ctx.tint
        c.drawCircle(pad + h * 0.045f, h * 0.16f, h * 0.035f, dot)
        val head = p(h * 0.10f, MUTED, false)
        c.drawText("ملاحظة", pad + h * 0.12f, h * 0.19f, head)
        val body = p(h * 0.115f, WHITE, false)
        val text = ctx.note.ifBlank { "اكتب ملاحظتك من شاشة الإعدادات" }
        val maxW = w - pad * 2f
        val lines = wrap(text, body, maxW, 4)
        var y = h * 0.34f
        for (lineText in lines) {
            c.drawText(lineText, pad, y, body)
            y += body.textSize * 1.5f
        }
        val rule = Paint(Paint.ANTI_ALIAS_FLAG)
        rule.color = 0x14FFFFFF
        rule.strokeWidth = max(1f, h * 0.006f)
        var ly = y + body.textSize * 0.35f
        while (ly < h - pad) {
            c.drawLine(pad, ly, w - pad, ly, rule)
            ly += body.textSize * 1.5f
        }
    }

    private fun quick(c: Canvas, w: Float, h: Float, ctx: WidgetCtx, pad: Float) {
        val r = min(h * 0.22f, w * 0.11f)
        val cy = h * 0.42f
        val labels = arrayOf("واي فاي", "بلوتوث", "فانوس")
        val gap = (w - pad * 2f - r * 2f) / 2f
        for (i in 0 until 3) {
            val cx = pad + r + gap * i
            val bg = Paint(Paint.ANTI_ALIAS_FLAG)
            val active = i == 2 && ctx.torchOn
            bg.color = if (active) ctx.tint else 0x1FFFFFFF
            c.drawCircle(cx, cy, r, bg)
            val fg = Paint(Paint.ANTI_ALIAS_FLAG)
            fg.color = if (active) 0xFF0B0E14.toInt() else 0xEEFFFFFF.toInt()
            fg.style = Paint.Style.STROKE
            fg.strokeWidth = max(1.5f, r * 0.13f)
            fg.strokeCap = Paint.Cap.ROUND
            when (i) {
                0 -> {
                    for (k in 0 until 3) {
                        val rr = r * (0.22f + k * 0.22f)
                        c.drawArc(RectF(cx - rr, cy - rr * 0.7f, cx + rr, cy + rr * 1.3f), 215f, 110f, false, fg)
                    }
                    val dotP = Paint(Paint.ANTI_ALIAS_FLAG)
                    dotP.color = fg.color
                    c.drawCircle(cx, cy + r * 0.42f, r * 0.10f, dotP)
                }
                1 -> {
                    val path = android.graphics.Path()
                    path.moveTo(cx, cy - r * 0.55f)
                    path.lineTo(cx + r * 0.35f, cy - r * 0.10f)
                    path.lineTo(cx - r * 0.05f, cy - r * 0.10f)
                    path.lineTo(cx + r * 0.20f, cy + r * 0.55f)
                    path.lineTo(cx - r * 0.35f, cy + r * 0.05f)
                    path.lineTo(cx + r * 0.05f, cy + r * 0.05f)
                    path.close()
                    fg.style = Paint.Style.FILL
                    c.drawPath(path, fg)
                }
                else -> {
                    val lamp = android.graphics.Path()
                    lamp.moveTo(cx - r * 0.42f, cy - r * 0.40f)
                    lamp.lineTo(cx + r * 0.10f, cy - r * 0.40f)
                    lamp.lineTo(cx + r * 0.30f, cy - r * 0.05f)
                    lamp.lineTo(cx - r * 0.05f, cy + r * 0.40f)
                    lamp.lineTo(cx - r * 0.30f, cy - r * 0.05f)
                    lamp.close()
                    fg.style = Paint.Style.FILL
                    c.drawPath(lamp, fg)
                }
            }
            val label = p(r * 0.42f, MUTED, false, "sans-serif", Paint.Align.CENTER)
            c.drawText(labels[i], cx, h * 0.86f, label)
        }
    }

    private fun quote(c: Canvas, w: Float, h: Float, ctx: WidgetCtx, pad: Float) {
        val mark = p(h * 0.26f, ctx.tint, true, "serif")
        c.drawText("”", pad, h * 0.30f, mark)
        val body = p(h * 0.12f, WHITE, false, "sans-serif")
        val text = ctx.note.ifBlank { "الهدوء مش غياب الصوت، الهدوء إنك تسمع نفسك." }
        var y = h * 0.42f
        for (line in wrap(text, body, w - pad * 2f, 4)) {
            c.drawText(line, pad, y, body)
            y += body.textSize * 1.45f
        }
        val tail = p(h * 0.09f, MUTED, false)
        c.drawText("— جلاس ديبث", pad, h * 0.92f, tail)
    }

    private fun date(c: Canvas, w: Float, h: Float, ctx: WidgetCtx, pad: Float) {
        val day = ctx.now.get(Calendar.DAY_OF_MONTH).toString()
        val big = p(h * 0.52f, WHITE, true, "sans-serif-condensed")
        c.drawText(day, pad, h * 0.64f, big)
        val month = p(h * 0.14f, ctx.tint, true)
        c.drawText(BigClock.monthName(ctx.now), pad + big.measureText(day) + pad * 0.4f, h * 0.44f, month)
        val weekday = p(h * 0.12f, MUTED, false)
        c.drawText(BigClock.dayName(ctx.now), pad + big.measureText(day) + pad * 0.4f, h * 0.62f, weekday)
        val year = p(h * 0.11f, 0x77FFFFFF, false)
        c.drawText(ctx.now.get(Calendar.YEAR).toString(), pad, h * 0.88f, year)
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.split(" ")
        val lines = ArrayList<String>()
        var line = StringBuilder()
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth || line.isEmpty()) {
                line = StringBuilder(candidate)
            } else {
                lines.add(line.toString())
                if (lines.size >= maxLines) return lines
                line = StringBuilder(word)
            }
        }
        if (line.isNotEmpty() && lines.size < maxLines) lines.add(line.toString())
        return lines
    }
}
