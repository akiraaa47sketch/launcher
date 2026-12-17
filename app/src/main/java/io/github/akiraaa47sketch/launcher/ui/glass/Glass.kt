package io.github.akiraaa47sketch.launcher.ui.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import io.github.akiraaa47sketch.launcher.util.Blur
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The user's settings for the glass. Every slider goes from 0 to 1 and 0.5 is
 * the original look.
 */
@Immutable
data class GlassSettings(
    /** How blurred the wallpaper is behind the glass. */
    val blur: Float = 0.5f,
    /** How much colour the glass adds (its tint). */
    val opacity: Float = 0.5f,
    /** How bright the edges, the glow inside them and the reflections are. */
    val edges: Float = 0.5f,
    /** How deep the glow inside the edges goes (how thick the glass looks). */
    val thickness: Float = 0.5f,
    /** How round the corners are. */
    val corners: Float = 0.5f,
    /** Light bleeding around the edges, the texts and the icons (0 = off). */
    val bloom: Float = 0f,
    /** Darkens the wallpaper (0 = as it is). */
    val dim: Float = 0f,
    /**
     * The glass itself: off, the cards, tiles and panels are plain solid surfaces
     * (no blurred wallpaper, no lit edges, no bloom).
     */
    val enabled: Boolean = true,
) {
    val cornerScale: Float get() = 0.25f + 1.5f * corners
}

/** How a piece of glass looks, before the user's settings and the colour theme are applied. */
@Immutable
data class GlassStyle(
    /** Colour laid over the blurred wallpaper. */
    val tint: Color,
    /** Strength of the lavender sheen from the top-left. */
    val sheen: Float,
    /** Strength of the fixed highlight on the rim (white top-left, violet bottom-right). */
    val rim: Float,
    /** Strength of the rim lit by the wallpaper behind it (bright where the wallpaper is). */
    val litRim: Float,
    /** Width of the soft glow inside the rim (the "thickness" of the glass). */
    val bevel: Dp,
    /** Strength of that glow, which also follows the wallpaper behind it. */
    val bevelAlpha: Float,
    val elevation: Dp,
    val rimWidth: Dp = 1.dp,
    /** Lavender light falling on the top part of the glass, and how far down it reaches. */
    val topLight: Float = sheen * 0.9f,
    val topReach: Float = 0.3f,
    /** The surface it becomes with the glass turned off. */
    val solid: Color = Color(0xFF261D3D).copy(alpha = 0.94f),
    /**
     * Frosted glass (0 = clear): a much blurrier wallpaper behind, a milky haze and a
     * fine grain, like etched glass. For the panels of settings.
     */
    val frost: Float = 0f,
) {
    companion object {
        val Card = GlassStyle(
            tint = Color(0xFF3A2C5C).copy(alpha = 0.22f),
            sheen = 0.035f, rim = 0.42f, litRim = 1f, bevel = 15.dp, bevelAlpha = 0.62f, elevation = 10.dp,
            rimWidth = 1.2.dp,
        )
        val Pill = Card.copy(bevel = 11.dp)
        val Tile = GlassStyle(
            tint = Color(0xFF4A3A72).copy(alpha = 0.32f),
            sheen = 0.05f, rim = 0.55f, litRim = 1f, bevel = 8.dp, bevelAlpha = 0.72f, elevation = 8.dp,
            rimWidth = 1.2.dp, topLight = 0.26f, topReach = 0.62f,
            solid = Color(0xFF30264B).copy(alpha = 0.96f),
        )
        val Dock = Card.copy(tint = Color(0xFF3E2C6A).copy(alpha = 0.32f), bevel = 15.dp, solid = Color(0xFF221A37).copy(alpha = 0.92f))
        /** The panels (settings, menus): frosted glass, the wallpaper behind it a soft blur of colour. */
        val Sheet = GlassStyle(
            tint = Color(0xFF120A1F).copy(alpha = 0.6f),
            sheen = 0.05f, rim = 0.6f, litRim = 0.7f, bevel = 18.dp, bevelAlpha = 0.35f, elevation = 0.dp,
            solid = Color(0xFF17111F).copy(alpha = 0.98f), frost = 1f,
        )
        val Drawer = GlassStyle(
            tint = Color(0xFF0B0614).copy(alpha = 0.58f),
            sheen = 0.03f, rim = 0.5f, litRim = 0.6f, bevel = 22.dp, bevelAlpha = 0.3f, elevation = 0.dp,
            solid = Color(0xFF110C1A).copy(alpha = 0.97f),
        )
    }
}

/** Rounded corners of a piece of glass (scaled by the "corners" setting), or a pill. */
@Immutable
data class GlassShape(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomEnd: Dp,
    val bottomStart: Dp,
    val pill: Boolean = false,
) {
    constructor(all: Dp) : this(all, all, all, all)

    /** Radii in px: top-left, top-right, bottom-right, bottom-left. */
    fun radii(size: Size, density: Float, scale: Float): FloatArray {
        val limit = min(size.width, size.height) / 2f
        if (pill) return FloatArray(4) { limit * min(1f, scale) }
        return listOf(topStart, topEnd, bottomEnd, bottomStart)
            .map { (it.value * density * scale).coerceIn(0f, limit) }.toFloatArray()
    }

    fun composeShape(scale: Float): Shape =
        if (pill) {
            RoundedCornerShape(percent = (50f * min(1f, scale)).roundToInt())
        } else {
            RoundedCornerShape(topStart * scale, topEnd * scale, bottomEnd * scale, bottomStart * scale)
        }

    companion object {
        val Pill = GlassShape(0.dp, 0.dp, 0.dp, 0.dp, pill = true)
    }
}

/** A [GlassStyle] with the settings and the theme applied. */
internal class ResolvedGlass(style: GlassStyle, settings: GlassSettings, theme: ThemeColors, body: Float = 0.5f) {
    private val light = 2f * settings.edges
    private val color = 2f * settings.opacity
    private val depth = 0.25f + 1.5f * settings.thickness

    /**
     * How much of the body of the glass is drawn (0..1): below the middle of the
     * [GlassEngine.body] the blurred wallpaper, the tint and the light fade away and
     * only the edges stay (clear glass over the sharp wallpaper).
     */
    val fill: Float = (body * 2f).coerceIn(0f, 1f)

