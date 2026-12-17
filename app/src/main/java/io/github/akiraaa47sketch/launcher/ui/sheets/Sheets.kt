package io.github.akiraaa47sketch.launcher.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlin.math.roundToInt
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.home.AppIconImage
import io.github.akiraaa47sketch.launcher.ui.home.LocalFolders
import io.github.akiraaa47sketch.launcher.ui.home.GlassTile
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle

private class Holder<T>(var value: T? = null)

/** The sheet comes up on a spring that settles without a wobble, quickly at first (as on the iPhone). */
private val SheetIn = spring(dampingRatio = 0.86f, stiffness = 380f, visibilityThreshold = IntOffset.VisibilityThreshold)
private val SheetOut = spring(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = IntOffset.VisibilityThreshold)

/** Let go after a pull that doesn't close it, the sheet springs back up. */
private val PullBack = spring<Float>(dampingRatio = 0.78f, stiffness = 420f, visibilityThreshold = 0.5f)
private val PullAway = spring<Float>(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = 0.5f)

/** Pulled down more than this part of its height (or flung down), the sheet closes. */
private const val PULL_TO_CLOSE = 0.28f
private const val FLING_TO_CLOSE = 1400f

/**
 * A glass panel sliding up from the bottom over a dimmed screen. It can be pulled
 * down to close it (from its handle, or anywhere once its content is at the top),
 * and springs back up if it isn't pulled far enough.
 */
@Composable
fun <T : Any> GlassSheet(
    value: T?,
    onDismiss: () -> Unit,
    bottomInset: Dp,
    /** How dark the screen behind gets (1 = normal, less to see the home screen change). */
    scrim: Float = 1f,
    /** The most of the screen's height the sheet takes. */
    maxHeight: Float = 0.88f,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    val last = remember { Holder<T>() }
    if (value != null) last.value = value
    val visible = value != null
    val theme = LocalTheme.current
    val dismiss by rememberUpdatedState(onDismiss)
    // how far the finger pulled the sheet down (px), and how tall it is
    var pull by remember { mutableFloatStateOf(0f) }
    val height = remember { floatArrayOf(1f) }
    LaunchedEffect(visible) { if (visible) pull = 0f }
    // the glass shows the wallpaper where the sheet is while it is pulled
    LaunchedEffect(Unit) {
        snapshotFlow { pull }.collect {
            GlassPositions.refresh()
            withFrameNanos { }
            GlassPositions.refresh()
        }
    }
    // let go: the sheet closes if it was pulled far or fast enough, otherwise it springs back up
    val settle: suspend (Float) -> Unit = remember {
        { velocity ->
            if (pull > 0f) {
                val away = pull > height[0] * PULL_TO_CLOSE || velocity > FLING_TO_CLOSE
                Animatable(pull).animateTo(if (away) height[0] + 40f else 0f, if (away) PullAway else PullBack, velocity) {
                    pull = this.value
                }
                if (away) dismiss()
            }
        }
    }
    val scope = rememberCoroutineScope()
    val pulling = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // pulled down, going up takes the sheet back up before the content scrolls
                if (available.y < 0f && pull > 0f) {
                    val used = max(available.y, -pull)
                    pull += used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // the content is at the top: going down pulls the sheet
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    pull += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull <= 0f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sheetMax = this.maxHeight * maxHeight
        AnimatedVisibility(
            visible,
            enter = fadeIn(tween(260, easing = LinearOutSlowInEasing)),
            exit = fadeOut(tween(220, easing = FastOutLinearInEasing)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 1f - 0.85f * (pull / height[0]).coerceIn(0f, 1f) }
                    .background(theme.scrim.copy(alpha = theme.scrim.alpha * scrim))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding(),
            enter = slideInVertically(SheetIn) { it } + fadeIn(tween(140)),
            exit = slideOutVertically(SheetOut) { it } + fadeOut(tween(180, delayMillis = 60)),
        ) {
            GlassBox(
                modifier = Modifier
                    .offset { IntOffset(0, pull.roundToInt()) }
                    .padding(start = 10.dp, end = 10.dp, bottom = bottomInset + 10.dp)
                    .widthIn(max = 560.dp)
                    .heightIn(max = sheetMax)
                    .fillMaxWidth()
                    .onSizeChanged { height[0] = it.height.toFloat().coerceAtLeast(1f) }
                    // swallow taps so they don't reach the scrim
                    .pointerInput(Unit) { detectTapGestures { } },
                shape = GlassShape(30.dp),
                style = GlassStyle.Sheet,
            ) {
                Column(Modifier.fillMaxWidth()) {
                    // the handle at the top, which stays put while the content scrolls under it:
                    // it can always be pulled down
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .pointerInput(Unit) {
                                // the handle moves with the sheet, so the speed is taken from the pull itself
                                val speed = VelocityTracker()
                                detectVerticalDragGestures(
                                    onDragStart = { speed.resetTracking() },
                                    onDragEnd = { scope.launch { settle(speed.calculateVelocity().y) } },
                                    onDragCancel = { scope.launch { settle(0f) } },
                                ) { change, dy ->
                                    change.consume()
                                    pull = max(0f, pull + dy)
                                    speed.addPosition(change.uptimeMillis, Offset(0f, pull))
                                }
                            },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            Modifier
                                .padding(top = 7.dp)
                                .size(width = 38.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.26f)),
                        )
                    }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .nestedScroll(pulling)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 12.dp),
                    ) {
                        last.value?.let { content(it) }
                    }
                }
            }
        }
    }
}

