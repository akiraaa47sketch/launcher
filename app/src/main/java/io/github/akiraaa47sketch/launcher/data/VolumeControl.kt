package io.github.akiraaa47sketch.launcher.data

import android.content.ComponentName
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Build
import io.github.akiraaa47sketch.launcher.media.MediaListenerService
import kotlin.math.roundToInt

/**
 * A change of the volume: the new [level] (0..1) and, when a key pushed past the end
 * of the bar, which way it pushed (+1 up, -1 down), so the bar can stretch.
 * [bluetooth] is the name of the Bluetooth device the sound goes to (fones, caixa de
 * som…), null while it plays on the phone.
 */
data class VolumeEvent(val level: Float, val pastEnd: Int = 0, val bluetooth: String? = null)

/** A device sound can go to: its type (AudioDeviceInfo.TYPE_*) and the name it gives. */
data class AudioOutput(val type: Int, val name: String?)

/** The Bluetooth devices sound can go to. */
object BluetoothAudio {
    private val types = setOf(
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_HEARING_AID,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        AudioDeviceInfo.TYPE_BLE_BROADCAST,
    )

    fun isBluetooth(type: Int): Boolean = type in types

    /**
     * The name to show for the Bluetooth device among [outputs] (the first one), or
     * null if none of them is Bluetooth. A device without a name of its own (or that
     * gives the phone's) is just "Bluetooth".
     */
    fun nameOf(outputs: List<AudioOutput>): String? {
        val device = outputs.firstOrNull { isBluetooth(it.type) } ?: return null
        val name = device.name?.trim().orEmpty()
        return if (name.isEmpty() || name == Build.MODEL) "Bluetooth" else name
    }
}

/** The volumes of the phone the panel of the bar shows; the keys change [Media]. */
enum class VolumeStream(val title: String, val stream: Int) {
    Media("Mídia", AudioManager.STREAM_MUSIC),
    Ring("Toque", AudioManager.STREAM_RING),
    Notification("Notificações", AudioManager.STREAM_NOTIFICATION),
    Alarm("Alarme", AudioManager.STREAM_ALARM),
    Call("Chamadas", AudioManager.STREAM_VOICE_CALL),
}

/** The volumes the panel of the bar changes. */
interface VolumeLevels {
    /** The volume, 0..1. */
    fun level(stream: VolumeStream): Float

    /** Sets the volume to [fraction] (0..1); returns the level it got to (the phone may say no). */
    fun set(stream: VolumeStream, fraction: Float): Float
}

/** The media volume, which the volume keys change while no call is going on, and the others of the panel. */
class VolumeControl(context: Context) : VolumeLevels {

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

    private fun bounds(audio: AudioManager, stream: Int = STREAM): IntRange {
        val min = if (Build.VERSION.SDK_INT >= 28) runCatching { audio.getStreamMinVolume(stream) }.getOrDefault(0) else 0
        return min..audio.getStreamMaxVolume(stream)
    }

    /** The media volume, 0..1. */
    fun level(): Float = level(VolumeStream.Media)

    override fun level(stream: VolumeStream): Float {
        val audio = audio ?: return 0f
        val range = bounds(audio, stream.stream)
        val span = range.last - range.first
        if (span <= 0) return 0f
        return ((audio.getStreamVolume(stream.stream) - range.first).toFloat() / span).coerceIn(0f, 1f)
    }

    /**
     * The name of the Bluetooth device the music plays on, or null when it plays on
     * the phone (or on wired headphones). From Android 13 the phone says where the
     * media goes; before, a Bluetooth device that is connected and taking the sound.
     */
    fun bluetooth(): String? {
        val audio = audio ?: return null
        if (Build.VERSION.SDK_INT >= 33) {
            val routed = runCatching { audio.getAudioDevicesForAttributes(MEDIA) }.getOrNull()
            if (!routed.isNullOrEmpty()) return BluetoothAudio.nameOf(routed.map { AudioOutput(it.type, it.productName?.toString()) })
        }
        @Suppress("DEPRECATION")
        val a2dp = runCatching { audio.isBluetoothA2dpOn }.getOrDefault(false)
        val outputs = runCatching { audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
            .map { AudioOutput(it.type, it.productName?.toString()) }
            .filter { a2dp || it.type != AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }
        return BluetoothAudio.nameOf(outputs)
    }

    /** One press of a volume key. */
    fun step(up: Boolean): VolumeEvent {
        val audio = audio ?: return VolumeEvent(0f)
        val range = bounds(audio)
        val before = audio.getStreamVolume(STREAM)
        val bluetooth = bluetooth()
        if (up && before >= range.last) return VolumeEvent(1f, pastEnd = 1, bluetooth = bluetooth)
        if (!up && before <= range.first) return VolumeEvent(0f, pastEnd = -1, bluetooth = bluetooth)
        val direction = if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        runCatching { audio.adjustStreamVolume(STREAM, direction, 0) }
        if (up && audio.getStreamVolume(STREAM) == before) {
            // With headphones, the phone holds the volume back until the user agrees to
            // its hearing warning, and that warning only shows with the system's own bar.
            runCatching { audio.adjustStreamVolume(STREAM, direction, AudioManager.FLAG_SHOW_UI) }
        }
        return VolumeEvent(level(), bluetooth = bluetooth)
    }

    /** Sets the media volume to [fraction] (0..1) of the bar; returns the level it got to. */
    fun set(fraction: Float): Float = set(VolumeStream.Media, fraction)

    /**
     * Silencing the ringer or bringing it back can be refused (in Do Not Disturb,
     * without the access to it): the level stays where it was.
     */
    override fun set(stream: VolumeStream, fraction: Float): Float {
        val audio = audio ?: return 0f
        val range = bounds(audio, stream.stream)
        val target = range.first + (fraction.coerceIn(0f, 1f) * (range.last - range.first)).roundToInt()
        if (target != audio.getStreamVolume(stream.stream)) runCatching { audio.setStreamVolume(stream.stream, target, 0) }
        return level(stream)
    }

    private companion object {
        const val STREAM = AudioManager.STREAM_MUSIC
        val MEDIA: AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
    }
}