    /** Above the middle of the [GlassEngine.body] the tint thickens toward a solid surface. */
    private val thick = (body * 2f - 1f).coerceIn(0f, 1f)

    val tint: Int = run {
        val base = (style.tint.alpha * color).coerceIn(0f, 0.92f)
        val alpha = base + (0.9f - base).coerceAtLeast(0f) * thick
        theme(style.tint).copy(alpha = alpha).toArgb()
    }
    val sheenColor: Color = theme.sheen
    val sheen: Float = (style.sheen * light).coerceIn(0f, 1f)
    val topColor: Color = theme.topLight
    val topLight: Float = (style.topLight * light).coerceIn(0f, 1f)
    val topReach: Float = style.topReach
    val rim: Float = style.rim * light
    val litRim: Float = (style.litRim * light).coerceIn(0f, 1f)
    val bevel: Dp = style.bevel * depth
    val bevelAlpha: Float = (style.bevelAlpha * light).coerceIn(0f, 0.95f)
    val rimWidth: Dp = style.rimWidth
    val elevation: Dp = style.elevation
    val rimColors: IntArray
    val bloom: Float = if (settings.enabled) settings.bloom else 0f

    /** Glass, or a plain surface ([solid]) when the user turned the glass off. */
    val enabled: Boolean = settings.enabled
    val solid: Int = theme(style.solid).let { it.copy(alpha = it.alpha * fill) }.toArgb()
    val solidRim: Int = theme.rimWhite.copy(alpha = 0.13f).toArgb()
    val frost: Float = style.frost

    init {
        fun c(base: Color, a: Float) = base.copy(alpha = (a * rim).coerceIn(0f, 1f)).toArgb()
        val v = theme.rimViolet
        val l = theme.rimLavender
        val w = theme.rimWhite
        rimColors = intArrayOf(
            c(v, 0.55f), c(v, 0.70f), c(l, 0.55f), c(l, 0.80f), c(w, 0.90f),
            c(w, 0.75f), c(l, 0.30f), c(v, 0.30f), c(v, 0.55f),
        )
    }

    companion object {
        val Stops = floatArrayOf(0f, 0.125f, 0.25f, 0.375f, 0.5f, 0.625f, 0.75f, 0.875f, 1f)
    }
}

/**
 * Everything the glass needs to draw itself: the blurred wallpaper (and two
 * brightened copies that light the edges), the settings and the colours.
 * A new engine is made whenever one of them changes.
 */
@Stable
class GlassEngine(
    internal val backdrop: Bitmap?,
    internal val glowLit: Bitmap?,
    internal val rimLit: Bitmap?,
    val rootSize: IntSize,
    val settings: GlassSettings,
    val theme: ThemeColors,
    private val density: Float,
    /** A much blurrier copy of [backdrop], smaller, for frosted glass. */
    internal val frosted: Bitmap? = null,
    /**
     * How solid the glass of one part of the launcher is (0..1, see [GlassBody]):
     * 0 clear (only the edges), 0.5 the original look, 1 almost solid.
     */
    val body: Float = 0.5f,
) {
    val cornerScale: Float get() = settings.cornerScale

    private val resolved = HashMap<GlassStyle, ResolvedGlass>()

    internal fun resolve(style: GlassStyle): ResolvedGlass =
        resolved.getOrPut(style) { ResolvedGlass(style, settings, theme, body) }

    /** The same glass, with the [body] of another part of the launcher. */
    fun withBody(body: Float): GlassEngine {
        val b = body.coerceIn(0f, 1f)
        if (b == this.body) return this
        return GlassEngine(backdrop, glowLit, rimLit, rootSize, settings, theme, density, frosted, b)
    }

    /** The same glass in the colours of [theme] (a widget with a colour of its own). */
    fun withTheme(theme: ThemeColors): GlassEngine {
        if (theme == this.theme) return this
        return GlassEngine(backdrop, glowLit, rimLit, rootSize, settings, theme, density, frosted, body)
    }

    /**
     * Maps the wallpaper images onto an element whose top-left corner is at [position]
     * (root px) and that is shown [layerScale] times its size (inside a shrunk page).
     */
    internal fun backdropMatrix(position: Offset, layerScale: Float, out: Matrix): Boolean {
        val image = backdrop ?: return false
        val rw = rootSize.width.toFloat()
        val rh = rootSize.height.toFloat()
        if (rw <= 0f || rh <= 0f || layerScale <= 0f) return false
        val scale = max(rw / image.width, rh / image.height)
        out.setScale(scale / layerScale, scale / layerScale)
        out.postTranslate(
            ((rw - image.width * scale) / 2f - position.x) / layerScale,
            ((rh - image.height * scale) / 2f - position.y) / layerScale,
        )
        return true
    }

    /** Glow of texts and icons (Android 12+): a blurred copy added on top of them. */
    val contentBloom: RenderEffect? =
        if (Build.VERSION.SDK_INT >= 31 && settings.enabled && settings.bloom > 0.01f) bloomEffect(settings.bloom, density) else null

    companion object {
        val Empty = GlassEngine(null, null, null, IntSize.Zero, GlassSettings(), ThemeColors(), 1f)
    }
}

@RequiresApi(31)
private fun bloomEffect(amount: Float, density: Float): RenderEffect {
    val radius = (4f + 10f * amount) * density
    // Only what is bright glows: darker colours are cut, the rest is stretched
    // back to 0..1, so the glow keeps the colour of the text or icon.
    val cut = 0.3f
    val k = 1f / (1f - cut)
    val offset = -cut * k * 255f
    val strength = 0.3f + 0.7f * amount
    val bright = android.graphics.RenderEffect.createColorFilterEffect(
        android.graphics.ColorMatrixColorFilter(
            floatArrayOf(
                k, 0f, 0f, 0f, offset,
                0f, k, 0f, 0f, offset,
                0f, 0f, k, 0f, offset,
                0f, 0f, 0f, strength, 0f,
            ),
        ),
    )
    val glow = android.graphics.RenderEffect.createBlurEffect(radius, radius, bright, Shader.TileMode.DECAL)
    val content = android.graphics.RenderEffect.createOffsetEffect(0f, 0f)
    // screen: the glow lights up what is around and under it without burning it to white
    return android.graphics.RenderEffect
        .createBlendModeEffect(glow, content, android.graphics.BlendMode.SCREEN)
        .asComposeRenderEffect()
}

