package io.github.akiraaa47sketch.launcher.ui.volume

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.VolumeColor
import io.github.akiraaa47sketch.launcher.data.VolumeEvent
import io.github.akiraaa47sketch.launcher.data.VolumeLevels
import io.github.akiraaa47sketch.launcher.data.VolumeStream
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.alarm
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.bell
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.bluetooth
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.dots
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.handset
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.message
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.speaker
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.vibrate
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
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

    /** The "•••" under the bar, which opens the other volumes. */
    val Button = 32.dp
    val ButtonGap = 10.dp

    /** The panel of the other volumes, beside the bar. */
    val PanelGap = 10.dp
    val PanelPad = 10.dp
    val PanelLabel = 22.dp
    val Height2 get() = Height + ButtonGap + Button

    /** The volumes of the panel, side by side. */
    val PanelStreams = listOf(VolumeStream.Ring, VolumeStream.Notification, VolumeStream.Alarm, VolumeStream.Call)

    /** The width of a volume of the panel, so that it fits on a screen [screenWidth] wide. */
    fun column(screenWidth: Dp): Dp {
        val room = screenWidth - Margin * 2 - Width - PanelGap - PanelPad * 2
        return (room / PanelStreams.size).coerceIn(48.dp, 64.dp)
    }

    fun panelWidth(screenWidth: Dp): Dp = column(screenWidth) * PanelStreams.size + PanelPad * 2

    /** All the bar takes with its button and its panel (open). */
    fun fullWidth(screenWidth: Dp): Dp = Width + PanelGap + panelWidth(screenWidth)
}

/** Whether the panel of the other volumes is open. */
@Stable
class VolumePanelState {
    var expanded by mutableStateOf(false)
}

/** The bar comes out of the side quickly, with a little bounce. */
private val ShowSpring = spring<Float>(dampingRatio = 0.74f, stiffness = 520f, visibilityThreshold = 0.001f)
private val HideSpec = tween<Float>(durationMillis = 260)
private val LevelSpring = spring<Float>(dampingRatio = 1f, stiffness = 650f, visibilityThreshold = 0.0005f)
private val StretchOut = spring<Float>(dampingRatio = 1f, stiffness = 1400f, visibilityThreshold = 0.002f)
private val StretchBack = spring<Float>(dampingRatio = 0.5f, stiffness = 420f, visibilityThreshold = 0.002f)

/** How long the bar stays after the last press. */
private const val HIDE_AFTER_MS = 1600L

/** ...and with its panel open, after the last touch. */
private const val PANEL_HIDE_AFTER_MS = 6000L

private val PanelSpring = spring<Float>(dampingRatio = 0.78f, stiffness = 520f, visibilityThreshold = 0.001f)

/** The speaker turning into the Bluetooth sign (and back). */
private val GlyphSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 420f, visibilityThreshold = 0.002f)

/** The name of the device coming out from behind the bar, and going back. */
private val TagSpring = spring<Float>(dampingRatio = 0.76f, stiffness = 360f, visibilityThreshold = 0.001f)
private val TagOutSpring = spring<Float>(dampingRatio = 1f, stiffness = 700f, visibilityThreshold = 0.002f)

/** Dark glass, so the light fill stands out on any wallpaper. */
private val BarGlass = GlassStyle.Pill.copy(tint = Color(0xFF1A1030).copy(alpha = 0.46f), bevel = 9.dp, elevation = 12.dp)

/** The colour of the fill for a [VolumeColor] (white, the launcher's colour or its own). */
fun volumeFill(color: VolumeColor, theme: ThemeColors): Color = when {
    color == VolumeColor.White -> theme.rimWhite
    color.argb != null -> Color(color.argb)
    else -> theme(Color(0xFFB794FF))
}

/** The colours of the bar: its fill and what is drawn on the fill (the speaker). */
@Stable
private class BarColors(val fill: Color, val onFill: Color)

private val LocalBarColors = staticCompositionLocalOf<BarColors?> { null }

@Composable
private fun barColors(): BarColors {
    LocalBarColors.current?.let { return it }
    val theme = LocalTheme.current
    return BarColors(theme.rimWhite, theme(Color(0xFF8C8499)))
}

