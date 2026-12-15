package io.github.akiraaa47sketch.launcher.island

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.DisplayCutout
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.MediaRepository
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.ui.island.Island
import io.github.akiraaa47sketch.launcher.ui.island.IslandActions
import io.github.akiraaa47sketch.launcher.ui.island.IslandGeometry
import io.github.akiraaa47sketch.launcher.ui.island.IslandSizes
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import io.github.akiraaa47sketch.launcher.util.ComposeOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The island of the iPhone over every app, run by the accessibility service (which may
 * draw over everything). It follows the music, the notifications that last (calls,
 * timers, directions), the charger, the ringer and the headphones, and shows them
 * around the front camera. It hides with the screen off and while the phone lies down
 * (videos and games), and its window only takes the touches on the island itself.
 *
 * Everything here runs on the main thread.
 */
@MainThread
class IslandController(private val context: Context) : IslandActions {

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val windows = context.getSystemService(WindowManager::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)
    private val media = MediaRepository(context, remembers = false)

    private var started = false
    private var settingsJson: String? = null
    private var settings = LauncherSettings()
    private var music = MediaState()
    private var notes: List<LiveNote> = emptyList()
    private var ringing: Set<String> = emptySet()

    /** When the music was paused (SystemClock.elapsedRealtime), while it is. */
    private var pausedAt: Long? = null
    private var alert: IslandShow.Alert? = null
    private var alerts = 0L
    private var ringer: Int? = null

    /** What the user opened with a long press. */
    private var expandedId: String? = null

    /** The ringing call the user made small. */
    private var closedId: String? = null
    private var screenOn = true
    private var portrait = true

    /** The app on the screen: what it shows itself isn't in the island (like on the iPhone). */
    private var foreground: String? = null

    /** The charger came in with the screen off: it is told if the screen comes on with it. */
    private var chargingInTheDark: Pair<IslandAlert.Charging, Long>? = null

    /** What the island shows now. */
    var show: IslandShow by mutableStateOf(IslandShow.Hidden)
        private set

    private var geometry by mutableStateOf(IslandGeometry(screenWidth = 1, centerX = 0, centerY = 0, hole = 0))
    private var overlay: ComposeOverlay? = null

    /** The island's window while it shows. */
    internal val overlayView: View? get() = overlay?.view
    internal val windowParams: WindowManager.LayoutParams? get() = overlay?.params
    internal val islandGeometry: IslandGeometry get() = geometry

