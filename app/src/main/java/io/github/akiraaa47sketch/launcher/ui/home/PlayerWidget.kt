package io.github.akiraaa47sketch.launcher.ui.home

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.akiraaa47sketch.launcher.data.CoverColors
import io.github.akiraaa47sketch.launcher.data.CoverPalette
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.glass.cornerRadius
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.output
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.playPause
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.shuffle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipNext
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipPrevious
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.util.Blur
import java.util.Collections
import java.util.Locale
import java.util.WeakHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** What the player is painted with: the colours of a cover, and the cover blurred. */
@Immutable
internal class CoverLook(val colors: CoverColors, val backdrop: ImageBitmap?)

/** The looks of the covers seen, kept while their covers are. */
internal object CoverLooks {
    /** Worked out on the spot instead of in the background (for the tests). */
    var synchronous = false

    private val known = Collections.synchronizedMap(WeakHashMap<ImageBitmap, CoverLook>())

    fun get(art: ImageBitmap): CoverLook? = known[art]

    fun make(art: ImageBitmap): CoverLook? {
        known[art]?.let { return it }
        val look = runCatching {
            var bitmap = art.asAndroidBitmap()
            if (bitmap.config == Bitmap.Config.HARDWARE) bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false)
            val colors = CoverPalette.of(bitmap) ?: return null
            val backdrop = runCatching { Blur.blurred(bitmap, targetWidth = 48, radius = 3).asImageBitmap() }.getOrNull()
            CoverLook(colors, backdrop)
        }.getOrNull() ?: return null
        known[art] = look
        return look
    }
}

/**
 * The look of [art], worked out in the background. A new cover keeps the look of the
 * one before until its own is ready (no flash of the default colours in between).
 */
@Composable
internal fun rememberCoverLook(art: ImageBitmap?): CoverLook? {
    var look by remember { mutableStateOf(art?.let(CoverLooks::get) ?: art?.takeIf { CoverLooks.synchronous }?.let(CoverLooks::make)) }
    LaunchedEffect(art) {
        look = when {
            art == null -> null
            CoverLooks.synchronous -> CoverLooks.make(art)
            else -> CoverLooks.get(art) ?: withContext(Dispatchers.Default) { CoverLooks.make(art) }
        }
    }
    return look
}

/** The colours of a cover, gliding from one song's to the next's (read them while drawing). */
@Stable
internal class CoverPaint(
    val deep: State<Color>,
    val deep2: State<Color>,
    val accent: State<Color>,
    val onAccent: State<Color>,
)

@Composable
internal fun rememberCoverPaint(look: CoverLook?): CoverPaint {
    val theme = LocalTheme.current
    val fallback = remember(theme) {
        CoverColors(
            deep = theme(Color(0xFF2A1B4D)).toArgb(),
            deep2 = theme(Color(0xFF130A26)).toArgb(),
            accent = theme.violetLight.toArgb(),
            onAccent = theme.playIcon.toArgb(),
        )
    }
    val colors = look?.colors ?: fallback
    // read while drawing: the colours changing redraws the card, it doesn't recompose it
    val deep = animateColorAsState(Color(colors.deep), tween(700, easing = FastOutSlowInEasing), label = "deep")
    val deep2 = animateColorAsState(Color(colors.deep2), tween(700, easing = FastOutSlowInEasing), label = "deep2")
    val accent = animateColorAsState(Color(colors.accent), tween(700, easing = FastOutSlowInEasing), label = "accent")
    val onAccent = animateColorAsState(Color(colors.onAccent), tween(700, easing = FastOutSlowInEasing), label = "onAccent")
    return remember { CoverPaint(deep, deep2, accent, onAccent) }
}

/**
 * The card of the players: the colours of the cover, the cover itself blurred across
 * it, darker towards the bottom, with a thin rim coloured by the cover.
 */
