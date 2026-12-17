package io.github.akiraaa47sketch.launcher.ui.home

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.akiraaa47sketch.launcher.ui.glass.cornerRadius
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.ui.unit.min
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.akiraaa47sketch.launcher.data.CalendarState
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.data.Weather
import io.github.akiraaa47sketch.launcher.data.WeatherKind
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.arrowDown
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.arrowUp
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.calendar
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.googleG
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.googleLens
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.googleMic
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.output
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.phone
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pin
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.playPause
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.shuffle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipNext
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipPrevious
import io.github.akiraaa47sketch.launcher.ui.icons.WeatherArt
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import io.github.akiraaa47sketch.launcher.ui.theme.Roboto
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Layout units. All sizes are written in the dp of the reference screenshot
 * (a 411 x 914 dp phone) and scaled to the real screen: [ux] horizontally,
 * [uy] vertically and [us] for sizes (and distances that follow them).
 */
@Immutable
data class Metrics(val ux: Float, val uy: Float, val us: Float = uy) {
    fun x(v: Float): Dp = (v * ux).dp
    fun y(v: Float): Dp = (v * uy).dp
    fun s(v: Float): Dp = (v * us).dp
}

val LocalMetrics = staticCompositionLocalOf { Metrics(1f, 1f) }

@Immutable
data class BatteryInfo(val level: Int, val charging: Boolean)

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")

@Immutable
data class ClockTexts(val weekday: String, val time: String, val date: String)

fun clockTexts(now: Long, is24h: Boolean): ClockTexts {
    val date = Date(now)
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val weekday = SimpleDateFormat("EEEE", PtBr).format(date).replaceFirstChar { it.titlecase(PtBr) }
    val time = SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", PtBr).format(date)
    val month = SimpleDateFormat("MMMM", PtBr).format(date).replaceFirstChar { it.titlecase(PtBr) }
    return ClockTexts(weekday, time, "${cal.get(Calendar.DAY_OF_MONTH)} de $month")
}

fun calendarText(state: CalendarState): String = when (state) {
    CalendarState.NoPermission -> "Toque para ver eventos"
    CalendarState.NoEvents -> "Sem eventos hoje"
    is CalendarState.Next ->
        if (state.allDay) state.title
        else SimpleDateFormat("HH:mm", PtBr).format(Date(state.begin)) + " · " + state.title
}

@OptIn(ExperimentalTextApi::class)
internal fun gradientStyle(size: androidx.compose.ui.unit.TextUnit, weight: FontWeight, theme: ThemeColors) =
    TextStyle(
        brush = Brush.linearGradient(theme.bigDigits),
        fontFamily = Roboto,
        fontWeight = weight,
        fontSize = size,
        letterSpacing = (-0.03).em,
        shadow = Shadow(theme.digitShadow, Offset(0f, 3f), 10f),
    )

/** Places a text so its first baseline is [baseline] below the top of the parent. */
@Composable
internal fun BoxScope.TextAt(
    text: String,
    style: TextStyle,
    start: Dp,
    baseline: Dp,
    end: Dp = 0.dp,
    align: Alignment = Alignment.TopStart,
) {
    BasicText(
        text = text,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .align(align)
            .paddingFromBaseline(top = baseline)
            .padding(start = start, end = end),
    )
}

// ------------------------------------------------------------------ clock

@Composable
fun ClockWidget(
    now: Long,
    is24h: Boolean,
    calendar: CalendarState,
    onClock: () -> Unit,
    onCalendar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val texts = remember(now / 60_000L, is24h) { clockTexts(now, is24h) }
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true, onClick = onClock),
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        if (shows(WidgetKind.Clock, "weekday")) {
            Crossfade(texts.weekday, Modifier.matchParentSize(), label = "weekday") { weekday ->
                Box(Modifier.fillMaxSize()) {
                    TextAt(weekday, wText(m.s(15.6f).textSize(), theme.textSecondary), m.s(29.3f), m.y(46.8f))
                }
            }
        }
        // the digits that change roll up
        RollingTextAt(texts.time, wNumber(gradientStyle(m.s(61.6f).textSize(), FontWeight.Medium, theme)), m.s(27.6f), m.y(107f))
        if (shows(WidgetKind.Clock, "date")) {
            Crossfade(texts.date, Modifier.matchParentSize(), label = "date") { date ->
                Box(Modifier.fillMaxSize()) {
                    TextAt(date, wText(m.s(11.9f).textSize(), theme.textPrimary), m.s(29.3f), m.y(132f))
                }
            }
        }
        if (shows(WidgetKind.Clock, "event")) ClockEvent(calendar, onCalendar)
    }
}

