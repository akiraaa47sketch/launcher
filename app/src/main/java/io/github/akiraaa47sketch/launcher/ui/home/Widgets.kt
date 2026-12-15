package io.github.akiraaa47sketch.launcher.ui.home

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pause
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.phone
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pin
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.play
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
    GlassBox(
        modifier = modifier.pressable(pressedScale = 0.98f, onClick = onClock),
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        TextAt(texts.weekday, textStyle(m.s(15.6f).textSize(), theme.textSecondary), m.s(29.3f), m.y(46.8f))
        TextAt(texts.time, gradientStyle(m.s(61.6f).textSize(), FontWeight.Medium, theme), m.s(27.6f), m.y(107f))
        TextAt(texts.date, textStyle(m.s(11.9f).textSize(), theme.textPrimary), m.s(29.3f), m.y(132f))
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
            TextAt(
                calendarText(calendar), textStyle(m.s(11.9f).textSize(), theme.textSecondary),
                start = m.s(49.6f), baseline = m.y(22.6f), end = m.x(10f),
            )
        }
    }
}

// ---------------------------------------------------------------- weather

@Composable
fun WeatherWidget(weather: Weather?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    GlassBox(
        modifier = modifier.pressable(pressedScale = 0.98f, onClick = onClick),
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        WeatherArt(
            kind = weather?.kind ?: WeatherKind.PartlyCloudy,
            isDay = weather?.isDay ?: false,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = m.y(24f), end = m.s(13f))
                .size(m.s(74f), m.s(57f)),
        )
        TextAt(
            weather?.let { "${it.temperature}°" } ?: "--°",
            gradientStyle(m.s(44.5f).textSize(), FontWeight.Normal, theme),
            m.s(16f), m.y(119f),
        )
        TextAt(
            weather?.description ?: "Atualizando…", textStyle(m.s(11.3f).textSize(), theme.textSecondary),
            m.s(17.6f), m.y(141.7f), end = m.x(8f),
        )
        Glyph(
            Modifier
                .padding(start = m.s(18.8f), top = m.y(151f))
                .size(m.s(12.5f)),
        ) { pin(theme.icon) }
        TextAt(
            weather?.city ?: "—", textStyle(m.s(10.4f).textSize(), theme.textPrimary),
            m.s(32.5f), m.y(160.2f), end = m.x(8f),
        )
        Box(
            Modifier
                .padding(start = m.s(17f), end = m.s(17f), top = m.y(171f))
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(listOf(theme.divider, theme.divider, theme.divider.copy(alpha = 0.08f))),
                ),
        )
        val small = textStyle(m.s(14f).textSize(), theme.textPrimary)
        Glyph(
            Modifier
                .padding(start = m.s(15.6f), top = m.y(180.4f))
                .size(m.s(12f)),
        ) { arrowUp(theme.textPrimary) }
        TextAt(weather?.let { "${it.max}°" } ?: "--°", small, m.s(31.3f), m.y(191f))
        Glyph(
            Modifier
                .padding(start = m.s(59.4f), top = m.y(180.4f))
                .size(m.s(12f)),
        ) { arrowDown(theme.textPrimary) }
        TextAt(weather?.let { "${it.min}°" } ?: "--°", small, m.s(74.5f), m.y(191f))
    }
}

// ---------------------------------------------------------------- battery

@Composable
fun BatteryWidget(battery: BatteryInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    GlassBox(
        modifier = modifier.pressable(pressedScale = 0.97f, onClick = onClick),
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
            val sweep = 360f * battery.level.coerceIn(0, 100) / 100f
            drawArc(
                Brush.linearGradient(
                    theme.ring,
                    start = Offset(size.width, 0f), end = Offset(0f, size.height),
                ),
                -90f, sweep, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
        Glyph(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = m.y(34.9f))
                .size(m.s(17.6f), m.s(29f)),
        ) { phone(theme.lavender, battery.charging) }
        TextAt(
            "${battery.level}%",
            textStyle(m.s(27.2f).textSize(), theme.textPrimary).copy(textAlign = TextAlign.Center),
            0.dp, m.y(116.9f), align = Alignment.TopCenter,
        )
        TextAt(
            if (battery.charging) "Carregando" else "Bateria",
            textStyle(m.s(11.8f).textSize(), theme.textSecondary).copy(textAlign = TextAlign.Center),
            0.dp, m.y(132.5f), align = Alignment.TopCenter,
        )
    }
}

