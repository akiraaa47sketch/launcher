package io.github.akiraaa47sketch.launcher.ui.panel

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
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
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.cornerRadius
import io.github.akiraaa47sketch.launcher.ui.home.BatteryInfo
import io.github.akiraaa47sketch.launcher.ui.home.clockTexts
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.home.rememberCoverLook
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.airplane
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.alarm
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.batterySaver
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.bell
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.bluetooth
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.calculator
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.camera
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.chevronUp
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.flashlight
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.gear
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.location
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.lock
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.mirror
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.moon
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.play
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.playPause
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.power
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.rotate
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.screenshot
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.signal
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipNext
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.skipPrevious
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.speaker
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.sun
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.timer
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.vibrate
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.wifi
import io.github.akiraaa47sketch.launcher.ui.motion.rubberBand
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** The shortcuts of the full control center. */
enum class PanelShortcut(val title: String) {
    Calculator("Calculadora"),
    Camera("Câmera"),
    Alarm("Alarme"),
    Timers("Timer"),
    Screenshot("Captura de tela"),
    Location("Localização"),
    BatterySaver("Economia de bateria"),
    Mirror("Espelhar tela"),
    Lock("Bloquear a tela"),
    Power("Desligar"),
    Battery("Bateria"),
}

/** The colours the iPhone gives its switches when they are on. */
private object Lit {
    val Orange = Color(0xFFFF9F0A)
    val Green = Color(0xFF30D158)
    val Blue = Color(0xFF0A84FF)
    val Indigo = Color(0xFF5E5CE6)
    val Red = Color(0xFFFF453A)
    val Yellow = Color(0xFFFFD60A)
}

/** The longest timer the module sets (min). */
private const val TIMER_MAX = 120

/** How long a timer is for [steps] of the finger: a minute a step up to 30, then five. */
internal fun timerMinutes(steps: Int): Int =
    if (steps <= 30) steps.coerceAtLeast(1) else (30 + (steps - 30) * 5).coerceAtMost(TIMER_MAX)

/** The steps of the finger for [minutes] (the inverse of [timerMinutes]). */
internal fun timerSteps(minutes: Int): Int = if (minutes <= 30) minutes else 30 + (minutes - 30 + 4) / 5

/**
 * The full control center: pulling down once more on the notifications brings it, as
 * on the iPhone. Its modules come in one after the other as [full] goes from 0 to 1
 * (a little past 1 they spread, pulled further); swiping up or a tap on an empty part
 * goes back to the notifications.
 */
