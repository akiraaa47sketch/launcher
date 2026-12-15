package io.github.akiraaa47sketch.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaRouter2
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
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
) {
    fun positionAt(elapsedRealtime: Long): Long {
        if (!isPlaying || updatedAt == 0L) return position
        val p = position + ((elapsedRealtime - updatedAt) * speed).toLong()
        return if (duration > 0) p.coerceIn(0, duration) else p.coerceAtLeast(0)
    }

    val progress: Float get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
}

/** Follows the active media session (Spotify, YouTube Music, …) and controls it. */
class MediaRepository(private val context: Context) {

    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val listener = ComponentName(context, MediaListenerService::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val prefs = context.getSharedPreferences("media", Context.MODE_PRIVATE)

    private var controller: MediaControllerCompat? = null
    private var listening = false
    private var lastBitmap: Bitmap? = null
    private var lastArt: ImageBitmap? = null

    private var lastPackage: String?
        get() = prefs.getString("last_package", null)
        set(value) = prefs.edit().putString("last_package", value).apply()

    private val _state = MutableStateFlow(MediaState(packageName = lastPackage))
    val state: StateFlow<MediaState> = _state.asStateFlow()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { select(it) }

    private val callback = object : MediaControllerCompat.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadataCompat?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackStateCompat?) = publish()
        override fun onShuffleModeChanged(shuffleMode: Int) = publish()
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
            _state.value = MediaState(hasAccess = false, packageName = lastPackage)
            return
        }
        if (!listening) {
            try {
                sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listener, handler)
                listening = true
            } catch (e: SecurityException) {
                _state.value = MediaState(hasAccess = false, packageName = lastPackage)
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
            _state.value = MediaState(hasAccess = true, packageName = lastPackage)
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
        publish()
    }

    private fun detach() {
        controller?.unregisterCallback(callback)
        controller = null
    }

    private fun publish() {
        val c = controller ?: return
        val meta = c.metadata
        val playback = c.playbackState
        val bitmap = meta?.getBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadataCompat.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON)
        if (bitmap !== lastBitmap) {
            lastBitmap = bitmap
            lastArt = bitmap?.let { runCatching { it.asImageBitmap() }.getOrNull() }
        }
        val title = meta?.getString(MediaMetadataCompat.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE) ?: ""
        val artist = meta?.getString(MediaMetadataCompat.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val playing = playback?.state == PlaybackStateCompat.STATE_PLAYING ||
            playback?.state == PlaybackStateCompat.STATE_BUFFERING
        val shuffle = runCatching { c.shuffleMode }.getOrDefault(PlaybackStateCompat.SHUFFLE_MODE_NONE)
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
        )
    }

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

    private fun sendKey(code: Int) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}
