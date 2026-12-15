package io.github.akiraaa47sketch.launcher.data

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import io.github.akiraaa47sketch.launcher.ui.theme.HueShift
import io.github.akiraaa47sketch.launcher.ui.theme.OkLab
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The main colour of a wallpaper, in Oklab: [hue] (degrees) of its most
 * colourful part, how colourful it is overall ([chroma], root mean square)
 * and how light it is on average ([lightness], 0..1).
 */
@Immutable
data class WallpaperTone(val hue: Float, val chroma: Float, val lightness: Float) {

    /**
     * Turns the original purple theme towards this wallpaper. Wallpapers close to
     * the original (the same picture saved again, say) keep the original colours.
     */
    fun shift(): HueShift {
        val degrees = wrapDegrees(hue - Reference.hue)
        val saturation = (chroma / Reference.chroma).coerceIn(0.1f, 1.25f)
        return HueShift(
            degrees = if (abs(degrees) < 3f) 0f else degrees,
            saturation = if (abs(saturation - 1f) < 0.06f) 1f else saturation,
        )
    }

    /**
     * How much the glass is darkened so white text stays readable on light
     * wallpapers (0 on dark ones).
     */
    val glassDarkening: Float get() = ((lightness - 0.62f) / 0.38f).coerceIn(0f, 1f) * 0.45f

    companion object {
        /** The tone of the original purple wallpaper: its theme is not shifted. */
        val Reference = WallpaperTone(hue = 293.43677f, chroma = 0.09460394f, lightness = 0.18447189f)

        private const val BINS = 36

        fun analyze(bitmap: Bitmap): WallpaperTone {
            val w = 64.coerceAtMost(bitmap.width)
            val h = max(1, (bitmap.height * w.toFloat() / bitmap.width).roundToInt())
            val small = if (w == bitmap.width && h == bitmap.height) bitmap
            else Bitmap.createScaledBitmap(bitmap, w, h, true)
            val pixels = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)
            if (small !== bitmap) small.recycle()
            return analyze(pixels)
        }

        fun analyze(pixels: IntArray): WallpaperTone {
            val n = pixels.size
            if (n == 0) return Reference
            val lab = FloatArray(3)
            val hues = FloatArray(n)
            val weights = FloatArray(n)
            val histogram = FloatArray(BINS)
            var sumL = 0.0
            var sumC2 = 0.0
            for (i in 0 until n) {
                val c = pixels[i]
                OkLab.fromRgb(((c shr 16) and 0xFF) / 255f, ((c shr 8) and 0xFF) / 255f, (c and 0xFF) / 255f, lab)
                val chroma = sqrt(lab[1] * lab[1] + lab[2] * lab[2])
                var hue = Math.toDegrees(atan2(lab[2], lab[1]).toDouble()).toFloat()
                if (hue < 0f) hue += 360f
                hues[i] = hue
                // vivid pixels decide the hue
                weights[i] = chroma * chroma
                histogram[(hue / (360f / BINS)).toInt().coerceIn(0, BINS - 1)] += weights[i]
                sumL += lab[0]
                sumC2 += chroma * chroma
            }
            // the strongest hue, smoothed over its neighbours
            var peak = 0
            var best = -1f
            for (b in 0 until BINS) {
                var v = 0f
                for (k in -2..2) v += histogram[(b + k + BINS) % BINS] * (3 - abs(k))
                if (v > best) {
                    best = v
                    peak = b
                }
            }
            val center = (peak + 0.5f) * (360f / BINS)
            // circular mean of the hues around that peak
            var x = 0.0
            var y = 0.0
            for (i in 0 until n) {
                var d = hues[i] - center
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                if (abs(d) <= 35f) {
                    val r = Math.toRadians(hues[i].toDouble())
                    x += cos(r) * weights[i]
                    y += sin(r) * weights[i]
                }
            }
            var hue = if (x == 0.0 && y == 0.0) center
            else Math.toDegrees(atan2(y, x)).toFloat()
            if (hue < 0f) hue += 360f
            return WallpaperTone(
                hue = hue,
                chroma = sqrt(sumC2 / n).toFloat(),
                lightness = (sumL / n).toFloat(),
            )
        }
    }
}
