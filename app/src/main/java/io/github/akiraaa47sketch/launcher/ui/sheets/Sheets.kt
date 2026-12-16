package io.github.akiraaa47sketch.launcher.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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

/** A glass panel sliding up from the bottom over a dimmed screen. */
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
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sheetMax = this.maxHeight * maxHeight
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(theme.scrim.copy(alpha = theme.scrim.alpha * scrim))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            GlassBox(
                modifier = Modifier
                    .padding(start = 10.dp, end = 10.dp, bottom = bottomInset + 10.dp)
                    .widthIn(max = 560.dp)
                    .heightIn(max = sheetMax)
                    .fillMaxWidth()
                    // swallow taps so they don't reach the scrim
                    .pointerInput(Unit) { detectTapGestures { } },
                shape = GlassShape(30.dp),
                style = GlassStyle.Sheet,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                ) {
                    last.value?.let { content(it) }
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

/** A small glass on/off switch. */
@Composable
fun GlassSwitch(checked: Boolean) {
    val theme = LocalTheme.current
    Box(
        Modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (checked) Brush.horizontalGradient(theme.switchOn)
                else Brush.horizontalGradient(listOf(Color(0x33FFFFFF), Color(0x22FFFFFF))),
            ),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(3.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White),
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
    onDone: (String) -> Unit,
) {
    val theme = LocalTheme.current
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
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
                    val r = thumb.toPx()
                    fun at(x: Float) = ((x - r) / (size.width - 2 * r)).coerceIn(0f, 1f)
                    detectTapGestures { change(at(it.x)) }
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
            val r = thumb.toPx()
            val y = size.height / 2f
            val track = 6.dp.toPx()
            val x = r + (size.width - 2 * r) * current
            drawLine(theme.track, Offset(r, y), Offset(size.width - r, y), track, StrokeCap.Round)
            drawLine(Brush.horizontalGradient(theme.switchOn, startX = r, endX = size.width - r), Offset(r, y), Offset(x, y), track, StrokeCap.Round)
            drawCircle(Color.Black.copy(alpha = 0.25f), r + 1.5.dp.toPx(), Offset(x, y + 1.dp.toPx()))
            drawCircle(Color.White, r, Offset(x, y))
        }
    }
}

/** A row of choices, one of them picked. */
@Composable
fun <T> ChoiceChips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, swatch: ((T) -> Color?)? = null) {
    val theme = LocalTheme.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val on = option == selected
            Row(
                Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (on) Brush.horizontalGradient(theme.switchOn) else Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x14FFFFFF))))
                    .pressable(pressedScale = 0.95f) { onSelect(option) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                swatch?.invoke(option)?.let { color ->
                    Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(6.dp))
                }
                BasicText(label(option), style = textStyle(13.dp.textSize(), if (on) Color.White else theme.textPrimary, FontWeight.Medium))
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
