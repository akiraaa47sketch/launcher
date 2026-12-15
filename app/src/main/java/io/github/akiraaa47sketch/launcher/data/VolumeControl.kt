package io.github.akiraaa47sketch.launcher.data

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Build
import io.github.akiraaa47sketch.launcher.media.MediaListenerService
import kotlin.math.roundToInt

/**
 * A change of the volume: the new [level] (0..1) and, when a key pushed past the end
 * of the bar, which way it pushed (+1 up, -1 down), so the bar can stretch.
 */
data class VolumeEvent(val level: Float, val pastEnd: Int = 0)

/** The media volume, which the volume keys change while no call is going on. */
class VolumeControl(context: Context) {

    private val audio: AudioManager? = context.getSystemService(AudioManager::class.java)
    private val sessions: MediaSessionManager? = context.getSystemService(MediaSessionManager::class.java)
    private val listener = ComponentName(context, MediaListenerService::class.java)

    /**
     * Whether the keys should change the media volume here: not during calls (their
     * volume is another one) nor while music plays on another device.
     */
    fun handlesKeys(): Boolean {
        val audio = audio ?: return false
        return audio.mode == AudioManager.MODE_NORMAL && !audio.isVolumeFixed && !playsElsewhere()
    }

    /**
     * Music sent to another device (Spotify Connect, Chromecast): the keys change that
     * device's volume, which only the system can do. Without the access to the
     * notifications (the music card's) there is no way to know.
     */
    private fun playsElsewhere(): Boolean = try {
        sessions?.getActiveSessions(listener)?.any {
            it.playbackInfo?.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE
        } == true
    } catch (e: SecurityException) {
        false
    }

    private fun bounds(audio: AudioManager): IntRange {
        val min = if (Build.VERSION.SDK_INT >= 28) audio.getStreamMinVolume(STREAM) else 0
        return min..audio.getStreamMaxVolume(STREAM)
    }

    /** The volume, 0..1. */
    fun level(): Float {
        val audio = audio ?: return 0f
        val range = bounds(audio)
        val span = range.last - range.first
        if (span <= 0) return 0f
        return ((audio.getStreamVolume(STREAM) - range.first).toFloat() / span).coerceIn(0f, 1f)
    }

    /** One press of a volume key. */
    fun step(up: Boolean): VolumeEvent {
        val audio = audio ?: return VolumeEvent(0f)
        val range = bounds(audio)
        val before = audio.getStreamVolume(STREAM)
        if (up && before >= range.last) return VolumeEvent(1f, pastEnd = 1)
        if (!up && before <= range.first) return VolumeEvent(0f, pastEnd = -1)
        val direction = if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        runCatching { audio.adjustStreamVolume(STREAM, direction, 0) }
        if (up && audio.getStreamVolume(STREAM) == before) {
            // With headphones, the phone holds the volume back until the user agrees to
            // its hearing warning, and that warning only shows with the system's own bar.
            runCatching { audio.adjustStreamVolume(STREAM, direction, AudioManager.FLAG_SHOW_UI) }
        }
        return VolumeEvent(level())
    }

    /** Sets the volume to [fraction] (0..1) of the bar; returns the level it got to. */
    fun set(fraction: Float): Float {
        val audio = audio ?: return 0f
        val range = bounds(audio)
        val target = range.first + (fraction.coerceIn(0f, 1f) * (range.last - range.first)).roundToInt()
        if (target != audio.getStreamVolume(STREAM)) runCatching { audio.setStreamVolume(STREAM, target, 0) }
        return level()
    }

    private companion object {
        const val STREAM = AudioManager.STREAM_MUSIC
    }
}