@Composable
internal fun FullControlCenter(
    data: ControlCenterData,
    actions: ControlCenterActions,
    full: () -> Float,
    topInset: Dp,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    val current by rememberUpdatedState(actions)
    // the glass reads where it is while the modules come in
    LaunchedEffect(Unit) {
        snapshotFlow { full() }.collect {
            GlassPositions.refresh()
            withFrameNanos { }
            GlassPositions.refresh()
        }
    }
    val scroll = rememberScrollState()
    // swiping up past the end goes back to the notifications, down at the top stretches it
    val back = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && full() != 1f && available.y != 0f) {
                    current.fullDragBy(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    current.fullDragBy(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (full() != 1f) {
                    current.fullDragEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .semantics { contentDescription = "Central de controle completa" }
            .pointerInput(Unit) { detectTapGestures { current.closeFull() } },
    ) {
        val gap = 12.dp
        val unit = ((maxWidth - 32.dp - gap * 3) / 4).coerceAtMost(86.dp)
        val width = unit * 4 + gap * 3
        val tall = unit * 2 + gap
        Column(
            Modifier
                .fillMaxSize()
                .nestedScroll(back)
                .verticalScroll(scroll)
                .padding(top = topInset + 14.dp, bottom = bottomInset + 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.width(width)) {
                FullHeader(data, actions, Modifier.moduleIn(0f, full))
                Spacer(Modifier.height(16.dp))
                Row {
                    Connectivity(data.quick, actions, tall, Modifier.moduleIn(1f, full))
                    Spacer(Modifier.width(gap))
                    MediaModule(data.media, actions, tall, Modifier.moduleIn(1.5f, full))
                }
                Spacer(Modifier.height(gap))
                Row {
                    Column {
                        Row {
                            SquareToggle(
                                unit, "Rotação automática", data.quick.autoRotate, Lit.Orange,
                                Modifier.moduleIn(2f, full),
                                onLongClick = { actions.tileSettings(QuickTile.Rotation) },
                                onClick = { actions.tile(QuickTile.Rotation) },
                            ) { rotate(it) }
                            Spacer(Modifier.width(gap))
                            val ringer = data.quick.ringer
                            SquareToggle(
                                unit, "Som: ${ringer.title}", ringer != Ringer.Sound, Lit.Red,
                                Modifier.moduleIn(2.4f, full),
                                onLongClick = { actions.tileSettings(QuickTile.Ringer) },
                                onClick = { actions.tile(QuickTile.Ringer) },
                            ) {
                                when (ringer) {
                                    Ringer.Sound -> bell(it)
                                    Ringer.Vibrate -> vibrate(it)
                                    Ringer.Silent -> bell(it, slashed = true)
                                }
                            }
                        }
                        Spacer(Modifier.height(gap))
                        FocusModule(data.quick.doNotDisturb, actions, unit * 2 + gap, unit, Modifier.moduleIn(3f, full))
                    }
                    Spacer(Modifier.width(gap))
                    TallSlider(
                        value = data.quick.brightness,
                        description = "Brilho",
                        width = unit,
                        height = tall,
                        onChange = actions::brightness,
                        onLongClick = actions::autoBrightness,
                        modifier = Modifier.moduleIn(2.6f, full),
                        badge = if (data.quick.autoBrightness) "A" else null,
                    ) { color, _ -> sun(color) }
                    Spacer(Modifier.width(gap))
                    val start = remember { actions.volume() }
                    var volume by remember { mutableFloatStateOf(start) }
                    TallSlider(
                        value = volume,
                        description = "Volume",
                        width = unit,
                        height = tall,
                        onChange = { v -> volume = actions.setVolume(v) },
                        modifier = Modifier.moduleIn(3f, full),
                    ) { color, v -> speaker(color, v) }
                }
                Spacer(Modifier.height(gap))
                ShortcutRow(unit, gap, 4f, full) {
                    listOf(
                        Shortcut("Lanterna", data.quick.torch, Lit.Yellow, { actions.tile(QuickTile.Torch) }) { c -> flashlight(c, data.quick.torch) },
                        Shortcut(PanelShortcut.Calculator.title, false, Lit.Orange, { actions.shortcut(PanelShortcut.Calculator) }) { c -> calculator(c) },
                        Shortcut(PanelShortcut.Camera.title, false, Lit.Orange, { actions.shortcut(PanelShortcut.Camera) }) { c -> camera(c) },
                        Shortcut(PanelShortcut.Alarm.title, false, Lit.Orange, { actions.shortcut(PanelShortcut.Alarm) }) { c -> alarm(c) },
                    )
                }
                Spacer(Modifier.height(gap))
                ShortcutRow(unit, gap, 5f, full) {
                    listOf(
                        Shortcut(PanelShortcut.Screenshot.title, false, Lit.Blue, { actions.shortcut(PanelShortcut.Screenshot) }) { c -> screenshot(c) },
                        Shortcut(PanelShortcut.Location.title, data.quick.location, Lit.Blue, { actions.shortcut(PanelShortcut.Location) }) { c -> location(c) },
                        Shortcut(PanelShortcut.BatterySaver.title, data.quick.powerSave, Lit.Yellow, { actions.shortcut(PanelShortcut.BatterySaver) }) { c ->
                            batterySaver(c, data.quick.powerSave)
                        },
                        Shortcut(PanelShortcut.Mirror.title, false, Lit.Blue, { actions.shortcut(PanelShortcut.Mirror) }) { c -> mirror(c) },
                    )
                }
                Spacer(Modifier.height(gap))
                Row {
                    TimerModule(actions, unit * 2 + gap, unit, Modifier.moduleIn(6f, full))
                    Spacer(Modifier.width(gap))
                    BatteryModule(data.battery, actions, unit * 2 + gap, unit, Modifier.moduleIn(6.4f, full))
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .moduleIn(7f, full),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Row(
                        Modifier
                            .semantics { contentDescription = "Voltar às notificações" }
                            .pressable(pressedScale = 0.94f, onClick = actions::closeFull)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color.White.copy(alpha = 0.1f))
                            .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(Modifier.size(16.dp)) { chevronUp(theme.textPrimary) }
                        Spacer(Modifier.width(6.dp))
                        BasicText("Notificações", style = textStyle(13.dp.textSize(), theme.textPrimary, FontWeight.Medium))
                    }
                }
            }
        }
    }
}

/**
 * The module comes in with the full control center: each a little after the one
 * before ([order]), growing from above into its place. Pulled past open, they spread
 * down, the later ones more.
 */
private fun Modifier.moduleIn(order: Float, full: () -> Float): Modifier = graphicsLayer {
    val f = full()
    val start = (order * 0.045f).coerceAtMost(0.32f)
    val t = (f - start) / (1f - start)
    val shown = t.coerceIn(0f, 1f)
    alpha = shown * shown
    val s = 0.8f + 0.2f * t.coerceAtMost(1.12f)
    scaleX = s
    scaleY = s
    translationY = -(1f - t) * (24.dp.toPx() + order * 7.dp.toPx())
    transformOrigin = TransformOrigin(0.5f, 0f)
}

/**
 * What the notifications do while the full control center comes over them: they
 * fade, sink a little and blur.
 */
internal fun Modifier.underFull(full: () -> Float): Modifier = graphicsLayer {
    val f = full().coerceIn(0f, 1f)
    if (f <= 0f) return@graphicsLayer
    alpha = (1f - f * 1.3f).coerceIn(0f, 1f)
    val s = 1f - 0.07f * f
    scaleX = s
    scaleY = s
    translationY = f * 28.dp.toPx()
    if (Build.VERSION.SDK_INT >= 31) {
        val radius = f * 18.dp.toPx()
        if (radius > 0.5f) renderEffect = BlurEffect(radius, radius, TileMode.Decal)
    }
}

// ------------------------------------------------------------------ header

@Composable
private fun FullHeader(data: ControlCenterData, actions: ControlCenterActions, modifier: Modifier) {
    val theme = LocalTheme.current
    val texts = remember(data.now / 60_000L, data.is24h) { clockTexts(data.now, data.is24h) }
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            BasicText(texts.time, style = textStyle(30.dp.textSize(), theme.textPrimary, FontWeight.Light))
            BasicText("${texts.weekday}, ${texts.date}", style = textStyle(12.5.dp.textSize(), theme.textSecondary))
        }
        HeaderButton("Bloquear a tela", { actions.shortcut(PanelShortcut.Lock) }) { lock(it) }
        Spacer(Modifier.width(8.dp))
        HeaderButton("Desligar", { actions.shortcut(PanelShortcut.Power) }) { power(it) }
        Spacer(Modifier.width(8.dp))
        HeaderButton("Configurações do Android", actions::openSettings) { gear(it) }
    }
}

