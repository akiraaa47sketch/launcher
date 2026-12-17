package io.github.akiraaa47sketch.launcher.ui.home

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.LyricLine
import io.github.akiraaa47sketch.launcher.data.Lyrics
import io.github.akiraaa47sketch.launcher.data.LyricsQuery
import io.github.akiraaa47sketch.launcher.data.LyricsState
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.glass.cornerRadius
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.playPause
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** A pause in the singing longer than this before the first line shows the dots. */
private const val LEAD_PAUSE_MS = 4_000L

/**
 * The song playing with its lyrics, in the colours of its cover. With the time of
 * each line the lyrics follow the song: the line sung lights up from left to right,
 * the ones sung fade, a pause shows three dots filling up; a tap on a line jumps the
 * song there. Lyrics without times scroll along with the song.
 */
@Composable
fun LyricsWidget(
    media: MediaState,
    lyrics: LyricsState,
    sourceLabel: String?,
    liveProgress: Boolean,
    onPlayPause: () -> Unit,
    onOpen: () -> Unit,
    onGrantAccess: () -> Unit,
    onEnable: () -> Unit,
    onRetry: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val track = rememberShownTrack(media, sourceLabel)
    val coverColors = shows(WidgetKind.Lyrics, "cover")
    val card = LocalWidgetLook.current.card
    val look = rememberCoverLook(track.art?.takeIf { coverColors })
    val paint = rememberCoverPaint(look)
    val design = m.s(28f)
    val corner = cornerRadius(design)
    val tap = when {
        !media.hasAccess -> onGrantAccess
        lyrics is LyricsState.Off -> onEnable
        lyrics is LyricsState.Failed -> onRetry
        else -> onOpen
    }
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true, onClick = tap),
        shape = GlassShape(design),
        style = GlassStyle.Card,
        bloom = false,
    ) {
        if (coverColors && card) CoverBackdrop(look, paint, corner, bottomShade = 0.6f)
        val side = m.s(18f)
        val cover = m.s(46f)
        val top = m.s(16f)
        // the song: a small cover, the name and the artist, play and pause
        AnimatedContent(
            targetState = track,
            contentKey = { it.id },
            transitionSpec = { trackChange(0) },
            label = "lyricsTrack",
        ) { t ->
            Box(Modifier.fillMaxWidth().height(top * 2 + cover)) {
                Box(
                    Modifier
                        .offset(x = side, y = top)
                        .size(cover)
                        .graphicsLayer {
                            shape = RoundedCornerShape(m.s(10f))
                            clip = true
                            shadowElevation = 8.dp.toPx()
                        }
                        .background(Brush.linearGradient(theme.albumPlaceholder)),
                    contentAlignment = Alignment.Center,
                ) {
                    CoverSwap(t.art, if (t.faded) 0.75f else 1f) {
                        Glyph(Modifier.size(cover * 0.45f)) { note(theme.lavender.copy(alpha = 0.75f)) }
                    }
                }
                val shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(0f, 1f), 5f)
                val textStart = side + cover + m.s(12f)
                TextAt(
                    t.title, wText(m.s(15f).textSize(), Color.White, FontWeight.Bold, shadow),
                    textStart, top + cover * 0.42f, end = side + m.s(46f),
                )
                TextAt(
                    t.subtitle, wText(m.s(12.5f).textSize(), Color.White.copy(alpha = 0.7f), shadow = shadow),
                    textStart, top + cover * 0.82f, end = side + m.s(46f),
                )
            }
        }
        if (media.hasAccess && (media.active || media.remembered)) {
            val playing = rememberShownPlaying(media.isPlaying)
            val playSize = m.s(36f)
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = top + (cover - playSize) / 2, end = side)
                    .size(playSize)
                    .semantics { contentDescription = if (playing.playing) "Pausar" else "Tocar" }
                    .pressable(pressedScale = 0.86f, bounce = true) {
                        playing.tapped()
                        onPlayPause()
                    }
                    .drawBehind {
                        drawCircle(paint.accent.value)
                        drawCircle(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), endY = size.height * 0.7f))
                    },
                contentAlignment = Alignment.Center,
            ) {
                val morph = animateFloatAsState(if (playing.playing) 1f else 0f, spring(0.74f, 420f), label = "playPause")
                Glyph(Modifier.size(playSize * 0.48f)) { playPause(paint.onAccent.value, morph.value) }
            }
        }

        val area = Modifier
            .fillMaxSize()
            .padding(top = top * 2 + cover - m.s(4f), bottom = m.s(8f))
        // what was found for the song before, while this one's is looked up
        val playingKey = LyricsQuery.of(media)?.key
        val stale = when (lyrics) {
            is LyricsState.Found -> lyrics.query.key != playingKey
            is LyricsState.NotFound -> lyrics.query.key != playingKey
            is LyricsState.Failed -> lyrics.query.key != playingKey
            else -> false
        }
        val shown: Any = when {
            !media.hasAccess -> "access"
            lyrics is LyricsState.Off -> "off"
            !media.active && !media.remembered -> "idle"
            stale -> "loading"
            lyrics is LyricsState.Found -> lyrics.lyrics
            lyrics is LyricsState.Loading -> "loading"
            lyrics is LyricsState.NotFound -> "none"
            lyrics is LyricsState.Failed -> "failed"
            else -> "idle"
        }
        AnimatedContent(
            targetState = shown,
            modifier = area,
            transitionSpec = {
                (fadeIn(tween(380, delayMillis = 120)) + scaleIn(tween(420, delayMillis = 120), initialScale = 0.96f)) togetherWith
                    fadeOut(tween(200))
            },
            label = "lyrics",
        ) { what ->
            when (what) {
                is Lyrics -> when {
                    what.instrumental -> Message("Instrumental", "Só a música, sem letra", dots = true)
                    what.synced -> SyncedLyrics(what, media, liveProgress, paint.accent.value, onSeek, Modifier.fillMaxSize())
                    else -> PlainLyrics(what, media, liveProgress, Modifier.fillMaxSize())
                }
                "access" -> Message("Letras das músicas", "Toque para permitir o acesso às notificações")
                "off" -> Message(
                    "Ver a letra do que toca",
                    "Toque para buscar as letras no LRCLIB (lrclib.net): o nome da música e do artista são enviados ao site",
                )
                "loading" -> LoadingLines(Modifier.fillMaxSize())
                "none" -> Message("Letra não encontrada", "O LRCLIB ainda não tem esta música")
                "failed" -> Message("Sem conexão", "Toque para tentar de novo")
                else -> Message("Nada tocando", "Toque uma música para ver a letra aqui")
            }
        }
    }
}