@Composable
fun SheetTitle(text: String, subtitle: String? = null) {
    val theme = LocalTheme.current
    Column(Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
        BasicText(text, style = textStyle(18.dp.textSize(), theme.textPrimary, FontWeight.Medium))
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            BasicText(subtitle, style = textStyle(13.dp.textSize(), theme.textMuted))
        }
    }
}

@Composable
fun SheetRow(
    text: String,
    icon: DrawScope.(Color) -> Unit,
    subtitle: String? = null,
    destructive: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    /** Drawn in the circle instead of [icon] (an app's icon). */
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val theme = LocalTheme.current
    val color = if (destructive) theme.destructive else theme.textPrimary
    Row(
        Modifier
            .fillMaxWidth()
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f)),
            contentAlignment = Alignment.Center,
        ) {
            if (leading != null) leading() else Glyph(Modifier.size(21.dp)) { icon(if (destructive) color else theme.icon) }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            BasicText(text, style = textStyle(15.5.dp.textSize(), color), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                BasicText(
                    subtitle, style = textStyle(12.5.dp.textSize(), theme.textMuted),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

/** The knob of a switch going across: a soft spring, as on the iPhone. */
private val SwitchSpring = spring<Float>(dampingRatio = 0.74f, stiffness = 460f, visibilityThreshold = 0.001f)

/**
 * A small glass on/off switch. The knob slides across (a little longer while it
 * moves, like a drop of liquid) and the colour fades in under it.
 */
@Composable
fun GlassSwitch(checked: Boolean) {
    val theme = LocalTheme.current
    val on by animateFloatAsState(if (checked) 1f else 0f, SwitchSpring, label = "switch")
    val off = remember { Brush.horizontalGradient(listOf(Color(0x33FFFFFF), Color(0x22FFFFFF))) }
    val onBrush = remember(theme) { Brush.horizontalGradient(theme.switchOn) }
    Canvas(Modifier.size(width = 46.dp, height = 28.dp)) {
        val r = size.height / 2f
        val t = on.coerceIn(0f, 1f)
        drawRoundRect(off, cornerRadius = CornerRadius(r))
        if (t > 0f) drawRoundRect(onBrush, alpha = t, cornerRadius = CornerRadius(r))
        val pad = 3.dp.toPx()
        val knob = size.height - 2f * pad
        val travel = size.width - 2f * pad - knob
        // longer halfway, back to round at the ends
        val stretch = (1f - abs(2f * t - 1f)) * 7.dp.toPx()
        val left = pad + (travel - stretch) * t
        drawRoundRect(
            Color.Black.copy(alpha = 0.18f),
            topLeft = Offset(left, pad + 1.dp.toPx()),
            size = Size(knob + stretch, knob),
            cornerRadius = CornerRadius(knob / 2f),
        )
        drawRoundRect(
            Color.White,
            topLeft = Offset(left, pad),
            size = Size(knob + stretch, knob),
            cornerRadius = CornerRadius(knob / 2f),
        )
    }
}

@Composable
fun AppSheetHeader(app: AppInfo, label: String) {
    val theme = LocalTheme.current
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassTile(size = 52.dp, onClick = {}) {
            AppIconImage(app, 40.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            BasicText(label, style = textStyle(17.dp.textSize(), theme.textPrimary, FontWeight.Medium))
            Spacer(Modifier.height(2.dp))
            val folder = LocalFolders.current[app.key]
            BasicText(
                if (folder != null) "Pasta com ${folder.apps.size} apps" else app.packageName,
                style = textStyle(12.dp.textSize(), theme.textMuted),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Spacer(Modifier.height(6.dp))
}

/** Text input inside a sheet (used for the weather city). */
@Composable
fun SheetTextField(
    initial: String,
    placeholder: String,
    buttonText: String,
    singleLine: Boolean = true,
    /** The keyboard comes up at once (off: only when the field is tapped). */
    autoFocus: Boolean = true,
    onDone: (String) -> Unit,
) {
    val theme = LocalTheme.current
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (autoFocus) runCatching { focus.requestFocus() } }
    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
        GlassBox(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (singleLine) Modifier.height(52.dp) else Modifier.heightIn(min = 120.dp)),
            shape = if (singleLine) GlassShape.Pill else GlassShape(22.dp),
            style = GlassStyle.Pill,
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            Box(Modifier.padding(horizontal = 20.dp, vertical = if (singleLine) 0.dp else 14.dp)) {
                if (text.isEmpty()) BasicText(placeholder, style = textStyle(15.dp.textSize(), theme.textMuted))
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = singleLine,
                    textStyle = textStyle(15.dp.textSize(), theme.textPrimary),
                    cursorBrush = SolidColor(theme.violetLight),
                    keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
                    keyboardActions = KeyboardActions(onDone = { onDone(text) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pressable(pressedScale = 0.97f) { onDone(text) }
                .clip(RoundedCornerShape(percent = 50))
                .background(Brush.horizontalGradient(theme.button)),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(buttonText, style = textStyle(15.dp.textSize(), Color.White, FontWeight.Medium))
        }
        Spacer(Modifier.height(6.dp))
    }
}

/** A section title inside a sheet. */
@Composable
fun SheetSection(text: String) {
    val theme = LocalTheme.current
    BasicText(
        text.uppercase(),
        style = textStyle(11.5.dp.textSize(), theme.violetLight, FontWeight.Medium).copy(letterSpacing = 0.08.em),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp),
    )
}

/** A glass slider from 0 to 1, with its name and value above it. */
@Composable
fun GlassSlider(
    title: String,
    value: Float,
    onChange: (Float) -> Unit,
    valueText: (Float) -> String = { "${(it * 100).roundToInt()}%" },
) {
    val theme = LocalTheme.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    // touched, the track and the knob get a little bigger; a tap glides the knob there
    var touching by remember { mutableStateOf(false) }
    val grow by animateFloatAsState(if (touching) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 520f), label = "grow")
    val shown = remember { Animatable(value) }
    LaunchedEffect(value) {
        if (touching) shown.snapTo(value) else shown.animateTo(value, spring(dampingRatio = 0.86f, stiffness = 420f))
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(title, style = textStyle(14.5.dp.textSize(), theme.textPrimary), modifier = Modifier.weight(1f))
            BasicText(valueText(value), style = textStyle(13.dp.textSize(), theme.textMuted))
        }
        Spacer(Modifier.height(4.dp))
        val thumb = 11.dp
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(30.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        touching = true
                        try {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                            } while (event.changes.any { it.pressed })
                        } finally {
                            touching = false
                        }
                    }
                }
                .pointerInput(Unit) {
                    val r = thumb.toPx()
                    fun at(x: Float) = ((x - r) / (size.width - 2 * r)).coerceIn(0f, 1f)
                    detectTapGestures {
                        touching = false
                        change(at(it.x))
                    }
                }
                .pointerInput(Unit) {
                    val r = thumb.toPx()
                    fun at(x: Float) = ((x - r) / (size.width - 2 * r)).coerceIn(0f, 1f)
                    detectHorizontalDragGestures(
                        onDragStart = { change(at(it.x)) },
                    ) { c, _ ->
                        c.consume()
                        if (at(c.position.x) != current) change(at(c.position.x))
                    }
                },
        ) {
            val r = thumb.toPx() + 2.5.dp.toPx() * grow
            val y = size.height / 2f
            val track = 6.dp.toPx() + 3.dp.toPx() * grow
            val x = r + (size.width - 2 * r) * shown.value.coerceIn(0f, 1f)
            drawLine(theme.track, Offset(r, y), Offset(size.width - r, y), track, StrokeCap.Round)
            drawLine(Brush.horizontalGradient(theme.switchOn, startX = r, endX = size.width - r), Offset(r, y), Offset(x, y), track, StrokeCap.Round)
            drawCircle(Color.Black.copy(alpha = 0.25f), r + 1.5.dp.toPx(), Offset(x, y + 1.dp.toPx()))
            drawCircle(Color.White, r, Offset(x, y))
        }
    }
}

