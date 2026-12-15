package io.github.akiraaa47sketch.launcher.ui.island

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.island.IslandAlert
import io.github.akiraaa47sketch.launcher.island.IslandRules
import io.github.akiraaa47sketch.launcher.island.IslandShow
import io.github.akiraaa47sketch.launcher.island.Live
import io.github.akiraaa47sketch.launcher.island.LiveAction
import io.github.akiraaa47sketch.launcher.island.LiveKind
import io.github.akiraaa47sketch.launcher.island.LiveNote
import io.github.akiraaa47sketch.launcher.island.ActionTone
import io.github.akiraaa47sketch.launcher.island.RingerMode
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.battery
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.bell
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.handset
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.headphones
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.location
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.output
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pause
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.play
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipNext
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipPrevious
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.timer
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.vibrate
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where the front camera is: the island sits around it (all in px). */
@Immutable
data class IslandGeometry(
    val screenWidth: Int,
    /** The middle of the camera, from the left of the screen. */
    val centerX: Int,
    /** The middle of the camera, from the top of the screen. */
    val centerY: Int,
    /** How wide the camera hole is (0: the screen has none). */
    val hole: Int,
)

/** The sizes of the island (in px) for a screen and its camera. */
class IslandSizes(private val geometry: IslandGeometry, private val density: Float) {
    private fun dp(v: Float) = v * density

    /**
     * The small island: a little taller than the camera, with the camera in the middle
     * (thinner when the camera is close to the top of the screen).
     */
    val height: Float = run {
        if (geometry.hole <= 0) return@run dp(30f)
        val h = (geometry.hole + dp(16f)).coerceIn(dp(30f), dp(38f))
        val above = geometry.centerY - dp(2f)
        if (h / 2f > above) max(geometry.hole + dp(8f), 2f * above) else h
    }

    /** From the top of the screen. */
    val top: Float = (geometry.centerY - height / 2f).coerceAtLeast(0f)

    /** The widest the island gets, centred on the camera. */
    val wide: Float = (2f * min(geometry.centerX, geometry.screenWidth - geometry.centerX) - dp(16f)).coerceIn(dp(200f), dp(420f))

    /** Room around the island in its window, for the bounce. */
    val pad: Float = dp(12f)

    /** Inside the camera: where the island comes out of and goes back into. */
    val dot: Float = if (geometry.hole > 0) geometry.hole * 0.9f else dp(12f)

    /** The camera, from the middle of the island: what the small island keeps clear of. */
    val holeRadius: Float = geometry.hole / 2f

    fun size(show: IslandShow): Size = when (show) {
        IslandShow.Hidden -> Size(dot, dot)
        is IslandShow.Compact -> Size(min(compactWidth(show.live), wide), height)
        is IslandShow.Expanded -> Size(wide, expandedHeight(show.live))
        is IslandShow.Alert -> Size(min(alertWidth(show.alert), wide), height)
    }

    private fun compactWidth(live: Live): Float = dp(
        when (live) {
            is Live.Music -> 176f
            is Live.Note -> when (live.note.kind) {
                LiveKind.Ringing -> 214f
                LiveKind.Navigation -> 224f
                else -> 182f
            }
        },
    )

    private fun expandedHeight(live: Live): Float = dp(
        when (live) {
            is Live.Music -> 188f
            is Live.Note -> if (live.note.actions.isEmpty()) 100f else 156f
        },
    )

    private fun alertWidth(alert: IslandAlert): Float = dp(
        when (alert) {
            is IslandAlert.Charging -> 286f
            is IslandAlert.Ringer -> 244f
            is IslandAlert.Headphones -> 280f
        },
    )

    /** Round at the ends while small, softer corners when big. */
    fun corner(height: Float): Float = min(height / 2f, dp(42f))

    /**
     * The window that holds the island at this size: with room for the bounce while it
     * morphs, just the island once it has settled (so that a touch next to it reaches the
     * app below).
     */
    fun window(width: Float, height: Float, settled: Boolean = false): IntSize {
        val room = if (settled) 0f else pad
        return IntSize((width + 2 * room).roundToInt(), (top + height + room).roundToInt())
    }
}

/** What the island does when it is touched. */
interface IslandActions {
    /** A tap: opens what the island shows (the player, the call, the timer…). */
    fun open(show: IslandShow) {}
    fun expand(live: Live) {}
    fun collapse() {}
    fun playPause() {}
    fun next() {}
    fun previous() {}
    fun output() {}
    fun action(note: LiveNote, action: LiveAction) {}
}

