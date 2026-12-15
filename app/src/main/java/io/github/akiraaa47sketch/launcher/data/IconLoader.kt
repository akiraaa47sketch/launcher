package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Where the UI gets app icons from (a fake one is used by the screenshot tests). */
interface IconSource {
    fun cached(key: String, sizePx: Int): ImageBitmap?
    suspend fun load(key: String, sizePx: Int): ImageBitmap?
    /** The app's logo alone (no icon background), filling the whole box: for small badges. */
    suspend fun loadLogo(packageName: String, sizePx: Int): ImageBitmap?

    /** Makes these icons ahead of time (and sends them to the GPU), so they show at once. */
    suspend fun preload(keys: List<String>, sizePx: Int) {}
}

object EmptyIconSource : IconSource {
    override fun cached(key: String, sizePx: Int): ImageBitmap? = null
    override suspend fun load(key: String, sizePx: Int): ImageBitmap? = null
    override suspend fun preload(keys: List<String>, sizePx: Int) = withContext(Dispatchers.Default) {
        for (key in keys) {
            if (cached(key, sizePx) == null) load(key, sizePx)?.prepareToDraw()
            yield()
        }
    }

    override suspend fun loadLogo(packageName: String, sizePx: Int): ImageBitmap? = null
}

val LocalIconSource = staticCompositionLocalOf<IconSource> { EmptyIconSource }

class IconLoader(private val context: Context, private val apps: AppRepository) : IconSource {

    // room for the drawer and the home screen at once, within what the app may use
    private val cache = object : LruCache<String, ImageBitmap>(
        (Runtime.getRuntime().maxMemory() / 8).coerceIn(16L * 1024 * 1024, 48L * 1024 * 1024).toInt(),
    ) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    fun clear() = cache.evictAll()

    fun forget(packageName: String) {
        cache.snapshot().keys.filter { it.startsWith(packageName) || it.startsWith("pkg:$packageName@") }
            .forEach { cache.remove(it) }
    }

    override fun cached(key: String, sizePx: Int): ImageBitmap? = cache.get("$key@$sizePx")

    override suspend fun load(key: String, sizePx: Int): ImageBitmap? = withContext(Dispatchers.Default) {
        cached(key, sizePx)?.let { return@withContext it }
        val info = apps.activityInfo(key) ?: return@withContext null
        val density = context.resources.displayMetrics.densityDpi
        val drawable = runCatching {
            if (key.contains('#')) info.getBadgedIcon(density) else info.getIcon(density)
        }.getOrNull() ?: return@withContext null
        val bitmap = runCatching { IconRenderer.render(drawable, sizePx).asImageBitmap() }.getOrNull()
        if (bitmap != null) cache.put("$key@$sizePx", bitmap)
        bitmap
    }

    override suspend fun loadLogo(packageName: String, sizePx: Int): ImageBitmap? =
        withContext(Dispatchers.Default) {
            val cacheKey = "pkg:$packageName@$sizePx"
            cache.get(cacheKey)?.let { return@withContext it }
            val drawable = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
                ?: return@withContext null
            val bitmap = runCatching { IconRenderer.renderLogo(drawable, sizePx).asImageBitmap() }.getOrNull()
            if (bitmap != null) cache.put(cacheKey, bitmap)
            bitmap
        }
}

/**
 * Draws an app icon so it sits well inside a glass tile: adaptive icons with a
 * plain white background lose the background (the logo floats on the glass, like
 * Play Store, YouTube and Chrome in the reference); the others keep it, clipped to
 * a rounded square.
 */
object IconRenderer {

    fun render(drawable: Drawable, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (drawable is AdaptiveIconDrawable) {
            val background = drawable.background
            val foreground = drawable.foreground
            val layer = size * 1.5f // the 108dp layer around the 72dp visible icon
            val floating = foreground != null &&
                (background == null || isLightAndPlain(background)) &&
                !isMostlyDark(foreground)
            if (floating) {
                drawFitted(canvas, foreground!!, size)
            } else {
                val clip = Path().apply {
                    val r = size * 0.24f
                    addRoundRect(0f, 0f, size.toFloat(), size.toFloat(), r, r, Path.Direction.CW)
                }
                canvas.clipPath(clip)
                val o = ((size - layer) / 2f).toInt()
                val l = layer.toInt()
                background?.setBounds(o, o, o + l, o + l)
                background?.draw(canvas)
                foreground?.setBounds(o, o, o + l, o + l)
                foreground?.draw(canvas)
            }
        } else {
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
        }
        return bitmap
    }

    /** Just the logo of an icon, as large as the box. */
    fun renderLogo(drawable: Drawable, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val foreground = (drawable as? AdaptiveIconDrawable)?.foreground
        if (foreground != null) {
            // a little larger than the badge, so the logo's own outline is cut away
            drawFitted(canvas, foreground, size, fill = 1.08f)
        } else {
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
        }
        return bitmap
    }

    /**
     * Draws a logo without its background so that it fills [fill] of the icon
     * box, whatever margins the app gave it inside its 108dp layer.
     */
    private fun drawFitted(canvas: Canvas, foreground: Drawable, size: Int, fill: Float = LOGO_FILL) {
        val probe = 108
        val pixels = runCatching { sample(foreground, probe) }.getOrNull()
        var minX = probe; var minY = probe; var maxX = -1; var maxY = -1
        if (pixels != null) {
            for (y in 0 until probe) for (x in 0 until probe) {
                if (Color.alpha(pixels[y * probe + x]) > 24) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        val layer: Float
        val cx: Float
        val cy: Float
        if (maxX < minX) {
            layer = size * 1.5f * 1.22f
            cx = 0.5f
            cy = 0.5f
        } else {
            val extent = max(maxX - minX + 1, maxY - minY + 1) / probe.toFloat()
            layer = (size * fill / extent).coerceIn(size * 1.2f, size * 3f)
            cx = (minX + maxX + 1) / 2f / probe
            cy = (minY + maxY + 1) / 2f / probe
        }
        val left = size / 2f - cx * layer
        val top = size / 2f - cy * layer
        foreground.setBounds(left.roundToInt(), top.roundToInt(), (left + layer).roundToInt(), (top + layer).roundToInt())
        foreground.draw(canvas)
    }

    private const val LOGO_FILL = 0.86f

    private fun sample(drawable: Drawable, size: Int): IntArray {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        val pixels = IntArray(size * size)
        bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
        bitmap.recycle()
        return pixels
    }

    private fun luminance(c: Int): Float =
        (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f

    /** True for (near) white, uniform backgrounds. */
    private fun isLightAndPlain(drawable: Drawable): Boolean {
        val pixels = runCatching { sample(drawable, 24) }.getOrNull() ?: return false
        var sum = 0f
        var sumSq = 0f
        var n = 0
        for (c in pixels) {
            if (Color.alpha(c) < 200) continue
            val l = luminance(c)
            sum += l
            sumSq += l * l
            n++
        }
        if (n < pixels.size / 2) return false
        val mean = sum / n
        val std = sqrt((sumSq / n - mean * mean).coerceAtLeast(0f))
        return mean > 0.84f && std < 0.09f
    }

    /** True when the visible part of a layer is mostly dark (it needs its background). */
    private fun isMostlyDark(drawable: Drawable): Boolean {
        val pixels = runCatching { sample(drawable, 48) }.getOrNull() ?: return false
        var sum = 0f
        var weight = 0f
        for (c in pixels) {
            val a = Color.alpha(c) / 255f
            if (a < 0.3f) continue
            sum += luminance(c) * a
            weight += a
        }
        if (weight < 1f) return false
        return sum / weight < 0.24f
    }
}