/** The line of the next event, under the clock. */
@Composable
private fun ClockEvent(calendar: CalendarState, onCalendar: () -> Unit) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .padding(start = m.s(20.8f), top = m.y(149.6f))
                .width(m.x(136f))
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(listOf(theme.divider, theme.divider, theme.divider.copy(alpha = 0.1f))),
                ),
        )
        Box(
            Modifier
                .padding(top = m.y(157f))
                .fillMaxWidth()
                .height(m.y(36f))
                .pressable(pressedScale = 0.97f, onClick = onCalendar),
        ) {
            Glyph(
                Modifier
                    .padding(start = m.s(20f), top = m.y(7.4f))
                    .size(m.s(20.6f)),
            ) { calendar(theme.icon) }
            // the next event slides up when it changes
            AnimatedContent(
                targetState = calendarText(calendar),
                modifier = Modifier.matchParentSize(),
                transitionSpec = {
                    (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutVertically(tween(180)) { -it / 3 } + fadeOut(tween(150)))
                },
                label = "event",
            ) { text ->
                Box(Modifier.fillMaxSize()) {
                    TextAt(
                        text, wText(m.s(11.9f).textSize(), theme.textSecondary),
                        start = m.s(49.6f), baseline = m.y(22.6f), end = m.x(10f),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- weather

@Composable
fun WeatherWidget(weather: Weather?, onClick: () -> Unit, modifier: Modifier = Modifier, live: Boolean = false) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val time = rememberLiveSeconds(live)
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true, onClick = onClick),
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        if (shows(WidgetKind.Weather, "art")) {
            Crossfade(
                targetState = (weather?.kind ?: WeatherKind.PartlyCloudy) to (weather?.isDay ?: false),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = m.y(24f), end = m.s(13f))
                    .size(m.s(74f), m.s(57f)),
                animationSpec = tween(500),
                label = "weatherArt",
            ) { (kind, isDay) ->
                WeatherArt(kind = kind, isDay = isDay, modifier = Modifier.fillMaxSize(), time = { time.value })
            }
        }
        // the temperature rolls up when it gets warmer, down when it gets colder
        RollingTextAt(
            weather?.let { "${it.temperature}°" } ?: "--°",
            wNumber(gradientStyle(m.s(44.5f).textSize(), FontWeight.Normal, theme)),
            m.s(16f), m.y(119f),
            down = rememberFalling(weather?.temperature),
        )
        if (shows(WidgetKind.Weather, "description")) {
            Crossfade(weather?.description ?: "Atualizando…", Modifier.matchParentSize(), label = "weatherText") { text ->
                Box(Modifier.fillMaxSize()) {
                    TextAt(text, wText(m.s(11.3f).textSize(), theme.textSecondary), m.s(17.6f), m.y(141.7f), end = m.x(8f))
                }
            }
        }
        if (shows(WidgetKind.Weather, "city")) {
            Glyph(
                Modifier
                    .padding(start = m.s(18.8f), top = m.y(151f))
                    .size(m.s(12.5f)),
            ) { pin(theme.icon) }
            TextAt(
                weather?.city ?: "—", wText(m.s(10.4f).textSize(), theme.textPrimary),
                m.s(32.5f), m.y(160.2f), end = m.x(8f),
            )
        }
        if (shows(WidgetKind.Weather, "range")) WeatherRange(weather)
    }
}

