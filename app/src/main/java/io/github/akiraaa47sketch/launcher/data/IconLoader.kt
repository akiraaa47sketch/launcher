package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlin.math.abs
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
    override suspend fun loadLogo(packageName: String, sizePx: Int): ImageBitmap? = null
}

/**
 * How the icons are drawn: as they are, or [on] in one [color] (ARGB) like
 * Android's themed icons. Apps without a themed icon of their own get one made
 * from their icon when [all] is on, else keep theirs.
 */
@Immutable
data class IconTheme(
    val on: Boolean = false,
    val all: Boolean = true,
    val color: Int = 0,
    /**
     * How round the icons that fill their square are (radius / side), the same as the
     * glass tiles they sit in, so that they fit their shape.
     */
    val corner: Float = IconRenderer.DEFAULT_CORNER,
) {
    /** Told apart in the cache: icons of another theme are other pictures. */
    val tag: String get() = buildString {
        if (on) append("#t${if (all) 1 else 0}${Integer.toHexString(color)}")
        if (corner != IconRenderer.DEFAULT_CORNER) append("#c${(corner * 100).roundToInt()}")
    }

    companion object {
        /** The corner of the icons in tiles of [tileCorner] (radius / side), in steps (the cache isn't let go at every move). */
        fun cornerFor(tileCorner: Float): Float = ((tileCorner.coerceIn(0.04f, 0.5f) * 25f).roundToInt() / 25f)
    }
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

    /** Themed icons or not (the icons of the other look are let go). */
    @Volatile
    var theme: IconTheme = IconTheme()
        set(value) {
            if (field == value) return
            field = value
            cache.evictAll()
        }

    fun forget(packageName: String) {
        cache.snapshot().keys.filter { it.startsWith(packageName) || it.startsWith("pkg:$packageName@") }
            .forEach { cache.remove(it) }
    }

    override fun cached(key: String, sizePx: Int): ImageBitmap? = cache.get("$key@$sizePx${theme.tag}")

    override suspend fun load(key: String, sizePx: Int): ImageBitmap? = withContext(Dispatchers.Default) {
        val theme = theme
        val cacheKey = "$key@$sizePx${theme.tag}"
        cache.get(cacheKey)?.let { return@withContext it }
        val info = apps.activityInfo(key) ?: return@withContext null
        val density = context.resources.displayMetrics.densityDpi
        val drawable = runCatching {
            if (key.contains('#')) info.getBadgedIcon(density) else info.getIcon(density)
        }.getOrNull() ?: return@withContext null
        val bitmap = runCatching {
            val themed = if (theme.on) IconRenderer.renderThemed(drawable, sizePx, theme.color, theme.all) else null
            (themed ?: IconRenderer.render(drawable, sizePx, theme.corner)).asImageBitmap()
        }.getOrNull()
        if (bitmap != null) cache.put(cacheKey, bitmap)
        bitmap
    }

    override suspend fun preload(keys: List<String>, sizePx: Int) = withContext(Dispatchers.Default) {
        for (key in keys) {
            if (cached(key, sizePx) == null) load(key, sizePx)?.prepareToDraw()
            yield()
        }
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
 * Play Store, YouTube and Chrome in the reference); the others keep it, a little
 * smaller and cut to the shape of the tile (the same roundness), so that they stay
 * inside it.
 */
object IconRenderer {

    /** The roundness of a full icon (radius / side) when nothing else is asked. */
    const val DEFAULT_CORNER = 0.24f

    /** How much of the icon box an icon with its own background takes (the logos alone take [LOGO_FILL]). */
    private const val SHAPED_FILL = 0.9f

    /**
     * @param corner the roundness (radius / side) of the tile the icon sits in: an
     *   icon that fills its square is cut to the same shape, so it fits inside the tile.
     */
    fun render(drawable: Drawable, size: Int, corner: Float = DEFAULT_CORNER): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // the square of an icon with a background, a little inside the box, with the tile's corners
        val box = size * SHAPED_FILL
        val inset = (size - box) / 2f
        val clip = Path().apply {
            val r = box * corner.coerceIn(0f, 0.5f)
            addRoundRect(inset, inset, size - inset, size - inset, r, r, Path.Direction.CW)
        }
        if (drawable is AdaptiveIconDrawable) {
            val background = drawable.background
            val foreground = drawable.foreground
            val floating = foreground != null &&
                (background == null || isLightAndPlain(background)) &&
                !isMostlyDark(foreground)
            if (floating) {
                drawFitted(canvas, foreground!!, size)
            } else {
                canvas.clipPath(clip)
                val layer = box * 1.5f // the 108dp layer around the 72dp visible icon
                val o = ((size - layer) / 2f).roundToInt()
                val l = layer.roundToInt()
                background?.setBounds(o, o, o + l, o + l)
                background?.draw(canvas)
                foreground?.setBounds(o, o, o + l, o + l)
                foreground?.draw(canvas)
            }
        } else {
            // an old icon: its own shape, kept inside the tile's
            canvas.clipPath(clip)
            val i = inset.roundToInt()
            drawable.setBounds(i, i, size - i, size - i)
            drawable.draw(canvas)
        }
        return bitmap
    }

    /**
     * The icon in one [color], like Android's themed icons: the app's own one-colour
     * icon (Android 13 on) or, with [all], one made from its icon: what stands out
     * from the icon's background keeps, the background goes. Null when the app has
     * no one-colour icon and [all] is off.
     */
    fun renderThemed(drawable: Drawable, size: Int, color: Int, all: Boolean): Bitmap? {
        val adaptive = drawable as? AdaptiveIconDrawable
        val mono = if (Build.VERSION.SDK_INT >= 33) adaptive?.monochrome else null
        if (mono != null) {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val glyph = mono.mutate()
            glyph.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
            drawFitted(Canvas(bitmap), glyph, size, fill = GLYPH_FILL)
            return bitmap
        }
        if (!all) return null
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val foreground = adaptive?.foreground
        val backLuma: Float?
        if (foreground != null) {
            drawFitted(canvas, foreground, size, fill = GLYPH_FILL)
            backLuma = adaptive.background?.let(::plainLuma)
        } else {
            val inset = (size * (1f - LEGACY_FILL) / 2f).roundToInt()
            drawable.setBounds(inset, inset, size - inset, size - inset)
            drawable.draw(canvas)
            backLuma = edgeLuma(bitmap, inset)
        }
        val pixels = IntArray(size * size)
        bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
        val rgb = color and 0xFFFFFF
        val colorAlpha = Color.alpha(color) / 255f
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a == 0) continue
            // how much it stands out from the background (all of it, without one)
            val strength = if (backLuma == null) 1f
            else ((abs(luminance(c) - backLuma) - 0.06f) * 2.6f).coerceIn(0f, 1f)
            val alpha = (a * strength * colorAlpha).roundToInt()
            pixels[i] = (alpha shl 24) or rgb
        }
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        return bitmap
    }

    /** The mean brightness of a layer that covers it all (null if it is see-through). */
    private fun plainLuma(drawable: Drawable): Float? {
        val pixels = runCatching { sample(drawable, 24) }.getOrNull() ?: return null
        var sum = 0f
        var n = 0
        for (c in pixels) {
            if (Color.alpha(c) < 200) continue
            sum += luminance(c)
            n++
        }
        return if (n < pixels.size / 2) null else sum / n
    }

    /** The brightness of the edge of an icon drawn [inset] px inside the bitmap (null if its edge is see-through). */
    private fun edgeLuma(bitmap: Bitmap, inset: Int): Float? {
        val size = bitmap.width
        val a = (inset + 2).coerceAtMost(size - 1)
        val b = (size - inset - 3).coerceAtLeast(0)
        if (b <= a) return null
        var sum = 0f
        var n = 0
        var total = 0
        for (i in a..b step 2) {
            for (c in intArrayOf(bitmap.getPixel(i, a), bitmap.getPixel(i, b), bitmap.getPixel(a, i), bitmap.getPixel(b, i))) {
                total++
                if (Color.alpha(c) < 200) continue
                sum += luminance(c)
                n++
            }
        }
        return if (n < total / 2) null else sum / n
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

    /** How much of the icon box a one-colour logo takes. */
    private const val GLYPH_FILL = 0.62f

    /** How much of the icon box an old icon (not adaptive) takes before it is made one-colour. */
    private const val LEGACY_FILL = 0.8f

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
