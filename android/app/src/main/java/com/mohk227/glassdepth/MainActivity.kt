package com.mohk227.glassdepth

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions

class MainActivity : Activity() {

    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private lateinit var clockSwitch: CheckBox
    private lateinit var chips: List<TextView>
    private lateinit var wTime: TextView
    private lateinit var wDate: TextView
    private lateinit var wBattery: TextView

    private var busy = false
    private var segmenter: SubjectSegmenter? = null

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            renderWidgetPreview()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        preview = findViewById(R.id.preview)
        status = findViewById(R.id.status)
        clockSwitch = findViewById(R.id.clockSwitch)
        wTime = findViewById(R.id.wTime)
        wDate = findViewById(R.id.wDate)
        wBattery = findViewById(R.id.wBattery)
        chips = listOf(
            findViewById(R.id.chipNone),
            findViewById(R.id.chipRain),
            findViewById(R.id.chipSnow),
            findViewById(R.id.chipStars)
        )

        findViewById<Button>(R.id.pickBtn).setOnClickListener { pickImage() }
        findViewById<Button>(R.id.wallBtn).setOnClickListener { setLiveWallpaper() }

        clockSwitch.setOnCheckedChangeListener { _, checked -> Prefs.setShowClock(this, checked) }

        chips.forEachIndexed { index, chip ->
            chip.setOnClickListener {
                Prefs.setEffect(this, index)
                paintChips()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        clockSwitch.isChecked = Prefs.showClock(this)
        paintChips()
        showSavedPreview()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        try {
            segmenter?.close()
        } catch (t: Throwable) {
            // nothing to do
        }
        segmenter = null
        super.onDestroy()
    }

    // ---------- photo + cut-out ----------

    private fun pickImage() {
        if (busy) return
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        intent.addCategory(Intent.CATEGORY_OPENABLE)
        try {
            startActivityForResult(Intent.createChooser(intent, getString(R.string.pick_hint)), RC_PICK)
        } catch (t: Throwable) {
            setStatus(getString(R.string.err_read))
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
            setStatus(getString(R.string.err_read))
            return
        }
        busy = true
        setStatus(getString(R.string.cutting))
        val input = InputImage.fromBitmap(bitmap, 0)
        segmenter().process(input)
            .addOnSuccessListener { result ->
                val fg: Bitmap? = result.foregroundBitmap
                if (fg == null) {
                    busy = false
                    setStatus(getString(R.string.model_pending))
                } else {
                    val saved = ImageStore.save(this, fg, bitmap)
                    busy = false
                    if (saved) {
                        setStatus(getString(R.string.cut_done))
                        showSavedPreview()
                    } else {
                        setStatus(getString(R.string.err_save))
                    }
                }
            }
            .addOnFailureListener { error ->
                busy = false
                setStatus(getString(R.string.err_cut) + " " + (error.message ?: ""))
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

    // ---------- previews ----------

    private fun showSavedPreview() {
        val fg = ImageStore.loadFg(this)
        val bg = ImageStore.loadBg(this)
        if (fg == null || bg == null) {
            preview.setImageDrawable(null)
            if (!busy) setStatus(getString(R.string.no_image_yet))
            return
        }
        preview.setImageBitmap(composePreview(fg, bg))
    }

    private fun composePreview(fg: Bitmap, bg: Bitmap): Bitmap {
        val width = 720
        val height = 480
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val cover = maxOf(width.toFloat() / bg.width, height.toFloat() / bg.height)
        val bgW = bg.width * cover
        val bgH = bg.height * cover
        val bgLeft = (width - bgW) / 2f
        val bgTop = (height - bgH) / 2f
        canvas.drawBitmap(bg, null, RectF(bgLeft, bgTop, bgLeft + bgW, bgTop + bgH), bitmapPaint)

        val shade = Paint()
        shade.color = 0x66000000
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shade)

        val text = Paint(Paint.ANTI_ALIAS_FLAG)
        text.color = 0xFFF6FAFF.toInt()
        text.textAlign = Paint.Align.CENTER
        text.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        text.textSize = height * 0.17f
        canvas.drawText(ClockText.time(), width / 2f, height * 0.40f, text)

        text.textSize = height * 0.06f
        text.color = 0xCCDDE7F5.toInt()
        canvas.drawText(ClockText.date(), width / 2f, height * 0.52f, text)

        val fgHeight = height * 0.78f
        val fgScale = fgHeight / fg.height
        val fgWidth = fg.width * fgScale
        val fgLeft = (width - fgWidth) / 2f
        val fgTop = height - fgHeight
        canvas.drawBitmap(fg, null, RectF(fgLeft, fgTop, fgLeft + fgWidth, fgTop + fgHeight), bitmapPaint)

        return out
    }

    private fun renderWidgetPreview() {
        wTime.text = ClockText.time()
        wDate.text = ClockText.date()
        wBattery.text = ClockText.batteryText(this)
    }

    private fun paintChips() {
        val current = Prefs.effect(this)
        chips.forEachIndexed { index, chip ->
            chip.setBackgroundResource(if (index == current) R.drawable.chip_on else R.drawable.chip_off)
        }
    }

    // ---------- wallpaper ----------

    private fun setLiveWallpaper() {
        if (!ImageStore.hasImage(this)) {
            setStatus(getString(R.string.need_image))
            return
        }
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
        intent.putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(this, DepthWallpaperService::class.java)
        )
        try {
            startActivity(intent)
        } catch (t: Throwable) {
            try {
                startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            } catch (second: Throwable) {
                setStatus(getString(R.string.err_wall))
            }
        }
    }

    private fun setStatus(message: String) {
        status.text = message
    }

    private companion object {
        const val RC_PICK = 1001
    }
}
