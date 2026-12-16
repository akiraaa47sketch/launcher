package io.github.akiraaa47sketch.launcher.ui.home

import android.os.SystemClock
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.akiraaa47sketch.launcher.R
import io.github.akiraaa47sketch.launcher.data.ClockColor
import io.github.akiraaa47sketch.launcher.data.ClockFont
import io.github.akiraaa47sketch.launcher.data.ClockStyle
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.Roboto
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

/** The families made so far, by font and weight (a variable font is set to each weight once). */
private val families = HashMap<Pair<ClockFont, Int>, FontFamily>()

/** The font family of [font] at [weight] (100..900). */
@OptIn(ExperimentalTextApi::class)
internal fun clockFamily(font: ClockFont, weight: Int): FontFamily {
    val res = when (font) {
        // the launcher's Roboto; thinner than it has, the phone's own font
        ClockFont.Classic -> return if (weight >= 350) Roboto else FontFamily.SansSerif
        ClockFont.Rounded -> R.font.clock_nunito
        ClockFont.Serif -> R.font.clock_playfair_display
        ClockFont.Tall -> R.font.clock_oswald
        ClockFont.Mono -> R.font.clock_jetbrains_mono
        ClockFont.Future -> R.font.clock_orbitron
        ClockFont.Stencil -> R.font.clock_big_shoulders_stencil
    }
    val w = ((weight + 25) / 50 * 50).coerceIn(100, 900)
    return synchronized(families) {
        families.getOrPut(font to w) {
            FontFamily(Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w))))
        }
    }
}

/** The brush of the digits in [color]. */
internal fun clockBrush(color: ClockColor, theme: ThemeColors): Brush =
    if (color == ClockColor.Glow) Brush.linearGradient(theme.bigDigits)
    else Brush.linearGradient(color.colors.map { Color(it) })

/** The style of the digits, [size] big. */
internal fun clockTextStyle(style: ClockStyle, size: TextUnit, theme: ThemeColors): TextStyle = TextStyle(
    brush = clockBrush(style.color, theme),
    fontFamily = clockFamily(style.font, style.fontWeight),
    fontWeight = FontWeight(style.fontWeight),
    fontSize = size,
    letterSpacing = if (style.font == ClockFont.Mono || style.font == ClockFont.Future) 0.em else (-0.03).em,
    fontFeatureSettings = DIGITS,
    textAlign = TextAlign.Center,
    // without a card the digits need more shadow to stand on any wallpaper
    shadow = if (style.card) Shadow(theme.digitShadow, Offset(0f, 3f), 10f) else Shadow(Color(0x99000000), Offset(0f, 4f), 18f),
)

/**
 * The time, as big as the widget and its [style] let it be: in its font and weight,
 * stretched taller if asked (like the iPhone's lock screen clock), with the seconds
 * and the date if asked. The digits that change roll up.
 */
@Composable
fun DigitalClockWidget(
    now: Long,
    is24h: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ClockStyle = ClockStyle(),
) {
    val m = LocalMetrics.current
    val texts = remember(now / 60_000L, is24h) { clockTexts(now, is24h) }
    // the seconds go on from the time given, a tick each second
    var elapsed by remember { mutableLongStateOf(0L) }
    if (style.seconds) {
        val start = remember(now) { SystemClock.elapsedRealtime() }
        LaunchedEffect(now) {
            while (true) {
                elapsed = SystemClock.elapsedRealtime() - start
                delay(1000 - (now + elapsed) % 1000)
            }
        }
    }
    val time = if (style.seconds) {
        val shown = now + elapsed
        val t = clockTexts(shown, is24h).time
        String.format(Locale.ROOT, "%s:%02d", t, (shown / 1000) % 60)
    } else {
        texts.time
    }
    val press = modifier
        .pressable(pressedScale = 0.97f, bounce = true, onClick = onClick)
        .semantics { contentDescription = "Relógio: ${texts.time}" }
    if (style.card) {
        GlassBox(modifier = press, shape = GlassShape(m.s(28f)), style = GlassStyle.Card) {
            ClockFace(time, texts, style, Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp))
        }
    } else {
        Box(press) { ClockFace(time, texts, style, Modifier.fillMaxSize()) }
    }
}

