package io.github.akiraaa47sketch.launcher.volume

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.MainActivity
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.VolumeControl
import io.github.akiraaa47sketch.launcher.data.VolumeEvent
import io.github.akiraaa47sketch.launcher.data.VolumeSide
import io.github.akiraaa47sketch.launcher.island.IslandController
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import androidx.compose.ui.graphics.Color
import io.github.akiraaa47sketch.launcher.ui.volume.volumeFill
import io.github.akiraaa47sketch.launcher.ui.volume.VolumeBar
import io.github.akiraaa47sketch.launcher.ui.volume.VolumeBarMetrics
import io.github.akiraaa47sketch.launcher.ui.volume.VolumePanelState
import io.github.akiraaa47sketch.launcher.util.ComposeOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.math.roundToInt

/**
 * What the launcher shows over every app, from an accessibility service (turned on by
 * the user): the iPhone-style volume bar and the island around the front camera.
 *
 * The service sees the volume keys before the apps do. It leaves them alone during
 * calls, with the screen off, while music plays on another device, in camera and alarm
 * apps (where the keys take pictures or snooze) and on the home screen, which shows its
 * own glass bar. The island is run by [IslandController].
 */
class VolumeKeyService : AccessibilityService() {

    private val volume by lazy { VolumeControl(this) }
    private var foreground: String? = null
    private val activities = HashMap<String, Boolean>()
    private var keepKeys: Set<String> = emptySet()
    private var keepKeysAt = 0L
    private var settingsJson: String? = null
    private var settings = LauncherSettings()
    private var overlay: Overlay? = null

    /** The window of the bar while it shows. */
    internal val overlayView: View? get() = overlay?.view

    /** The island, while the service is on. */
    internal var island: IslandController? = null
        private set

    /** Whether each volume key's last press was taken here (its release goes the same way). */
    private val taken = BooleanArray(2)

    private val handler = Handler(Looper.getMainLooper())

    /**
     * The key held down (true: up), repeated here: the system doesn't repeat the keys
     * it hands to an accessibility service, so holding + would change the volume once.
     */
    private var held: Boolean? = null
    private var repeats = 0
    private val repeat = object : Runnable {
        override fun run() {
            val up = held ?: return
            val events = overlay?.events
            if (events == null) {
                held = null
                return
            }
            val before = volume.level()
            val e = volume.step(up)
            events.tryEmit(e)
            // at the end of the bar (or held back by the hearing warning) once is enough,
            // and a key whose release got lost doesn't go on for ever
            if (e.pastEnd != 0 || e.level == before || ++repeats >= MAX_REPEATS) {
                held = null
                return
            }
            handler.postDelayed(this, REPEAT_MS)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return
        // only screens of apps count: not dialogs, keyboards, the notification shade or this bar
        if (isActivity(pkg, cls)) {
            foreground = pkg
            island?.foregroundChanged(pkg)
        }
    }

    private fun isActivity(pkg: String, cls: String): Boolean = activities.getOrPut("$pkg/$cls") {
        runCatching { packageManager.getActivityInfo(ComponentName(pkg, cls), 0) }.isSuccess
    }

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean = handleKey(event)

    /** A press or a release of a key; true when it is taken here (the app in front doesn't get it). */
    internal fun handleKey(event: KeyEvent): Boolean {
        val up = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> true
            KeyEvent.KEYCODE_VOLUME_DOWN -> false
            else -> return false
        }
        val index = if (up) 0 else 1
        return try {
            when {
                event.action == KeyEvent.ACTION_DOWN && event.repeatCount > 0 -> {
                    // this phone does repeat the key: its pace instead of ours
                    if (taken[index]) {
                        stopRepeat()
                        overlay?.events?.tryEmit(volume.step(up))
                    }
                }
                event.action == KeyEvent.ACTION_DOWN -> {
                    stopRepeat()
                    val events = if (takesKeys()) show(volume.level()) else null
                    taken[index] = events != null
                    if (events != null) {
                        events.tryEmit(volume.step(up))
                        held = up
                        repeats = 0
                        handler.postDelayed(repeat, REPEAT_START_MS)
                    }
                }
                event.action == KeyEvent.ACTION_UP -> if (held == up) stopRepeat()
            }
            taken[index]
        } catch (e: Exception) {
            stopRepeat()
            taken[index] = false
            false
        }
    }

