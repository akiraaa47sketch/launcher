package io.github.akiraaa47sketch.launcher.ui.volume

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.VolumeEvent
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.speaker
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/** The size and the place of the bar, as on the iPhone: by the side buttons, a little above the middle. */
object VolumeBarMetrics {
    val Width = 46.dp
    val Height = 150.dp
    /** From the side of the screen. */
    val Margin = 11.dp
    /** Where the top of the bar is, as a part of the height of the screen. */
    const val Top = 0.27f
    /** How much longer the bar gets when a key pushes past the end. */
    const val Stretch = 0.075f
}

/** The bar comes out of the side quickly, with a little bounce. */
private val ShowSpring = spring<Float>(dampingRatio = 0.74f, stiffness = 520f, visibilityThreshold = 0.001f)
private val HideSpec = tween<Float>(durationMillis = 260)
private val LevelSpring = spring<Float>(dampingRatio = 1f, stiffness = 650f, visibilityThreshold = 0.0005f)
private val StretchOut = spring<Float>(dampingRatio = 1f, stiffness = 1400f, visibilityThreshold = 0.002f)
private val StretchBack = spring<Float>(dampingRatio = 0.5f, stiffness = 420f, visibilityThreshold = 0.002f)

/** How long the bar stays after the last press. */
private const val HIDE_AFTER_MS = 1600L

/** Dark glass, so the light fill stands out on any wallpaper. */
private val BarGlass = GlassStyle.Pill.copy(tint = Color(0xFF1A1030).copy(alpha = 0.46f), bevel = 9.dp, elevation = 12.dp)

/** Without a wallpaper behind it (over other apps): dark and see-through. */
private val PlainBar = Color(0xE01E1A27)
private val PlainRim = Color(0x2EFFFFFF)

/**
 * The volume bar placed where the iPhone shows it, over the whole screen; only the
 * bar itself takes touches.
 */
@Composable
fun VolumeHud(
    events: Flow<VolumeEvent>,
    initialLevel: () -> Float,
    onSet: (Float) -> Float,
    left: Boolean,
    modifier: Modifier = Modifier,
) {
    Layout(
        content = { VolumeBar(events, initialLevel, onSet, left, glass = true) },
        modifier = modifier,
    ) { measurables, constraints ->
        val bar = measurables.first().measure(Constraints())
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        layout(width, height) {
            val margin = VolumeBarMetrics.Margin.roundToPx()
            val x = if (left) margin else width - margin - bar.width
            bar.place(x, (height * VolumeBarMetrics.Top).roundToInt())
        }
    }
}

/**
 * The volume bar of the iPhone: a pill that comes out of the side of the screen when
 * a volume key is pressed, filled from the bottom as loud as the sound is, with a
 * speaker at the bottom. It stretches when a key pushes past the end, follows the
 * finger up and down, and goes away by itself.
 *
 * @param glass the launcher's glass (over the wallpaper), or a dark bar (over other apps).
 */
