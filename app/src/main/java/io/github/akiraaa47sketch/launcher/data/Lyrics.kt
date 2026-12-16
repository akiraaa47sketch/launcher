package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import androidx.compose.runtime.Immutable
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** One line of a song's lyrics, sung from [at] ms on. An empty [text] is a pause in the singing. */
@Immutable
data class LyricLine(val at: Long, val text: String)

/** The lyrics of a song: with the time of each line ([synced]), or only the text. */
@Immutable
data class Lyrics(val lines: List<LyricLine>, val synced: Boolean, val instrumental: Boolean = false) {
    /** The line sung at [ms]: -1 before the first one. */
    fun lineAt(ms: Long): Int {
        if (!synced || lines.isEmpty()) return -1
        var low = 0
        var high = lines.size - 1
        var found = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].at <= ms) {
                found = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return found
    }
}

/** The song whose lyrics are wanted. [duration] is in ms (0: not known). */
@Immutable
data class LyricsQuery(val title: String, val artist: String, val duration: Long) {
    /** The same song, whatever the duration the player gave. */
    val key: String get() = "${LyricsText.clean(title)}\u0000${LyricsText.cleanArtist(artist)}".lowercase()

    companion object {
        fun of(media: MediaState): LyricsQuery? {
            if (!media.hasAccess || media.title.isBlank()) return null
            return LyricsQuery(media.title.trim(), media.artist.trim(), media.duration)
        }
    }
}

/** What the lyrics widget shows. */
@Immutable
sealed interface LyricsState {
    /** Looking lyrics up on the internet isn't turned on. */
    data object Off : LyricsState

    /** Nothing playing (or no widget asks for lyrics). */
    data object Idle : LyricsState

    data class Loading(val query: LyricsQuery) : LyricsState

    data class Found(val query: LyricsQuery, val lyrics: Lyrics) : LyricsState

    data class NotFound(val query: LyricsQuery) : LyricsState

    /** No connection, or the site didn't answer. */
    data class Failed(val query: LyricsQuery) : LyricsState
}

/** Reading LRC files ("[01:02.34]a line"), and cleaning what players put in titles. */
object LyricsText {
    private val TIME = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)

    /** The lines of an LRC text, in time order. Lines without a time are left out. */
    fun parse(lrc: String): List<LyricLine> {
        val offset = OFFSET.find(lrc)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val lines = ArrayList<LyricLine>()
        for (raw in lrc.lineSequence()) {
            val line = raw.trim()
            var rest = line
            val times = ArrayList<Long>()
            // a line can carry several times: "[00:12.00][01:30.00]chorus"
            while (true) {
                val match = TIME.matchAt(rest, 0) ?: break
                val (min, sec, frac) = match.destructured
                val fraction = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100
                    2 -> frac.toLong() * 10
                    else -> frac.take(3).toLong()
                }
                times += min.toLong() * 60_000 + sec.toLong() * 1000 + fraction
                rest = rest.substring(match.range.last + 1)
            }
            if (times.isEmpty()) continue
            // word timings of "enhanced" LRC: <00:12.34>
            val text = rest.replace(Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>"""), "").trim()
            for (t in times) lines += LyricLine((t - offset).coerceAtLeast(0L), text)
        }
        lines.sortBy { it.at }
        // pauses one after the other are one pause; a song doesn't start with one
        val merged = ArrayList<LyricLine>(lines.size)
        for (l in lines) {
            if (l.text.isEmpty() && (merged.isEmpty() || merged.last().text.isEmpty())) continue
            merged += l
        }
        while (merged.isNotEmpty() && merged.last().text.isEmpty()) merged.removeAt(merged.size - 1)
        return merged
    }

    /** Lyrics without times: one line per line of text (blank lines are left out). */
    fun plain(text: String): List<LyricLine> =
        text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.map { LyricLine(0L, it) }.toList()

    private val NOISE = Regex(
        """\s*[(\[][^)\]]*(official|oficial|video|vídeo|clipe|lyrics?|letra|audio|áudio|visuali[sz]er|remaster|\bhd\b|\bhq\b|\b4k\b|\bmv\b)[^)\]]*[)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val DASH_NOISE = Regex("""\s+-\s+.*(remaster|version|versão|live|ao vivo|mono|stereo|edit).*$""", RegexOption.IGNORE_CASE)

    /** A title without what players add to it: "(Official Video)", " - Remastered 2011". */
    fun clean(title: String): String {
        var t = title.replace(NOISE, "")
        t = t.replace(DASH_NOISE, "")
        return t.trim().ifEmpty { title.trim() }
    }

    /** The artist without what video sites add: "Someone - Topic", "SomeoneVEVO". */
    fun cleanArtist(artist: String): String =
        artist.trim()
            .removeSuffix(" - Topic")
            .replace(Regex("""VEVO$"""), "")
            .trim()

    /** The first artist of "A, B & C feat. D". */
    fun firstArtist(artist: String): String =
        cleanArtist(artist).split(Regex("""\s*(,|&|;| feat\.? | ft\.? | x | e )\s*""", RegexOption.IGNORE_CASE)).first().trim()
}

