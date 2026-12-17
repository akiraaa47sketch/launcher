package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.TimerWidgetState
import io.github.akiraaa47sketch.launcher.data.WaterState
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Seconds since the widget showed, frame by frame, for what moves on its own (waves,
 * clouds): stays at 0 when [live] is off (the setting, or the home screen being edited).
 */
@Composable
internal fun rememberLiveSeconds(live: Boolean): State<Float> {
    val t = remember { mutableFloatStateOf(0f) }
    if (live) {
        LaunchedEffect(Unit) {
            val start = withInfiniteAnimationFrameMillis { it } - (t.floatValue * 1000f).toLong()
            while (true) withInfiniteAnimationFrameMillis { t.floatValue = (it - start) / 1000f }
        }
    }
    return t
}

private val TimerOrange = Color(0xFFFF9F0A)
private val TimerYellow = Color(0xFFFFD60A)
private val WaterLight = Color(0xFF7AD7FF)
private val WaterDeep = Color(0xFF0A84FF)

// ------------------------------------------------------------------- timer

/** "4:05" or "1:02:03". */
private fun countdown(ms: Long): String {
    val s = ((ms + 999) / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/**
 * A timer on the home screen: the ring is turned with a finger to choose the
 * minutes (a tick under the finger at each one), the middle starts it, and the ring
 * empties as the time goes. The alarm is the clock app's, so it rings even with the
 * launcher closed.
 */
@Composable
fun TimerWidget(
    state: TimerWidgetState,
    live: Boolean,
    onChange: (TimerWidgetState) -> Unit,
    onStart: (minutes: Int) -> Unit,
    onShowTimers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.endsAt) {
        while (true) {
            now = System.currentTimeMillis()
            if (!state.running(now) && !state.justDone(now)) break
            val left = state.endsAt - now
            delay(if (left > 0) (left % 1000L).coerceIn(16L, 1000L) else 1000L)
        }
    }
    val running = state.running(now)
    val done = state.justDone(now)
    // the minutes under the finger, while it turns the ring
    var turning by remember { mutableStateOf<Int?>(null) }
    val minutes = turning ?: state.minutes
    val current by rememberUpdatedState(state)
    val change by rememberUpdatedState(onChange)

    // what the ring shows (0..1): the minutes chosen (it springs to them), or the time
    // left (worked out while drawing: every frame when live, else every second)
    val chosen = when {
        running -> 1f
        done -> 1f
        else -> minutes / TimerWidgetState.MAX_MINUTES.toFloat()
    }
    val ring = remember { Animatable(chosen) }
    LaunchedEffect(chosen) { ring.animateTo(chosen, spring(0.72f, 380f)) }
    val pop = remember { Animatable(1f) }
    val time = rememberLiveSeconds(live && (done || running))
    val orange = tinted(TimerOrange)
    val yellow = tinted(TimerYellow)
    val marks = shows(WidgetKind.Timer, "marks")
    val caption = shows(WidgetKind.Timer, "caption")
    fun shown(): Float {
        if (!running) return ring.value
        time.value
        val left = state.endsAt - maxOf(now, System.currentTimeMillis())
        return (left.toFloat() / state.total.coerceAtLeast(1L)).coerceIn(0f, 1f)
    }

    fun start() {
        val total = state.minutes * 60_000L
        onStart(state.minutes)
        change(state.copy(endsAt = System.currentTimeMillis() + total, total = total))
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            pop.snapTo(0.9f)
            pop.animateTo(1f, spring(0.45f, 420f))
        }
    }

    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true) {
            when {
                running -> onShowTimers()
                done -> change(state.copy(endsAt = 0L, total = 0L))
                else -> start()
            }
        },
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val captionRoom = if (caption) m.s(26f) else 0.dp
            val dial = minOf(maxWidth, maxHeight - captionRoom) * (if (caption) 0.84f else 0.86f)
            val top = (maxHeight - captionRoom - dial) / 2 + (if (caption) m.s(4f) else 0.dp)
            Canvas(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = top)
                    .size(dial)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    }
                    .semantics {
                        contentDescription = when {
                            running -> "Timer: ${countdown(state.endsAt - now)} restantes"
                            done -> "Timer: pronto"
                            else -> "Timer: $minutes minutos"
                        }
                        if (!running) {
                            progressBarRangeInfo = ProgressBarRangeInfo(minutes.toFloat(), 1f..60f, steps = 58)
                            setProgress { v ->
                                change(current.copy(minutes = v.roundToInt().coerceIn(1, 60), endsAt = 0L, total = 0L))
                                true
                            }
                        }
                    }
                    .pointerInput(running) {
                        if (running) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val r = size.width / 2f
                            val from = hypot(down.position.x - c.x, down.position.y - c.y)
                            // only the ring turns: the middle is a button
                            if (from < r * 0.55f || from > r * 1.3f) return@awaitEachGesture
                            val slop = awaitTouchSlopOrCancellation(down.id) { ch, _ -> ch.consume() } ?: return@awaitEachGesture
                            var last = current.minutes
                            fun at(p: Offset): Int {
                                val angle = (atan2(p.x - c.x, -(p.y - c.y)) * 180f / PI.toFloat() + 360f) % 360f
                                var v = (angle / 6f).roundToInt().coerceIn(0, 60)
                                if (v == 0) v = if (last > 30) 60 else 1
                                // no jump from 60 to 1 across the top: it stops there
                                if (last >= 50 && v <= 10) v = 60
                                if (last <= 10 && v >= 50) v = 1
                                return v
                            }
                            fun moved(p: Offset) {
                                val v = at(p)
                                if (v != last) {
                                    last = v
                                    turning = v
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            moved(slop.position)
                            drag(slop.id) { ch ->
                                ch.consume()
                                moved(ch.position)
                            }
                            turning?.let { change(current.copy(minutes = it, endsAt = 0L, total = 0L)) }
                            turning = null
                        }
                    },
            ) {
                val w = size.width * 0.11f
                val radius = size.width / 2f - w / 2f
                val c = center
                drawCircle(Color.White.copy(alpha = 0.13f), radius, c, style = Stroke(w))
                // a mark every five minutes
                if (marks) for (i in 0 until 12) {
                    rotate(i * 30f, c) {
                        drawLine(
                            Color.White.copy(alpha = if (i % 3 == 0) 0.4f else 0.2f),
                            Offset(c.x, c.y - radius + w * 0.95f),
                            Offset(c.x, c.y - radius + w * (if (i % 3 == 0) 1.6f else 1.35f)),
                            1.5.dp.toPx(), StrokeCap.Round,
                        )
                    }
                }
                val f = shown().coerceIn(0f, 1f)
                val glow = if (done) 0.55f + 0.45f * sin(time.value * 5f) else 1f
                if (f > 0.001f) {
                    rotate(-90f, c) {
                        drawArc(
                            Brush.sweepGradient(listOf(yellow, orange, orange, yellow), c),
                            0f, 360f * f, false,
                            Offset(c.x - radius, c.y - radius), Size(radius * 2, radius * 2),
                            alpha = glow,
                            style = Stroke(w, cap = StrokeCap.Round),
                        )
                    }
                }
                // the knob, at the end of the ring
                val a = (360f * f - 90f) * PI.toFloat() / 180f
                val knob = Offset(c.x + radius * cos(a), c.y + radius * sin(a))
                if (!running && !done) {
                    drawCircle(Color.Black.copy(alpha = 0.22f), w * 0.62f, knob + Offset(0f, 1.5f.dp.toPx()))
                    drawCircle(Color.White, w * 0.56f, knob)
                }
            }
            // the minutes, or the time left
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = top)
                    .size(dial),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when {
                    running -> {
                        BasicText(countdown(state.endsAt - now), style = wNumber(wText(m.s(24f).textSize(), theme.textPrimary, FontWeight.SemiBold).copy(fontFeatureSettings = "tnum")))
                        BasicText("restam", style = wText(m.s(10.5f).textSize(), theme.textSecondary))
                    }
                    done -> {
                        BasicText("0:00", style = wText(m.s(24f).textSize(), orange, FontWeight.SemiBold))
                        BasicText("pronto", style = wText(m.s(10.5f).textSize(), theme.textSecondary))
                    }
                    else -> {
                        Box(Modifier.size(dial * 0.5f, m.s(36f))) {
                            RollingText(
                                "$minutes",
                                wNumber(wText(m.s(32f).textSize(), theme.textPrimary, FontWeight.SemiBold).copy(fontFeatureSettings = "tnum")),
                                Modifier.align(Alignment.Center),
                                down = turning != null && minutes < state.minutes,
                                centered = true,
                            )
                        }
                        BasicText("min", style = wText(m.s(10.5f).textSize(), theme.textSecondary))
                    }
                }
            }
            if (caption) Crossfade(
                when {
                    running -> "Toque para ver no Relógio"
                    done -> "Toque para fechar"
                    else -> "Gire o anel · toque para iniciar"
                },
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = m.s(10f), start = m.s(8f), end = m.s(8f)),
                label = "timerCaption",
            ) { text ->
                BasicText(
                    text,
                    style = wText(m.s(10f).textSize(), theme.textSecondary).copy(textAlign = TextAlign.Center),
                    maxLines = 1,
                )
            }
        }
    }
}

