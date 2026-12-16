package io.github.akiraaa47sketch.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.AudioManager
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.VolumeSide
import io.github.akiraaa47sketch.launcher.volume.VolumeKeyService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration

/**
 * The volume bar over the other apps (the accessibility service). On Android 15,
 * so that it runs apart from the other tests: the bar's window uses the main
 * thread's frame clock, which Robolectric would keep from an earlier test (whose
 * frames never come any more) if they ran together.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-420dpi")
class VolumeKeyServiceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val audio = context.getSystemService(AudioManager::class.java)
    private val max get() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    private val level get() = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
    private lateinit var service: VolumeKeyService

    @Before
    fun start() {
        MainActivity.focused = false
        save(LauncherSettings())
        audio.mode = AudioManager.MODE_NORMAL
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, max / 2, 0)
        shadowOf(context.getSystemService(PowerManager::class.java)).setIsInteractive(true)
        service = Robolectric.setupService(VolumeKeyService::class.java)
    }

    private fun save(settings: LauncherSettings) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("settings", settings.toJson()).commit()
    }

    private fun press(code: Int): Boolean =
        service.handleKey(KeyEvent(KeyEvent.ACTION_DOWN, code)) and service.handleKey(KeyEvent(KeyEvent.ACTION_UP, code))

    private fun idle(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    /** The bar waits a real moment (not the test's clock) before it goes. */
    private fun waitUntilGone() {
        repeat(50) {
            if (service.overlayView == null) return
            Thread.sleep(100)
            idle(100)
        }
    }

    private fun inFront(pkg: String, cls: String) {
        service.onAccessibilityEvent(
            AccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
                packageName = pkg
                className = cls
            },
        )
    }

    @Test
    fun theKeysShowTheBarOverAppsAndItGoesAway() {
        assertTrue(press(KeyEvent.KEYCODE_VOLUME_UP))
        assertTrue(press(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(max / 2 + 2, level)
        val view = service.overlayView
        assertNotNull(view)
        view!!
        idle(700)
        assertTrue(view.isAttachedToWindow)
        // the window holds the dark bar, by the left side
        val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        picture.captureRoboImage("screenshots/volume_window.png")
        val density = context.resources.displayMetrics.density
        val inside = picture.getPixel(((11 + 23) * density).toInt(), view.height / 3)
        assertTrue(Color.alpha(inside) > 200)
        assertEquals(0, Color.alpha(picture.getPixel(2, view.height / 3)))
        assertTrue(press(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertEquals(max / 2 + 1, level)
        // the same window, until the bar has gone
        assertTrue(view === service.overlayView)
        waitUntilGone()
        assertNull(service.overlayView)
        assertFalse(view.isAttachedToWindow)
        // and it comes back with the next press
        assertTrue(press(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertNotNull(service.overlayView)
    }

    @Test
    fun otherKeysAndOtherTimesGoOnAsUsual() {
        assertFalse(press(KeyEvent.KEYCODE_ENTER))
        // turned off in the settings
        save(LauncherSettings(volumeHud = false))
        assertFalse(press(KeyEvent.KEYCODE_VOLUME_UP))
        assertNull(service.overlayView)
        save(LauncherSettings(volumeSide = VolumeSide.Right))
        // during a call
        audio.mode = AudioManager.MODE_IN_CALL
        assertFalse(press(KeyEvent.KEYCODE_VOLUME_UP))
        audio.mode = AudioManager.MODE_NORMAL
        // with the screen off
        shadowOf(context.getSystemService(PowerManager::class.java)).setIsInteractive(false)
        assertFalse(press(KeyEvent.KEYCODE_VOLUME_UP))
        shadowOf(context.getSystemService(PowerManager::class.java)).setIsInteractive(true)
        // on the home screen, which shows its own glass bar
        MainActivity.focused = true
        assertFalse(press(KeyEvent.KEYCODE_VOLUME_UP))
        MainActivity.focused = false
        assertEquals(max / 2, level)
        assertTrue(press(KeyEvent.KEYCODE_VOLUME_UP))
    }

    @Test
    fun camerasAndClocksKeepTheirKeys() {
        val pm = shadowOf(context.packageManager)
        val camera = ComponentName("com.example.camera", "com.example.camera.Shoot")
        pm.addActivityIfNotPresent(camera)
        pm.addIntentFilterForActivity(
            camera,
            IntentFilter(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply { addCategory(Intent.CATEGORY_DEFAULT) },
        )
        val notes = ComponentName("com.example.notes", "com.example.notes.Main")
        pm.addActivityIfNotPresent(notes)

        inFront(camera.packageName, camera.className)
        assertFalse(press(KeyEvent.KEYCODE_VOLUME_UP))
        // a dialog over the camera is still the camera
        inFront("com.example.camera", "android.app.Dialog")
        assertFalse(press(KeyEvent.KEYCODE_VOLUME_UP))
        inFront(notes.packageName, notes.className)
        assertTrue(press(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(max / 2 + 1, level)
    }

    @Test
    fun holdingAKeyKeepsChangingTheVolume() {
        // the frames come with the test's clock only (else each frame moves the clock on,
        // and the key, held all along, would never let the bar settle)
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        // (the test's phone doesn't raise a volume from 0)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 1, 0)
        assertTrue(service.handleKey(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_UP)))
        assertEquals(2, level)
        // held: after a moment it goes on by itself, step by step
        idle(300)
        assertEquals(2, level)
        idle(400)
        val held = level
        assertTrue("went on: $held", held >= 5)
        assertTrue(service.handleKey(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_VOLUME_UP)))
        idle(1000)
        assertEquals(held, level)
        // a phone that repeats the key itself: its repeats, not ours as well
        val down = KeyEvent(0, 0, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_DOWN, 0)
        assertTrue(service.handleKey(down))
        assertEquals(held - 1, level)
        assertTrue(service.handleKey(KeyEvent.changeTimeRepeat(down, 500, 1)))
        assertEquals(held - 2, level)
        idle(1000)
        assertEquals(held - 2, level)
        assertTrue(service.handleKey(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_VOLUME_DOWN)))
        // held at the top: it stops there (a lost release doesn't go on for ever)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, max - 2, 0)
        assertTrue(service.handleKey(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_UP)))
        idle(2000)
        assertEquals(max, level)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, max - 3, 0)
        idle(2000)
        assertEquals(max - 3, level)
    }
}
