package io.github.akiraaa47sketch.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import io.github.akiraaa47sketch.launcher.R

object Palette {
    val Background = Color(0xFF0B0714)
    val TextPrimary = Color(0xFFF4EFFF)
    val TextSecondary = Color(0xFFC3B2EA)
    val TextMuted = Color(0xFFA596C7)
    val Icon = Color(0xFFCDBCF3)
    val Violet = Color(0xFF8B5CF6)
    val VioletLight = Color(0xFFA78BFA)
    val VioletDeep = Color(0xFF6D28D9)
    val Lavender = Color(0xFFDCCEF9)
    val Divider = Color(0x45C9B6F2)
    val Track = Color(0x26FFFFFF)
    val Scrim = Color(0x99000000)
}

val Roboto = FontFamily(
    Font(R.font.roboto_regular, FontWeight.Normal),
    Font(R.font.roboto_medium, FontWeight.Medium),
    Font(R.font.roboto_bold, FontWeight.Bold),
)

val LabelShadow = Shadow(color = Color(0xAA000000), offset = Offset(0f, 2f), blurRadius = 6f)

/** A text size that follows the layout (in dp) and not the system font scale. */
@Composable
@ReadOnlyComposable
fun Dp.textSize(): TextUnit = with(LocalDensity.current) { this@textSize.toSp() }

fun textStyle(
    size: TextUnit,
    color: Color = Palette.TextPrimary,
    weight: FontWeight = FontWeight.Normal,
    shadow: Shadow? = null,
) = TextStyle(
    fontFamily = Roboto,
    fontSize = size,
    fontWeight = weight,
    color = color,
    shadow = shadow,
)