val LocalGlassEngine = staticCompositionLocalOf { GlassEngine.Empty }

/**
 * The glass inside [content] is [body] solid (0 clear, 0.5 the original look, 1 almost
 * solid): each part of the launcher (the home screen, the drawer) has its own.
 */
@Composable
fun GlassBody(body: Float, content: @Composable () -> Unit) {
    val engine = LocalGlassEngine.current
    val shown = remember(engine, body) { engine.withBody(body) }
    CompositionLocalProvider(LocalGlassEngine provides shown, content = content)
}

/**
 * Prepares the blurred wallpaper for the glass: darkened by [dim], plus two
 * brightened copies (`gain * c + lumGain * luminance + lift`) that light the
 * edges and the glow inside them.
 */
object GlassImages {
    class Set(val backdrop: Bitmap, val glowLit: Bitmap, val rimLit: Bitmap, val frosted: Bitmap)

    /** [darken] only darkens the glass (so text stays readable on light wallpapers). */
    fun build(blurred: Bitmap, dim: Float, theme: ThemeColors, darken: Float = 0f): Set {
        val w = blurred.width
        val h = blurred.height
        val src = IntArray(w * h)
        blurred.getPixels(src, 0, w, 0, 0, w, h)
        val keep = 1f - dim.coerceIn(0f, 0.9f)
        val glassKeep = 1f - darken.coerceIn(0f, 0.9f)
        val base = IntArray(w * h)
        val glow = IntArray(w * h)
        val rim = IntArray(w * h)
        val gl = theme.glowLift
        val rl = theme.rimLift
        val glr = gl.red * 255f
        val glg = gl.green * 255f
        val glb = gl.blue * 255f
        val rlr = rl.red * 255f
        val rlg = rl.green * 255f
        val rlb = rl.blue * 255f
        for (i in src.indices) {
            val c = src[i]
            val r = ((c shr 16) and 0xFF) * keep
            val g = ((c shr 8) and 0xFF) * keep
            val b = (c and 0xFF) * keep
            val lum = 0.30f * r + 0.59f * g + 0.11f * b
            base[i] = argb(r * glassKeep, g * glassKeep, b * glassKeep)
            glow[i] = argb(1.2f * r + 1.1f * lum + glr, 1.2f * g + 1.1f * lum + glg, 1.2f * b + 1.1f * lum + glb)
            rim[i] = argb(1.05f * r + 1.35f * lum + rlr, 1.05f * g + 1.35f * lum + rlg, 1.05f * b + 1.35f * lum + rlb)
        }
        fun bitmap(px: IntArray) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(px, 0, w, 0, 0, w, h)
        }
        val backdrop = bitmap(base)
        // frosted glass: the same picture blurred much more (it is small: it is soft)
        val frosted = Blur.blurred(backdrop, targetWidth = 72, radius = 4, passes = 3)
        return Set(backdrop, bitmap(glow), bitmap(rim), frosted)
    }

    private fun argb(r: Float, g: Float, b: Float): Int {
        val ri = r.roundToInt().coerceIn(0, 255)
        val gi = g.roundToInt().coerceIn(0, 255)
        val bi = b.roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
    }
}

/**
 * Draws the wallpaper full screen and lets the content draw glass on top of it.
 * [blurred] is a small blurred copy of [sharp].
 */
@Composable
fun WallpaperBackdrop(
    sharp: ImageBitmap?,
    blurred: Bitmap?,
    modifier: Modifier = Modifier,
    settings: GlassSettings = GlassSettings(),
    theme: ThemeColors = ThemeColors(),
    glassDarkening: Float = 0f,
    /**
     * 0..1, read while drawing: how much the wallpaper turns to frosted glass (behind
     * the menus and the control center).
     */
    frost: () -> Float = { 0f },
    content: @Composable BoxScope.() -> Unit,
) {
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val frosted = remember(blurred) { blurred?.let { runCatching { it.asImageBitmap() }.getOrNull() } }
    val density = LocalDensity.current.density
    val images = remember(blurred, settings.dim, theme, glassDarkening) {
        blurred?.let { GlassImages.build(it, settings.dim, theme, glassDarkening) }
    }
    val engine = remember(images, rootSize, settings, theme, density) {
        GlassEngine(images?.backdrop, images?.glowLit, images?.rimLit, rootSize, settings, theme, density, images?.frosted)
    }
    Box(
        modifier
            .fillMaxSize()
            .background(theme.background)
            .onSizeChanged { rootSize = it },
    ) {
        if (sharp != null) {
            val dim = settings.dim
            Image(
                bitmap = sharp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        val f = frost().coerceIn(0f, 1f)
                        if (f > 0.001f && frosted != null) drawCropped(frosted, f)
                        if (dim > 0f) drawRect(Color.Black.copy(alpha = dim.coerceIn(0f, 0.9f)))
                    },
            )
        }
        CompositionLocalProvider(LocalGlassEngine provides engine, LocalTheme provides theme) {
            content()
        }
    }
}

/** Draws [image] over all of this, cut to the same shape (like ContentScale.Crop). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCropped(image: ImageBitmap, alpha: Float) {
    val iw = image.width.toFloat()
    val ih = image.height.toFloat()
    if (iw <= 0f || ih <= 0f || size.width <= 0f || size.height <= 0f) return
    val scale = max(size.width / iw, size.height / ih)
    val sw = size.width / scale
    val sh = size.height / scale
    drawImage(
        image,
        srcOffset = IntOffset(((iw - sw) / 2f).roundToInt(), ((ih - sh) / 2f).roundToInt()),
        srcSize = IntSize(sw.roundToInt().coerceIn(1, image.width), sh.roundToInt().coerceIn(1, image.height)),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Low,
    )
}

// ------------------------------------------------------------------ masks

/** What the masks of one piece of glass depend on (sizes in quarter px, strengths in thousandths). */
internal data class MaskKey(
    val w: Int,
    val h: Int,
    val radii: List<Int>,
    val bevel: Int,
    val bevelAlpha: Int,
    val rimWidth: Int,
    val litRim: Int,
    val bloomSigma: Int,
    val bloomAlpha: Int,
    /** Elevation of the shadow under the glass (0 = none). */
    val shadow: Int = 0,
)

