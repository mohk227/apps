package com.mohk227.glassdepth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenTest {

    private val out = File(System.getProperty("glassdepth.render.dir") ?: "/tmp/render")

    private fun shot(root: View, name: String) {
        val w = 1080
        val h = 2280
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.parseColor("#06070A"))
        root.draw(canvas)
        out.mkdirs()
        FileOutputStream(File(out, name + ".png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun clickTab(view: View, label: String): Boolean {
        if (view is TextView && view.text?.toString() == label) {
            view.performClick()
            ShadowLooper.idleMainLooper()
            return true
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                if (clickTab(view.getChildAt(i), label)) return true
            }
        }
        return false
    }

    @Test
    fun renderScreens() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val root = activity.window.decorView
        shot(root, "screen-1-wallpaper")
        println("tab widgets: " + clickTab(root, "الودجتس"))
        shot(root, "screen-2-widgets")
        println("tab settings: " + clickTab(root, "الإعدادات"))
        shot(root, "screen-3-settings")
        println("tab wallpaper: " + clickTab(root, "الخلفية"))
        shot(root, "screen-4-wallpaper-again")
    }
}
