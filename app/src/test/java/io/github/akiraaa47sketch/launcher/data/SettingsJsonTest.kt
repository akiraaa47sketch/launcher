package io.github.akiraaa47sketch.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The settings that came with double tap to lock and the arranged library. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsJsonTest {

    @Test
    fun doubleTapToLockIsOnUnlessTurnedOff() {
        assertTrue(LauncherSettings().doubleTapLock)
        assertTrue(LauncherSettings.fromJson("{}").doubleTapLock)
        val off = LauncherSettings(doubleTapLock = false)
        assertFalse(LauncherSettings.fromJson(off.toJson()).doubleTapLock)
    }

    @Test
    fun theOrderOfTheLibraryIsKept() {
        assertEquals(emptyList<String>(), LauncherSettings.fromJson("{}").libraryOrder)
        val arranged = LauncherSettings(libraryOrder = listOf("Games", AppLibrary.SUGGESTIONS, "Social"))
        assertEquals(arranged.libraryOrder, LauncherSettings.fromJson(arranged.toJson()).libraryOrder)
        // repeated and empty ids are dropped
        val messy = """{"libraryOrder":["Games","","Games","Social"]}"""
        assertEquals(listOf("Games", "Social"), LauncherSettings.fromJson(messy).libraryOrder)
    }

    @Test
    fun theTransparencyAndTheOpeningAreKept() {
        val d = LauncherSettings.fromJson("{}")
        assertEquals(0.5f, d.homeGlass)
        assertEquals(0.5f, d.drawerGlass)
        assertEquals(OpenEffect.Dive, d.openEffect)
        val changed = LauncherSettings(homeGlass = 0.1f, drawerGlass = 0.9f, openEffect = OpenEffect.Reveal)
        val read = LauncherSettings.fromJson(changed.toJson())
        assertEquals(0.1f, read.homeGlass, 0.001f)
        assertEquals(0.9f, read.drawerGlass, 0.001f)
        assertEquals(OpenEffect.Reveal, read.openEffect)
        // out of range and unknown values fall back
        val odd = LauncherSettings.fromJson("""{"homeGlass":3,"openEffect":"Spin"}""")
        assertEquals(1f, odd.homeGlass)
        assertEquals(OpenEffect.Dive, odd.openEffect)
    }

    @Test
    fun lyricsStayOffUntilTurnedOn() {
        val d = LauncherSettings.fromJson("{}")
        assertFalse(d.lyricsOnline)
        assertTrue(d.liveWidgets)
        val read = LauncherSettings.fromJson(LauncherSettings(lyricsOnline = true, liveWidgets = false).toJson())
        assertTrue(read.lyricsOnline)
        assertFalse(read.liveWidgets)
    }

    @Test
    fun theLookOfAClockIsKept() {
        assertEquals(ClockStyle(), ClockStyle.fromJson(""))
        assertEquals(ClockStyle(), ClockStyle.fromJson("{broken"))
        val style = ClockStyle(
            font = ClockFont.Tall, weight = 0.9f, size = 0.3f, stretch = 1f,
            color = ClockColor.Sunset, seconds = true, date = true, card = false,
        )
        assertEquals(style, ClockStyle.fromJson(style.toJson()))
        assertEquals(900, ClockStyle(weight = 1f).fontWeight)
        assertEquals(100, ClockStyle(weight = 0f).fontWeight)
        // a clock keeps its look in the layout of the home screen
        val layout = HomeLayout.build(favorites = emptyList(), dock = emptyList(), appPages = emptyList(), labels = emptyMap())
        val (id, withId) = layout.newId()
        val styled = withId.withNewRow(0, WidgetItem.BuiltIn(id, WidgetKind.DigitalClock), 110f).withStyle(id, style.toJson())
        val read = HomeLayout.fromJson(styled.toJson())!!
        assertEquals(style, ClockStyle.fromJson((read.item(id) as WidgetItem.BuiltIn).style))
    }
}
