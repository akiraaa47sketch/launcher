package io.github.akiraaa47sketch.launcher.data

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Looper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AlbumsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val album = "4aawyAB9vmqN3uQ7FjRGTy"

    @Test
    fun readsTheLinksSpotifyShares() {
        val ref = SpotifyRef(SpotifyType.Album, album)
        assertEquals(ref, SpotifyLinks.parse("https://open.spotify.com/album/$album?si=ab12CD"))
        assertEquals(ref, SpotifyLinks.parse("Ouça Around the Fur no Spotify: https://open.spotify.com/intl-pt/album/$album?si=x"))
        assertEquals(ref, SpotifyLinks.parse("spotify:album:$album"))
        assertEquals(ref, SpotifyLinks.parse("https://open.spotify.com/embed/album/$album"))
        assertEquals(
            SpotifyRef(SpotifyType.Playlist, "37i9dQZF1DXcBWIGoYBM5M"),
            SpotifyLinks.parse("https://open.spotify.com/user/spotify/playlist/37i9dQZF1DXcBWIGoYBM5M"),
        )
        assertEquals(
            SpotifyRef(SpotifyType.Playlist, "37i9dQZF1DXcBWIGoYBM5M"),
            SpotifyLinks.parse("spotify:user:spotify:playlist:37i9dQZF1DXcBWIGoYBM5M"),
        )
        assertEquals(SpotifyType.Artist, SpotifyLinks.parse("https://open.spotify.com/artist/6Ghvu1VvMGScGpOUJBAHNH")?.type)
        assertEquals(SpotifyType.Track, SpotifyLinks.parse("https://open.spotify.com/track/2DlHlPMa4M17kufBvI2lEN")?.type)
        assertNull(SpotifyLinks.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(SpotifyLinks.parse("olá"))

        assertEquals("https://spotify.link/AbC123xyz", SpotifyLinks.shortLink("Escute: https://spotify.link/AbC123xyz"))
        assertNull(SpotifyLinks.shortLink("https://open.spotify.com/album/$album"))

        assertEquals("spotify:album:$album", ref.uri)
        assertEquals("https://open.spotify.com/album/$album", ref.url)
    }

    @Test
    fun readsSpotifysOembed() {
        val info = AlbumLibrary.parseOembed(
            """{"title":"Around the Fur","author_name":"Deftones","thumbnail_url":"https://i.scdn.co/image/abc","type":"rich"}""",
        )
        assertEquals(AlbumLibrary.Info("Around the Fur", "Deftones", "https://i.scdn.co/image/abc"), info)
        assertEquals(AlbumLibrary.Info("Mix", null, null), AlbumLibrary.parseOembed("""{"title":"Mix"}"""))
        assertNull(AlbumLibrary.parseOembed("<html>"))
    }

    @Test
    fun savedAlbumJsonRoundTrip() {
        val saved = SavedAlbum(
            "spotify:album:$album", "Around the Fur", "Deftones", SpotifyType.Album,
            "spotify:album:$album", SPOTIFY, "c1.jpg", pinned = true, at = 42L,
        )
        assertEquals(saved, SavedAlbum.fromJson(saved.toJson()))
        val heard = SavedAlbum(SavedAlbum.heardKey("app", " Álbum ", "Banda"), "Álbum")
        assertEquals(heard, SavedAlbum.fromJson(heard.toJson()))
        assertEquals("heard:app|álbum|banda", heard.key)
    }

    private fun coverBytes(): ByteArray {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(200, 90, 40)) }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    private fun library(asked: MutableList<String> = mutableListOf(), time: LongArray = longArrayOf(1000L)) = AlbumLibrary(
        file = File(folder.root, "albums.json"),
        coversDir = File(folder.root, "covers"),
        fetchText = { url ->
            asked += url
            """{"title":"Around the Fur","author_name":"Deftones","thumbnail_url":"https://i.scdn.co/image/abc"}"""
        },
        fetchBytes = { url -> asked += url; coverBytes() },
        resolve = { "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=1" },
        clock = { time[0]++ },
    )

    /** Lets what the library does in the background finish (it writes its file there). */
    private fun settle(until: () -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            if (until()) return
            Thread.sleep(20)
        }
    }

    @Test
    fun aLinkComesWithItsNameAndCover() = runBlocking {
        val asked = mutableListOf<String>()
        val library = library(asked)

        val added = library.addLink("Ouça no Spotify: https://open.spotify.com/album/$album?si=abc")
        added as AddResult.Added
        assertEquals("Around the Fur", added.album.title)
        assertEquals("Deftones", added.album.artist)
        assertEquals("spotify:album:$album", added.album.uri)
        assertEquals(SPOTIFY, added.album.packageName)
        assertTrue(added.album.pinned)
        assertNotNull(added.album.cover)
        assertEquals(
            listOf(
                "https://open.spotify.com/oembed?url=https%3A%2F%2Fopen.spotify.com%2Falbum%2F$album",
                "https://i.scdn.co/image/abc",
            ),
            asked,
        )

        // the same album again only moves it to the front
        assertTrue(library.addLink("spotify:album:$album") is AddResult.Known)
        assertEquals(1, library.albums.value.size)
        assertEquals(AddResult.NotALink, library.addLink("um texto qualquer"))

        // a short link is opened to know where it goes
        val short = library.addLink("https://spotify.link/AbC123xyz")
        assertEquals("spotify:playlist:37i9dQZF1DXcBWIGoYBM5M", (short as AddResult.Added).album.uri)
        assertEquals(SpotifyType.Playlist, short.album.type)
        // the newest first
        assertEquals(listOf(short.album.key, "spotify:album:$album"), library.albums.value.map { it.key })

        // kept in its file, with the cover
        val file = File(folder.root, "albums.json")
        settle { file.exists() && file.readText().contains("playlist") }
        val again = AlbumLibrary(file, File(folder.root, "covers"))
        assertEquals(library.albums.value, again.albums.value)
        assertTrue(File(folder.root, "covers/" + added.album.cover).exists())
    }

    @Test
    fun onlyTheLastAlbumsHeardAreKept() {
        val library = library()
        repeat(AlbumLibrary.RECENT + 3) { i -> library.heard("app", "Álbum $i", "Banda", null) }
        val heard = library.albums.value
        assertEquals(AlbumLibrary.RECENT, heard.size)
        assertEquals("Álbum ${AlbumLibrary.RECENT + 2}", heard.first().title)
        assertTrue(heard.none { it.pinned })

        // the same album again isn't heard twice
        library.heard("app", "Álbum ${AlbumLibrary.RECENT + 2}", "Banda", null)
        assertEquals(AlbumLibrary.RECENT, library.albums.value.size)

        // kept for good: first, and no longer among the recent ones
        val key = heard.last().key
        library.pin(key)
        assertEquals(key, library.albums.value.first().key)
        assertTrue(library.albums.value.first().pinned)

        library.remove(key)
        assertTrue(library.albums.value.none { it.key == key })
    }

    @Test
    fun keepingWhatPlays() {
        val library = library()
        library.heard("app", "Pôr do Sol", "Banda Imaginária", null)
        library.heard("app", "Pôr do Sol", "Banda Imaginária", null, pin = true)
        val kept = library.albums.value.single()
        assertTrue(kept.pinned)
        assertEquals(SavedAlbum.heardKey("app", "Pôr do Sol", "Banda Imaginária"), kept.key)
    }

    @Test
    fun pinnedAlbumsMove() {
        val library = library()
        library.heard("app", "A", "", null, pin = true)
        library.heard("app", "B", "", null, pin = true)
        library.heard("app", "C", "", null, pin = true)
        library.heard("app", "Ouvido", "", null)
        assertEquals(listOf("C", "B", "A", "Ouvido"), library.albums.value.map { it.title })
        library.move(library.albums.value.first { it.title == "A" }.key, -1)
        assertEquals(listOf("C", "A", "B", "Ouvido"), library.albums.value.map { it.title })
        // the first can't go further
        library.move(library.albums.value.first().key, -1)
        assertEquals(listOf("C", "A", "B", "Ouvido"), library.albums.value.map { it.title })
    }
}
