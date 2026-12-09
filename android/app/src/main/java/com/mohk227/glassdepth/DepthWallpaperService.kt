package com.mohk227.glassdepth

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlin.math.sin
import kotlin.random.Random

private const val FRAME_MS = 33L

/**
 * Live wallpaper: the cut-out subject in front, a live clock behind it, and the
 * background drifting with the home screen pages and the phone's tilt.
 */
class DepthWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = DepthEngine()

    private class Particle(var x: Float, var y: Float, var speed: Float, var size: Float, var phase: Float)

    inner class DepthEngine : Engine(), SensorEventListener {

        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var fg: Bitmap? = null
        private var bg: Bitmap? = null
        private var effect = Prefs.EFFECT_NONE
        private var showClock = true
        private var style: ClockStyle = ClockStyles.all[0]
        private var tint: Int = ClockStyles.tints[0]
        private var parallax = true
        private var pageOffset = 0.5f
        private var tilt = 0f
        private var width = 0
        private var height = 0

        private var sensors: SensorManager? = null
        private var fontFamily = "sans-serif"
        private var numberStyle = BigClock.STYLE_SPLIT
        private var clockPos = BigClock.POS_TOP
        private var sizeFactor = 1f
        private var showDateFlag = true
        private var receiverOn = false

        private val settingsReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                reload()
                forceDraw = true
            }
        }

        private fun registerSettings() {
            if (receiverOn) return
            try {
                val filter = IntentFilter(Prefs.ACTION_CHANGED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    this@DepthWallpaperService.registerReceiver(settingsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    this@DepthWallpaperService.registerReceiver(settingsReceiver, filter)
                }
                receiverOn = true
            } catch (t: Throwable) {
                receiverOn = false
            }
        }

        private fun unregisterSettings() {
            if (!receiverOn) return
            try {
                this@DepthWallpaperService.unregisterReceiver(settingsReceiver)
            } catch (t: Throwable) {
                // ignore
            }
            receiverOn = false
        }

        private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var shadePaint: Paint? = null
        private val particles = ArrayList<Particle>()

        private var forceDraw = true
        private var lastSecond = -1L
        private var lastTilt = 99f
        private var lastPage = -1f

        private val frame = object : Runnable {
            override fun run() {
                if (needsFrame()) drawFrame()
                handler.removeCallbacks(this)
                val delay = if (particles.isNotEmpty() || parallax) FRAME_MS else 200L
                if (visible) handler.postDelayed(this, delay)
            }
        }

        /** Draws only when something moved: the clock ticked, the phone tilted, the page scrolled. */
        private fun needsFrame(): Boolean {
            if (forceDraw) {
                forceDraw = false
                lastSecond = System.currentTimeMillis() / 1000L
                lastTilt = tilt
                lastPage = pageOffset
                return true
            }
            if (particles.isNotEmpty()) return true
            val second = System.currentTimeMillis() / 1000L
            val moved = kotlin.math.abs(tilt - lastTilt) > 0.004f ||
                kotlin.math.abs(pageOffset - lastPage) > 0.002f
            if (!moved && second == lastSecond) return false
            lastSecond = second
            lastTilt = tilt
            lastPage = pageOffset
            return true
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            forceDraw = true
            reload()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
            super.onSurfaceChanged(holder, format, w, h)
            width = w
            height = h
            shadePaint = null
            forceDraw = true
            rebuildParticles()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(frame)
            if (visible) {
                forceDraw = true
                reload()
                registerSettings()
                startSensor()
                handler.post(frame)
            } else {
                stopSensor()
                unregisterSettings()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(frame)
            stopSensor()
            super.onSurfaceDestroyed(holder)
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            pageOffset = xOffset
        }

        override fun onDestroy() {
            handler.removeCallbacks(frame)
            stopSensor()
            unregisterSettings()
            super.onDestroy()
        }

        // ---------- sensor ----------

        private fun startSensor() {
            try {
                val manager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
                val accel = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
                sensors = manager
                manager.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME)
            } catch (t: Throwable) {
                sensors = null
            }
        }

        private fun stopSensor() {
            try {
                sensors?.unregisterListener(this)
            } catch (t: Throwable) {
                // ignore
            }
            sensors = null
        }

        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
            val values = event.values
            val target = (-values[0] / 9.8f).coerceIn(-1f, 1f)
            tilt += (target - tilt) * 0.12f
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            // not used
        }

        // ---------- state ----------

        private fun reload() {
            val context = this@DepthWallpaperService
            fg = ImageStore.loadFg(context)
            bg = ImageStore.loadBg(context)
            effect = Prefs.effect(context)
            showClock = Prefs.showClock(context)
            style = Prefs.effectiveStyle(context)
            tint = Prefs.tint(context)
            parallax = Prefs.parallax(context)
            fontFamily = Prefs.font(context)
            numberStyle = Prefs.numberStyle(context)
            clockPos = Prefs.clockPos(context)
            sizeFactor = Prefs.size(context)
            showDateFlag = Prefs.showDate(context)
            rebuildParticles()
        }

        private fun rebuildParticles() {
            particles.clear()
            if (width <= 0 || height <= 0) return
            val count = when (effect) {
                Prefs.EFFECT_RAIN -> 90
                Prefs.EFFECT_SNOW -> 60
                Prefs.EFFECT_STARS -> 45
                else -> 0
            }
            if (count == 0) return
            val random = Random(System.nanoTime().toInt())
            for (index in 0 until count) {
                val speed: Float
                val size: Float
                when (effect) {
                    Prefs.EFFECT_RAIN -> {
                        speed = 18f + random.nextFloat() * 14f
                        size = 12f + random.nextFloat() * 22f
                    }
                    Prefs.EFFECT_SNOW -> {
                        speed = 1.2f + random.nextFloat() * 1.6f
                        size = 2f + random.nextFloat() * 3.5f
                    }
                    else -> {
                        speed = 0f
                        size = 1f + random.nextFloat() * 2f
                    }
                }
                particles.add(
                    Particle(
                        random.nextFloat() * width,
                        random.nextFloat() * height,
                        speed,
                        size,
                        random.nextFloat() * 6.28f
                    )
                )
            }
        }

        // ---------- drawing ----------

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) render(canvas)
            } catch (t: Throwable) {
                // surface went away
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (t: Throwable) {
                        // ignore
                    }
                }
            }
        }

        private fun render(canvas: Canvas) {
            val w = canvas.width
            val h = canvas.height
            if (w <= 0 || h <= 0) return
            if (w != width || h != height) {
                width = w
                height = h
                shadePaint = null
                rebuildParticles()
            }

            val shift = if (parallax) (pageOffset - 0.5f) * -22f + tilt * -8f else (pageOffset - 0.5f) * -22f
            val background = bg
            if (background != null) {
                drawCover(canvas, background, shift, 1.12f)
            } else {
                canvas.drawColor(Color.parseColor("#0B0D12"))
            }

            val shade = shade()
            if (shade != null) canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), shade)

            if (showClock) drawClock(canvas)
            drawParticles(canvas)

            val subject = fg
            if (subject != null) {
                val targetHeight = h * 0.66f
                val scale = targetHeight / subject.height
                val targetWidth = subject.width * scale
                val left = (w - targetWidth) / 2f + tilt * 16f
                val top = h - targetHeight
                canvas.drawBitmap(
                    subject,
                    null,
                    RectF(left, top, left + targetWidth, top + targetHeight),
                    bitmapPaint
                )
            } else {
                drawHint(canvas)
            }
        }

        private fun drawCover(canvas: Canvas, bitmap: Bitmap, shiftX: Float, zoom: Float) {
            val scale = maxOf(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height) * zoom
            val drawWidth = bitmap.width * scale
            val drawHeight = bitmap.height * scale
            val left = (width - drawWidth) / 2f + shiftX
            val top = (height - drawHeight) / 2f
            canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawWidth, top + drawHeight), bitmapPaint)
        }

        private fun shade(): Paint? {
            var paint = shadePaint
            if (paint == null) {
                paint = Paint()
                paint.shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    intArrayOf(0x73000000, 0x1A000000, 0x99000000.toInt()),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                shadePaint = paint
            }
            return paint
        }

        private fun drawClock(canvas: Canvas) {
            BigClock.draw(
                canvas,
                width.toFloat(),
                height.toFloat(),
                java.util.Calendar.getInstance(),
                tint,
                fontFamily,
                numberStyle,
                clockPos,
                sizeFactor,
                showDateFlag
            )
        }

        private fun drawParticles(canvas: Canvas) {
            if (particles.isEmpty()) return
            val dt = FRAME_MS / 1000f
            when (effect) {
                Prefs.EFFECT_RAIN -> {
                    strokePaint.style = Paint.Style.STROKE
                    strokePaint.strokeWidth = 2f
                    strokePaint.color = 0x55CFE8FF
                    for (p in particles) {
                        p.y += p.speed * dt * 40f
                        if (p.y > height) {
                            p.y = -20f
                            p.x = Random.nextFloat() * width
                        }
                        canvas.drawLine(p.x, p.y, p.x - 3f, p.y + p.size, strokePaint)
                    }
                    strokePaint.style = Paint.Style.FILL
                }
                Prefs.EFFECT_SNOW -> {
                    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
                    fill.color = 0xCCFFFFFF.toInt()
                    for (p in particles) {
                        p.y += p.speed * dt * 24f
                        p.x += sin(p.y * 0.02f + p.phase) * 0.6f
                        if (p.y > height) {
                            p.y = -10f
                            p.x = Random.nextFloat() * width
                        }
                        canvas.drawCircle(p.x, p.y, p.size, fill)
                    }
                }
                Prefs.EFFECT_STARS -> {
                    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (p in particles) {
                        p.phase += 0.05f
                        val alpha = (120 + 120 * sin(p.phase)).toInt().coerceIn(0, 255)
                        fill.color = (alpha shl 24) or 0x00EAF4FF
                        canvas.drawCircle(p.x, p.y, p.size, fill)
                    }
                }
            }
        }

        private fun drawHint(canvas: Canvas) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = Typeface.DEFAULT
            textPaint.color = 0x99FFFFFF.toInt()
            textPaint.textSize = width * 0.045f
            canvas.drawText(
                getString(R.string.wp_placeholder),
                width / 2f,
                height * 0.5f,
                textPaint
            )
        }
    }
}
