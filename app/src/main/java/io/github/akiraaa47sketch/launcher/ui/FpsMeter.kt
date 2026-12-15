package io.github.akiraaa47sketch.launcher.ui

import android.app.Activity
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Frames per second the launcher really draws, the screen's refresh rate and
 * the slowest frame of the last second (to check the 120 Hz).
 */
@Composable
fun FpsMeter(modifier: Modifier = Modifier) {
    val activity = LocalContext.current as? Activity ?: return
    val frames = remember { FrameLog() }
    var text by remember { mutableStateOf("…") }
    DisposableEffect(activity) {
        val thread = HandlerThread("fps").apply { start() }
        val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            frames.add(
                metrics.getMetric(FrameMetrics.VSYNC_TIMESTAMP),
                metrics.getMetric(FrameMetrics.TOTAL_DURATION),
            )
        }
        activity.window.addOnFrameMetricsAvailableListener(listener, Handler(thread.looper))
        onDispose {
            runCatching { activity.window.removeOnFrameMetricsAvailableListener(listener) }
            thread.quitSafely()
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            @Suppress("DEPRECATION")
            val display = (if (Build.VERSION.SDK_INT >= 30) runCatching { activity.display }.getOrNull() else null)
                ?: activity.windowManager.defaultDisplay
            val hz = display?.refreshRate?.roundToInt() ?: 60
            val (count, worstMs) = frames.lastSecond(System.nanoTime())
            text = if (count < 5) "parado · $hz Hz" else "$count fps · $hz Hz · pior ${"%.1f".format(worstMs)} ms"
        }
    }
    BasicText(
        text,
        style = textStyle(11.dp.textSize(), Color.White, FontWeight.Medium),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** The frames of the last moments: when they started (vsync, ns) and how long they took (ns). */
private class FrameLog {
    private val starts = LongArray(512)
    private val durations = LongArray(512)
    private var next = 0
    private var size = 0

    @Synchronized
    fun add(vsync: Long, duration: Long) {
        starts[next] = vsync
        durations[next] = duration
        next = (next + 1) % starts.size
        if (size < starts.size) size++
    }

    /** Frames in the last second, and the slowest of them in ms. */
    @Synchronized
    fun lastSecond(now: Long): Pair<Int, Double> {
        var count = 0
        var worst = 0L
        for (k in 0 until size) {
            val i = (next - 1 - k + starts.size) % starts.size
            if (now - starts[i] > 1_000_000_000L) break
            count++
            if (durations[i] > worst) worst = durations[i]
        }
        return count to worst / 1_000_000.0
    }
}
