package io.github.akiraaa47sketch.launcher.ui.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.data.QuickState
import io.github.akiraaa47sketch.launcher.data.Ringer
import io.github.akiraaa47sketch.launcher.island.Notice
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBody
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.home.BatteryInfo
import io.github.akiraaa47sketch.launcher.ui.home.clockTexts
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.airplane
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.battery
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.bell
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.bluetooth
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.chevronUp
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.flashlight
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.gear
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.moon
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.playPause
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.rotate
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.signal
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipNext
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipPrevious
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.speaker
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.sun
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.vibrate
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.wifi
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sign

/** The switches of the control center. */
enum class QuickTile(val title: String) {
    Wifi("Wi‑Fi"),
    Data("Dados móveis"),
    Bluetooth("Bluetooth"),
    Airplane("Modo avião"),
    Torch("Lanterna"),
    DoNotDisturb("Não perturbe"),
    Ringer("Som"),
    Rotation("Rotação"),
}

/** What the control center shows. */
@Immutable
data class ControlCenterData(
    val now: Long = 0L,
    val is24h: Boolean = true,
    val battery: BatteryInfo = BatteryInfo(100, false),
    val quick: QuickState = QuickState(),
    val media: MediaState = MediaState(),
    val notices: List<Notice> = emptyList(),
    /** The notification access is given (the notifications can be listed). */
    val hasAccess: Boolean = false,
)

/** Everything the control center can ask for. */
interface ControlCenterActions {
    /** The finger pulls the open panel [dy] px (negative: up, closing it). */
    fun dragBy(dy: Float) {}

    /** ...and lets it go at [velocity] px/s. */
    fun dragEnd(velocity: Float) {}
    fun close() {}
    fun tile(tile: QuickTile) {}

    /** A long press: the system's page of that setting. */
    fun tileSettings(tile: QuickTile) {}
    fun brightness(value: Float) {}
    fun autoBrightness() {}

    /** The media volume (0..1) now. */
    fun volume(): Float = 0.5f

    /** Sets the media volume; returns what it got to. */
    fun setVolume(value: Float): Float = value
    fun openSettings() {}
    fun systemShade() {}
    fun openNotice(notice: Notice) {}
    fun dismissNotice(notice: Notice) {}
    fun clearAll() {}
    fun grantAccess() {}
    fun mediaPlayPause() {}
    fun mediaNext() {}
    fun mediaPrevious() {}
    fun mediaOpen() {}

    /** The finger pulls the full control center [dy] px (positive: opening it). */
    fun fullDragBy(dy: Float) {}

    /** ...and lets it go at [velocity] px/s. */
    fun fullDragEnd(velocity: Float) {}

    /** From the full control center back to the notifications. */
    fun closeFull() {}

    /** A shortcut of the full control center. */
    fun shortcut(shortcut: PanelShortcut) {}

    /** Starts a timer of [minutes] in the clock app. */
    fun startTimer(minutes: Int) {}
}

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")

/** The glass of the cards of the control center (more solid as the panel is). */
internal val LocalPanelGlass = staticCompositionLocalOf { panelGlass(0.6f) }

/**
 * The glass of the cards for an [opacity] of the panel (0..1): from the glass of the
 * home screen's cards, clear, to a dark glass that hides the wallpaper behind it.
 */
private fun panelGlass(opacity: Float): GlassStyle {
    val o = opacity.coerceIn(0f, 1f)
    val card = GlassStyle.Card
    return card.copy(
        tint = lerp(Color(0xFF3A2C5C), Color(0xFF130C21), o).copy(alpha = 0.22f + 0.66f * o),
        // the light of the wallpaper on the edges fades too: it is what shows through most
        litRim = card.litRim * (1f - 0.55f * o),
        bevelAlpha = card.bevelAlpha * (1f - 0.6f * o),
        topLight = card.topLight * (1f - 0.5f * o),
        solid = Color(0xFF1C1530).copy(alpha = 0.94f + 0.05f * o),
    )
}

/**
 * What darkens the home screen behind the control center: more as the panel is more
 * solid ([opacity], 0..1), and as it comes down ([progress]).
 */
@Composable
fun ControlCenterBackdrop(
    opacity: Float,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    /** The full control center (0..1) darkens it a little more. */
    full: () -> Float = { 0f },
) {
    val color = Color(0xFF07040D).copy(alpha = 0.25f + 0.7f * opacity.coerceIn(0f, 1f))
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress().coerceIn(0f, 1f) }
            .background(color)
            .drawBehind { drawRect(Color.Black.copy(alpha = 0.22f * full().coerceIn(0f, 1f))) },
    )
}

