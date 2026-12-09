package com.mohk227.glassdepth

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions

class MainActivity : Activity() {

    private val accent = 0xFFE8B15C.toInt()
    private val fonts = listOf("sans-serif-condensed", "sans-serif", "sans-serif-thin", "serif", "monospace", "casual")
    private val fontLabels = listOf("مضغوط", "عادي", "رفيع", "كلاسيك", "أحادي", "حر")
    private val colors = intArrayOf(
        0xFFE8B15C.toInt(), 0xFFF2F5F9.toInt(), 0xFF3FC8E4.toInt(), 0xFF46D07B.toInt(), 0xFFFF4D8D.toInt(),
        0xFF9B6BFF.toInt(), 0xFFFF8A3D.toInt(), 0xFFE2564A.toInt(), 0xFF4A7DFF.toInt(), 0xFFC7F04A.toInt()
    )

    private lateinit var preview: PreviewView
    private lateinit var content: FrameLayout
    private lateinit var tabs: MutableList<TextView>
    private lateinit var status: TextView
    private var current = 0
    private var busy = false
    private var segmenter: SubjectSegmenter? = null
    private val gallery = ArrayList<Pair<ImageView, WidgetShape>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.setBackgroundColor(0xFF06070A.toInt())
        root.setPadding(dp(16), dp(20), dp(16), 0)

        root.addView(header())
        root.addView(tabBar())

        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        content.addView(wallpaperScreen())
        content.addView(widgetsScreen())
        content.addView(iconsScreen())
        content.addView(settingsScreen())

