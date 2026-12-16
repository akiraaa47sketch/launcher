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
}
