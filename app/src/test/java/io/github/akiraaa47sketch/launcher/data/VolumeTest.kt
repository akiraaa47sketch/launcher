package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VolumeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val audio = context.getSystemService(AudioManager::class.java)
    private val volume = VolumeControl(context)
    private val max get() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    @Before
    fun start() {
        audio.mode = AudioManager.MODE_NORMAL
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, max / 2, 0)
    }

    @Test
    fun theKeysMoveTheMusicVolumeStepByStep() {
        val before = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val up = volume.step(up = true)
        assertEquals(before + 1, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
        assertEquals((before + 1f) / max, up.level, 0.001f)
        assertEquals(0, up.pastEnd)
        volume.step(up = false)
        volume.step(up = false)
        assertEquals(before - 1, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
    }

    @Test
    fun pastTheEndsTheBarIsToldWhichWay() {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, max, 0)
        assertEquals(VolumeEvent(1f, pastEnd = 1), volume.step(up = true))
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        assertEquals(VolumeEvent(0f, pastEnd = -1), volume.step(up = false))
    }

    @Test
    fun theFingerSetsItAndGetsTheNearestStep() {
        val got = volume.set(0.52f)
        val index = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        assertEquals(Math.round(0.52f * max), index)
        assertEquals(index.toFloat() / max, got, 0.001f)
        assertEquals(0f, volume.set(-0.3f), 0.001f)
        assertEquals(1f, volume.set(1.4f), 0.001f)
    }

    @Test
    fun callsKeepTheirOwnVolume() {
        assertTrue(volume.handlesKeys())
        audio.mode = AudioManager.MODE_IN_CALL
        assertFalse(volume.handlesKeys())
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        assertFalse(volume.handlesKeys())
    }

    @Test
    fun eachSoundOfThePanelHasItsOwnVolume() {
        for (stream in VolumeStream.entries) {
            val got = volume.set(stream, 0.5f)
            val max = audio.getStreamMaxVolume(stream.stream)
            assertEquals(stream.title, Math.round(0.5f * max), audio.getStreamVolume(stream.stream))
            assertEquals(stream.title, got, volume.level(stream), 0.001f)
        }
        // the ring at nothing: the alarm keeps its own
        volume.set(VolumeStream.Alarm, 1f)
        assertEquals(0f, volume.set(VolumeStream.Ring, 0f), 0.001f)
        assertEquals(1f, volume.level(VolumeStream.Alarm), 0.001f)
        assertEquals(0, audio.getStreamVolume(AudioManager.STREAM_RING))
        // the media volume is the bar's
        volume.set(VolumeStream.Media, 0.25f)
        assertEquals(volume.level(), volume.level(VolumeStream.Media), 0.001f)
        assertEquals(Math.round(0.25f * max), audio.getStreamVolume(AudioManager.STREAM_MUSIC))
    }

    @Test
    fun theNewSettingsAreKept() {
        val changed = LauncherSettings(
            islandTap = IslandTap.OpenApp,
            islandColor = IslandColor.White,
            islandGlow = true,
            islandHaptics = false,
            islandNotices = false,
            islandNoticeSeconds = 9,
            islandNoticeLocked = true,
            islandCharging = false,
            islandRinger = true,
            islandHeadphones = false,
            badges = BadgeStyle.Count,
            themedIcons = true,
            themedAll = false,
        )
        assertEquals(changed, LauncherSettings.fromJson(changed.toJson()))
        // saved by an older version: the island's alerts were one switch
        val old = JSONObject(LauncherSettings().toJson()).apply {
            listOf("islandCharging", "islandRinger", "islandHeadphones", "islandTap", "badges", "themedIcons").forEach { remove(it) }
            put("islandAlerts", false)
        }.toString()
        val read = LauncherSettings.fromJson(old)
        assertFalse(read.islandCharging || read.islandRinger || read.islandHeadphones)
        assertFalse(read.islandAlerts)
        // a tap opens the island, the dots show, the icons keep their colours
        assertEquals(IslandTap.Expand, read.islandTap)
        assertEquals(BadgeStyle.Dot, read.badges)
        assertFalse(read.themedIcons)
        assertEquals(15, LauncherSettings.fromJson("""{"islandNoticeSeconds":99}""").islandNoticeSeconds)
    }

    @Test
    fun theSettingsOfTheBarAreKept() {
        val changed = LauncherSettings(volumeHud = false, volumeSide = VolumeSide.Right, drawerStyle = DrawerStyle.Grid)
        assertEquals(changed, LauncherSettings.fromJson(changed.toJson()))
        // saved by an older version: the bar is on, on the left
        val old = JSONObject(LauncherSettings().toJson()).apply {
            remove("volumeHud")
            remove("volumeSide")
        }.toString()
        val read = LauncherSettings.fromJson(old)
        assertTrue(read.volumeHud)
        assertEquals(VolumeSide.Left, read.volumeSide)
        assertEquals(VolumeSide.Left, LauncherSettings.fromJson("""{"volumeSide":"Middle"}""").volumeSide)
    }

    @Test
    fun theBluetoothDeviceTheSoundGoesTo() {
        val speaker = AudioOutput(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, android.os.Build.MODEL)
        val wired = AudioOutput(android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES, "USB-C")
        val buds = AudioOutput(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, " Galaxy Buds2 ")
        assertEquals(null, BluetoothAudio.nameOf(listOf(speaker, wired)))
        assertEquals("Galaxy Buds2", BluetoothAudio.nameOf(listOf(speaker, buds)))
        // a device without a name of its own
        assertEquals("Bluetooth", BluetoothAudio.nameOf(listOf(AudioOutput(android.media.AudioDeviceInfo.TYPE_BLE_HEADSET, null))))
        assertEquals("Bluetooth", BluetoothAudio.nameOf(listOf(AudioOutput(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, android.os.Build.MODEL))))
        // no Bluetooth on the phone in the tests: the keys say nothing about it
        assertEquals(null, VolumeControl(androidx.test.core.app.ApplicationProvider.getApplicationContext()).step(up = true).bluetooth)
    }
}