    private fun stopRepeat() {
        held = null
        handler.removeCallbacks(repeat)
    }

    private fun currentSettings(): LauncherSettings {
        val json = getSharedPreferences("settings", Context.MODE_PRIVATE).getString("settings", null)
        if (json != settingsJson) {
            settingsJson = json
            settings = LauncherSettings.fromJson(json)
        }
        return settings
    }

    private fun takesKeys(): Boolean {
        if (!currentSettings().volumeHud || !volume.handlesKeys()) return false
        if (getSystemService(PowerManager::class.java)?.isInteractive != true) return false
        // the home screen shows its own glass bar
        if (MainActivity.focused) return false
        val pkg = foreground ?: return true
        return pkg == packageName || pkg !in appsThatUseTheKeys()
    }

    /** Cameras (the keys take pictures) and clocks (they snooze the alarm). */
    private fun appsThatUseTheKeys(): Set<String> {
        val now = SystemClock.elapsedRealtime()
        if (keepKeysAt != 0L && now - keepKeysAt < 10 * 60_000L) return keepKeys
        val actions = listOf(
            MediaStore.ACTION_IMAGE_CAPTURE,
            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA,
            MediaStore.ACTION_VIDEO_CAPTURE,
            MediaStore.INTENT_ACTION_VIDEO_CAMERA,
            AlarmClock.ACTION_SHOW_ALARMS,
            AlarmClock.ACTION_SET_ALARM,
        )
        keepKeys = buildSet {
            for (action in actions) {
                runCatching { packageManager.queryIntentActivities(Intent(action), 0) }.getOrNull()
                    ?.forEach { add(it.activityInfo.packageName) }
            }
        }
        keepKeysAt = now
        return keepKeys
    }

    /**
     * The bar's window, made when a key is pressed and taken away when the bar has gone;
     * null if it can't be shown (the system's bar shows then).
     */
    private fun show(start: Float): MutableSharedFlow<VolumeEvent>? {
        overlay?.let { return it.events }
        val left = settings.volumeSide == VolumeSide.Left
        val theme = ThemeColors(settings.colorMode.shift(null))
        val o = Overlay(this, start, left, theme, volumeFill(settings.volumeColor, theme)) { hide() }
        if (!o.added) {
            o.remove()
            return null
        }
        overlay = o
        return o.events
    }

