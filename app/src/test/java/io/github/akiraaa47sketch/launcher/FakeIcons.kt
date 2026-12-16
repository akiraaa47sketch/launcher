package io.github.akiraaa47sketch.launcher

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.PathParser
import io.github.akiraaa47sketch.launcher.data.IconRenderer
import io.github.akiraaa47sketch.launcher.data.IconTheme
import io.github.akiraaa47sketch.launcher.data.IconSource

/**
 * Hand-drawn stand-ins for the apps of the reference picture, so the screenshot
 * test shows the home screen with icons like the real ones a phone provides.
 * The logos are drawn in a 100 x 100 box standing for the visible part of an
 * adaptive icon, then rendered by the app's own [IconRenderer].
 */
object FakeIcons : IconSource {

    private val cache = HashMap<String, ImageBitmap>()

    override fun cached(key: String, sizePx: Int): ImageBitmap = icon(key.substringBefore('/'), sizePx)
    override suspend fun load(key: String, sizePx: Int): ImageBitmap = icon(key.substringBefore('/'), sizePx)
    override suspend fun loadLogo(packageName: String, sizePx: Int): ImageBitmap = logo(packageName, sizePx)

    /** Icons in one colour, as the launcher's "Ícones temáticos" draws them. */
    var theme: IconTheme = IconTheme()

    fun icon(pkg: String, size: Int): ImageBitmap = cache.getOrPut("$pkg@$size${theme.tag}") {
        val t = theme
        val themed = if (t.on) IconRenderer.renderThemed(adaptiveIcon(pkg), size, t.color, t.all) else null
        (themed ?: IconRenderer.render(adaptiveIcon(pkg), size)).asImageBitmap()
    }

    fun logo(pkg: String, size: Int): ImageBitmap = cache.getOrPut("logo:$pkg@$size") {
        IconRenderer.renderLogo(adaptiveIcon(pkg), size).asImageBitmap()
    }

    /** Like the icons apps ship: a 108-unit background layer and a foreground layer. */
    private fun adaptiveIcon(pkg: String): Drawable {
        val white = { c: Canvas -> c.drawColor(Color.WHITE) }
        val (background: (Canvas) -> Unit, foreground: (Canvas) -> Unit) = when (pkg) {
            "com.android.vending" -> white to ::playStore
            "com.google.android.youtube" -> white to ::youtube
            "com.spotify.music" -> fill(0xFF121212.toInt(), 0xFF121212.toInt()) to ::spotify
            "com.discord" -> fill(0xFF6370F4.toInt(), 0xFF4752C4.toInt()) to ::discord
            "com.android.camera" -> white to ::camera
            "com.android.gallery" -> white to ::gallery
            "com.android.settings" -> white to ::settings
            "com.whatsapp" -> fill(0xFF39D366.toInt(), 0xFF138A3A.toInt()) to ::whatsapp
            "com.android.dialer" -> fill(0xFF22A04B.toInt(), 0xFF0F6B2D.toInt()) to ::phone
            "com.google.android.apps.messaging" -> white to ::messages
            "com.android.chrome" -> white to ::chrome
            else -> {
                val hue = ((pkg.hashCode() and 0x7fffffff) % 360).toFloat()
                fill(
                    Color.HSVToColor(floatArrayOf(hue, 0.55f, 0.95f)),
                    Color.HSVToColor(floatArrayOf(hue, 0.75f, 0.65f)),
                ) to ::generic
            }
        }
        return AdaptiveIconDrawable(layer(background), layer { c ->
            // the icon designs below use a 100 x 100 box for the visible 72 units
            c.translate(18f, 18f)
            c.scale(0.72f, 0.72f)
            foreground(c)
        })
    }

    private const val LAYER_PX = 432

