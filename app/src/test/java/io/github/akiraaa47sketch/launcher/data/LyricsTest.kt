package io.github.akiraaa47sketch.launcher.data

import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LyricsTest {

    @Test
    fun linesAreReadWithTheirTimes() {
        val lines = LyricsText.parse(
            """
            [ar:Someone]
            [offset:+500]
            [00:12.34]first
            [00:05.1][01:30.00]chorus
            [00:20.456]<00:20.456>word <00:21.00>by word

            [00:25.00]
            [00:26.00]
            [00:30.00]after the pause
            [00:40.00]
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                LyricLine(4_600, "chorus"),
                LyricLine(11_840, "first"),
                LyricLine(19_956, "word by word"),
                LyricLine(24_500, ""),
                LyricLine(29_500, "after the pause"),
                LyricLine(39_500, ""),
                LyricLine(89_500, "chorus"),
            ),
            lines,
        )
    }

    @Test
    fun theLineSungIsFound() {
        val lyrics = Lyrics(listOf(LyricLine(1_000, "a"), LyricLine(5_000, "b"), LyricLine(9_000, "c")), synced = true)
        assertEquals(-1, lyrics.lineAt(500))
        assertEquals(0, lyrics.lineAt(1_000))
        assertEquals(1, lyrics.lineAt(8_999))
        assertEquals(2, lyrics.lineAt(60_000))
        assertEquals(-1, lyrics.copy(synced = false).lineAt(60_000))
    }

    @Test
    fun titlesAreCleaned() {
        assertEquals("Wonderwall", LyricsText.clean("Wonderwall (Official Video)"))
        assertEquals("Something", LyricsText.clean("Something - Remastered 2009"))
        assertEquals("Garota de Ipanema", LyricsText.clean("Garota de Ipanema [Clipe Oficial]"))
        assertEquals("Song (Acoustic)", LyricsText.clean("Song (Acoustic)"))
        assertEquals("Shadows (Hdmi Mix)", LyricsText.clean("Shadows (Hdmi Mix)"))
        assertEquals("Song", LyricsText.clean("Song (HD)"))
        assertEquals("Someone", LyricsText.cleanArtist("Someone - Topic"))
        assertEquals("Someone", LyricsText.cleanArtist("SomeoneVEVO"))
        assertEquals("Anitta", LyricsText.firstArtist("Anitta, Someone feat. Other"))
    }

    private val answer = """
        [
          {"id":1,"trackName":"Song","artistName":"Band","duration":250.0,"instrumental":false,
           "plainLyrics":"wrong version","syncedLyrics":"[00:01.00]wrong version"},
          {"id":2,"trackName":"Song","artistName":"Band","duration":214.0,"instrumental":false,
           "plainLyrics":"one\ntwo","syncedLyrics":"[00:10.00]one\n[00:20.00]two"},
          {"id":3,"trackName":"Song","artistName":"Band","duration":214.0,"instrumental":false,
           "plainLyrics":"only text","syncedLyrics":null}
        ]
    """.trimIndent()

    @Test
    fun theRecordingAsLongAsTheSongIsChosen() {
        val lyrics = LyricsRepository.choose(answer, duration = 214_500)!!
        assertTrue(lyrics.synced)
        assertEquals(listOf(LyricLine(10_000, "one"), LyricLine(20_000, "two")), lyrics.lines)
        // too far from every recording with times: the text only
        val far = LyricsRepository.choose(answer.replace("214.0", "100.0"), duration = 180_000)!!
        assertFalse(far.synced)
        assertNull(LyricsRepository.choose("[]", 214_000))
        assertNull(LyricsRepository.choose("not json", 214_000))
    }

    private fun cache(): File = Files.createTempDirectory("lyrics").toFile()

    @Test
    fun aSongIsLookedUpOnceAndKept() = runBlocking {
        val asked = mutableListOf<String>()
        val dir = cache()
        val query = LyricsQuery("Song (Official Video)", "Band - Topic", 214_000)
        val repository = LyricsRepository(dir) { url ->
            asked += url
            answer
        }
        repository.load(query, enabled = true)
        val found = repository.state.value as LyricsState.Found
        assertTrue(found.lyrics.synced)
        assertEquals(1, asked.size)
        assertTrue(asked[0], asked[0].startsWith("https://lrclib.net/api/search?track_name=Song&artist_name=Band"))

        // the same song again, here and after the launcher restarted: nothing is asked
        repository.load(query.copy(duration = 0), enabled = true)
        assertTrue(repository.state.value is LyricsState.Found)
        val restarted = LyricsRepository(dir) { error("asked again") }
        restarted.load(query, enabled = true)
        assertEquals(found.lyrics, (restarted.state.value as LyricsState.Found).lyrics)
        assertEquals(1, asked.size)
    }

    @Test
    fun nothingIsAskedUntilTurnedOn() = runBlocking {
        val repository = LyricsRepository(cache()) { error("asked") }
        val query = LyricsQuery("Song", "Band", 0)
        repository.load(query, enabled = false)
        assertEquals(LyricsState.Off, repository.state.value)
        repository.load(query, enabled = true, wanted = false)
        assertEquals(LyricsState.Idle, repository.state.value)
        repository.load(null, enabled = true)
        assertEquals(LyricsState.Idle, repository.state.value)
    }

    @Test
    fun notFoundAndNoConnection() = runBlocking {
        var online = false
        val asked = mutableListOf<String>()
        val repository = LyricsRepository(cache()) { url ->
            asked += url
            if (!online) throw IOException("offline")
            "[]"
        }
        val query = LyricsQuery("Artist - Song", "Channel", 0)
        repository.load(query, enabled = true)
        assertEquals(LyricsState.Failed(query), repository.state.value)
        // a failure isn't kept: tried again once online
        online = true
        repository.retry()
        assertEquals(LyricsState.NotFound(query), repository.state.value)
        // "Artist - Song" from a channel was also tried as the song "Song" by "Artist"
        assertTrue(asked.any { it.contains("track_name=Song&artist_name=Artist") })
        val count = asked.size
        repository.load(query, enabled = true)
        assertEquals(LyricsState.NotFound(query), repository.state.value)
        assertEquals(count, asked.size)
    }

    @Test
    fun theWidgetsKeepWhatTheyNeed() {
        val timer = TimerWidgetState(minutes = 25, endsAt = 1_000_000L, total = 1_500_000L)
        assertEquals(timer, TimerWidgetState.fromJson(timer.toJson()))
        assertEquals(TimerWidgetState(), TimerWidgetState.fromJson("nonsense"))
        assertTrue(timer.running(999_999L))
        assertTrue(timer.justDone(1_000_500L))
        assertFalse(timer.justDone(1_000_000L + TimerWidgetState.DONE_SHOWN_MS))

        val today = 1_765_900_000_000L
        val water = WaterState().added(today, 1).added(today, 1)
        assertEquals(2, water.countOn(today))
        assertEquals(water, WaterState.fromJson(water.toJson()))
        // a new day starts with no glasses
        assertEquals(0, water.countOn(today + 24 * 60 * 60 * 1000L))
        assertEquals(1, water.added(today + 24 * 60 * 60 * 1000L, 1).countOn(today + 24 * 60 * 60 * 1000L))
        assertEquals(0, WaterState().added(today, -1).countOn(today))
        assertEquals(10, water.nextGoal().goal)
        assertEquals(6, water.copy(goal = 12).nextGoal().goal)
    }
}