@Composable
private fun HeaderButton(description: String, onClick: () -> Unit, icon: DrawScope.(Color) -> Unit) {
    val theme = LocalTheme.current
    Box(
        Modifier
            .size(40.dp)
            .semantics { contentDescription = description }
            .pressable(pressedScale = 0.86f, bounce = true, onClick = onClick)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(20.dp)) { icon(theme.textPrimary) }
    }
}

// ----------------------------------------------------------------- modules

/** A module: a piece of the panel's glass. */
@Composable
private fun Module(
    modifier: Modifier,
    corner: Dp = 26.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val radius = cornerRadius(corner)
    GlassBox(modifier, shape = GlassShape(corner), style = LocalPanelGlass.current) {
        // what fills the module (a colour, a slider) keeps to its rounded corners
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(radius)),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/** A round switch, lit with [lit] when [on]. */
@Composable
private fun RoundToggle(
    size: Dp,
    description: String,
    on: Boolean,
    lit: Color,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    icon: DrawScope.(Color) -> Unit,
) {
    val theme = LocalTheme.current
    val glow by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "lit")
    Box(
        Modifier
            .size(size)
            .semantics { contentDescription = "$description: ${if (on) "ligado" else "desligado"}" }
            .pressable(pressedScale = 0.86f, bounce = true, onLongClick = onLongClick, onClick = onClick)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f * (1f - glow)))
            .background(lit.copy(alpha = glow)),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(size * 0.46f)) { icon(androidx.compose.ui.graphics.lerp(theme.icon, Color.White, glow)) }
    }
}

