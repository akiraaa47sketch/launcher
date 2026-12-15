package io.github.akiraaa47sketch.launcher

import androidx.lifecycle.ViewModelProvider
import org.junit.rules.ExternalResource

/**
 * Each test starts like a phone that never ran the launcher. The view model
 * factory of AndroidX is kept in a static field with the application of the
 * first test (and its files): without this, a test would see the home screen
 * left by the one before.
 */
class FreshStart(private val before: () -> Unit = {}) : ExternalResource() {
    override fun before() {
        ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance").apply {
            isAccessible = true
            set(null, null)
        }
        before.invoke()
    }
}
