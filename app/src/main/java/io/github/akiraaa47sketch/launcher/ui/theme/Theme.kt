package io.github.akiraaa47sketch.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import io.github.akiraaa47sketch.launcher.R
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** The colours of the original (purple) look. [ThemeColors] shifts them to other hues. */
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
    val Destructive = Color(0xFFFF9DB5)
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

/** Oklab: a colour space where turning the hue keeps the perceived lightness. */
object OkLab {
    private fun toLinear(c: Float) = if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    private fun toGamma(c: Float) = if (c <= 0.0031308f) 12.92f * c else 1.055f * c.pow(1f / 2.4f) - 0.055f

    /** sRGB (0..1) to L, a, b. */
    fun fromRgb(r: Float, g: Float, b: Float, out: FloatArray) {
        val lr = toLinear(r)
        val lg = toLinear(g)
        val lb = toLinear(b)
        val l = cbrt(0.4122214708f * lr + 0.5363325363f * lg + 0.0514459929f * lb)
        val m = cbrt(0.2119034982f * lr + 0.6806995451f * lg + 0.1073969566f * lb)
        val s = cbrt(0.0883024619f * lr + 0.2817188376f * lg + 0.6299787005f * lb)
        out[0] = 0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s
        out[1] = 1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s
        out[2] = 0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s
    }

    /** L, a, b to linear-light RGB (may fall outside 0..1). */
    private fun toLinearRgb(lab0: Float, a: Float, b: Float, out: FloatArray) {
        val l = lab0 + 0.3963377774f * a + 0.2158037573f * b
        val m = lab0 - 0.1055613458f * a - 0.0638541728f * b
        val s = lab0 - 0.0894841775f * a - 1.2914855480f * b
        val l3 = l * l * l
        val m3 = m * m * m
        val s3 = s * s * s
        out[0] = 4.0767416621f * l3 - 3.3077115913f * m3 + 0.2309699292f * s3
        out[1] = -1.2684380046f * l3 + 2.6097574011f * m3 - 0.3413193965f * s3
        out[2] = -0.0041960863f * l3 - 0.7034186147f * m3 + 1.7076147010f * s3
    }

    private fun inGamut(c: FloatArray) = c.all { it >= -0.0005f && it <= 1.0005f }

    /**
     * Back to sRGB (0..1). Colours the screen can't show lose chroma (not
     * lightness or hue) until they fit.
     */
    fun toRgb(lab0: Float, a: Float, b: Float, out: FloatArray) {
        toLinearRgb(lab0, a, b, out)
        if (!inGamut(out)) {
            var lo = 0f
            var hi = 1f
            repeat(14) {
                val k = (lo + hi) / 2f
                toLinearRgb(lab0, a * k, b * k, out)
                if (inGamut(out)) lo = k else hi = k
            }
            toLinearRgb(lab0, a * lo, b * lo, out)
        }
        for (i in 0..2) out[i] = toGamma(out[i].coerceIn(0f, 1f)).coerceIn(0f, 1f)
    }
}

/** Turns the hue (degrees, in Oklab) and scales the colourfulness of colours. */
@Immutable
data class HueShift(val degrees: Float = 0f, val saturation: Float = 1f) {

    val isIdentity: Boolean get() = degrees == 0f && saturation == 1f

    operator fun invoke(color: Color): Color {
        if (isIdentity) return color
        val lab = FloatArray(3)
        OkLab.fromRgb(color.red, color.green, color.blue, lab)
        val chroma = sqrt(lab[1] * lab[1] + lab[2] * lab[2]) * saturation
        val hue = atan2(lab[2], lab[1]) + Math.toRadians(degrees.toDouble()).toFloat()
        val rgb = FloatArray(3)
        OkLab.toRgb(lab[0], chroma * cos(hue), chroma * sin(hue), rgb)
        return Color(rgb[0], rgb[1], rgb[2], color.alpha)
    }

    companion object {
        val None = HueShift()
    }
}

/** Every themed colour of the launcher, for one [HueShift]. */
@Immutable
class ThemeColors(val shift: HueShift = HueShift.None) {
    operator fun invoke(color: Color): Color = shift(color)

    val background = shift(Palette.Background)
    val textPrimary = shift(Palette.TextPrimary)
    val textSecondary = shift(Palette.TextSecondary)
    val textMuted = shift(Palette.TextMuted)
    val icon = shift(Palette.Icon)
    val violet = shift(Palette.Violet)
    val violetLight = shift(Palette.VioletLight)
    val violetDeep = shift(Palette.VioletDeep)
    val lavender = shift(Palette.Lavender)
    val divider = shift(Palette.Divider)
    val track = Palette.Track
    val scrim = Palette.Scrim
    val destructive = Palette.Destructive

    val bigDigits = listOf(Color(0xFFFDFBFF), Color(0xFFE6DAFC), Color(0xFFC2A9F1)).map(shift::invoke)
    val digitShadow = shift(Color(0x66140728))
    val ring = listOf(Color(0xFFA47CFA), Color(0xFF8A57F3), Color(0xFF7B45EE)).map(shift::invoke)
    val progress = listOf(Color(0xFF9A6BF7), Color(0xFFC9B0FB)).map(shift::invoke)
    val playButton = listOf(Color(0xFFE2D4FA), Color(0xFFBFA5E6)).map(shift::invoke)
    val playIcon = shift(Color(0xFF1A0E33))
    val badge = shift(Color(0xFF9A4EF2))
    /** The colour of the themed app icons. */
    val themedIcon = shift(Color(0xFFCDB6FF))
    val albumPlaceholder = listOf(Color(0xFF3B1E73), Color(0xFF160B2C)).map(shift::invoke)
    val switchOn = listOf(Color(0xFF8B5CF6), Color(0xFFB794FF)).map(shift::invoke)
    val button = listOf(Color(0xFF7C3AED), Color(0xFFA78BFA)).map(shift::invoke)

    // glass
    val rimViolet = shift(Color(0xFFB98CFF))
    val rimLavender = shift(Color(0xFFD9C8FF))
    val rimWhite = shift(Color(0xFFF4EEFF))
    val sheen = shift(Color(0xFFE2D4FF))
    val topLight = shift(Color(0xFFA27FEA))
    /** What the light of the wallpaper adds to the edges (an RGB offset, 0..255). */
    val rimLift = shift(Color(34, 22, 54))
    val glowLift = shift(Color(66, 46, 98))

    /** Turns any app icon into a badge in the theme colour (Spotify → violet disc). */
    val badgeTint: ColorFilter = run {
        val dark = shift(Color(40, 14, 90))
        val bright = shift(Color(169, 75, 255))
        val gain = 1.65f
        val luma = floatArrayOf(0.299f, 0.587f, 0.114f)
        val darkRgb = floatArrayOf(dark.red * 255f, dark.green * 255f, dark.blue * 255f)
        val brightRgb = floatArrayOf(bright.red * 255f, bright.green * 255f, bright.blue * 255f)
        val values = FloatArray(20)
        for (c in 0..2) {
            val k = gain * (brightRgb[c] - darkRgb[c]) / 255f
            values[c * 5 + 0] = luma[0] * k
            values[c * 5 + 1] = luma[1] * k
            values[c * 5 + 2] = luma[2] * k
            values[c * 5 + 4] = darkRgb[c]
        }
        values[18] = 1f
        ColorFilter.colorMatrix(ColorMatrix(values))
    }

    override fun equals(other: Any?) = other is ThemeColors && other.shift == shift
    override fun hashCode() = shift.hashCode()
}

val LocalTheme = staticCompositionLocalOf { ThemeColors() }