    private val refresh = Runnable { update() }
    private val alertEnds = Runnable {
        alert = null
        update()
    }
    private val collapseLater = Runnable { collapse() }

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key == "settings") readSettings()
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> screenChanged(false)
                Intent.ACTION_SCREEN_ON -> screenChanged(true)
                Intent.ACTION_POWER_CONNECTED -> alert(IslandAlert.Charging(batteryLevel()))
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    // the last change comes at once when listening starts: that one isn't news
                    if (!isInitialStickyBroadcast) ringerChanged(intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1))
                }
            }
        }
    }

    /** The headphones that were already there aren't news. */
    private val known = HashSet<Int>()
    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = devicesAdded(added.toList())
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) {
            for (d in removed) known.remove(d.id)
        }
    }

    fun start() {
        if (started) return
        started = true
        screenOn = context.getSystemService(PowerManager::class.java)?.isInteractive != false
        portrait = context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
        geometry = measure()
        readSettings()
        ringer = runCatching { audio?.ringerMode }.getOrNull()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        audio?.let { a ->
            runCatching { a.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull()?.forEach { known += it.id }
            runCatching { a.registerAudioDeviceCallback(devices, handler) }
        }
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        media.start()
        scope.launch { media.state.collect { mediaChanged(it) } }
        scope.launch { LiveNotifications.notes.collect { notesChanged(it) } }
        // the access to the notifications came (or came back): the players can be seen now
        scope.launch { LiveNotifications.connected.collect { if (it) media.start() } }
        update()
    }

    fun stop() {
        if (!started) return
        started = false
        scope.cancel()
        media.stop()
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { audio?.unregisterAudioDeviceCallback(devices) }
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        handler.removeCallbacksAndMessages(null)
        removeWindow()
        show = IslandShow.Hidden
    }

    /** The app whose screen is in front changed. */
    fun foregroundChanged(pkg: String?) {
        if (pkg == foreground) return
        foreground = pkg
        update()
    }

    /** The phone turned, or the screen changed (a foldable opened). */
    fun configurationChanged(config: Configuration) {
        portrait = config.orientation != Configuration.ORIENTATION_LANDSCAPE
        if (portrait) {
            val g = measure()
            if (g != geometry) {
                geometry = g
                overlay?.update { x = g.centerX - g.screenWidth / 2 }
            }
        }
        update()
    }

    private fun readSettings() {
        val json = prefs.getString("settings", null)
        if (json == settingsJson) return
        settingsJson = json
        settings = LauncherSettings.fromJson(json)
        if (!settings.island || !settings.islandAlerts) alert = null
        update()
    }

    internal fun mediaChanged(state: MediaState) {
        val wasPlaying = music.isPlaying
        music = state
        when {
            state.isPlaying -> pausedAt = null
            wasPlaying -> pausedAt = SystemClock.elapsedRealtime()
        }
        update()
    }

    internal fun notesChanged(list: List<LiveNote>) {
        val ringingNow = list.filter { it.kind == LiveKind.Ringing }.mapTo(HashSet()) { it.key }
        // a call that starts ringing comes first, even over what the user opened
        if (settings.islandLive && (ringingNow - ringing).isNotEmpty()) {
            expandedId = null
            handler.removeCallbacks(collapseLater)
        }
        ringing = ringingNow
        notes = list
        update()
    }

    internal fun screenChanged(on: Boolean) {
        if (on == screenOn) return
        screenOn = on
        if (!on) {
            alert = null
            expandedId = null
            handler.removeCallbacks(alertEnds)
            handler.removeCallbacks(collapseLater)
        } else {
            media.start()
        }
        update()
        // plugging the charger in often turns the screen on: tell it then
        val charging = chargingInTheDark
        chargingInTheDark = null
        if (on && charging != null && SystemClock.elapsedRealtime() - charging.second < 3_000) alert(charging.first)
    }

    private fun ringerChanged(mode: Int) {
        if (mode == ringer) return
        ringer = mode
        when (mode) {
            AudioManager.RINGER_MODE_SILENT -> RingerMode.Silent
            AudioManager.RINGER_MODE_VIBRATE -> RingerMode.Vibrate
            AudioManager.RINGER_MODE_NORMAL -> RingerMode.Sound
            else -> null
        }?.let { alert(IslandAlert.Ringer(it)) }
    }

    internal fun devicesAdded(added: List<AudioDeviceInfo>) {
        var found: IslandAlert.Headphones? = null
        for (d in added) {
            // the microphone of a headset isn't news either: only where the sound goes
            if (!known.add(d.id) || d.isSource) continue
            val wired = when {
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    d.type == AudioDeviceInfo.TYPE_USB_HEADSET -> true
                d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= 31 && d.type == AudioDeviceInfo.TYPE_BLE_HEADSET) -> false
                else -> continue
            }
            val name = d.productName?.toString()?.trim().orEmpty()
            val shown = if (wired || name.isEmpty() || name == Build.MODEL) "Fones de ouvido" else name
            if (found == null) found = IslandAlert.Headphones(shown, wired)
        }
        found?.let { alert(it) }
    }

    /** Tells something for a moment (charging, silent mode, headphones). */
    internal fun alert(a: IslandAlert) {
        if (!screenOn && a is IslandAlert.Charging) chargingInTheDark = a to SystemClock.elapsedRealtime()
        if (!started || !settings.island || !settings.islandAlerts || !screenOn || !portrait) return
        alert = IslandShow.Alert(a, ++alerts)
        handler.removeCallbacks(alertEnds)
        handler.postDelayed(alertEnds, IslandRules.ALERT_MS)
        update()
    }

    private fun batteryLevel(): Int {
        val level = context.getSystemService(BatteryManager::class.java)
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
        if (level in 1..100) return level
        val sticky = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
        val raw = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.takeIf { it > 0 } ?: 100
        return if (raw >= 0) (raw * 100 / scale).coerceIn(0, 100) else 0
    }

    /** Works out what the island shows, and puts it on the screen. */
    private fun update() {
        val s = settings
        val on = started && s.island && screenOn && portrait
        val now = SystemClock.elapsedRealtime()
        // the open player stays while it is open, even paused
        val musicShown = IslandRules.musicShown(music, pausedAt, now) ||
            (expandedId == Live.MUSIC && music.active && !music.remembered)
        val front = foreground
        val lives = if (on) {
            IslandRules.lives(
                music = music.takeIf { s.islandMusic && musicShown && (front == null || it.packageName != front) },
                notes = if (s.islandLive) notes.filter { it.packageName != front } else emptyList(),
            )
        } else {
            emptyList()
        }
        if (expandedId != null && lives.none { it.id == expandedId }) {
            expandedId = null
            handler.removeCallbacks(collapseLater)
        }
        if (closedId != null && lives.none { it.id == closedId && (it as? Live.Note)?.note?.kind == LiveKind.Ringing }) {
            closedId = null
        }
        val next = if (on) IslandRules.show(lives, alert.takeIf { s.islandAlerts }, expandedId, closedId) else IslandShow.Hidden
        // paused a moment ago: the music goes when its moment is up
        handler.removeCallbacks(refresh)
        val paused = pausedAt
        if (on && paused != null && !music.isPlaying && lives.any { it is Live.Music }) {
            handler.postDelayed(refresh, (paused + IslandRules.MUSIC_GRACE_MS - now).coerceAtLeast(1))
        }
        set(next, animate = started && screenOn && portrait)
    }

    /**
     * @param animate false when the island must go at once (the screen went off, the
     *   phone lay down), true when it can go back into the camera first.
     */
    private fun set(next: IslandShow, animate: Boolean) {
        show = next
        if (next == IslandShow.Hidden) {
            if (animate) overlay?.let { o -> flags(o, next) } else removeWindow()
            return
        }
        val o = overlay ?: addWindow() ?: return
        flags(o, next)
    }

    private fun flags(o: ComposeOverlay, s: IslandShow) {
        var f = BASE_FLAGS
        // a touch out of the open island closes it
        if (s is IslandShow.Expanded) f = f or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        if (s == IslandShow.Hidden) f = f or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        if (o.params.flags != f) o.update { flags = f }
    }

    private fun addWindow(): ComposeOverlay? {
        val g = geometry
        val sizes = IslandSizes(g, context.resources.displayMetrics.density)
        val start = sizes.window(sizes.dot, sizes.dot)
        val params = WindowManager.LayoutParams(
            start.width,
            start.height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            BASE_FLAGS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = g.centerX - g.screenWidth / 2
            y = 0
            title = "Ilha"
            if (Build.VERSION.SDK_INT >= 30) {
                // over the status bar and around the camera, whatever their insets
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
            } else if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val theme = ThemeColors(settings.colorMode.shift(null))
        val o = ComposeOverlay(context, params, onOutside = ::collapse) {
            CompositionLocalProvider(LocalTheme provides theme) {
                Island(
                    show = show,
                    geometry = geometry,
                    actions = this@IslandController,
                    onWindow = ::resize,
                    onGone = ::gone,
                )
            }
        }
        if (!o.added) {
            o.remove()
            return null
        }
        overlay = o
        return o
    }

    private fun resize(size: IntSize) {
        val o = overlay ?: return
        if (o.params.width == size.width && o.params.height == size.height) return
        o.update {
            width = size.width
            height = size.height
        }
    }

    /** The island went back into the camera. */
    private fun gone() {
        if (show == IslandShow.Hidden) removeWindow()
    }

    private fun removeWindow() {
        overlay?.remove()
        overlay = null
    }

    /** Where the front camera is, from the screen's cutout (the middle of the top if there is none). */
    private fun measure(): IslandGeometry {
        val metrics = context.resources.displayMetrics
        val density = metrics.density
        val bounds = if (Build.VERSION.SDK_INT >= 30) {
            runCatching { windows.currentWindowMetrics.bounds }.getOrNull()?.takeUnless { it.isEmpty }
                ?: runCatching { windows.maximumWindowMetrics.bounds }.getOrNull()?.takeUnless { it.isEmpty }
        } else {
            null
        } ?: Rect(0, 0, metrics.widthPixels, metrics.heightPixels)
        val width = bounds.width().coerceAtLeast(1)
        val statusBar = if (Build.VERSION.SDK_INT >= 30) {
            runCatching { windows.currentWindowMetrics.windowInsets.getInsets(WindowInsets.Type.statusBars()).top }.getOrDefault(0)
        } else {
            0
        }.takeIf { it > 0 } ?: (24 * density).roundToInt()
        val hole = if (Build.VERSION.SDK_INT >= 29) cutout()?.let(::topHole) else null
        // a camera in the middle: the island goes around it; else it sits in the middle
        return if (hole != null && abs(hole.centerX() - width / 2f) < width * 0.15f) {
            IslandGeometry(
                screenWidth = width,
                centerX = hole.centerX().roundToInt(),
                centerY = hole.centerY().roundToInt(),
                hole = min(hole.width(), hole.height()).roundToInt(),
            )
        } else {
            IslandGeometry(
                screenWidth = width,
                centerX = width / 2,
                centerY = max(hole?.centerY()?.roundToInt() ?: 0, statusBar / 2),
                hole = 0,
            )
        }
    }

    @RequiresApi(29)
    private fun cutout(): DisplayCutout? {
        if (Build.VERSION.SDK_INT >= 30) {
            runCatching { windows.currentWindowMetrics.windowInsets.displayCutout }.getOrNull()?.let { return it }
        }
        return runCatching {
            context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)?.cutout
        }.getOrNull()
    }

    /** The camera at the top of the screen: the outline of the hole where it is known. */
    @RequiresApi(29)
    private fun topHole(cutout: DisplayCutout): RectF? {
        val top = cutout.boundingRectTop
        if (top.isEmpty) return null
        val rect = RectF(top)
        if (Build.VERSION.SDK_INT >= 31) {
            val path = cutout.cutoutPath
            if (path != null) {
                val bounds = RectF()
                path.computeBounds(bounds, true)
                if (bounds.intersect(rect)) return bounds
            }
        }
        return rect
    }

    // what a touch on the island does

    override fun open(show: IslandShow) {
        when (show) {
            is IslandShow.Compact -> openLive(show.live)
            is IslandShow.Expanded -> {
                openLive(show.live)
                if (expandedId == null) closedId = show.live.id
            }
            is IslandShow.Alert -> {
                when (show.alert) {
                    is IslandAlert.Charging -> startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
                    is IslandAlert.Ringer -> startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
                    is IslandAlert.Headphones -> media.openOutputSwitcher()
                }
                alert = null
                handler.removeCallbacks(alertEnds)
            }
            IslandShow.Hidden -> Unit
        }
        expandedId = null
        handler.removeCallbacks(collapseLater)
        update()
    }

    private fun openLive(live: Live) {
        when (live) {
            is Live.Music -> media.openPlayer()
            is Live.Note -> send(live.note.open)
        }
    }

    override fun expand(live: Live) {
        expandedId = live.id
        closedId = null
        touched()
        update()
    }

    override fun collapse() {
        handler.removeCallbacks(collapseLater)
        val current = show
        if (expandedId != null) {
            // paused in the open player: it stays small for a moment
            if (expandedId == Live.MUSIC && !music.isPlaying) pausedAt = SystemClock.elapsedRealtime()
            expandedId = null
        } else if (current is IslandShow.Expanded) {
            closedId = current.live.id
        } else {
            return
        }
        update()
    }

    override fun playPause() {
        media.playPause()
        touched()
    }

    override fun next() {
        media.next()
        touched()
    }

    override fun previous() {
        media.previous()
        touched()
    }

    override fun output() {
        media.openOutputSwitcher()
        collapse()
    }

    override fun action(note: LiveNote, action: LiveAction) {
        send(action.intent)
        if (expandedId != null) touched()
    }

    /** The open island goes back to small a while after the last touch. */
    private fun touched() {
        handler.removeCallbacks(collapseLater)
        if (expandedId != null) handler.postDelayed(collapseLater, IslandRules.EXPANDED_MS)
    }

    private fun startActivity(intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Sends what an app gave (open the call, answer, pause the timer…), allowed to open its screen. */
    private fun send(intent: PendingIntent?) {
        if (intent == null) return
        runCatching {
            if (Build.VERSION.SDK_INT >= 34) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                intent.send(context, 0, null, null, null, null, options.toBundle())
            } else {
                intent.send()
            }
        }
    }

    private companion object {
        const val BASE_FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
    }
}