/**
 * Alpha masks of one piece of glass, drawn with the lit wallpaper as the
 * paint's shader (an alpha-only bitmap takes the colour of the shader):
 * the glow inside the edge, the lit rim and the bloom around it.
 */
internal class MaskSet(
    /** Size in px of the glass the masks were made for. */
    val width: Float,
    val height: Float,
    val glow: Bitmap,
    val rim: Bitmap,
    val rimPad: Int,
    val bloom: Bitmap?,
    val bloomPad: Int,
    /** A soft shadow under the glass, at a quarter of the resolution like the bloom. */
    val shadow: Bitmap? = null,
    val shadowPad: Int = 0,
    /**
     * How deep (px, from the outer edge of each mask) the masks have anything to
     * draw: past that the glow and the rim are empty and the shadow is under the
     * glass, so only the border strips of big pieces of glass are drawn.
     */
    val glowEdge: Float = Float.MAX_VALUE,
    val rimEdge: Float = Float.MAX_VALUE,
    val bloomEdge: Float = Float.MAX_VALUE,
    val shadowEdge: Float = Float.MAX_VALUE,
) {
    val bytes: Int = glow.allocationByteCount + rim.allocationByteCount + (bloom?.allocationByteCount ?: 0) +
        (shadow?.allocationByteCount ?: 0)
}

internal object GlassMasks {

    private val cache = object : LruCache<MaskKey, MaskSet>(40 * 1024 * 1024) {
        override fun sizeOf(key: MaskKey, value: MaskSet) = value.bytes
    }

    fun get(key: MaskKey): MaskSet = cache.get(key) ?: build(key).also { cache.put(key, it) }

    fun peek(key: MaskKey): MaskSet? = cache.get(key)

    fun clear() = cache.evictAll()

    /** Builds every mask on the calling thread (screenshot tests). */
    @Volatile
    var synchronous = false

