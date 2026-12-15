package io.github.akiraaa47sketch.launcher.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.home.AppIconImage
import io.github.akiraaa47sketch.launcher.ui.home.GlassTile
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.theme.Palette
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle

private class Holder<T>(var value: T? = null)

/** A glass panel sliding up from the bottom over a dimmed screen. */
@Composable
fun <T : Any> GlassSheet(
    value: T?,
    onDismiss: () -> Unit,
    bottomInset: Dp,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    val last = remember { Holder<T>() }
    if (value != null) last.value = value
    val visible = value != null
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Palette.Scrim)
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
    Column(Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
        BasicText(text, style = textStyle(18.dp.textSize(), Palette.TextPrimary, FontWeight.Medium))
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            BasicText(subtitle, style = textStyle(13.dp.textSize(), Palette.TextMuted))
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
    onClick: () -> Unit,
) {
    val color = if (destructive) Color(0xFFFF9DB5) else Palette.TextPrimary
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
            Glyph(Modifier.size(21.dp)) { icon(if (destructive) color else Palette.Icon) }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            BasicText(text, style = textStyle(15.5.dp.textSize(), color), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                BasicText(
                    subtitle, style = textStyle(12.5.dp.textSize(), Palette.TextMuted),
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
    Box(
        Modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (checked) Brush.horizontalGradient(listOf(Color(0xFF8B5CF6), Color(0xFFB794FF)))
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
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassTile(size = 52.dp, onClick = {}) {
            AppIconImage(app, 40.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            BasicText(label, style = textStyle(17.dp.textSize(), Palette.TextPrimary, FontWeight.Medium))
            Spacer(Modifier.height(2.dp))
            BasicText(
                app.packageName, style = textStyle(12.dp.textSize(), Palette.TextMuted),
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
    onDone: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
        GlassBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = GlassShape.Pill,
            style = GlassStyle.Pill,
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.padding(horizontal = 20.dp)) {
                if (text.isEmpty()) BasicText(placeholder, style = textStyle(15.dp.textSize(), Palette.TextMuted))
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = textStyle(15.dp.textSize(), Palette.TextPrimary),
                    cursorBrush = SolidColor(Palette.VioletLight),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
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
                .background(Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFFA78BFA)))),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(buttonText, style = textStyle(15.dp.textSize(), Color.White, FontWeight.Medium))
        }
        Spacer(Modifier.height(6.dp))
    }
}