/** The clock of the island's times (a fixed one in tests). */
val LocalIslandClock = staticCompositionLocalOf<() -> Long> { System::currentTimeMillis }

/** A lively spring, like the iPhone's island. */
private val Morph = spring<Float>(dampingRatio = 0.68f, stiffness = 380f, visibilityThreshold = 0.5f)

private val Green = Color(0xFF32D74B)
private val Orange = Color(0xFFFF9F0A)
private val Red = Color(0xFFFF453A)
private val Faint = Color(0x2EFFFFFF)
private val Secondary = Color(0x99FFFFFF)

/** Bars of the music move 25 times a second: enough for the eye, light on the battery. */
private const val BARS_FRAME_MS = 40L

/** The black island: rounder at the ends while small, softer corners when big. */
private class IslandShape(private val maxCorner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = min(size.height / 2f, maxCorner)
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r)))
    }
}

private enum class Gesture { Tap, LongPress, SwipeDown, SwipeUp, None }

/**
 * The island of the iPhone, around the front camera: black, small while it shows what
 * goes on (music, a call, a timer), big with the controls after a long press, wide for
 * a moment for an alert. It morphs between them with a spring and goes back into the
 * camera when there is nothing to show.
 *
 * It fills its window: [onWindow] asks for the window size the island needs, and
 * [onGone] says when it has gone back into the camera.
 */
@Composable
fun Island(
    show: IslandShow,
    geometry: IslandGeometry,
    actions: IslandActions,
    modifier: Modifier = Modifier,
    onWindow: (IntSize) -> Unit = {},
    onGone: () -> Unit = {},
) {
    val density = LocalDensity.current.density
    val sizes = remember(geometry, density) { IslandSizes(geometry, density) }
    val target = sizes.size(show)
    val hidden = show == IslandShow.Hidden
    val width = remember { Animatable(sizes.dot) }
    val height = remember { Animatable(sizes.dot) }
    val shown = remember { Animatable(0f) }
    val currentOnWindow by rememberUpdatedState(onWindow)
    val currentOnGone by rememberUpdatedState(onGone)
    val currentShow by rememberUpdatedState(show)
    val currentActions by rememberUpdatedState(actions)
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(target, hidden) {
        // the window first grows to hold the island as it is and as it will be
        currentOnWindow(sizes.window(max(width.value, target.width), max(height.value, target.height)))
        coroutineScope {
            launch { width.animateTo(target.width, Morph) }
            launch { height.animateTo(target.height, Morph) }
            launch { shown.animateTo(if (hidden) 0f else 1f, if (hidden) tween(150, delayMillis = 150) else tween(90)) }
        }
        if (hidden) currentOnGone() else currentOnWindow(sizes.window(target.width, target.height, settled = true))
    }

    val shape = remember(sizes) { IslandShape(sizes.corner(Float.MAX_VALUE)) }
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, sizes.top.roundToInt()) }
                .layout { measurable, _ ->
                    val w = width.value.roundToInt().coerceAtLeast(1)
                    val h = height.value.roundToInt().coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) { placeable.place(0, 0) }
                }
                .graphicsLayer {
                    alpha = shown.value
                    this.shape = shape
                    clip = true
                }
                .background(Color.Black)
                .semantics { contentDescription = "Ilha: " + describe(show) }
                .pointerInput(Unit) {
                    val swipe = 24.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dy = 0f
                        // a tap, a drag or (when the finger stays) a long press
                        val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            var result: Gesture? = null
                            while (result == null) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                result = when {
                                    change == null -> Gesture.None
                                    !change.pressed -> if (change.isConsumed) Gesture.None else Gesture.Tap
                                    else -> {
                                        dy += change.positionChange().y
                                        if (abs(dy) > viewConfiguration.touchSlop) Gesture.SwipeDown else null
                                    }
                                }
                            }
                            result
                        }
                        val gesture = when (early) {
                            null -> Gesture.LongPress
                            Gesture.SwipeDown -> {
                                // a drag: follow it to the end, then see which way it went
                                while (true) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    dy += change.positionChange().y
                                    change.consume()
                                    if (!change.pressed) break
                                }
                                when {
                                    dy > swipe -> Gesture.SwipeDown
                                    dy < -swipe -> Gesture.SwipeUp
                                    else -> Gesture.None
                                }
                            }
                            else -> early
                        }
                        val now = currentShow
                        when (gesture) {
                            Gesture.Tap -> currentActions.open(now)
                            Gesture.LongPress, Gesture.SwipeDown -> if (now is IslandShow.Compact) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentActions.expand(now.live)
                            }
                            Gesture.SwipeUp -> currentActions.collapse()
                            Gesture.None -> Unit
                        }
                    }
                },
        ) {
            AnimatedContent(
                targetState = show,
                contentKey = ::contentKey,
                transitionSpec = {
                    (fadeIn(tween(200, delayMillis = 90)) + scaleIn(tween(260, delayMillis = 60), initialScale = 0.9f))
                        .togetherWith(fadeOut(tween(90)) + scaleOut(tween(160), targetScale = 0.92f))
                        .using(SizeTransform(clip = false))
                },
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
                label = "island",
            ) { state ->
                val size = sizes.size(state)
                val d = LocalDensity.current
                Box(Modifier.requiredSize(with(d) { size.width.toDp() }, with(d) { size.height.toDp() })) {
                    IslandContent(state, sizes, actions)
                }
            }
        }
    }
}

