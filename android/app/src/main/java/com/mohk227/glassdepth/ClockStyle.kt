package com.mohk227.glassdepth

import android.graphics.Color
import android.graphics.Typeface

/** One look for the clock: font, size, position, panel and accent. */
data class ClockStyle(
    val id: String,
    val name: String,
    val font: String,
    val timeScale: Float,
    val dateScale: Float,
    val align: Align,
    val vPos: VPos,
    val panel: Panel,
    val showDate: Boolean = true,
    val showSeconds: Boolean = false,
    val bold: Boolean = true,
    val tracking: Float = 0f
) {
    enum class Align { START, CENTER, END }
    enum class VPos { TOP, CENTER, BOTTOM }
    enum class Panel { NONE, GLASS, STROKE, BAR, DOT }

    fun typeface(): Typeface = Typeface.create(font, if (bold) Typeface.BOLD else Typeface.NORMAL)
}

object ClockStyles {

    private fun s(
        id: String,
        name: String,
        font: String = "sans-serif",
        timeScale: Float = 0.155f,
        dateScale: Float = 0.036f,
        align: ClockStyle.Align = ClockStyle.Align.CENTER,
        vPos: ClockStyle.VPos = ClockStyle.VPos.CENTER,
        panel: ClockStyle.Panel = ClockStyle.Panel.GLASS,
        showDate: Boolean = true,
        showSeconds: Boolean = false,
        bold: Boolean = true,
        tracking: Float = 0f
    ) = ClockStyle(id, name, font, timeScale, dateScale, align, vPos, panel, showDate, showSeconds, bold, tracking)

    val all: List<ClockStyle> = listOf(
        s("classic", "كلاسيك", panel = ClockStyle.Panel.GLASS),
        s("bare", "بدون لوحة", panel = ClockStyle.Panel.NONE, timeScale = 0.17f),
        s("outline", "إطار", panel = ClockStyle.Panel.STROKE),
        s("bar", "شريط", panel = ClockStyle.Panel.BAR),
        s("dot", "نقطة", panel = ClockStyle.Panel.DOT, timeScale = 0.15f),
        s("top", "فوق", vPos = ClockStyle.VPos.TOP, panel = ClockStyle.Panel.GLASS),
        s("bottom", "تحت", vPos = ClockStyle.VPos.BOTTOM, panel = ClockStyle.Panel.GLASS),
        s("start", "يمين", align = ClockStyle.Align.START, panel = ClockStyle.Panel.GLASS),
        s("end", "شمال", align = ClockStyle.Align.END, panel = ClockStyle.Panel.GLASS),
        s("thin", "رفيع", font = "sans-serif-light", bold = false, timeScale = 0.185f, panel = ClockStyle.Panel.NONE),
        s("condensed", "مضغوط", font = "sans-serif-condensed", timeScale = 0.18f, panel = ClockStyle.Panel.GLASS),
        s("black", "أسود", font = "sans-serif-black", timeScale = 0.16f, panel = ClockStyle.Panel.NONE),
        s("serif", "سيريف", font = "serif", timeScale = 0.15f, panel = ClockStyle.Panel.GLASS),
        s("mono", "ديجيتال", font = "monospace", timeScale = 0.15f, panel = ClockStyle.Panel.STROKE, tracking = 0.02f),
        s("seconds", "بالثواني", panel = ClockStyle.Panel.GLASS, showSeconds = true, timeScale = 0.13f),
        s("nodate", "ساعة بس", panel = ClockStyle.Panel.NONE, showDate = false, timeScale = 0.2f),
        s("huge", "ضخم", panel = ClockStyle.Panel.NONE, timeScale = 0.24f, showDate = false),
        s("small", "صغير", panel = ClockStyle.Panel.GLASS, timeScale = 0.11f, dateScale = 0.03f),
        s("wide", "عريض", font = "sans-serif-condensed", timeScale = 0.19f, panel = ClockStyle.Panel.BAR, tracking = 0.03f),
        s("quiet", "هادي", font = "sans-serif-light", bold = false, timeScale = 0.13f, panel = ClockStyle.Panel.DOT, dateScale = 0.032f),
        s("frame", "برواز", panel = ClockStyle.Panel.STROKE, timeScale = 0.14f, align = ClockStyle.Align.START),
        s("pill", "كبسولة", panel = ClockStyle.Panel.BAR, timeScale = 0.14f, align = ClockStyle.Align.CENTER, vPos = ClockStyle.VPos.TOP),
        s("low", "منخفض", panel = ClockStyle.Panel.BAR, vPos = ClockStyle.VPos.BOTTOM, timeScale = 0.15f),
        s("sharp", "حاد", font = "sans-serif-medium", bold = false, panel = ClockStyle.Panel.GLASS, tracking = 0.01f)
    )

    fun byId(id: String?): ClockStyle = all.firstOrNull { it.id == id } ?: all[0]

    val tints: List<Int> = listOf(
        Color.parseColor("#F7FAFF"),
        Color.parseColor("#E8B15C"),
        Color.parseColor("#4FE0C8"),
        Color.parseColor("#B69CFF"),
        Color.parseColor("#FF9AC1"),
        Color.parseColor("#8CC8FF"),
        Color.parseColor("#FFB27A"),
        Color.parseColor("#A8FF9E")
    )

    val fonts: List<Pair<String, String>> = listOf(
        "sans-serif" to "عادي",
        "sans-serif-light" to "رفيع",
        "sans-serif-condensed" to "مضغوط",
        "sans-serif-black" to "عريض",
        "serif" to "سيريف",
        "monospace" to "ديجيتال"
    )
}