/** The highest and the lowest of the day, at the bottom of the weather card. */
@Composable
private fun BoxScope.WeatherRange(weather: Weather?) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    Box(
        Modifier
            .padding(start = m.s(17f), end = m.s(17f), top = m.y(171f))
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(listOf(theme.divider, theme.divider, theme.divider.copy(alpha = 0.08f))),
            ),
    )
    val small = wText(m.s(14f).textSize(), theme.textPrimary)
    Glyph(
        Modifier
            .padding(start = m.s(15.6f), top = m.y(180.4f))
            .size(m.s(12f)),
    ) { arrowUp(theme.textPrimary) }
    RollingTextAt(weather?.let { "${it.max}°" } ?: "--°", small, m.s(31.3f), m.y(191f), down = rememberFalling(weather?.max))
    Glyph(
        Modifier
            .padding(start = m.s(59.4f), top = m.y(180.4f))
            .size(m.s(12f)),
    ) { arrowDown(theme.textPrimary) }
    RollingTextAt(weather?.let { "${it.min}°" } ?: "--°", small, m.s(74.5f), m.y(191f), down = rememberFalling(weather?.min))
}

// ---------------------------------------------------------------- battery

@Composable
fun BatteryWidget(battery: BatteryInfo, onClick: () -> Unit, modifier: Modifier = Modifier, live: Boolean = false) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val time = rememberLiveSeconds(live)
    val water = shows(WidgetKind.Battery, "water")
    val ring = numberColors(theme.ring)
    // the ring fills up to the charge when it shows, and follows it after
    val fill = remember { Animatable(0f) }
    LaunchedEffect(battery.level) {
        fill.animateTo(battery.level.coerceIn(0, 100) / 100f, spring(dampingRatio = 0.9f, stiffness = 45f))
    }
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.95f, bounce = true, onClick = onClick),
        shape = GlassShape(m.s(26f)),
        style = GlassStyle.Card,
    ) {
        val strokeWidth = m.s(6f)
        Canvas(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = m.y(9.4f))
                .size(m.s(80f)),
        ) {
            val sw = strokeWidth.toPx()
            val arcSize = Size(size.width - sw, size.height - sw)
            val topLeft = Offset(sw / 2f, sw / 2f)
            drawArc(theme.track, 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
            // the charge as water in the ring, waving; bubbles rise in it while charging
            val inner = size.width / 2f - sw * 1.9f
            val c = center
            val drop = Path().apply { addOval(Rect(c.x - inner, c.y - inner, c.x + inner, c.y + inner)) }
            if (water) clipPath(drop) {
                val s = time.value
                val surface = c.y + inner - 2f * inner * fill.value
                val amp = inner * 0.06f
                fun wave(phase: Float, speed: Float): Path = Path().apply {
                    moveTo(c.x - inner, c.y + inner)
                    for (i in 0..20) {
                        val x = c.x - inner + 2f * inner * i / 20f
                        lineTo(x, surface + amp * sin((i / 20f) * 2f * PI.toFloat() + s * speed + phase))
                    }
                    lineTo(c.x + inner, c.y + inner)
                    close()
                }
                drawPath(wave(2f, 1.4f), ring.last().copy(alpha = 0.16f))
                drawPath(
                    wave(0f, 2.1f),
                    Brush.verticalGradient(ring.map { it.copy(alpha = 0.3f) }, startY = surface, endY = c.y + inner),
                )
                if (battery.charging && s > 0f) {
                    for (b in 0 until 4) {
                        val p = (s * 0.45f + b * 0.25f) % 1f
                        val x = c.x + inner * (-0.45f + 0.3f * b) + sin(s * 3f + b) * inner * 0.05f
                        val y = c.y + inner - (c.y + inner - surface) * p
                        drawCircle(Color.White.copy(alpha = 0.4f * (1f - p)), inner * 0.06f, Offset(x, y))
                    }
                }
            }
            val sweep = 360f * fill.value
            if (sweep > 0.5f) {
                drawArc(
                    Brush.linearGradient(
                        ring,
                        start = Offset(size.width, 0f), end = Offset(0f, size.height),
                    ),
                    -90f, sweep, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round),
                )
            }
        }
        if (shows(WidgetKind.Battery, "icon")) {
            Crossfade(
                battery.charging,
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = m.y(34.9f))
                    .size(m.s(17.6f), m.s(29f)),
                label = "charging",
            ) { charging ->
                Glyph(Modifier.fillMaxSize()) { phone(theme.lavender, charging) }
            }
        }
        val label = shows(WidgetKind.Battery, "label")
        RollingTextAt(
            "${battery.level}%",
            wNumber(wText(m.s(27.2f).textSize(), theme.textPrimary).copy(textAlign = TextAlign.Center)),
            0.dp, if (label) m.y(116.9f) else m.y(124f), align = Alignment.TopCenter,
            down = rememberFalling(battery.level),
        )
        if (label) Crossfade(battery.charging, Modifier.matchParentSize(), label = "chargingText") { charging ->
            Box(Modifier.fillMaxSize()) {
                TextAt(
                    if (charging) "Carregando" else "Bateria",
                    wText(m.s(11.8f).textSize(), theme.textSecondary).copy(textAlign = TextAlign.Center),
                    0.dp, m.y(132.5f), align = Alignment.TopCenter,
                )
            }
        }
    }
}

