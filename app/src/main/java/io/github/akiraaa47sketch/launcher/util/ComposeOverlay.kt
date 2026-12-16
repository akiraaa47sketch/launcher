package io.github.akiraaa47sketch.launcher.util

import android.annotation.SuppressLint
import android.content.Context
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.platform.AndroidUiFrameClock
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * A window of Compose over every app (from the accessibility service), with the
 * lifecycle Compose needs. Adding, changing and removing the window never throws: if
 * the system refuses the window, [added] stays false.
 *
 * Each window has its own recomposer, on the frames of the screen as they are when the
 * window comes, rather than the app's shared one (made once, for the activity).
 *
 * @param onOutside called for a touch outside the window, when the window asks for
 *   them (FLAG_WATCH_OUTSIDE_TOUCH).
 * @param onBack called for the back key, while the window takes the keys (focusable).
 */
internal class ComposeOverlay(
    context: Context,
    val params: WindowManager.LayoutParams,
    onOutside: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) : SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    private val windows = context.getSystemService(WindowManager::class.java)
    private val compose = ComposeView(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + AndroidUiFrameClock(Choreographer.getInstance()))
    private val recomposer = Recomposer(scope.coroutineContext)

    /** The view of the window. */
    val view: View = if (onOutside == null && onBack == null) compose else Frame(context, onOutside, onBack).apply { addView(compose) }

    var added = false
        private set

    init {
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
        for (v in listOf(view, compose)) {
            v.setViewTreeLifecycleOwner(this)
            v.setViewTreeSavedStateRegistryOwner(this)
        }
        scope.launch { recomposer.runRecomposeAndApplyChanges() }
        compose.setParentCompositionContext(recomposer)
        compose.setContent(content)
        runCatching {
            windows.addView(view, params)
            added = true
        }
    }

    /** Changes the window (its size, its flags…). */
    fun update(change: WindowManager.LayoutParams.() -> Unit) {
        params.change()
        if (added) runCatching { windows.updateViewLayout(view, params) }
    }

    fun remove() {
        if (added) runCatching { windows.removeView(view) }
        added = false
        registry.currentState = Lifecycle.State.DESTROYED
        compose.disposeComposition()
        recomposer.cancel()
        scope.cancel()
    }
}

/** A frame that tells when a touch lands outside its window, and when back is pressed. */
@SuppressLint("ViewConstructor")
private class Frame(
    context: Context,
    private val onOutside: (() -> Unit)?,
    private val onBack: (() -> Unit)?,
) : FrameLayout(context) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onOutside?.invoke()
            return true
        }
        return super.dispatchTouchEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val back = onBack
        if (back != null && event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) back()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
