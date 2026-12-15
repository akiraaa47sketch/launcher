package io.github.akiraaa47sketch.launcher.data

import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import io.github.akiraaa47sketch.launcher.R
import io.github.akiraaa47sketch.launcher.ui.theme.HueShift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class WallpaperToneTest {

    private fun solid(r: Int, g: Int, b: Int) = IntArray(64 * 64) { (0xFF shl 24) or (r shl 16) or (g shl 8) or b }

    @Test
    fun originalWallpaperKeepsTheOriginalColours() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val options = BitmapFactory.Options().apply { inScaled = false }
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.wallpaper_default, options)
        val tone = WallpaperTone.analyze(bitmap)
        assertEquals(HueShift.None, tone.shift())
        assertEquals(0f, tone.glassDarkening)
    }

    @Test
    fun hueFollowsTheWallpaper() {
        val green = WallpaperTone.analyze(solid(40, 160, 70))
        val blue = WallpaperTone.analyze(solid(30, 80, 200))
        val orange = WallpaperTone.analyze(solid(230, 130, 40))
        // Oklab hues: green ≈ 145°, blue ≈ 260°, orange ≈ 60°
        assertTrue("green ${green.hue}", abs(green.hue - 145f) < 15f)
        assertTrue("blue ${blue.hue}", abs(blue.hue - 262f) < 15f)
        assertTrue("orange ${orange.hue}", abs(orange.hue - 60f) < 15f)
    }

    @Test
    fun greyWallpaperGivesAQuietTheme() {
        val grey = WallpaperTone.analyze(solid(120, 120, 120))
        assertEquals(0.1f, grey.shift().saturation, 0.001f)
    }

    @Test
    fun lightWallpaperDarkensTheGlass() {
        assertTrue(WallpaperTone.analyze(solid(235, 235, 240)).glassDarkening > 0.3f)
        assertEquals(0f, WallpaperTone.analyze(solid(30, 20, 50)).glassDarkening)
    }
}