    private val waiting = HashMap<MaskKey, MutableList<() -> Unit>>()
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { task ->
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY + Process.THREAD_PRIORITY_LESS_FAVORABLE)
            task.run()
        }, "glass-masks").apply { isDaemon = true }
    }

    /**
     * Builds the masks on a background thread and calls [onReady] on the main
     * thread. Requests nobody waits for any more (see [cancel]) are skipped.
     */
    fun request(key: MaskKey, onReady: () -> Unit) {
        synchronized(waiting) {
            val list = waiting[key]
            if (list != null) {
                list += onReady
                return
            }
            waiting[key] = mutableListOf(onReady)
        }
        worker.execute {
            val wanted = synchronized(waiting) {
                val list = waiting[key]
                if (list.isNullOrEmpty()) waiting.remove(key)
                !list.isNullOrEmpty()
            }
            if (!wanted) return@execute
            if (cache.get(key) == null) cache.put(key, build(key))
            val listeners = synchronized(waiting) { waiting.remove(key) } ?: return@execute
            main.post { listeners.forEach { it() } }
        }
    }

    fun cancel(key: MaskKey, onReady: () -> Unit) {
        synchronized(waiting) { waiting[key]?.remove(onReady) }
    }

    /** Layers of the glow of the original drawing (14 strokes), now evaluated exactly per pixel. */
    private const val STEPS = 14f
    private const val LUT = 1024

    /** The bloom and shadow masks have a quarter of the resolution of the glass. */
    const val BLOOM_SCALE = 4

    // The shadow, in elevations: a soft halo all around plus a stronger one lower down.
    private const val SHADOW_AMBIENT_SIGMA = 0.5f
    private const val SHADOW_AMBIENT_ALPHA = 0.08f
    private const val SHADOW_SPOT_SIGMA = 0.6f
    private const val SHADOW_SPOT_Y = 0.45f
    private const val SHADOW_SPOT_ALPHA = 0.2f

    /**
     * How much light each side catches: most on the left and the bottom-left,
     * little at the top and the top-right. Values every 45°, clockwise from 3 o'clock.
     */
    private val LIGHT = floatArrayOf(0.45f, 0.55f, 0.68f, 0.92f, 1f, 0.85f, 0.34f, 0.30f, 0.45f)

    private fun light(dx: Float, dy: Float): Float {
        var t = atan2Fast(dy, dx) / (2f * Math.PI.toFloat())
        if (t < 0f) t += 1f
        val x = t * 8f
        val i = x.toInt().coerceIn(0, 7)
        val f = x - i
        return LIGHT[i] + (LIGHT[i + 1] - LIGHT[i]) * f
    }

    /** atan2 within ~0.0015 rad, plenty for a soft gradient. */
    private fun atan2Fast(y: Float, x: Float): Float {
        val ax = abs(x)
        val ay = abs(y)
        if (ax < 1e-6f && ay < 1e-6f) return 0f
        val a = min(ax, ay) / max(ax, ay)
        val s = a * a
        var r = ((-0.0464964749f * s + 0.15931422f) * s - 0.327622764f) * s * a + a
        if (ay > ax) r = 1.57079637f - r
        if (x < 0f) r = 3.14159274f - r
        return if (y < 0f) -r else r
    }

    /** Signed distance to a rounded rectangle (0,0)-(w,h), negative inside. Radii: tl, tr, br, bl. */
    private fun sdf(px: Float, py: Float, w: Float, h: Float, r: FloatArray): Float {
        val cx = w / 2f
        val cy = h / 2f
        val dx = px - cx
        val dy = py - cy
        val rad = if (dx < 0f) (if (dy < 0f) r[0] else r[3]) else (if (dy < 0f) r[1] else r[2])
        val qx = abs(dx) - (cx - rad)
        val qy = abs(dy) - (cy - rad)
        val ox = max(qx, 0f)
        val oy = max(qy, 0f)
        return sqrt(ox * ox + oy * oy) + min(max(qx, qy), 0f) - rad
    }

    private fun alphaBitmap(w: Int, h: Int, fill: (ByteArray, Int) -> Unit): Bitmap {
        val bitmap = Bitmap.createBitmap(max(1, w), max(1, h), Bitmap.Config.ALPHA_8)
        val stride = bitmap.rowBytes
        val bytes = ByteArray(stride * bitmap.height)
        fill(bytes, stride)
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(bytes))
        return bitmap
    }

    /**
     * Visits the pixels of a mask of ([iw] + 2 [pad]) x ([ih] + 2 [pad]) px that
     * can be less than [inside] px inside the edge; the rest of the inside is skipped.
     * [px], [py] are the pixel's centre relative to the glass.
     */
    private inline fun forEdgePixels(
        iw: Int,
        ih: Int,
        pad: Int,
        w: Float,
        h: Float,
        maxRadius: Float,
        inside: Float,
        visit: (x: Int, y: Int, px: Float, py: Float) -> Unit,
    ) {
        val margin = inside + maxRadius + 1f
        val x0 = margin
        val x1 = w - margin
        val y0 = margin
        val y1 = h - margin
        val skipTo = ceil(x1 + pad).toInt()
        for (y in 0 until ih + 2 * pad) {
            val py = y - pad + 0.5f
            val middleRow = py > y0 && py < y1 && x1 > x0
            var x = 0
            while (x < iw + 2 * pad) {
                val px = x - pad + 0.5f
                if (middleRow && px > x0 && px < x1) {
                    x = max(x + 1, skipTo)
                    continue
                }
                visit(x, y, px, py)
                x++
            }
        }
    }

    private fun build(key: MaskKey): MaskSet {
        val w = key.w / 4f
        val h = key.h / 4f
        val iw = ceil(w).toInt()
        val ih = ceil(h).toInt()
        val radii = FloatArray(4) { key.radii[it] / 4f }
        val maxRadius = radii.max()
        val bevel = max(0.5f, key.bevel / 4f)
        val bevelAlpha = key.bevelAlpha / 1000f
        val cx = w / 2f
        val cy = h / 2f

        // glow inside the edge: 14 equal layers whose depths crowd towards the edge,
        // so a pixel at depth d is covered by 14 (1 - (d / bevel)^0.625) of them
        val step = 1f - (1f - bevelAlpha).pow(1f / STEPS)
        val glow = alphaBitmap(iw, ih) { out, stride ->
            if (step <= 0f) return@alphaBitmap
            val layersLut = FloatArray(LUT + 1) { STEPS * (1f - (it / LUT.toFloat()).pow(0.625f)) }
            val lnLut = FloatArray(LUT + 1) { ln(1f - step * (it / LUT.toFloat())) }
            forEdgePixels(iw, ih, 0, w, h, maxRadius, bevel) { x, y, px, py ->
                val s = sdf(px, py, w, h, radii)
                val d = -s
                if (s < 0.5f && d < bevel) {
                    val cover = min(1f, 0.5f - s)
                    val layers = layersLut[(max(d, 0f) / bevel * LUT).toInt().coerceIn(0, LUT)]
                    val m = light(px - cx, py - cy)
                    val a = (1f - exp(layers * lnLut[(m * LUT + 0.5f).toInt().coerceIn(0, LUT)])) * cover
                    out[y * stride + x] = (a * 255f + 0.5f).toInt().coerceIn(0, 255).toByte()
                }
            }
        }

        // rim lit by the wallpaper: a stroke centred on the edge
        val rimWidth = key.rimWidth / 4f
        val litRim = key.litRim / 1000f
        val rimPad = ceil(rimWidth / 2f + 1f).toInt()
        val rim = alphaBitmap(iw + 2 * rimPad, ih + 2 * rimPad) { out, stride ->
            if (litRim <= 0f) return@alphaBitmap
            val half = rimWidth / 2f
            forEdgePixels(iw, ih, rimPad, w, h, maxRadius, half + 1f) { x, y, px, py ->
                val s = sdf(px, py, w, h, radii)
                val cover = (half + 0.5f - abs(s)).coerceIn(0f, 1f)
                if (cover > 0f) {
                    val a = litRim * light(px - cx, py - cy) * cover
                    out[y * stride + x] = (a * 255f + 0.5f).toInt().coerceIn(0, 255).toByte()
                }
            }
        }

        // bloom: light bleeding around the edge. It is soft, so it is computed at a
        // quarter of the resolution and drawn scaled up.
        val sigma = key.bloomSigma / 4f
        val bloomAlpha = key.bloomAlpha / 1000f
        var bloomPad = 0
        val bloom = if (sigma > 0f && bloomAlpha > 0f) {
            bloomPad = ceil(2.6f * sigma / BLOOM_SCALE).toInt() * BLOOM_SCALE
            val inner = 0.55f * sigma
            val bw = (iw + 2 * bloomPad + BLOOM_SCALE - 1) / BLOOM_SCALE
            val bh = (ih + 2 * bloomPad + BLOOM_SCALE - 1) / BLOOM_SCALE
            val expLut = FloatArray(LUT + 1) { exp(-(it / LUT.toFloat() * 2.6f).let { t -> t * t }) }
            alphaBitmap(bw, bh) { out, stride ->
                for (y in 0 until bh) {
                    val py = (y + 0.5f) * BLOOM_SCALE - bloomPad
                    for (x in 0 until bw) {
                        val px = (x + 0.5f) * BLOOM_SCALE - bloomPad
                        val s = sdf(px, py, w, h, radii)
                        val t = if (s > 0f) s / sigma else -s / inner
                        if (t <= 2.6f) {
                            val falloff = expLut[(t / 2.6f * LUT).toInt().coerceIn(0, LUT)]
                            val a = bloomAlpha * falloff * (0.35f + 0.65f * light(px - cx, py - cy))
                            out[y * stride + x] = (a * 255f + 0.5f).toInt().coerceIn(0, 255).toByte()
                        }
                    }
                }
            }
        } else {
            null
        }

        // shadow: what the elevation shadow of Android looked like (a soft dark halo
        // all around and a stronger one below), drawn from a mask instead of being
        // worked out again by the system for every frame in which the glass moves
        val elevation = key.shadow / 4f
        var shadowPad = 0
        val shadow = if (elevation > 0f) {
            val ambientSigma = SHADOW_AMBIENT_SIGMA * elevation
            val spotSigma = SHADOW_SPOT_SIGMA * elevation
            val spotY = SHADOW_SPOT_Y * elevation
            shadowPad = ceil((3f * max(ambientSigma, spotSigma) + spotY) / BLOOM_SCALE).toInt() * BLOOM_SCALE
            val sw = (iw + 2 * shadowPad + BLOOM_SCALE - 1) / BLOOM_SCALE
            val sh = (ih + 2 * shadowPad + BLOOM_SCALE - 1) / BLOOM_SCALE
            // 0.5 erfc(t / sqrt 2): how much of a blurred edge covers a point t sigmas outside it
            val profile = FloatArray(LUT + 1) { i -> 0.5f * erfc((i / LUT.toFloat() * 8f - 4f) / sqrt(2f)) }
            fun cover(s: Float, sigma: Float): Float {
                val t = s / sigma
                if (t <= -4f) return 1f
                if (t >= 4f) return 0f
                return profile[((t + 4f) / 8f * LUT).toInt().coerceIn(0, LUT)]
            }
            alphaBitmap(sw, sh) { out, stride ->
                for (y in 0 until sh) {
                    val py = (y + 0.5f) * BLOOM_SCALE - shadowPad
                    for (x in 0 until sw) {
                        val px = (x + 0.5f) * BLOOM_SCALE - shadowPad
                        val ambient = SHADOW_AMBIENT_ALPHA * cover(sdf(px, py, w, h, radii), ambientSigma)
                        val spot = SHADOW_SPOT_ALPHA * cover(sdf(px, py - spotY, w, h, radii), spotSigma)
                        val a = 1f - (1f - ambient) * (1f - spot)
                        out[y * stride + x] = (a * 255f + 0.5f).toInt().coerceIn(0, 255).toByte()
                    }
                }
            }
        } else {
            null
        }
        return MaskSet(
            w, h, glow, rim, rimPad, bloom, bloomPad, shadow, shadowPad,
            glowEdge = bevel + maxRadius + 2f,
            rimEdge = rimPad + rimWidth / 2f + maxRadius + 3f,
            bloomEdge = bloomPad + 0.55f * sigma * 2.6f + maxRadius + BLOOM_SCALE.toFloat(),
            shadowEdge = shadowPad + maxRadius + BLOOM_SCALE.toFloat(),
        )
    }

    /** erfc within 1.2e-7 (Numerical Recipes). */
    private fun erfc(x: Float): Float {
        val z = abs(x.toDouble())
        val t = 1.0 / (1.0 + 0.5 * z)
        val r = t * kotlin.math.exp(
            -z * z - 1.26551223 + t * (1.00002368 + t * (0.37409196 + t * (0.09678418 +
                t * (-0.18628806 + t * (0.27886807 + t * (-1.13520398 + t * (1.48851587 +
                    t * (-0.82215223 + t * 0.17087277)))))))),
        )
        return (if (x >= 0f) r else 2.0 - r).toFloat()
    }
}

