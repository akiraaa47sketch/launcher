package io.github.akiraaa47sketch.launcher.ui.glass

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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.ui.theme.Palette
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * What glass elements see through themselves: a blurred copy of the wallpaper,
 * laid out exactly like the sharp one behind them (center crop to the root).
 */
@Stable
class Backdrop(val blurred: ImageBitmap?, val rootSize: IntSize)

val LocalBackdrop = compositionLocalOf { Backdrop(null, IntSize.Zero) }

/** Draws the wallpaper full screen and lets the content draw glass on top of it. */
@Composable
fun WallpaperBackdrop(
    sharp: ImageBitmap?,
    blurred: ImageBitmap?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val backdrop = remember(blurred, rootSize) { Backdrop(blurred, rootSize) }
    Box(
        modifier
            .fillMaxSize()
            .background(Palette.Background)
            .onSizeChanged { rootSize = it },
    ) {
        if (sharp != null) {
            Image(
                bitmap = sharp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            content()
        }
    }
}

/** How a piece of glass looks. */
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
        )
        val Dock = Card.copy(tint = Color(0xFF3E2C6A).copy(alpha = 0.32f), bevel = 15.dp)
        val Sheet = GlassStyle(
            tint = Color(0xFF0E0719).copy(alpha = 0.72f),
            sheen = 0.04f, rim = 0.6f, litRim = 0.7f, bevel = 18.dp, bevelAlpha = 0.35f, elevation = 0.dp,
        )
        val Drawer = GlassStyle(
            tint = Color(0xFF0B0614).copy(alpha = 0.58f),
            sheen = 0.03f, rim = 0.5f, litRim = 0.6f, bevel = 22.dp, bevelAlpha = 0.3f, elevation = 0.dp,
        )
    }
}

private val RimViolet = Color(0xFFB98CFF)
private val RimLavender = Color(0xFFD9C8FF)
private val RimWhite = Color(0xFFF4EEFF)
private val SheenColor = Color(0xFFE2D4FF)
private val TopLightColor = Color(0xFFA27FEA)

/** Layers of the soft glow inside the edge (many thin ones, so it fades smoothly). */
private const val GLOW_STEPS = 14

/** The fixed highlight of the edge: white at the top-left, violet at the bottom-right. */
fun rimBrush(size: Size, strength: Float): Brush {
    fun w(a: Float) = RimWhite.copy(alpha = (a * strength).coerceIn(0f, 1f))
    fun v(a: Float) = RimViolet.copy(alpha = (a * strength).coerceIn(0f, 1f))
    fun l(a: Float) = RimLavender.copy(alpha = (a * strength).coerceIn(0f, 1f))
    return Brush.sweepGradient(
        0.000f to v(0.55f),
        0.125f to v(0.70f),
        0.250f to l(0.55f),
        0.375f to l(0.80f),
        0.500f to w(0.90f),
        0.625f to w(0.75f),
        0.750f to l(0.30f),
        0.875f to v(0.30f),
        1.000f to v(0.55f),
        center = Offset(size.width / 2f, size.height / 2f),
    )
}

/**
 * Brightens and lifts towards lavender: out = gain * c + lumGain * luminance + offset.
 * Used to light the edges of the glass with the wallpaper behind them.
 */
private fun lightMatrix(gain: Float, lumGain: Float, r: Float, g: Float, b: Float): ColorFilter {
    val lr = 0.30f * lumGain
    val lg = 0.59f * lumGain
    val lb = 0.11f * lumGain
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                gain + lr, lg, lb, 0f, r,
                lr, gain + lg, lb, 0f, g,
                lr, lg, gain + lb, 0f, b,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

private val RimLight = lightMatrix(1.05f, 1.35f, 34f, 22f, 54f)
private val GlowLight = lightMatrix(1.2f, 1.1f, 66f, 46f, 98f)

/** Where the blurred wallpaper lies relative to an element at [position]. */
private fun backdropMatrix(backdrop: Backdrop, image: ImageBitmap, position: Offset): android.graphics.Matrix? {
    val rw = backdrop.rootSize.width.toFloat()
    val rh = backdrop.rootSize.height.toFloat()
    if (rw <= 0f || rh <= 0f) return null
    val scale = max(rw / image.width, rh / image.height)
    return android.graphics.Matrix().apply {
        setScale(scale, scale)
        postTranslate((rw - image.width * scale) / 2f - position.x, (rh - image.height * scale) / 2f - position.y)
    }
}

/**
 * How much light each side of the glass catches: most on the left and the
 * bottom-left, little at the top and top-right (like the reference picture).
 */
private fun lightMask(size: Size): android.graphics.Shader {
    fun a(v: Float) = android.graphics.Color.argb((v * 255).roundToInt(), 255, 255, 255)
    // angles go clockwise from 3 o'clock
    return android.graphics.SweepGradient(
        size.width / 2f, size.height / 2f,
        intArrayOf(a(0.45f), a(0.55f), a(0.68f), a(0.92f), a(1f), a(0.85f), a(0.34f), a(0.30f), a(0.45f)),
        floatArrayOf(0f, 0.125f, 0.25f, 0.375f, 0.5f, 0.625f, 0.75f, 0.875f, 1f),
    )
}

/** Paints with the blurred wallpaper as seen from an element, faded by [lightMask]. */
private class BackdropBrush(
    private val image: ImageBitmap,
    private val matrix: android.graphics.Matrix,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val wallpaper = ImageShader(image, TileMode.Clamp, TileMode.Clamp).also { it.setLocalMatrix(matrix) }
        return android.graphics.ComposeShader(wallpaper, lightMask(size), android.graphics.PorterDuff.Mode.DST_IN)
    }
}

