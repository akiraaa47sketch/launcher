package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.AgendaEvent
import io.github.akiraaa47sketch.launcher.data.Weather
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.calendar
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pencil
import io.github.akiraaa47sketch.launcher.ui.icons.WeatherArt
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.min

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")

// ----------------------------------------------------------- analog clock

/** An angle (degrees) that ticks to a new value the short way round, with a little overshoot. */
@Composable
private fun rememberTickingAngle(target: Float): State<Float> {
    val angle = remember { Animatable(target) }
    LaunchedEffect(target) {
        val current = angle.value
        val delta = ((target - current) % 360f + 540f) % 360f - 180f
        angle.animateTo(current + delta, spring(dampingRatio = 0.45f, stiffness = 260f))
        angle.snapTo(angle.value % 360f)
    }
    return angle.asState()
}

@Composable
fun AnalogClockWidget(now: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val cal = remember(now / 60_000L) { Calendar.getInstance().apply { timeInMillis = now } }
    val date = remember(now / 60_000L) {
        SimpleDateFormat("EEE d", PtBr).format(Date(now)).replace(".", "").replaceFirstChar { it.titlecase(PtBr) }
    }
    // the hands tick to the new minute like a real clock (a little past it, and back)
    val minutes = cal.get(Calendar.MINUTE)
    val minuteAngle = rememberTickingAngle(minutes * 6f)
    val hourAngle = rememberTickingAngle((cal.get(Calendar.HOUR) + minutes / 60f) * 30f)
    val seconds = shows(WidgetKind.AnalogClock, "seconds")
    val numbers = shows(WidgetKind.AnalogClock, "numbers")
    val ticks = shows(WidgetKind.AnalogClock, "ticks")
    // the seconds go on from the time given, a tick each second
    var elapsed by remember { mutableLongStateOf(0L) }
    if (seconds) {
        val start = remember(now) { SystemClock.elapsedRealtime() }
        LaunchedEffect(now) {
            while (true) {
                elapsed = SystemClock.elapsedRealtime() - start
                delay(1000 - (now + elapsed) % 1000)
            }
        }
    }
    val secondAngle = rememberTickingAngle((((now + elapsed) / 1000) % 60) * 6f)
    val measurer = rememberTextMeasurer(cacheSize = 4)
    val numberStyle = wNumber(wText(13.sp, theme.textPrimary, FontWeight.Medium))
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true, onClick = onClick),
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val dial = min(maxWidth.value, maxHeight.value).dp - m.s(26f)
            Canvas(Modifier.size(dial)) {
                val r = size.minDimension / 2f
                val c = center
                for (i in 0 until 60) {
                    if (!ticks) break
                    val major = i % 5 == 0
                    if (!major && r < 60.dp.toPx()) continue
                    // where a number is, no mark
                    if (numbers && i % 15 == 0) continue
                    rotate(i * 6f, c) {
                        val len = if (major) r * 0.13f else r * 0.05f
                        drawLine(
                            (if (major) theme.textPrimary else theme.textMuted).copy(alpha = if (major) 0.9f else 0.45f),
                            Offset(c.x, c.y - r + r * 0.04f), Offset(c.x, c.y - r + r * 0.04f + len),
                            strokeWidth = if (major) r * 0.035f else r * 0.018f, cap = StrokeCap.Round,
                        )
                    }
                }
                if (numbers) {
                    val size = r * 0.24f
                    listOf(0 to "12", 15 to "3", 30 to "6", 45 to "9").forEach { (minute, text) ->
                        val layout = measurer.measure(text, numberStyle.copy(fontSize = (size / density / fontScale).sp))
                        val a = Math.toRadians(minute * 6.0 - 90.0)
                        val at = Offset(
                            c.x + (r * 0.76f * kotlin.math.cos(a)).toFloat() - layout.size.width / 2f,
                            c.y + (r * 0.76f * kotlin.math.sin(a)).toFloat() - layout.size.height / 2f,
                        )
                        drawText(layout, topLeft = at)
                    }
                }
                rotate(hourAngle.value, c) {
                    drawLine(
                        theme.textPrimary, c, Offset(c.x, c.y - r * 0.5f),
                        strokeWidth = r * 0.075f, cap = StrokeCap.Round,
                    )
                }
                rotate(minuteAngle.value, c) {
                    drawLine(
                        theme.lavender, Offset(c.x, c.y + r * 0.1f), Offset(c.x, c.y - r * 0.76f),
                        strokeWidth = r * 0.045f, cap = StrokeCap.Round,
                    )
                }
                if (seconds) {
                    rotate(secondAngle.value, c) {
                        drawLine(
                            theme.violetLight, Offset(c.x, c.y + r * 0.16f), Offset(c.x, c.y - r * 0.84f),
                            strokeWidth = r * 0.02f, cap = StrokeCap.Round,
                        )
                    }
                }
                drawCircle(theme.violetLight, r * 0.07f, c)
                drawCircle(theme.playIcon, r * 0.03f, c)
            }
            if (shows(WidgetKind.AnalogClock, "date")) {
                BasicText(
                    date,
                    style = wText(m.s(11.5f).textSize(), theme.textSecondary, FontWeight.Medium),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = dial * (if (numbers) 0.3f else 0.42f)),
                )
            }
        }
    }
}