/** A title and a line under it, in the middle of the lyrics' place. */
@Composable
private fun Message(title: String, text: String, dots: Boolean = false) {
    val m = LocalMetrics.current
    Column(
        Modifier.fillMaxSize().padding(horizontal = m.s(24f)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (dots) {
            PauseDots(progress = { 0.5f }, active = true, color = Color.White, modifier = Modifier.size(m.s(54f), m.s(18f)))
            Spacer(Modifier.height(m.s(8f)))
        }
        BasicText(title, style = wText(m.s(19f).textSize(), Color.White, FontWeight.Bold).copy(textAlign = TextAlign.Center))
        Spacer(Modifier.height(m.s(4f)))
        BasicText(
            text,
            style = wText(m.s(12.5f).textSize(), Color.White.copy(alpha = 0.66f)).copy(textAlign = TextAlign.Center),
            maxLines = 3,
        )
    }
}

/** Grey bars breathing while the lyrics are looked up. */
@Composable
private fun LoadingLines(modifier: Modifier) {
    val m = LocalMetrics.current
    val time = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { time.longValue = it - start }
    }
    Canvas(modifier.padding(horizontal = m.s(22f), vertical = m.s(10f))) {
        val h = m.s(16f).toPx()
        val gap = m.s(14f).toPx()
        val widths = floatArrayOf(0.82f, 0.64f, 0.74f, 0.5f)
        for (i in widths.indices) {
            val y = i * (h + gap)
            if (y + h > size.height) break
            val wave = 0.5f + 0.5f * sin((time.longValue / 1000f * 2f * PI.toFloat()) * 0.8f - i * 0.7f)
            drawRoundRect(
                Color.White.copy(alpha = 0.12f + 0.12f * wave),
                Offset(0f, y), Size(size.width * widths[i], h), CornerRadius(h / 2),
            )
        }
    }
}

/** Where the song is now: moving with the song when [live], else where the player last said. */
private fun MediaState.now(live: Boolean): Long = if (live) positionAt(SystemClock.elapsedRealtime()) else position

