package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** The Spotify app. */
const val SPOTIFY = "com.spotify.music"

/** What a link of Spotify points to. */
enum class SpotifyType(val title: String) {
    Album("Álbum"),
    Playlist("Playlist"),
    Artist("Artista"),
    Track("Música"),
    Show("Podcast"),
    Episode("Episódio"),
}

/** Something of Spotify: [type] and [id], as in spotify:album:4aawyAB9vmqN3uQ7FjRGTy. */
@Immutable
data class SpotifyRef(val type: SpotifyType, val id: String) {
    val uri: String get() = "spotify:${type.name.lowercase(Locale.ROOT)}:$id"
    val url: String get() = "https://open.spotify.com/${type.name.lowercase(Locale.ROOT)}/$id"
}

/** Reads the links that Spotify shares (open.spotify.com, spotify: and the short spotify.link). */
object SpotifyLinks {
    private const val TYPES = "album|playlist|artist|track|show|episode"

    private val web = Regex(
        """open\.spotify\.com/(?:intl-[A-Za-z-]+/|embed/|user/[^/\s]+/)*($TYPES)/([A-Za-z0-9]{8,})""",
        RegexOption.IGNORE_CASE,
    )
    private val uri = Regex("""spotify:(?:user:[^:\s]+:)?($TYPES):([A-Za-z0-9]{8,})""", RegexOption.IGNORE_CASE)
    private val short = Regex("""https?://(?:spotify\.link|spotify\.app\.link)/[A-Za-z0-9_\-]+""", RegexOption.IGNORE_CASE)

    /** What [text] (a link, or a message with a link in it) points to; null if no link of Spotify is in it. */
    fun parse(text: String): SpotifyRef? {
        val match = web.find(text) ?: uri.find(text) ?: return null
        val type = SpotifyType.entries.firstOrNull { it.name.equals(match.groupValues[1], ignoreCase = true) } ?: return null
        return SpotifyRef(type, match.groupValues[2])
    }

    /** A short link (spotify.link/…) in [text], which has to be opened to know where it goes. */
    fun shortLink(text: String): String? = short.find(text)?.value
}

/**
 * An album (or playlist, or artist…) on the shelf of the albums widget: one added by
 * the user ([pinned]) or one heard lately. [uri] is Spotify's, when known; without
 * it, the album is asked of its player by name.
 */
@Immutable
data class SavedAlbum(
    val key: String,
    val title: String,
    val artist: String = "",
    val type: SpotifyType = SpotifyType.Album,
    val uri: String? = null,
    /** The app that plays it (Spotify for the links). */
    val packageName: String? = null,
    /** The file of its cover, in the covers folder. */
    val cover: String? = null,
    val pinned: Boolean = false,
    /** When it was added or last heard. */
    val at: Long = 0L,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("key", key).put("title", title).put("artist", artist).put("type", type.name)
        .put("pinned", pinned).put("at", at)
        .apply {
            uri?.let { put("uri", it) }
            packageName?.let { put("package", it) }
            cover?.let { put("cover", it) }
        }

    companion object {
        fun fromJson(o: JSONObject): SavedAlbum? = runCatching {
            SavedAlbum(
                key = o.getString("key"),
                title = o.getString("title"),
                artist = o.optString("artist", ""),
                type = runCatching { SpotifyType.valueOf(o.optString("type")) }.getOrDefault(SpotifyType.Album),
                uri = o.optString("uri", "").ifEmpty { null },
                packageName = o.optString("package", "").ifEmpty { null },
                cover = o.optString("cover", "").ifEmpty { null },
                pinned = o.optBoolean("pinned", false),
                at = o.optLong("at", 0L),
            )
        }.getOrNull()

        /** The key of an album heard on [packageName]. */
        fun heardKey(packageName: String?, title: String, artist: String): String =
            "heard:${packageName.orEmpty()}|${title.trim().lowercase(Locale.ROOT)}|${artist.trim().lowercase(Locale.ROOT)}"
    }
}

/** An album of the shelf with its cover, ready to be drawn. */
@Immutable
data class AlbumEntry(val album: SavedAlbum, val art: ImageBitmap?)

/** What adding a link did. */
sealed interface AddResult {
    data class Added(val album: SavedAlbum) : AddResult

    /** It was there already: it moved to the front. */
    data class Known(val album: SavedAlbum) : AddResult

    /** No link of Spotify in what was given. */
    data object NotALink : AddResult
}

/**
 * The albums of the albums widget: those the user added (a link of Spotify, shared
 * from Spotify or pasted) and those heard lately, with their covers. The name and the
 * cover of a link come from Spotify's public oEmbed (open.spotify.com/oembed): only the
 * link is sent, no account is needed.
 */
