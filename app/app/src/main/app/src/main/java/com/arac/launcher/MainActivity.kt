package com.arac.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val red = Color.parseColor("#FF3346")
    private val dark = Color.parseColor("#141416")
    private val names = listOf("Spotify", "Kamera", "Müzik", "Navigasyon",
        "Telefon", "CarPlay", "Android Auto", "Uygulamalar")
    private val defaults = mapOf(0 to "com.spotify.music", 3 to "com.google.android.apps.maps")
    private val prefs by lazy { getSharedPreferences("tiles", MODE_PRIVATE) }
    private var editing = false
    private var u = 1f

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        u = minOf(resources.displayMetrics.widthPixels / 1600f,
            resources.displayMetrics.heightPixels / 600f)
    }

    override fun onResume() {
        super.onResume()
        draw()
    }

    override fun onBackPressed() {}

    private fun px(v: Int) = (v * u).toInt()

    private fun box(fill: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = px(24).toFloat()
        setStroke(px(2), Color.parseColor("#C3162A"))
    }

    private fun size(view: TextView, s: Int) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, s * u)
        view.setTextColor(Color.WHITE)
    }

    private fun button(label: String, s: Int, fill: Int, click: () -> Unit) =
        TextView(this).apply {
            text = label
            size(this, s)
            gravity = Gravity.CENTER
            background = box(fill)
            setOnClickListener { click() }
        }

    private fun cell(w: Int, h: Int, weight: Float) =
        LinearLayout.LayoutParams(w, h, weight).apply { setMargins(px(8), px(8), px(8), px(8)) }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Açılamadı", Toast.LENGTH_SHORT).show()
        }
    }

    private fun appList(picked: (String) -> Unit) {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(query, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        val labels = apps.map { it.loadLabel(packageManager).toString() }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Uygulama seç")
            .setItems(labels) { _, i -> picked(apps[i].activityInfo.packageName) }
            .show()
    }

    private fun choose(i: Int) = appList { pkg ->
        prefs.edit().putString("t$i", pkg).apply()
        editing = false
        draw()
    }

    private fun tile(i: Int): TextView {
        val saved = prefs.getString("t$i", null)
        val label = if (saved == null) names[i] else try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(saved, 0)).toString()
        } catch (e: Exception) { names[i] }
        val view = button(label, 30, if (i == 0) red else dark) {
            val pkg = saved ?: defaults[i]
            val launch = pkg?.let { packageManager.getLaunchIntentForPackage(it) }
            if (i == 7) appList { p -> packageManager.getLaunchIntentForPackage(p)?.let { open(it) } }
            else if (editing || launch == null) choose(i)
            else open(launch)
        }
        if (i != 7) view.setOnLongClickListener { choose(i); true }
        return view
    }

    private fun draw() {
        val root = LinearLayout(this)
        root.setBackgroundColor(Color.BLACK)
        root.setPadding(px(12), px(12), px(12), px(12))

        val left = LinearLayout(this)
        left.orientation = LinearLayout.VERTICAL
        left.setPadding(px(20), px(20), px(20), px(20))
        left.background = box(Color.parseColor("#1A0306"))

        left.addView(TextView(this).apply { text = "Hoş geldin"; size(this, 30) })
        left.addView(TextClock(this).apply {
            format12Hour = "HH:mm"
            format24Hour = "HH:mm"
            size(this, 120)
            setShadowLayer(px(24).toFloat(), 0f, 0f, red)
        })
        left.addView(TextClock(this).apply {
            format12Hour = "d MMMM yyyy EEEE"
            format24Hour = "d MMMM yyyy EEEE"
            size(this, 28)
        })
        left.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        val quick = LinearLayout(this)
        val wifi = if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_WIFI
            else Settings.ACTION_WIFI_SETTINGS
        quick.addView(button("Wi-Fi", 22, dark) { open(Intent(wifi)) }, cell(0, px(80), 1f))
        quick.addView(button("Konum", 22, dark) {
            open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }, cell(0, px(80), 1f))
        quick.addView(button("Bluetooth", 22, dark) {
            open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }, cell(0, px(80), 1f))
        quick.addView(button(if (editing) "Bitti" else "Düzenle", 22, if (editing) red else dark) {
            editing = !editing
            draw()
        }, cell(0, px(80), 1f))
        left.addView(quick)
        root.addView(left, cell(0, -1, 2f))

        val grid = LinearLayout(this)
        grid.orientation = LinearLayout.VERTICAL
        for (r in 0..1) {
            val row = LinearLayout(this)
            for (c in 0..3) row.addView(tile(r * 4 + c), cell(0, -1, 1f))
            grid.addView(row, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        root.addView(grid, LinearLayout.LayoutParams(0, -1, 3f))
        setContentView(root)
    }
}