/** Airplane mode, mobile data, Wi-Fi and Bluetooth, in a square of glass. */
@Composable
private fun Connectivity(quick: QuickState, actions: ControlCenterActions, side: Dp, modifier: Modifier) {
    Module(modifier.size(side), contentAlignment = Alignment.Center) {
        val button = side * 0.34f
        Column(verticalArrangement = Arrangement.spacedBy(side * 0.1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(side * 0.1f)) {
                RoundToggle(button, "Modo avião", quick.airplane, Lit.Orange, { actions.tileSettings(QuickTile.Airplane) }, { actions.tile(QuickTile.Airplane) }) { airplane(it) }
                RoundToggle(button, "Dados móveis", quick.mobileData, Lit.Green, { actions.tileSettings(QuickTile.Data) }, { actions.tile(QuickTile.Data) }) { signal(it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(side * 0.1f)) {
                RoundToggle(button, "Wi‑Fi", quick.wifi, Lit.Blue, { actions.tileSettings(QuickTile.Wifi) }, { actions.tile(QuickTile.Wifi) }) { wifi(it) }
                RoundToggle(button, "Bluetooth", quick.bluetooth, Lit.Blue, { actions.tileSettings(QuickTile.Bluetooth) }, { actions.tile(QuickTile.Bluetooth) }) { bluetooth(it) }
            }
        }
    }
}

/** What plays: the cover, the song and its buttons, on the colours of the cover. */
@Composable
private fun MediaModule(media: MediaState, actions: ControlCenterActions, side: Dp, modifier: Modifier) {
    val theme = LocalTheme.current
    val showing = media.hasAccess && (media.active || media.remembered)
    val look = rememberCoverLook(if (showing) media.art else null)
    val deep = look?.let { Color(it.colors.deep) }
    val deep2 = look?.let { Color(it.colors.deep2) }
    Module(modifier.size(side).pressable(pressedScale = 0.96f, onClick = actions::mediaOpen)) {
        if (deep != null && deep2 != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(deep.copy(alpha = 0.78f), deep2.copy(alpha = 0.62f)))),
            )
        }
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Box(
                Modifier
                    .size(side * 0.3f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(theme.albumPlaceholder)),
                contentAlignment = Alignment.Center,
            ) {
                val art = media.art
                if (showing && art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Glyph(Modifier.size(side * 0.14f)) { note(theme.lavender) }
            }
            Spacer(Modifier.weight(1f))
            BasicText(
                if (showing) media.title.ifEmpty { "Música" } else "Nada tocando",
                style = textStyle(14.dp.textSize(), theme.textPrimary, FontWeight.SemiBold),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                when {
                    !media.hasAccess -> "Toque para ligar"
                    showing -> media.artist.ifEmpty { " " }
                    else -> "Toque para abrir"
                },
                style = textStyle(12.dp.textSize(), theme.textSecondary),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MediaButton(30.dp, "Anterior", actions::mediaPrevious) { skipPrevious(theme.textPrimary) }
                MediaButton(36.dp, if (media.isPlaying) "Pausar" else "Tocar", actions::mediaPlayPause) {
                    playPause(theme.textPrimary, if (media.isPlaying) 1f else 0f)
                }
                MediaButton(30.dp, "Próxima", actions::mediaNext) { skipNext(theme.textPrimary) }
            }
        }
    }
}

