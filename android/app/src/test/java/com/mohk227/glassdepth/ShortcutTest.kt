package com.mohk227.glassdepth

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShortcutTest {

    private fun icon(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#2B6CB0"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size * 0.6f
        }
        c.drawText("A", size * 0.2f, size * 0.75f, p)
        return bmp
    }

    @Test
    fun shortcutKeepsTargetAppAndLabel() {
        val context: Context = RuntimeEnvironment.getApplication()
        val launch = Intent(Intent.ACTION_MAIN).setPackage("com.example.target")
        val info = IconStudio.buildShortcut(context, "com.example.target", "تست زجاجي", icon(96), launch)
        assertEquals("تست زجاجي", info.shortLabel.toString())
        assertEquals("glass-com.example.target", info.id)
        assertEquals("com.example.target", info.intent?.`package`)
        assertNotNull(info.icon)
        assertTrue(info.intent?.flags?.and(Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }
}