        setContentView(root)
        showTab(0)
    }

    override fun onResume() {
        super.onResume()
        if (::preview.isInitialized) preview.refresh()
    }

    // ---------- chrome ----------

    private fun header(): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val title = TextView(this)
        title.text = "جلاس ديبث"
        title.setTextColor(0xFFF4F7FC.toInt())
        title.textSize = 22f
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD))
        val sub = TextView(this)
        sub.text = "خلفية عميقة وودجتس جاهزة"
        sub.setTextColor(0xFF8C97A8.toInt())
        sub.textSize = 12f
        box.addView(title)
        box.addView(sub)
        return box
    }

    private fun tabBar(): View {
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.setPadding(0, dp(14), 0, dp(4))
        tabs = ArrayList()
        listOf("الخلفية", "الودجتس", "الأيقونات", "الإعدادات").forEachIndexed { index, label ->
            val tv = TextView(this)
            tv.text = label
            tv.gravity = Gravity.CENTER
            tv.textSize = 13f
            tv.setPadding(dp(10), dp(10), dp(10), dp(10))
            tv.setOnClickListener { showTab(index) }
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.setMargins(dp(3), 0, dp(3), 0)
            bar.addView(tv, lp)
            tabs.add(tv)
        }
        return bar
    }

    private fun showTab(index: Int) {
        current = index
        for (i in 0 until content.childCount) {
            content.getChildAt(i).visibility = if (i == index) View.VISIBLE else View.GONE
        }
        tabs.forEachIndexed { i, tv -> styleChip(tv, i == index) }
        if (index == 1) refreshGallery()
    }

    private fun iconsScreen(): View {
        val box = column()
        box.addView(IconStudio(this).build())
        return scroll(box)
    }

    private fun refreshGallery() {
        gallery.forEach { (view, shape) ->
            val bmpWidth = dp(260)
            val bmpHeight = (bmpWidth / shape.ratio).toInt().coerceAtLeast(dp(90))
            view.setImageBitmap(WidgetArt.render(shape, bmpWidth, bmpHeight, WidgetData.snapshot(this)))
        }
    }

    // ---------- screens ----------

    private fun wallpaperScreen(): View {
        val box = column()
        preview = PreviewView(this)
        box.addView(preview, LinearLayout.LayoutParams(dp(200), dp(310)).apply { gravity = Gravity.CENTER_HORIZONTAL })

        box.addView(section("ستايل الأرقام"))
        box.addView(chipRow(listOf("مصمت", "مفرّغ", "مقسّم"), Prefs.numberStyle(this)) { i ->
            Prefs.setNumberStyle(this, i)
            onChanged()
        })

        box.addView(section("موضع الساعة"))
        box.addView(chipRow(listOf("فوق", "وسط", "تحت", "عمود"), Prefs.clockPos(this)) { i ->
            Prefs.setClockPos(this, i)
            onChanged()
        })

        box.addView(section("الخط"))
        box.addView(chipRowScroll(fontLabels, fonts.indexOf(Prefs.font(this)).coerceAtLeast(0)) { i ->
            Prefs.setFont(this, fonts[i])
            onChanged()
        })

        box.addView(section("حجم الأرقام"))
        box.addView(slider(60, 160, (Prefs.size(this) * 100).toInt()) { v ->
            Prefs.setSize(this, v / 100f)
            onChanged()
        })

        box.addView(check("إظهار التاريخ", Prefs.showDate(this)) { b ->
            Prefs.setShowDate(this, b)
            onChanged()
        })
        box.addView(check("حركة العمق", Prefs.parallax(this)) { b ->
            Prefs.setParallax(this, b)
            onChanged()
        })

        box.addView(button("عيّن الخلفية", true) { applyWallpaper() })
        box.addView(button("قص صورة بالذكاء الاصطناعي", false) { pickImage() })

        status = TextView(this)
        status.setTextColor(0xFF8C97A8.toInt())
        status.textSize = 12f
        status.setPadding(0, dp(10), 0, 0)
        box.addView(status)
        return scroll(box)
    }

    private fun widgetsScreen(): View {
        val box = column()
        box.addView(section("معرض الودجتس"))
        box.addView(muted("كل شكل ودجت مستقل بيشتغل لوحده. اضغط مطوّلاً على الشاشة الرئيسية ← الودجتس ← جلاس ديبث واختار الشكل اللي عاجبك."))

        val shapes = WidgetShape.values()
        var i = 0
        while (i < shapes.size) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            for (k in 0 until 2) {
                val index = i + k
                if (index >= shapes.size) {
                    row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
                    continue
                }
                val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                lp.setMargins(dp(4), dp(4), dp(4), dp(4))
                row.addView(widgetCell(shapes[index]), lp)
            }
            box.addView(row)
            i += 2
        }
        return scroll(box)
    }

    private fun widgetCell(shape: WidgetShape): View {
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.gravity = Gravity.CENTER_HORIZONTAL
        cell.background = card()
        cell.setPadding(dp(8), dp(10), dp(8), dp(10))

        val img = ImageView(this)
        val bmpWidth = dp(260)
        val bmpHeight = (bmpWidth / shape.ratio).toInt().coerceAtLeast(dp(90))
        img.setImageBitmap(WidgetArt.render(shape, bmpWidth, bmpHeight, WidgetData.snapshot(this)))
        img.scaleType = ImageView.ScaleType.FIT_CENTER
        gallery.add(img to shape)
        cell.addView(img, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(98)))

        val label = TextView(this)
        label.text = shape.title
        label.textSize = 12f
        label.gravity = Gravity.CENTER
        label.setTextColor(0xFFC9D3E0.toInt())
        label.setPadding(0, dp(8), 0, 0)
        cell.addView(label)

        cell.setOnClickListener { toast("أضف «" + shape.title + "» من قايمة الودجتس") }
        return cell
    }

    private fun settingsScreen(): View {
        val box = column()
        box.addView(section("لون التمييز"))
        box.addView(swatches())

        box.addView(section("شفافية كروت الودجتس"))
        box.addView(slider(0, 100, Prefs.opacity(this)) { v ->
            Prefs.setOpacity(this, v)
            onChanged()
        })

        box.addView(section("نص ودجت الملاحظات والاقتباس"))
        val edit = EditText(this)
        edit.setText(Prefs.note(this))
        edit.hint = "اكتب ملاحظتك هنا"
        edit.setTextColor(0xFFF4F7FC.toInt())
        edit.setHintTextColor(0xFF5E6878.toInt())
        edit.textSize = 13f
        edit.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        edit.minLines = 2
        edit.background = card()
        edit.setPadding(dp(12), dp(10), dp(12), dp(10))
        box.addView(edit)

        box.addView(check("إظهار الثواني على الساعة", Prefs.showSeconds(this)) { b ->
            Prefs.setShowSeconds(this, b)
            onChanged()
        })

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val saveLp = LinearLayout.LayoutParams(0, dp(50), 1f)
        saveLp.setMargins(0, dp(14), dp(5), 0)
        actions.addView(button("حفظ", true) {
            Prefs.setNote(this, edit.text.toString())
            Widgets.refreshAll(this)
            Prefs.notifyChanged(this)
            if (::preview.isInitialized) preview.refresh()
            toast("اتحفظ")
        }, saveLp)
        val resetLp = LinearLayout.LayoutParams(0, dp(50), 1f)
        resetLp.setMargins(dp(5), dp(14), 0, 0)
        actions.addView(button("رجّع الافتراضي", false) { resetAll() }, resetLp)
        box.addView(actions)

        box.addView(muted("الألوان والشفافية بيتطبّقوا فوراً على الودجتس والخلفية."))
        return scroll(box)
    }

    // ---------- actions ----------

    private fun onChanged() {
        if (::preview.isInitialized) preview.refresh()
        Widgets.refreshAll(this)
        Prefs.notifyChanged(this)
    }

    private fun saveAll() {
        Widgets.refreshAll(this)
        toast("اتحفظ")
    }

    private fun resetAll() {
        Prefs.setTint(this, colors[0])
        Prefs.setOpacity(this, 82)
        Prefs.setNumberStyle(this, BigClock.STYLE_SPLIT)
        Prefs.setClockPos(this, BigClock.POS_TOP)
        Prefs.setFont(this, "sans-serif-condensed")
        Prefs.setSize(this, 1f)
        Prefs.setShowDate(this, true)
        Prefs.setParallax(this, true)
        Prefs.setNote(this, "")
        Widgets.refreshAll(this)
        Prefs.notifyChanged(this)
        recreate()
    }

    private fun applyWallpaper() {
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            intent.putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, DepthWallpaperService::class.java)
            )
            startActivity(intent)
        } catch (t: Throwable) {
            try {
                startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            } catch (t2: Throwable) {
                toast("افتح إعدادات الخلفية واختار جلاس ديبث")
            }
        }
    }

    private fun pickImage() {
        if (busy) return
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        intent.addCategory(Intent.CATEGORY_OPENABLE)
        try {
            startActivityForResult(Intent.createChooser(intent, "اختار صورة"), RC_PICK)
        } catch (t: Throwable) {
            setStatus("مش قادر أفتح الصور")
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == RC_PICK && resultCode == Activity.RESULT_OK) {
            val uri: Uri? = data?.data
            if (uri != null) processImage(uri)
        }
    }

    private fun processImage(uri: Uri) {
        val bitmap = ImageStore.decodeUri(this, uri, 2400)
        if (bitmap == null) {
            setStatus("مش قادر أقرا الصورة")
            return
        }
        busy = true
        setStatus("بقطع الشخص من الخلفية...")
        val input = InputImage.fromBitmap(bitmap, 0)
        val client = try {
            segmenter()
        } catch (t: Throwable) {
            busy = false
            setStatus("خدمة القص مش متاحة على الجهاز ده. اتأكد إن خدمات جوجل بلاي محدّثة.")
            return
        }
        client.process(input)
            .addOnSuccessListener { result ->
                val fg = result.foregroundBitmap
                if (fg == null) {
                    busy = false
                    setStatus("الموديل لسه بينزّل، جرّب تاني بعد شوية")
                } else {
                    val saved = ImageStore.save(this, fg, bitmap)
                    busy = false
                    if (saved) {
                        setStatus("الخلفية جاهزة")
                        Prefs.notifyChanged(this)
                        if (::preview.isInitialized) preview.refresh()
                    } else {
                        setStatus("مش قادر أحفظ الصورة")
                    }
                }
            }
            .addOnFailureListener { error ->
                busy = false
                val text = error.message.orEmpty()
                val downloading = text.contains("download", true) || text.contains("MlKit", true)
                setStatus(
                    if (downloading) "الموديل لسه بينزّل، استنى شوية وجرّب تاني"
                    else "القص ما نجحش. جرّب صورة تانية أوضح."
                )
            }
    }

    private fun segmenter(): SubjectSegmenter {
        var client = segmenter
        if (client == null) {
            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundBitmap()
                .build()
            client = SubjectSegmentation.getClient(options)
            segmenter = client
        }
        return client
    }

    private fun setStatus(text: String) {
        if (::status.isInitialized) status.text = text
    }

    override fun onDestroy() {
        segmenter?.close()
        segmenter = null
        super.onDestroy()
    }

    // ---------- widgets built in code ----------

    private fun scroll(inner: LinearLayout): View {
        val sv = ScrollView(this)
        sv.isFillViewport = true
        sv.isVerticalScrollBarEnabled = false
        sv.addView(inner)
        return sv
    }

    private fun column(): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, dp(12), 0, dp(30))
        return box
    }

    private fun section(text: String): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.setTextColor(0xFFE6ECF5.toInt())
        tv.textSize = 14f
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
        tv.setPadding(0, dp(16), 0, dp(8))
        return tv
    }

    private fun muted(text: String): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.setTextColor(0xFF8C97A8.toInt())
        tv.textSize = 12f
        tv.setLineSpacing(dp(3).toFloat(), 1f)
        tv.setPadding(0, dp(6), 0, dp(6))
        return tv
    }

    private fun card(): GradientDrawable {
        val bg = GradientDrawable()
        bg.cornerRadius = dp(18).toFloat()
        bg.setColor(0xFF12161F.toInt())
        bg.setStroke(dp(1), 0xFF1E2530.toInt())
        return bg
    }

    private fun chipRow(labels: List<String>, selected: Int, onPick: (Int) -> Unit): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val chips = ArrayList<TextView>()
        labels.forEachIndexed { index, label ->
            val tv = TextView(this)
            tv.text = label
            tv.textSize = 12.5f
            tv.gravity = Gravity.CENTER
            tv.setPadding(dp(8), dp(9), dp(8), dp(9))
            tv.setOnClickListener {
                chips.forEachIndexed { j, chip -> styleChip(chip, j == index) }
                onPick(index)
            }
            chips.add(tv)
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.setMargins(dp(3), 0, dp(3), 0)
            row.addView(tv, lp)
        }
        chips.forEachIndexed { j, chip -> styleChip(chip, j == selected) }
        return row
    }

    private fun chipRowScroll(labels: List<String>, selected: Int, onPick: (Int) -> Unit): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val chips = ArrayList<TextView>()
        labels.forEachIndexed { index, label ->
            val tv = TextView(this)
            tv.text = label
            tv.textSize = 12.5f
            tv.gravity = Gravity.CENTER
            tv.setPadding(dp(14), dp(9), dp(14), dp(9))
            tv.setOnClickListener {
                chips.forEachIndexed { j, chip -> styleChip(chip, j == index) }
                onPick(index)
            }
            chips.add(tv)
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.setMargins(dp(3), 0, dp(3), 0)
            row.addView(tv, lp)
        }
        chips.forEachIndexed { j, chip -> styleChip(chip, j == selected) }
        scroll.addView(row)
        return scroll
    }

    private fun styleChip(tv: TextView, active: Boolean) {
        val bg = GradientDrawable()
        bg.cornerRadius = dp(13).toFloat()
        bg.setColor(if (active) accent else 0xFF141922.toInt())
        if (!active) bg.setStroke(dp(1), 0xFF20262F.toInt())
        tv.background = bg
        tv.setTextColor(if (active) 0xFF0B0E14.toInt() else 0xFFC9D3E0.toInt())
    }

    private fun slider(min: Int, max: Int, value: Int, onChange: (Int) -> Unit): View {
        val bar = SeekBar(this)
        bar.max = max - min
        bar.progress = (value - min).coerceIn(0, max - min)
        bar.progressTintList = ColorStateList.valueOf(accent)
        bar.thumbTintList = ColorStateList.valueOf(accent)
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                onChange(progress + min)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        return bar
    }

    private fun check(text: String, value: Boolean, onChange: (Boolean) -> Unit): CheckBox {
        val cb = CheckBox(this)
        cb.text = text
        cb.isChecked = value
        cb.setTextColor(0xFFC9D3E0.toInt())
        cb.textSize = 15f
        cb.buttonTintList = ColorStateList.valueOf(accent)
        cb.setPadding(0, dp(6), 0, dp(6))
        cb.setOnCheckedChangeListener { _, checked -> onChange(checked) }
        return cb
    }

    private fun button(text: String, primary: Boolean, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = text
        b.isAllCaps = false
        b.textSize = 14.5f
        val bg = GradientDrawable()
        bg.cornerRadius = dp(14).toFloat()
        bg.setColor(if (primary) accent else 0xFF161C26.toInt())
        if (!primary) bg.setStroke(dp(1), 0xFF262E3A.toInt())
        b.background = bg
        b.setTextColor(if (primary) 0xFF0B0E14.toInt() else 0xFFE6ECF5.toInt())
        b.setOnClickListener { onClick() }
        b.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)).apply {
            setMargins(0, dp(10), 0, 0)
        }
        return b
    }

    private fun swatches(): View {
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val current = Prefs.tint(this)
        val views = ArrayList<View>()
        colors.forEach { color ->
            val v = View(this)
            val bg = GradientDrawable()
            bg.shape = GradientDrawable.OVAL
            bg.setColor(color)
            v.background = bg
            v.alpha = if (color == current) 1f else 0.35f
            v.setOnClickListener {
                Prefs.setTint(this, color)
                views.forEach { it.alpha = 0.35f }
                v.alpha = 1f
                onChanged()
            }
            val lp = LinearLayout.LayoutParams(dp(34), dp(34))
            lp.setMargins(dp(5), dp(8), dp(5), dp(8))
            views.add(v)
            row.addView(v, lp)
        }
        scroll.addView(row)
        return scroll
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val RC_PICK = 41
    }
}
