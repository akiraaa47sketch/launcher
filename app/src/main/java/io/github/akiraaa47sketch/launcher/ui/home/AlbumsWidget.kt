package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.akiraaa47sketch.launcher.data.AlbumEntry
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.data.QueueEntry
import io.github.akiraaa47sketch.launcher.data.SpotifyType
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.cornerRadius
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.disc
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.jump
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.output
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.playPause
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.plus
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.queue
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.repeatMode
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.shuffle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipNext
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipPrevious
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin
import android.support.v4.media.session.PlaybackStateCompat

/** How far the ⟲ 15 and 15 ⟳ buttons jump. */
private const val JUMP_MS = 15_000L

/** The colours the widget writes and draws with: white on the cover's colours, the theme's on glass. */
private class Inks(val main: Color, val soft: Color, val faint: Color)

/**
 * The albums widget: what plays, big (the cover, the song, the album), a bar to go to
 * any minute of it, all the controls (shuffle, ⟲ 15 s, previous, play, next, 15 s ⟳,
 * repeat, the player's own buttons like ♥, where it plays) and, below, the shelf: the
 * albums and playlists to play with a tap (added from Spotify, or heard lately), or
 * what plays next.
 */
@Composable
fun AlbumsWidget(
    media: MediaState,
    albums: List<AlbumEntry>,
    sourceLabel: String?,
    liveProgress: Boolean,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val track = rememberShownTrack(media, sourceLabel)
    val coverColors = shows(WidgetKind.Albums, "cover")
    val card = LocalWidgetLook.current.card
    val onCover = coverColors && card
    val look = rememberCoverLook(track.art?.takeIf { coverColors })
    val paint = rememberCoverPaint(look)
    val inks = if (onCover) {
        Inks(Color.White, Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.5f))
    } else {
        Inks(theme.textPrimary, theme.textSecondary, theme.textMuted)
    }
    val design = m.x(28f)
    val corner = cornerRadius(design)
    WidgetCard(modifier = modifier, shape = GlassShape(design), bloom = false) {
        if (onCover) CoverBackdrop(look, paint, corner)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val side = m.x(18f)
            val header = m.x(84f)
            val bar = m.x(46f)
            val controls = m.x(62f)
            val extrasRow = m.x(40f)
            val fixed = m.x(14f) + header + bar + controls
            val shelfRoom = maxHeight - fixed - m.x(10f)
            // the player's buttons go by the tabs of the shelf, or in a row of their own without it
            val shelf = shows(WidgetKind.Albums, "shelf") && shelfRoom >= m.x(110f)
            Column(Modifier.fillMaxSize().padding(top = m.x(14f))) {
                NowPlaying(media, track, inks, paint.accent, actions, Modifier.padding(horizontal = side).height(header))
                Box(Modifier.fillMaxWidth().height(bar)) {
                    ProgressBar(
                        media = media,
                        liveProgress = liveProgress,
                        accent = paint.accent,
                        onSeek = actions::mediaSeek,
                        centerY = m.x(16f),
                        side = side,
                        timesBaseline = m.x(40f),
                    )
                }
                Controls(media, inks, paint, actions, Modifier.fillMaxWidth().height(controls).padding(horizontal = m.x(6f)))
                if (!shelf) {
                    Row(
                        Modifier.fillMaxWidth().height(extrasRow).padding(horizontal = side),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerExtras(media, inks, actions)
                        Spacer(Modifier.weight(1f))
                        OutputButton(inks, actions)
                    }
                } else {
                    Shelf(
                        media = media,
                        albums = albums,
                        inks = inks,
                        accent = paint.accent,
                        live = liveProgress,
                        actions = actions,
                        side = side,
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = m.x(12f)),
                    )
                }
            }
        }
    }
}