private fun contentKey(show: IslandShow): String = when (show) {
    IslandShow.Hidden -> "hidden"
    is IslandShow.Compact -> "compact:" + liveKey(show.live)
    is IslandShow.Expanded -> "expanded:" + liveKey(show.live)
    is IslandShow.Alert -> "alert:" + show.id
}

private fun liveKey(live: Live): String = when (live) {
    is Live.Music -> Live.MUSIC
    is Live.Note -> live.note.key + ":" + live.note.kind
}

/** What the island shows, in words (for TalkBack). */
internal fun describe(show: IslandShow): String = when (show) {
    IslandShow.Hidden -> "vazia"
    is IslandShow.Compact -> describe(show.live)
    is IslandShow.Expanded -> describe(show.live) + ", aberta"
    is IslandShow.Alert -> when (val a = show.alert) {
        is IslandAlert.Charging -> "carregando, ${a.level}%"
        is IslandAlert.Ringer -> ringerText(a.mode)
        is IslandAlert.Headphones -> "${a.name} conectado"
    }
}

private fun describe(live: Live): String = when (live) {
    is Live.Music -> (if (live.media.isPlaying) "tocando " else "pausado: ") +
        listOf(live.media.title, live.media.artist).filter { it.isNotEmpty() }.joinToString(", ")
    is Live.Note -> noteTitle(live.note)
}

private fun ringerText(mode: RingerMode) = when (mode) {
    RingerMode.Silent -> "Silencioso"
    RingerMode.Vibrate -> "Só vibrar"
    RingerMode.Sound -> "Som ativado"
}

private fun noteTitle(note: LiveNote): String = note.title.ifEmpty {
    when (note.kind) {
        LiveKind.Ringing, LiveKind.Call -> "Chamada"
        LiveKind.Navigation -> "Navegação"
        LiveKind.Timer -> "Timer"
        LiveKind.Stopwatch -> "Cronômetro"
    }
}

private fun noteText(note: LiveNote): String = note.text.ifEmpty {
    if (note.kind == LiveKind.Ringing) "Chamada recebida" else ""
}

/** The colour of the time of a note: green for calls, orange for timers. */
private fun clockColor(kind: LiveKind): Color = when (kind) {
    LiveKind.Ringing, LiveKind.Call -> Green
    LiveKind.Timer -> Orange
    else -> Color.White
}

@Composable
private fun IslandContent(show: IslandShow, sizes: IslandSizes, actions: IslandActions) {
    when (show) {
        IslandShow.Hidden -> Unit
        is IslandShow.Compact -> when (val live = show.live) {
            is Live.Music -> CompactMusic(live.media, sizes)
            is Live.Note -> CompactNote(live.note, sizes)
        }
        is IslandShow.Expanded -> when (val live = show.live) {
            is Live.Music -> ExpandedMusic(live.media, actions)
            is Live.Note -> ExpandedNote(live.note, actions)
        }
        is IslandShow.Alert -> AlertContent(show.alert, sizes)
    }
}

/**
 * The small island: something on the left of the camera and something on the right,
 * each kept clear of it.
 */
@Composable
private fun Sides(
    sizes: IslandSizes,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    val inset = with(LocalDensity.current) { ((sizes.height - 22.dp.toPx()) / 2f).coerceAtLeast(5.dp.toPx()).toDp() }
    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier.align(Alignment.CenterStart).padding(start = inset),
            verticalAlignment = Alignment.CenterVertically,
        ) { start() }
        Row(
            Modifier.align(Alignment.CenterEnd).padding(end = inset + 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { end() }
    }
}

