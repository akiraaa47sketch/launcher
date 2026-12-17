package io.github.akiraaa47sketch.launcher.data

import android.app.SearchManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaRouter2
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import io.github.akiraaa47sketch.launcher.media.MediaListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class MediaState(
    /** Notification access granted (needed to see other apps' players). */
    val hasAccess: Boolean = false,
    val active: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val art: ImageBitmap? = null,
    val isPlaying: Boolean = false,
    val position: Long = 0,
    val duration: Long = 0,
    /** SystemClock.elapsedRealtime() at which [position] was true. */
    val updatedAt: Long = 0,
    val speed: Float = 1f,
    val packageName: String? = null,
    val shuffle: Boolean = false,
    /** Nothing is playing: title, artist and art are those of the last song played. */
    val remembered: Boolean = false,
    /** The album of the song. */
    val album: String = "",
    /** The artist of the album (the song's artist when the player doesn't tell). */
    val albumArtist: String = "",
    /** [PlaybackStateCompat.REPEAT_MODE_NONE], [PlaybackStateCompat.REPEAT_MODE_ONE] or ALL. */
    val repeat: Int = PlaybackStateCompat.REPEAT_MODE_NONE,
    /** What plays next (the songs of the album, of the playlist…), when the player tells. */
    val queue: List<QueueEntry> = emptyList(),
    /** The song of [queue] playing. */
    val queueId: Long = -1L,
    /** The player's own buttons (like, radio…), as its notification has them. */
    val extras: List<PlayerAction> = emptyList(),
) {
    fun positionAt(elapsedRealtime: Long): Long {
        if (!isPlaying || updatedAt == 0L) return position
        val p = position + ((elapsedRealtime - updatedAt) * speed).toLong()
        return if (duration > 0) p.coerceIn(0, duration) else p.coerceAtLeast(0)
    }

    val progress: Float get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
}

/** A song of the queue of the player. */
@Immutable
data class QueueEntry(val id: Long, val title: String, val subtitle: String)

/** A button of the player's own (like, radio…): its action, its name and its icon. */
@Immutable
data class PlayerAction(val action: String, val name: String, val icon: ImageBitmap?)

/** What asking for an album to play did. */
enum class PlayResult {
    /** It plays, without leaving the home screen. */
    Playing,

    /** The player was opened with the album (it plays there). */
    Opened,

    /** The player isn't installed. */
    NotInstalled,
}

/**
 * Follows the active media session (Spotify, YouTube Music, …) and controls it.
 *
 * @param remembers whether it keeps the last song, to show it after the player is
 *   closed (the home screen's card does; the island doesn't need it).
 */