@Composable
internal fun BoxScope.CoverBackdrop(look: CoverLook?, paint: CoverPaint, corner: Dp, bottomShade: Float = 0.78f) {
    val deep = paint.deep
    val deep2 = paint.deep2
    val accent = paint.accent
    Box(
        Modifier
            .matchParentSize()
            .clip(RoundedCornerShape(corner))
            .drawBehind {
                drawRect(
                    Brush.linearGradient(
                        listOf(deep.value.copy(alpha = 0.9f), deep2.value.copy(alpha = 0.95f)),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
            },
    ) {
        CoverSwap(look?.backdrop, alpha = 0.36f) {}
    }
    Box(
        Modifier
            .matchParentSize()
            .drawBehind {
                val r = corner.toPx()
                drawRoundRect(
                    Brush.verticalGradient(
                        0f to deep.value.copy(alpha = 0.3f),
                        0.55f to deep2.value.copy(alpha = 0.45f),
                        1f to deep2.value.copy(alpha = bottomShade),
                    ),
                    cornerRadius = CornerRadius(r),
                )
                // a thin rim, lit from the top left and coloured by the cover at the bottom
                val w = 1.dp.toPx()
                drawRoundRect(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.06f), accent.value.copy(alpha = 0.32f)),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                    topLeft = Offset(w / 2, w / 2),
                    size = Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(r - w / 2),
                    style = Stroke(w),
                )
            },
    )
}

/** A seek asked for: the bar shows it until the player tells where it is. */
@Immutable
private data class Seek(val ms: Long, val at: Long)

/** How long the bar waits for the player to answer a seek. */
private const val SEEK_WAIT_MS = 2_000L

/** "1:05", "12:40" or "1:02:03". */
internal fun playTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L)
    val h = total / 3600
    val min = (total / 60) % 60
    val s = total % 60
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, min, s) else String.format(Locale.ROOT, "%d:%02d", min, s)
}

/**
 * The big music player: painted in the colours of the cover of what is playing (they
 * change, gently, with each song), with the cover, the song, a bar to jump through
 * the song and the controls.
 */
