package io.github.akiraaa47sketch.launcher.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import io.github.akiraaa47sketch.launcher.ui.motion.NoStretch
import androidx.compose.foundation.gestures.Orientation
import io.github.akiraaa47sketch.launcher.ui.motion.ScrollFeel
import io.github.akiraaa47sketch.launcher.ui.motion.feelItem
import io.github.akiraaa47sketch.launcher.ui.motion.rememberScrollFeel
import io.github.akiraaa47sketch.launcher.ui.motion.watchFinger
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.AppLibrary
import io.github.akiraaa47sketch.launcher.data.DrawerStyle
import io.github.akiraaa47sketch.launcher.data.LibraryFolder
import io.github.akiraaa47sketch.launcher.ui.drag.AppDragSource
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.home.AppTile
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.search
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.launch
import java.text.Normalizer
import kotlin.math.max
import android.graphics.Rect as AndroidRect

private val Marks = Regex("\\p{Mn}+")

internal fun normalize(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Marks, "").lowercase()

/** The size of the app tiles of the drawer (their icons are made ahead of time at 0.8 of it). */
fun drawerTileSize(columns: Int, iconScale: Float): Dp = 60.dp * iconScale * (if (columns > 4) 0.86f else 1f)

/**
 * All apps, in a glass sheet with search: as a library of folders by category
 * ([DrawerStyle.Library]) or as one alphabetical grid. In pick mode a tap picks
 * the app instead.
 */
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
    style: DrawerStyle = DrawerStyle.Library,
    /** The folders of the library (made from [apps] alone when not given). */
    library: List<LibraryFolder>? = null,
    /** The folders of the library are being put in another order (they wiggle; see [LibraryFolders]). */
    arranging: Boolean = false,
    onArranging: (Boolean) -> Unit = {},
    /** The folders were put in this order (their ids). */
    onArranged: (List<String>) -> Unit = {},
    /** Back to the automatic order of the folders; null while it is the automatic one. */
    onResetOrder: (() -> Unit)? = null,
) {
    val theme = LocalTheme.current
    val isLibrary = style == DrawerStyle.Library
    var query by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    // the folder shown open, and how open it is (0..1)
    var openFolder by remember { mutableStateOf<OpenFolder?>(null) }
    val folderProgress = remember { Animatable(0f) }
    val drawerPlace = remember { arrayOfNulls<LayoutCoordinates>(1) }

    val arrangingNow by rememberUpdatedState(arranging)
    val setArranging by rememberUpdatedState(onArranging)
    LaunchedEffect(visible) {
        if (!visible) {
            if (arrangingNow) setArranging(false)
            query = ""
            focus.clearFocus()
            openFolder = null
            folderProgress.snapTo(0f)
            gridState.scrollToItem(0)
            listState.scrollToItem(0)
        }
    }
    // the glass reads where it is while the folder opens and the library moves back
    LaunchedEffect(Unit) {
        snapshotFlow { folderProgress.value }.collect {
            GlassPositions.refresh()
            withFrameNanos { }
            GlassPositions.refresh()
        }
    }

    fun showFolder(folder: LibraryFolder, bounds: Rect) {
        val root = drawerPlace[0]?.takeIf { it.isAttached }
        val origin = if (root != null) bounds.translate(-root.positionInRootOrZero()) else bounds
        openFolder = OpenFolder(folder, origin)
        scope.launch {
            folderProgress.snapTo(0f)
            folderProgress.animateTo(1f, FolderSpring)
        }
    }

    fun hideFolder() {
        if (openFolder == null) return
        scope.launch {
            folderProgress.animateTo(0f, FolderCloseSpring)
            openFolder = null
        }
    }

    val canArrange = isLibrary && pickTitle == null
    val arrangingShown = arranging && canArrange
    val listing = isLibrary && !arrangingShown && (searchFocused || query.isNotEmpty() || pickTitle != null)

    fun cancelSearch() {
        query = ""
        focus.clearFocus()
    }

    // arranging: no search, no open folder
    LaunchedEffect(arrangingShown) {
        if (arrangingShown) {
            cancelSearch()
            hideFolder()
        }
    }

    BackHandler(
        enabled = visible && (
            arrangingShown || openFolder != null ||
                (isLibrary && pickTitle == null && (searchFocused || query.isNotEmpty()))
            ),
    ) {
        when {
            arrangingShown -> onArranging(false)
            openFolder != null -> hideFolder()
            else -> cancelSearch()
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
    val folders = library ?: remember(apps) { AppLibrary.build(apps, emptyMap(), emptyList(), 0L) }

    val density = LocalDensity.current
    val close by rememberUpdatedState(onClose)
    val dragBy by rememberUpdatedState(onDragBy)
    val dragEnd by rememberUpdatedState(onDragEnd)
    // without a host that moves the drawer, it moves by itself
    var ownOffset by remember { mutableFloatStateOf(0f) }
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
            .onPlaced { drawerPlace[0] = it }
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
                .padding(top = topInset + 10.dp)
                .graphicsLayer {
                    // the library moves back a little while a folder is open
                    val f = folderProgress.value
                    if (f > 0f) {
                        val scale = 1f - 0.05f * f
                        scaleX = scale
                        scaleY = scale
                    }
                },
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
                val go = {
                    filtered.firstOrNull()?.let { onApp(it, null) }
                    focus.clearFocus()
                }
                if (arrangingShown) {
                    ArrangeBar(
                        onReset = onResetOrder,
                        onDone = { onArranging(false) },
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .fillMaxWidth()
                            .height(48.dp),
                    )
                } else if (isLibrary) {
                    LibrarySearchBar(
                        query = query,
                        onQuery = { query = it },
                        onFocus = { searchFocused = it },
                        onGo = go,
                        onCancel = ::cancelSearch,
                        placeholder = if (pickTitle != null) "Pesquisar apps" else "Biblioteca de Apps",
                        centered = pickTitle == null,
                        showCancel = listing && pickTitle == null,
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .fillMaxWidth()
                            .height(48.dp),
                    )
                } else {
                    SearchField(
                        query = query,
                        onQuery = { query = it },
                        onGo = go,
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .fillMaxWidth()
                            .height(50.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (isLibrary) {
                    val shown by animateFloatAsState(if (listing) 1f else 0f, tween(220), label = "list")
                    if (shown < 1f) {
                        LibraryFolders(
                            folders = folders,
                            state = gridState,
                            bottomInset = bottomInset,
                            progress = progress,
                            openFolder = openFolder?.folder?.id,
                            onApp = onApp,
                            onAppLongPress = onAppLongPress,
                            dragSource = dragSource,
                            onOpenFolder = ::showFolder,
                            arranging = arrangingShown,
                            onArranging = { on -> if (canArrange) onArranging(on) },
                            onArranged = onArranged,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = 1f - shown
                                    val scale = 1f - 0.04f * shown
                                    scaleX = scale
                                    scaleY = scale
                                },
                        )
                    }
                    if (shown > 0f) {
                        AppList(
                            apps = apps,
                            filtered = filtered,
                            searching = query.isNotBlank(),
                            labels = labels,
                            state = listState,
                            bottomInset = bottomInset,
                            onApp = onApp,
                            onAppLongPress = onAppLongPress,
                            dragSource = dragSource,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = shown
                                    translationY = (1f - shown) * 24.dp.toPx()
                                },
                        )
                    }
                } else {
                    AppGridContent(
                        apps = filtered,
                        labels = labels,
                        columns = columns,
                        iconScale = iconScale,
                        showLabels = showLabels,
                        gridState = gridState,
                        bottomInset = bottomInset,
                        progress = progress,
                        onApp = onApp,
                        onAppLongPress = onAppLongPress,
                        dragSource = dragSource,
                    )
                }
            }
        }
        openFolder?.let { open ->
            FolderPanel(
                open = open,
                progress = { folderProgress.value },
                labels = labels,
                columns = columns,
                iconScale = iconScale,
                showLabels = showLabels,
                topInset = topInset,
                bottomInset = bottomInset,
                onApp = onApp,
                onAppLongPress = onAppLongPress,
                dragSource = dragSource,
                onClose = ::hideFolder,
            )
        }
    }
}