// ------------------------------------------------------------------ media

/** The song on the card: [id] tells one song from another, the rest is what is shown of it. */
@Immutable
internal data class Track(val id: String, val title: String, val subtitle: String, val art: ImageBitmap?, val faded: Boolean)

/** A skip button pressed less than this long ago decides from which side the next song comes. */
internal const val SKIP_WINDOW_MS = 6_000L

/**
 * How the song on the card changes: from the side of the skip button pressed, or in place.
 * The new song comes in over the old one, which only fades once the new one is
 * mostly there: the card is never empty for a moment (that looked like a flicker).
 */
internal fun trackChange(direction: Int): ContentTransform {
    val slide = spring(dampingRatio = 1f, stiffness = 240f, visibilityThreshold = IntOffset.VisibilityThreshold)
    val grow = spring(dampingRatio = 1f, stiffness = 240f, visibilityThreshold = 0.001f)
    val enter = if (direction == 0) {
        fadeIn(tween(240, easing = LinearOutSlowInEasing)) + scaleIn(grow, initialScale = 0.97f)
    } else {
        slideInHorizontally(slide) { w -> direction * w / 4 } +
            fadeIn(tween(220, easing = LinearOutSlowInEasing)) +
            scaleIn(grow, initialScale = 0.96f)
    }
    val exit = if (direction == 0) {
        fadeOut(tween(200, delayMillis = 140, easing = FastOutLinearInEasing)) + scaleOut(tween(340), targetScale = 1.02f)
    } else {
        slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { w -> -direction * w / 4 } +
            fadeOut(tween(180, delayMillis = 90, easing = FastOutLinearInEasing)) + scaleOut(tween(300), targetScale = 0.96f)
    }
    // the new song is drawn over the old one
    return ContentTransform(enter, exit, targetContentZIndex = 1f, sizeTransform = SizeTransform(clip = false))
}

/** A pause shorter than this isn't shown: it is the player going to the next song. */
private const val PAUSE_SETTLE_MS = 350L

/** How long ▶ / ⏸ shows what was tapped while the player hasn't answered yet. */
private const val TAP_WAIT_MS = 2_500L

/** A new song waits this long for the rest of its details: some players send them in parts. */
private const val TRACK_SETTLE_MS = 90L

/**
 * Between two songs (or on a pause) some players say for a moment that nothing plays:
 * the card only shows the song as stopped (faded, "▶ para continuar") if that lasts.
 */
private const val STOPPED_SETTLE_MS = 1_200L

/**
 * The cover, fading into a new one without flickering: the old picture stays opaque
 * underneath while the new one comes over it (a plain crossfade shows the background
 * through both halfway). The same picture again changes nothing.
 */