/**
 * The control center and the notifications, pulled down over the home screen: it
 * follows [progress] (0 closed, 1 open), comes down from the top and fades in.
 */
@Composable
fun ControlCenter(
    data: ControlCenterData,
    actions: ControlCenterActions,
    progress: () -> Float,
    topInset: Dp,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
    /** How solid the cards are (0..1); see [ControlCenterBackdrop]. */
    opacity: Float = 0.6f,
    /** The full control center, pulled down over the notifications: 0 hidden .. 1 open. */
    full: () -> Float = { 0f },
) {
    val glass = remember(opacity) { panelGlass(opacity) }
    val fullShown by remember { derivedStateOf { full() > 0f } }
    // under the full control center the notifications are out of reach
    val covered by remember { derivedStateOf { full() >= 0.5f } }
    // the clearest quarter of the setting also takes the body of the glass away
    GlassBody(0.5f * (opacity / 0.25f).coerceIn(0f, 1f)) {
        CompositionLocalProvider(LocalPanelGlass provides glass) {
            Box(modifier.fillMaxSize()) {
                ControlCenterContent(
                    data, actions, progress, full, topInset, bottomInset,
                    if (covered) Modifier.clearAndSetSemantics { } else Modifier,
                )
                if (fullShown) {
                    FullControlCenter(
                        data, actions, full, topInset, bottomInset,
                        Modifier.graphicsLayer { alpha = progress().coerceIn(0f, 1f) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlCenterContent(
    data: ControlCenterData,
    actions: ControlCenterActions,
    progress: () -> Float,
    full: () -> Float,
    topInset: Dp,
    bottomInset: Dp,
    modifier: Modifier,
) {
    val theme = LocalTheme.current
    val density = LocalDensity.current
    val current by rememberUpdatedState(actions)
    val scroll = rememberScrollState()
    // pulling up past the end of the list closes the panel; pulling down again opens it back
    val closing = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (progress() < 1f && available.y > 0f) {
                    current.dragBy(available.y)
                    return Offset(0f, available.y)
                }
                // the full control center pulled part of the way: the finger moves it, not the list
                if (full() > 0f && available.y != 0f) {
                    current.fullDragBy(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y < 0f) {
                    current.dragBy(available.y)
                    return Offset(0f, available.y)
                }
                // pulled down once more at the top: the full control center comes
                if (available.y > 0f && progress() >= 1f) {
                    current.fullDragBy(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (progress() < 1f) {
                    current.dragEnd(available.y)
                    return available
                }
                if (full() > 0f) {
                    current.fullDragEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progress()
                alpha = p.coerceIn(0f, 1f)
                translationY = -(1f - p) * with(density) { 56.dp.toPx() }
                val s = 0.96f + 0.04f * p
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .underFull(full)
            // a tap on the empty part closes it
            .pointerInput(Unit) { detectTapGestures { current.close() } },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .nestedScroll(closing)
                .verticalScroll(scroll)
                .padding(top = topInset + 14.dp, bottom = bottomInset + 18.dp, start = 14.dp, end = 14.dp),
        ) {
            Header(data, actions)
            Spacer(Modifier.height(14.dp))
            Tiles(data.quick, actions)
            Spacer(Modifier.height(12.dp))
            Sliders(data.quick, actions)
            if (data.media.hasAccess && (data.media.active || data.media.remembered)) {
                Spacer(Modifier.height(12.dp))
                MediaCard(data.media, actions)
            }
            Spacer(Modifier.height(20.dp))
            Notifications(data, actions)
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Pill("Barra do Android", onClick = actions::systemShade)
            }
            Spacer(Modifier.height(10.dp))
            // a handle: drag it up (or swipe up anywhere at the end) to close
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .semantics { contentDescription = "Fechar" }
                    .pointerInput(Unit) {
                        val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = { tracker.resetTracking() },
                            onDragEnd = { current.dragEnd(tracker.calculateVelocity().y) },
                            onDragCancel = { current.dragEnd(0f) },
                        ) { change, dy ->
                            change.consume()
                            tracker.addPosition(change.uptimeMillis, change.position)
                            current.dragBy(dy)
                        }
                    }
                    .pressable(pressedScale = 0.9f, onClick = actions::close),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(Modifier.size(22.dp)) { chevronUp(theme.textMuted) }
            }
        }
    }
}

// ------------------------------------------------------------------ header

@Composable
private fun Header(data: ControlCenterData, actions: ControlCenterActions) {
    val theme = LocalTheme.current
    val texts = remember(data.now / 60_000L, data.is24h) { clockTexts(data.now, data.is24h) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            BasicText(texts.time, style = textStyle(40.dp.textSize(), theme.textPrimary, FontWeight.Light))
            BasicText("${texts.weekday}, ${texts.date}", style = textStyle(14.dp.textSize(), theme.textSecondary))
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(Modifier.size(20.dp)) {
                battery(theme.textPrimary, data.battery.level / 100f, if (data.battery.charging) Color(0xFF6EE7A8) else theme.textPrimary)
            }
            Spacer(Modifier.width(6.dp))
            BasicText("${data.battery.level}%", style = textStyle(13.dp.textSize(), theme.textPrimary, FontWeight.Medium))
        }
        Spacer(Modifier.width(8.dp))
        RoundButton(40.dp, "Configurações do Android", onClick = actions::openSettings) { gear(theme.textPrimary) }
    }
}

@Composable
private fun RoundButton(size: Dp, description: String, onClick: () -> Unit, draw: DrawScope.() -> Unit) {
    Box(
        Modifier
            .size(size)
            .semantics { contentDescription = description }
            .pressable(pressedScale = 0.88f, onClick = onClick)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(size * 0.5f), draw)
    }
}

@Composable
private fun Pill(text: String, onClick: () -> Unit) {
    val theme = LocalTheme.current
    Box(
        Modifier
            .pressable(pressedScale = 0.95f, onClick = onClick)
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        BasicText(text, style = textStyle(13.dp.textSize(), theme.textPrimary, FontWeight.Medium))
    }
}

// ------------------------------------------------------------------- tiles

@Composable
private fun Tiles(quick: QuickState, actions: ControlCenterActions) {
    val tiles = QuickTile.entries.filter { it != QuickTile.Torch || quick.hasTorch }
    GlassBox(Modifier.fillMaxWidth(), shape = GlassShape(30.dp), style = LocalPanelGlass.current) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 6.dp)) {
            tiles.chunked(4).forEachIndexed { row, line ->
                if (row > 0) Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    line.forEach { tile ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { Tile(tile, quick, actions) }
                    }
                    repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Tile(tile: QuickTile, quick: QuickState, actions: ControlCenterActions) {
    val theme = LocalTheme.current
    val on = when (tile) {
        QuickTile.Wifi -> quick.wifi
        QuickTile.Data -> quick.mobileData
        QuickTile.Bluetooth -> quick.bluetooth
        QuickTile.Airplane -> quick.airplane
        QuickTile.Torch -> quick.torch
        QuickTile.DoNotDisturb -> quick.doNotDisturb
        QuickTile.Ringer -> quick.ringer != Ringer.Sound
        QuickTile.Rotation -> quick.autoRotate
    }
    val label = when (tile) {
        QuickTile.Ringer -> quick.ringer.title
        else -> tile.title
    }
    val iconColor = if (on) Color.White else theme.icon
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(56.dp)
                .semantics { contentDescription = "$label: ${if (on) "ligado" else "desligado"}" }
                .pressable(
                    pressedScale = 0.88f,
                    onLongClick = { actions.tileSettings(tile) },
                    onClick = { actions.tile(tile) },
                )
                .clip(CircleShape)
                .background(
                    if (on) Brush.linearGradient(theme.switchOn)
                    else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.07f))),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(26.dp)) {
                when (tile) {
                    QuickTile.Wifi -> wifi(iconColor)
                    QuickTile.Data -> signal(iconColor)
                    QuickTile.Bluetooth -> bluetooth(iconColor)
                    QuickTile.Airplane -> airplane(iconColor)
                    QuickTile.Torch -> flashlight(iconColor, on)
                    QuickTile.DoNotDisturb -> moon(iconColor)
                    QuickTile.Ringer -> when (quick.ringer) {
                        Ringer.Sound -> bell(iconColor)
                        Ringer.Vibrate -> vibrate(iconColor)
                        Ringer.Silent -> bell(iconColor, slashed = true)
                    }
                    QuickTile.Rotation -> rotate(iconColor)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        BasicText(
            label,
            style = textStyle(11.5.dp.textSize(), theme.textPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 84.dp),
        )
    }
}

// ----------------------------------------------------------------- sliders

@Composable
private fun Sliders(quick: QuickState, actions: ControlCenterActions) {
    val theme = LocalTheme.current
    GlassBox(Modifier.fillMaxWidth(), shape = GlassShape(30.dp), style = LocalPanelGlass.current) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    PanelSlider(
                        value = quick.brightness,
                        description = "Brilho",
                        onChange = actions::brightness,
                    ) { v -> sun(if (v > 0.12f) Color(0xFF1A0E33) else theme.textPrimary) }
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .size(44.dp)
                        .semantics { contentDescription = "Brilho automático" }
                        .pressable(pressedScale = 0.88f, onClick = actions::autoBrightness)
                        .clip(CircleShape)
                        .background(
                            if (quick.autoBrightness) Brush.linearGradient(theme.switchOn)
                            else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.07f))),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("A", style = textStyle(16.dp.textSize(), if (quick.autoBrightness) Color.White else theme.icon, FontWeight.Bold))
                }
            }
            if (!quick.canWriteSettings) {
                Spacer(Modifier.height(4.dp))
                BasicText(
                    "Toque no brilho para permitir que o launcher o mude",
                    style = textStyle(11.5.dp.textSize(), theme.textMuted),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            val start = remember { actions.volume() }
            var volume by remember { mutableFloatStateOf(start) }
            PanelSlider(
                value = volume,
                description = "Volume",
                onChange = { v -> volume = actions.setVolume(v) },
            ) { v -> speaker(if (v > 0.12f) Color(0xFF1A0E33) else theme.textPrimary, v) }
        }
    }
}