/** The digits (and the date over them) fitted into the space there is. */
@Composable
internal fun ClockFace(time: String, texts: ClockTexts, style: ClockStyle, modifier: Modifier) {
    val theme = LocalTheme.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 4)
    val resolver = LocalFontFamilyResolver.current
    val family = clockFamily(style.font, style.fontWeight)
    val typeface = remember(family, style.fontWeight) {
        runCatching { resolver.resolve(family, FontWeight(style.fontWeight)).value as? Typeface }.getOrNull()
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val pxPerSp = density.density * density.fontScale
        // every digit measured as an 8: the size doesn't jump as the time changes
        val sample = time.map { if (it.isDigit()) '8' else it }.joinToString("")
        // how wide the digits are and how far their ink goes up and down, at 100 px
        val wide = remember(sample, family, style.font) {
            measurer.measure(sample, clockTextStyle(style, 100.sp, theme).copy(shadow = null)).size.width / (100f * pxPerSp) * 100f
        }
        val ink = remember(sample, typeface) { inkOf(sample, typeface) }
        val inkHeight = (ink[1] - ink[0]) / 100f
        val scale = style.stretchScale
        val datePx = if (style.date) (height * 0.12f).coerceIn(11 * density.density, 20 * density.density) else 0f
        val dateRoom = if (style.date) datePx * 1.75f else 0f
        val byWidth = if (wide > 0f) width * 0.94f / (wide / 100f) else height
        val byHeight = (height - dateRoom).coerceAtLeast(1f) * 0.9f / (inkHeight * scale)
        val sizePx = (min(byWidth, byHeight) * (0.45f + 0.55f * style.size)).coerceAtLeast(8f * pxPerSp)
        val digits = clockTextStyle(style, (sizePx / pxPerSp).sp, theme)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (style.date) {
                val weight = (style.fontWeight - 100).coerceAtLeast(300)
                BasicText(
                    "${texts.weekday}, ${texts.date}",
                    style = TextStyle(
                        color = theme.textSecondary,
                        fontSize = (datePx / pxPerSp).sp,
                        fontFamily = clockFamily(style.font, weight),
                        fontWeight = FontWeight(weight),
                        fontFeatureSettings = DIGITS,
                        textAlign = TextAlign.Center,
                        shadow = digits.shadow,
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.height(with(density) { (datePx * 0.35f).toDp() }))
            }
            RollingText(
                text = time,
                style = digits,
                centered = true,
                modifier = Modifier.inkFit(ink[0] * sizePx / 100f, ink[1] * sizePx / 100f, scale),
            )
        }
    }
}

/** Digits all of one height and one width, so they line up and don't shift as they roll. */
private const val DIGITS = "lnum, tnum"

/** How far the ink of [text] goes above (negative) and below its baseline, at 100 px. */
private fun inkOf(text: String, typeface: Typeface?): FloatArray {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 100f
        if (typeface != null) this.typeface = typeface
        fontFeatureSettings = DIGITS
    }
    val bounds = Rect()
    runCatching { paint.getTextBounds(text, 0, text.length, bounds) }
    // nothing measured (no font): the usual height of digits
    return if (bounds.height() > 0) floatArrayOf(bounds.top.toFloat(), bounds.bottom.toFloat()) else floatArrayOf(-72f, 0f)
}

/**
 * Takes the room of the ink of the text only ([top] and [bottom] px from its
 * baseline), drawn [scale] times taller around its middle: the digits are centered by
 * what is seen, not by the line they sit in.
 */
private fun Modifier.inkFit(top: Float, bottom: Float, scale: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val baseline = placeable[FirstBaseline].takeIf { it != AlignmentLine.Unspecified }?.toFloat() ?: (placeable.height * 0.8f)
    val inkTop = baseline + top
    val inkBottom = baseline + bottom
    val h = ((inkBottom - inkTop) * scale).roundToInt().coerceAtLeast(1)
    val middle = (inkTop + inkBottom) / 2f
    layout(placeable.width, h) {
        placeable.placeWithLayer(0, (h / 2f - middle).roundToInt()) {
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, (middle / placeable.height.coerceAtLeast(1)).coerceIn(0f, 1f))
        }
    }
}