// ------------------------------------------------------------------- water

/**
 * A glass of water that fills up a glass at a time: a tap anywhere adds one (the
 * water splashes up and bubbles rise), the minus takes one back. It starts empty
 * again each day; a tap on the goal changes it.
 */
@Composable
fun WaterWidget(
    state: WaterState,
    now: Long,
    live: Boolean,
    onChange: (WaterState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val count = state.countOn(now)
    val fill = (count / state.goal.toFloat()).coerceIn(0f, 1f)
    // the water rises with a little overshoot, like water poured in
    val level = remember { Animatable(fill) }
    LaunchedEffect(fill) { level.animateTo(fill, spring(dampingRatio = 0.5f, stiffness = 90f)) }
    val splash = remember { Animatable(0f) }
    var pours by remember { mutableIntStateOf(0) }
    val time = rememberLiveSeconds(live)
    val reached = count >= state.goal
    val light = tinted(WaterLight)
    val deep = tinted(WaterDeep)

    fun pour(delta: Int) {
        val next = state.added(now, delta)
        if (next.countOn(now) == count) return
        onChange(next)
        haptics.performHapticFeedback(if (delta > 0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
        if (delta > 0) {
            pours++
            scope.launch {
                splash.snapTo(1f)
                splash.animateTo(0f, tween(1600))
            }
        }
    }

    WidgetCard(
        modifier = modifier
            .semantics { contentDescription = "Água: $count de ${state.goal} copos" }
            .pressable(pressedScale = 0.96f, bounce = true) { pour(1) },
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        val glassStart = m.x(18f)
        val glassTop = m.y(24f)
        val glassW = m.x(54f)
        val glassH = m.y(112f)
        Canvas(
            Modifier
                .offset(x = glassStart, y = glassTop)
                .size(glassW, glassH),
        ) {
            waterGlass(level.value, splash.value, time.value, pours, reached, light, deep)
        }
        val textStart = glassStart + glassW + m.x(12f)
        TextAt("Água", wText(m.s(11.5f).textSize(), theme.textSecondary, FontWeight.Medium), textStart, m.y(38f))
        RollingTextAt(
            "$count",
            wNumber(wText(m.s(40f).textSize(), theme.textPrimary, FontWeight.SemiBold)),
            textStart, m.y(84f),
            down = rememberFalling(count),
        )
        // the goal: a tap changes it
        Box(
            Modifier
                .offset(x = textStart - m.s(4f), y = m.y(92f))
                .semantics { contentDescription = "Meta: ${state.goal} copos" }
                .pressable(pressedScale = 0.92f) { onChange(state.nextGoal()) }
                .padding(horizontal = m.s(4f), vertical = m.s(3f)),
        ) {
            Crossfade(reached, label = "goal") { hit ->
                BasicText(
                    if (hit) "meta batida!" else "de ${state.goal} copos",
                    style = wText(m.s(11f).textSize(), if (hit) light else theme.textSecondary, FontWeight.Medium),
                    maxLines = 1,
                )
            }
        }
        if (shows(WidgetKind.Water, "ml")) TextAt(
            "${count * WaterState.GLASS_ML} ml",
            wText(m.s(10.5f).textSize(), theme.textSecondary.copy(alpha = 0.8f)),
            textStart, m.y(130f),
        )
        // one glass less
        if (shows(WidgetKind.Water, "minus")) Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = m.s(12f), end = m.s(12f))
                .size(m.s(26f))
                .semantics { contentDescription = "Um copo a menos" }
                .pressable(pressedScale = 0.85f) { pour(-1) }
                .drawBehind {
                    drawCircle(Color.White.copy(alpha = if (count > 0) 0.16f else 0.07f))
                    val half = size.width * 0.22f
                    drawLine(
                        Color.White.copy(alpha = if (count > 0) 0.9f else 0.35f),
                        Offset(center.x - half, center.y), Offset(center.x + half, center.y),
                        1.8.dp.toPx(), StrokeCap.Round,
                    )
                },
        )
    }
}

/** The glass, the water at [level] (0..1) waving, splashing after a pour, with bubbles rising. */
private fun DrawScope.waterGlass(
    level: Float,
    splash: Float,
    t: Float,
    pours: Int,
    reached: Boolean,
    light: Color = WaterLight,
    deep: Color = WaterDeep,
) {
    val w = size.width
    val h = size.height
    val inset = w * 0.12f
    val glass = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w - inset, h - w * 0.1f)
        quadraticTo(w - inset - w * 0.02f, h, w - inset - w * 0.12f, h)
        lineTo(inset + w * 0.12f, h)
        quadraticTo(inset + w * 0.02f, h, inset, h - w * 0.1f)
        close()
    }
    // the glass itself: faint, with a light down its left side
    drawPath(glass, Color.White.copy(alpha = 0.07f))
    val inner = h * 0.06f
    val surface = h - inner - (h - inner * 2f) * level.coerceIn(0f, 1.08f)
    clipPath(glass) {
        if (level > 0.003f) {
            val amp = h * (0.012f + 0.05f * splash)
            fun wave(phase: Float, speed: Float, k: Float): Path = Path().apply {
                moveTo(0f, h)
                val steps = 24
                for (i in 0..steps) {
                    val x = w * i / steps
                    val y = surface + amp * sin(x / w * k * 2f * PI.toFloat() + t * speed + phase)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(wave(1.7f, 2.1f, 1.1f), light.copy(alpha = 0.35f))
            drawPath(
                wave(0f, 2.8f, 0.9f),
                Brush.verticalGradient(listOf(light.copy(alpha = 0.95f), deep), startY = surface - amp, endY = h),
            )
            // bubbles of the last pour, rising to the top
            if (splash > 0.02f) {
                val rise = 1f - splash
                for (b in 0 until 6) {
                    val seed = (pours * 7 + b * 13) % 17 / 17f
                    val x = w * (0.22f + 0.56f * seed)
                    val travel = ((rise * 1.3f - b * 0.08f)).coerceIn(0f, 1f)
                    val y = h - inner - (h - inner - surface) * travel
                    val r = w * (0.025f + 0.02f * ((b * 5) % 3))
                    drawCircle(Color.White.copy(alpha = 0.55f * splash), r, Offset(x + sin(t * 6f + b) * w * 0.03f, y))
                }
            }
        }
        drawRect(
            Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), startX = 0f, endX = w * 0.35f),
        )
    }
    drawPath(glass, Color.White.copy(alpha = if (reached) 0.75f else 0.5f), style = Stroke(1.4.dp.toPx()))
    // the marks on the side of the glass
    for (i in 1..3) {
        val y = h - inner - (h - inner * 2f) * i / 4f
        drawLine(Color.White.copy(alpha = 0.28f), Offset(w * 0.7f, y), Offset(w * 0.82f, y), 1.dp.toPx(), StrokeCap.Round)
    }
}