// ----------------------------------------------------------------- agenda

private fun dayLabel(event: AgendaEvent, now: Long): String {
    val zone = if (event.allDay) TimeZone.getTimeZone("UTC") else TimeZone.getDefault()
    val day = Calendar.getInstance(zone).apply { timeInMillis = event.begin }
    val today = Calendar.getInstance().apply { timeInMillis = now }
    fun dayNumber(c: Calendar) = c.get(Calendar.YEAR) * 400 + c.get(Calendar.DAY_OF_YEAR)
    val diff = dayNumber(day) - dayNumber(today)
    val name = when {
        diff <= 0 -> "Hoje"
        diff == 1 -> "Amanhã"
        else -> SimpleDateFormat("EEE d", PtBr).apply { timeZone = zone }.format(Date(event.begin))
            .replace(".", "").replaceFirstChar { it.titlecase(PtBr) }
    }
    if (event.allDay) return name
    val time = SimpleDateFormat("HH:mm", PtBr).format(Date(event.begin))
    return "$name $time"
}

@Composable
fun AgendaWidget(
    events: List<AgendaEvent>?,
    hasPermission: Boolean,
    now: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val k = LocalWidgetLook.current.textScale
    val dots = shows(WidgetKind.Agenda, "dots")
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true, onClick = onClick),
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = m.s(20f), vertical = m.s(16f))) {
            val lineHeight = m.s(22f) * k
            val header = if (shows(WidgetKind.Agenda, "header")) m.s(30f) else 0.dp
            val lines = floor(((maxHeight - header) / lineHeight)).toInt().coerceAtLeast(0)
            Column(Modifier.fillMaxSize()) {
                if (header > 0.dp) Row(Modifier.fillMaxWidth().height(header), verticalAlignment = Alignment.Top) {
                    Glyph(Modifier.size(m.s(18f))) { calendar(theme.icon) }
                    Spacer(Modifier.width(m.s(8f)))
                    BasicText("Agenda", style = wText(m.s(14f).textSize(), theme.textPrimary, FontWeight.Medium))
                    Spacer(Modifier.weight(1f))
                    BasicText(
                        SimpleDateFormat("d 'de' MMM", PtBr).format(Date(now)).replace(".", ""),
                        style = wText(m.s(12f).textSize(), theme.textMuted),
                    )
                }
                val message = when {
                    !hasPermission -> "Toque para mostrar os eventos do calendário"
                    events == null -> "Carregando…"
                    events.isEmpty() -> "Nenhum evento nos próximos 7 dias"
                    else -> null
                }
                if (message != null) {
                    BasicText(message, style = wText((m.s(12.5f) * k).textSize(), theme.textSecondary))
                } else {
                    events.orEmpty().take(lines).forEach { event ->
                        Row(Modifier.fillMaxWidth().height(lineHeight), verticalAlignment = Alignment.CenterVertically) {
                            if (dots) {
                                Box(
                                    Modifier
                                        .size(m.s(6f))
                                        .padding(0.dp),
                                ) {
                                    Canvas(Modifier.fillMaxSize()) { drawCircle(theme.violetLight) }
                                }
                                Spacer(Modifier.width(m.s(9f)))
                            }
                            BasicText(
                                dayLabel(event, now),
                                style = wText((m.s(12f) * k).textSize(), theme.textSecondary),
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(m.s(10f)))
                            BasicText(
                                event.title,
                                style = wText((m.s(12.5f) * k).textSize(), theme.textPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------------- forecast

@Composable
fun ForecastWidget(weather: Weather?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true, onClick = onClick),
        shape = GlassShape(m.s(28f)),
        style = GlassStyle.Card,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = m.s(10f), vertical = m.s(12f))) {
            val days = weather?.days.orEmpty()
            if (days.isEmpty()) {
                BasicText(
                    if (weather == null) "Atualizando…" else "Previsão indisponível",
                    style = wText(m.s(12.5f).textSize(), theme.textSecondary),
                    modifier = Modifier.align(Alignment.Center),
                )
                return@BoxWithConstraints
            }
            val count = (maxWidth / m.s(62f)).toInt().coerceIn(1, days.size)
            val art = min(m.s(46f).value, (maxHeight - m.s(56f)).value.coerceAtLeast(m.s(20f).value)).dp
            val showArt = shows(WidgetKind.Forecast, "art")
            val showMin = shows(WidgetKind.Forecast, "min")
            val numbers = wNumber(wText(m.s(if (showArt) 12f else 16f).textSize(), theme.textPrimary, if (showArt) FontWeight.Normal else FontWeight.Medium))
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly) {
                days.take(count).forEachIndexed { i, day ->
                    Column(
                        Modifier.fillMaxHeight().weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val name = if (i == 0) "Hoje" else runCatching {
                            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day.date)!!
                            SimpleDateFormat("EEE", PtBr).format(d).replace(".", "").replaceFirstChar { it.titlecase(PtBr) }
                        }.getOrDefault(day.date)
                        BasicText(
                            name,
                            style = wText(m.s(12f).textSize(), if (i == 0) theme.textPrimary else theme.textSecondary, FontWeight.Medium),
                        )
                        if (showArt) WeatherArt(kind = day.kind, isDay = true, modifier = Modifier.size(art, art * 0.77f))
                        BasicText(
                            if (showMin) "${day.max}° ${day.min}°" else "${day.max}°",
                            style = numbers.copy(textAlign = TextAlign.Center),
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------- note

@Composable
fun NoteWidget(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    WidgetCard(
        modifier = modifier.pressable(pressedScale = 0.97f, bounce = true, onClick = onClick),
        shape = GlassShape(m.s(26f)),
        style = GlassStyle.Card,
    ) {
        val center = shows(WidgetKind.Note, "center")
        val k = LocalWidgetLook.current.textScale
        Column(
            Modifier.fillMaxSize().padding(horizontal = m.s(18f), vertical = m.s(16f)),
            horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = if (center) Arrangement.Center else Arrangement.Top,
        ) {
            if (shows(WidgetKind.Note, "icon")) {
                Glyph(Modifier.size(m.s(18f))) { pencil(theme.icon) }
                Spacer(Modifier.height(m.s(8f)))
            }
            BasicText(
                text.ifBlank { "Toque para escrever uma nota" },
                style = wText(
                    (m.s(13.5f) * k).textSize(),
                    if (text.isBlank()) theme.textMuted else theme.textPrimary,
                ).copy(textAlign = if (center) TextAlign.Center else TextAlign.Start),
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
