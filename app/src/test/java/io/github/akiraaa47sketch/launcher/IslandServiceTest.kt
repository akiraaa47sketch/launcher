package io.github.akiraaa47sketch.launcher

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Insets
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Display
import android.view.DisplayCutout
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.unit.IntSize
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.akiraaa47sketch.launcher.data.IslandTap
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.island.ActionTone
import io.github.akiraaa47sketch.launcher.island.IslandAlert
import io.github.akiraaa47sketch.launcher.island.IslandController
import io.github.akiraaa47sketch.launcher.island.IslandRules
import io.github.akiraaa47sketch.launcher.island.IslandShow
import io.github.akiraaa47sketch.launcher.island.Live
import io.github.akiraaa47sketch.launcher.island.LiveAction
import io.github.akiraaa47sketch.launcher.island.LiveKind
import io.github.akiraaa47sketch.launcher.island.LiveNote
import io.github.akiraaa47sketch.launcher.island.LiveNotifications
import io.github.akiraaa47sketch.launcher.island.Notice
import io.github.akiraaa47sketch.launcher.island.RingerMode
import io.github.akiraaa47sketch.launcher.ui.island.IslandGeometry
import io.github.akiraaa47sketch.launcher.ui.island.IslandSizes
import io.github.akiraaa47sketch.launcher.volume.VolumeKeyService
import org.junit.After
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
import org.robolectric.shadows.AudioDeviceInfoBuilder
import java.time.Duration
import kotlin.math.roundToInt