/** A thick bar to drag, filled up to [value] (0..1), with its icon inside. */
@Composable
private fun PanelSlider(
    value: Float,
    description: String,
    onChange: (Float) -> Unit,
    icon: DrawScope.(Float) -> Unit,
) {
    val theme = LocalTheme.current
    val change by rememberUpdatedState(onChange)
    var dragged by remember { mutableFloatStateOf(-1f) }
    val shown = if (dragged >= 0f) dragged else value
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .semantics { contentDescription = "$description: ${(value * 100).toInt()}%" }
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.White.copy(alpha = 0.1f))
            .pointerInput(Unit) {
                detectTapGestures { change((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragged = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { dragged = -1f },
                    onDragCancel = { dragged = -1f },
                ) { c, _ ->
                    c.consume()
                    val v = (c.position.x / size.width).coerceIn(0f, 1f)
                    dragged = v
                    change(v)
                }
            },
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = size.width * shown.coerceIn(0f, 1f)
            if (w > 0f) {
                drawRoundRect(
                    Brush.horizontalGradient(listOf(theme.lavender, Color.White)),
                    size = Size(w.coerceAtLeast(size.height), size.height),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
        }
        Glyph(Modifier.align(Alignment.CenterStart).padding(start = 12.dp).size(22.dp)) { icon(shown) }
    }
}

// ------------------------------------------------------------------- music

@Composable
private fun MediaCard(media: MediaState, actions: ControlCenterActions) {
    val theme = LocalTheme.current
    GlassBox(
        Modifier.fillMaxWidth().pressable(pressedScale = 0.97f, onClick = actions::mediaOpen),
        shape = GlassShape(26.dp),
        style = LocalPanelGlass.current,
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(theme.albumPlaceholder)),
                contentAlignment = Alignment.Center,
            ) {
                val art = media.art
                if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Glyph(Modifier.size(24.dp)) { note(theme.lavender) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(
                    media.title.ifEmpty { "Música" },
                    style = textStyle(14.5.dp.textSize(), theme.textPrimary, FontWeight.Medium),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (media.artist.isNotEmpty()) {
                    BasicText(
                        media.artist, style = textStyle(12.5.dp.textSize(), theme.textMuted),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            RoundButton(38.dp, "Anterior", onClick = actions::mediaPrevious) { skipPrevious(theme.textPrimary) }
            Spacer(Modifier.width(4.dp))
            RoundButton(44.dp, if (media.isPlaying) "Pausar" else "Tocar", onClick = actions::mediaPlayPause) {
                playPause(theme.textPrimary, if (media.isPlaying) 1f else 0f)
            }
            Spacer(Modifier.width(4.dp))
            RoundButton(38.dp, "Próxima", onClick = actions::mediaNext) { skipNext(theme.textPrimary) }
        }
    }
}

// ----------------------------------------------------------- notifications

@Composable
private fun Notifications(data: ControlCenterData, actions: ControlCenterActions) {
    val theme = LocalTheme.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            "Notificações",
            style = textStyle(17.dp.textSize(), theme.textPrimary, FontWeight.Medium),
            modifier = Modifier.weight(1f),
        )
        if (data.notices.any { it.clearable }) Pill("Limpar tudo", onClick = actions::clearAll)
    }
    Spacer(Modifier.height(10.dp))
    when {
        !data.hasAccess -> GlassBox(
            Modifier.fillMaxWidth().pressable(pressedScale = 0.97f, onClick = actions::grantAccess),
            shape = GlassShape(24.dp),
            style = LocalPanelGlass.current,
        ) {
            Column(Modifier.padding(18.dp)) {
                BasicText("Ver as notificações aqui", style = textStyle(15.dp.textSize(), theme.textPrimary, FontWeight.Medium))
                Spacer(Modifier.height(4.dp))
                BasicText(
                    "Precisa do acesso às notificações (o mesmo da música): toque para ver como",
                    style = textStyle(12.5.dp.textSize(), theme.textMuted),
                )
            }
        }
        data.notices.isEmpty() -> Column(
            Modifier.fillMaxWidth().padding(vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Glyph(Modifier.size(30.dp)) { bell(theme.textMuted) }
            Spacer(Modifier.height(8.dp))
            BasicText("Nenhuma notificação", style = textStyle(14.dp.textSize(), theme.textMuted))
        }
        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            data.notices.forEach { notice ->
                key(notice.key) { NoticeCard(notice, data.now, actions) }
            }
        }
    }
}

/** How long ago, short: "agora", "5 min", "2 h", "ontem", "12/03". */
internal fun ago(postedAt: Long, now: Long): String {
    if (postedAt <= 0L || now <= 0L) return ""
    val minutes = (now - postedAt) / 60_000L
    return when {
        minutes < 1 -> "agora"
        minutes < 60 -> "$minutes min"
        minutes < 24 * 60 -> "${minutes / 60} h"
        minutes < 48 * 60 -> "ontem"
        else -> SimpleDateFormat("dd/MM", PtBr).format(Date(postedAt))
    }
}

/** One notification: tap to open, swipe to the side to clear. */
@Composable
private fun NoticeCard(notice: Notice, now: Long, actions: ControlCenterActions) {
    val theme = LocalTheme.current
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val swipe = if (notice.clearable) {
        Modifier.pointerInput(notice.key) {
            val width = size.width.toFloat()
            fun settle(velocity: Float) {
                scope.launch {
                    val gone = abs(offset.value) > width * 0.35f || (abs(velocity) > 1600f && sign(velocity) == sign(offset.value))
                    if (gone) {
                        offset.animateTo(sign(offset.value) * width * 1.1f, tween(180))
                        actions.dismissNotice(notice)
                    } else {
                        offset.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 500f))
                    }
                }
            }
            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
            detectHorizontalDragGestures(
                onDragStart = { tracker.resetTracking() },
                onDragEnd = { settle(tracker.calculateVelocity().x) },
                onDragCancel = { settle(0f) },
            ) { change, dx ->
                change.consume()
                tracker.addPosition(change.uptimeMillis, change.position)
                scope.launch { offset.snapTo(offset.value + dx) }
            }
        }
    } else {
        Modifier
    }
    GlassBox(
        Modifier
            .fillMaxWidth()
            .then(swipe)
            .graphicsLayer {
                translationX = offset.value
                alpha = (1f - abs(offset.value) / (size.width.coerceAtLeast(1f)) * 0.9f).coerceIn(0f, 1f)
            }
            .pressable(pressedScale = 0.98f) { actions.openNotice(notice) },
        shape = GlassShape(24.dp),
        style = LocalPanelGlass.current,
        bloom = false,
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp)) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    notice.icon?.let { Image(it, null, Modifier.size(16.dp).clip(RoundedCornerShape(4.dp))) }
                    if (notice.icon != null) Spacer(Modifier.width(6.dp))
                    BasicText(
                        notice.app + ago(notice.postedAt, now).let { if (it.isEmpty()) "" else " · $it" },
                        style = textStyle(11.5.dp.textSize(), theme.textMuted),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(5.dp))
                BasicText(
                    notice.title,
                    style = textStyle(14.5.dp.textSize(), theme.textPrimary, FontWeight.Medium),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (notice.text.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        notice.text,
                        style = textStyle(13.dp.textSize(), theme.textSecondary),
                        maxLines = 4, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            notice.picture?.let { picture ->
                Spacer(Modifier.width(10.dp))
                Image(picture, null, Modifier.size(42.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            }
        }
    }
}