@Composable
private fun MediaButton(size: Dp, description: String, onClick: () -> Unit, draw: DrawScope.() -> Unit) {
    Box(
        Modifier
            .size(size)
            .semantics { contentDescription = description }
            .pressable(pressedScale = 0.8f, bounce = true, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(size * 0.72f), draw)
    }
}

/** A square switch of glass, filled with [lit] when [on]. */
@Composable
private fun SquareToggle(
    side: Dp,
    description: String,
    on: Boolean,
    lit: Color,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    icon: DrawScope.(Color) -> Unit,
) {
    val theme = LocalTheme.current
    val glow by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "lit")
    Module(
        modifier
            .size(side)
            .semantics { contentDescription = "$description: ${if (on) "ligado" else "desligado"}" }
            .pressable(pressedScale = 0.88f, bounce = true, onLongClick = onLongClick, onClick = onClick),
        corner = 22.dp,
        contentAlignment = Alignment.Center,
    ) {
        if (glow > 0.01f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = glow }
                    .background(Brush.linearGradient(listOf(Color.White, Color(0xFFEDE7FF)))),
            )
        }
        Glyph(Modifier.size(side * 0.4f)) { icon(androidx.compose.ui.graphics.lerp(theme.icon, lit.darker(), glow)) }
    }
}

private fun Color.darker(): Color = Color(red * 0.82f, green * 0.82f, blue * 0.82f, alpha)

/** One shortcut of a row of four. */
private class Shortcut(
    val title: String,
    val on: Boolean,
    val lit: Color,
    val onClick: () -> Unit,
    val icon: DrawScope.(Color) -> Unit,
)

@Composable
private fun ShortcutRow(unit: Dp, gap: Dp, order: Float, full: () -> Float, items: () -> List<Shortcut>) {
    Row {
        items().forEachIndexed { i, s ->
            if (i > 0) Spacer(Modifier.width(gap))
            SquareToggle(unit, s.title, s.on, s.lit, Modifier.moduleIn(order + i * 0.3f, full), onClick = s.onClick, icon = s.icon)
        }
    }
}

/** Do Not Disturb, wide, with its name and state. */
@Composable
private fun FocusModule(on: Boolean, actions: ControlCenterActions, width: Dp, height: Dp, modifier: Modifier) {
    val theme = LocalTheme.current
    val glow by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "focus")
    Module(
        modifier
            .size(width, height)
            .semantics { contentDescription = "Não perturbe: ${if (on) "ligado" else "desligado"}" }
            .pressable(
                pressedScale = 0.94f,
                bounce = true,
                onLongClick = { actions.tileSettings(QuickTile.DoNotDisturb) },
                onClick = { actions.tile(QuickTile.DoNotDisturb) },
            ),
        corner = 22.dp,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(height * 0.56f)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f * (1f - glow)))
                    .background(Lit.Indigo.copy(alpha = glow)),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(Modifier.size(height * 0.28f)) { moon(androidx.compose.ui.graphics.lerp(theme.icon, Color.White, glow)) }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                BasicText("Não perturbe", style = textStyle(13.5.dp.textSize(), theme.textPrimary, FontWeight.SemiBold), maxLines = 1)
                BasicText(if (on) "Ligado" else "Desligado", style = textStyle(12.dp.textSize(), theme.textSecondary), maxLines = 1)
            }
        }
    }
}

/**
 * A tall slider, as on the iPhone: the finger moves it from where it is (it doesn't
 * jump), it grows a little while held and stretches past its ends.
 */
