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
import io.github.akiraaa47sketch.launcher.ui.theme.Palette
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
 * [uy] vertically and for sizes.
 */
@Immutable
data class Metrics(val ux: Float, val uy: Float) {
    fun x(v: Float): Dp = (v * ux).dp
    fun y(v: Float): Dp = (v * uy).dp
    fun s(v: Float): Dp = (v * uy).dp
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
private fun gradientStyle(size: androidx.compose.ui.unit.TextUnit, weight: FontWeight, colors: List<Color>) =
    TextStyle(
        brush = Brush.linearGradient(colors),
        fontFamily = Roboto,
        fontWeight = weight,
        fontSize = size,
        letterSpacing = (-0.03).em,
        shadow = Shadow(Color(0x66140728), Offset(0f, 3f), 10f),
    )

private val BigDigits = listOf(Color(0xFFFDFBFF), Color(0xFFE6DAFC), Color(0xFFC2A9F1))

/** Places a text so its first baseline is [baseline] below the top of the parent. */
@Composable
private fun BoxScope.TextAt(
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
    val texts = remember(now / 60_000L, is24h) { clockTexts(now, is24h) }
    GlassBox(
        modifier = modifier.pressable(pressedScale = 0.98f, onClick = onClock),
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        TextAt(texts.weekday, textStyle(m.s(15.6f).textSize(), Palette.TextSecondary), m.x(29.3f), m.y(46.8f))
        TextAt(texts.time, gradientStyle(m.s(61.6f).textSize(), FontWeight.Medium, BigDigits), m.x(27.6f), m.y(107f))
        TextAt(texts.date, textStyle(m.s(11.9f).textSize(), Palette.TextPrimary), m.x(29.3f), m.y(132f))
        Box(
            Modifier
                .padding(start = m.x(20.8f), top = m.y(149.6f))
                .width(m.x(136f))
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(listOf(Palette.Divider, Palette.Divider, Palette.Divider.copy(alpha = 0.1f))),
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
                    .padding(start = m.x(20f), top = m.y(7.4f))
                    .size(m.s(20.6f)),
            ) { calendar(Palette.Icon) }
            TextAt(
                calendarText(calendar), textStyle(m.s(11.9f).textSize(), Palette.TextSecondary),
                start = m.x(49.6f), baseline = m.y(22.6f), end = m.x(10f),
            )
        }
    }
}

// ---------------------------------------------------------------- weather

@Composable
fun WeatherWidget(weather: Weather?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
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
                .padding(top = m.y(24f), end = m.x(13f))
                .size(m.s(74f), m.s(57f)),
        )
        TextAt(
            weather?.let { "${it.temperature}°" } ?: "--°",
            gradientStyle(m.s(44.5f).textSize(), FontWeight.Normal, BigDigits),
            m.x(16f), m.y(119f),
        )
        TextAt(
            weather?.description ?: "Atualizando…", textStyle(m.s(11.3f).textSize(), Palette.TextSecondary),
            m.x(17.6f), m.y(141.7f), end = m.x(8f),
        )
        Glyph(
            Modifier
                .padding(start = m.x(18.8f), top = m.y(151f))
                .size(m.s(12.5f)),
        ) { pin(Palette.Icon) }
        TextAt(
            weather?.city ?: "—", textStyle(m.s(10.4f).textSize(), Palette.TextPrimary),
            m.x(32.5f), m.y(160.2f), end = m.x(8f),
        )
        Box(
            Modifier
                .padding(start = m.x(17f), end = m.x(17f), top = m.y(171f))
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(listOf(Palette.Divider, Palette.Divider, Palette.Divider.copy(alpha = 0.08f))),
                ),
        )
        val small = textStyle(m.s(14f).textSize(), Palette.TextPrimary)
        Glyph(
            Modifier
                .padding(start = m.x(15.6f), top = m.y(180.4f))
                .size(m.s(12f)),
        ) { arrowUp(Palette.TextPrimary) }
        TextAt(weather?.let { "${it.max}°" } ?: "--°", small, m.x(31.3f), m.y(191f))
        Glyph(
            Modifier
                .padding(start = m.x(59.4f), top = m.y(180.4f))
                .size(m.s(12f)),
        ) { arrowDown(Palette.TextPrimary) }
        TextAt(weather?.let { "${it.min}°" } ?: "--°", small, m.x(74.5f), m.y(191f))
    }
}

// ---------------------------------------------------------------- battery