    private fun hide() {
        stopRepeat()
        val o = overlay ?: return
        overlay = null
        o.remove()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        running = this
        island?.stop()
        val controller = IslandController(this)
        // the launcher must not fall with the island
        island = try {
            controller.start()
            controller.foregroundChanged(foreground)
            controller
        } catch (e: RuntimeException) {
            runCatching { controller.stop() }
            null
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        island?.configurationChanged(newConfig)
    }

    private fun stopAll() {
        if (running === this) running = null
        hide()
        island?.stop()
        island = null
    }

    override fun onUnbind(intent: Intent?): Boolean {
        stopAll()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stopAll()
        super.onDestroy()
    }

    private class Overlay(
        context: Context,
        start: Float,
        left: Boolean,
        theme: ThemeColors,
        fill: Color,
        onHidden: () -> Unit,
    ) {
        val events = MutableSharedFlow<VolumeEvent>(
            replay = 1,
            extraBufferCapacity = 8,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
        private val window: ComposeOverlay
        val view: View get() = window.view
        val added: Boolean get() = window.added

        /** The panel of the other volumes: the window grows for it while it is open. */
        val panel = VolumePanelState()
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        init {
            val volume = VolumeControl(context)
            val main = Handler(Looper.getMainLooper())
            // room around the bar for its shadow and for stretching
            val room = 18.dp
            val metrics = context.resources.displayMetrics
            val density = metrics.density
            val screenHeight = if (Build.VERSION.SDK_INT >= 30) {
                context.getSystemService(WindowManager::class.java).currentWindowMetrics.bounds.height()
            } else {
                metrics.heightPixels
            }
            val screenWidth = (context.resources.configuration.screenWidthDp).dp
            fun px(dp: Dp) = (dp.value * density).roundToInt()
            val narrow = px(VolumeBarMetrics.Margin + VolumeBarMetrics.Width + room)
            val wide = px(VolumeBarMetrics.Margin + VolumeBarMetrics.fullWidth(screenWidth) + room)
            val roomPx = px(room)
            val params = WindowManager.LayoutParams(
                narrow,
                px(VolumeBarMetrics.Height2) + 2 * roomPx,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                FLAGS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or (if (left) Gravity.START else Gravity.END)
                y = (screenHeight * VolumeBarMetrics.Top).roundToInt() - roomPx
                title = "Volume"
            }
            window = ComposeOverlay(context, params, onOutside = { panel.expanded = false }) {
                CompositionLocalProvider(LocalTheme provides theme) {
                    Box(Modifier.fillMaxSize()) {
                        val side = if (left) Alignment.TopStart else Alignment.TopEnd
                        VolumeBar(
                            events = events,
                            initialLevel = { start },
                            onSet = volume::set,
                            left = left,
                            glass = false,
                            modifier = Modifier
                                .align(side)
                                .padding(
                                    start = if (left) VolumeBarMetrics.Margin else 0.dp,
                                    end = if (left) 0.dp else VolumeBarMetrics.Margin,
                                    top = room,
                                )
                                // as big as it is, whatever the size of the window now
                                .wrapContentSize(side, unbounded = true),
                            onHidden = { main.post(onHidden) },
                            levels = volume,
                            panel = panel,
                            fill = fill,
                        )
                    }
                }
            }
            // open, the window takes the panel too and hears the touches around it (they close it)
            scope.launch {
                snapshotFlow { panel.expanded }.collect { open ->
                    window.update {
                        width = if (open) wide else narrow
                        flags = if (open) FLAGS or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH else FLAGS
                    }
                }
            }
        }

        fun remove() {
            scope.cancel()
            window.remove()
        }

        private companion object {
            const val FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
    }

    companion object {
        /** Holding a key: the first repeat after this long, then one step every [REPEAT_MS]. */
        private const val REPEAT_START_MS = 400L
        private const val REPEAT_MS = 70L
        private const val MAX_REPEATS = 100

        /** The service while it runs: it can lock the screen for the home screen. */
        @Volatile
        private var running: VolumeKeyService? = null

        /** Whether the screen can be locked from here (the service is on, Android 9+). */
        fun canLock(): Boolean = Build.VERSION.SDK_INT >= 28 && running != null

        /**
         * Locks the screen like the power button (a double tap on the home screen). It
         * leaves fingerprint and face unlock working, unlike locking as a device admin.
         * False when it can't: the service is off or Android is older than 9.
         */
        fun lockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < 28) return false
            val service = running ?: return false
            return runCatching { service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) }.getOrDefault(false)
        }

        /** Takes a screenshot (Android 9+); false when the service is off. */
        fun screenshot(): Boolean {
            if (Build.VERSION.SDK_INT < 28) return false
            val service = running ?: return false
            return runCatching { service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) }.getOrDefault(false)
        }

        /** Shows the system's power menu (turn off, restart); false when the service is off. */
        fun powerMenu(): Boolean {
            val service = running ?: return false
            return runCatching { service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG) }.getOrDefault(false)
        }

        /** Whether the user turned the service on in the accessibility settings. */
        fun isOn(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val me = ComponentName(context, VolumeKeyService::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