/**
 * The island over the other apps (the accessibility service's window). On Android 15,
 * like the volume bar, so that its window runs apart from the tests of the home screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-420dpi")
class IslandServiceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val density get() = context.resources.displayMetrics.density
    private lateinit var service: VolumeKeyService
    private var island: IslandController? = null

    private val song = MediaState(
        hasAccess = true,
        active = true,
        title = "My Own Summer",
        artist = "Deftones",
        isPlaying = true,
        position = 58_000,
        duration = 214_000,
        updatedAt = SystemClock.elapsedRealtime(),
        packageName = "com.spotify.music",
    )

    @Before
    fun start() {
        save(LauncherSettings())
        shadowOf(context.getSystemService(PowerManager::class.java)).setIsInteractive(true)
        LiveNotifications.clear()
        service = Robolectric.setupService(VolumeKeyService::class.java)
    }

    @After
    fun end() {
        island?.stop()
    }

    private fun startIsland(): IslandController = IslandController(service).also {
        island = it
        it.start()
        idle()
    }

    private fun save(settings: LauncherSettings) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("settings", settings.toJson()).commit()
    }

    /**
     * Runs what waits on the main thread. The changes of state are passed on first, as
     * the app's snapshot manager does on a phone (here it may belong to an earlier test).
     */
    private fun idle() {
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun idle(ms: Long) {
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    }

    private fun send(intent: Intent) {
        context.sendBroadcast(intent)
        idle()
    }

    /** Some of the island's moves wait a real moment (not the test's clock). */
    private fun waitUntil(what: String, done: () -> Boolean) {
        repeat(100) {
            if (done()) return
            Thread.sleep(10)
            idle(40)
        }
        assertTrue(what, done())
    }

    private fun picture(view: View, name: String): Bitmap {
        val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        picture.captureRoboImage("screenshots/$name.png")
        return picture
    }

    /** A finger put on [view] and lifted. */
    private fun tap(view: View) {
        val t = SystemClock.uptimeMillis()
        view.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 10f, 10f, 0))
        view.dispatchTouchEvent(MotionEvent.obtain(t, t + 60, MotionEvent.ACTION_UP, 10f, 10f, 0))
        idle()
    }

    private fun activity(action: String) = PendingIntent.getActivity(
        context, action.hashCode(), Intent(action, Uri.parse("test://$action")), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun screenWidth() = service.getSystemService(WindowManager::class.java).currentWindowMetrics.bounds.width()

    private fun has(flags: Int, flag: Int) = flags and flag != 0

    @Test
    fun itSitsAroundTheCameraInTheMiddleAndInTheMiddleOtherwise() {
        val width = screenWidth()
        val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        // a hole of 42 px whose middle is 47 px from the top
        val hole = Rect(width / 2 - 21, 26, width / 2 + 21, 68)
        shadowOf(display).setDisplayCutout(DisplayCutout(Insets.of(0, 110, 0, 0), null, hole, null, null))
        val island = startIsland()
        assertEquals(IslandGeometry(screenWidth = width, centerX = width / 2, centerY = 47, hole = 42), island.islandGeometry)
        island.mediaChanged(song)
        idle(1500)
        val params = island.windowParams!!
        assertEquals(Gravity.TOP or Gravity.CENTER_HORIZONTAL, params.gravity)
        assertEquals(0, params.x)
        assertEquals(0, params.y)
        val view = island.overlayView!!
        val sizes = IslandSizes(island.islandGeometry, density)
        assertEquals(sizes.window(sizes.height, settled = true), IntSize(view.width, view.height))
        // black around the camera, nothing above the island
        val picture = picture(view, "island_window_camera")
        assertTrue(sizes.top > 4)
        assertTrue(Color.alpha(picture.getPixel(view.width / 2, 47)) > 240)
        assertEquals(0, Color.alpha(picture.getPixel(view.width / 2, 1)))

        // a camera in a corner: the island stays in the middle, in the line of the camera
        island.stop()
        shadowOf(display).setDisplayCutout(DisplayCutout(Insets.of(0, 110, 0, 0), null, Rect(60, 26, 102, 68), null, null))
        val other = startIsland()
        assertEquals(width / 2, other.islandGeometry.centerX)
        assertEquals(47, other.islandGeometry.centerY)
        assertEquals(0, other.islandGeometry.hole)
    }

    @Test
    fun musicShowsOverTheAppsOpensAndGoesAwayAfterAPause() {
        val island = startIsland()
        assertEquals(IslandShow.Hidden, island.show)
        assertNull(island.overlayView)

        island.mediaChanged(song)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
        val view = island.overlayView
        assertNotNull(view)
        view!!
        val params = island.windowParams!!
        assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, params.type)
        assertTrue(has(params.flags, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE))
        assertTrue(has(params.flags, WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL))
        assertTrue(has(params.flags, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN))
        assertFalse(has(params.flags, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH))
        assertEquals(WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS, params.layoutInDisplayCutoutMode)
        assertEquals(0, params.fitInsetsTypes)
        idle(1500)
        assertTrue(view.isAttachedToWindow)
        // settled: the window is as wide as the island ever gets, so that the island never
        // moves sideways, and as tall as the island; it takes no touches...
        val sizes = IslandSizes(island.islandGeometry, density)
        assertEquals(sizes.window(sizes.height, settled = true), IntSize(params.width, params.height))
        assertEquals(sizes.windowWidth, params.width)
        assertTrue(has(params.flags, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE))
        // ...the window over the island takes them, just its size: a touch next to it reaches the app
        val pad = island.touchParams!!
        assertEquals(IntSize((176 * density).roundToInt(), sizes.height.roundToInt()), IntSize(pad.width, pad.height))
        assertEquals(sizes.top.roundToInt(), pad.y)
        assertEquals(params.x, pad.x)
        assertFalse(has(pad.flags, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE))
        val small = picture(view, "island_window_music")
        assertTrue(Color.alpha(small.getPixel(view.width / 2, view.height / 2)) > 240)
        // round ends, and nothing beside the island
        val left = (view.width - (176 * density).roundToInt()) / 2
        assertEquals(0, Color.alpha(small.getPixel(left + 1, sizes.top.roundToInt() + 1)))
        assertEquals(0, Color.alpha(small.getPixel(0, 0)))

        // a tap opens the island (not the player), and the window grows; a touch outside closes it
        tap(island.touchView!!)
        assertEquals(IslandShow.Expanded(Live.Music(song)), island.show)
        assertNull(shadowOf(context as Application).nextStartedActivity)
        assertTrue(has(params.flags, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH))
        assertFalse(has(params.flags, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE))
        // the open island takes its own touches
        assertTrue(has(island.touchParams!!.flags, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE))
        idle(1500)
        assertEquals(sizes.window(188 * density, settled = true), IntSize(view.width, view.height))
        // as wide as before: opening and closing don't move it sideways
        assertEquals(sizes.windowWidth, view.width)
        picture(view, "island_window_open")
        view.dispatchTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_OUTSIDE, 0f, 0f, 0))
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
        assertFalse(has(params.flags, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH))

        // left open, it goes back to small by itself
        island.expand(Live.Music(song))
        idle(IslandRules.EXPANDED_MS)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)

        // paused: it stays a moment, then goes back into the camera
        val paused = song.copy(isPlaying = false)
        island.mediaChanged(paused)
        assertEquals(IslandShow.Compact(Live.Music(paused)), island.show)
        idle(IslandRules.MUSIC_GRACE_MS - 500)
        assertEquals(IslandShow.Compact(Live.Music(paused)), island.show)
        idle(600)
        assertEquals(IslandShow.Hidden, island.show)
        // it takes no touches while it goes, and its window goes with it
        assertTrue(has(params.flags, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE))
        waitUntil("the window goes") { island.overlayView == null }
        idle()
        assertFalse(view.isAttachedToWindow)

        // playing again: it comes back
        island.mediaChanged(song)
        assertNotNull(island.overlayView)
    }

    @Test
    fun chargingSilentModeAndHeadphonesShowForAMoment() {
        val island = startIsland()
        shadowOf(context.getSystemService(BatteryManager::class.java)).setIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY, 76)
        send(Intent(Intent.ACTION_POWER_CONNECTED))
        assertEquals(IslandAlert.Charging(76), (island.show as IslandShow.Alert).alert)
        assertNotNull(island.overlayView)
        idle(1500)
        picture(island.overlayView!!, "island_window_charging")
        idle(IslandRules.ALERT_MS)
        assertEquals(IslandShow.Hidden, island.show)

        fun ringer(mode: Int) = send(Intent(AudioManager.RINGER_MODE_CHANGED_ACTION).putExtra(AudioManager.EXTRA_RINGER_MODE, mode))
        ringer(AudioManager.RINGER_MODE_SILENT)
        val silent = island.show as IslandShow.Alert
        assertEquals(IslandAlert.Ringer(RingerMode.Silent), silent.alert)
        // the same mode again isn't news
        ringer(AudioManager.RINGER_MODE_SILENT)
        assertEquals(silent, island.show)
        ringer(AudioManager.RINGER_MODE_VIBRATE)
        assertEquals(IslandAlert.Ringer(RingerMode.Vibrate), (island.show as IslandShow.Alert).alert)

        // over the music for a moment, then the music again
        island.mediaChanged(song)
        val audio = context.getSystemService(AudioManager::class.java)
        val buds = AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP).build()
        shadowOf(audio).addOutputDevice(buds, true)
        idle()
        assertEquals(IslandAlert.Headphones("Fones de ouvido", wired = false), (island.show as IslandShow.Alert).alert)
        idle(IslandRules.ALERT_MS)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)

        // a tap on an alert opens what it is about (the battery)
        send(Intent(Intent.ACTION_POWER_CONNECTED))
        island.open(island.show)
        assertEquals(Intent.ACTION_POWER_USAGE_SUMMARY, shadowOf(context as Application).nextStartedActivity.action)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)

        // turned off in the settings
        save(LauncherSettings(islandCharging = false, islandRinger = false, islandHeadphones = false))
        idle()
        send(Intent(Intent.ACTION_POWER_CONNECTED))
        ringer(AudioManager.RINGER_MODE_NORMAL)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
    }

    @Test
    fun itGoesAtOnceWithTheScreenOffOrThePhoneLyingDown() {
        val island = startIsland()
        island.mediaChanged(song)
        idle(500)
        val view = island.overlayView!!
        send(Intent(Intent.ACTION_SCREEN_OFF))
        assertEquals(IslandShow.Hidden, island.show)
        assertNull(island.overlayView)
        assertFalse(view.isAttachedToWindow)
        send(Intent(Intent.ACTION_SCREEN_ON))
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
        assertNotNull(island.overlayView)

        // the charger turned the screen on: it is told once the screen is on
        send(Intent(Intent.ACTION_SCREEN_OFF))
        shadowOf(context.getSystemService(BatteryManager::class.java)).setIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY, 31)
        send(Intent(Intent.ACTION_POWER_CONNECTED))
        assertEquals(IslandShow.Hidden, island.show)
        send(Intent(Intent.ACTION_SCREEN_ON))
        assertEquals(IslandAlert.Charging(31), (island.show as IslandShow.Alert).alert)
        idle(IslandRules.ALERT_MS)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)

        // lying down (videos, games): no island
        val config = Configuration(context.resources.configuration)
        island.configurationChanged(Configuration(config).apply { orientation = Configuration.ORIENTATION_LANDSCAPE })
        idle()
        assertEquals(IslandShow.Hidden, island.show)
        assertNull(island.overlayView)
        island.configurationChanged(Configuration(config).apply { orientation = Configuration.ORIENTATION_PORTRAIT })
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)

        // turned off in the settings: it goes back into the camera
        save(LauncherSettings(island = false))
        idle()
        assertEquals(IslandShow.Hidden, island.show)
        waitUntil("the window goes") { island.overlayView == null }
        // music off, the rest on
        save(LauncherSettings(islandMusic = false))
        idle()
        assertEquals(IslandShow.Hidden, island.show)
    }

    @Test
    fun callsComeFirstAndATapOpensTheirApp() {
        val island = startIsland()
        val timer = LiveNote(
            key = "0|clock|1",
            packageName = "com.google.android.deskclock",
            kind = LiveKind.Timer,
            title = "Macarrão",
            clock = System.currentTimeMillis() + 245_000,
            open = activity("timer"),
            postedAt = 1,
        )
        island.mediaChanged(song)
        island.notesChanged(listOf(timer))
        // a timer comes before the music
        assertEquals(IslandShow.Compact(Live.Note(timer)), island.show)
        island.expand(Live.Music(song))
        assertEquals(IslandShow.Expanded(Live.Music(song)), island.show)

        // a call rings: it opens by itself, over what was open
        val ringing = LiveNote(
            key = "0|dialer|7",
            packageName = "com.google.android.dialer",
            kind = LiveKind.Ringing,
            title = "Ana",
            actions = listOf(
                LiveAction("Recusar", ActionTone.Decline, activity("decline")),
                LiveAction("Atender", ActionTone.Accept, activity("answer")),
            ),
            open = activity("call"),
            postedAt = 2,
        )
        island.notesChanged(listOf(timer, ringing))
        assertEquals(IslandShow.Expanded(Live.Note(ringing)), island.show)
        assertTrue(has(island.windowParams!!.flags, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH))
        island.action(ringing, ringing.actions[1])
        assertEquals("answer", shadowOf(context as Application).nextStartedActivity.action)
        // swiped up: small, but still the call
        island.collapse()
        assertEquals(IslandShow.Compact(Live.Note(ringing)), island.show)
        // answered: the same notification, now a call going on
        val call = ringing.copy(kind = LiveKind.Call, clock = System.currentTimeMillis(), actions = emptyList())
        island.notesChanged(listOf(timer, call))
        assertEquals(IslandShow.Compact(Live.Note(call)), island.show)

        // hung up: the timer again, and a tap opens the clock
        island.notesChanged(listOf(timer))
        island.open(island.show)
        assertEquals("timer", shadowOf(context as Application).nextStartedActivity.action)

        // calls and timers off in the settings: only the music
        save(LauncherSettings(islandLive = false))
        idle()
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
    }

    @Test
    fun whatTheAppInFrontShowsIsNotInTheIsland() {
        val island = startIsland()
        val timer = LiveNote(
            key = "0|clock|1",
            packageName = "com.google.android.deskclock",
            kind = LiveKind.Timer,
            title = "Macarrão",
            clock = System.currentTimeMillis() + 245_000,
        )
        island.mediaChanged(song)
        island.notesChanged(listOf(timer))
        assertEquals(IslandShow.Compact(Live.Note(timer)), island.show)
        // in the clock app the timer is on the screen already: the music shows
        island.foregroundChanged("com.google.android.deskclock")
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
        // in Spotify, nothing
        island.foregroundChanged("com.spotify.music")
        assertEquals(IslandShow.Compact(Live.Note(timer)), island.show)
        island.notesChanged(emptyList())
        assertEquals(IslandShow.Hidden, island.show)
        // back home: the music again
        island.foregroundChanged(context.packageName)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
    }

    @Test
    fun aTapOpensTheIslandOrTheAppAsTheSettingsSay() {
        val island = startIsland()
        val timer = LiveNote(
            key = "0|clock|1",
            packageName = "com.google.android.deskclock",
            kind = LiveKind.Timer,
            title = "Macarrão",
            clock = System.currentTimeMillis() + 245_000,
            open = activity("timer"),
        )
        island.notesChanged(listOf(timer))
        idle(1500)
        // as it comes: a tap opens the island
        tap(island.touchView!!)
        assertEquals(IslandShow.Expanded(Live.Note(timer)), island.show)
        assertNull(shadowOf(context as Application).nextStartedActivity)
        // holding it or swiping it up says the same
        island.collapse()
        assertEquals(IslandShow.Compact(Live.Note(timer)), island.show)

        // "Abrir o app" in the settings: a tap opens the clock, the island stays small
        save(LauncherSettings(islandTap = IslandTap.OpenApp))
        idle(1500)
        tap(island.touchView!!)
        assertEquals("timer", shadowOf(context as Application).nextStartedActivity.action)
        assertEquals(IslandShow.Compact(Live.Note(timer)), island.show)
    }

    @Test
    fun notificationsComeIntoTheIslandToReadAndAnswer() {
        val island = startIsland()
        island.mediaChanged(song)
        idle(1500)
        val small = island.overlayView!!.height
        val message = Notice(
            key = "0|com.whatsapp|7",
            packageName = "com.whatsapp",
            app = "WhatsApp",
            title = "Ana",
            text = "Chego em 10 minutos",
            actions = listOf(LiveAction("Marcar como lida", ActionTone.Plain, activity("read"))),
            open = activity("chat"),
            serial = 1,
        )
        island.noticeChanged(message)
        assertEquals(IslandShow.Banner(message), island.show)
        idle(1500)
        picture(island.overlayView!!, "island_window_notice")

        // a tap opens it to read, over the music; the window grows and a touch outside closes it
        val opened = SystemClock.uptimeMillis()
        tap(island.touchView!!)
        assertEquals(IslandShow.Banner(message, open = true), island.show)
        val params = island.windowParams!!
        assertTrue(has(params.flags, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH))
        idle(1500)
        val view = island.overlayView!!
        assertTrue(view.height > small)
        picture(view, "island_window_notice_open")
        // it stays open while it is read (counted from the tap: the clock also moves while it animates)
        idle(opened + IslandRules.NOTICE_MS + 1000 - SystemClock.uptimeMillis())
        assertEquals(IslandShow.Banner(message, open = true), island.show)
        // a button of the notification: it does what it says, and the music comes back
        island.noticeAction(message, message.actions[0])
        assertEquals("read", shadowOf(context as Application).nextStartedActivity.action)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)

        // left alone, it goes after a moment
        island.noticeChanged(message.copy(serial = 2))
        assertTrue(island.show is IslandShow.Banner)
        idle(LauncherSettings().islandNoticeSeconds * 1000L + 100)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
        // the same one again isn't news
        island.noticeChanged(message.copy(serial = 2))
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
        // a tap on the small one opens the chat, with "Abrir o app" in the settings
        save(LauncherSettings(islandTap = IslandTap.OpenApp))
        idle()
        island.noticeChanged(message.copy(serial = 3))
        island.tap(island.show)
        assertEquals("chat", shadowOf(context as Application).nextStartedActivity.action)
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)

        // the app in front shows its own
        island.foregroundChanged("com.whatsapp")
        island.noticeChanged(message.copy(serial = 4))
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
        island.foregroundChanged(context.packageName)
        // turned off in the island's settings: they stay in the notifications
        save(LauncherSettings(islandNotices = false))
        idle()
        island.noticeChanged(message.copy(serial = 5))
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
    }

    @Test
    fun theServiceRunsTheIsland() {
        assertNull(service.island)
        // what the system calls when the user turns the service on
        VolumeKeyService::class.java.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
        val island = service.island
        assertNotNull(island)
        island!!.mediaChanged(song)
        assertNotNull(island.overlayView)
        // the service tells the island which app is in front
        service.onAccessibilityEvent(
            android.view.accessibility.AccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
                packageName = context.packageName
                className = MainActivity::class.java.name
            },
        )
        assertEquals(IslandShow.Compact(Live.Music(song)), island.show)
        service.onUnbind(null)
        assertNull(service.island)
        assertEquals(IslandShow.Hidden, island.show)
        assertNull(island.overlayView)
    }
}
