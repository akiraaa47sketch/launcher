package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import io.github.akiraaa47sketch.launcher.data.ClockColor
import io.github.akiraaa47sketch.launcher.data.ClockFont
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.data.WidgetLook
import io.github.akiraaa47sketch.launcher.data.WidgetTint
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.glass.LocalGlassEngine
import io.github.akiraaa47sketch.launcher.ui.theme.HueShift
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.OkLab
import io.github.akiraaa47sketch.launcher.ui.theme.Palette
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlin.math.atan2

/** The look of the widget being drawn (each widget gets its own, see [StyledWidget]). */
val LocalWidgetLook = staticCompositionLocalOf { WidgetLook() }

/** The shadow of texts standing right on the wallpaper, with no card behind them. */
private val BareShadow = Shadow(Color(0x99000000), Offset(0f, 2f), 10f)

/** The shadow of big numbers with no card behind them. */
private val BareDigitShadow = Shadow(Color(0x99000000), Offset(0f, 4f), 18f)

/**
 * Draws [content] in [look]: the theme turned to its colour (the texts, the icons, the
 * rings and the rim of its glass), its glass as clear as asked, its font.
 */
@Composable
fun StyledWidget(look: WidgetLook, content: @Composable () -> Unit) {
    val base = LocalTheme.current
    val theme = remember(base, look.tint) { look.tint.shift?.let { ThemeColors(it) } ?: base }
    val engine = LocalGlassEngine.current
    val glass = remember(engine, theme, look.glass) {
        engine.withTheme(theme).let { e -> look.glass?.let(e::withBody) ?: e }
    }
    CompositionLocalProvider(
        LocalTheme provides theme,
        LocalGlassEngine provides glass,
        LocalWidgetLook provides look,
        content = content,
    )
}

/** Whether the part [key] of the widget [kind] being drawn shows. */
@Composable
@ReadOnlyComposable
internal fun shows(kind: WidgetKind, key: String): Boolean = LocalWidgetLook.current.shows(kind, key)

/** [style] in the font (and weight) of the widget's look. */
internal fun WidgetLook.styled(style: TextStyle): TextStyle {
    if (font == ClockFont.Classic && weight == null) return style
    val w = fontWeight(style.fontWeight?.weight ?: 400)
    return style.copy(fontFamily = clockFamily(font, w), fontWeight = FontWeight(w))
}

/**
 * A text of a widget: [textStyle] in the font of its look, with a shadow when it stands
 * right on the wallpaper (no card).
 */
@Composable
@ReadOnlyComposable
internal fun wText(
    size: TextUnit,
    color: Color = Palette.TextPrimary,
    weight: FontWeight = FontWeight.Normal,
    shadow: Shadow? = null,
): TextStyle {
    val look = LocalWidgetLook.current
    return look.styled(textStyle(size, color, weight, shadow ?: if (!look.card) BareShadow else null))
}

/** The big numbers of a widget ([base] as designed): in the font and the colour of its look. */
@Composable
@ReadOnlyComposable
internal fun wNumber(base: TextStyle): TextStyle {
    val look = LocalWidgetLook.current
    val theme = LocalTheme.current
    var style = look.styled(base)
    if (look.digits != ClockColor.Glow) style = style.merge(TextStyle(brush = clockBrush(look.digits, theme)))
    if (!look.card) style = style.copy(shadow = BareDigitShadow)
    return style
}

/** The big numbers' own colour when one was chosen, else [designed]. */
@Composable
@ReadOnlyComposable
internal fun numberColors(designed: List<Color>): List<Color> {
    val digits = LocalWidgetLook.current.digits
    return if (digits == ClockColor.Glow) designed else digits.colors.map { Color(it) }
}

/** A colour of a widget's own (the timer's orange, the water's blue) turned to the widget's colour. */
@Composable
@ReadOnlyComposable
internal fun tinted(color: Color): Color = LocalWidgetLook.current.tint.recolor(color)

/** [color] with the hue of this tint (its lightness kept); as it is for [WidgetTint.Theme]. */
fun WidgetTint.recolor(color: Color): Color {
    if (this == WidgetTint.Theme) return color
    if (this == WidgetTint.Neutral) return HueShift(0f, 0.12f)(color)
    val target = hue ?: return color
    val lab = FloatArray(3)
    OkLab.fromRgb(color.red, color.green, color.blue, lab)
    val own = Math.toDegrees(atan2(lab[2], lab[1]).toDouble()).toFloat()
    return HueShift(target - own, 1f)(color)
}

/**
 * The card of a widget: glass, or nothing at all when its look has no card (the
 * content right on the wallpaper).
 */
@Composable
internal fun WidgetCard(
    modifier: Modifier,
    shape: GlassShape,
    style: GlassStyle = GlassStyle.Card,
    contentAlignment: Alignment = Alignment.TopStart,
    bloom: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    if (LocalWidgetLook.current.card) {
        GlassBox(modifier = modifier, shape = shape, style = style, contentAlignment = contentAlignment, bloom = bloom, content = content)
    } else {
        Box(modifier, contentAlignment = contentAlignment, content = content)
    }
}