@Composable
internal fun CoverSwap(art: ImageBitmap?, alpha: Float, placeholder: @Composable () -> Unit) {
    var under by remember { mutableStateOf(art) }
    var over by remember { mutableStateOf(art) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(art) {
        if (art === over) return@LaunchedEffect
        // whatever was fully shown stays below, the new picture fades in on top
        if (fade.value > 0.5f) under = over
        over = art
        fade.snapTo(0f)
        fade.animateTo(1f, tween(360, easing = LinearOutSlowInEasing))
        under = art
    }
    @Composable
    fun Picture(picture: ImageBitmap?, layerAlpha: Float) {
        if (picture != null) {
            Image(
                picture, null, Modifier.fillMaxSize().graphicsLayer { this.alpha = layerAlpha },
                contentScale = ContentScale.Crop, alpha = alpha,
            )
        } else {
            Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = layerAlpha }, contentAlignment = Alignment.Center) {
                placeholder()
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        val top = over
        val bottom = under
        if (bottom !== top) Picture(bottom, 1f)
        Picture(top, if (bottom !== top) fade.value else 1f)
    }
}

/**
 * What the play button shows. It changes at once when tapped, without waiting for
 * the player; and a pause too short to be one (between two songs) doesn't show.
 */
@Stable
internal class ShownPlaying(private val asked: MutableState<Boolean?>, private val shown: MutableState<Boolean>) {
    val playing: Boolean get() = asked.value ?: shown.value

    fun tapped() {
        asked.value = !playing
    }
}

@Composable
internal fun rememberShownPlaying(playing: Boolean): ShownPlaying {
    val asked = remember { mutableStateOf<Boolean?>(null) }
    val shown = remember { mutableStateOf(playing) }
    val want = asked.value
    LaunchedEffect(playing, want) {
        when {
            want != null && want != playing -> {
                shown.value = want
                delay(TAP_WAIT_MS)
                asked.value = null
            }
            want != null -> {
                shown.value = want
                asked.value = null
            }
            playing -> shown.value = true
            else -> {
                delay(PAUSE_SETTLE_MS)
                shown.value = false
            }
        }
    }
    return remember { ShownPlaying(asked, shown) }
}

/**
 * The song the card shows, and what it says of it. A new song waits a moment for the
 * rest of its details, and a player going quiet for a moment isn't shown.
 */
@Composable
internal fun rememberShownTrack(media: MediaState, sourceLabel: String?): Track {
    val title: String
    val subtitle: String
    when {
        !media.hasAccess -> {
            title = "Controle de música"
            subtitle = "Toque para permitir"
        }
        media.remembered -> {
            title = media.title
            subtitle = media.artist.ifEmpty { sourceLabel?.let { "Toque ▶ para continuar no $it" } ?: "Toque ▶ para continuar" }
        }
        !media.active -> {
            title = "Nada tocando"
            subtitle = sourceLabel?.let { "Toque ▶ para tocar $it" } ?: "Toque ▶ para retomar"
        }
        else -> {
            title = media.title
            subtitle = media.artist
        }
    }
    val trackId = when {
        !media.hasAccess -> "access"
        media.title.isNotEmpty() && (media.active || media.remembered) -> "${media.packageName}|${media.title}|${media.artist}"
        else -> "idle|${media.packageName}"
    }
    val track = Track(trackId, title, subtitle, media.art, media.remembered)
    var shown by remember { mutableStateOf(track) }
    LaunchedEffect(track) {
        when {
            track.id != shown.id -> delay(TRACK_SETTLE_MS)
            // the player going quiet for a moment (between songs) isn't shown
            track.faded && !shown.faded -> delay(STOPPED_SETTLE_MS)
        }
        shown = track
    }
    return shown
}

@Composable
fun MediaWidget(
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
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    // The progress is worked out while drawing, so that the bar moving redraws the bar
    // alone: half a pixel at a time while the song plays, sliding to a new place
    // (another song, a jump in the song) instead of leaping there.
    val current by rememberUpdatedState(media)
    val live by rememberUpdatedState(liveProgress)
    fun progressAt(now: Long): Float {
        val s = current
        return when {
            s.duration <= 0 -> 0f
            live -> (s.positionAt(now).toFloat() / s.duration).coerceIn(0f, 1f)
            else -> s.progress
        }
    }
    val tick = remember { mutableLongStateOf(0L) }
    val barWidth = remember { floatArrayOf(0f) }
    val drawn = remember { floatArrayOf(-1f) }
    val lag = remember { Animatable(0f) }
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
    LaunchedEffect(media.position, media.updatedAt, media.duration, media.isPlaying, liveProgress) {
        val from = drawn[0]
        if (from < 0f) return@LaunchedEffect
        val gap = from - progressAt(SystemClock.elapsedRealtime())
        if (abs(gap) < 0.002f) {
            lag.snapTo(0f)
            return@LaunchedEffect
        }
        lag.snapTo(gap)
        lag.animateTo(0f, tween(if (abs(gap) > 0.05f) 520 else 260, easing = FastOutSlowInEasing))
    }
    val shownTrack = rememberShownTrack(media, sourceLabel)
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
        if (media.active && !playing) 0.9f else 1f,
        spring(dampingRatio = 0.68f, stiffness = 230f),
        label = "art",
    )
    val corner = cornerRadius(m.s(26f))
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true) { if (!media.hasAccess) onGrantAccess() else onOpen() },
        shape = GlassShape(m.s(26f)),
        style = GlassStyle.Card,
    ) {
        // cover, title and artist: they slide away when the song changes
        AnimatedContent(
            targetState = shownTrack,
            contentKey = { it.id },
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(corner)),
            transitionSpec = {
                val recent = SystemClock.uptimeMillis() - skip[1] < SKIP_WINDOW_MS
                trackChange(if (recent) skip[0].toInt() else 0)
            },
            label = "track",
        ) { t ->
            Box(Modifier.fillMaxSize()) {
                val artAlpha by animateFloatAsState(if (t.faded) 0.75f else 1f, label = "artAlpha")
                Box(
                    Modifier
                        .padding(start = m.s(20.8f), top = m.y(22f))
                        .size(m.s(70.4f))
                        .graphicsLayer {
                            scaleX = artScale.value
                            scaleY = artScale.value
                        }
                        .clip(RoundedCornerShape(m.s(9f)))
                        .background(Brush.linearGradient(theme.albumPlaceholder)),
                    contentAlignment = Alignment.Center,
                ) {
                    // a cover that comes after the song's name fades in (over the old one, without a flicker)
                    CoverSwap(t.art, artAlpha) {
                        Glyph(Modifier.size(m.s(30f))) { note(theme.lavender.copy(alpha = 0.75f)) }
                    }
                }
                TextAt(
                    t.title, wText(m.s(12.9f).textSize(), theme.textPrimary, FontWeight.Medium),
                    m.s(103.9f), m.y(53.8f), end = m.x(14f),
                )
                TextAt(
                    t.subtitle, wText(m.s(12.2f).textSize(), theme.textMuted),
                    m.s(103.9f), m.y(69f), end = m.x(14f),
                )
            }
        }
        // source app badge
        val badge = m.s(20.3f)
        if (shows(WidgetKind.Media, "badge")) Crossfade(
            media.packageName,
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = m.s(25.3f) - badge / 2, top = m.y(23.7f) - badge / 2)
                .size(badge)
                .clip(CircleShape)
                .background(theme.badge),
            label = "source",
        ) { pkg ->
            if (pkg != null) {
                PackageIconImage(pkg, badge, colorFilter = theme.badgeTint)
            } else {
                Box(Modifier.fillMaxSize().background(theme.violet), contentAlignment = Alignment.Center) {
                    Glyph(Modifier.size(badge * 0.6f)) { note(theme.playIcon) }
                }
            }
        }
        // progress
        if (shows(WidgetKind.Media, "progress")) Canvas(
            Modifier
                .padding(start = m.s(20.8f), end = m.s(15.8f), top = m.y(96.6f))
                .fillMaxWidth()
                .height(m.s(2.6f))
                .graphicsLayer { },
        ) {
            tick.longValue
            barWidth[0] = size.width
            val shown = (progressAt(SystemClock.elapsedRealtime()) + lag.value).coerceIn(0f, 1f)
            drawn[0] = shown
            val h = size.height
            drawLine(theme.track, Offset(h / 2, h / 2), Offset(size.width - h / 2, h / 2), h, StrokeCap.Round)
            if (shown > 0f) {
                val end = (size.width - h) * shown + h / 2
                drawLine(
                    Brush.horizontalGradient(theme.progress),
                    Offset(h / 2, h / 2), Offset(end, h / 2), h, StrokeCap.Round,
                )
            }
        }
        // controls
        val controlsTop = m.y(123.4f)
        val dim = if (media.active || media.remembered || !media.hasAccess) 1f else 0.85f
        val iconColor = theme.icon.copy(alpha = dim)
        if (shows(WidgetKind.Media, "shuffle")) {
            ControlButton(m.x(31.8f), controlsTop, m.s(15.5f), "Aleatório", onShuffle) {
                shuffle(if (media.shuffle) theme.violetLight else iconColor)
            }
        }
        ControlButton(
            m.x(75f), controlsTop, m.s(14f), "Anterior",
            onClick = {
                skipped(-1, previousNudge)
                onPrevious()
            },
        ) { translate(left = -previousNudge.value * 4.dp.toPx()) { skipPrevious(iconColor) } }
        val playSize = m.s(30f)
        Box(
            Modifier
                .offset(x = m.x(123f) - playSize / 2, y = controlsTop - playSize / 2)
                .size(playSize)
                .semantics { contentDescription = if (playing) "Pausar" else "Tocar" }
                .pressable(pressedScale = 0.85f, bounce = true) {
                    playButton.tapped()
                    onPlayPause()
                }
                .clip(CircleShape)
                .background(Brush.verticalGradient(theme.playButton)),
            contentAlignment = Alignment.Center,
        ) {
            // play and pause turn into each other
            val morph = animateFloatAsState(
                if (playing) 1f else 0f,
                spring(dampingRatio = 0.74f, stiffness = 420f),
                label = "playPause",
            )
            Glyph(Modifier.size(playSize * 0.5f)) { playPause(theme.playIcon, morph.value) }
        }
        ControlButton(
            m.x(170f), controlsTop, m.s(14f), "Próxima",
            onClick = {
                skipped(1, nextNudge)
                onNext()
            },
        ) { translate(left = nextNudge.value * 4.dp.toPx()) { skipNext(iconColor) } }
        if (shows(WidgetKind.Media, "output")) {
            ControlButton(m.x(212f), controlsTop, m.s(16f), "Saída de áudio", onOutput) { output(iconColor) }
        }
    }
}