/** What is drawn on a [fill]: grey on white, a dark shade of a light colour, white on a dark one. */
private fun onFillOf(fill: Color, theme: ThemeColors): Color = when {
    fill == theme.rimWhite -> theme(Color(0xFF8C8499))
    fill.luminance() > 0.45f -> lerp(fill, Color(0xFF14101C), 0.62f)
    else -> Color.White.copy(alpha = 0.95f)
}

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
    /** The other volumes, for the panel the "•••" opens (none: no "•••"). */
    levels: VolumeLevels? = null,
    panel: VolumePanelState = remember { VolumePanelState() },
    /** The colour of the fill (see [volumeFill]); unspecified: white. */
    fill: Color = Color.Unspecified,
) {
    Layout(
        content = {
            // while the panel is open a touch anywhere else closes it
            if (panel.expanded) {
                Box(Modifier.pointerInput(Unit) { detectTapGestures { panel.expanded = false } })
            }
            VolumeBar(events, initialLevel, onSet, left, glass = true, levels = levels, panel = panel, fill = fill)
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val catcher = if (measurables.size > 1) measurables.first().measure(Constraints.fixed(width, height)) else null
        val bar = measurables.last().measure(Constraints())
        layout(width, height) {
            catcher?.place(0, 0)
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
    /** The other volumes, for the panel the "•••" under the bar opens (none: no "•••"). */
    levels: VolumeLevels? = null,
    panel: VolumePanelState = remember { VolumePanelState() },
    /** The colour of the fill (see [volumeFill]); unspecified: white. */
    fill: Color = Color.Unspecified,
    /** The name of the Bluetooth device beside the bar (there must be room for it: the launcher's bar). */
    showDevice: Boolean = glass,
) {
    val theme = LocalTheme.current
    val colors = remember(fill, theme) {
        val f = fill.takeOrElse { theme.rimWhite }
        BarColors(f, onFillOf(f, theme))
    }
    CompositionLocalProvider(LocalBarColors provides colors) {
        BarWithPanel(events, initialLevel, onSet, left, glass, modifier, onHidden, levels, panel, showDevice)
    }
}

@Composable
private fun BarWithPanel(
    events: Flow<VolumeEvent>,
    initialLevel: () -> Float,
    onSet: (Float) -> Float,
    left: Boolean,
    glass: Boolean,
    modifier: Modifier,
    onHidden: () -> Unit,
    levels: VolumeLevels?,
    panel: VolumePanelState,
    showDevice: Boolean,
) {
    val scope = rememberCoroutineScope()
    val presence = remember { Animatable(0f) }
    val level = remember { Animatable(initialLevel().coerceIn(0f, 1f)) }
    val stretch = remember { Animatable(0f) }
    var pokes by remember { mutableIntStateOf(0) }
    var touching by remember { mutableStateOf(false) }
    val currentOnSet by rememberUpdatedState(onSet)
    val currentOnHidden by rememberUpdatedState(onHidden)
    // the Bluetooth device the sound goes to (null: the phone)
    var device by remember { mutableStateOf<String?>(null) }
    val onBluetooth = remember { Animatable(0f) }
    val tag = remember { Animatable(0f) }

    LaunchedEffect(events) {
        events.collect { e ->
            pokes++
            device = e.bluetooth
            launch { onBluetooth.animateTo(if (e.bluetooth != null) 1f else 0f, GlyphSpring) }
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

    // it goes away a moment after the last press (not while a finger is on it), later with the panel open
    LaunchedEffect(pokes, touching, panel.expanded) {
        if (pokes == 0 || touching) return@LaunchedEffect
        delay(if (panel.expanded) PANEL_HIDE_AFTER_MS else HIDE_AFTER_MS)
        panel.expanded = false
        presence.animateTo(0f, HideSpec)
        currentOnHidden()
    }

    // the glass shows the wallpaper where the bar is while it slides and stretches
    if (glass) {
        LaunchedEffect(Unit) {
            snapshotFlow { presence.value * 8f + stretch.value + tag.value * 3f }.collect {
                GlassPositions.refresh()
                withFrameNanos { }
                GlassPositions.refresh()
            }
        }
    }

    val shown by remember { derivedStateOf { presence.value > 0f } }
    // the name of the device comes out from behind the bar a moment after it, and goes with the panel
    val wantTag = showDevice && device != null && !panel.expanded && pokes > 0 && presence.targetValue > 0f
    LaunchedEffect(wantTag) {
        if (wantTag) {
            delay(70)
            tag.animateTo(1f, TagSpring)
        } else {
            tag.animateTo(0f, TagOutSpring)
        }
    }
    val pressed by animateFloatAsState(
        if (touching) 1f else 0f,
        spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "pressed",
    )
    val target = level.targetValue

    val margin = with(LocalDensity.current) { VolumeBarMetrics.Margin.toPx() }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val area = if (levels == null) {
        DpSize(VolumeBarMetrics.Width, VolumeBarMetrics.Height)
    } else {
        DpSize(VolumeBarMetrics.fullWidth(screenWidth), VolumeBarMetrics.Height2)
    }
    val side = if (left) Alignment.TopStart else Alignment.TopEnd
    Box(modifier.size(area), contentAlignment = side) {
        if (shown && levels != null) {
            MorePanel(
                levels = levels,
                panel = panel,
                left = left,
                glass = glass,
                presence = { presence.value },
                onPoke = { pokes++ },
                modifier = Modifier
                    .padding(
                        start = if (left) VolumeBarMetrics.Width + VolumeBarMetrics.PanelGap else 0.dp,
                        end = if (left) 0.dp else VolumeBarMetrics.Width + VolumeBarMetrics.PanelGap,
                    )
                    .size(VolumeBarMetrics.panelWidth(screenWidth), VolumeBarMetrics.Height2),
            )
            MoreButton(
                expanded = panel.expanded,
                glass = glass,
                onClick = {
                    pokes++
                    panel.expanded = !panel.expanded
                },
                modifier = Modifier
                    .padding(
                        top = VolumeBarMetrics.Height + VolumeBarMetrics.ButtonGap,
                        start = if (left) (VolumeBarMetrics.Width - VolumeBarMetrics.Button) / 2 else 0.dp,
                        end = if (left) 0.dp else (VolumeBarMetrics.Width - VolumeBarMetrics.Button) / 2,
                    )
                    .size(VolumeBarMetrics.Button)
                    .graphicsLayer {
                        val p = presence.value
                        translationX = (if (left) -1f else 1f) * (1f - p) * (VolumeBarMetrics.Width.toPx() + margin)
                        alpha = p.coerceIn(0f, 1f)
                    },
            )
        }
        val shownDevice = device
        if (shown && shownDevice != null && showDevice) {
            DeviceTag(
                name = shownDevice,
                glass = glass,
                modifier = Modifier
                    .padding(
                        start = if (left) VolumeBarMetrics.Width + VolumeBarMetrics.PanelGap else 0.dp,
                        end = if (left) 0.dp else VolumeBarMetrics.Width + VolumeBarMetrics.PanelGap,
                        top = 10.dp,
                    )
                    .widthIn(max = 210.dp)
                    .graphicsLayer {
                        val t = tag.value
                        alpha = (t * presence.value).coerceIn(0f, 1f)
                        translationX = (if (left) -1f else 1f) * (1f - t) * 28.dp.toPx()
                        val s = 0.86f + 0.14f * t
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(if (left) 0f else 1f, 0.5f)
                    },
            )
        }
        if (shown) {
            val motion = Modifier
                .size(VolumeBarMetrics.Width, VolumeBarMetrics.Height)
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
            Bar(motion, glass, bluetooth = { onBluetooth.value }) { level.value }
        }
    }
}

/** The "•••" under the bar: opens (and closes) the panel of the other volumes. */
@Composable
private fun MoreButton(expanded: Boolean, glass: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val theme = LocalTheme.current
    val colors = barColors()
    val open by animateFloatAsState(if (expanded) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 600f), label = "more")
    val content = Modifier
        .fillMaxSize()
        .semantics {
            contentDescription = if (expanded) "Fechar os outros volumes" else "Outros volumes"
            role = Role.Button
        }
        .pointerInput(Unit) { detectTapGestures { onClick() } }
        .drawWithCache {
            val glyph = size.width * 0.62f
            val inset = (size.width - glyph) / 2f
            onDrawBehind {
                // the light fills it while the panel is open
                if (open > 0f) drawCircle(colors.fill.copy(alpha = 0.9f * open), radius = size.width / 2f * open)
                val color = lerp(theme.textPrimary.copy(alpha = 0.92f), colors.onFill, open)
                inset(inset, inset, inset, inset) {
                    if (open < 0.5f) dots(color) else close(color)
                }
            }
        }
    if (glass) {
        GlassBox(modifier, GlassShape.Pill, BarGlass, bloom = false, layer = false) { Box(content) }
    } else {
        Box(modifier.background(PlainBar, CircleShape).border(1.dp, PlainRim, CircleShape)) { Box(content) }
    }
}

/**
 * The other volumes of the phone, beside the bar: ringtone, notifications, alarm and
 * calls, each a slim bar of its own that the finger moves up and down.
 */
@Composable
private fun MorePanel(
    levels: VolumeLevels,
    panel: VolumePanelState,
    left: Boolean,
    glass: Boolean,
    presence: () -> Float,
    onPoke: () -> Unit,
    modifier: Modifier,
) {
    val open = remember { Animatable(0f) }
    LaunchedEffect(panel.expanded) { open.animateTo(if (panel.expanded) 1f else 0f, PanelSpring) }
    if (glass) {
        LaunchedEffect(Unit) {
            snapshotFlow { open.value }.collect {
                GlassPositions.refresh()
                withFrameNanos { }
                GlassPositions.refresh()
            }
        }
    }
    val visible by remember { derivedStateOf { open.value > 0.002f } }
    if (!visible && !panel.expanded) return
    // read again when it opens, and after each change (the ringtone and the notifications may go together)
    val shown = remember { mutableStateMapOf<VolumeStream, Float>() }
    fun refresh() = VolumeBarMetrics.PanelStreams.forEach { shown[it] = levels.level(it) }
    LaunchedEffect(panel.expanded) { if (panel.expanded) refresh() }
    val motion = Modifier.graphicsLayer {
        val p = open.value
        alpha = (p * presence()).coerceIn(0f, 1f)
        val s = 0.88f + 0.12f * p
        scaleX = s
        scaleY = s
        translationX = (if (left) -1f else 1f) * (1f - p) * 26.dp.toPx()
        transformOrigin = TransformOrigin(if (left) 0f else 1f, 0.4f)
    }
    val content: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxSize()
                .padding(VolumeBarMetrics.PanelPad),
        ) {
            for (stream in VolumeBarMetrics.PanelStreams) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    StreamBar(
                        stream = stream,
                        level = shown[stream] ?: 0f,
                        enabled = panel.expanded,
                        onSet = { value ->
                            onPoke()
                            val got = levels.set(stream, value)
                            refresh()
                            got
                        },
                        modifier = Modifier
                            .width(40.dp)
                            .weight(1f),
                    )
                    StreamLabel(stream.title)
                }
            }
        }
    }
    if (glass) {
        GlassBox(modifier.then(motion), GlassShape(26.dp), BarGlass, bloom = false, layer = false) { content() }
    } else {
        Box(modifier.then(motion).background(PlainBar, RoundedCornerShape(26.dp)).border(1.dp, PlainRim, RoundedCornerShape(26.dp))) {
            content()
        }
    }
}

