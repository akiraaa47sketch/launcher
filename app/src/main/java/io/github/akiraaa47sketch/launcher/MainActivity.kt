package io.github.akiraaa47sketch.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.akiraaa47sketch.launcher.data.WidgetHostManager
import io.github.akiraaa47sketch.launcher.ui.LauncherRoot
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The home screen. */
class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent { LauncherRoot(vm) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.settings.map { it.highRefresh }.distinctUntilChanged().collect(::preferHighRefreshRate)
            }
        }
    }

    /**
     * Asks for the fastest refresh rate of the screen (120 Hz and so on) while the
     * home screen is shown; many phones keep other apps' windows at 60 Hz otherwise.
     */
    private fun preferHighRefreshRate(enabled: Boolean) {
        @Suppress("DEPRECATION")
        val display = (if (Build.VERSION.SDK_INT >= 30) runCatching { display }.getOrNull() else null)
            ?: windowManager.defaultDisplay ?: return
        val current = display.mode
        val best = display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: return
        val params = window.attributes
        val id = if (enabled) best.modeId else 0
        if (params.preferredDisplayModeId != id) {
            params.preferredDisplayModeId = id
            window.attributes = params
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            vm.homePressed.tryEmit(Unit)
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onStart()
    }

    override fun onStop() {
        super.onStop()
        vm.onStop()
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    override fun onPause() {
        super.onPause()
        vm.onPause()
    }

    @Deprecated("The widget setup screen can only answer here")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == WidgetHostManager.REQUEST_SETUP) vm.finishWidget(resultCode == RESULT_OK)
    }
}