    private fun layer(draw: (Canvas) -> Unit): Drawable {
        val bitmap = Bitmap.createBitmap(LAYER_PX, LAYER_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(LAYER_PX / 108f, LAYER_PX / 108f)
        draw(canvas)
        return BitmapDrawable(Resources.getSystem(), bitmap)
    }

    private fun fill(top: Int, bottom: Int): (Canvas) -> Unit = { c ->
        c.drawRect(0f, 0f, 108f, 108f, Paint().apply { shader = linear(0f, 0f, 0f, 108f, top, bottom) })
    }

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun poly(vararg p: Float) = Path().apply {
        moveTo(p[0], p[1])
        var i = 2
        while (i < p.size) { lineTo(p[i], p[i + 1]); i += 2 }
        close()
    }

    private fun linear(x0: Float, y0: Float, x1: Float, y1: Float, c0: Int, c1: Int) =
        LinearGradient(x0, y0, x1, y1, c0, c1, Shader.TileMode.CLAMP)

    private fun playStore(c: Canvas) {
        val tl = floatArrayOf(24f, 10f); val bl = floatArrayOf(24f, 90f); val r = floatArrayOf(86f, 50f)
        val cx = 54f; val tip = 61f
        c.drawPath(poly(tl[0], tl[1], cx, 50f, bl[0], bl[1]), paint(Color.BLACK).apply {
            shader = linear(24f, 10f, 50f, 90f, 0xFF35B6FF.toInt(), 0xFF1A73E8.toInt())
        })
        c.drawPath(poly(tl[0], tl[1], 67f, 37f, tip, 50f, cx, 50f), paint(Color.BLACK).apply {
            shader = linear(24f, 10f, 66f, 44f, 0xFF00D26A.toInt(), 0xFF1EA362.toInt())
        })
        c.drawPath(poly(bl[0], bl[1], 67f, 63f, tip, 50f, cx, 50f), paint(Color.BLACK).apply {
            shader = linear(24f, 90f, 66f, 56f, 0xFFD93025.toInt(), 0xFFF04A3D.toInt())
        })
        c.drawPath(poly(67f, 37f, r[0], r[1], 67f, 63f, tip, 50f), paint(0xFFFBBC04.toInt()))
    }

    private fun youtube(c: Canvas) {
        val p = paint(Color.BLACK).apply { shader = linear(0f, 22f, 0f, 78f, 0xFFFF2D2D.toInt(), 0xFFCC0000.toInt()) }
        c.drawRoundRect(RectF(10f, 23f, 90f, 77f), 17f, 17f, p)
        c.drawPath(poly(42f, 37f, 42f, 63f, 64f, 50f), paint(Color.WHITE))
    }

    private fun spotify(c: Canvas) {
        c.drawCircle(50f, 50f, 34f, paint(0xFF1ED760.toInt()))
        val stroke = paint(0xFF0B0B0B.toInt()).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        fun arc(y: Float, w: Float, width: Float, sag: Float) {
            stroke.strokeWidth = width
            c.drawPath(Path().apply { moveTo(50f - w, y); quadTo(50f, y - sag, 50f + w, y + 3f) }, stroke)
        }
        arc(40f, 22f, 6.5f, 9f)
        arc(51f, 19f, 5.5f, 7f)
        arc(61f, 16f, 4.6f, 5f)
    }

    private fun discord(c: Canvas) {
        val body = Path().apply {
            moveTo(30f, 32f)
            cubicTo(38f, 27f, 44f, 27f, 46f, 30f)
            lineTo(54f, 30f)
            cubicTo(56f, 27f, 62f, 27f, 70f, 32f)
            cubicTo(78f, 44f, 80f, 56f, 78f, 68f)
            cubicTo(72f, 73f, 66f, 75f, 62f, 75f)
            lineTo(58f, 69f)
            cubicTo(53f, 70f, 47f, 70f, 42f, 69f)
            lineTo(38f, 75f)
            cubicTo(34f, 75f, 28f, 73f, 22f, 68f)
            cubicTo(20f, 56f, 22f, 44f, 30f, 32f)
            close()
        }
        c.drawPath(body, paint(Color.WHITE))
        val eye = paint(0xFF5865F2.toInt())
        c.drawOval(RectF(35f, 48f, 45f, 59f), eye)
        c.drawOval(RectF(55f, 48f, 65f, 59f), eye)
    }

    private fun camera(c: Canvas) {
        val body = paint(Color.BLACK).apply { shader = linear(0f, 22f, 0f, 82f, 0xFFE6DDF2.toInt(), 0xFFC4B6DA.toInt()) }
        c.drawRoundRect(RectF(36f, 21f, 64f, 36f), 5f, 5f, body)
        c.drawRoundRect(RectF(14f, 30f, 86f, 80f), 10f, 10f, body)
        val ring = paint(0xFF231A33.toInt()).apply { style = Paint.Style.STROKE; strokeWidth = 6f }
        c.drawCircle(50f, 55f, 16f, ring)
        c.drawCircle(50f, 55f, 4.5f, paint(0xFF231A33.toInt()))
        c.drawCircle(25f, 38f, 2.6f, paint(0xFFE5533D.toInt()))
        c.drawCircle(76f, 40f, 2.8f, paint(0xFFE59A3D.toInt()))
    }

    private fun gallery(c: Canvas) {
        val colors = intArrayOf(
            0xFFF6A53A.toInt(), 0xFFF8D43C.toInt(), 0xFFA9D74A.toInt(), 0xFF4DBE6A.toInt(),
            0xFF3E8FE0.toInt(), 0xFF5A62D8.toInt(), 0xFF9B4FD2.toInt(), 0xFFE84A5F.toInt(),
        )
        for (i in colors.indices) {
            c.save()
            c.rotate(i * 45f, 50f, 50f)
            c.drawRoundRect(RectF(39.5f, 9f, 60.5f, 50f), 10.5f, 10.5f, paint(colors[i]).apply { alpha = 225 })
            c.restore()
        }
    }

    private fun settings(c: Canvas) {
        val metal = paint(Color.BLACK).apply { shader = linear(0f, 12f, 0f, 88f, 0xFFD6CFE0.toInt(), 0xFFA69DB6.toInt()) }
        for (i in 0 until 16) {
            c.save()
            c.rotate(i * 22.5f, 50f, 50f)
            c.drawRoundRect(RectF(46f, 13f, 54f, 24f), 1.5f, 1.5f, metal)
            c.restore()
        }
        c.drawCircle(50f, 50f, 30f, metal)
        val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        c.drawCircle(50f, 50f, 22f, clear)
        val line = paint(Color.BLACK).apply {
            shader = linear(0f, 28f, 0f, 72f, 0xFFD6CFE0.toInt(), 0xFFA69DB6.toInt())
            style = Paint.Style.STROKE; strokeWidth = 4f
        }
        c.drawCircle(50f, 50f, 18f, line)
        line.strokeWidth = 5f
        line.strokeCap = Paint.Cap.ROUND
        for (a in listOf(-90f, 30f, 150f)) {
            c.save(); c.rotate(a + 90f, 50f, 50f); c.drawLine(50f, 50f, 50f, 33f, line); c.restore()
        }
        c.drawCircle(50f, 50f, 5f, metal)
    }

    private fun whatsapp(c: Canvas) {
        val white = paint(Color.WHITE).apply { style = Paint.Style.STROKE; strokeWidth = 5.5f }
        c.drawCircle(51f, 48f, 24f, white)
        c.drawPath(poly(30f, 62f, 24f, 78f, 40f, 72f), paint(Color.WHITE))
        callPath(c, 37f, 34f, 28f, paint(Color.WHITE))
    }

    private fun phone(c: Canvas) {
        callPath(c, 20f, 20f, 60f, paint(0xFFF2F2F2.toInt()))
    }

    private fun callPath(c: Canvas, x: Float, y: Float, size: Float, p: Paint) {
        val path = PathParser.createPathFromPathData(
            "M20.01,15.38c-1.23,0 -2.42,-0.2 -3.53,-0.56 -0.35,-0.12 -0.74,-0.03 -1.01,0.24l-1.57,1.97" +
                "c-2.83,-1.35 -5.48,-3.9 -6.89,-6.83l1.95,-1.66c0.27,-0.28 0.35,-0.67 0.24,-1.02 " +
                "-0.37,-1.11 -0.56,-2.3 -0.56,-3.53 0,-0.54 -0.45,-0.99 -0.99,-0.99H4.19C3.65,3 3,3.24 3,3.99 " +
                "3,13.28 10.73,21 20.01,21c0.71,0 0.99,-0.63 0.99,-1.18v-3.45c0,-0.54 -0.45,-0.99 -0.99,-0.99z",
        )
        c.save()
        c.translate(x, y)
        c.scale(size / 24f, size / 24f)
        c.drawPath(path, p)
        c.restore()
    }

    private fun messages(c: Canvas) {
        c.drawRoundRect(RectF(12f, 18f, 80f, 60f), 21f, 21f, paint(0xFF6DB4FF.toInt()))
        val front = paint(Color.BLACK).apply { shader = linear(0f, 30f, 0f, 80f, 0xFF2B7FF0.toInt(), 0xFF1559D6.toInt()) }
        c.drawRoundRect(RectF(22f, 32f, 90f, 74f), 21f, 21f, front)
        c.drawPath(poly(58f, 70f, 60f, 90f, 74f, 70f), front)
    }

    private fun chrome(c: Canvas) {
        val oval = RectF(12f, 12f, 88f, 88f)
        c.drawArc(oval, -150f, 120f, true, paint(0xFFDB4437.toInt()))
        c.drawArc(oval, -30f, 120f, true, paint(0xFFF4B400.toInt()))
        c.drawArc(oval, 90f, 120f, true, paint(0xFF0F9D58.toInt()))
        c.drawCircle(50f, 50f, 18f, paint(Color.WHITE))
        c.drawCircle(50f, 50f, 14f, paint(Color.BLACK).apply {
            shader = RadialGradient(46f, 46f, 16f, 0xFF4A8AF4.toInt(), 0xFF1A55C8.toInt(), Shader.TileMode.CLAMP)
        })
    }

    private fun generic(c: Canvas) {
        c.drawCircle(50f, 50f, 18f, paint(Color.WHITE).apply { alpha = 220 })
    }

    /** A stand-in for the album cover in the reference (dark, black & white, band name on top). */
    fun albumArt(size: Int = 220): ImageBitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        c.scale(size / 100f, size / 100f)
        c.drawColor(0xFF050505.toInt())
        c.drawOval(RectF(33f, 30f, 67f, 78f), paint(Color.BLACK).apply {
            shader = RadialGradient(46f, 44f, 30f, 0xFFD8D8D8.toInt(), 0xFF3A3A3A.toInt(), Shader.TileMode.CLAMP)
        })
        c.drawRect(24f, 76f, 76f, 100f, paint(Color.BLACK).apply {
            shader = linear(0f, 76f, 0f, 100f, 0xFF9A9A9A.toInt(), 0xFF2A2A2A.toInt())
        })
        val eye = paint(0xFF151515.toInt())
        c.drawOval(RectF(39f, 44f, 47f, 50f), eye)
        c.drawOval(RectF(53f, 44f, 61f, 50f), eye)
        val text = paint(0xFFEDEDED.toInt()).apply {
            textSize = 17f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        c.drawText("deftones", 4f, 25f, text)
        return bitmap.asImageBitmap()
    }
}