/** The cover, the song, the artist, the album and the app: a tap opens the app. */
@Composable
private fun NowPlaying(
    media: MediaState,
    track: Track,
    inks: Inks,
    accent: State<Color>,
    actions: HomeActions,
    modifier: Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(0f, 1.5f), 6f)
    val nothing = media.hasAccess && !media.active && !media.remembered
    // the cover gets a little smaller while the song is paused
    val playing = rememberShownPlaying(media.isPlaying).playing
    val artScale = animateFloatAsState(
        if (media.active && !playing) 0.92f else 1f,
        spring(dampingRatio = 0.68f, stiffness = 230f),
        label = "art",
    )
    Row(
        modifier
            .fillMaxWidth()
            .pressable(pressedScale = 0.98f) { if (!media.hasAccess) actions.mediaGrantAccess() else actions.mediaOpen() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val cover = m.x(76f)
        val coverRadius = m.x(14f)
        Box(
            Modifier
                .size(cover)
                .graphicsLayer {
                    scaleX = artScale.value
                    scaleY = artScale.value
                    shadowElevation = 12.dp.toPx() * artScale.value
                    shape = RoundedCornerShape(coverRadius)
                    clip = true
                    spotShadowColor = accent.value
                }
                .background(Brush.linearGradient(theme.albumPlaceholder)),
            contentAlignment = Alignment.Center,
        ) {
            CoverSwap(track.art, if (track.faded) 0.75f else 1f) {
                Glyph(Modifier.size(cover * 0.42f)) { note(theme.lavender.copy(alpha = 0.75f)) }
            }
        }
        Spacer(Modifier.width(m.x(14f)))
        AnimatedContent(
            targetState = track,
            contentKey = { it.id },
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
            modifier = Modifier.weight(1f),
            label = "albumTrack",
        ) { t ->
            Column {
                BasicText(
                    if (nothing) "Escolha um álbum" else t.title,
                    style = wText(m.x(17f).textSize(), inks.main, FontWeight.Bold, shadow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(m.x(2f)))
                BasicText(
                    if (nothing) "Toque num álbum embaixo para ele tocar" else t.subtitle,
                    style = wText(m.x(13.5f).textSize(), inks.soft, shadow = shadow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val album = media.album.takeIf { media.active && it.isNotBlank() && it != t.title }
                val pkg = media.packageName?.takeIf { media.hasAccess }
                if (album != null || pkg != null) {
                    Spacer(Modifier.height(m.x(6f)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (pkg != null) {
                            PackageIconImage(pkg, m.x(15f), Modifier.clip(CircleShape))
                            Spacer(Modifier.width(m.x(6f)))
                        }
                        BasicText(
                            listOfNotNull(album, sourceOf(media, album)).joinToString(" · "),
                            style = wText(m.x(11.5f).textSize(), inks.faint, FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** The name of the app under the album, only when there's no album to show. */
private fun sourceOf(media: MediaState, album: String?): String? =
    if (album == null && media.packageName == io.github.akiraaa47sketch.launcher.data.SPOTIFY) "Spotify" else null

/** Shuffle, ⟲ 15, previous, play / pause, next, 15 ⟳ and repeat, spread across. */
@Composable
private fun Controls(media: MediaState, inks: Inks, paint: CoverPaint, actions: HomeActions, modifier: Modifier) {
    val m = LocalMetrics.current
    val playButton = rememberShownPlaying(media.isPlaying)
    val playing = playButton.playing
    val scope = rememberCoroutineScope()
    val nextNudge = remember { Animatable(0f) }
    val previousNudge = remember { Animatable(0f) }
    fun nudge(a: Animatable<Float, AnimationVector1D>) {
        scope.launch {
            a.snapTo(0f)
            a.animateTo(1f, tween(90))
            a.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 500f))
        }
    }
    val jumps = shows(WidgetKind.Albums, "jump")
    val dim = if (media.active || media.remembered || !media.hasAccess) 1f else 0.85f
    val icon = inks.main.copy(alpha = 0.92f * dim)
    val accent = paint.accent
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        RoundButton("Aleatório", m.x(18f), actions::mediaShuffle) { shuffle(if (media.shuffle) accent.value else icon) }
        if (jumps) RoundButton("Voltar 15 segundos", m.x(22f), { actions.mediaJump(-JUMP_MS) }) { jump(icon, ahead = false) }
        RoundButton("Anterior", m.x(22f), {
            nudge(previousNudge)
            actions.mediaPrevious()
        }) { translate(left = -previousNudge.value * 4.dp.toPx()) { skipPrevious(icon) } }
        val playSize = m.x(56f)
        Box(
            Modifier
                .size(playSize)
                .semantics { contentDescription = if (playing) "Pausar" else "Tocar" }
                .pressable(pressedScale = 0.86f, bounce = true) {
                    playButton.tapped()
                    actions.mediaPlayPause()
                }
                .drawBehind {
                    drawCircle(accent.value)
                    drawCircle(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), endY = size.height * 0.7f),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val morph = animateFloatAsState(if (playing) 1f else 0f, spring(dampingRatio = 0.74f, stiffness = 420f), label = "playPause")
            Glyph(Modifier.size(playSize * 0.48f)) { playPause(paint.onAccent.value, morph.value) }
        }
        RoundButton("Próxima", m.x(22f), {
            nudge(nextNudge)
            actions.mediaNext()
        }) { translate(left = nextNudge.value * 4.dp.toPx()) { skipNext(icon) } }
        if (jumps) RoundButton("Avançar 15 segundos", m.x(22f), { actions.mediaJump(JUMP_MS) }) { jump(icon, ahead = true) }
        val repeat = media.repeat
        RoundButton(
            when (repeat) {
                PlaybackStateCompat.REPEAT_MODE_ONE -> "Repetir: esta música"
                PlaybackStateCompat.REPEAT_MODE_NONE -> "Repetir: desligado"
                else -> "Repetir: tudo"
            },
            m.x(19f),
            actions::mediaRepeat,
        ) {
            repeatMode(if (repeat != PlaybackStateCompat.REPEAT_MODE_NONE) accent.value else icon, one = repeat == PlaybackStateCompat.REPEAT_MODE_ONE)
        }
    }
}

/** A round button of the controls: [iconSize] icon in a 44 dp touch. */
@Composable
private fun RoundButton(description: String, iconSize: Dp, onClick: () -> Unit, draw: DrawScope.() -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .semantics { contentDescription = description }
            .pressable(pressedScale = 0.85f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(iconSize), draw)
    }
}

/** The player's own buttons (♥, radio…), up to three. */
@Composable
private fun PlayerExtras(media: MediaState, inks: Inks, actions: HomeActions) {
    if (!shows(WidgetKind.Albums, "extras")) return
    val m = LocalMetrics.current
    val icon = inks.main.copy(alpha = 0.86f)
    media.extras.take(3).forEach { extra ->
        Box(
            Modifier
                .size(36.dp)
                .semantics { contentDescription = extra.name }
                .pressable(pressedScale = 0.85f, bounce = true) { actions.mediaAction(extra.action) },
            contentAlignment = Alignment.Center,
        ) {
            val art = extra.icon
            if (art != null) {
                Image(art, null, Modifier.size(m.x(20f)), colorFilter = ColorFilter.tint(icon))
            } else {
                BasicText(extra.name.take(1), style = wText(m.x(13f).textSize(), icon, FontWeight.Bold))
            }
        }
    }
}

/** Where it plays (the phone, headphones, a speaker…). */
@Composable
private fun OutputButton(inks: Inks, actions: HomeActions) {
    val m = LocalMetrics.current
    Box(
        Modifier
            .size(36.dp)
            .semantics { contentDescription = "Saída de áudio" }
            .pressable(pressedScale = 0.85f, onClick = actions::mediaOutput),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(m.x(19f))) { output(inks.main.copy(alpha = 0.86f)) }
    }
}

/**
 * The albums to play with a tap, side by side (the one playing lit), and, when the
 * player tells, what plays next; "+" adds albums.
 */
@Composable
private fun Shelf(
    media: MediaState,
    albums: List<AlbumEntry>,
    inks: Inks,
    accent: State<Color>,
    live: Boolean,
    actions: HomeActions,
    side: Dp,
    modifier: Modifier,
) {
    val m = LocalMetrics.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val hasQueue = media.queue.size > 1 && media.active
    val shown = if (hasQueue) tab else 0
    val time = rememberLiveSeconds(live && media.isPlaying)
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().height(36.dp).padding(start = side, end = side - m.x(4f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab("Álbuns", shown == 0, inks, accent) { tab = 0 }
            if (hasQueue) {
                Spacer(Modifier.width(m.x(6f)))
                Tab("A seguir", shown == 1, inks, accent) { tab = 1 }
            }
            Spacer(Modifier.weight(1f))
            PlayerExtras(media, inks, actions)
            OutputButton(inks, actions)
            Spacer(Modifier.width(m.x(4f)))
            Box(
                Modifier
                    .size(32.dp)
                    .semantics { contentDescription = "Adicionar álbuns" }
                    .pressable(pressedScale = 0.85f, bounce = true, onClick = actions::manageAlbums)
                    .clip(CircleShape)
                    .background(inks.main.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(Modifier.size(m.x(16f))) { plus(inks.main) }
            }
        }
        Spacer(Modifier.height(m.x(8f)))
        AnimatedContent(
            targetState = shown,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = "shelf",
        ) { page ->
            if (page == 1) {
                QueueList(media, inks, accent, time, actions, side)
            } else {
                AlbumRow(media, albums, inks, accent, time, actions, side)
            }
        }
    }
}

@Composable
private fun Tab(text: String, on: Boolean, inks: Inks, accent: State<Color>, onClick: () -> Unit) {
    val m = LocalMetrics.current
    val lit by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 500f), label = "tab")
    Box(
        Modifier
            .semantics { selected = on }
            .pressable(pressedScale = 0.94f, onClick = onClick)
            .clip(RoundedCornerShape(percent = 50))
            .drawBehind { drawRect(accent.value.copy(alpha = 0.32f * lit)) }
            .background(inks.main.copy(alpha = 0.06f * (1f - lit)))
            .padding(horizontal = m.x(12f), vertical = m.x(5f)),
    ) {
        BasicText(text, style = wText(m.x(12.5f).textSize(), inks.main.copy(alpha = 0.6f + 0.4f * lit), FontWeight.Medium))
    }
}

/** Whether [entry] is the album playing. */
private fun playingAlbum(entry: AlbumEntry, media: MediaState): Boolean {
    if (!media.active) return false
    val album = entry.album
    return when (album.type) {
        SpotifyType.Album -> media.album.isNotBlank() && album.title.equals(media.album, ignoreCase = true)
        SpotifyType.Artist -> album.title.equals(media.artist, ignoreCase = true)
        else -> false
    }
}

@Composable
private fun AlbumRow(
    media: MediaState,
    albums: List<AlbumEntry>,
    inks: Inks,
    accent: State<Color>,
    time: State<Float>,
    actions: HomeActions,
    side: Dp,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val caption = m.x(30f)
        val tile = min(m.x(118f), (maxHeight - caption).coerceAtLeast(m.x(44f)))
        if (albums.isEmpty()) {
            Row(
                Modifier
                    .padding(horizontal = side)
                    .fillMaxWidth()
                    .height(tile)
                    .pressable(pressedScale = 0.97f, onClick = actions::manageAlbums)
                    .clip(RoundedCornerShape(m.x(14f)))
                    .background(inks.main.copy(alpha = 0.08f))
                    .padding(horizontal = m.x(14f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(Modifier.size(m.x(30f))) { disc(inks.soft) }
                Spacer(Modifier.width(m.x(12f)))
                Column(Modifier.weight(1f)) {
                    BasicText("Adicione álbuns do Spotify", style = wText(m.x(13.5f).textSize(), inks.main, FontWeight.Medium))
                    Spacer(Modifier.height(m.x(2f)))
                    BasicText(
                        "Toque aqui e cole o link, ou no Spotify: Compartilhar → Widget de álbuns",
                        style = wText(m.x(11.5f).textSize(), inks.soft),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            return@BoxWithConstraints
        }
        LazyRow(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = side),
            horizontalArrangement = Arrangement.spacedBy(m.x(10f)),
        ) {
            items(albums, key = { it.album.key }) { entry ->
                val on = playingAlbum(entry, media)
                Column(
                    Modifier
                        .width(tile)
                        .semantics { contentDescription = "Tocar ${entry.album.title}" }
                        .pressable(pressedScale = 0.93f, bounce = true) { actions.playAlbum(entry.album.key) },
                ) {
                    Box(
                        Modifier
                            .size(tile)
                            .graphicsLayer {
                                shadowElevation = 6.dp.toPx()
                                shape = RoundedCornerShape(m.x(12f))
                                clip = true
                            }
                            .background(Brush.linearGradient(theme.albumPlaceholder))
                            .then(if (on) Modifier.border(2.dp, accent.value, RoundedCornerShape(m.x(12f))) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        val art = entry.art
                        if (art != null) {
                            Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Glyph(Modifier.size(tile * 0.4f)) { disc(theme.lavender.copy(alpha = 0.7f)) }
                        }
                        if (on) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(m.x(6f))
                                    .size(m.x(22f))
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Bars(accent, time, Modifier.size(m.x(12f)))
                            }
                        }
                    }
                    Spacer(Modifier.height(m.x(5f)))
                    BasicText(
                        entry.album.title,
                        style = wText(m.x(11.5f).textSize(), if (on) inks.main else inks.soft, FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val under = entry.album.artist.ifBlank { entry.album.type.title }
                    BasicText(
                        if (entry.album.pinned) under else "Ouvido há pouco",
                        style = wText(m.x(10f).textSize(), inks.faint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Three bars dancing (the album or the song playing). */
@Composable
private fun Bars(accent: State<Color>, time: State<Float>, modifier: Modifier) {
    Canvas(modifier) {
        val t = time.value
        val w = size.width / 5f
        for (i in 0..2) {
            val h = size.height * (0.35f + 0.65f * abs(sin(t * (3.1f + i * 0.9f) + i * 1.3f)))
            drawRoundRect(
                accent.value,
                topLeft = Offset(w * (i * 2f), size.height - h),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f),
            )
        }
    }
}

@Composable
private fun QueueList(
    media: MediaState,
    inks: Inks,
    accent: State<Color>,
    time: State<Float>,
    actions: HomeActions,
    side: Dp,
) {
    val list = rememberLazyListState()
    val current = media.queue.indexOfFirst { it.id == media.queueId }
    LaunchedEffect(media.queueId) {
        if (current >= 0) list.animateScrollToItem((current - 1).coerceAtLeast(0))
    }
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(horizontal = side)) {
        itemsIndexed(media.queue, key = { _, item -> item.id }) { index, item ->
            QueueRow(index, item, item.id == media.queueId, inks, accent, time) { actions.mediaQueueItem(item.id) }
        }
    }
}

@Composable
private fun QueueRow(index: Int, item: QueueEntry, on: Boolean, inks: Inks, accent: State<Color>, time: State<Float>, onClick: () -> Unit) {
    val m = LocalMetrics.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(m.x(40f))
            .semantics { contentDescription = "Tocar ${item.title}" }
            .pressable(pressedScale = 0.97f, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(m.x(26f)), contentAlignment = Alignment.Center) {
            if (on) {
                Bars(accent, time, Modifier.size(m.x(12f)))
            } else {
                BasicText(
                    "${index + 1}",
                    style = wText(m.x(11.5f).textSize(), inks.faint).copy(textAlign = TextAlign.Center),
                )
            }
        }
        Spacer(Modifier.width(m.x(8f)))
        Column(Modifier.weight(1f)) {
            BasicText(
                item.title,
                style = wText(m.x(13f).textSize(), if (on) accent.value else inks.main, FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                BasicText(
                    item.subtitle,
                    style = wText(m.x(11f).textSize(), inks.faint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
