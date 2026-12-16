package io.github.akiraaa47sketch.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The colours the music player takes from a cover. */
class CoverPaletteTest {

    private fun hsv(c: Int): FloatArray =
        FloatArray(3).also { CoverPalette.rgbToHsv((c shr 16) and 0xFF, (c shr 8) and 0xFF, c and 0xFF, it) }

    private fun hueGap(a: Float, b: Float): Float {
        val d = kotlin.math.abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }

    private fun cover(vararg parts: Pair<Int, Int>): IntArray =
        parts.flatMap { (color, count) -> List(count) { color } }.toIntArray()

    @Test
    fun aRedCoverMakesADarkRedCardWithALightRedAccent() {
        val colors = assertNotNullColors(CoverPalette.of(cover(0xFFD02020.toInt() to 500, 0xFF101010.toInt() to 76)))
        val deep = hsv(colors.deep)
        val accent = hsv(colors.accent)
        assertTrue("red background, got hue ${deep[0]}", hueGap(deep[0], 0f) < 20f)
        assertTrue("dark background, got ${deep[2]}", deep[2] in 0.18f..0.32f)
        assertTrue("red accent, got hue ${accent[0]}", hueGap(accent[0], 0f) < 20f)
        assertTrue("light accent, got ${accent[2]}", accent[2] >= 0.9f)
        assertTrue("dark icon on the accent", hsv(colors.onAccent)[2] < 0.2f)
    }

    @Test
    fun aSecondColourMakesTheOtherEndOfTheGradient() {
        val colors = assertNotNullColors(
            CoverPalette.of(cover(0xFF2050E0.toInt() to 360, 0xFFE0A020.toInt() to 216)),
        )
        assertTrue("blue background", hueGap(hsv(colors.deep)[0], 225f) < 20f)
        assertTrue("orange other end", hueGap(hsv(colors.deep2)[0], 40f) < 20f)
        assertTrue("the other end is darker", hsv(colors.deep2)[2] < hsv(colors.deep)[2])
    }

    @Test
    fun aGreyCoverStaysGrey() {
        val colors = assertNotNullColors(CoverPalette.of(cover(0xFF808080.toInt() to 300, 0xFFE0E0E0.toInt() to 276)))
        assertTrue(hsv(colors.deep)[1] < 0.05f)
        val accent = hsv(colors.accent)
        assertTrue(accent[1] < 0.2f && accent[2] >= 0.9f)
    }

    @Test
    fun noPixelsNoColours() {
        assertNull(CoverPalette.of(IntArray(0)))
    }

    @Test
    fun hsvRoundTrip() {
        for (c in listOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF336699.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt())) {
            val h = hsv(c)
            assertEquals(c, CoverPalette.hsvToRgb(h[0], h[1], h[2]))
        }
    }

    private fun assertNotNullColors(colors: CoverColors?): CoverColors {
        assertNotNull(colors)
        return colors!!
    }
}