@Composable
private fun StreamLabel(text: String) {
    val theme = LocalTheme.current
    Box(Modifier.height(VolumeBarMetrics.PanelLabel), contentAlignment = Alignment.BottomCenter) {
        BasicText(
            text,
            style = textStyle(10.5.dp.textSize(), theme.textPrimary.copy(alpha = 0.9f), FontWeight.Medium),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** One volume of the panel: a slim track filled as loud as it is, its sign at the bottom. */
@Composable
private fun StreamBar(
    stream: VolumeStream,
    level: Float,
    enabled: Boolean,
    onSet: (Float) -> Float,
    modifier: Modifier,
) {
    val theme = LocalTheme.current
    val scope = rememberCoroutineScope()
    val fill = remember { Animatable(level) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(level) { if (!dragging) fill.animateTo(level, LevelSpring) }
    val currentOnSet by rememberUpdatedState(onSet)
    val track = theme.textPrimary.copy(alpha = 0.14f)
    val colors = barColors()
    val bright = colors.fill
    val onFill = colors.onFill
    val onEmpty = theme.textPrimary.copy(alpha = 0.9f)
    Box(
        modifier
            .semantics {
                contentDescription = stream.title
                progressBarRangeInfo = ProgressBarRangeInfo(level, 0f..1f)
                setProgress { value ->
                    val got = currentOnSet(value)
                    scope.launch { fill.animateTo(got, LevelSpring) }
                    true
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    dragging = true
                    var raw = fill.value
                    val height = size.height.toFloat().coerceAtLeast(1f)
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val dy = change.positionChange().y
                            if (dy == 0f) continue
                            change.consume()
                            raw = (raw - dy / height).coerceIn(0f, 1f)
                            currentOnSet(raw)
                            scope.launch { fill.snapTo(raw) }
                        }
                    } finally {
                        dragging = false
                        scope.launch { fill.animateTo(currentOnSet(fill.value), LevelSpring) }
                    }
                }
            }
            .drawWithCache {
                val radius = size.width / 2f
                val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius))) }
                val glyph = (size.width * 0.5f).coerceAtMost(19.dp.toPx())
                val glyphLeft = (size.width - glyph) / 2f
                val glyphTop = size.height - glyph - 10.dp.toPx()
                onDrawBehind {
                    val lv = fill.value.coerceIn(0f, 1f)
                    val top = size.height * (1f - lv)
                    clipPath(clip) {
                        drawRect(track)
                        if (lv > 0f) drawRect(bright, Offset(0f, top), Size(size.width, size.height - top))
                    }
                    val right = size.width - glyphLeft - glyph
                    val bottom = size.height - glyphTop - glyph
                    clipRect(top = top) { inset(glyphLeft, glyphTop, right, bottom) { streamGlyph(stream, onFill, lv) } }
                    clipRect(bottom = top) { inset(glyphLeft, glyphTop, right, bottom) { streamGlyph(stream, onEmpty, lv) } }
                }
            },
    )
}