@Composable
internal fun ControlButton(
    centerX: Dp,
    centerY: Dp,
    iconSize: Dp,
    description: String,
    onClick: () -> Unit,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) {
    val touch = 40.dp
    Box(
        Modifier
            .offset(x = centerX - touch / 2, y = centerY - touch / 2)
            .size(touch)
            .semantics { contentDescription = description }
            .pressable(pressedScale = 0.85f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(iconSize), draw)
    }
}

// ----------------------------------------------------------------- search

@Composable
fun SearchBar(
    onSearch: () -> Unit,
    onVoice: () -> Unit,
    onLens: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.98f, onClick = onSearch),
        shape = GlassShape.Pill,
        style = GlassStyle.Pill,
        contentAlignment = Alignment.CenterStart,
    ) {
        val logo = shows(WidgetKind.Search, "logo")
        if (logo) {
            Glyph(
                Modifier
                    .padding(start = m.s(31f) - m.s(13.2f))
                    .size(m.s(26.4f)),
            ) { googleG() }
        }
        BasicText(
            "Pesquisar...",
            style = wText(m.s(12.3f).textSize(), theme.textMuted),
            modifier = Modifier.padding(start = if (logo) m.s(63.5f) else m.s(26f)),
        )
        val touch = 44.dp
        if (shows(WidgetKind.Search, "mic")) Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = -(m.s(374.4f - 298f) - touch / 2))
                .size(touch)
                .pressable(pressedScale = 0.85f, onClick = onVoice),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(m.s(17f), m.s(23f))) { googleMic() }
        }
        if (shows(WidgetKind.Search, "lens")) Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = -(m.s(374.4f - 342.6f) - touch / 2))
                .size(touch)
                .pressable(pressedScale = 0.85f, onClick = onLens),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(m.s(23f))) { googleLens() }
        }
    }
}