/** The widest a text can be on one side of the camera, in a small island this wide. */
@Composable
private fun sideRoom(sizes: IslandSizes, width: Float): Dp = with(LocalDensity.current) {
    (width / 2f - sizes.holeRadius - 12.dp.toPx() - (sizes.height - 22.dp.toPx()) / 2f - 30.dp.toPx())
        .coerceAtLeast(24.dp.toPx()).toDp()
}

private fun style(size: androidx.compose.ui.unit.TextUnit, color: Color = Color.White, weight: FontWeight = FontWeight.Medium): TextStyle =
    textStyle(size, color, weight).copy(fontFeatureSettings = "tnum")

@Composable
private fun Line(text: String, style: TextStyle, modifier: Modifier = Modifier) =
    BasicText(text, modifier, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
private fun CompactMusic(media: MediaState, sizes: IslandSizes) {
    val accent = rememberAccent(media.art)
    val art = with(LocalDensity.current) { (sizes.height - 12.dp.toPx()).toDp() }
    Sides(
        sizes,
        start = { Art(media.art, art, art * 0.3f) },
        end = { Bars(accent, media.isPlaying, Modifier.size(18.dp, 14.dp)) },
    )
}

@Composable
private fun CompactNote(note: LiveNote, sizes: IslandSizes) {
    val room = sideRoom(sizes, sizes.size(IslandShow.Compact(Live.Note(note))).width)
    Sides(
        sizes,
        start = { NoteIcon(note, 22.dp, round = false) },
        end = {
            val clock = note.clock
            if (clock != null) {
                Line(clockText(note, clock), style(15.dp.textSize(), clockColor(note.kind)))
            } else {
                Line(noteTitle(note), style(14.dp.textSize()), Modifier.widthIn(max = room + 26.dp))
            }
        },
    )
}

@Composable
private fun clockText(note: LiveNote, clock: Long): String {
    val now by rememberNow(1000L)
    return IslandRules.clockText(clock, note.kind, now)
}

@Composable
private fun AlertContent(alert: IslandAlert, sizes: IslandSizes) {
    val room = sideRoom(sizes, sizes.size(IslandShow.Alert(alert, 0)).width)
    when (alert) {
        is IslandAlert.Charging -> Sides(
            sizes,
            start = { Line("Carregando", style(15.dp.textSize()), Modifier.padding(start = 8.dp)) },
            end = {
                Line("${alert.level}%", style(15.dp.textSize(), Green))
                Spacer(Modifier.width(6.dp))
                Glyph(Modifier.size(28.dp)) { battery(Color.White.copy(alpha = 0.55f), alert.level / 100f, Green) }
            },
        )
        is IslandAlert.Ringer -> {
            val color = when (alert.mode) {
                RingerMode.Silent -> Red
                RingerMode.Vibrate -> Orange
                RingerMode.Sound -> Color.White
            }
            Sides(
                sizes,
                start = {
                    Glyph(Modifier.size(22.dp)) {
                        if (alert.mode == RingerMode.Vibrate) vibrate(color) else bell(color, slashed = alert.mode == RingerMode.Silent)
                    }
                },
                end = { Line(ringerText(alert.mode), style(15.dp.textSize(), color)) },
            )
        }
        is IslandAlert.Headphones -> Sides(
            sizes,
            start = {
                Glyph(Modifier.size(22.dp)) { headphones(Color.White) }
                Spacer(Modifier.width(8.dp))
                Line(alert.name, style(14.dp.textSize()), Modifier.widthIn(max = room))
            },
            end = { Line("Conectado", style(14.dp.textSize(), Secondary)) },
        )
    }
}

@Composable
private fun ExpandedMusic(media: MediaState, actions: IslandActions) {
    val accent = rememberAccent(media.art)
    Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Art(media.art, 58.dp, 14.dp)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Line(media.title.ifEmpty { "Música" }, style(16.dp.textSize()))
                Line(media.artist, style(14.dp.textSize(), Secondary, FontWeight.Normal))
            }
            Spacer(Modifier.width(10.dp))
            Bars(accent, media.isPlaying, Modifier.size(24.dp, 20.dp))
        }
        Spacer(Modifier.height(14.dp))
        Progress(media)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(46.dp)) {
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                IslandButton("Anterior", 30.dp, actions::previous) { skipPrevious(it) }
                Spacer(Modifier.width(30.dp))
                IslandButton(if (media.isPlaying) "Pausar" else "Tocar", 36.dp, actions::playPause) {
                    if (media.isPlaying) pause(it) else play(it)
                }
                Spacer(Modifier.width(30.dp))
                IslandButton("Próxima", 30.dp, actions::next) { skipNext(it) }
            }
            IslandButton("Tocar em", 24.dp, actions::output, Modifier.align(Alignment.CenterEnd)) { output(it) }
        }
    }
}

