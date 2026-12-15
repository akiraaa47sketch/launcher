package io.github.akiraaa47sketch.launcher.util

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.roundToInt

/** A small, dependency free blur: downscale, then three box blur passes (≈ gaussian). */
object Blur {

    fun blurred(source: Bitmap, targetWidth: Int = 270, radius: Int = 6, passes: Int = 3): Bitmap {
        val w = targetWidth.coerceAtMost(source.width)
        val h = max(1, (source.height * (w.toFloat() / source.width)).roundToInt())
        val small = Bitmap.createScaledBitmap(source, w, h, true)
        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small !== source) small.recycle()

        val r = IntArray(w * h)
        val g = IntArray(w * h)
        val b = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            r[i] = (c shr 16) and 0xFF
            g[i] = (c shr 8) and 0xFF
            b[i] = c and 0xFF
        }
        val tmp = IntArray(w * h)
        repeat(passes) {
            for (channel in arrayOf(r, g, b)) {
                horizontal(channel, tmp, w, h, radius)
                vertical(tmp, channel, w, h, radius)
            }
        }
        for (i in pixels.indices) {
            pixels[i] = (0xFF shl 24) or (r[i] shl 16) or (g[i] shl 8) or b[i]
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun horizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = 2 * r + 1
        for (y in 0 until h) {
            val row = y * w
            var sum = 0
            for (i in -r..r) sum += src[row + i.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                dst[row + x] = (sum + r) / div
                sum += src[row + (x + r + 1).coerceAtMost(w - 1)] - src[row + (x - r).coerceAtLeast(0)]
            }
        }
    }

    private fun vertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = 2 * r + 1
        for (x in 0 until w) {
            var sum = 0
            for (i in -r..r) sum += src[i.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                dst[y * w + x] = (sum + r) / div
                sum += src[(y + r + 1).coerceAtMost(h - 1) * w + x] - src[(y - r).coerceAtLeast(0) * w + x]
            }
        }
    }
}