/** The sign of each volume (the ringtone shaking when silent). */
private fun DrawScope.streamGlyph(stream: VolumeStream, color: Color, level: Float) = when (stream) {
    VolumeStream.Media -> speaker(color, level)
    VolumeStream.Ring -> if (level <= 0f) vibrate(color) else bell(color)
    VolumeStream.Notification -> message(color)
    VolumeStream.Alarm -> alarm(color)
    VolumeStream.Call -> handset(color)
}

/**
 * The pill: glass (or dark) with the light fill and the speaker, which turns into the
 * Bluetooth sign while the sound goes to a Bluetooth device ([bluetooth], 0..1).
 */
@Composable
private fun Bar(modifier: Modifier, glass: Boolean, bluetooth: () -> Float, level: () -> Float) {
    val theme = LocalTheme.current
    val colors = barColors()
    val fill = colors.fill
    val onFill = colors.onFill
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
                // the speaker (or the Bluetooth sign): dark where the fill covers it, light where it doesn't
                val right = size.width - glyphLeft - glyph
                val bottom = size.height - glyphTop - glyph
                val bt = bluetooth().coerceIn(0f, 1f)
                fun DrawScope.sign(color: Color) {
                    if (bt < 1f) {
                        val k = 1f - bt
                        scale(0.6f + 0.4f * k, Offset(size.width / 2f, size.height / 2f)) { speaker(color.copy(alpha = color.alpha * k), lv) }
                    }
                    if (bt > 0f) {
                        scale(0.6f + 0.4f * bt, Offset(size.width / 2f, size.height / 2f)) { bluetooth(color.copy(alpha = color.alpha * bt)) }
                    }
                }
                clipRect(top = top) {
                    inset(glyphLeft, glyphTop, right, bottom) { sign(onFill) }
                }
                clipRect(bottom = top) {
                    inset(glyphLeft, glyphTop, right, bottom) { sign(onEmpty) }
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

/** The Bluetooth device the sound goes to, in a small pill beside the bar. */
@Composable
private fun DeviceTag(name: String, glass: Boolean, modifier: Modifier) {
    val theme = LocalTheme.current
    val colors = barColors()
    val content: @Composable () -> Unit = {
        Row(
            Modifier
                .semantics { contentDescription = "Som no $name" }
                .padding(start = 7.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(24.dp).background(colors.fill, CircleShape), contentAlignment = Alignment.Center) {
                Glyph(Modifier.size(15.dp)) { bluetooth(colors.onFill) }
            }
            Spacer(Modifier.width(8.dp))
            BasicText(
                name,
                style = textStyle(13.dp.textSize(), theme.textPrimary, FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (glass) {
        GlassBox(modifier, GlassShape.Pill, BarGlass, bloom = false, layer = false) { content() }
    } else {
        Box(modifier.background(PlainBar, CircleShape).border(1.dp, PlainRim, CircleShape)) { content() }
    }
}
