package com.mohk227.glassdepth

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/** Saves the cut-out subject and its background so the wallpaper and the app can reload them. */
object ImageStore {

    fun fgFile(context: Context): File = File(context.filesDir, "cutout_fg.png")

    fun bgFile(context: Context): File = File(context.filesDir, "cutout_bg.jpg")

    fun hasImage(context: Context): Boolean = fgFile(context).exists() && bgFile(context).exists()

    private const val MAX_SIDE = 1600

    private fun shrink(source: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= maxSide) return source
        val scale = maxSide.toFloat() / longest
        val scaled = Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== source) source.recycle()
        return scaled
    }

    fun save(context: Context, fgIn: Bitmap, bgIn: Bitmap): Boolean {
        return try {
            val fg = shrink(fgIn, MAX_SIDE)
            val bg = shrink(bgIn, MAX_SIDE)
            FileOutputStream(fgFile(context)).use { fg.compress(Bitmap.CompressFormat.PNG, 100, it) }
            FileOutputStream(bgFile(context)).use { bg.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun loadFg(context: Context): Bitmap? = decodeFile(fgFile(context))

    fun loadBg(context: Context): Bitmap? = decodeFile(bgFile(context))

    private fun decodeFile(file: File): Bitmap? {
        return try {
            if (!file.exists()) null else BitmapFactory.decodeFile(file.absolutePath)
        } catch (t: Throwable) {
            null
        }
    }

    /** Reads a picked image, scaled down so segmentation stays fast on a phone. */
    fun decodeUri(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options()
            bounds.inJustDecodeBounds = true
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            if (longest > 0) {
                while (longest / sample > maxSide) sample *= 2
            }

            val options = BitmapFactory.Options()
            options.inSampleSize = sample
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        } catch (t: Throwable) {
            null
        }
    }
}
