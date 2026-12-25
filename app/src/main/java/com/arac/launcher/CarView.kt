package com.arac.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.DecelerateInterpolator

class CarView(context: Context) : View(context) {
    var photo: Bitmap? = null
    var speed = 0
    var rear: Bitmap? = null
    private var travel = 0f
    private var last = 0L
    var night = false
    var title = ""
    var lights = ""
    var face: Typeface = Typeface.DEFAULT_BOLD
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var oldPhoto: Bitmap? = null
    private var fade = 1f
    private var animator: ValueAnimator? = null

    // Yeni açıya yumuşak geçiş: eskisi solarken yenisi hafifçe büyüyerek gelir
    fun change(next: Bitmap?, newTitle: String, newLights: String) {
        animator?.cancel()
        oldPhoto = photo
        photo = next
        title = newTitle
        lights = newLights
        fade = 0f
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 600
            interpolator = DecelerateInterpolator()
            addUpdateListener { fade = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun drawPhoto(canvas: Canvas, image: Bitmap, alpha: Float, zoom: Float, shift: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        val scale = minOf(w * 0.92f / image.width, h * 0.78f / image.height) * zoom
        val left = (w - image.width * scale) / 2 + shift
        val top = (h - image.height * scale) / 2 + h * 0.04f
        paint.alpha = (alpha * 255).toInt()
        paint.isFilterBitmap = true
        canvas.drawBitmap(image, null, RectF(left, top, left + image.width * scale,
            top + image.height * scale), paint)
        paint.alpha = 255
    }

    // Arkadan takip kamerası: perspektifli yol
    private fun drawDrive(canvas: Canvas, w: Float, h: Float) {
        val now = System.currentTimeMillis()
        val dt = if (last == 0L) 0f else minOf(now - last, 100L) / 1000f
        last = now
        travel = (travel + dt * speed / 3.6f) % 1200f
        val hy = h * 0.34f
        val mid = w / 2
        fun y(d: Float) = hy + (h - hy) * 6f / d
        fun x(side: Float, d: Float) = mid + side * w * 0.6f * 6f / d
        fun quad(a: Float, b: Float, left: Float, right: Float, color: Int) {
            val path = Path().apply {
                moveTo(x(left, a), y(a)); lineTo(x(right, a), y(a))
                lineTo(x(right, b), y(b)); lineTo(x(left, b), y(b)); close()
            }
            paint.color = color
            canvas.drawPath(path, paint)
        }
        fun fill(top: Float, bottom: Float, from: String, to: String) {
            paint.shader = LinearGradient(0f, top, 0f, bottom, Color.parseColor(from),
                Color.parseColor(to), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, top, w, bottom, paint)
            paint.shader = null
        }
        paint.style = Paint.Style.FILL
        fill(0f, hy, if (night) "#03050C" else "#5B93D6", if (night) "#1B1F33" else "#DCEBF8")
        fill(hy, h, if (night) "#07090A" else "#8E9A6C", if (night) "#101410" else "#56683A")
        if (!night) {
            paint.color = Color.argb(220, 255, 255, 255)
            for ((cx, cy) in listOf(0.16f to 0.1f, 0.52f to 0.07f)) {
                canvas.drawOval(RectF(w * cx - w * 0.08f, h * cy, w * cx + w * 0.08f, h * (cy + 0.07f)), paint)
                canvas.drawOval(RectF(w * cx - w * 0.04f, h * (cy - 0.03f), w * cx + w * 0.05f, h * (cy + 0.06f)), paint)
            }
        }
        fun mountains(color: String, vararg peaks: Float) {
            val path = Path()
            path.moveTo(0f, hy)
            for (i in peaks.indices) path.lineTo(w * i / (peaks.size - 1), hy - h * peaks[i])
            path.lineTo(w, hy)
            path.close()
            paint.color = Color.parseColor(color)
            canvas.drawPath(path, paint)
        }
        mountains(if (night) "#141829" else "#8FA6BF",
            0.1f, 0.22f, 0.12f, 0.17f, 0.06f, 0.11f, 0.2f, 0.13f, 0.18f)
        mountains(if (night) "#0B0F14" else "#5E7A55",
            0.07f, 0.04f, 0.11f, 0.05f, 0.02f, 0.03f, 0.09f, 0.05f, 0.1f)
        quad(6f, 300f, -1f, 1f, Color.parseColor(if (night) "#17181C" else "#4A4C52"))
        val line = if (night) Color.parseColor("#B9BBC2") else Color.WHITE
        quad(6f, 300f, -0.96f, -0.93f, line)
        quad(6f, 300f, 0.93f, 0.96f, line)
        // kesik şerit çizgileri ve yol kenarı direkleri
        for (i in 15 downTo 0) {
            val d = 6f + i * 8f - travel % 8f
            if (d > 4f) {
                val a = maxOf(d, 6f)
                for (side in listOf(-0.33f, 0.33f)) quad(a, d + 3.5f, side - 0.012f, side + 0.012f, line)
            }
            val p = 6f + i * 12f - travel % 12f
            if (night && p > 5f) for (side in listOf(-1.25f, 1.25f)) {
                paint.color = Color.parseColor(if (night) "#3A3D45" else "#6E7178")
                paint.strokeWidth = w * 0.06f / p
                canvas.drawLine(x(side, p), y(p), x(side, p), y(p) - h * 3.6f / p, paint)
                if (night) {
                    paint.color = Color.parseColor("#FFD27A")
                    canvas.drawCircle(x(side, p), y(p) - h * 3.6f / p, w * 0.07f / p, paint)
                }
            }
        }
        if (!night) {
            val first = (travel / 5f).toInt()
            for (i in 30 downTo 0) {
                val d = 6f + i * 5f - travel % 5f
                for (side in listOf(-1, 1)) {
                    val k = first + i
                    val kind = Math.floorMod(k * 7 + side, 4)
                    val away = 1.35f + Math.floorMod(k * 13 + side * 5, 9) * 0.1f
                    scenery(canvas, x(side * away, d), y(d), h * 3f / d, kind)
                }
            }
        }
        if (night) {
            paint.shader = RadialGradient(mid, h * 0.55f, w * 0.34f,
                Color.argb(120, 255, 244, 200), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawCircle(mid, h * 0.55f, w * 0.34f, paint)
            paint.shader = null
        }
        val image = rear ?: return
        val scale = minOf(w * 0.4f / image.width, h * 0.62f / image.height)
        val cw = image.width * scale
        val ch = image.height * scale
        val sway = Math.sin(now / 900.0).toFloat() * w * 0.004f
        val shake = Math.sin(now / 55.0).toFloat() * h * 0.0025f
        val left = mid - cw / 2 + sway
        val bottom = h * 0.95f
        paint.shader = RadialGradient(mid + sway, bottom, cw * 0.65f,
            Color.argb(190, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.save()
        canvas.scale(1f, 0.2f, mid + sway, bottom)
        canvas.drawCircle(mid + sway, bottom, cw * 0.65f, paint)
        canvas.restore()
        paint.shader = null
        paint.color = Color.BLACK
        paint.isFilterBitmap = true
        canvas.drawBitmap(image, null, RectF(left, bottom - ch + shake, left + cw, bottom + shake), paint)
        if (night) for (side in listOf(0.05f, 0.95f)) {
            val tx = left + cw * side
            val ty = bottom - ch * 0.4f + shake
            paint.shader = RadialGradient(tx, ty, cw * 0.14f,
                Color.argb(220, 255, 30, 30), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawCircle(tx, ty, cw * 0.14f, paint)
            paint.shader = null
        }
    }

    // u: nesnenin boy birimi (uzaklaştıkça küçülür)
    private fun scenery(c: Canvas, x: Float, y: Float, u: Float, kind: Int) {
        fun circle(dx: Float, dy: Float, r: Float, color: String) {
            paint.color = Color.parseColor(color)
            c.drawCircle(x + dx * u, y - dy * u, r * u, paint)
        }
        fun shape(color: String, vararg p: Float) {
            val path = Path()
            path.moveTo(x + p[0] * u, y - p[1] * u)
            for (i in 2 until p.size step 2) path.lineTo(x + p[i] * u, y - p[i + 1] * u)
            path.close()
            paint.color = Color.parseColor(color)
            c.drawPath(path, paint)
        }
        when (kind) {
            0 -> { // yapraklı ağaç
                shape("#6B4A2F", -0.07f, 0f, 0.07f, 0f, 0.05f, 0.6f, -0.05f, 0.6f)
                circle(-0.22f, 0.7f, 0.28f, "#2F5E2A")
                circle(0.22f, 0.72f, 0.28f, "#376C30")
                circle(0f, 0.95f, 0.34f, "#478039")
            }
            1 -> { // çam
                shape("#5A3E28", -0.05f, 0f, 0.05f, 0f, 0.05f, 0.25f, -0.05f, 0.25f)
                shape("#24502C", -0.36f, 0.2f, 0.36f, 0.2f, 0f, 0.95f)
                shape("#2D6336", -0.27f, 0.6f, 0.27f, 0.6f, 0f, 1.3f)
            }
            2 -> { // çalı
                circle(-0.15f, 0.08f, 0.14f, "#4F7A36")
                circle(0.1f, 0.12f, 0.19f, "#5C8A3E")
            }
            else -> { // kaya
                shape("#85837C", -0.3f, 0f, -0.18f, 0.22f, 0.07f, 0.28f, 0.3f, 0f)
                shape("#A3A098", -0.18f, 0.22f, 0.07f, 0.28f, 0.02f, 0.08f)
            }
        }
    }

    private fun drawSpeed(canvas: Canvas, w: Float, h: Float) {
        paint.color = if (night) Color.WHITE else Color.parseColor("#121214")
        paint.typeface = face
        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = h * 0.15f
        canvas.drawText("$speed km/h", w * 0.95f, h * 0.18f, paint)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (speed > 3 && rear != null) {
            drawDrive(canvas, w, h)
            drawSpeed(canvas, w, h)
            postInvalidateOnAnimation()
            return
        }
        last = 0L
        paint.shader = null
        canvas.save()
        
        if (fade < 1f) oldPhoto?.let {
            drawPhoto(canvas, it, 1f - fade, 1f + 0.04f * fade, -w * 0.06f * fade)
        }
        photo?.let { drawPhoto(canvas, it, fade, 0.94f + 0.06f * fade, w * 0.06f * (1f - fade)) }
        // gece farlar
        if (night) for (point in lights.split(";")) {
            val xy = point.split(",").mapNotNull { it.toFloatOrNull() }
            if (xy.size != 2) continue
            val x = xy[0] * w
            val y = xy[1] * h
            paint.shader = RadialGradient(x, y, h * 0.2f,
                intArrayOf(Color.WHITE, Color.argb(150, 255, 240, 170), Color.TRANSPARENT),
                floatArrayOf(0f, 0.25f, 1f), Shader.TileMode.CLAMP)
            paint.alpha = (fade * fade * 255).toInt()
            canvas.drawCircle(x, y, h * 0.2f, paint)
            paint.alpha = 255
            paint.shader = null
        }
        canvas.restore()
        paint.color = if (night) Color.WHITE else Color.parseColor("#121214")
        paint.textSize = h * 0.1f
        paint.typeface = face
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(title, w * 0.05f, h * 0.18f, paint)
        if (photo == null) {
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("Fotoğraf eklemek için basılı tut", w / 2, h * 0.55f, paint)
        }
        drawSpeed(canvas, w, h)
    }
}