private val FolderSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 380f, visibilityThreshold = 0.001f)
private val FolderCloseSpring = spring<Float>(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = 0.001f)

private fun LayoutCoordinates.positionInRootOrZero(): Offset =
    if (isAttached) localToRoot(Offset.Zero) else Offset.Zero

/** Every app in one alphabetical grid (the classic drawer). */
@Composable
private fun AppGridContent(
    apps: List<AppInfo>,
    labels: Map<String, String>,
    columns: Int,
    iconScale: Float,
    showLabels: Boolean,
    gridState: LazyGridState,
    bottomInset: Dp,
    progress: () -> Float,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    dragSource: AppDragSource?,
) {
    val rise = with(LocalDensity.current) { 36.dp.toPx() }
    val feel = rememberDrawerFeel()
    NoStretch {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .nestedScroll(feel.connection)
            .watchFinger(feel),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = bottomInset + 24.dp),
    ) {
        itemsIndexed(apps, key = { _, app -> app.key }, contentType = { _, _ -> "app" }) { index, app ->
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
                    .feelItem(feel)
                    .padding(top = 6.dp)
                    .graphicsLayer {
                        // row by row while the drawer opens: the first rows on screen first
                        val row = (index / columns - gridState.firstVisibleItemIndex / columns).coerceIn(0, 8)
                        entrance(progress(), row, rise)
                    },
            )
        }
    }
    }
}

