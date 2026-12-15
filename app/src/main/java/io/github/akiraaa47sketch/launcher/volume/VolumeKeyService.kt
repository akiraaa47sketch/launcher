package io.github.akiraaa47sketch.launcher.volume

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.akiraaa47sketch.launcher.MainActivity
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.VolumeControl
import io.github.akiraaa47sketch.launcher.data.VolumeEvent
import io.github.akiraaa47sketch.launcher.data.VolumeSide
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import io.github.akiraaa47sketch.launcher.ui.volume.VolumeBar
import io.github.akiraaa47sketch.launcher.ui.volume.VolumeBarMetrics
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.math.roundToInt

/**
 * Shows the iPhone-style volume bar over every app: an accessibility service (turned
 * on by the user) that sees the volume keys before the apps do. It leaves them alone
 * during calls, with the screen off, while music plays on another device, in camera and
 * alarm apps (where the keys take pictures or snooze) and on the home screen, which
 * shows its own glass bar.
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

    /** Whether each volume key's last press was taken here (its release goes the same way). */
    private val taken = BooleanArray(2)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return
        // only screens of apps count: not dialogs, keyboards, the notification shade or this bar
        if (isActivity(pkg, cls)) foreground = pkg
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
            if (event.action == KeyEvent.ACTION_DOWN) {
                val events = if (takesKeys()) show(volume.level()) else null
                taken[index] = events != null
                events?.tryEmit(volume.step(up))
            }
            taken[index]
        } catch (e: Exception) {
            taken[index] = false
            false
        }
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
        val o = Overlay(this, start, left, ThemeColors(settings.colorMode.shift(null))) { hide() }
        if (!o.added) {
            o.remove()
            return null
        }
        overlay = o
        return o.events
    }

    private fun hide() {
        val o = overlay ?: return
        overlay = null
        o.remove()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        hide()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        hide()
        super.onDestroy()
    }

    private class Overlay(
        context: Context,
        start: Float,
        left: Boolean,
        theme: ThemeColors,
        onHidden: () -> Unit,
    ) : SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

        val events = MutableSharedFlow<VolumeEvent>(
            replay = 1,
            extraBufferCapacity = 8,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
        private val windows = context.getSystemService(WindowManager::class.java)
        val view = ComposeView(context)
        var added = false
            private set

        init {
            saved.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
            view.setViewTreeLifecycleOwner(this)
            view.setViewTreeSavedStateRegistryOwner(this)
            val volume = VolumeControl(context)
            // room around the bar for its shadow and for stretching
            val room = 18.dp
            view.setContent {
                CompositionLocalProvider(LocalTheme provides theme) {
                    Box(Modifier.fillMaxSize()) {
                        VolumeBar(
                            events = events,
                            initialLevel = { start },
                            onSet = volume::set,
                            left = left,
                            glass = false,
                            modifier = Modifier
                                .align(if (left) Alignment.TopStart else Alignment.TopEnd)
                                .padding(
                                    start = if (left) VolumeBarMetrics.Margin else 0.dp,
                                    end = if (left) 0.dp else VolumeBarMetrics.Margin,
                                    top = room,
                                ),
                            onHidden = { view.post(onHidden) },
                        )
                    }
                }
            }
            val density = context.resources.displayMetrics.density
            val screenHeight = if (Build.VERSION.SDK_INT >= 30) {
                windows.currentWindowMetrics.bounds.height()
            } else {
                context.resources.displayMetrics.heightPixels
            }
            val roomPx = (room.value * density).roundToInt()
            val params = WindowManager.LayoutParams(
                ((VolumeBarMetrics.Margin + VolumeBarMetrics.Width + room).value * density).roundToInt(),
                (VolumeBarMetrics.Height.value * density).roundToInt() + 2 * roomPx,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or (if (left) Gravity.START else Gravity.END)
                y = (screenHeight * VolumeBarMetrics.Top).roundToInt() - roomPx
                title = "Volume"
            }
            runCatching {
                windows.addView(view, params)
                added = true
            }
        }

        fun remove() {
            if (added) runCatching { windows.removeView(view) }
            added = false
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    companion object {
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
