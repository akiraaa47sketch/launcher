package io.github.akiraaa47sketch.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.akiraaa47sketch.launcher.ui.home.BatteryInfo
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Battery level and charging state, kept current by the system broadcast. */
@Composable
fun rememberBatteryInfo(): State<BatteryInfo> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(BatteryInfo(level = 100, charging = false)) }
    DisposableEffect(context) {
        fun read(intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val percent = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else state.value.level
            state.value = BatteryInfo(percent, status == BatteryManager.BATTERY_STATUS_CHARGING)
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) = read(intent)
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )?.let(::read)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return state
}

/** The current time, updated at every minute change and when the screen comes back. */
@Composable
fun rememberNow(): State<Long> {
    val context = LocalContext.current
    val state = remember { mutableLongStateOf(System.currentTimeMillis()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                state.longValue = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    LifecycleResumeEffect(Unit) {
        state.longValue = System.currentTimeMillis()
        onPauseOrDispose { }
    }
    // Backup tick, in case a broadcast is missed.
    LaunchedEffect(Unit) {
        while (true) {
            val t = System.currentTimeMillis()
            delay(60_000L - t % 60_000L + 50L)
            state.longValue = System.currentTimeMillis()
        }
    }
    return state
}