// ------------------------------------------------------------------ media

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
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    if (liveProgress) {
        LaunchedEffect(media.isPlaying, media.updatedAt) {
            while (media.isPlaying) {
                now = SystemClock.elapsedRealtime()
                delay(500)
            }
        }
    }
    val progress = when {
        media.duration <= 0 -> 0f
        liveProgress -> (media.positionAt(now).toFloat() / media.duration).coerceIn(0f, 1f)
        else -> media.progress
    }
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
    GlassBox(
        modifier = modifier.pressable(pressedScale = 0.98f) { if (!media.hasAccess) onGrantAccess() else onOpen() },
        shape = GlassShape(m.s(26f)),
        style = GlassStyle.Card,
    ) {
        // album art
        Box(
            Modifier
                .padding(start = m.s(20.8f), top = m.y(22f))
                .size(m.s(70.4f))
                .clip(RoundedCornerShape(m.s(9f)))
                .background(Brush.linearGradient(theme.albumPlaceholder)),
            contentAlignment = Alignment.Center,
        ) {
            if (media.art != null) {
                Image(
                    media.art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                    alpha = if (media.remembered) 0.75f else 1f,
                )
            } else {
                Glyph(Modifier.size(m.s(30f))) { note(theme.lavender.copy(alpha = 0.75f)) }
            }
        }
        // source app badge
        val badge = m.s(20.3f)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = m.s(25.3f) - badge / 2, top = m.y(23.7f) - badge / 2)
                .size(badge)
                .clip(CircleShape)
                .background(theme.badge),
        ) {
            val pkg = media.packageName
            if (pkg != null) {
                PackageIconImage(pkg, badge, colorFilter = theme.badgeTint)
            } else {
                Box(Modifier.fillMaxSize().background(theme.violet), contentAlignment = Alignment.Center) {
                    Glyph(Modifier.size(badge * 0.6f)) { note(theme.playIcon) }
                }
            }
        }
        TextAt(
            title, textStyle(m.s(12.9f).textSize(), theme.textPrimary, FontWeight.Medium),
            m.s(103.9f), m.y(53.8f), end = m.x(14f),
        )
        TextAt(
            subtitle, textStyle(m.s(12.2f).textSize(), theme.textMuted),
            m.s(103.9f), m.y(69f), end = m.x(14f),
        )
        // progress
        Canvas(
            Modifier
                .padding(start = m.s(20.8f), end = m.s(15.8f), top = m.y(96.6f))
                .fillMaxWidth()
                .height(m.s(2.6f)),
        ) {
            val h = size.height
            drawLine(theme.track, Offset(h / 2, h / 2), Offset(size.width - h / 2, h / 2), h, StrokeCap.Round)
            if (progress > 0f) {
                val end = (size.width - h) * progress + h / 2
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
        ControlButton(m.x(31.8f), controlsTop, m.s(15.5f), onShuffle) {
            shuffle(if (media.shuffle) theme.violetLight else iconColor)
        }
        ControlButton(m.x(75f), controlsTop, m.s(14f), onPrevious) { skipPrevious(iconColor) }
        val playSize = m.s(30f)
        Box(
            Modifier
                .offset(x = m.x(123f) - playSize / 2, y = controlsTop - playSize / 2)
                .size(playSize)
                .pressable(pressedScale = 0.88f, onClick = onPlayPause)
                .clip(CircleShape)
                .background(Brush.verticalGradient(theme.playButton)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(playSize * 0.5f)) {
                if (media.isPlaying) pause(theme.playIcon) else play(theme.playIcon)
            }
        }
        ControlButton(m.x(170f), controlsTop, m.s(14f), onNext) { skipNext(iconColor) }
        ControlButton(m.x(212f), controlsTop, m.s(16f), onOutput) { output(iconColor) }
    }
}

@Composable
private fun ControlButton(
    centerX: Dp,
    centerY: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) {
    val touch = 40.dp
    Box(
        Modifier
            .offset(x = centerX - touch / 2, y = centerY - touch / 2)
            .size(touch)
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
    GlassBox(
        modifier = modifier.pressable(pressedScale = 0.98f, onClick = onSearch),
        shape = GlassShape.Pill,
        style = GlassStyle.Pill,
        contentAlignment = Alignment.CenterStart,
    ) {
        Glyph(
            Modifier
                .padding(start = m.s(31f) - m.s(13.2f))
                .size(m.s(26.4f)),
        ) { googleG() }
        BasicText(
            "Pesquisar...",
            style = textStyle(m.s(12.3f).textSize(), theme.textMuted),
            modifier = Modifier.padding(start = m.s(63.5f)),
        )
        val touch = 44.dp
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = -(m.s(374.4f - 298f) - touch / 2))
                .size(touch)
                .pressable(pressedScale = 0.85f, onClick = onVoice),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(m.s(17f), m.s(23f))) { googleMic() }
        }
        Box(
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