// ------------------------------------------------------------------ drawing

/** Everything one piece of glass of a given size needs to draw; rebuilt when the size changes. */
private class GlassPainter(
    val engine: GlassEngine,
    shape: GlassShape,
    style: GlassStyle,
    val size: Size,
    val density: Float,
) {
    private val glass = engine.resolve(style)
    private val path = Path()
    private val matrix = Matrix()
    private var matrixFor: Offset? = null
    private var matrixScale = 1f

    private val backdropShader = engine.backdrop?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    private val frostShader = engine.frosted?.takeIf { glass.frost > 0f && glass.enabled }
        ?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    private val frostMatrix = Matrix()
    private val glowShader = engine.glowLit?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    private val rimShader = engine.rimLit?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    private val bloomShader = engine.rimLit?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }

    /** The blurred wallpaper with the tint over it, in one pass. */
    private val backdropPaint = backdropShader?.let { s ->
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = s
            colorFilter = PorterDuffColorFilter(glass.tint, PorterDuff.Mode.SRC_OVER)
            alpha = (255f * glass.fill).roundToInt()
        }
    }
    private val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = glass.tint
        alpha = (alpha * glass.fill).roundToInt()
    }

    /** Frosted glass: the blurrier wallpaper with the tint, a milky haze and a grain over it. */
    private val frostPaint = frostShader?.let { s ->
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = s
            colorFilter = PorterDuffColorFilter(glass.tint, PorterDuff.Mode.SRC_OVER)
            alpha = (255f * glass.fill).roundToInt()
        }
    }
    private val hazePaint = if (frostPaint != null) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.White.copy(alpha = 0.055f * glass.frost * glass.fill).toArgb() }
    } else {
        null
    }
    private val grainPaint = if (frostPaint != null) Grain.paint(density, 0.07f * glass.frost * glass.fill) else null

    /** The surface with the glass turned off, and its thin edge. */
    private val solidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glass.solid }
    private val solidRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeWidth = density
        color = glass.solidRim
    }

    /** The sheen from the top-left and the light falling on the top, in one pass. */
    private val lightPaint: Paint?
    private val glowPaint = glowShader?.let { s -> Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = s } }
    private val rimLitPaint = rimShader?.let { s -> Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = s } }
    private val bloomPaint = bloomShader?.let { s -> Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = s } }
    private val shadowPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        color = android.graphics.Color.BLACK
        // clear glass casts a lighter shadow
        alpha = (255f * (0.35f + 0.65f * glass.fill)).roundToInt()
    }
    private val rimPaint: Paint?
    val maskKey: MaskKey

    init {
        val w = size.width
        val h = size.height
        val radii = shape.radii(size, density, engine.cornerScale)
        path.addRoundRect(
            RectF(0f, 0f, w, h),
            floatArrayOf(radii[0], radii[0], radii[1], radii[1], radii[2], radii[2], radii[3], radii[3]),
            Path.Direction.CW,
        )
        val sheen = if (glass.sheen > 0f) {
            LinearGradient(
                0f, 0f, w, h,
                intArrayOf(
                    glass.sheenColor.copy(alpha = glass.sheen).toArgb(),
                    glass.sheenColor.copy(alpha = glass.sheen * 0.2f).toArgb(),
                    Color.Transparent.toArgb(),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        } else {
            null
        }
        val top = if (glass.topLight > 0f) {
            LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(
                    glass.topColor.copy(alpha = glass.topLight).toArgb(),
                    glass.topColor.copy(alpha = glass.topLight * 0.55f).toArgb(),
                    Color.Transparent.toArgb(),
                ),
                floatArrayOf(0f, glass.topReach * 0.45f, glass.topReach),
                Shader.TileMode.CLAMP,
            )
        } else {
            null
        }
        val light: Shader? = when {
            sheen != null && top != null -> ComposeShader(sheen, top, PorterDuff.Mode.SRC_OVER)
            else -> sheen ?: top
        }
        lightPaint = light?.takeIf { glass.fill > 0f }?.let {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = it
                alpha = (255f * glass.fill).roundToInt()
            }
        }
        val rimWidthPx = glass.rimWidth.value * density
        rimPaint = if (glass.rim > 0f) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = rimWidthPx
                shader = SweepGradient(w / 2f, h / 2f, glass.rimColors, ResolvedGlass.Stops)
            }
        } else {
            null
        }
        val bloom = glass.bloom
        // without the glass only the shadow is drawn: the other masks are left empty (and cheap)
        val lit = if (glass.enabled) 1f else 0f
        maskKey = MaskKey(
            w = (w * 4f).roundToInt(),
            h = (h * 4f).roundToInt(),
            radii = radii.map { (it * 4f).roundToInt() },
            bevel = (glass.bevel.value * density * 4f).roundToInt(),
            bevelAlpha = (glass.bevelAlpha * 1000f * lit).roundToInt(),
            rimWidth = (rimWidthPx * 4f).roundToInt(),
            litRim = (glass.litRim * 1000f * lit).roundToInt(),
            bloomSigma = if (bloom > 0.01f) ((3f + 9f * bloom) * density * 4f).roundToInt() else 0,
            bloomAlpha = if (bloom > 0.01f) ((0.22f + 0.5f * bloom) * 1000f).roundToInt() else 0,
            shadow = (glass.elevation.value * density * 4f).roundToInt(),
        )
    }

    private val dst = RectF()

    fun matches(engine: GlassEngine, size: Size, density: Float) =
        engine === this.engine && size == this.size && density == this.density

    /**
     * Draws the glass at [position] (root px). [masks] can have been made for
     * another size (while the right ones are being built): they are stretched.
     */
    fun draw(canvas: android.graphics.Canvas, position: Offset, layerScale: Float, masks: MaskSet?) {
        if (position != matrixFor || layerScale != matrixScale) {
            matrixFor = position
            matrixScale = layerScale
            if (engine.backdropMatrix(position, layerScale, matrix)) {
                backdropShader?.setLocalMatrix(matrix)
                glowShader?.setLocalMatrix(matrix)
                rimShader?.setLocalMatrix(matrix)
                bloomShader?.setLocalMatrix(matrix)
                val back = engine.backdrop
                val frosted = engine.frosted
                if (frostShader != null && back != null && frosted != null) {
                    // the small frosted picture stands for the whole backdrop
                    frostMatrix.set(matrix)
                    frostMatrix.preScale(back.width / frosted.width.toFloat(), back.height / frosted.height.toFloat())
                    frostShader.setLocalMatrix(frostMatrix)
                }
            }
        }
        val hasBackdrop = engine.backdrop != null && engine.rootSize.width > 0
        val sx = if (masks != null) size.width / masks.width else 1f
        val sy = if (masks != null) size.height / masks.height else 1f
        masks?.shadow?.let {
            drawMask(canvas, it, masks.shadowPad.toFloat(), GlassMasks.BLOOM_SCALE, sx, sy, shadowPaint, masks.shadowEdge)
        }
        if (!glass.enabled) {
            // the glass turned off: a plain surface with a thin edge
            canvas.drawPath(path, solidPaint)
            canvas.drawPath(path, solidRimPaint)
            return
        }
        val fill = if (hasBackdrop) frostPaint ?: backdropPaint ?: tintPaint else tintPaint
        if (glass.fill > 0f) canvas.drawPath(path, fill)
        if (hasBackdrop) {
            hazePaint?.let { canvas.drawPath(path, it) }
            grainPaint?.let { canvas.drawPath(path, it) }
        }
        lightPaint?.let { canvas.drawPath(path, it) }
        if (hasBackdrop && masks != null) {
            glowPaint?.let { drawMask(canvas, masks.glow, 0f, 1, sx, sy, it, masks.glowEdge) }
            rimLitPaint?.let { drawMask(canvas, masks.rim, masks.rimPad.toFloat(), 1, sx, sy, it, masks.rimEdge) }
        }
        rimPaint?.let { canvas.drawPath(path, it) }
        if (hasBackdrop && masks != null) {
            val bloom = masks.bloom
            if (bloom != null) {
                bloomPaint?.let {
                    drawMask(canvas, bloom, masks.bloomPad.toFloat(), GlassMasks.BLOOM_SCALE, sx, sy, it, masks.bloomEdge)
                }
            }
        }
    }

    private val src = android.graphics.Rect()

    /**
     * Draws a mask whose top-left pixel is [pad] px above and left of the glass,
     * [scale] px per pixel. Only what is less than [edge] px from its border has
     * anything to draw, so a big mask is drawn as four strips along its sides:
     * the inside of a card or of the drawer isn't painted for nothing.
     */
    private fun drawMask(
        canvas: android.graphics.Canvas,
        mask: Bitmap,
        pad: Float,
        scale: Int,
        sx: Float,
        sy: Float,
        paint: Paint,
        edge: Float,
    ) {
        val left = -pad * sx
        val top = -pad * sy
        val ux = scale * sx
        val uy = scale * sy
        val mw = mask.width
        val mh = mask.height
        val e = ceil(edge / scale).toInt()
        if (mw * mh < 40_000 || 3 * e >= mw || 3 * e >= mh) {
            dst.set(left, top, left + mw * ux, top + mh * uy)
            canvas.drawBitmap(mask, null, dst, paint)
            return
        }
        fun part(x0: Int, y0: Int, x1: Int, y1: Int) {
            src.set(x0, y0, x1, y1)
            dst.set(left + x0 * ux, top + y0 * uy, left + x1 * ux, top + y1 * uy)
            canvas.drawBitmap(mask, src, dst, paint)
        }
        part(0, 0, mw, e)
        part(0, mh - e, mw, mh)
        part(0, e, e, mh - e)
        part(mw - e, e, mw, mh - e)
    }
}

