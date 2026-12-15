package io.github.akiraaa47sketch.launcher.ui.drawer

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import io.github.akiraaa47sketch.launcher.ui.drag.AppDragSource
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.home.AppTile
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.search
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.launch
import java.text.Normalizer
import kotlin.math.max
import android.graphics.Rect as AndroidRect

private val Marks = Regex("\\p{Mn}+")

private fun normalize(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Marks, "").lowercase()

/** The size of the app tiles of the drawer (their icons are made ahead of time at 0.8 of it). */
fun drawerTileSize(columns: Int, iconScale: Float): Dp = 60.dp * iconScale * (if (columns > 4) 0.86f else 1f)

/** All apps, in a glass sheet with search. In pick mode a tap picks the app instead. */
@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    labels: Map<String, String>,
    topInset: Dp,
    bottomInset: Dp,
    pickTitle: String?,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onClose: () -> Unit,
    columns: Int = 4,
    iconScale: Float = 1f,
    showLabels: Boolean = true,
    gridState: LazyGridState = rememberLazyGridState(),
    /** How open the drawer is (0..1), read while drawing: the icons come in row by row. */
    progress: () -> Float = { 1f },
    /** The drawer follows the finger down by [Float] px... */
    onDragBy: ((Float) -> Unit)? = null,
    /** ...and then settles, open or closed, from the speed of the finger (px/s). */
    onDragEnd: ((Float) -> Unit)? = null,
    /** Long press and move: the app is carried out of the drawer (see [AppDragSource]). */
    dragSource: AppDragSource? = null,
    /** Hidden, the drawer forgets the search and goes back to the top. */
    visible: Boolean = true,
) {
    val theme = LocalTheme.current
    var query by remember { mutableStateOf("") }
    LaunchedEffect(visible) {
        if (!visible) {
            query = ""
            gridState.scrollToItem(0)
        }
    }
    // the names, without accents and in lower case, worked out once
    val searchable = remember(apps, labels) {
        apps.map { it to normalize(labels[it.key] ?: it.label) }
    }
    val filtered = remember(searchable, query) {
        val q = normalize(query.trim())
        if (q.isEmpty()) apps
        else searchable.filter { (_, name) -> name.contains(q) }
            .sortedBy { (_, name) -> if (name.startsWith(q)) 0 else 1 }
            .map { it.first }
    }
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val close by rememberUpdatedState(onClose)
    val dragBy by rememberUpdatedState(onDragBy)
    val dragEnd by rememberUpdatedState(onDragEnd)
    // without a host that moves the drawer, it moves by itself
    var ownOffset by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val closeDistance = with(density) { 140.dp.toPx() }
    var pulled by remember { mutableFloatStateOf(0f) }

    fun pull(dy: Float) {
        pulled = (pulled + dy).coerceAtLeast(0f)
        val host = dragBy
        if (host != null) host(dy) else ownOffset = pulled
    }

    fun letGo(velocity: Float) {
        val host = dragEnd
        if (host != null) {
            host(velocity)
        } else if (pulled > closeDistance || velocity > 2500f) {
            close()
        } else {
            scope.launch { animate(ownOffset, 0f) { v, _ -> ownOffset = v } }
        }
        pulled = 0f
    }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pulled > 0f && available.y < 0f) {
                    val used = max(available.y, -pulled)
                    pull(used)
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    pull(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pulled <= 0f) return Velocity.Zero
                letGo(available.y)
                return available
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = ownOffset }
            .nestedScroll(connection),
    ) {
        GlassBox(
            modifier = Modifier.fillMaxSize(),
            shape = GlassShape(34.dp, 34.dp, 0.dp, 0.dp),
            style = GlassStyle.Drawer,
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = topInset + 10.dp),
        ) {
            // Handle + header: dragging it down closes the drawer.
            Column(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        val tracker = VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = { tracker.resetTracking() },
                            onDragEnd = { letGo(tracker.calculateVelocity().y) },
                            onDragCancel = { letGo(0f) },
                            onVerticalDrag = { change, amount ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                pull(amount)
                            },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .padding(top = 6.dp, bottom = 14.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(theme.textPrimary.copy(alpha = 0.35f)),
                )
                if (pickTitle != null) {
                    BasicText(
                        pickTitle,
                        style = textStyle(16.dp.textSize(), theme.textPrimary, FontWeight.Medium),
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                SearchField(
                    query = query,
                    onQuery = { query = it },
                    onGo = {
                        filtered.firstOrNull()?.let { onApp(it, null) }
                        focus.clearFocus()
                    },
                    modifier = Modifier
                        .padding(horizontal = 18.dp)
                        .fillMaxWidth()
                        .height(50.dp),
                )
                Spacer(Modifier.height(10.dp))
            }
            val rise = with(density) { 36.dp.toPx() }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = bottomInset + 24.dp),
            ) {
                itemsIndexed(filtered, key = { _, app -> app.key }, contentType = { _, _ -> "app" }) { index, app ->
                    AppTile(
                        app = app,
                        label = labels[app.key] ?: app.label,
                        tileSize = drawerTileSize(columns, iconScale),
                        labelSize = 12.dp.textSize(),
                        labelBaseline = 15.dp,
                        labelHeight = if (showLabels) 30.dp else 8.dp,
                        showLabel = showLabels,
                        onClick = { bounds -> onApp(app, bounds) },
                        onLongClick = { onAppLongPress(app) },
                        dragSource = dragSource,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .graphicsLayer {
                                // row by row while the drawer opens: the first rows on screen first
                                val row = (index / columns - gridState.firstVisibleItemIndex / columns).coerceIn(0, 8)
                                val t = ((progress() - 0.12f - row * 0.06f) / 0.5f).coerceIn(0f, 1f)
                                if (t < 1f) {
                                    val eased = 1f - (1f - t) * (1f - t)
                                    alpha = eased
                                    translationY = (1f - eased) * rise
                                    scaleX = 0.92f + 0.08f * eased
                                    scaleY = scaleX
                                    compositingStrategy = CompositingStrategy.ModulateAlpha
                                }
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    onGo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    GlassBox(
        modifier = modifier,
        shape = GlassShape.Pill,
        style = GlassStyle.Pill,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(18.dp))
            Glyph(Modifier.size(20.dp)) { search(theme.icon) }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    BasicText("Pesquisar apps", style = textStyle(15.dp.textSize(), theme.textMuted))
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = textStyle(15.dp.textSize(), theme.textPrimary),
                    cursorBrush = SolidColor(theme.violetLight),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onGo() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(44.dp)
                        .pressable(pressedScale = 0.85f) { onQuery("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(Modifier.size(16.dp)) { close(theme.icon) }
                }
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}