/**
 * The lyrics of what is playing, from LRCLIB (lrclib.net, an open database of
 * lyrics with the time of each line). Only the song's name, its artist's and its
 * duration are sent, and only once the user turned it on. What was found (and
 * what wasn't) is kept on the phone: a song is asked about once.
 */
class LyricsRepository(
    private val cacheDir: File?,
    /** GETs a URL: the body, or null when the site answers that there is nothing there. */
    private val fetch: suspend (String) -> String? = { httpGet(it) },
) {
    constructor(context: Context) : this(File(context.cacheDir, "lyrics"))

    private val _state = MutableStateFlow<LyricsState>(LyricsState.Off)
    val state: StateFlow<LyricsState> = _state.asStateFlow()

    private val memory = object : LinkedHashMap<String, Lyrics?>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Lyrics?>?) = size > 40
    }
    private var last: Pair<LyricsQuery?, Boolean>? = null

    /**
     * Shows the lyrics of [query] (null: nothing playing). [enabled] off: the
     * widget asks to turn it on. [wanted] off: no widget shows lyrics, nothing is asked.
     */
    suspend fun load(query: LyricsQuery?, enabled: Boolean, wanted: Boolean = true) {
        last = query to (enabled && wanted)
        if (!enabled) {
            _state.value = LyricsState.Off
            return
        }
        if (query == null || !wanted) {
            _state.value = LyricsState.Idle
            return
        }
        val key = query.key
        val known = synchronized(memory) { if (memory.containsKey(key)) Result.success(memory[key]) else null }
            ?: readCache(key)
        if (known != null) {
            show(query, known.getOrNull())
            return
        }
        _state.value = LyricsState.Loading(query)
        val found = try {
            withContext(Dispatchers.IO) { lookUp(query) }
        } catch (e: IOException) {
            _state.value = LyricsState.Failed(query)
            return
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            _state.value = LyricsState.Failed(query)
            return
        }
        synchronized(memory) { memory[key] = found }
        writeCache(key, found)
        show(query, found)
    }

    /** Tries again what failed (the widget was tapped after a failure). */
    suspend fun retry() {
        val (query, on) = last ?: return
        if (_state.value is LyricsState.Failed) load(query, on)
    }

    private fun show(query: LyricsQuery, lyrics: Lyrics?) {
        _state.value = if (lyrics != null) LyricsState.Found(query, lyrics) else LyricsState.NotFound(query)
    }

    private suspend fun lookUp(query: LyricsQuery): Lyrics? {
        val title = LyricsText.clean(query.title)
        val artist = LyricsText.cleanArtist(query.artist)
        val tries = buildList {
            add(title to artist)
            val first = LyricsText.firstArtist(artist)
            if (first != artist) add(title to first)
            // a video titled "Artist - Song", from a channel that isn't the artist
            val dash = title.indexOf(" - ")
            if (dash > 0) add(title.substring(dash + 3).trim() to title.substring(0, dash).trim())
        }.distinct()
        for ((t, a) in tries) {
            val url = buildString {
                append("$BASE/api/search?track_name=").append(encode(t))
                if (a.isNotBlank()) append("&artist_name=").append(encode(a))
            }
            val body = fetch(url) ?: continue
            choose(body, query.duration)?.let { return it }
        }
        return null
    }

    private fun readCache(key: String): Result<Lyrics?>? {
        val file = cacheFile(key) ?: return null
        if (!file.exists()) return null
        return runCatching {
            val o = JSONObject(file.readText())
            if (o.optBoolean("none")) {
                // a song not found is asked about again after a few days
                if (System.currentTimeMillis() - o.optLong("at") > NOT_FOUND_KEEP_MS) return null
                null
            } else {
                lyricsOf(o)
            }
        }.getOrElse { return null }.let { lyrics ->
            synchronized(memory) { memory[key] = lyrics }
            Result.success(lyrics)
        }
    }

    private fun writeCache(key: String, lyrics: Lyrics?) {
        val file = cacheFile(key) ?: return
        runCatching {
            file.parentFile?.mkdirs()
            val o = JSONObject().put("at", System.currentTimeMillis())
            if (lyrics == null) {
                o.put("none", true)
            } else {
                o.put("synced", lyrics.synced)
                o.put("instrumental", lyrics.instrumental)
                o.put("lines", JSONArray().apply { lyrics.lines.forEach { put(JSONArray().put(it.at).put(it.text)) } })
            }
            file.writeText(o.toString())
            trimCache(file.parentFile)
        }
    }

    private fun trimCache(dir: File?) {
        val files = dir?.listFiles() ?: return
        if (files.size <= CACHE_FILES) return
        files.sortedBy { it.lastModified() }.take(files.size - CACHE_FILES).forEach { it.delete() }
    }

    private fun cacheFile(key: String): File? {
        val dir = cacheDir ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(key.toByteArray())
        return File(dir, digest.joinToString("") { "%02x".format(it) } + ".json")
    }

    companion object {
        private const val BASE = "https://lrclib.net"
        private const val CACHE_FILES = 300
        private const val NOT_FOUND_KEEP_MS = 3L * 24 * 60 * 60 * 1000

        /** How far (ms) the duration of a match can be from the song's to trust its times. */
        private const val DURATION_SLACK_MS = 4_000L

        private fun encode(s: String) = URLEncoder.encode(s, "UTF-8")

        private fun lyricsOf(o: JSONObject): Lyrics? {
            val array = o.optJSONArray("lines") ?: return null
            val lines = (0 until array.length()).map { i ->
                val l = array.getJSONArray(i)
                LyricLine(l.getLong(0), l.getString(1))
            }
            return Lyrics(lines, o.optBoolean("synced"), o.optBoolean("instrumental"))
        }

        /**
         * The best of LRCLIB's answers for a song lasting [duration] ms: lyrics with
         * times, of a recording as long as the song, before lyrics without times.
         */
        internal fun choose(body: String, duration: Long): Lyrics? {
            val results = runCatching { JSONArray(body) }.getOrNull() ?: return null
            data class Candidate(val lyrics: Lyrics, val off: Long)
            val candidates = (0 until results.length()).mapNotNull { i ->
                val r = results.optJSONObject(i) ?: return@mapNotNull null
                val seconds = r.optDouble("duration", 0.0)
                val off = if (duration > 0 && seconds > 0) abs((seconds * 1000).toLong() - duration) else 0L
                val synced = r.optString("syncedLyrics").takeIf { !r.isNull("syncedLyrics") }.orEmpty()
                val plain = r.optString("plainLyrics").takeIf { !r.isNull("plainLyrics") }.orEmpty()
                val lyrics = when {
                    r.optBoolean("instrumental") -> Lyrics(emptyList(), synced = false, instrumental = true)
                    synced.isNotBlank() && off <= DURATION_SLACK_MS -> LyricsText.parse(synced).takeIf { it.isNotEmpty() }?.let { Lyrics(it, true) }
                    else -> null
                } ?: plain.takeIf { it.isNotBlank() }?.let { Lyrics(LyricsText.plain(it), false) }
                lyrics?.let { Candidate(it, off) }
            }
            return candidates
                .sortedWith(compareBy<Candidate>({ !it.lyrics.synced }, { it.lyrics.instrumental }, { it.off }))
                .firstOrNull()?.lyrics
        }

        private fun httpGet(url: String): String? {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("User-Agent", "GlassLauncher")
            try {
                if (connection.responseCode == 404) return null
                if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
                return connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}