@Composable
private fun TallSlider(
    value: Float,
    description: String,
    width: Dp,
    height: Dp,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    badge: String? = null,
    icon: DrawScope.(Color, Float) -> Unit,
) {
    val theme = LocalTheme.current
    val change by rememberUpdatedState(onChange)
    val longClick by rememberUpdatedState(onLongClick)
    val currentValue by rememberUpdatedState(value)
    val scope = rememberCoroutineScope()
    var dragged by remember { mutableFloatStateOf(-1f) }
    var pressed by remember { mutableStateOf(false) }
    val stretch = remember { Animatable(0f) }
    val grow by animateFloatAsState(
        if (pressed || dragged >= 0f) 1f else 0f,
        spring(dampingRatio = 0.6f, stiffness = 520f),
        label = "held",
    )
    val shown = if (dragged >= 0f) dragged else value
    Box(
        modifier
            .size(width, height)
            .semantics { contentDescription = "$description: ${(value * 100).roundToInt()}%" }
            .graphicsLayer {
                val s = stretch.value
                val g = 1f + 0.04f * grow
                scaleX = g * (1f - 0.04f * abs(s))
                scaleY = g * (1f + 0.07f * abs(s))
                // it stretches away from the end it was pulled past
                transformOrigin = TransformOrigin(0.5f, if (s > 0f) 1f else 0f)
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onLongPress = { longClick?.invoke() },
                )
            }
            .pointerInput(Unit) {
                var raw = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        raw = currentValue
                        dragged = currentValue
                    },
                    onDragEnd = {
                        dragged = -1f
                        scope.launch { stretch.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 420f)) }
                    },
                    onDragCancel = {
                        dragged = -1f
                        scope.launch { stretch.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 420f)) }
                    },
                ) { c, dy ->
                    c.consume()
                    raw -= dy / size.height
                    val v = raw.coerceIn(0f, 1f)
                    // past the ends the finger stretches the slider instead
                    val over = raw - v
                    scope.launch { stretch.snapTo(rubberBand(over * 4f, 1f)) }
                    if (v != dragged) {
                        dragged = v
                        change(v)
                    }
                }
            }
    ) {
        Module(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                val h = size.height * shown.coerceIn(0f, 1f)
                if (h > 0f) {
                    drawRect(
                        Brush.verticalGradient(listOf(Color.White, theme.lavender), startY = size.height - h, endY = size.height),
                        topLeft = Offset(0f, size.height - h),
                        size = Size(size.width, h),
                    )
                }
            }
            val covered = shown > 0.16f
            Glyph(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).size(26.dp)) {
                icon(if (covered) Color(0xFF1A0E33) else theme.textPrimary, shown)
            }
            if (badge != null) {
                BasicText(
                    badge,
                    style = textStyle(12.dp.textSize(), if (shown > 0.9f) Color(0xFF1A0E33) else theme.textSecondary, FontWeight.Bold),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                )
            }
        }
    }
}

/**
 * A timer to set with the finger: sliding sideways over it changes the minutes (one
 * by one, then five by five), the play button starts it in the clock app.
 */
