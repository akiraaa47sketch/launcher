package io.github.akiraaa47sketch.launcher.ui.home

import android.graphics.Rect as AndroidRect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.Slot
import io.github.akiraaa47sketch.launcher.ui.drag.AppDragSource
import io.github.akiraaa47sketch.launcher.ui.drag.DragController
import io.github.akiraaa47sketch.launcher.ui.drag.DragPayload
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.theme.LabelShadow
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlin.math.min

/**
 * A folder of the home screen, open: [key] is the folder, [origin] its tile on the
 * screen (window px), where it grows from; with [rename] its name is ready to change.
 */
@Immutable
data class OpenFolder(val key: String, val origin: Rect? = null, val rename: Boolean = false)

/** Apps side by side in an open folder. */
private const val FOLDER_COLUMNS = 3

/** Rows of apps seen at once; more scroll. */
private const val FOLDER_ROWS = 4

/**
 * An open folder over the home screen: its name, which can be changed, and its
 * apps on glass. It grows out of its tile and shrinks back into it. An app held
 * and moved is carried out of it (the folder closes); a tap outside closes it.
 */
@Composable
fun FolderPopup(
    open: OpenFolder?,
    model: HomeModel,
    settings: LauncherSettings,
    topInset: Dp,
    bottomInset: Dp,
    onClose: () -> Unit,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppMenu: (AppInfo, Slot) -> Unit,
    onRename: (key: String, name: String) -> Unit,
    drag: DragController? = null,
) {
    // the folder shown last: it stays while it shrinks away
    val last = remember { arrayOfNulls<OpenFolder>(1) }
    if (open != null) last[0] = open
    val shown = last[0] ?: return
    val progress = remember { Animatable(0f) }
    val isOpen = open != null
    LaunchedEffect(isOpen, shown.key) {
        if (isOpen) {
            progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 340f))
        } else {
            progress.animateTo(0f, spring(dampingRatio = 1f, stiffness = 600f))
        }
    }
    // the glass reads where it is while it moves
    LaunchedEffect(Unit) {
        snapshotFlow { progress.value }.collect {
            GlassPositions.refresh()
            withFrameNanos { }
            GlassPositions.refresh()
        }
    }
    val visible by remember { derivedStateOf { progress.value > 0.001f } }
    if (!isOpen && !visible) return

    val folder = model.layout.folders[shown.key]
    val close by rememberUpdatedState(onClose)
    // the folder is gone (its apps were taken out): nothing left to show
    LaunchedEffect(isOpen, folder == null) {
        if (isOpen && folder == null) close()
    }

    val focus = LocalFocusManager.current
    LaunchedEffect(isOpen) {
        if (!isOpen) focus.clearFocus()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val m = homeMetrics(maxWidth, maxHeight, topInset, bottomInset)
        val tile = m.s(TILE * settings.iconScale)
        val labelArea = if (settings.showLabels) LABEL_AREA else 6f
        val cardWidth = min(maxWidth.value - 56f, 380f).dp
        val rowHeight = tile + m.y(labelArea) + 14.dp

        // the dim behind: a tap on it closes the folder
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.42f))
                .pointerInputCloses(isOpen) { close() },
        )

        // where the card is when open (root px), to grow it out of the tile
        val cardBounds = remember { arrayOfNulls<Rect>(1) }
        Column(
            Modifier
                .align(Alignment.Center)
                .width(cardWidth)
                .padding(bottom = 40.dp)
                .onPlaced { cardBounds[0] = it.boundsInRoot() }
                .graphicsLayer {
                    val p = progress.value
                    val from = shown.origin
                    val to = cardBounds[0]
                    if (from != null && to != null && to.width > 0f) {
                        val s = lerp((from.width / to.width).coerceIn(0.05f, 1f), 1f, p)
                        scaleX = s
                        scaleY = s
                        translationX = (from.center.x - to.center.x) * (1f - p)
                        translationY = (from.center.y - to.center.y) * (1f - p)
                    }
                    alpha = (p * 1.8f).coerceIn(0f, 1f)
                },
        ) {
            GlassBox(
                modifier = Modifier
                    .fillMaxWidth()
                    // taps between the apps don't close it
                    .pointerInputCloses(false) {},
                shape = GlassShape(34.dp),
                style = GlassStyle.Card,
            ) {
              Column(Modifier.fillMaxWidth()) {
                // the name on the glass: above it, what is behind would show through the letters
                FolderName(
                    key = shown.key,
                    name = folder?.name ?: "",
                    rename = shown.rename && isOpen,
                    onRename = onRename,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp),
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = rowHeight * FOLDER_ROWS + 28.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val apps = folder?.apps.orEmpty().mapIndexedNotNull { i, key -> model.app(key)?.let { i to it } }
                    for (row in apps.chunked(FOLDER_COLUMNS)) {
                        Row(Modifier.fillMaxWidth()) {
                            for ((index, app) in row) {
                                val slot = Slot.Folder(shown.key, index)
                                Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                    AppTile(
                                        app = app,
                                        label = model.label(app),
                                        tileSize = tile,
                                        labelSize = m.s(11.3f).textSize(),
                                        labelBaseline = m.y(13.8f),
                                        labelHeight = m.y(labelArea),
                                        showLabel = settings.showLabels,
                                        onClick = { bounds -> onApp(app, bounds) },
                                        onLongClick = { onAppMenu(app, slot) },
                                        dragSource = drag?.let { d ->
                                            AppDragSource { a, start -> d.start(DragPayload.App(a, slot), start) }
                                        },
                                    )
                                }
                            }
                            repeat(FOLDER_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
              }
            }
        }
    }
}

/** The name of the folder, at the top of its glass: a tap changes it. */
@Composable
private fun FolderName(
    key: String,
    name: String,
    rename: Boolean,
    onRename: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var value by remember(key) { mutableStateOf(TextFieldValue(name, TextRange(name.length))) }
    var focused by remember { mutableStateOf(false) }
    // changed elsewhere (or the folder was renamed while closed)
    if (!focused && value.text != name) value = TextFieldValue(name, TextRange(name.length))
    LaunchedEffect(rename) {
        if (rename) {
            focus.requestFocus()
            value = value.copy(selection = TextRange(0, value.text.length))
        }
    }
    val fieldShape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = {
            value = it
            if (it.text != name) onRename(key, it.text)
        },
        singleLine = true,
        textStyle = textStyle(23.dp.textSize(), theme.textPrimary, FontWeight.SemiBold, LabelShadow),
        cursorBrush = SolidColor(theme.textPrimary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .onFocusChanged { state ->
                if (focused && !state.isFocused && value.text.isBlank()) onRename(key, "Pasta")
                focused = state.isFocused
            }
            .background(if (focused) theme.textPrimary.copy(alpha = 0.12f) else Color.Transparent, fieldShape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { contentDescription = "Nome da pasta" },
    )
}

/** Takes the taps that land here, so they don't reach what is behind: [onTap] when [enabled]. */
private fun Modifier.pointerInputCloses(enabled: Boolean, onTap: () -> Unit): Modifier =
    pointerInput(enabled) { detectTapGestures { if (enabled) onTap() } }
