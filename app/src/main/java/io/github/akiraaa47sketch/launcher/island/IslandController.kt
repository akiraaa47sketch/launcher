package io.github.akiraaa47sketch.launcher.island

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.KeyguardManager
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
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import io.github.akiraaa47sketch.launcher.data.IslandTap
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.MediaRepository
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.ui.island.Island
import io.github.akiraaa47sketch.launcher.ui.island.IslandActions
import io.github.akiraaa47sketch.launcher.ui.island.IslandGeometry
import io.github.akiraaa47sketch.launcher.ui.island.IslandGesture
import io.github.akiraaa47sketch.launcher.ui.island.IslandLook
import io.github.akiraaa47sketch.launcher.ui.island.IslandSizes
import io.github.akiraaa47sketch.launcher.ui.island.describe
import io.github.akiraaa47sketch.launcher.ui.island.gesture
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
 * timers, directions), the ones that come (messages…), the charger, the ringer and the
 * headphones, and shows them around the front camera. It hides with the screen off and
 * while the phone lies down (videos and games).
 *
 * It has two windows. The one that shows the island is always as wide as the island
 * gets (a window that changes width shows its picture out of place for a moment: the
 * island jumped to a side as it closed) and takes no touches while the island is small.
 * Over the small island lies a second window without a picture, just its size, that
 * takes the touches on the island and only those.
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

    /** The notification being told (open: the user reads it). */
    private var banner: IslandShow.Banner? = null

    /** The last notification seen, told or not: the ones before the island started aren't news. */
    private var seenSerial = 0L
    private var lastNoticeKey: String? = null

    /** Whether Android's pop-ups were last asked to be hidden (see [HeadsUp]); null: not yet. */
    private var headsUpWanted: Boolean? = null

    /** What the island shows now. */
    var show: IslandShow by mutableStateOf(IslandShow.Hidden)
        private set

    /** A finger on the small island (it gives a little). */
    private var pressed by mutableStateOf(false)

    // a finger dragging the small island (on the window over it): how far, and whether it is still on
    private var padPull by mutableFloatStateOf(0f)
    private var padPulling by mutableStateOf(false)

    /** The user types an answer: the island's window takes the keyboard. */
    private var replying by mutableStateOf(false)
    private var look by mutableStateOf(IslandLook())

    private var geometry by mutableStateOf(IslandGeometry(screenWidth = 1, centerX = 0, centerY = 0, hole = 0))
    private var overlay: ComposeOverlay? = null
    private var pad: TouchPad? = null

    /** The size of the island once it settled, for the window that takes its touches. */
    private var settledSize: IntSize? = null

    /** The island's window while it shows. */
    internal val overlayView: View? get() = overlay?.view
    internal val windowParams: WindowManager.LayoutParams? get() = overlay?.params
    internal val islandGeometry: IslandGeometry get() = geometry

    /** The window that takes the touches on the small island. */
    internal val touchView: View? get() = pad?.takeIf { it.added }?.view
    internal val touchParams: WindowManager.LayoutParams? get() = pad?.takeIf { it.added }?.params

    private val refresh = Runnable { update() }
    private val alertEnds = Runnable {
        alert = null
        update()
    }
    private val collapseLater = Runnable { collapse() }
    private val bannerEnds = Runnable { endBanner() }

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
        headsUpWanted = null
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
        seenSerial = LiveNotifications.notice.value?.serial ?: 0L
        scope.launch { media.state.collect { mediaChanged(it) } }
        scope.launch { LiveNotifications.notes.collect { notesChanged(it) } }
        scope.launch { LiveNotifications.notice.collect { noticeChanged(it) } }
        // the access to the notifications came (or came back): the players can be seen now
        scope.launch { LiveNotifications.connected.collect { if (it) media.start() } }
        update()
    }

    fun stop() {
        if (!started) return
        started = false
        hideHeadsUp(false)
        scope.cancel()
        media.stop()
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { audio?.unregisterAudioDeviceCallback(devices) }
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        handler.removeCallbacksAndMessages(null)
        banner = null
        replying = false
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
        if (portrait) relayout()
        update()
    }

    /** Measures the island again (the screen, or its place and size in the settings, changed). */
    private fun relayout() {
        val g = measure()
        if (g == geometry) return
        geometry = g
        val sizes = IslandSizes(g, context.resources.displayMetrics.density)
        overlay?.update {
            x = g.centerX - g.screenWidth / 2
            width = sizes.windowWidth
        }
        settledSize?.let { pad?.place(it) }
    }

    private fun readSettings() {
        val json = prefs.getString("settings", null)
        if (json == settingsJson) return
        settingsJson = json
        val before = settings
        settings = LauncherSettings.fromJson(json)
        // turned on again after the permission was given: it is tried again
        headsUpWanted = null
        look = IslandLook(settings.islandColor, settings.islandGlow, settings.islandHaptics)
        if (started && portrait && (before.islandOffset != settings.islandOffset || before.islandHeight != settings.islandHeight)) {
            relayout()
        }
        alert?.let { if (!wanted(it.alert)) alert = null }
        if (!settings.islandNotices) {
            banner = null
            replying = false
        }
        update()
    }

    /** Whether the settings want this alert. */
    private fun wanted(a: IslandAlert): Boolean = settings.island && when (a) {
        is IslandAlert.Charging -> settings.islandCharging
        is IslandAlert.Ringer -> settings.islandRinger
        is IslandAlert.Headphones -> settings.islandHeadphones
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
            if (banner?.open == true) endBanner(update = false)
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
            banner = null
            replying = false
            handler.removeCallbacks(alertEnds)
            handler.removeCallbacks(collapseLater)
            handler.removeCallbacks(bannerEnds)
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

    /** A notification came (a message…), or the last one went (null). */
    internal fun noticeChanged(notice: Notice?) {
        val current = banner
        if (notice == null) {
            // read or cleared elsewhere: it goes from the island too
            if (current != null && current.notice.key == lastNoticeKey) endBanner()
            lastNoticeKey = null
            return
        }
        lastNoticeKey = notice.key
        if (notice.serial <= seenSerial) return
        seenSerial = notice.serial
        val s = settings
        if (!started || !s.island || !s.islandNotices || !screenOn || !portrait) return
        // the app in front shows its own; the user's open island isn't taken away
        if (notice.packageName == foreground || expandedId != null) return
        val locked = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        val told = if (locked && !s.islandNoticeLocked) notice.hidden() else notice
        if (current != null && current.open) {
            // reading one: the next message of the same chat comes into it, others wait in the notifications
            if (current.notice.key == told.key && !replying) {
                banner = current.copy(notice = told)
                touched()
                update()
            }
            return
        }
        banner = IslandShow.Banner(told)
        handler.removeCallbacks(bannerEnds)
        handler.postDelayed(bannerEnds, s.islandNoticeSeconds.coerceIn(2, 15) * 1000L)
        update()
    }

    private fun endBanner(update: Boolean = true) {
        handler.removeCallbacks(bannerEnds)
        banner = null
        replying = false
        if (update) update()
    }

    /** Tells something for a moment (charging, silent mode, headphones). */
    internal fun alert(a: IslandAlert) {
        if (!screenOn && a is IslandAlert.Charging) chargingInTheDark = a to SystemClock.elapsedRealtime()
        if (!started || !wanted(a) || !screenOn || !portrait) return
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
        if (!on || !s.islandNotices) banner = null
        if (banner == null) replying = false
        val next = if (on) {
            IslandRules.show(lives, alert?.takeIf { wanted(it.alert) }, expandedId, closedId, banner)
        } else {
            IslandShow.Hidden
        }
        // paused a moment ago: the music goes when its moment is up
        handler.removeCallbacks(refresh)
        val paused = pausedAt
        if (on && paused != null && !music.isPlaying && lives.any { it is Live.Music }) {
            handler.postDelayed(refresh, (paused + IslandRules.MUSIC_GRACE_MS - now).coerceAtLeast(1))
        }
        set(next, animate = started && screenOn && portrait)
        hideHeadsUp(started && s.island && s.islandNotices && s.islandHideHeadsUp && portrait)
    }

    /**
     * Android's own pop-ups are hidden while the island tells the notifications (when
     * the settings ask for it and the launcher may), and come back as soon as it doesn't.
     */
    private fun hideHeadsUp(hide: Boolean) {
        if (hide == headsUpWanted) return
        headsUpWanted = hide
        HeadsUp.set(context, hide)
    }

    /**
     * @param animate false when the island must go at once (the screen went off, the
     *   phone lay down), true when it can go back into the camera first.
     */
    private fun set(next: IslandShow, animate: Boolean) {
        show = next
        if (next == IslandShow.Hidden) {
            pad?.away()
            if (animate) overlay?.let { o -> flags(o, next) } else removeWindow()
            return
        }
        val o = overlay ?: addWindow() ?: return
        flags(o, next)
        // the touches follow the island once it has settled in its new shape (see settled)
        if (usesPad(next)) pad?.say(next) else pad?.away()
    }

    /** The island is open (the controls, a notification to read): its own window takes the touches. */
    private fun isOpen(s: IslandShow) = s is IslandShow.Expanded || (s is IslandShow.Banner && s.open)

    /** The small island (and a notification that comes): the window over it takes the touches. */
    private fun usesPad(s: IslandShow) = s is IslandShow.Compact || s is IslandShow.Alert || (s is IslandShow.Banner && !s.open)

    private fun flags(o: ComposeOverlay, s: IslandShow) {
        var f = BASE_FLAGS
        if (!isOpen(s)) {
            f = f or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else if (!replying) {
            // a touch out of the open island closes it (not while typing: the keyboard is out of it)
            f = f or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        // typing an answer: the window takes the keyboard
        if (replying && isOpen(s)) f = f and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        val input = if (f and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE == 0) {
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        } else {
            WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED
        }
        if (o.params.flags != f || o.params.softInputMode != input) {
            o.update {
                flags = f
                softInputMode = input
            }
        }
    }

    private fun sizes() = IslandSizes(geometry, context.resources.displayMetrics.density)

    private fun layoutParams(width: Int, height: Int, flags: Int, title: String) = WindowManager.LayoutParams(
        width,
        height,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        flags,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        x = geometry.centerX - geometry.screenWidth / 2
        y = 0
        this.title = title
        if (Build.VERSION.SDK_INT >= 30) {
            // over the status bar and around the camera, whatever their insets
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            fitInsetsTypes = 0
        } else if (Build.VERSION.SDK_INT >= 28) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun addWindow(): ComposeOverlay? {
        val sizes = sizes()
        val start = sizes.window(sizes.dot)
        val params = layoutParams(start.width, start.height, BASE_FLAGS or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, "Ilha")
        val theme = ThemeColors(settings.colorMode.shift(null))
        val o = ComposeOverlay(context, params, onOutside = ::collapse, onBack = { replying(false) }) {
            CompositionLocalProvider(LocalTheme provides theme) {
                Island(
                    show = show,
                    geometry = geometry,
                    actions = this@IslandController,
                    look = look,
                    pressed = pressed,
                    replying = replying,
                    pull = { padPull },
                    pulling = padPulling,
                    onWindow = ::resize,
                    onSettled = ::settled,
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

    /** The island stopped moving ([size]), or starts to (null). */
    private fun settled(size: IntSize?) {
        settledSize = size
        if (size == null || !usesPad(show)) {
            pad?.away()
            return
        }
        val p = pad ?: TouchPad().also { pad = it }
        p.say(show)
        p.place(size)
    }

    /** The island went back into the camera. */
    private fun gone() {
        if (show == IslandShow.Hidden) removeWindow()
    }

    private fun removeWindow() {
        overlay?.remove()
        overlay = null
        pad?.remove()
        pad = null
        settledSize = null
        pressed = false
        padPulling = false
    }

    /** A gesture on the small island (from the window over it). */
    private fun padGesture(g: IslandGesture, view: View) {
        gesture(g, show) {
            if (settings.islandHaptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    /**
     * The window over the small island: no picture, just the island's size, so that it
     * takes the touches on the island and the app below gets every other one.
     */
    private inner class TouchPad {
        val view = PadView(
            context,
            ::padGesture,
            onDrag = { dy ->
                if (dy != null) padPull = dy
                padPulling = dy != null
            },
        ) { pressed = it }
        val params = layoutParams(1, 1, BASE_FLAGS or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, "Ilha (toque)")
        var added = runCatching { windows.addView(view, params) }.isSuccess
            private set

        fun place(size: IntSize) {
            val top = sizes().top.roundToInt()
            val x = geometry.centerX - geometry.screenWidth / 2
            val f = BASE_FLAGS
            if (params.width == size.width && params.height == size.height && params.y == top && params.x == x && params.flags == f) return
            params.width = size.width
            params.height = size.height
            params.x = x
            params.y = top
            params.flags = f
            if (added) runCatching { windows.updateViewLayout(view, params) }
        }

        /** Takes no touches (the island moves, opens or goes). */
        fun away() {
            view.cancel()
            val f = BASE_FLAGS or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            if (params.flags == f) return
            params.flags = f
            if (added) runCatching { windows.updateViewLayout(view, params) }
        }

        /** What the island shows, for TalkBack. */
        fun say(s: IslandShow) {
            view.contentDescription = "Ilha: " + describe(s)
        }

        fun remove() {
            view.cancel()
            if (added) runCatching { windows.removeView(view) }
            added = false
        }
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
        // the user's place for it: lower or higher than the camera
        val shift = (settings.islandOffset * density).roundToInt()
        val lowest = (12 * density).roundToInt()
        val scale = settings.islandHeightScale
        // a camera in the middle: the island goes around it; else it sits in the middle
        return if (hole != null && abs(hole.centerX() - width / 2f) < width * 0.15f) {
            IslandGeometry(
                screenWidth = width,
                centerX = hole.centerX().roundToInt(),
                centerY = (hole.centerY().roundToInt() + shift).coerceAtLeast(lowest),
                hole = min(hole.width(), hole.height()).roundToInt(),
                heightScale = scale,
            )
        } else {
            IslandGeometry(
                screenWidth = width,
                centerX = width / 2,
                centerY = (max(hole?.centerY()?.roundToInt() ?: 0, statusBar / 2) + shift).coerceAtLeast(lowest),
                hole = 0,
                heightScale = scale,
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

    override fun tap(show: IslandShow) {
        when (show) {
            // like holding it, unless the settings say a tap opens the app
            is IslandShow.Compact -> if (settings.islandTap == IslandTap.OpenApp) open(show) else expand(show.live)
            is IslandShow.Banner -> when {
                show.open -> touched()
                // locked and hidden: the phone asks to unlock, then the app opens
                settings.islandTap == IslandTap.OpenApp || show.notice.locked -> open(show)
                else -> expandBanner()
            }
            // open: a tap away from its buttons keeps it open a while longer
            is IslandShow.Expanded -> touched()
            is IslandShow.Alert -> open(show)
            IslandShow.Hidden -> Unit
        }
    }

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
            is IslandShow.Banner -> {
                val notice = show.notice
                send(notice.open)
                if (notice.autoCancel) LiveNotifications.cancel(notice.key)
                endBanner(update = false)
            }
            IslandShow.Hidden -> Unit
        }
        expandedId = null
        handler.removeCallbacks(collapseLater)
        update()
    }

    override fun expandBanner() {
        val b = banner?.takeUnless { it.notice.locked } ?: return
        handler.removeCallbacks(bannerEnds)
        banner = b.copy(open = true)
        expandedId = null
        touched()
        update()
    }

    override fun noticeAction(notice: Notice, action: LiveAction) {
        send(action.intent)
        endBanner()
    }

    override fun replying(on: Boolean) {
        val b = banner
        if (on == replying || (on && (b == null || !b.open))) return
        replying = on
        touched()
        update()
    }

    override fun reply(notice: Notice, action: LiveAction, text: String) {
        LiveNotifications.reply(context, notice, action, text)
        endBanner()
    }

    override fun clear(notice: Notice) {
        LiveNotifications.cancel(notice.key)
        endBanner()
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
        if (current is IslandShow.Banner) {
            // a notification swiped away, or left alone: it stays in the notifications
            endBanner()
            return
        }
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

    /** The open island goes back to small a while after the last touch (not while typing). */
    private fun touched() {
        handler.removeCallbacks(collapseLater)
        if ((expandedId != null || banner?.open == true) && !replying) handler.postDelayed(collapseLater, IslandRules.EXPANDED_MS)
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

/**
 * Takes the touches on the small island and tells what they were: a tap, a long press, or
 * a swipe down or up. [onPress] says while a finger is on it, [onDrag] how far it has
 * dragged (px, − up) while it drags, and null once it lets go.
 */
@SuppressLint("ViewConstructor")
internal class PadView(
    context: Context,
    private val onGesture: (IslandGesture, View) -> Unit,
    private val onDrag: (Float?) -> Unit = {},
    private val onPress: (Boolean) -> Unit,
) : View(context) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val swipe = 24 * context.resources.displayMetrics.density
    private var downY = 0f
    private var dy = 0f

    /** 0: nothing, 1: a finger down (a tap so far), 2: a drag, 3: held long. */
    private var state = 0
    private val longPress = Runnable {
        if (state == 1) {
            state = 3
            onPress(false)
            onGesture(IslandGesture.LongPress, this)
        }
    }

    init {
        isClickable = true
        isLongClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downY = event.rawY
                dy = 0f
                state = 1
                onPress(true)
                removeCallbacks(longPress)
                postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                dy = event.rawY - downY
                if (state == 1 && kotlin.math.abs(dy) > slop) {
                    state = 2
                    removeCallbacks(longPress)
                    onPress(false)
                }
                if (state == 2) onDrag(dy)
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPress)
                onPress(false)
                val was = state
                state = 0
                if (was == 2) onDrag(null)
                when {
                    was == 1 -> performClick()
                    was == 2 && dy > swipe -> onGesture(IslandGesture.SwipeDown, this)
                    was == 2 && dy < -swipe -> onGesture(IslandGesture.SwipeUp, this)
                }
            }
            MotionEvent.ACTION_CANCEL -> cancel()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        onGesture(IslandGesture.Tap, this)
        return true
    }

    override fun performLongClick(): Boolean {
        super.performLongClick()
        onGesture(IslandGesture.LongPress, this)
        return true
    }

    /** Forgets a touch going on. */
    fun cancel() {
        removeCallbacks(longPress)
        if (state != 0) onPress(false)
        if (state == 2) onDrag(null)
        state = 0
    }
}
