package io.github.akiraaa47sketch.launcher.data

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.min

/**
 * The colours of a cover, as ARGB: what the music player is painted with.
 *
 * [deep] and [deep2] are the background (dark enough for white text on them), [accent]
 * the liveliest colour of the cover made light (the progress, the play button) and
 * [onAccent] what is drawn on the accent (the icon of the play button).
 */
@Immutable
data class CoverColors(val deep: Int, val deep2: Int, val accent: Int, val onAccent: Int)

/** Reads the colours of a cover. */
object CoverPalette {
    /** The cover is read at this size: enough for its colours, and quick. */
    private const val SAMPLE = 24

    /** Hue buckets of 15°. */
    private const val BUCKETS = 24

    fun of(bitmap: Bitmap): CoverColors? = runCatching {
        var source = bitmap
        if (source.config == Bitmap.Config.HARDWARE) source = source.copy(Bitmap.Config.ARGB_8888, false)
        val small = Bitmap.createScaledBitmap(source, SAMPLE, SAMPLE, true)
        val pixels = IntArray(SAMPLE * SAMPLE)
        small.getPixels(pixels, 0, SAMPLE, 0, 0, SAMPLE, SAMPLE)
        of(pixels)
    }.getOrNull()

    /**
     * The colours of a cover from its pixels: the hue most of it has makes the
     * background (and a second hue, if it has one, the other end of the gradient);
     * the liveliest pixel makes the accent. A grey cover gives grey and white.
     */
    fun of(pixels: IntArray): CoverColors? {
        if (pixels.isEmpty()) return null
        val hsv = FloatArray(3)
        val weight = FloatArray(BUCKETS)
        val red = FloatArray(BUCKETS)
        val green = FloatArray(BUCKETS)
        val blue = FloatArray(BUCKETS)
        var allR = 0f
        var allG = 0f
        var allB = 0f
        var colourful = 0
        var bestScore = 0f
        var best = 0
        for (c in pixels) {
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            allR += r
            allG += g
            allB += b
            rgbToHsv(r, g, b, hsv)
            val s = hsv[1]
            val v = hsv[2]
            if (s > 0.2f && v > 0.15f) {
                val i = (hsv[0] / (360f / BUCKETS)).toInt().coerceIn(0, BUCKETS - 1)
                // the livelier a pixel, the more it counts
                val w = 0.5f + s
                weight[i] += w
                red[i] += r * w
                green[i] += g * w
                blue[i] += b * w
                colourful++
            }
            val score = s * v * (0.4f + v)
            if (score > bestScore) {
                bestScore = score
                best = c
            }
        }
        // each hue with half of its neighbours: a colour across two buckets still wins
        val smooth = FloatArray(BUCKETS) { i ->
            weight[i] + 0.5f * (weight[(i + BUCKETS - 1) % BUCKETS] + weight[(i + 1) % BUCKETS])
        }
        val main = smooth.indices.maxByOrNull { smooth[it] } ?: 0
        val n = pixels.size.toFloat()

        fun average(i: Int): Int {
            var r = 0f
            var g = 0f
            var b = 0f
            var w = 0f
            for (k in -1..1) {
                val j = (i + k + BUCKETS) % BUCKETS
                r += red[j]
                g += green[j]
                b += blue[j]
                w += weight[j]
            }
            if (w <= 0f) return rgb(allR / n, allG / n, allB / n)
            return rgb(r / w, g / w, b / w)
        }

        val colourfulCover = colourful >= n * 0.08f && smooth[main] > 0f
        val base = if (colourfulCover) average(main) else rgb(allR / n, allG / n, allB / n)
        // a second colour: another hue (45° away or more) with a fair part of the cover
        val second = if (colourfulCover) {
            smooth.indices
                .filter { hueDistance(it, main) >= 3 && smooth[it] >= smooth[main] * 0.35f }
                .maxByOrNull { smooth[it] }
                ?.let(::average)
        } else {
            null
        }

        val deep = tone(base, minValue = 0.2f, maxValue = 0.3f, maxSaturation = 0.7f)
        val deep2 = tone(second ?: shiftHue(base, 24f), minValue = 0.1f, maxValue = 0.17f, maxSaturation = 0.75f)
        val accent = if (bestScore >= 0.06f) {
            lift(best, minSaturation = 0.35f, maxSaturation = 0.75f)
        } else {
            // a grey cover: almost white, with a touch of its colour
            lift(base, minSaturation = 0f, maxSaturation = 0.18f)
        }
        rgbToHsv(accent, hsv)
        val onAccent = hsvToRgb(hsv[0], if (hsv[1] > 0.2f) 0.6f else 0.08f, 0.15f)
        return CoverColors(deep, deep2, accent, onAccent)
    }

    private fun hueDistance(a: Int, b: Int): Int {
        val d = abs(a - b)
        return min(d, BUCKETS - d)
    }

    /** [c] made dark: its brightness put between [minValue] and [maxValue]. */
    private fun tone(c: Int, minValue: Float, maxValue: Float, maxSaturation: Float): Int {
        val hsv = FloatArray(3)
        rgbToHsv(c, hsv)
        val v = minValue + (maxValue - minValue) * hsv[2]
        return hsvToRgb(hsv[0], hsv[1].coerceAtMost(maxSaturation), v)
    }

    /** [c] made light, for things drawn on the dark background. */
    private fun lift(c: Int, minSaturation: Float, maxSaturation: Float): Int {
        val hsv = FloatArray(3)
        rgbToHsv(c, hsv)
        return hsvToRgb(hsv[0], hsv[1].coerceIn(minSaturation, maxSaturation), hsv[2].coerceAtLeast(0.92f))
    }

    private fun shiftHue(c: Int, degrees: Float): Int {
        val hsv = FloatArray(3)
        rgbToHsv(c, hsv)
        return hsvToRgb((hsv[0] + degrees + 360f) % 360f, hsv[1], hsv[2])
    }

    private fun rgb(r: Float, g: Float, b: Float): Int =
        (0xFF shl 24) or (r.toInt().coerceIn(0, 255) shl 16) or (g.toInt().coerceIn(0, 255) shl 8) or b.toInt().coerceIn(0, 255)

    private fun rgbToHsv(c: Int, out: FloatArray) = rgbToHsv((c shr 16) and 0xFF, (c shr 8) and 0xFF, c and 0xFF, out)

    /** Like android.graphics.Color.colorToHSV, without Android (so it runs anywhere). */
    internal fun rgbToHsv(r: Int, g: Int, b: Int, out: FloatArray) {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val d = max - min
        val h = when {
            d == 0f -> 0f
            max == rf -> 60f * (((gf - bf) / d) % 6f)
            max == gf -> 60f * ((bf - rf) / d + 2f)
            else -> 60f * ((rf - gf) / d + 4f)
        }
        out[0] = (h + 360f) % 360f
        out[1] = if (max == 0f) 0f else d / max
        out[2] = max
    }

    internal fun hsvToRgb(h: Float, s: Float, v: Float): Int {
        val c = v * s
        val hh = ((h % 360f) + 360f) % 360f / 60f
        val x = c * (1f - abs(hh % 2f - 1f))
        val (r, g, b) = when (hh.toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val m = v - c
        return rgb((r + m) * 255f + 0.5f, (g + m) * 255f + 0.5f, (b + m) * 255f + 0.5f)
    }
}