class AlbumLibrary internal constructor(
    private val file: File,
    private val coversDir: File,
    /** GETs a URL as text (null: nothing there). */
    private val fetchText: suspend (String) -> String? = { httpText(it) },
    /** GETs a URL as bytes (null: nothing there). */
    private val fetchBytes: suspend (String) -> ByteArray? = { httpBytes(it) },
    /** Opens a short link and tells where it goes. */
    private val resolve: suspend (String) -> String? = { httpResolve(it) },
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val lock = Any()

    private val _albums = MutableStateFlow(read())
    val albums: StateFlow<List<SavedAlbum>> = _albums.asStateFlow()

    private val _entries = MutableStateFlow(_albums.value.map { AlbumEntry(it, null) })

    /** The albums with their covers (pinned first, then the ones heard, the newest first). */
    val entries: StateFlow<List<AlbumEntry>> = _entries.asStateFlow()

    private val covers = HashMap<String, ImageBitmap?>()
    private var lastHeard: String? = null

    init {
        scope.launch { refreshEntries() }
    }

    // ---------------------------------------------------------------- reading

    private fun read(): List<SavedAlbum> = runCatching {
        if (!file.exists()) return emptyList()
        val array = JSONArray(file.readText())
        (0 until array.length()).mapNotNull { SavedAlbum.fromJson(array.getJSONObject(it)) }
    }.getOrDefault(emptyList()).let(::ordered)

    private fun write(list: List<SavedAlbum>) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.path + ".tmp")
            tmp.writeText(JSONArray(list.map { it.toJson() }).toString())
            tmp.renameTo(file)
        }
    }

    private fun update(change: (List<SavedAlbum>) -> List<SavedAlbum>) {
        val next = synchronized(lock) {
            val n = ordered(change(_albums.value))
            _albums.value = n
            n
        }
        scope.launch {
            withContext(Dispatchers.IO) { write(next) }
            refreshEntries()
        }
    }

    private suspend fun refreshEntries() {
        val list = _albums.value
        val missing = list.mapNotNull { it.cover }.filter { it !in covers }
        if (missing.isNotEmpty()) {
            val loaded = withContext(Dispatchers.IO) {
                missing.associateWith { name ->
                    runCatching { BitmapFactory.decodeFile(File(coversDir, name).path)?.asImageBitmap() }.getOrNull()
                }
            }
            covers.putAll(loaded)
        }
        _entries.value = _albums.value.map { AlbumEntry(it, it.cover?.let(covers::get)) }
    }

    // ---------------------------------------------------------------- adding

    /**
     * Adds what [text] links to (a link of Spotify, or a message with one): it goes to
     * the front of the shelf, with its name and cover from Spotify.
     */
    suspend fun addLink(text: String): AddResult {
        var ref = SpotifyLinks.parse(text)
        if (ref == null) {
            val short = SpotifyLinks.shortLink(text) ?: return AddResult.NotALink
            val target = runCatching { withContext(Dispatchers.IO) { resolve(short) } }.getOrNull()
            ref = target?.let(SpotifyLinks::parse) ?: return AddResult.NotALink
        }
        val key = ref.uri
        _albums.value.firstOrNull { it.key == key }?.let { known ->
            val moved = known.copy(pinned = true, at = clock())
            update { list -> list.map { if (it.key == key) moved else it } }
            return AddResult.Known(moved)
        }
        val info = runCatching { withContext(Dispatchers.IO) { oembed(ref) } }.getOrNull()
        val cover = info?.thumbnail?.let { url ->
            runCatching { withContext(Dispatchers.IO) { fetchBytes(url)?.let { saveCover(key, it) } } }.getOrNull()
        }
        val album = SavedAlbum(
            key = key,
            title = info?.title?.takeIf { it.isNotBlank() } ?: ref.type.title,
            artist = info?.author.orEmpty(),
            type = ref.type,
            uri = ref.uri,
            packageName = SPOTIFY,
            cover = cover,
            pinned = true,
            at = clock(),
        )
        update { list -> listOf(album) + list.filter { it.key != key } }
        return AddResult.Added(album)
    }

    /** Adds [text]'s link in the background (from the share sheet), telling [done] how it went. */
    fun addLinkLater(text: String, done: (AddResult) -> Unit = {}) {
        scope.launch { done(addLink(text)) }
    }

    /** Keeps an album heard (it was only among the recent ones) on the shelf for good. */
    fun pin(key: String) = update { list -> list.map { if (it.key == key) it.copy(pinned = true, at = clock()) else it } }

    fun remove(key: String) {
        val gone = _albums.value.firstOrNull { it.key == key }
        update { list -> list.filter { it.key != key } }
        gone?.cover?.let { name ->
            if (_albums.value.none { it.cover == name }) {
                covers.remove(name)
                scope.launch(Dispatchers.IO) { runCatching { File(coversDir, name).delete() } }
            }
        }
    }

    /** Moves a pinned album one place left (-1) or right (+1) among the pinned ones. */
    fun move(key: String, delta: Int) = update { list ->
        val pinned = list.filter { it.pinned }.toMutableList()
        val i = pinned.indexOfFirst { it.key == key }
        val j = i + delta
        if (i < 0 || j !in pinned.indices) return@update list
        // the order of the pinned ones is kept by their time: the two swap times
        val a = pinned[i]
        val b = pinned[j]
        val swapped = mapOf(a.key to a.copy(at = b.at), b.key to b.copy(at = a.at))
        list.map { swapped[it.key] ?: it }
    }

    /**
     * An album playing: it is kept among the recent ones (the last [RECENT] heard), with
     * its cover. The same album again only moves it to the front.
     */
    fun heard(packageName: String?, title: String, artist: String, art: Bitmap?, pin: Boolean = false) {
        if (title.isBlank()) return
        val key = SavedAlbum.heardKey(packageName, title, artist)
        if (key == lastHeard && !pin) return
        if (!pin) lastHeard = key
        // an album added by its link isn't heard again under another name
        val sameTitle = _albums.value.firstOrNull { it.uri != null && it.title.equals(title.trim(), ignoreCase = true) }
        if (sameTitle != null) {
            if (pin && !sameTitle.pinned) pin(sameTitle.key)
            return
        }
        val known = _albums.value.firstOrNull { it.key == key }
        val thumb = art?.let {
            runCatching {
                val source = if (android.os.Build.VERSION.SDK_INT >= 26 && it.config == Bitmap.Config.HARDWARE) {
                    it.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    it
                }
                Bitmap.createScaledBitmap(source, 200, 200, true)
            }.getOrNull()
        }
        scope.launch {
            val cover = if (thumb != null) {
                withContext(Dispatchers.IO) { saveCover(key, thumb) }
            } else {
                known?.cover
            }
            if (cover != null) covers.remove(cover)
            val album = (known ?: SavedAlbum(key, title.trim(), artist.trim(), packageName = packageName)).copy(
                cover = cover,
                at = if (known?.pinned == true && !pin) known.at else clock(),
                pinned = pin || known?.pinned == true,
            )
            update { list -> listOf(album) + list.filter { it.key != key } }
        }
    }

    // ---------------------------------------------------------------- covers

    private fun coverName(key: String): String = "c" + Integer.toHexString(key.hashCode()) + ".jpg"

    private fun saveCover(key: String, bytes: ByteArray): String? {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return saveCover(key, bitmap)
    }

    private fun saveCover(key: String, bitmap: Bitmap): String? = runCatching {
        coversDir.mkdirs()
        val name = coverName(key)
        File(coversDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        name
    }.getOrNull()

    // ---------------------------------------------------------------- oEmbed

    /** The name, author and cover of [ref], as Spotify's oEmbed tells them. */
    internal data class Info(val title: String?, val author: String?, val thumbnail: String?)

    private suspend fun oembed(ref: SpotifyRef): Info? {
        val url = "https://open.spotify.com/oembed?url=" + URLEncoder.encode(ref.url, "UTF-8")
        val body = fetchText(url) ?: return null
        return parseOembed(body)
    }

    companion object {
        /** How many albums heard are kept (besides the pinned ones). */
        const val RECENT = 12

        @Volatile
        private var instance: AlbumLibrary? = null

        /** The one library of the app (the widget and the share sheet use the same). */
        fun get(context: Context): AlbumLibrary = instance ?: synchronized(this) {
            instance ?: AlbumLibrary(
                File(context.filesDir, "albums/albums.json"),
                File(context.filesDir, "albums/covers"),
            ).also { instance = it }
        }

        /** Pinned first, then the ones heard; the newest first in each, and only the last [RECENT] heard. */
        internal fun ordered(list: List<SavedAlbum>): List<SavedAlbum> {
            val pinned = list.filter { it.pinned }.sortedByDescending { it.at }
            val recent = list.filter { !it.pinned }.sortedByDescending { it.at }.take(RECENT)
            return pinned + recent
        }

        internal fun parseOembed(body: String): Info? = runCatching {
            val o = JSONObject(body)
            Info(
                title = o.optString("title", "").ifBlank { null },
                author = o.optString("author_name", "").ifBlank { null },
                thumbnail = o.optString("thumbnail_url", "").ifBlank { null },
            )
        }.getOrNull()

        private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "GlassLauncher")
        }

        private fun httpText(url: String): String? {
            val connection = open(url)
            try {
                if (connection.responseCode == 404) return null
                if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
                return connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }

        private fun httpBytes(url: String): ByteArray? {
            val connection = open(url)
            try {
                if (connection.responseCode !in 200..299) return null
                return connection.inputStream.use { it.readBytes() }
            } finally {
                connection.disconnect()
            }
        }

        /** Where a short link goes: the page it is sent to, or a link of Spotify in the page. */
        private fun httpResolve(url: String): String? {
            var current = url
            repeat(5) {
                val connection = open(current).apply { instanceFollowRedirects = false }
                try {
                    val code = connection.responseCode
                    val location = connection.getHeaderField("Location")
                    if (code in 300..399 && location != null) {
                        current = URL(URL(current), location).toString()
                        if (SpotifyLinks.parse(current) != null) return current
                        return@repeat
                    }
                    if (code in 200..299) {
                        val page = connection.inputStream.bufferedReader().use { it.readText() }
                        return SpotifyLinks.parse(page)?.url
                    }
                    return null
                } finally {
                    connection.disconnect()
                }
            }
            return SpotifyLinks.parse(current)?.url
        }
    }
}