@Composable
private fun TimerModule(actions: ControlCenterActions, width: Dp, height: Dp, modifier: Modifier) {
    val theme = LocalTheme.current
    val haptics = LocalHapticFeedback.current
    var steps by remember { mutableIntStateOf(5) }
    val minutes = timerMinutes(steps)
    val ring by animateFloatAsState(minutes / 60f, spring(dampingRatio = 0.7f, stiffness = 300f), label = "ring")
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Module(
        modifier
            .size(width, height)
            .semantics { contentDescription = "Timer de $minutes minutos: deslize para mudar" }
            .pointerInput(Unit) {
                var moved = 0f
                detectHorizontalDragGestures(onDragStart = { moved = 0f }) { c, dx ->
                    c.consume()
                    moved += dx
                    val step = 14.dp.toPx()
                    while (abs(moved) >= step) {
                        val next = (steps + if (moved > 0f) 1 else -1).coerceIn(1, timerSteps(TIMER_MAX))
                        moved -= if (moved > 0f) step else -step
                        if (next != steps) {
                            steps = next
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
            }
            .pressable(pressedScale = 0.96f, onClick = { actions.shortcut(PanelShortcut.Timers) }),
        corner = 22.dp,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(height * 0.62f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 3.dp.toPx()
                    val inset = sw / 2f
                    val arc = Size(size.width - sw, size.height - sw)
                    drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(sw))
                    drawArc(
                        Lit.Orange, -90f, 360f * ring.coerceIn(0f, 1f), false, Offset(inset, inset), arc,
                        style = Stroke(sw, cap = StrokeCap.Round),
                    )
                }
                Glyph(Modifier.size(height * 0.26f)) { timer(theme.textPrimary) }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                BasicText("Timer", style = textStyle(11.5.dp.textSize(), theme.textSecondary), maxLines = 1)
                BasicText(
                    if (minutes >= 60) "${minutes / 60} h ${(minutes % 60).toString().padStart(2, '0')}" else "$minutes min",
                    style = textStyle(16.dp.textSize(), theme.textPrimary, FontWeight.SemiBold),
                    maxLines = 1,
                )
            }
            Box(
                Modifier
                    .size(height * 0.48f)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    }
                    .semantics { contentDescription = "Iniciar o timer" }
                    .pressable(pressedScale = 0.82f, bounce = true) {
                        actions.startTimer(minutes)
                        scope.launch {
                            pop.snapTo(1.25f)
                            pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f))
                        }
                    }
                    .clip(CircleShape)
                    .background(Lit.Orange),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(Modifier.size(height * 0.22f)) { play(Color.White) }
            }
        }
    }
}

/** The battery, big: how full it is and whether it charges. */
@Composable
private fun BatteryModule(battery: BatteryInfo, actions: ControlCenterActions, width: Dp, height: Dp, modifier: Modifier) {
    val theme = LocalTheme.current
    val level = battery.level.coerceIn(0, 100)
    val fill = when {
        battery.charging -> Lit.Green
        level <= 20 -> Lit.Red
        else -> theme.textPrimary
    }
    val shown by animateFloatAsState(level / 100f, spring(dampingRatio = 0.8f, stiffness = 200f), label = "battery")
    Module(
        modifier
            .size(width, height)
            .semantics { contentDescription = "Bateria: $level%${if (battery.charging) ", carregando" else ""}" }
            .pressable(pressedScale = 0.96f, onClick = { actions.shortcut(PanelShortcut.Battery) }),
        corner = 22.dp,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(height * 0.5f, height * 0.28f)) {
                val sw = 1.6.dp.toPx()
                val nub = size.width * 0.08f
                val body = Size(size.width - nub - sw, size.height - sw)
                val r = CornerRadius(size.height * 0.28f)
                drawRoundRect(theme.textPrimary.copy(alpha = 0.55f), Offset(sw / 2f, sw / 2f), body, r, style = Stroke(sw))
                drawRoundRect(
                    theme.textPrimary.copy(alpha = 0.55f),
                    Offset(size.width - nub, size.height * 0.32f),
                    Size(nub, size.height * 0.36f),
                    CornerRadius(nub / 2f),
                )
                val pad = sw * 1.6f
                val inner = (body.width - pad * 2f + sw) * shown
                if (inner > 0f) {
                    drawRoundRect(fill, Offset(pad, pad), Size(inner, size.height - pad * 2f), CornerRadius(size.height * 0.18f))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                BasicText("$level%", style = textStyle(17.dp.textSize(), theme.textPrimary, FontWeight.SemiBold), maxLines = 1)
                BasicText(
                    if (battery.charging) "Carregando" else "Bateria",
                    style = textStyle(11.5.dp.textSize(), if (battery.charging) Lit.Green else theme.textSecondary),
                    maxLines = 1,
                )
            }
        }
    }
}