/** The fine grain of frosted glass: a small tile of noise, repeated. */
internal object Grain {
    private const val SIZE = 96

    private val tile: Bitmap by lazy {
        val random = java.util.Random(7)
        val pixels = IntArray(SIZE * SIZE) {
            // light and dark specks, most of them faint
            val a = (random.nextFloat().let { it * it } * 255f).roundToInt()
            if (random.nextBoolean()) (a shl 24) or 0xFFFFFF else a shl 24
        }
        Bitmap.createBitmap(pixels, SIZE, SIZE, Bitmap.Config.ARGB_8888)
    }

    /** A paint that lays the grain over a shape, [alpha] strong; a speck is about half a dp. */
    fun paint(density: Float, alpha: Float): Paint = Paint().apply {
        shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            setLocalMatrix(Matrix().apply { setScale(density * 0.55f, density * 0.55f) })
        }
        this.alpha = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
    }
}

/**
 * Where the glass is drives what it shows, and the system only reports positions
 * that come from the layout. Animations that move things with graphicsLayer
 * (cheaper: nothing is laid out again) call [refresh] when they end.
 */
object GlassPositions {
    private val nodes = LinkedHashSet<GlassNode>()

    internal fun add(node: GlassNode) {
        nodes += node
    }

    internal fun remove(node: GlassNode) {
        nodes -= node
    }