@Composable
fun BatteryWidget(battery: BatteryInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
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
            drawArc(Palette.Track, 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
            val sweep = 360f * battery.level.coerceIn(0, 100) / 100f
            drawArc(
                Brush.linearGradient(
                    listOf(Color(0xFFA47CFA), Color(0xFF8A57F3), Color(0xFF7B45EE)),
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
        ) { phone(Palette.Lavender, battery.charging) }
        TextAt(
            "${battery.level}%",
            textStyle(m.s(27.2f).textSize(), Palette.TextPrimary).copy(textAlign = TextAlign.Center),
            0.dp, m.y(116.9f), align = Alignment.TopCenter,
        )
        TextAt(
            if (battery.charging) "Carregando" else "Bateria",
            textStyle(m.s(11.8f).textSize(), Palette.TextSecondary).copy(textAlign = TextAlign.Center),
            0.dp, m.y(132.5f), align = Alignment.TopCenter,
        )
    }
}

// ------------------------------------------------------------------ media

/** Turns any app icon into the purple badge of the reference (Spotify → violet disc). */
val VioletTint: ColorFilter = run {
    val dark = floatArrayOf(40f, 14f, 90f)
    val bright = floatArrayOf(169f, 75f, 255f)
    val gain = 1.65f
    val luma = floatArrayOf(0.299f, 0.587f, 0.114f)
    val values = FloatArray(20)
    for (c in 0..2) {
        val k = gain * (bright[c] - dark[c]) / 255f
        values[c * 5 + 0] = luma[0] * k
        values[c * 5 + 1] = luma[1] * k
        values[c * 5 + 2] = luma[2] * k
        values[c * 5 + 4] = dark[c]
    }
    values[18] = 1f
    ColorFilter.colorMatrix(ColorMatrix(values))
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
                .padding(start = m.x(20.8f), top = m.y(22f))
                .size(m.s(70.4f))
                .clip(RoundedCornerShape(m.s(9f)))
                .background(Brush.linearGradient(listOf(Color(0xFF3B1E73), Color(0xFF160B2C)))),
            contentAlignment = Alignment.Center,
        ) {
            if (media.art != null) {
                Image(media.art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Glyph(Modifier.size(m.s(30f))) { note(Palette.Lavender.copy(alpha = 0.75f)) }
            }
        }
        // source app badge
        val badge = m.s(20.3f)
        Box(
            Modifier
                .padding(start = m.x(213f) - badge / 2, top = m.y(23.7f) - badge / 2)
                .size(badge)
                .clip(CircleShape)
                .background(Color(0xFF9A4EF2)),
        ) {
            val pkg = media.packageName
            if (pkg != null) {
                PackageIconImage(pkg, badge, colorFilter = VioletTint)
            } else {
                Box(Modifier.fillMaxSize().background(Palette.Violet), contentAlignment = Alignment.Center) {
                    Glyph(Modifier.size(badge * 0.6f)) { note(Color(0xFF1C0B3A)) }
                }
            }
        }
        TextAt(
            title, textStyle(m.s(12.9f).textSize(), Palette.TextPrimary, FontWeight.Medium),
            m.x(103.9f), m.y(53.8f), end = m.x(14f),
        )
        TextAt(
            subtitle, textStyle(m.s(12.2f).textSize(), Palette.TextMuted),
            m.x(103.9f), m.y(69f), end = m.x(14f),
        )
        // progress
        Canvas(
            Modifier
                .padding(start = m.x(20.8f), end = m.x(15.8f), top = m.y(96.6f))
                .fillMaxWidth()
                .height(m.s(2.6f)),
        ) {
            val h = size.height
            drawLine(Palette.Track, Offset(h / 2, h / 2), Offset(size.width - h / 2, h / 2), h, StrokeCap.Round)
            if (progress > 0f) {
                val end = (size.width - h) * progress + h / 2
                drawLine(
                    Brush.horizontalGradient(listOf(Color(0xFF9A6BF7), Color(0xFFC9B0FB))),
                    Offset(h / 2, h / 2), Offset(end, h / 2), h, StrokeCap.Round,
                )
            }
        }
        // controls
        val controlsTop = m.y(123.4f)
        val dim = if (media.active || !media.hasAccess) 1f else 0.85f
        val iconColor = Palette.Icon.copy(alpha = dim)
        ControlButton(m.x(31.8f), controlsTop, m.s(15.5f), onShuffle) {
            shuffle(if (media.shuffle) Palette.VioletLight else iconColor)
        }
        ControlButton(m.x(75f), controlsTop, m.s(14f), onPrevious) { skipPrevious(iconColor) }
        val playSize = m.s(30f)
        Box(
            Modifier
                .offset(x = m.x(123f) - playSize / 2, y = controlsTop - playSize / 2)
                .size(playSize)
                .pressable(pressedScale = 0.88f, onClick = onPlayPause)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFE2D4FA), Color(0xFFBFA5E6)))),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(playSize * 0.5f)) {
                if (media.isPlaying) pause(Color(0xFF1A0E33)) else play(Color(0xFF1A0E33))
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
    GlassBox(
        modifier = modifier.pressable(pressedScale = 0.98f, onClick = onSearch),
        shape = GlassShape.Pill,
        style = GlassStyle.Pill,
        contentAlignment = Alignment.CenterStart,
    ) {
        Glyph(
            Modifier
                .padding(start = m.x(31f) - m.s(13.2f))
                .size(m.s(26.4f)),
        ) { googleG() }
        BasicText(
            "Pesquisar...",
            style = textStyle(m.s(12.3f).textSize(), Palette.TextMuted),
            modifier = Modifier.padding(start = m.x(63.5f)),
        )
        val touch = 44.dp
        Box(
            Modifier
                .offset(x = m.x(298f) - touch / 2)
                .size(touch)
                .pressable(pressedScale = 0.85f, onClick = onVoice),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(m.s(17f), m.s(23f))) { googleMic() }
        }
        Box(
            Modifier
                .offset(x = m.x(342.6f) - touch / 2)
                .size(touch)
                .pressable(pressedScale = 0.85f, onClick = onLens),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(m.s(23f))) { googleLens() }
        }
    }
}