@Composable
private fun Progress(media: MediaState) {
    val elapsed = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(media) {
        while (true) {
            elapsed.longValue = SystemClock.elapsedRealtime()
            delay(500)
        }
    }
    val position = media.positionAt(elapsed.longValue)
    val part = if (media.duration > 0) (position.toFloat() / media.duration).coerceIn(0f, 1f) else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        Line(time(position), style(11.dp.textSize(), Secondary, FontWeight.Normal), Modifier.width(38.dp))
        Canvas(Modifier.weight(1f).height(5.dp)) {
            val r = CornerRadius(size.height / 2f)
            drawRoundRect(Faint, cornerRadius = r)
            if (part > 0f) drawRoundRect(Color.White, size = Size(size.width * part, size.height), cornerRadius = r)
        }
        Spacer(Modifier.width(8.dp))
        Line(
            if (media.duration > 0) "-" + time(media.duration - position) else "",
            style(11.dp.textSize(), Secondary, FontWeight.Normal),
            Modifier.width(38.dp),
        )
    }
}

private fun time(ms: Long): String {
    val s = (ms.coerceAtLeast(0) / 1000)
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
private fun ExpandedNote(note: LiveNote, actions: IslandActions) {
    Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 20.dp, top = 32.dp, bottom = 14.dp)) {
        Row(Modifier.height(50.dp), verticalAlignment = Alignment.CenterVertically) {
            NoteIcon(note, 46.dp, round = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Line(noteTitle(note), style(16.dp.textSize()))
                val text = noteText(note)
                if (text.isNotEmpty()) Line(text, style(13.5.dp.textSize(), Secondary, FontWeight.Normal))
            }
            val clock = note.clock
            if (clock != null) {
                Spacer(Modifier.width(10.dp))
                Line(clockText(note, clock), style(26.dp.textSize(), clockColor(note.kind), FontWeight.Normal))
            }
        }
        if (note.actions.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().height(42.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (a in note.actions) {
                    ActionPill(a, Modifier.weight(1f)) { actions.action(note, a) }
                }
            }
        }
    }
}

@Composable
private fun ActionPill(action: LiveAction, modifier: Modifier, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(0.6f, 900f), label = "pill")
    val color = when (action.tone) {
        ActionTone.Decline -> Red
        ActionTone.Accept -> Green
        ActionTone.Plain -> Faint
    }
    Box(
        modifier
            .fillMaxHeight()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(50))
            .background(color)
            .clickable(press, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Line(action.title, style(14.dp.textSize()), Modifier.padding(horizontal = 10.dp))
    }
}

/** A round button with a glyph, that shrinks a little under the finger. */
@Composable
private fun IslandButton(
    label: String,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    draw: DrawScope.(Color) -> Unit,
) {
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.86f else 1f, spring(0.6f, 900f), label = "button")
    Box(
        modifier
            .size(46.dp)
            .clickable(press, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(size).graphicsLayer { scaleX = scale; scaleY = scale }) { draw(Color.White) }
    }
}