/** Draws the part of the blurred wallpaper that lies behind an element at [position]. */
fun DrawScope.drawBackdrop(backdrop: Backdrop, position: Offset) {
    val image = backdrop.blurred ?: return
    val rw = backdrop.rootSize.width.toFloat()
    val rh = backdrop.rootSize.height.toFloat()
    if (rw <= 0f || rh <= 0f) return
    val scale = max(rw / image.width, rh / image.height)
    val dw = image.width * scale
    val dh = image.height * scale
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset(((rw - dw) / 2f - position.x).roundToInt(), ((rh - dh) / 2f - position.y).roundToInt()),
        dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
        filterQuality = FilterQuality.Low,
    )
}

/**
 * A piece of thick glass: the blurred wallpaper behind it with a violet tint and
 * a sheen; inside the edge a soft glow, and on the edge a thin rim, both lit by
 * the wallpaper behind them, so they shine where a bright band passes.
 */
@Composable
private fun GlassModifier(shape: Shape, style: GlassStyle): Modifier {
    val backdrop = LocalBackdrop.current
    val position = remember { mutableStateOf(Offset.Zero) }
    return Modifier
        .onGloballyPositioned { position.value = it.positionInRoot() }
        .drawWithCache {
            val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
            val rim = rimBrush(size, style.rim)
            val bevel = style.bevel.toPx()
            val rimStroke = Stroke(style.rimWidth.toPx())
            val diagonal = Brush.linearGradient(
                0f to SheenColor.copy(alpha = style.sheen),
                0.45f to SheenColor.copy(alpha = style.sheen * 0.2f),
                1f to Color.Transparent,
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val top = Brush.verticalGradient(
                0f to TopLightColor.copy(alpha = style.topLight),
                style.topReach * 0.45f to TopLightColor.copy(alpha = style.topLight * 0.55f),
                style.topReach to Color.Transparent,
                startY = 0f,
                endY = size.height,
            )
            // Equal layers whose depths crowd towards the edge: together they give
            // a glow of [bevelAlpha] at the rim that fades out over [bevel].
            val stepAlpha = 1f - (1f - style.bevelAlpha.coerceIn(0f, 0.95f)).pow(1f / GLOW_STEPS)
            val glow = List(GLOW_STEPS) { i ->
                Stroke(2f * bevel * ((GLOW_STEPS - i) / GLOW_STEPS.toFloat()).pow(1.6f))
            }
            onDrawBehind {
                val image = backdrop.blurred
                val lit = image?.let { backdropMatrix(backdrop, it, position.value) }?.let { BackdropBrush(image, it) }
                clipPath(path) {
                    drawBackdrop(backdrop, position.value)
                    drawRect(style.tint)
                    drawRect(diagonal)
                    drawRect(top)
                    if (lit != null) {
                        for (stroke in glow) drawPath(path, lit, alpha = stepAlpha, style = stroke, colorFilter = GlowLight)
                    }
                }
                if (lit != null) drawPath(path, lit, alpha = style.litRim, style = rimStroke, colorFilter = RimLight)
                drawPath(path, rim, style = rimStroke)
            }
        }
}

/** A Box made of glass. */
@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    style: GlassStyle = GlassStyle.Card,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = modifier.then(
            if (style.elevation > 0.dp) {
                Modifier.shadow(style.elevation, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
            } else {
                Modifier
            },
        ).then(GlassModifier(shape, style)),
        contentAlignment = contentAlignment,
        content = content,
    )
}
