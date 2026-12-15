package io.github.akiraaa47sketch.launcher

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.ViewModelProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Starts the real home activity (real view model and repositories) and draws it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class LauncherSmokeTest {

    @get:Rule(order = 0)
    val fresh = FreshStart()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun startsAndDrawsHome() {
        val vm = ViewModelProvider(compose.activity)[LauncherViewModel::class.java]
        // the wallpaper is decoded off the main thread
        compose.waitUntil(10_000) { vm.wallpapers.wallpaper.value != null }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/smoke_main_activity.png")
    }
}