/** The cover of the song, or a note on the theme colour without one. */
@Composable
private fun Art(art: ImageBitmap?, size: Dp, corner: Dp) {
    val theme = LocalTheme.current
    val shape = RoundedCornerShape(corner)
    if (art != null) {
        Image(art, null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
    } else {
        Box(
            Modifier.size(size).clip(shape).background(Brush.linearGradient(theme.albumPlaceholder)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(size * 0.55f)) { note(Color.White.copy(alpha = 0.85f)) }
        }
    }
}

/** The picture of a note (a photo, the next turn) or its kind, as a glyph. */
@Composable
private fun NoteIcon(note: LiveNote, size: Dp, round: Boolean) {
    val picture = note.picture
    val kindColor = when (note.kind) {
        LiveKind.Ringing, LiveKind.Call -> Green
        LiveKind.Timer -> Orange
        else -> Color.White
    }
    when {
        picture != null && (round || note.kind == LiveKind.Navigation) -> Image(
            picture, null,
            Modifier.size(size).clip(if (note.kind == LiveKind.Navigation) RoundedCornerShape(size * 0.22f) else CircleShape),
            contentScale = ContentScale.Crop,
        )
        note.kind == LiveKind.Ringing || note.kind == LiveKind.Call -> Disc(size, round, kindColor) { handset(it) }
        note.kind == LiveKind.Timer -> Disc(size, round, kindColor) { timer(it) }
        note.icon != null -> Box(
            Modifier.size(size).then(if (round) Modifier.clip(CircleShape).background(Faint) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                note.icon, null, Modifier.size(if (round) size * 0.56f else size * 0.9f),
                colorFilter = ColorFilter.tint(Color.White),
            )
        }
        note.kind == LiveKind.Navigation -> Disc(size, round, kindColor) { location(it) }
        else -> Disc(size, round, kindColor) { timer(it) }
    }
}

/** A glyph, on a disc of its colour when [round]. */
@Composable
private fun Disc(size: Dp, round: Boolean, color: Color, draw: DrawScope.(Color) -> Unit) {
    if (round) {
        Box(Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Glyph(Modifier.size(size * 0.56f)) { draw(color) }
        }
    } else {
        Glyph(Modifier.size(size)) { draw(color) }
    }
}

/**
 * The bars of the iPhone's music island: five little bars that dance while the song
 * plays, in the colour of the cover, and lie down when it stops.
 */
@Composable
private fun Bars(color: Color, playing: Boolean, modifier: Modifier) {
    val energy by animateFloatAsState(if (playing) 1f else 0f, tween(450), label = "bars")
    var time by remember { mutableLongStateOf(0L) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        while (true) {
            time = SystemClock.uptimeMillis()
            delay(BARS_FRAME_MS)
        }
    }
    Canvas(modifier) {
        val n = 5
        val gap = size.width * 0.13f
        val bar = (size.width - gap * (n - 1)) / n
        val t = time / 1000f
        for (i in 0 until n) {
            // two waves at odd speeds for each bar: it looks random but stays smooth
            val a = sin(t * SPEEDS[i] + i * 1.7f)
            val b = sin(t * SPEEDS[(i + 2) % n] * 0.63f + i * 0.9f)
            val wave = (0.5f + 0.32f * a + 0.18f * b).coerceIn(0f, 1f)
            val level = 0.22f + 0.78f * energy * wave
            val h = max(bar, size.height * level)
            drawRoundRect(
                color,
                Offset(i * (bar + gap), (size.height - h) / 2f),
                Size(bar, h),
                CornerRadius(bar / 2f),
            )
        }
    }
}

private val SPEEDS = floatArrayOf(9.1f, 12.7f, 7.3f, 11.2f, 8.4f)

@Composable
private fun rememberNow(stepMs: Long): androidx.compose.runtime.State<Long> {
    val clock = LocalIslandClock.current
    val now = remember(clock) { mutableLongStateOf(clock()) }
    LaunchedEffect(clock, stepMs) {
        while (true) {
            val t = clock()
            now.longValue = t
            // the next change of the shown time
            delay(stepMs - t % stepMs + 5)
        }
    }
    return now
}

/** The colour of the cover for the bars: its liveliest colour, made light. */
@Composable
private fun rememberAccent(art: ImageBitmap?): Color {
    val theme = LocalTheme.current
    return remember(art, theme) { art?.let(::accentOf) ?: theme.violetLight }
}

internal fun accentOf(art: ImageBitmap): Color? = runCatching {
    var bitmap = art.asAndroidBitmap()
    if (bitmap.config == Bitmap.Config.HARDWARE) {
        bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false)
    }
    val small = Bitmap.createScaledBitmap(bitmap, 12, 12, true)
    val hsv = FloatArray(3)
    var best = 0f
    var chosen = 0
    for (x in 0 until 12) for (y in 0 until 12) {
        val c = small.getPixel(x, y)
        android.graphics.Color.colorToHSV(c, hsv)
        val score = hsv[1] * hsv[2] * (0.4f + hsv[2])
        if (score > best) {
            best = score
            chosen = c
        }
    }
    // a grey cover: the theme's colour
    if (best < 0.06f) return null
    android.graphics.Color.colorToHSV(chosen, hsv)
    hsv[1] = hsv[1].coerceIn(0.35f, 0.7f)
    hsv[2] = hsv[2].coerceAtLeast(0.9f)
    Color(android.graphics.Color.HSVToColor(hsv))
}.getOrNull()