/** The lines with their times: the one sung is kept near the top, lit as it is sung. */
@Composable
private fun SyncedLyrics(
    lyrics: Lyrics,
    media: MediaState,
    live: Boolean,
    accent: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier,
) {
    val m = LocalMetrics.current
    // a long wait before the singing starts shows the dots too
    val lines = remember(lyrics) {
        val first = lyrics.lines.firstOrNull()
        if (first != null && first.text.isNotEmpty() && first.at > LEAD_PAUSE_MS) listOf(LyricLine(0L, "")) + lyrics.lines else lyrics.lines
    }
    val shownLyrics = remember(lines) { Lyrics(lines, synced = true) }
    val current = rememberUpdatedState(media)
    var index by remember { mutableIntStateOf(shownLyrics.lineAt(media.now(live))) }
    // the line changes when the song gets to the next one (no need to look before)
    LaunchedEffect(shownLyrics, media.position, media.updatedAt, media.isPlaying, media.speed, live) {
        while (true) {
            val position = media.now(live)
            index = shownLyrics.lineAt(position)
            if (!live || !media.isPlaying) break
            val next = lines.getOrNull(index + 1)?.at ?: break
            delay(((next - position) / media.speed.coerceAtLeast(0.1f)).toLong().coerceAtLeast(0L) + 8L)
        }
    }
    // the light running along the line sung, and the dots of a pause, move every frame
    val frame = remember { mutableLongStateOf(0L) }
    if (live && media.isPlaying) {
        LaunchedEffect(index) {
            val line = lines.getOrNull(index) ?: return@LaunchedEffect
            while (true) {
                withInfiniteAnimationFrameMillis { frame.longValue = it }
                if (progressOf(lines, index, current.value.now(true)) >= 1f && line.text.isNotEmpty()) break
            }
        }
    }
    val progress = { i: Int ->
        frame.longValue
        progressOf(lines, i, current.value.now(live))
    }

    val density = LocalDensity.current
    val tops = remember(lines) { IntArray(lines.size) }
    val scroll = remember(lines) { Animatable(Float.NaN) }
    var areaHeight by remember { mutableIntStateOf(0) }
    // the lines were measured (their places are known)
    var measured by remember(lines) { mutableStateOf(false) }
    LaunchedEffect(index, areaHeight, measured) {
        if (areaHeight == 0 || !measured) return@LaunchedEffect
        val anchor = areaHeight * 0.22f
        val target = (tops.getOrElse(index.coerceAtLeast(0)) { 0 } - anchor).coerceAtLeast(0f)
        if (scroll.value.isNaN()) scroll.snapTo(target) else scroll.animateTo(target, spring(dampingRatio = 0.86f, stiffness = 110f))
    }

    val lineStyle = wText(m.s(21f).textSize(), Color.White, FontWeight.ExtraBold)
    val gap = with(density) { m.s(12f).roundToPx() }
    Box(
        modifier
            .clipToBounds()
            .fadeEdges()
            .padding(horizontal = m.s(20f)),
    ) {
        Layout(
            content = {
                lines.forEachIndexed { i, line ->
                    val state = when {
                        i == index -> 0
                        i < index -> -1
                        else -> 1
                    }
                    val alpha by animateFloatAsState(
                        when (state) {
                            0 -> 1f
                            -1 -> 0.3f
                            else -> 0.5f
                        },
                        tween(450),
                        label = "lineAlpha",
                    )
                    val scale by animateFloatAsState(if (state == 0) 1f else 0.94f, spring(0.7f, 260f), label = "lineScale")
                    val lineModifier = Modifier
                        .graphicsLayer {
                            this.alpha = alpha
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .pressable(pressedScale = 0.97f) { onSeek(line.at) }
                    if (line.text.isEmpty()) {
                        PauseDots(
                            progress = { progress(i) },
                            active = state == 0,
                            color = Color.White,
                            modifier = lineModifier.size(m.s(54f), m.s(24f)),
                        )
                    } else {
                        SungLine(
                            line.text, lineStyle, accent,
                            { if (state == 0) progress(i) else if (state < 0) 1f else 0f },
                            lineModifier.semantics { contentDescription = line.text },
                        )
                    }
                }
            },
            modifier = Modifier.graphicsLayer { translationY = -(scroll.value.takeIf { !it.isNaN() } ?: 0f) },
        ) { measurables, constraints ->
            val loose = Constraints(maxWidth = constraints.maxWidth)
            val placeables = measurables.map { it.measure(loose) }
            var y = 0
            placeables.forEachIndexed { i, p ->
                if (i < tops.size) tops[i] = y
                y += p.height + gap
            }
            val height = constraints.maxHeight.takeIf { it != Constraints.Infinity } ?: y
            areaHeight = height
            measured = true
            layout(constraints.maxWidth, height) {
                var at = 0
                placeables.forEach { p ->
                    p.placeRelative(0, at)
                    at += p.height + gap
                }
            }
        }
    }
}

/**
 * How far into line [i] the singing is (0..1). A line is sung in about the time its
 * letters take, not in the whole time until the next one (which can hold a pause).
 */
private fun progressOf(lines: List<LyricLine>, i: Int, position: Long): Float {
    val line = lines.getOrNull(i) ?: return 0f
    val next = lines.getOrNull(i + 1)?.at ?: (line.at + 5_000L)
    val span = if (line.text.isEmpty()) next - line.at else minOf(next - line.at, (line.text.length * 70L).coerceIn(900L, 6_000L))
    if (span <= 0) return 1f
    return ((position - line.at).toFloat() / span).coerceIn(0f, 1f)
}

/** A line of the lyrics, lit from left to right as far as it is sung (line after line when it wraps). */
@Composable
private fun SungLine(text: String, style: TextStyle, accent: Color, progress: () -> Float, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Layout(
        modifier = modifier.drawBehind {
            val l = layout ?: return@drawBehind
            val p = progress()
            if (p <= 0f) {
                drawText(l, color = Color.White.copy(alpha = 0.55f))
                return@drawBehind
            }
            if (p >= 1f) {
                drawText(l, color = Color.White, shadow = Shadow(accent.copy(alpha = 0.5f), Offset.Zero, 18f))
                return@drawBehind
            }
            // the lines of the text one after the other, as one long line, lit up to p
            var total = 0f
            for (k in 0 until l.lineCount) total += l.getLineRight(k) - l.getLineLeft(k)
            var lit = total * p
            val edge = 14.dp.toPx()
            for (k in 0 until l.lineCount) {
                val left = l.getLineLeft(k)
                val width = l.getLineRight(k) - left
                val x = left + lit.coerceIn(-edge, width + edge)
                lit -= width
                clipRect(0f, l.getLineTop(k), size.width, l.getLineBottom(k)) {
                    drawText(
                        l,
                        brush = Brush.horizontalGradient(
                            0f to Color.White,
                            1f to Color.White.copy(alpha = 0.55f),
                            startX = x - edge,
                            endX = x + edge,
                        ),
                    )
                }
            }
        },
    ) { _, constraints ->
        val result = measurer.measure(text, style, constraints = Constraints(maxWidth = constraints.maxWidth))
        layout = result
        layout(result.size.width, result.size.height) {}
    }
}

/** Three dots for a pause in the singing: they fill one after the other, breathing, until it ends. */
@Composable
private fun PauseDots(progress: () -> Float, active: Boolean, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val p = if (active) progress() else 0f
        val r = size.height * 0.22f
        val step = r * 3.1f
        // a breath that swells the dots, and a little bow before the line after
        val breath = 1f + 0.12f * sin(p * 2f * PI.toFloat() * 3f).coerceAtLeast(0f)
        val bow = if (p > 0.9f) 1f - (p - 0.9f) / 0.1f * 0.35f else 1f
        for (d in 0 until 3) {
            val fill = ((p * 3f) - d).coerceIn(0f, 1f)
            val c = Offset(r * 1.3f + d * step, size.height / 2)
            drawCircle(color.copy(alpha = 0.28f + 0.72f * fill), r * breath * bow, c)
        }
    }
}