@Composable
fun PlayerWidget(
    media: MediaState,
    sourceLabel: String?,
    liveProgress: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onShuffle: () -> Unit,
    onOutput: () -> Unit,
    onOpen: () -> Unit,
    onGrantAccess: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val shownTrack = rememberShownTrack(media, sourceLabel)
    val coverColors = shows(WidgetKind.Player, "cover")
    val card = LocalWidgetLook.current.card
    val look = rememberCoverLook(shownTrack.art?.takeIf { coverColors })
    val paint = rememberCoverPaint(look)
    val deep = paint.deep
    val deep2 = paint.deep2
    val accent = paint.accent
    val onAccent = paint.onAccent

    val playButton = rememberShownPlaying(media.isPlaying)
    val playing = playButton.playing
    // the last skip button pressed and when (-1 previous, +1 next)
    val skip = remember { longArrayOf(0L, 0L) }
    val scope = rememberCoroutineScope()
    val nextNudge = remember { Animatable(0f) }
    val previousNudge = remember { Animatable(0f) }
    fun skipped(direction: Long, nudge: Animatable<Float, AnimationVector1D>) {
        skip[0] = direction
        skip[1] = SystemClock.uptimeMillis()
        scope.launch {
            nudge.snapTo(0f)
            nudge.animateTo(1f, tween(90))
            nudge.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 500f))
        }
    }
    // the cover gets a little smaller while the song is paused
    val artScale = animateFloatAsState(
        if (media.active && !playing) 0.92f else 1f,
        spring(dampingRatio = 0.68f, stiffness = 230f),
        label = "art",
    )

    val design = m.s(28f)
    val corner = cornerRadius(design)
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true) { if (!media.hasAccess) onGrantAccess() else onOpen() },
        shape = GlassShape(design),
        style = GlassStyle.Card,
        bloom = false,
    ) {
        val cardShape = RoundedCornerShape(corner)
        if (coverColors && card) CoverBackdrop(look, paint, corner)

        BoxWithConstraints(Modifier.matchParentSize()) {
            val side = m.x(18f)
            val coverTop = m.y(16f)
            // a taller card gets a bigger cover
            val cover = min(m.y(84f), m.s(84f) * 1.45f)
            val textStart = side + cover + m.s(16f)
            val shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 1.5f), 6f)

            // cover, title and artist: they slide away when the song changes
            AnimatedContent(
                targetState = shownTrack,
                contentKey = { it.id },
                modifier = Modifier
                    .matchParentSize()
                    .clip(cardShape),
                transitionSpec = {
                    val recent = SystemClock.uptimeMillis() - skip[1] < SKIP_WINDOW_MS
                    trackChange(if (recent) skip[0].toInt() else 0)
                },
                label = "track",
            ) { t ->
                Box(Modifier.fillMaxSize()) {
                    val artAlpha by animateFloatAsState(if (t.faded) 0.75f else 1f, label = "artAlpha")
                    val coverRadius = m.s(14f)
                    Box(
                        Modifier
                            .offset(x = side, y = coverTop)
                            .size(cover)
                            .graphicsLayer {
                                scaleX = artScale.value
                                scaleY = artScale.value
                                shadowElevation = 14.dp.toPx() * artScale.value
                                shape = RoundedCornerShape(coverRadius)
                                clip = true
                                spotShadowColor = accent.value
                                ambientShadowColor = Color.Black
                            }
                            .background(Brush.linearGradient(theme.albumPlaceholder)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CoverSwap(t.art, artAlpha) {
                            Glyph(Modifier.size(cover * 0.42f)) { note(theme.lavender.copy(alpha = 0.75f)) }
                        }
                    }
                    TextAt(
                        t.title,
                        wText(m.s(17f).textSize(), Color.White, FontWeight.Bold, shadow),
                        textStart, coverTop + cover * 0.36f, end = side,
                    )
                    TextAt(
                        t.subtitle,
                        wText(m.s(13.5f).textSize(), Color.White.copy(alpha = 0.74f), shadow = shadow),
                        textStart, coverTop + cover * 0.6f, end = side,
                    )
                }
            }
            // the app that plays
            if (shows(WidgetKind.Player, "source")) Crossfade(
                media.packageName?.takeIf { media.hasAccess },
                Modifier
                    .padding(start = textStart, end = side)
                    .offset(y = coverTop + cover * 0.86f - m.s(8f)),
                label = "source",
            ) { pkg ->
                if (pkg != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PackageIconImage(pkg, m.s(16f), Modifier.clip(CircleShape))
                        if (sourceLabel != null) {
                            Spacer(Modifier.width(m.s(6f)))
                            BasicText(
                                sourceLabel,
                                style = wText(m.s(11.5f).textSize(), Color.White.copy(alpha = 0.6f), FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            ProgressBar(
                media = media,
                liveProgress = liveProgress,
                accent = accent,
                onSeek = onSeek,
                centerY = m.y(120f),
                side = side,
                timesBaseline = m.y(139f),
            )

            // controls
            val controlsY = m.y(172f)
            val center = maxWidth / 2
            val gap = m.x(66f)
            val dim = if (media.active || media.remembered || !media.hasAccess) 1f else 0.85f
            val iconColor = Color.White.copy(alpha = 0.92f * dim)
            if (shows(WidgetKind.Player, "shuffle")) {
                ControlButton(center - gap * 2, controlsY, m.s(17f), "Aleatório", onShuffle) {
                    shuffle(if (media.shuffle) accent.value else iconColor)
                }
            }
            ControlButton(
                center - gap, controlsY, m.s(20f), "Anterior",
                onClick = {
                    skipped(-1, previousNudge)
                    onPrevious()
                },
            ) { translate(left = -previousNudge.value * 4.dp.toPx()) { skipPrevious(iconColor) } }
            val playSize = m.s(50f)
            Box(
                Modifier
                    .offset(x = center - playSize / 2, y = controlsY - playSize / 2)
                    .size(playSize)
                    .semantics { contentDescription = if (playing) "Pausar" else "Tocar" }
                    .pressable(pressedScale = 0.86f, bounce = true) {
                        playButton.tapped()
                        onPlayPause()
                    }
                    .drawBehind {
                        drawCircle(accent.value)
                        // a little light on the top of the button
                        drawCircle(
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), endY = size.height * 0.7f),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                // play and pause turn into each other
                val morph = animateFloatAsState(
                    if (playing) 1f else 0f,
                    spring(dampingRatio = 0.74f, stiffness = 420f),
                    label = "playPause",
                )
                Glyph(Modifier.size(playSize * 0.48f)) { playPause(onAccent.value, morph.value) }
            }
            ControlButton(
                center + gap, controlsY, m.s(20f), "Próxima",
                onClick = {
                    skipped(1, nextNudge)
                    onNext()
                },
            ) { translate(left = nextNudge.value * 4.dp.toPx()) { skipNext(iconColor) } }
            if (shows(WidgetKind.Player, "output")) {
                ControlButton(center + gap * 2, controlsY, m.s(18f), "Saída de áudio", onOutput) { output(iconColor) }
            }
        }
    }
}

/**
 * The bar of the song, with the time played and the time left under it. It moves
 * while drawing (the rest of the card isn't redrawn); a finger slid along it, or a
 * tap on it, jumps through the song.
 */
@Composable
internal fun BoxScope.ProgressBar(
    media: MediaState,
    liveProgress: Boolean,
    accent: State<Color>,
    onSeek: (Long) -> Unit,
    centerY: Dp,
    side: Dp,
    timesBaseline: Dp,
) {
    val m = LocalMetrics.current
    val current by rememberUpdatedState(media)
    val live by rememberUpdatedState(liveProgress)
    val seekTo by rememberUpdatedState(onSeek)
    val canSeek = media.active && media.hasAccess && media.duration > 0
    val seekable by rememberUpdatedState(canSeek)
    // where the finger is on the bar while it slides (0..1), and the last seek asked for
    var scrub by remember { mutableStateOf<Float?>(null) }
    var seek by remember { mutableStateOf<Seek?>(null) }
    val grab = animateFloatAsState(if (scrub != null) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 600f), label = "grab")

    fun positionAt(now: Long): Long {
        val s = current
        val asked = seek
        if (asked != null && s.updatedAt < asked.at && now - asked.at < SEEK_WAIT_MS) {
            val moved = if (s.isPlaying && live) ((now - asked.at) * s.speed).toLong() else 0L
            return (asked.ms + moved).coerceIn(0L, s.duration.coerceAtLeast(0L))
        }
        return if (live) s.positionAt(now) else s.position
    }

    fun fractionAt(now: Long): Float {
        val s = current
        if (s.duration <= 0) return 0f
        scrub?.let { return it }
        return (positionAt(now).toFloat() / s.duration).coerceIn(0f, 1f)
    }

    val tick = remember { mutableLongStateOf(0L) }
    val barWidth = remember { floatArrayOf(0f) }
    val drawn = remember { floatArrayOf(-1f) }
    val lag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    if (liveProgress) {
        LaunchedEffect(media.isPlaying, media.duration, media.speed) {
            if (!media.isPlaying || media.duration <= 0) return@LaunchedEffect
            while (true) {
                val pixels = barWidth[0].coerceAtLeast(1f) * 2f
                delay((media.duration / (pixels * media.speed)).toLong().coerceIn(16L, 500L))
                tick.longValue++
            }
        }
    }
    // a jump (another song, a jump in the song) slides the bar to its new place
    LaunchedEffect(media.position, media.updatedAt, media.duration, media.isPlaying, liveProgress) {
        val from = drawn[0]
        if (from < 0f || scrub != null) return@LaunchedEffect
        val gap = from - fractionAt(SystemClock.elapsedRealtime())
        if (abs(gap) < 0.002f) {
            lag.snapTo(0f)
            return@LaunchedEffect
        }
        lag.snapTo(gap)
        lag.animateTo(0f, tween(if (abs(gap) > 0.05f) 520 else 260, easing = FastOutSlowInEasing))
    }

    val touch = m.s(30f)
    Canvas(
        Modifier
            .offset(y = centerY - touch / 2)
            .padding(horizontal = side)
            .fillMaxWidth()
            .height(touch)
            .semantics {
                contentDescription = "Posição na música"
                if (canSeek) {
                    progressBarRangeInfo = ProgressBarRangeInfo(media.progress, 0f..1f)
                    setProgress { target ->
                        seekTo((target.coerceIn(0f, 1f) * current.duration).toLong())
                        true
                    }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (!seekable) return@awaitEachGesture
                    val slop = viewConfiguration.touchSlop
                    fun at(x: Float) = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    var sliding = false
                    var moved = Offset.Zero
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUp()) {
                            // a tap (or the end of a slide) jumps there
                            if (!change.isConsumed) {
                                change.consume()
                                val target = at(change.position.x)
                                val ms = (target * current.duration).toLong()
                                scope.launch { lag.snapTo(0f) }
                                seek = Seek(ms, SystemClock.elapsedRealtime())
                                scrub = null
                                seekTo(ms)
                            }
                            break
                        }
                        if (change.isConsumed) break
                        moved += change.positionChange()
                        if (!sliding) {
                            // up or down is the home screen's (the drawer), not the bar's
                            if (abs(moved.y) > slop && abs(moved.y) > abs(moved.x)) break
                            if (abs(moved.x) > slop) sliding = true
                        }
                        if (sliding) {
                            change.consume()
                            scrub = at(change.position.x)
                        }
                    }
                    scrub = null
                }
            },
    ) {
        tick.longValue
        barWidth[0] = size.width
        val shown = scrub ?: (fractionAt(SystemClock.elapsedRealtime()) + lag.value).coerceIn(0f, 1f)
        drawn[0] = shown
        val g = grab.value
        val h = (4f + 2.5f * g) * density
        val y = size.height / 2
        drawLine(Color.White.copy(alpha = 0.2f), Offset(h / 2, y), Offset(size.width - h / 2, y), h, StrokeCap.Round)
        val end = (size.width - h) * shown + h / 2
        if (shown > 0f) drawLine(accent.value, Offset(h / 2, y), Offset(end, y), h, StrokeCap.Round)
        if (current.duration > 0) {
            val r = (4.5f + 3.5f * g) * density
            drawCircle(Color.Black.copy(alpha = 0.18f), r + 1.5f * density, Offset(end, y + 0.75f * density))
            drawCircle(Color.White, r, Offset(end, y))
        }
    }
    if (media.duration > 0) {
        Times(
            duration = media.duration,
            position = ::positionAt,
            scrubMs = scrub?.let { (it * media.duration).toLong() },
            ticking = liveProgress && media.isPlaying,
            speed = media.speed,
            keys = arrayOf(media.position, media.updatedAt, seek),
            side = side,
            baseline = timesBaseline,
        )
    }
}

/** The time played and the time left, changing once a second while the song plays. */
@Composable
private fun BoxScope.Times(
    duration: Long,
    position: (Long) -> Long,
    scrubMs: Long?,
    ticking: Boolean,
    speed: Float,
    keys: Array<Any?>,
    side: Dp,
    baseline: Dp,
) {
    val m = LocalMetrics.current
    val second = remember { mutableLongStateOf(0L) }
    if (ticking) {
        LaunchedEffect(*keys, speed) {
            while (true) {
                val p = position(SystemClock.elapsedRealtime())
                delay(((1000L - p % 1000L) / speed.coerceAtLeast(0.1f)).toLong().coerceIn(40L, 1000L))
                second.longValue++
            }
        }
    }
    second.longValue
    val at = scrubMs ?: position(SystemClock.elapsedRealtime())
    val style = wText(m.s(11f).textSize(), Color.White.copy(alpha = 0.66f), FontWeight.Medium)
    TextAt(playTime(at), style, side, baseline)
    TextAt(
        "−" + playTime(duration - at),
        style.copy(textAlign = TextAlign.End),
        0.dp, baseline, end = side,
        align = Alignment.TopEnd,
    )
}
