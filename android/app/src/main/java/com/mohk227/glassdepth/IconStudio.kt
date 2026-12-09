package com.mohk227.glassdepth

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/** تاب «الأيقونات»: بيولّد أيقونة زجاجية لأي تطبيق وبيحطها اختصار على الشاشة. */
class IconStudio(private val host: Activity) {

    private val accent = 0xFFE8B15C.toInt()
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var preview: ImageView
    private lateinit var nameField: EditText
    private lateinit var hint: TextView
    private var chosenPackage: String? = null
    private var chosenDrawable: Drawable? = null
    private var chosenLabel: String = ""

    private fun dp(value: Int): Int = (value * host.resources.displayMetrics.density).toInt()

    fun build(): View {
        val box = LinearLayout(host)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, dp(12), 0, dp(30))

        val card = LinearLayout(host)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(16), dp(16), dp(16), dp(16))
        card.background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = dp(20).toFloat()
            setColor(0xFF11151D.toInt())
            setStroke(dp(1), 0xFF232B37.toInt())
        }

        val row = LinearLayout(host)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        preview = ImageView(host)
        preview.scaleType = ImageView.ScaleType.FIT_CENTER
        row.addView(preview, LinearLayout.LayoutParams(dp(84), dp(84)))

        val texts = LinearLayout(host)
        texts.orientation = LinearLayout.VERTICAL
        texts.setPadding(dp(14), 0, 0, 0)
        val title = TextView(host)
        title.text = "معاينة الأيقونة"
        title.setTextColor(0xFFF4F7FC.toInt())
        title.textSize = 15f
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
        nameField = EditText(host)
        nameField.hint = "اسم الأيقونة"
        nameField.setTextColor(0xFFF4F7FC.toInt())
        nameField.setHintTextColor(0xFF5E6878.toInt())
        nameField.textSize = 13f
        nameField.inputType = android.text.InputType.TYPE_CLASS_TEXT
        texts.addView(title)
        texts.addView(nameField)
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(row)

        hint = TextView(host)
        hint.text = "اختار تطبيق من اللستة تحت، وبعدين دوس «حطها على الشاشة»."
        hint.setTextColor(0xFF8C97A8.toInt())
        hint.textSize = 12f
        hint.setPadding(0, dp(10), 0, dp(10))
        card.addView(hint)

        val add = Button(host)
        add.text = "حطها على الشاشة"
        add.isAllCaps = false
        add.textSize = 14.5f
        add.background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(accent)
        }
        add.setTextColor(0xFF0B0E14.toInt())
        add.setOnClickListener { addShortcut() }
        card.addView(add, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)))

        box.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val section = TextView(host)
        section.text = "اختار تطبيق"
        section.setTextColor(0xFF8C97A8.toInt())
        section.textSize = 12.5f
        section.setPadding(0, dp(18), 0, dp(8))
        box.addView(section)

        val list = LinearLayout(host)
        list.orientation = LinearLayout.VERTICAL
        box.addView(list)

        loadApps(list)
        return box
    }

    private fun loadApps(list: LinearLayout) {
        val pm = host.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        Thread {
            val found = ArrayList<Triple<String, String, Drawable>>()
            try {
                val resolved = pm.queryIntentActivities(query, 0)
                val seen = HashSet<String>()
                for (info in resolved) {
                    val pkg = info.activityInfo.packageName
                    if (pkg == host.packageName || !seen.add(pkg)) continue
                    val label = try {
                        pm.getApplicationLabel(info.activityInfo.applicationInfo).toString()
                    } catch (t: Throwable) {
                        pkg
                    }
                    val icon = try {
                        info.loadIcon(pm)
                    } catch (t: Throwable) {
                        null
                    } ?: continue
                    found.add(Triple(pkg, label, icon))
                }
            } catch (t: Throwable) {
                // ignore
            }
            found.sortBy { it.second }
            handler.post {
                if (found.isEmpty()) {
                    hint.text = "مش لاقي تطبيقات على الجهاز."
                    return@post
                }
                for (item in found) addRow(list, item)
            }
        }.start()
    }

    private fun addRow(list: LinearLayout, item: Triple<String, String, Drawable>) {
        val row = LinearLayout(host)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(6), dp(8), dp(6), dp(8))

        val icon = ImageView(host)
        row.addView(icon, LinearLayout.LayoutParams(dp(36), dp(36)))
        icon.setImageDrawable(item.third)

        val label = TextView(host)
        label.text = item.second
        label.setTextColor(0xFFE6ECF5.toInt())
        label.textSize = 13.5f
        label.setPadding(dp(12), 0, 0, 0)
        row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        row.setOnClickListener {
            chosenPackage = item.first
            chosenDrawable = item.third
            chosenLabel = item.second
            nameField.setText(item.second)
            refreshPreview()
            hint.text = "معاينة «" + item.second + "» — لو عاجبك دوس «حطها على الشاشة»."
        }
        list.addView(row)
    }

    private fun refreshPreview() {
        val source = chosenDrawable ?: return
        val bitmap = GlassIcon.render(
            source,
            dp(96),
            Prefs.tint(host),
            Prefs.opacity(host)
        )
        preview.setImageBitmap(bitmap)
    }

    companion object {
        /** الاختصار نفسه: بيفتح التطبيق الأصلي وبيشيل الأيقونة الزجاجية. */
        fun buildShortcut(
            context: android.content.Context,
            pkg: String,
            label: String,
            bitmap: Bitmap,
            launch: Intent
        ): ShortcutInfoCompat = ShortcutInfoCompat.Builder(context, "glass-" + pkg)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(IconCompat.createWithBitmap(bitmap))
            .setIntent(Intent(launch).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            .build()
    }

    private fun addShortcut() {
        val pkg = chosenPackage
        val drawable = chosenDrawable
        if (pkg == null || drawable == null) {
            hint.text = "اختار تطبيق الأول."
            return
        }
        val launch = host.packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) {
            hint.text = "التطبيق ده مش بيتفتح من هنا."
            return
        }
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(host)) {
            hint.text = "اللانشر اللي على الجهاز مش بيدعم إضافة اختصارات للشاشة."
            return
        }
        val label = nameField.text.toString().ifBlank { chosenLabel }
        val bitmap: Bitmap = GlassIcon.render(drawable, dp(144), Prefs.tint(host), Prefs.opacity(host))
        val info = buildShortcut(host, pkg, label, bitmap, launch)
        try {
            val ok = ShortcutManagerCompat.requestPinShortcut(host, info, null)
            hint.text = if (ok) "تم — وافق على الإضافة من الرسالة اللي هتظهر." else "مش عارف أضيف الاختصار."
        } catch (t: Throwable) {
            hint.text = "حصلت مشكلة وأنا بضيف الاختصار."
        }
    }
}