class MediaRepository(private val context: Context, private val remembers: Boolean = true) {

    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val listener = ComponentName(context, MediaListenerService::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val prefs = context.getSharedPreferences("media", Context.MODE_PRIVATE)

    private var controller: MediaControllerCompat? = null
    private var listening = false
    private var lastBitmap: Bitmap? = null
    private var lastArt: ImageBitmap? = null
    private var wasPlaying = false

    private var lastPackage: String?
        get() = prefs.getString("last_package", null)
        set(value) = prefs.edit().putString("last_package", value).apply()

    private val artFile = java.io.File(context.filesDir, "media_last_art.png")
    private val io = java.util.concurrent.Executors.newSingleThreadExecutor()
    private var rememberedArt: ImageBitmap? = null
    private var savedTrack: String? = null
    private var uriArt: Pair<String, Bitmap?>? = null

    /** The card when nothing plays: the last song, so ▶ can bring it back. */
    private fun idleState(hasAccess: Boolean): MediaState {
        if (!remembers) return MediaState(hasAccess = hasAccess)
        val title = prefs.getString("last_title", null)
        if (title.isNullOrEmpty()) return MediaState(hasAccess = hasAccess, packageName = lastPackage)
        if (rememberedArt == null && artFile.exists()) {
            rememberedArt = runCatching { android.graphics.BitmapFactory.decodeFile(artFile.path)?.asImageBitmap() }.getOrNull()
        }
        return MediaState(
            hasAccess = hasAccess,
            title = title,
            artist = prefs.getString("last_artist", "") ?: "",
            art = rememberedArt,
            packageName = lastPackage,
            remembered = true,
        )
    }

    /**
     * Keeps the song that plays, to show it after the player is closed. [shown] is the
     * picture the card shows of [art]: the remembered song keeps it, so the cover
     * doesn't change (and flicker) when the player goes.
     */
    private fun remember(pkg: String?, title: String, artist: String, art: Bitmap?, shown: ImageBitmap?) {
        if (!remembers || title.isEmpty()) return
        // the same picture comes again as a new bitmap with every update: it is told by the one shown
        val track = "$pkg|$title|$artist|${shown?.let(System::identityHashCode)}"
        if (track == savedTrack) return
        savedTrack = track
        prefs.edit().putString("last_title", title).putString("last_artist", artist).apply()
        val thumb = art?.let { runCatching { Bitmap.createScaledBitmap(it, 160, 160 * it.height / it.width.coerceAtLeast(1), true) }.getOrNull() }
        rememberedArt = shown ?: thumb?.asImageBitmap()
        io.execute {
            runCatching {
                if (thumb == null) artFile.delete()
                else java.io.FileOutputStream(artFile).use { thumb.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    /** Players that only give a link to the cover: it is read in the background. */
    private fun artFromUri(meta: MediaMetadataCompat?): Bitmap? {
        val uri = listOf(
            MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI,
            MediaMetadataCompat.METADATA_KEY_ART_URI,
            MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON_URI,
        ).firstNotNullOfOrNull { key -> meta?.getString(key)?.takeIf { it.isNotEmpty() } } ?: return null
        uriArt?.let { (loaded, bitmap) -> if (loaded == uri) return bitmap }
        uriArt = uri to null
        io.execute {
            val bitmap = runCatching {
                context.contentResolver.openInputStream(android.net.Uri.parse(uri))?.use { stream ->
                    val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = 1 }
                    android.graphics.BitmapFactory.decodeStream(stream, null, options)
                }
            }.getOrNull()
            if (bitmap != null) {
                handler.post {
                    if (uriArt?.first == uri) {
                        uriArt = uri to bitmap
                        publish()
                    }
                }
            }
        }
        return null
    }

    private val _state = MutableStateFlow(idleState(hasAccess = false))
    val state: StateFlow<MediaState> = _state.asStateFlow()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { select(it) }

    private val callback = object : MediaControllerCompat.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadataCompat?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackStateCompat?) = publish()
        override fun onShuffleModeChanged(shuffleMode: Int) = publish()
        override fun onRepeatModeChanged(repeatMode: Int) = publish()
        override fun onQueueChanged(queue: MutableList<MediaSessionCompat.QueueItem>?) {
            readQueue(queue)
            publish()
        }
        override fun onSessionDestroyed() {
            detach()
            refreshSessions()
        }
    }

    fun hasAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun start() {
        if (!hasAccess()) {
            stop()
            _state.value = idleState(hasAccess = false)
            return
        }
        if (!listening) {
            try {
                sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listener, handler)
                listening = true
            } catch (e: SecurityException) {
                _state.value = idleState(hasAccess = false)
                return
            }
        }
        refreshSessions()
    }

    fun stop() {
        if (listening) {
            runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsListener) }
            listening = false
        }
        detach()
    }

    private fun refreshSessions() {
        val sessions = try {
            sessionManager.getActiveSessions(listener)
        } catch (e: SecurityException) {
            null
        }
        select(sessions)
    }

    private fun select(sessions: List<MediaController>?) {
        val chosen = sessions?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions?.firstOrNull()
        if (chosen == null) {
            detach()
            _state.value = idleState(hasAccess = true)
            return
        }
        if (controller?.sessionToken?.token == chosen.sessionToken) {
            publish()
            return
        }
        detach()
        val compat = runCatching {
            MediaControllerCompat(context, MediaSessionCompat.Token.fromToken(chosen.sessionToken))
        }.getOrNull() ?: return
        compat.registerCallback(callback, handler)
        controller = compat
        lastPackage = chosen.packageName
        readQueue(runCatching { compat.queue }.getOrNull())
        publish()
    }

    private fun detach() {
        controller?.unregisterCallback(callback)
        controller = null
        wasPlaying = false
        queue = emptyList()
    }

    /** The queue of the player, as last told (read when it changes, not on every update). */
    private var queue: List<QueueEntry> = emptyList()

    private fun readQueue(items: List<MediaSessionCompat.QueueItem>?) {
        val next = items.orEmpty().take(MAX_QUEUE).map { item ->
            QueueEntry(
                item.queueId,
                item.description.title?.toString().orEmpty(),
                item.description.subtitle?.toString().orEmpty(),
            )
        }
        if (next != queue) queue = next
    }

    /** The icons of the players' own buttons, by package and resource. */
    private val actionIcons = HashMap<String, ImageBitmap?>()

    private fun extrasOf(pkg: String?, playback: PlaybackStateCompat?): List<PlayerAction> {
        val actions = playback?.customActions.orEmpty()
        if (actions.isEmpty() || pkg == null) return emptyList()
        val next = actions.take(4).map { action ->
            val icon = actionIcons.getOrPut("$pkg/${action.icon}") {
                runCatching {
                    val res = context.packageManager.getResourcesForApplication(pkg)
                    ResourcesCompat.getDrawable(res, action.icon, null)?.toBitmap(72, 72)?.asImageBitmap()
                }.getOrNull()
            }
            PlayerAction(action.action, action.name?.toString().orEmpty(), icon)
        }
        // the same buttons again: the same list, so nothing redraws
        return if (next == lastExtras) lastExtras else next.also { lastExtras = it }
    }

    private var lastExtras: List<PlayerAction> = emptyList()

    private fun publish() {
        val c = controller ?: return
        val meta = c.metadata
        val playback = c.playbackState
        val bitmap = meta?.getBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadataCompat.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON)
            ?: artFromUri(meta)
        if (bitmap !== lastBitmap) {
            // Every update (a pause, a seek) reads the metadata again and brings the same
            // cover as a new bitmap: the picture shown stays, or the card would fade
            // between two equal covers and flicker.
            val same = bitmap != null && lastArt != null && lastBitmap?.let { sameArt(it, bitmap) } == true
            lastBitmap = bitmap
            if (!same) lastArt = bitmap?.let { runCatching { it.asImageBitmap() }.getOrNull() }
        }
        val title = meta?.getString(MediaMetadataCompat.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE) ?: ""
        val artist = meta?.getString(MediaMetadataCompat.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val playing = when (playback?.state) {
            PlaybackStateCompat.STATE_PLAYING, PlaybackStateCompat.STATE_BUFFERING -> true
            // going to another song: it goes on doing what it did, so ▶ and the cover don't flicker
            PlaybackStateCompat.STATE_SKIPPING_TO_NEXT, PlaybackStateCompat.STATE_SKIPPING_TO_PREVIOUS,
            PlaybackStateCompat.STATE_SKIPPING_TO_QUEUE_ITEM, PlaybackStateCompat.STATE_CONNECTING,
            -> wasPlaying
            else -> false
        }
        wasPlaying = playing
        val shuffle = runCatching { c.shuffleMode }.getOrDefault(PlaybackStateCompat.SHUFFLE_MODE_NONE)
        if (title.isEmpty() && !playing) {
            _state.value = idleState(hasAccess = true)
            return
        }
        remember(c.packageName, title, artist, bitmap, lastArt)
        val album = meta?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM).orEmpty()
        _state.value = MediaState(
            hasAccess = true,
            active = title.isNotEmpty() || playing,
            title = title,
            artist = artist,
            art = lastArt,
            isPlaying = playing,
            position = playback?.position ?: 0L,
            duration = meta?.getLong(MediaMetadataCompat.METADATA_KEY_DURATION) ?: 0L,
            updatedAt = playback?.lastPositionUpdateTime?.takeIf { it > 0 } ?: SystemClock.elapsedRealtime(),
            speed = playback?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
            packageName = c.packageName ?: lastPackage,
            shuffle = shuffle == PlaybackStateCompat.SHUFFLE_MODE_ALL ||
                shuffle == PlaybackStateCompat.SHUFFLE_MODE_GROUP,
            album = album,
            albumArtist = meta?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() } ?: artist,
            repeat = runCatching { c.repeatMode }.getOrDefault(PlaybackStateCompat.REPEAT_MODE_NONE),
            queue = queue,
            queueId = playback?.activeQueueItemId ?: -1L,
            extras = extrasOf(c.packageName, playback),
        )
    }

    /** The picture of the cover of what plays (for the albums heard). */
    val coverBitmap: Bitmap? get() = lastBitmap

    /** Whether two covers are the same picture (the same pixels). */
    private fun sameArt(a: Bitmap, b: Bitmap): Boolean =
        a.width == b.width && a.height == b.height && runCatching { a.sameAs(b) }.getOrDefault(false)

    fun playPause() {
        val c = controller
        if (c == null) {
            sendKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            return
        }
        if (_state.value.isPlaying) c.transportControls.pause() else c.transportControls.play()
    }

    fun next() {
        controller?.transportControls?.skipToNext() ?: sendKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious() ?: sendKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    /** Jumps to [ms] into the song, if the player lets it. */
    fun seekTo(ms: Long) {
        controller?.transportControls?.seekTo(ms.coerceAtLeast(0L))
    }

    /** Repeat: off → all → one song → off. */
    fun cycleRepeat() {
        val c = controller ?: return
        c.transportControls.setRepeatMode(
            when (_state.value.repeat) {
                PlaybackStateCompat.REPEAT_MODE_NONE -> PlaybackStateCompat.REPEAT_MODE_ALL
                PlaybackStateCompat.REPEAT_MODE_ONE -> PlaybackStateCompat.REPEAT_MODE_NONE
                else -> PlaybackStateCompat.REPEAT_MODE_ONE
            },
        )
    }

    /** Jumps [deltaMs] back (negative) or ahead in the song. */
    fun jump(deltaMs: Long) {
        val s = _state.value
        val at = s.positionAt(SystemClock.elapsedRealtime()) + deltaMs
        seekTo(if (s.duration > 0) at.coerceIn(0L, s.duration) else at.coerceAtLeast(0L))
    }

    /** Plays the song [id] of the queue. */
    fun playQueueItem(id: Long) {
        controller?.transportControls?.skipToQueueItem(id)
    }

    /** One of the player's own buttons ([MediaState.extras]). */
    fun sendAction(action: String) {
        val c = controller ?: return
        val custom = c.playbackState?.customActions?.firstOrNull { it.action == action }
        c.transportControls.sendCustomAction(action, custom?.extras ?: Bundle())
    }

    // ------------------------------------------------------------ albums

    /**
     * Plays [album]. With the player running (or woken by the play key, when it was the
     * last one), it is asked through its media session, and the home screen stays. When
     * it doesn't answer, the player is opened with the album (Spotify: its link, which
     * starts it).
     */
    suspend fun play(album: SavedAlbum): PlayResult {
        val pkg = album.packageName ?: SPOTIFY
        if (context.packageManager.getLaunchIntentForPackage(pkg) == null) return PlayResult.NotInstalled
        var session = if (hasAccess()) sessionOf(pkg) else null
        if (session == null && hasAccess() && lastPackage == pkg) {
            // the system gives the play key to the last player: it starts without being opened
            sendKey(KeyEvent.KEYCODE_MEDIA_PLAY)
            session = awaitSession(pkg)
        }
        if (session != null) {
            val meta = session.metadata
            val playingAlbum = meta?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM)
            if (album.type == SpotifyType.Album && album.title.isNotBlank() && album.title.equals(playingAlbum, ignoreCase = true)) {
                // it is the album already playing (or paused): it goes on
                session.transportControls.play()
                return PlayResult.Playing
            }
            val before = fingerprint(session)
            val controls = session.transportControls
            if (album.uri != null) {
                controls.playFromUri(Uri.parse(album.uri), Bundle())
            } else {
                controls.playFromSearch(searchQuery(album), searchExtras(album))
            }
            if (awaitChange(session, before)) return PlayResult.Playing
        }
        return if (openWith(pkg, album)) PlayResult.Opened else PlayResult.NotInstalled
    }

    /** The media session of [pkg], when it has one. */
    private fun sessionOf(pkg: String): MediaControllerCompat? {
        val own = controller?.takeIf { it.packageName == pkg }
        if (own != null) return own
        val session = runCatching { sessionManager.getActiveSessions(listener) }.getOrNull()
            ?.firstOrNull { it.packageName == pkg } ?: return null
        return runCatching { MediaControllerCompat(context, MediaSessionCompat.Token.fromToken(session.sessionToken)) }.getOrNull()
    }

    private suspend fun awaitSession(pkg: String, timeoutMs: Long = 4_000L): MediaControllerCompat? {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < end) {
            sessionOf(pkg)?.let { return it }
            delay(200)
        }
        return null
    }

    private fun fingerprint(c: MediaControllerCompat): String {
        val meta = c.metadata
        val playing = c.playbackState?.state == PlaybackStateCompat.STATE_PLAYING
        return listOf(
            meta?.getString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID),
            meta?.getString(MediaMetadataCompat.METADATA_KEY_TITLE),
            meta?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM),
            playing.toString(),
        ).joinToString("|")
    }

    /** Whether the player started something else (or started playing) within [timeoutMs]. */
    private suspend fun awaitChange(c: MediaControllerCompat, before: String, timeoutMs: Long = 3_500L): Boolean {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < end) {
            delay(150)
            val now = runCatching { fingerprint(c) }.getOrNull() ?: return false
            if (now != before) return true
        }
        return false
    }

    /** Opens [pkg] with [album]: its link (Spotify plays it), or a search for it, or just the app. */
    private fun openWith(pkg: String, album: SavedAlbum): Boolean {
        val referrer = Uri.parse("android-app://" + context.packageName)
        val intents = buildList {
            val uri = album.uri
            if (uri != null) {
                // ":play" makes Spotify start it, not only show it
                if (album.type == SpotifyType.Album || album.type == SpotifyType.Playlist) {
                    add(Intent(Intent.ACTION_VIEW, Uri.parse("$uri:play")))
                }
                add(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
            } else {
                add(Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).putExtras(searchExtras(album)))
            }
            context.packageManager.getLaunchIntentForPackage(pkg)?.let(::add)
        }
        return intents.any { intent ->
            runCatching {
                context.startActivity(
                    intent.setPackage(pkg)
                        .putExtra(Intent.EXTRA_REFERRER, referrer)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.isSuccess
        }
    }

    private fun searchQuery(album: SavedAlbum): String = listOf(album.title, album.artist).filter { it.isNotBlank() }.joinToString(" ")

    /** What the player is asked for, in the words of a voice search ("play the album X of Y"). */
    private fun searchExtras(album: SavedAlbum): Bundle = Bundle().apply {
        putString(SearchManager.QUERY, searchQuery(album))
        when (album.type) {
            SpotifyType.Album -> {
                putString(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Albums.ENTRY_CONTENT_TYPE)
                putString(MediaStore.EXTRA_MEDIA_ALBUM, album.title)
                if (album.artist.isNotBlank()) putString(MediaStore.EXTRA_MEDIA_ARTIST, album.artist)
            }
            SpotifyType.Playlist -> {
                putString(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/playlist")
                putString("android.intent.extra.playlist", album.title)
            }
            SpotifyType.Artist -> {
                putString(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE)
                putString(MediaStore.EXTRA_MEDIA_ARTIST, album.title)
            }
            SpotifyType.Track -> {
                putString(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Media.ENTRY_CONTENT_TYPE)
                putString(MediaStore.EXTRA_MEDIA_TITLE, album.title)
                if (album.artist.isNotBlank()) putString(MediaStore.EXTRA_MEDIA_ARTIST, album.artist)
            }
            else -> Unit
        }
    }

    fun toggleShuffle() {
        val c = controller ?: return
        val on = _state.value.shuffle
        c.transportControls.setShuffleMode(
            if (on) PlaybackStateCompat.SHUFFLE_MODE_NONE else PlaybackStateCompat.SHUFFLE_MODE_ALL,
        )
    }

    /** Opens the app that is playing (or played last). */
    fun openPlayer(): Boolean {
        val pkg = controller?.packageName ?: lastPackage ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }

    /** Shows the system "play on" (speaker / bluetooth / cast) picker. */
    fun openOutputSwitcher() {
        if (Build.VERSION.SDK_INT >= 34) {
            val shown = runCatching { MediaRouter2.getInstance(context).showSystemOutputSwitcher() }
                .getOrDefault(false)
            if (shown) return
        }
        if (Build.VERSION.SDK_INT >= 31) {
            val sent = runCatching {
                context.sendBroadcast(
                    Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG")
                        .setPackage("com.android.systemui")
                        .putExtra("package_name", controller?.packageName ?: lastPackage ?: context.packageName),
                )
            }.isSuccess
            if (sent) return
        }
        runCatching {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private companion object {
        /** The most songs of the queue kept (a long playlist can have thousands). */
        const val MAX_QUEUE = 100
    }

    private fun sendKey(code: Int) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}
