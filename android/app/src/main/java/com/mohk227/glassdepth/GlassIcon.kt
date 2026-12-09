package com.mohk227.glassdepth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** بترسم أيقونة زجاجية حوالين أي أيقونة تطبيق تانية. */
object GlassIcon {

    private fun withAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun render(source: Drawable, size: Int, tint: Int, opacity: Int): Bitmap {
        val factor = (opacity.coerceIn(0, 100)) / 100f
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = size * 0.26f
        val full = RectF(0f, 0f, size.toFloat(), size.toFloat())

        // قاعدة غامقة شفافة عشان الزجاج يبان على أي خلفية
        val base = Paint(Paint.ANTI_ALIAS_FLAG)
        base.color = withAlpha(0x66101820, factor)
        c.drawRoundRect(full, r, r, base)

        // تدرّج الزجاج
        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.shader = LinearGradient(
            0f, 0f, size * 0.35f, size.toFloat(),
            intArrayOf(
                withAlpha(0x40FFFFFF, factor),
                withAlpha(0x14FFFFFF, factor),
                withAlpha(0x08FFFFFF, factor)
            ),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(full, r, r, body)

        // لون التمييز على الحرف السفلي
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader = RadialGradient(
            size * 0.5f, size * 1.02f, size * 0.62f,
            intArrayOf(withAlpha(tint or (0xFF shl 24), 0.38f * factor), 0x00000000),
            null, Shader.TileMode.CLAMP
        )
        c.drawRoundRect(full, r, r, glow)

        // أيقونة التطبيق في النص بحواف مدوّرة
        val inner = (size * 0.56f).toInt()
        val left = ((size - inner) / 2f)
        c.save()
        val clip = android.graphics.Path()
        val innerR = inner * 0.24f
        clip.addRoundRect(RectF(left, left, left + inner, left + inner), innerR, innerR, android.graphics.Path.Direction.CW)
        c.clipPath(clip)
        source.setBounds(left.toInt(), left.toInt(), left.toInt() + inner, left.toInt() + inner)
        source.draw(c)
        c.restore()

        // لمعة قطرية رقيقة
        val gloss = Paint(Paint.ANTI_ALIAS_FLAG)
        gloss.shader = LinearGradient(
            size * 0.05f, 0f, size * 0.55f, size * 0.42f,
            intArrayOf(withAlpha(0x3DFFFFFF, factor), 0x00FFFFFF),
            null, Shader.TileMode.CLAMP
        )
        val glossRect = android.graphics.Path()
        glossRect.addRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), r, r, android.graphics.Path.Direction.CW)
        c.save()
        c.clipPath(glossRect)
        c.drawRect(0f, 0f, size.toFloat(), size * 0.42f, gloss)
        c.restore()

        // إطار الزجاج + حد لون التمييز
        val border = Paint(Paint.ANTI_ALIAS_FLAG)
        border.style = Paint.Style.STROKE
        border.strokeWidth = size * 0.018f
        border.color = withAlpha(0x59FFFFFF, factor)
        c.drawRoundRect(
            RectF(border.strokeWidth / 2f, border.strokeWidth / 2f, size - border.strokeWidth / 2f, size - border.strokeWidth / 2f),
            r, r, border
        )
        val rim = Paint(Paint.ANTI_ALIAS_FLAG)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = size * 0.012f
        rim.color = withAlpha(tint or (0xFF shl 24), 0.55f * factor)
        c.drawRoundRect(
            RectF(rim.strokeWidth / 2f, rim.strokeWidth / 2f, size - rim.strokeWidth / 2f, size - rim.strokeWidth / 2f),
            r, r, rim
        )
        return bmp
    }
}
