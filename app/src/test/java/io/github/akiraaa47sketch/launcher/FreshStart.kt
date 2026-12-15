package io.github.akiraaa47sketch.launcher

import androidx.lifecycle.ViewModelProvider
import io.github.akiraaa47sketch.launcher.ui.glass.GlassMasks
import org.junit.rules.ExternalResource

/**
 * Each test starts like a phone that never ran the launcher. The view model
 * factory of AndroidX is kept in a static field with the application of the
 * first test (and its files): without this, a test would see the home screen
 * left by the one before. The glass is drawn right away, not on its own thread,
 * so that no test depends on how fast that thread is.
 */
class FreshStart(private val before: () -> Unit = {}) : ExternalResource() {
    override fun before() {
        GlassMasks.synchronous = true
        ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance").apply {
            isAccessible = true
            set(null, null)
        }
        before.invoke()
    }
}