    /** Every piece of glass reads where it is again (main thread). */
    fun refresh() {
        nodes.toList().forEach { it.refreshPosition() }
    }
}

internal class GlassNode(
    var engine: GlassEngine,
    var shape: GlassShape,
    var style: GlassStyle,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var position = Offset.Zero
    private var layerScale = 1f
    private var coordinates: LayoutCoordinates? = null
    private var painter: GlassPainter? = null

    /** The masks drawn last time: drawn again (stretched) while the new ones are built. */
    private var shown: MaskSet? = null
    private var waitingFor: MaskKey? = null
    private val onMasksReady: () -> Unit = { if (isAttached) invalidateDraw() }

    fun update(engine: GlassEngine, shape: GlassShape, style: GlassStyle) {
        if (engine === this.engine && shape == this.shape && style == this.style) return
        this.engine = engine
        this.shape = shape
        this.style = style
        painter = null
        invalidateDraw()
    }

    override fun onAttach() {
        GlassPositions.add(this)
    }

    override fun onDetach() {
        stopWaiting()
        GlassPositions.remove(this)
        coordinates = null
    }

    private fun stopWaiting() {
        waitingFor?.let { GlassMasks.cancel(it, onMasksReady) }
        waitingFor = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        refreshPosition()
    }

    fun refreshPosition() {
        if (readPosition()) invalidateDraw()
    }

    /** Reads where the glass is on the screen now; true if it moved since the last time. */
    private fun readPosition(): Boolean {
        val c = coordinates?.takeIf { it.isAttached } ?: return false
        val p = c.positionInRoot()
        // shown smaller or bigger than it is (a page shrinking): the wallpaper inside follows
        val w = c.size.width.toFloat()
        val s = if (w >= 1f) ((c.localToRoot(Offset(w, 0f)).x - p.x) / w).takeIf { it > 0.05f } ?: 1f else 1f
        if (p == position && s == layerScale) return false
        position = p
        layerScale = s
        return true
    }

    private fun masksFor(key: MaskKey): MaskSet? {
        val ready = GlassMasks.peek(key)
        if (ready != null) {
            stopWaiting()
            return ready
        }
        // The first time there is nothing to show meanwhile: build them right away.
        if (shown == null || GlassMasks.synchronous) {
            stopWaiting()
            return GlassMasks.get(key)
        }
        if (waitingFor != key) {
            stopWaiting()
            waitingFor = key
            GlassMasks.request(key, onMasksReady)
        }
        return null
    }

    override fun ContentDrawScope.draw() {
        if (size.width >= 1f && size.height >= 1f) {
            // where it is at this frame (it may have moved with a layer since it was told):
            // the wallpaper inside lines up with the one behind without lagging a frame
            readPosition()
            var p = painter
            if (p == null || !p.matches(engine, size, density)) {
                p = GlassPainter(engine, shape, style, size, density)
                painter = p
            }
            masksFor(p.maskKey)?.let { shown = it }
            p.draw(drawContext.canvas.nativeCanvas, position, layerScale, shown)
        }
        drawContent()
    }
}

private class GlassElement(
    val engine: GlassEngine,
    val shape: GlassShape,
    val style: GlassStyle,
) : ModifierNodeElement<GlassNode>() {
    override fun create() = GlassNode(engine, shape, style)
    override fun update(node: GlassNode) = node.update(engine, shape, style)
    override fun equals(other: Any?) =
        other is GlassElement && other.engine === engine && other.shape == shape && other.style == style

    override fun hashCode(): Int = (System.identityHashCode(engine) * 31 + shape.hashCode()) * 31 + style.hashCode()
    override fun InspectorInfo.inspectableProperties() {
        name = "glass"
    }
}

/** Paints the glass behind the content of the element. */
fun Modifier.glass(engine: GlassEngine, shape: GlassShape, style: GlassStyle): Modifier =
    this then GlassElement(engine, shape, style)

/**
 * The content of a piece of glass gets its own layer, kept as a texture while it
 * doesn't change (scrolling then just moves it), with the bloom applied to it.
 */
fun Modifier.glassContent(engine: GlassEngine, bloom: Boolean = true): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
    renderEffect = if (bloom) engine.contentBloom else null
}

/**
 * A Box made of glass. Its content gets a layer of its own ([layer]) so that a
 * page of text moves as one texture; content that is cheap to draw (an icon)
 * goes without one unless the bloom needs it.
 */
@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    shape: GlassShape = GlassShape(24.dp),
    style: GlassStyle = GlassStyle.Card,
    contentAlignment: Alignment = Alignment.TopStart,
    bloom: Boolean = true,
    layer: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val engine = LocalGlassEngine.current
    Box(
        modifier = modifier.glass(engine, shape, style),
        propagateMinConstraints = true,
    ) {
        val ownLayer = layer || (bloom && engine.contentBloom != null)
        Box(
            if (ownLayer) Modifier.glassContent(engine, bloom) else Modifier,
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/** The corner radius of the glass for a design radius, with the user's "corners" setting. */
@Composable
fun cornerRadius(design: Dp): Dp = design * LocalGlassEngine.current.cornerScale
