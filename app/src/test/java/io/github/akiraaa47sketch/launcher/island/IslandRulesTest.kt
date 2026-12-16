package io.github.akiraaa47sketch.launcher.island

import io.github.akiraaa47sketch.launcher.data.MediaState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What the island chooses to show, from everything going on. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IslandRulesTest {

    private val song = MediaState(hasAccess = true, active = true, title = "My Own Summer", artist = "Deftones", isPlaying = true)

    private fun note(key: String, kind: LiveKind, postedAt: Long = 0) = LiveNote(key, "app", kind, key, postedAt = postedAt)

    @Test
    fun callsFirstThenDirectionsTimersMusicAndStopwatches() {
        val stopwatch = note("stopwatch", LiveKind.Stopwatch)
        val oldTimer = note("old timer", LiveKind.Timer, postedAt = 1)
        val newTimer = note("new timer", LiveKind.Timer, postedAt = 2)
        val directions = note("directions", LiveKind.Navigation)
        val call = note("call", LiveKind.Call)
        val ringing = note("ringing", LiveKind.Ringing)
        val lives = IslandRules.lives(song, listOf(stopwatch, oldTimer, newTimer, directions, call, ringing))
        assertEquals(
            listOf("ringing", "call", "directions", "new timer", "old timer", Live.MUSIC, "stopwatch"),
            lives.map { it.id },
        )
        assertEquals(listOf(Live.MUSIC), IslandRules.lives(song, emptyList()).map { it.id })
        assertTrue(IslandRules.lives(null, emptyList()).isEmpty())
    }

    @Test
    fun whatTheUserOpenedThenAlertsThenTheFirstThing() {
        val timer = note("timer", LiveKind.Timer)
        val music = Live.Music(song)
        val lives = listOf(Live.Note(timer), music)
        val alert = IslandShow.Alert(IslandAlert.Charging(76), 1)
        assertEquals(IslandShow.Hidden, IslandRules.show(emptyList(), null, null, null))
        assertEquals(alert, IslandRules.show(emptyList(), alert, null, null))
        assertEquals(IslandShow.Compact(Live.Note(timer)), IslandRules.show(lives, null, null, null))
        assertEquals(alert, IslandRules.show(lives, alert, null, null))
        // opened by the user: it stays open, over alerts
        assertEquals(IslandShow.Expanded(music), IslandRules.show(lives, alert, Live.MUSIC, null))
        // what was opened has gone: back to the rest
        assertEquals(IslandShow.Compact(Live.Note(timer)), IslandRules.show(listOf(Live.Note(timer)), null, Live.MUSIC, null))
    }

    @Test
    fun aRingingCallOpensByItselfUntilItIsClosed() {
        val ringing = Live.Note(note("ringing", LiveKind.Ringing))
        val lives = listOf(ringing, Live.Music(song))
        assertEquals(IslandShow.Expanded(ringing), IslandRules.show(lives, null, null, null))
        // even over an alert
        assertEquals(IslandShow.Expanded(ringing), IslandRules.show(lives, null, null, "another call"))
        assertEquals(IslandShow.Compact(ringing), IslandRules.show(lives, null, null, "ringing"))
    }

    @Test
    fun musicShowsWhilePlayingAndForAMomentAfterAPause() {
        val now = 100_000L
        assertTrue(IslandRules.musicShown(song, null, now))
        val paused = song.copy(isPlaying = false)
        assertFalse(IslandRules.musicShown(paused, null, now))
        assertTrue(IslandRules.musicShown(paused, now - 1, now))
        assertTrue(IslandRules.musicShown(paused, now - IslandRules.MUSIC_GRACE_MS + 1, now))
        assertFalse(IslandRules.musicShown(paused, now - IslandRules.MUSIC_GRACE_MS, now))
        // nothing playing, only the last song remembered: no island
        assertFalse(IslandRules.musicShown(song.copy(isPlaying = false, remembered = true), now, now))
        assertFalse(IslandRules.musicShown(MediaState(hasAccess = true), now, now))
    }

    @Test
    fun timesCountUpOrDownLikeTheClockApp() {
        val now = 1_000_000L
        // a timer shows the second it is in
        assertEquals("4:05", IslandRules.clockText(now + 245_000, LiveKind.Timer, now))
        assertEquals("4:05", IslandRules.clockText(now + 244_001, LiveKind.Timer, now))
        assertEquals("4:04", IslandRules.clockText(now + 244_000, LiveKind.Timer, now))
        assertEquals("0:00", IslandRules.clockText(now - 5_000, LiveKind.Timer, now))
        assertEquals("0:42", IslandRules.clockText(now - 42_900, LiveKind.Call, now))
        assertEquals("1:02:09", IslandRules.clockText(now - 3_729_000, LiveKind.Stopwatch, now))
        assertEquals("0:00", IslandRules.clockText(now + 3_000, LiveKind.Stopwatch, now))
    }
}