@Composable
fun VolumeBar(
    events: Flow<VolumeEvent>,
    initialLevel: () -> Float,
    onSet: (Float) -> Float,
    left: Boolean,
    glass: Boolean,
    modifier: Modifier = Modifier,
    onHidden: () -> Unit = {},
) {
    val theme = LocalTheme.current
    val scope = rememberCoroutineScope()
    val presence = remember { Animatable(0f) }
    val level = remember { Animatable(initialLevel().coerceIn(0f, 1f)) }
    val stretch = remember { Animatable(0f) }
    var pokes by remember { mutableIntStateOf(0) }
    var touching by remember { mutableStateOf(false) }
    val currentOnSet by rememberUpdatedState(onSet)
    val currentOnHidden by rememberUpdatedState(onHidden)

    LaunchedEffect(events) {
        events.collect { e ->
            pokes++
            launch { presence.animateTo(1f, ShowSpring) }
            launch { level.animateTo(e.level.coerceIn(0f, 1f), LevelSpring) }
            if (e.pastEnd != 0) {
                launch {
                    stretch.animateTo(e.pastEnd.sign.toFloat(), StretchOut)
                    stretch.animateTo(0f, StretchBack)
                }
            }
        }
    }

    // it goes away a moment after the last press (not while a finger is on it)
    LaunchedEffect(pokes, touching) {
        if (pokes == 0 || touching) return@LaunchedEffect
        delay(HIDE_AFTER_MS)
        presence.animateTo(0f, HideSpec)
        currentOnHidden()
    }

    // the glass shows the wallpaper where the bar is while it slides and stretches
    if (glass) {
        LaunchedEffect(Unit) {
            snapshotFlow { presence.value * 8f + stretch.value }.collect {
                GlassPositions.refresh()
                withFrameNanos { }
                GlassPositions.refresh()
            }
        }
    }

    val shown by remember { derivedStateOf { presence.value > 0f } }
    val pressed by animateFloatAsState(
        if (touching) 1f else 0f,
        spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "pressed",
    )
    val target = level.targetValue

    val margin = with(LocalDensity.current) { VolumeBarMetrics.Margin.toPx() }
    Box(modifier.size(VolumeBarMetrics.Width, VolumeBarMetrics.Height)) {
        if (shown) {
            val motion = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = presence.value
                    val s = stretch.value
                    // out of the side of the screen
                    translationX = (if (left) -1f else 1f) * (1f - p) * (size.width + margin)
                    alpha = p.coerceIn(0f, 1f)
                    // longer (and a bit thinner) when pushed past the end, from the other end
                    val long = VolumeBarMetrics.Stretch * abs(s)
                    val grow = 0.06f * pressed
                    scaleY = 1f + long + grow * 0.5f
                    scaleX = 1f - long * 0.4f + grow
                    transformOrigin = TransformOrigin(if (left) 0f else 1f, if (s >= 0f) 1f else 0f)
                }
                .semantics {
                    contentDescription = "Volume"
                    progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f)
                    setProgress { value ->
                        pokes++
                        val got = currentOnSet(value)
                        scope.launch { level.animateTo(got, LevelSpring) }
                        true
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        touching = true
                        var raw = level.value
                        var moved = false
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val dy = change.positionChange().y
                                if (dy == 0f) continue
                                change.consume()
                                moved = true
                                // the finger moves the level; past the ends the bar stretches, harder and harder
                                raw -= dy / height
                                val now = raw.coerceIn(0f, 1f)
                                val over = raw - now
                                currentOnSet(now)
                                scope.launch {
                                    level.snapTo(now)
                                    stretch.snapTo(over.sign * (1f - 1f / (1f + 4f * abs(over))))
                                }
                            }
                        } finally {
                            touching = false
                            pokes++
                            if (moved) {
                                scope.launch { stretch.animateTo(0f, StretchBack) }
                                // the volume goes by steps: the fill settles on the one it got
                                scope.launch { level.animateTo(currentOnSet(level.value), LevelSpring) }
                            }
                        }
                    }
                }
            Bar(motion, glass) { level.value }
        }
    }
}

/** The pill: glass (or dark) with the light fill and the speaker. */
@Composable
private fun Bar(modifier: Modifier, glass: Boolean, level: () -> Float) {
    val theme = LocalTheme.current
    val fill = theme.rimWhite
    val onFill = theme(Color(0xFF8C8499))
    val onEmpty = theme.textPrimary.copy(alpha = 0.9f)
    val content = Modifier
        .fillMaxSize()
        .drawWithCache {
            val radius = size.width / 2f
            val clip = Path().apply {
                addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius)))
            }
            val glyph = 21.dp.toPx()
            val glyphLeft = (size.width - glyph) / 2f
            val glyphTop = size.height - glyph - 13.dp.toPx()
            onDrawBehind {
                val lv = level().coerceIn(0f, 1f)
                val top = size.height * (1f - lv)
                if (lv > 0f) {
                    clipPath(clip) {
                        drawRect(fill, Offset(0f, top), Size(size.width, size.height - top))
                    }
                }
                // the speaker: grey where the fill covers it, light where it doesn't
                val right = size.width - glyphLeft - glyph
                val bottom = size.height - glyphTop - glyph
                clipRect(top = top) {
                    inset(glyphLeft, glyphTop, right, bottom) { speaker(onFill, lv) }
                }
                clipRect(bottom = top) {
                    inset(glyphLeft, glyphTop, right, bottom) { speaker(onEmpty, lv) }
                }
            }
        }

    if (glass) {
        GlassBox(modifier, GlassShape.Pill, BarGlass, bloom = false, layer = false) {
            Box(content)
        }
    } else {
        val shape = RoundedCornerShape(50)
        Box(
            modifier
                .background(PlainBar, shape)
                .border(1.dp, PlainRim, shape),
        ) {
            Box(content)
        }
    }
}