/** The pill of the chosen chip gliding to the one tapped. */
private val ChipSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 420f, visibilityThreshold = 0.5f)

/** A row of choices, one of them picked: its coloured pill glides to the one tapped. */
@Composable
fun <T> ChoiceChips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, swatch: ((T) -> Color?)? = null) {
    val theme = LocalTheme.current
    val index = options.indexOf(selected)
    // where each chip is in the row, and where the pill is
    val places = remember { mutableStateMapOf<Int, Rect>() }
    val x = remember { Animatable(0f) }
    val w = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    val target = places[index]
    LaunchedEffect(index, target) {
        val r = target ?: return@LaunchedEffect
        if (!placed) {
            x.snapTo(r.left)
            w.snapTo(r.width)
            placed = true
            return@LaunchedEffect
        }
        launch { x.animateTo(r.left, ChipSpring) }
        w.animateTo(r.width, ChipSpring)
    }
    val pill = remember(theme) { theme.switchOn }
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .drawBehind {
                if (!placed || index < 0) return@drawBehind
                val left = x.value
                val width = w.value
                drawRoundRect(
                    Brush.horizontalGradient(pill, startX = left, endX = left + width),
                    topLeft = Offset(left, 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { i, option ->
            val on = option == selected
            val text by animateColorAsState(if (on) Color.White else theme.textPrimary, tween(220), label = "chip")
            Row(
                Modifier
                    .onPlaced { places[i] = it.boundsInParent() }
                    .clip(RoundedCornerShape(percent = 50))
                    .then(
                        // the chosen one has the gliding pill under it (its own until the pill is placed)
                        when {
                            on && placed -> Modifier
                            on -> Modifier.background(Brush.horizontalGradient(theme.switchOn))
                            else -> Modifier.background(Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x14FFFFFF))))
                        },
                    )
                    .pressable(pressedScale = 0.95f) { onSelect(option) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                swatch?.invoke(option)?.let { color ->
                    Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(6.dp))
                }
                BasicText(label(option), style = textStyle(13.dp.textSize(), text, FontWeight.Medium))
            }
        }
    }
}

/** A wide button at the bottom of a sheet. */
@Composable
fun SheetButton(text: String, onClick: () -> Unit) {
    val theme = LocalTheme.current
    Box(
        Modifier
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(48.dp)
            .pressable(pressedScale = 0.97f, onClick = onClick)
            .clip(RoundedCornerShape(percent = 50))
            .background(Brush.horizontalGradient(theme.button)),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = textStyle(15.dp.textSize(), Color.White, FontWeight.Medium))
    }
}

/** A paragraph of help text inside a sheet. */
@Composable
fun SheetText(text: String) {
    val theme = LocalTheme.current
    BasicText(
        text,
        style = textStyle(13.5.dp.textSize(), theme.textSecondary),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
    )
}