/**
 * How the lists of the drawer scroll: they give like rubber at the bottom and bounce when
 * a fling hits an end, and the apps away from the finger trail a little behind it. (A pull
 * down from the top is the drawer's: it closes.)
 */
@Composable
internal fun rememberDrawerFeel(): ScrollFeel =
    rememberScrollFeel(Orientation.Vertical, reach = 64.dp, trail = 14.dp, pullStart = false)

/** How an item of row [row] (counted from the top of the screen) comes in while the drawer opens. */
internal fun androidx.compose.ui.graphics.GraphicsLayerScope.entrance(progress: Float, row: Int, rise: Float) {
    val t = ((progress - 0.12f - row * 0.06f) / 0.5f).coerceIn(0f, 1f)
    if (t < 1f) {
        val eased = 1f - (1f - t) * (1f - t)
        alpha = eased
        translationY = (1f - eased) * rise
        scaleX = 0.92f + 0.08f * eased
        scaleY = scaleX
        compositingStrategy = CompositingStrategy.ModulateAlpha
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

/** In place of the search while the folders are being arranged: what to do, and "Concluído". */
@Composable
private fun ArrangeBar(onReset: (() -> Unit)?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(start = 4.dp)) {
            BasicText(
                "Organizar pastas",
                style = textStyle(16.dp.textSize(), theme.textPrimary, FontWeight.Medium),
                maxLines = 1,
            )
            BasicText(
                "Segure uma pasta e arraste",
                style = textStyle(12.5.dp.textSize(), theme.textMuted),
                maxLines = 1,
            )
        }
        if (onReset != null) {
            BasicText(
                "Automática",
                style = textStyle(14.dp.textSize(), theme.textSecondary, FontWeight.Medium),
                modifier = Modifier
                    .padding(end = 14.dp)
                    .pressable(pressedScale = 0.9f, onClick = onReset)
                    .semantics { contentDescription = "Voltar à ordem automática das pastas" },
            )
        }
        GlassBox(
            modifier = Modifier
                .height(40.dp)
                .pressable(pressedScale = 0.92f, bounce = true, onClick = onDone),
            shape = GlassShape.Pill,
            style = GlassStyle.Pill.copy(tint = theme.violet.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                "Concluído",
                style = textStyle(15.dp.textSize(), theme.textPrimary, FontWeight.Medium),
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }
}