/** Lyrics without times: they scroll along with the song, from the top at its start to the end at its end. */
@Composable
private fun PlainLyrics(lyrics: Lyrics, media: MediaState, live: Boolean, modifier: Modifier) {
    val m = LocalMetrics.current
    val tick = remember { mutableLongStateOf(0L) }
    if (live && media.isPlaying) {
        LaunchedEffect(media.position, media.updatedAt, media.speed) {
            while (true) {
                delay(500)
                tick.longValue++
            }
        }
    }
    val current = rememberUpdatedState(media)
    val scroll = remember { Animatable(0f) }
    var room by remember { mutableIntStateOf(0) }
    var content by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick.longValue, room, content) {
        val s = current.value
        val fraction = if (s.duration > 0) (s.now(live).toFloat() / s.duration).coerceIn(0f, 1f) else 0f
        // a little behind the song: the words heard are on screen
        val target = ((content - room) * ((fraction - 0.08f) / 0.84f).coerceIn(0f, 1f)).coerceAtLeast(0f)
        scroll.animateTo(target, tween(480))
    }
    Box(modifier.clipToBounds().fadeEdges().padding(horizontal = m.s(20f))) {
        Layout(
            content = {
                lyrics.lines.forEach { line ->
                    BasicText(line.text, style = wText(m.s(17f).textSize(), Color.White.copy(alpha = 0.86f), FontWeight.Bold))
                }
            },
            modifier = Modifier.graphicsLayer { translationY = -scroll.value },
        ) { measurables, constraints ->
            val loose = Constraints(maxWidth = constraints.maxWidth)
            val placeables = measurables.map { it.measure(loose) }
            val gap = m.s(6f).roundToPx()
            content = placeables.sumOf { it.height + gap } + m.s(24f).roundToPx()
            val height = constraints.maxHeight.takeIf { it != Constraints.Infinity } ?: content
            room = height
            layout(constraints.maxWidth, height) {
                var y = m.s(10f).roundToPx()
                placeables.forEach {
                    it.placeRelative(0, y)
                    y += it.height + gap
                }
            }
        }
    }
}

/** The top and the bottom of the lyrics fade out (the lines come in and leave softly). */
private fun Modifier.fadeEdges(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, 0.1f to Color.Black, 0.78f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }
