package com.arac.launcher

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.util.TypedValue
import android.view.DragEvent
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Collections
import java.util.Date
import java.util.Locale

// 24x24 birimlik alana çizilen basit simge
class Icon(private val color: Int, private val shape: (Canvas, Paint) -> Unit) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        paint.color = color
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.8f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(bounds.width() / 24f, bounds.height() / 24f)
        shape(canvas, paint)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(filter: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

class MainActivity : Activity() {
    private val red = Color.parseColor("#FF3346")
    private val night get() = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) !in 7..18
    private var builtNight = false
    private val line get() = Color.parseColor(if (night) "#E10F24" else "#C9102A")
    private val dark get() = Color.parseColor(if (night) "#101012" else "#FFFFFF")
    private val grey get() = Color.parseColor(if (night) "#26262B" else "#E6E6EC")
    private val ink get() = if (night) Color.WHITE else Color.parseColor("#121214")
    private var car: CarView? = null
    private var speed = 0
    private var farMode = false
    private val gps = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            speed = if (location.hasSpeed()) (location.speed * 3.6f).toInt() else 0
            car?.speed = speed
            car?.invalidate()
        }
        override fun onStatusChanged(p: String, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(p: String) {}
        override fun onProviderDisabled(p: String) {}
    }
    private val prefs by lazy { getSharedPreferences("ayar", MODE_PRIVATE) }
    private val audio by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private var editing = false
    private val names = listOf("Spotify", "YouTube", "Navigasyon", "Kamera", "CarPlay", "Uygulamalar")
    private val columns = listOf("left", "mid", "grid")
    private var u = 1f
    // assets/agresif.ttf varsa onu, yoksa dar kalın eğik sistem fontunu kullanır
    private val face: Typeface by lazy {
        try { Typeface.createFromAsset(assets, "agresif.ttf") }
        catch (e: Exception) { Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC) }
    }
    private var dateView: TextView? = null
    private var weatherView: TextView? = null
    private var weather = "Hava durumu alınıyor..."
    private var weatherTime = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            dateView?.text = SimpleDateFormat("d MMMM yyyy EEEE", Locale("tr", "TR")).format(Date())
            if (System.currentTimeMillis() - weatherTime > 30 * 60 * 1000) loadWeather()
            if (night != builtNight) build()
            handler.postDelayed(this, 30000)
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        u = minOf(resources.displayMetrics.widthPixels / 1600f,
            resources.displayMetrics.heightPixels / 600f)
        requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION), 3)
    }

    override fun onResume() {
        super.onResume()
        build()
        handler.removeCallbacks(tick)
        handler.post(tick)
        startGps()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
        (getSystemService(LOCATION_SERVICE) as LocationManager).removeUpdates(gps)
    }

    private fun startGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) return
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        if (LocationManager.GPS_PROVIDER in manager.allProviders)
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, gps)
    }

    private fun showWeather(value: String) {
        weather = value
        weatherView?.text = value
    }

    private fun loadWeather() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) return showWeather("Hava: konum izni yok")
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        val providers = manager.getProviders(true)
        val place = providers.firstNotNullOfOrNull { manager.getLastKnownLocation(it) }
        if (place == null) {
            val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }
                ?: return showWeather("Hava: konum kapalı")
            manager.requestSingleUpdate(provider, object : LocationListener {
                override fun onLocationChanged(location: Location) = fetch(location)
                override fun onStatusChanged(p: String, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(p: String) {}
                override fun onProviderDisabled(p: String) {}
            }, Looper.getMainLooper())
            showWeather("Hava: konum bekleniyor")
        } else fetch(place)
    }

    private fun fetch(place: Location) {
        weatherTime = System.currentTimeMillis()
        Thread {
            val result = try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=${place.latitude}" +
                    "&longitude=${place.longitude}&current=temperature_2m,weather_code"
                val now = JSONObject(URL(url).readText()).getJSONObject("current")
                val sky = when (now.getInt("weather_code")) {
                    0 -> "Açık"
                    1, 2 -> "Parçalı bulutlu"
                    3 -> "Bulutlu"
                    45, 48 -> "Sisli"
                    in 51..67, in 80..82 -> "Yağmurlu"
                    in 71..77, 85, 86 -> "Karlı"
                    in 95..99 -> "Fırtınalı"
                    else -> ""
                }
                "${Math.round(now.getDouble("temperature_2m"))}°C  $sky"
            } catch (e: Exception) {
                weatherTime = 0L
                "Hava: internet yok"
            }
            runOnUiThread { showWeather(result) }
        }.start()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {}

    private fun px(v: Int) = (v * u).toInt()

    private fun box(vararg colors: Int) = GradientDrawable().apply {
        if (colors.size == 1) setColor(colors[0]) else {
            this.colors = colors
            orientation = GradientDrawable.Orientation.TL_BR
        }
        cornerRadius = px(24).toFloat()
        setStroke(maxOf(1, px(2)), line)
    }

    private fun label(value: String, s: Int) = TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_PX, s * u)
        setTextColor(ink)
        typeface = face
        gravity = Gravity.CENTER
    }

    private fun button(value: String, s: Int, fill: Int, click: () -> Unit) =
        label(value, s).apply {
            background = box(fill)
            setOnClickListener { click() }
        }

    private fun cell(w: Int, h: Int, weight: Float = 0f, gap: Int = 6) =
        LinearLayout.LayoutParams(w, h, weight).apply {
            setMargins(px(gap), px(gap), px(gap), px(gap))
        }

    private fun row() = LinearLayout(this)
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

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
        val names = apps.map { it.loadLabel(packageManager).toString() }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Uygulama seç")
            .setItems(names) { _, i -> picked(apps[i].activityInfo.packageName) }
            .show()
    }

    private fun choose(key: String) = appList { pkg ->
        prefs.edit().putString(key, pkg).apply()
        editing = false
        build()
    }

    // Verilen paketlerden kurulu olan ilkini bulur
    private fun app(vararg names: String): Intent? =
        names.firstNotNullOfOrNull { packageManager.getLaunchIntentForPackage(it) }

    // Seçili uygulama varsa onu, yoksa varsayılanı açar
    private fun launch(key: String, fallback: Intent?) {
        if (editing) return choose(key)
        val saved = prefs.getString(key, null)
        val intent = saved?.let { packageManager.getLaunchIntentForPackage(it) } ?: fallback
        if (intent == null || intent.resolveActivity(packageManager) == null) choose(key)
        else open(intent)
    }

    private fun tile(name: String, shape: (Canvas, Paint) -> Unit, action: () -> Unit): View {
        val saved = prefs.getString(name, null)
        val pkg = saved ?: when (name) {
            "Spotify" -> "com.spotify.music"
            "YouTube" -> "com.google.android.youtube"
            "Navigasyon" -> "ru.yandex.yandexmaps"
            else -> null
        }
        var appIcon: Drawable? = null
        try { if (pkg != null) appIcon = packageManager.getApplicationIcon(pkg) } catch (e: Exception) { }
        val view = column()
        view.gravity = Gravity.CENTER
        view.background = box(dark)
        val badge = FrameLayout(this)
        if (appIcon != null) badge.background = appIcon else {
            badge.background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#FF3B50"), Color.parseColor("#8A0414")))
                .apply { cornerRadius = px(26).toFloat() }
            badge.addView(View(this).apply { background = Icon(Color.WHITE, shape) },
                FrameLayout.LayoutParams(px(58), px(58), Gravity.CENTER))
        }
        view.addView(badge, LinearLayout.LayoutParams(px(92), px(92)))
        // uygulama değiştirildiyse kutuda onun adı yazar
        val title = saved?.let {
            try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(it, 0)).toString() }
            catch (e: Exception) { null }
        } ?: name
        view.addView(label(title, 26).apply { setPadding(0, px(10), 0, 0); maxLines = 1 })
        view.setOnClickListener { action() }
        movable(view, "t:$name") { if (name != "Uygulamalar") choose(name) }
        return view
    }

    private fun media(code: Int) {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private val note: (Canvas, Paint) -> Unit = { c, p ->
        c.drawLine(9f, 18f, 9f, 5f, p); c.drawLine(9f, 5f, 19f, 3f, p)
        c.drawLine(19f, 3f, 19f, 16f, p)
        c.drawCircle(6f, 18f, 3f, p); c.drawCircle(16f, 16f, 3f, p)
    }

    private fun picture(key: String, code: Int, hint: String, s: Int): View {
        val image = ImageView(this)
        image.scaleType = ImageView.ScaleType.FIT_CENTER
        var loaded = false
        prefs.getString(key, null)?.let { saved ->
            try {
                val small = BitmapFactory.Options().apply { inSampleSize = 2 }
                contentResolver.openInputStream(Uri.parse(saved))?.use {
                    image.setImageBitmap(BitmapFactory.decodeStream(it, null, small))
                    loaded = true
                }
            } catch (e: Exception) { }
        }
        val frame = FrameLayout(this)
        frame.background = box(Color.parseColor("#111114"), Color.parseColor("#4A0810"))
        frame.addView(image)
        if (!loaded) frame.addView(label(hint, s))
        frame.setOnClickListener {
            val pick = Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
            try { startActivityForResult(pick, code) } catch (e: Exception) {
                Toast.makeText(this, "Galeri açılamadı", Toast.LENGTH_SHORT).show()
            }
        }
        return frame
    }

    private fun brightness(): View {
        val line = row()
        line.gravity = Gravity.CENTER_VERTICAL
        line.addView(label("Parlaklık", 20), cell(px(84), px(52)))
        val seek = SeekBar(this)
        seek.max = 245
        seek.progress = Settings.System.getInt(contentResolver,
            Settings.System.SCREEN_BRIGHTNESS, 128) - 10
        seek.progressTintList = android.content.res.ColorStateList.valueOf(red)
        seek.thumbTintList = android.content.res.ColorStateList.valueOf(red)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                if (!fromUser || !Settings.System.canWrite(this@MainActivity)) return
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, value + 10)
            }
            override fun onStartTrackingTouch(bar: SeekBar) {
                if (!Settings.System.canWrite(this@MainActivity))
                    open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:$packageName")))
            }
            override fun onStopTrackingTouch(bar: SeekBar) {}
        })
        line.addView(seek, cell(0, px(56), 1f))
        return line
    }

    private fun carPanel(): View {
        var angle = prefs.getInt("angle", 0)
        val view = CarView(this)
        view.night = night
        view.speed = speed
        view.face = face
        view.title = listOf("ÖN", "SAĞ", "ARKA", "SOL")[angle]
        view.lights = prefs.getString("far$angle", "")!!
        view.background = box(dark, Color.parseColor(if (night) "#3A040C" else "#FFE3E6"))
        // her açının fotoğrafı bir kez okunur, geçişte takılma olmaz
        val cache = HashMap<Int, Bitmap?>()
        fun photo(i: Int) = cache.getOrPut(i) {
            prefs.getString("car$i", null)?.let { saved ->
                try {
                    val small = BitmapFactory.Options().apply { inSampleSize = 2 }
                    contentResolver.openInputStream(Uri.parse(saved))?.use {
                        BitmapFactory.decodeStream(it, null, small)
                    }
                } catch (e: Exception) { null }
            }
        }
        view.photo = photo(angle)
        for (i in 0..3) view.post { photo(i) }
        prefs.getString("car2", null)?.let { saved ->
            try {
                contentResolver.openInputStream(Uri.parse(saved))?.use {
                    view.rear = BitmapFactory.decodeStream(it)
                }
            } catch (e: Exception) { }
        }
        view.setOnTouchListener { v, event ->
            if (farMode && event.action == MotionEvent.ACTION_UP) {
                val point = "${event.x / v.width},${event.y / v.height}"
                val old = view.lights.split(";").filter { it.isNotEmpty() }.takeLast(1)
                prefs.edit().putString("far$angle", (old + point).joinToString(";")).apply()
                farMode = false
                build()
            }
            farMode
        }
        view.setOnClickListener {
            angle = (angle + 1) % 4
            prefs.edit().putInt("angle", angle).apply()
            view.change(photo(angle), listOf("ÖN", "SAĞ", "ARKA", "SOL")[angle],
                prefs.getString("far$angle", "")!!)
        }
        movable(view, "car") {
            val items = arrayOf("Bu açı için fotoğraf seç", "Far noktası ekle (sonra fara dokun)", "Farları sil", "Hareket testi (10 sn)", "Yerleşimi sıfırla")
            AlertDialog.Builder(this).setTitle("Araç - ${view.title}").setItems(items) { _, i ->
                when (i) {
                    0 -> pick(10 + angle)
                    1 -> farMode = true
                    2 -> { prefs.edit().remove("far$angle").apply(); build() }
                    4 -> {
                        prefs.edit().remove("tiles").remove("cols").remove("midSwap").apply()
                        build()
                    }
                    else -> {
                        gps.onLocationChanged(Location("test").apply { speed = 50f / 3.6f })
                        handler.postDelayed({ gps.onLocationChanged(Location("test")) }, 10000)
                    }
                }
            }.show()
        }
        car = view
        return view
    }

    private fun pick(code: Int) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
        try { startActivityForResult(intent, code) } catch (e: Exception) {
            Toast.makeText(this, "Galeri açılamadı", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        val uri = data?.data ?: return
        if (result != RESULT_OK) return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) { }
        prefs.edit().putString(if (request >= 10) "car${request - 10}" else "logo", uri.toString()).apply()
    }

    private fun leftPanel(): View {
        val panel = column()
        panel.setPadding(px(14), px(14), px(14), px(14))
        panel.background = box(dark, dark, Color.parseColor(if (night) "#2A0408" else "#FFE3E6"))
        val head = row()
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(TextClock(this).apply {
            format12Hour = "HH:mm"
            format24Hour = "HH:mm"
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 100 * u)
            setTextColor(ink)
            includeFontPadding = false
            typeface = face
            if (night) setShadowLayer(px(24).toFloat() + 1, 0f, 0f, red)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(picture("logo", 2, "Logo", 20), LinearLayout.LayoutParams(px(112), px(112)))
        panel.addView(head)
        panel.addView(label("HOŞ GELDİN SÜLEYMAN BEY", 34).apply {
            gravity = Gravity.START
        })
        dateView = label("", 21).apply { gravity = Gravity.START }
        weatherView = label(weather, 21).apply { gravity = Gravity.START }
        panel.addView(dateView)
        panel.addView(weatherView)
        dateView?.text = SimpleDateFormat("d MMMM yyyy EEEE", Locale("tr", "TR")).format(Date())
        panel.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        panel.addView(brightness())

        val volume = row()
        volume.gravity = Gravity.CENTER_VERTICAL
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        bar.max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        bar.progress = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        bar.progressTintList = android.content.res.ColorStateList.valueOf(red)
        fun change(direction: Int) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
            bar.progress = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        }
        volume.addView(label("Ses", 20), cell(px(84), px(52)))
        volume.addView(button("−", 30, grey) { change(AudioManager.ADJUST_LOWER) }, cell(px(72), px(56)))
        volume.addView(bar, cell(0, -2, 1f))
        volume.addView(button("+", 30, grey) { change(AudioManager.ADJUST_RAISE) }, cell(px(72), px(56)))
        panel.addView(volume)
        val quick = row()
        val wifi = if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_WIFI
            else Settings.ACTION_WIFI_SETTINGS
        val items = listOf("Wi-Fi" to wifi,
            "Konum" to Settings.ACTION_LOCATION_SOURCE_SETTINGS,
            "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS)
        for ((name, action) in items)
            quick.addView(button(name, 20, grey) {
                try { startActivity(Intent(action)) } catch (e: Exception) {
                    open(Intent(if (name == "Wi-Fi") Settings.ACTION_WIFI_SETTINGS
                        else Settings.ACTION_SETTINGS))
                }
            }, cell(0, px(56), 1f))
        panel.addView(quick)

        return panel
    }

    private fun mediaCard(): View {
        val card = column()
        card.gravity = Gravity.CENTER
        card.background = box(dark)
        card.addView(View(this).apply { background = Icon(red, note) },
            LinearLayout.LayoutParams(px(64), px(64)))
        card.addView(label("Müzik kontrolü", 28).apply { setPadding(0, px(12), 0, px(12)) })
        val controls = row()
        controls.gravity = Gravity.CENTER
        val keys = listOf("‹‹" to KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            "▶ ❚❚" to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            "››" to KeyEvent.KEYCODE_MEDIA_NEXT)
        for ((name, code) in keys)
            controls.addView(button(name, 26, grey) { media(code) }, cell(px(110), px(64)))
        card.addView(controls)
        return card
    }

    // Basılı tutup sürükleme: başka kutuya bırakınca yer değişir, yerinde bırakınca menü açılır
    private fun movable(view: View, key: String, hold: () -> Unit) {
        view.setOnLongClickListener {
            it.startDragAndDrop(null, View.DragShadowBuilder(it), key, 0)
            it.alpha = 0.35f
            true
        }
        view.setOnDragListener { v, event ->
            val from = event.localState as? String ?: return@setOnDragListener false
            fun zoom(s: Float) { v.animate().scaleX(s).scaleY(s).setDuration(150).start() }
            when (event.action) {
                // uygulama kutuları yalnız kendi aralarında yer değiştirir
                DragEvent.ACTION_DRAG_STARTED -> !from.startsWith("t:") || key.startsWith("t:")
                DragEvent.ACTION_DRAG_ENTERED -> { if (from != key) zoom(0.94f); true }
                DragEvent.ACTION_DRAG_EXITED -> { zoom(1f); true }
                DragEvent.ACTION_DROP -> {
                    handler.post { if (from == key) hold() else move(from, key) }
                    true
                }
                DragEvent.ACTION_DRAG_ENDED -> { v.alpha = 1f; zoom(1f); true }
                else -> true
            }
        }
    }

    // Kayıtlı sıra bozuksa varsayılana döner
    private fun order(key: String, default: List<String>): List<String> {
        val saved = prefs.getString(key, null)?.split(",") ?: return default
        return if (saved.size == default.size && saved.toSet() == default.toSet()) saved else default
    }

    private fun swap(key: String, default: List<String>, a: String, b: String) {
        val list = order(key, default).toMutableList()
        Collections.swap(list, list.indexOf(a), list.indexOf(b))
        prefs.edit().putString(key, list.joinToString(",")).apply()
    }

    private fun move(from: String, to: String) {
        if (from.startsWith("t:")) swap("tiles", names, from.drop(2), to.drop(2)) else {
            fun side(k: String) = when (k) {
                "left" -> "left"
                "car", "media" -> "mid"
                else -> "grid"
            }
            if (side(from) != side(to)) swap("cols", columns, side(from), side(to))
            else if (side(from) == "mid")
                prefs.edit().putBoolean("midSwap", !prefs.getBoolean("midSwap", false)).apply()
        }
        build()
        val screen = findViewById<View>(android.R.id.content)
        screen.alpha = 0.3f
        screen.animate().alpha(1f).setDuration(300).start()
    }

    private fun build() {
        builtNight = night
        val root = row()
        root.setBackgroundColor(Color.parseColor(if (night) "#000000" else "#F2F2F5"))
        root.setPadding(px(8), px(8), px(8), px(8))
        val tiles = listOf(
            tile("Spotify", note) { launch("Spotify", app("com.spotify.music")) },
            tile("YouTube", { c, p ->
                c.drawRoundRect(3f, 5f, 21f, 19f, 2f, 2f, p)
                c.drawLine(10f, 9f, 15f, 12f, p); c.drawLine(15f, 12f, 10f, 15f, p)
                c.drawLine(10f, 15f, 10f, 9f, p)
            }) { launch("YouTube", app("com.google.android.youtube")) },
            tile("Navigasyon", { c, p ->
                c.drawPath(Path().apply {
                    moveTo(3f, 11f); lineTo(21f, 3f); lineTo(13f, 21f); lineTo(11f, 13f); close()
                }, p)
            }) { launch("Navigasyon", app("ru.yandex.yandexmaps", "ru.yandex.yandexnavi")) },
            tile("Kamera", { c, p ->
                c.drawRoundRect(3f, 7f, 21f, 20f, 2f, 2f, p); c.drawCircle(12f, 13f, 3.5f, p)
                c.drawLine(9f, 4f, 15f, 4f, p)
            }) { launch("Kamera", Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) },
            tile("CarPlay", { c, p ->
                c.drawRoundRect(3f, 11f, 21f, 18f, 2f, 2f, p)
                c.drawLine(5f, 11f, 7f, 6f, p); c.drawLine(7f, 6f, 17f, 6f, p)
                c.drawLine(17f, 6f, 19f, 11f, p)
            }) { launch("CarPlay", app("com.zjinnova.zlink")) },
            tile("Uygulamalar", { c, p ->
                for (x in listOf(4f, 14f)) for (y in listOf(4f, 14f)) c.drawRect(x, y, x + 6f, y + 6f, p)
            }) { appList { pkg -> packageManager.getLaunchIntentForPackage(pkg)?.let { open(it) } } })
        val grid = column()
        val sorted = order("tiles", names).map { tiles[names.indexOf(it)] }
        for (pair in sorted.chunked(2)) {
            val line = row()
            for (item in pair) line.addView(item, cell(0, -1, 1f, 8))
            grid.addView(line, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        val left = leftPanel()
        movable(left, "left") {}
        val middle = column()
        val carView = carPanel()
        val music = mediaCard()
        movable(music, "media") {}
        val cards = listOf(carView to 33f, music to 23f)
        for ((card, weight) in if (prefs.getBoolean("midSwap", false)) cards.reversed() else cards)
            middle.addView(card, cell(-1, 0, weight, 8))
        // her sütun kendi genişliğini yeni yerine de taşır
        for (name in order("cols", columns)) when (name) {
            "left" -> root.addView(left, cell(0, -1, 42f, 8))
            "mid" -> root.addView(middle, LinearLayout.LayoutParams(0, -1, 64f))
            else -> root.addView(grid, LinearLayout.LayoutParams(0, -1, 48f))
        }
        setContentView(root)
    }
}
