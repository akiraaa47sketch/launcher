package io.github.akiraaa47sketch.launcher.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import io.github.akiraaa47sketch.launcher.ui.motion.NoStretch
import io.github.akiraaa47sketch.launcher.ui.motion.feelItem
import io.github.akiraaa47sketch.launcher.ui.motion.watchFinger
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.AppLibrary
import io.github.akiraaa47sketch.launcher.data.LibraryFolder
import io.github.akiraaa47sketch.launcher.ui.drag.AppDragSource
import io.github.akiraaa47sketch.launcher.ui.drag.DragStart
import io.github.akiraaa47sketch.launcher.ui.drag.pressAndDrag
import io.github.akiraaa47sketch.launcher.ui.drag.shownBounds
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.glass.cornerRadius
import io.github.akiraaa47sketch.launcher.ui.home.AppIconImage
import io.github.akiraaa47sketch.launcher.ui.home.AppTile
import io.github.akiraaa47sketch.launcher.ui.home.GlassTile
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.search
import io.github.akiraaa47sketch.launcher.ui.theme.LabelShadow
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import android.graphics.Rect as AndroidRect

/** A folder of the library shown open, grown out of its card at [origin] (px, in the drawer). */
@Immutable
internal class OpenFolder(val folder: LibraryFolder, val origin: Rect)

/** The sizes of the library in a drawer [width] wide (the icons are made ahead of time at these sizes). */
@Immutable
class LibraryMetrics(width: Dp) {
    val side: Dp = 22.dp
    val gap: Dp = 18.dp
    /** A folder card (square), as in the iPhone: three big apps and four small ones. */
    val card: Dp = ((width - side * 2 - gap) / 2).coerceAtLeast(80.dp)
    val pad: Dp = card * 0.084f
    val big: Dp = card * 0.379f
    val inner: Dp = card * 0.079f
    val small: Dp = big * 0.4f
    val smallGap: Dp = big * 0.12f
    val bigIcon: Dp = big * 0.8f
    val smallIcon: Dp = small * 0.84f
    val corner: Dp = card * 0.15f
}

/** The glass of the folders: a little lighter than the drawer, like the iPhone's. */
private val FolderStyle = GlassStyle.Card.copy(tint = Color(0xFF5B4790).copy(alpha = 0.24f), bevel = 12.dp)

/** An open folder: more opaque, so its names read well. */
private val PanelStyle = GlassStyle.Card.copy(tint = Color(0xFF241840).copy(alpha = 0.62f), bevel = 16.dp)

internal fun LayoutCoordinates.windowRect(): AndroidRect? {
    if (!isAttached) return null
    val r = boundsInWindow()
    return AndroidRect(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
}

// ------------------------------------------------------------------ folders

/** A folder of the library carried by the finger, to put it somewhere else. */
@Stable
private class FolderDrag(
    val id: String,
    /** Where it was in the grid when it was picked up (px, as the grid's layout info has it). */
    val start: IntOffset,
    val size: IntSize,
) {
    /** How far the finger moved since (px). */
    var moved by mutableStateOf(Offset.Zero)

    /** Where its middle is now, in the same terms as [start]. */
    val center: Offset get() = Offset(start.x + moved.x + size.width / 2f, start.y + moved.y + size.height / 2f)
}

/** The folders slide to their new places like this while one is carried. */
private val ReflowSpring = spring(dampingRatio = 0.86f, stiffness = 520f, visibilityThreshold = IntOffset.VisibilityThreshold)

/** A folder put down glides into its place. */
private val DropSpring = spring(dampingRatio = 0.8f, stiffness = 480f, visibilityThreshold = Offset.VisibilityThreshold)

/**
 * The folders, two by two, each with its name below.
 *
 * Holding a folder (its glass or its name, not one of its apps) picks it up and
 * starts [arranging]: the folders wiggle, a short hold on any of them picks it up,
 * and the others make room while it is carried. Where they end up is told to
 * [onArranged] (their ids, the first first).
 */
@Composable
internal fun LibraryFolders(
    folders: List<LibraryFolder>,
    state: LazyGridState,
    bottomInset: Dp,
    progress: () -> Float,
    /** The id of the folder shown open: its card makes way for it. */
    openFolder: String?,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    dragSource: AppDragSource?,
    onOpenFolder: (LibraryFolder, Rect) -> Unit,
    modifier: Modifier = Modifier,
    arranging: Boolean = false,
    onArranging: (Boolean) -> Unit = {},
    onArranged: (List<String>) -> Unit = {},
) {
    val theme = LocalTheme.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rise = with(density) { 36.dp.toPx() }
    val scope = rememberCoroutineScope()

    // the order shown while a folder is carried (and until the new order comes back saved)
    var order by remember { mutableStateOf<List<String>?>(null) }
    var drag by remember { mutableStateOf<FolderDrag?>(null) }
    // the folder just put down, gliding into its place
    var dropped by remember { mutableStateOf<String?>(null) }
    val dropOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    LaunchedEffect(folders) {
        if (drag == null) order = null
    }
    val shown = remember(folders, order) { order?.let { AppLibrary.arranged(folders, it) } ?: folders }
    val currentShown by rememberUpdatedState(shown)
    val isArranging by rememberUpdatedState(arranging)
    val wiggle = if (arranging) rememberInfiniteTransition(label = "wiggle") else null
    val phase = wiggle?.animateFloat(
        0f, 1f, infiniteRepeatable(tween(620, easing = LinearEasing)), label = "phase",
    )
    // where each folder is (to know which one the finger holds)
    val places = remember { HashMap<String, LayoutCoordinates>() }
    val box = remember { arrayOfNulls<LayoutCoordinates>(1) }

    /** Swaps the carried folder with the one under its middle, if any. */
    fun reflow() {
        val d = drag ?: return
        val info = state.layoutInfo
        val center = d.center
        val under = info.visibleItemsInfo.firstOrNull { item ->
            item.key != d.id &&
                center.x >= item.offset.x && center.x < item.offset.x + item.size.width &&
                center.y >= item.offset.y && center.y < item.offset.y + item.size.height
        } ?: return
        val ids = order ?: currentShown.map { it.id }
        val moved = AppLibrary.moved(ids, ids.indexOf(d.id), ids.indexOf(under.key as String))
        if (moved != ids) {
            // the grid keeps its place by the first folder shown: moving that one would
            // scroll the grid after it. It stays where it is instead.
            state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
            order = moved
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun pickUp(id: String) {
        val item = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id } ?: return
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!isArranging) onArranging(true)
        order = currentShown.map { it.id }
        dropped = null
        drag = FolderDrag(id, item.offset, item.size)
    }

    fun putDown() {
        val d = drag ?: return
        val ids = order ?: currentShown.map { it.id }
        // from where it is now to its place
        val now = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == d.id }?.offset ?: d.start
        drag = null
        dropped = d.id
        scope.launch {
            dropOffset.snapTo(Offset(d.start.x + d.moved.x - now.x, d.start.y + d.moved.y - now.y))
            dropOffset.animateTo(Offset.Zero, DropSpring)
            if (dropped == d.id) dropped = null
        }
        if (ids != folders.map { it.id }) onArranged(ids) else order = null
    }

    // carried near the top or the bottom, the list scrolls (frame by frame, only while it is there)
    LaunchedEffect(drag?.id) {
        if (drag == null) return@LaunchedEffect
        val edge = with(density) { 72.dp.toPx() }
        val fastest = with(density) { 14.dp.toPx() }
        fun speedAt(y: Float): Float {
            val info = state.layoutInfo
            val top = info.viewportStartOffset + edge
            val bottom = info.viewportEndOffset - edge
            return when {
                y < top && state.canScrollBackward -> -fastest * ((top - y) / edge).coerceIn(0f, 1f)
                y > bottom && state.canScrollForward -> fastest * ((y - bottom) / edge).coerceIn(0f, 1f)
                else -> 0f
            }
        }
        snapshotFlow { drag?.let { speedAt(it.center.y) != 0f } == true }
            .distinctUntilChanged()
            .collectLatest { near ->
                while (near) {
                    withFrameNanos { }
                    val d = drag ?: break
                    val speed = speedAt(d.center.y)
                    if (speed == 0f) break
                    if (state.dispatchRawDelta(speed) != 0f) reflow()
                }
            }
    }

    BoxWithConstraints(
        modifier
            .onPlaced { box[0] = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    // the apps and the corner of a folder take their own touches (they are consumed)
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.isConsumed) return@awaitEachGesture
                    val root = box[0]?.takeIf { it.isAttached } ?: return@awaitEachGesture
                    val held = places.entries.firstOrNull { (_, c) ->
                        c.isAttached && root.localBoundingBoxOf(c, clipBounds = false).contains(down.position)
                    }?.key ?: return@awaitEachGesture
                    // arranging, a short hold picks a folder up; otherwise a long press
                    val hold = if (isArranging) 170L else viewConfiguration.longPressTimeoutMillis
                    val slop = viewConfiguration.touchSlop
                    // lifted, moved (the list scrolls) or taken by something else before the time: not held
                    val ended = withTimeoutOrNull(hold) {
                        var done = false
                        while (!done) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            done = change == null || !change.pressed || change.isConsumed ||
                                (change.position - down.position).getDistance() > slop
                        }
                        true
                    }
                    if (ended != null) return@awaitEachGesture
                    pickUp(held)
                    if (drag == null) return@awaitEachGesture
                    try {
                        // carried: the touches are taken before the list sees them (it doesn't scroll)
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                .firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                            drag?.moved = change.position - down.position
                            reflow()
                        }
                    } finally {
                        putDown()
                    }
                }
            },
    ) {
        val m = remember(maxWidth) { LibraryMetrics(maxWidth) }
        val feel = rememberDrawerFeel()
        NoStretch {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(feel.connection)
                .watchFinger(feel),
            contentPadding = PaddingValues(start = m.side, end = m.side, top = 6.dp, bottom = bottomInset + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(m.gap),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(shown, key = { _, folder -> folder.id }, contentType = { _, _ -> "folder" }) { index, folder ->
                val id = folder.id
                val carried = drag?.id == id
                Column(
                    Modifier
                        .zIndex(if (carried || dropped == id) 1f else 0f)
                        .animateItem(fadeInSpec = null, placementSpec = if (carried) null else ReflowSpring, fadeOutSpec = null)
                        .then(if (carried) Modifier else Modifier.feelItem(feel))
                        .onPlaced { places[id] = it }
                        .graphicsLayer {
                            // row by row while the drawer opens
                            val row = (index / 2 - state.firstVisibleItemIndex / 2).coerceIn(0, 8)
                            entrance(progress(), row, rise)
                            val d = drag
                            when {
                                d != null && d.id == id -> {
                                    // under the finger, wherever the grid has put its place meanwhile
                                    val place = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }?.offset ?: d.start
                                    translationX = d.start.x + d.moved.x - place.x
                                    translationY = d.start.y + d.moved.y - place.y
                                    scaleX = 1.07f
                                    scaleY = 1.07f
                                    alpha = 0.94f
                                }
                                dropped == id -> {
                                    translationX = dropOffset.value.x
                                    translationY = dropOffset.value.y
                                }
                                phase != null -> {
                                    // a little wiggle, each folder a bit out of step with the others
                                    val t = (phase.value + (index % 3) * 0.29f + (index % 2) * 0.13f) * 2f * PI.toFloat()
                                    rotationZ = sin(t) * 1.1f
                                    translationY = cos(t) * 0.8.dp.toPx()
                                }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        FolderCard(
                            folder = folder,
                            m = m,
                            hidden = id == openFolder,
                            onApp = onApp,
                            onAppLongPress = onAppLongPress,
                            dragSource = dragSource,
                            onOpen = { bounds -> onOpenFolder(folder, bounds) },
                        )
                        if (arranging) {
                            // the apps don't open while the folders are being arranged
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
                            )
                        }
                    }
                    BasicText(
                        folder.title,
                        style = textStyle(13.5.dp.textSize(), theme.textPrimary, FontWeight.Medium, LabelShadow),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun FolderCard(
    folder: LibraryFolder,
    m: LibraryMetrics,
    hidden: Boolean,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    dragSource: AppDragSource?,
    onOpen: (Rect) -> Unit,
) {
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    // the suggestions show four apps; a bigger folder shows three and a peek at the next four
    val cluster = folder.id != AppLibrary.SUGGESTIONS && folder.apps.size > 4
    val shown = if (cluster) folder.apps.take(3) else folder.apps.take(4)
    GlassBox(
        modifier = Modifier
            .size(m.card)
            .onPlaced { place[0] = it }
            .graphicsLayer { alpha = if (hidden) 0f else 1f },
        shape = GlassShape(m.corner),
        style = FolderStyle,
    ) {
        val step = m.big + m.inner
        shown.forEachIndexed { i, app ->
            LibraryTile(
                app = app,
                size = m.big,
                iconSize = m.bigIcon,
                onApp = onApp,
                onAppLongPress = onAppLongPress,
                dragSource = dragSource,
                modifier = Modifier.offset(x = m.pad + step * (i % 2), y = m.pad + step * (i / 2)),
            )
        }
        if (cluster) {
            Cluster(
                apps = folder.apps.subList(3, min(7, folder.apps.size)),
                m = m,
                title = folder.title,
                modifier = Modifier.offset(x = m.pad + step, y = m.pad + step),
                onClick = { place[0]?.takeIf { it.isAttached }?.let { onOpen(it.shownBounds()) } },
            )
        }
    }
}

/** A big app of a folder: a glass tile, like on the home screen. */
@Composable
private fun LibraryTile(
    app: AppInfo,
    size: Dp,
    iconSize: Dp,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    dragSource: AppDragSource?,
    modifier: Modifier = Modifier,
) {
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    GlassTile(
        size = size,
        modifier = modifier.onPlaced { place[0] = it },
        onLongClick = { onAppLongPress(app) },
        onDragStart = dragSource?.let { source -> { start -> source.start(app, start) } },
        onClick = { onApp(app, place[0]?.windowRect()) },
    ) {
        AppIconImage(app, iconSize)
    }
}

/** The four small apps in the corner of a folder: a tap opens it. */
@Composable
private fun Cluster(
    apps: List<AppInfo>,
    m: LibraryMetrics,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    val fill = theme.lavender.copy(alpha = 0.14f)
    val rim = theme.rimWhite.copy(alpha = 0.24f)
    val margin = (m.big - m.small * 2 - m.smallGap) / 2
    Box(
        modifier
            .size(m.big)
            .pressable(pressedScale = 0.9f, onClick = onClick)
            .clearAndSetSemantics { contentDescription = "Abrir $title" },
    ) {
        apps.forEachIndexed { i, app ->
            Box(
                Modifier
                    .offset(
                        x = margin + (m.small + m.smallGap) * (i % 2),
                        y = margin + (m.small + m.smallGap) * (i / 2),
                    )
                    .size(m.small)
                    .drawBehind {
                        val r = CornerRadius(size.minDimension * 0.3f)
                        drawRoundRect(fill, cornerRadius = r)
                        drawRoundRect(rim, cornerRadius = r, style = Stroke(width = 0.8.dp.toPx()))
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppIconImage(app, m.smallIcon)
            }
        }
    }
}

// -------------------------------------------------------------- open folder

/** Clips the panel to the part of it that has grown so far. */
private class GrowShape(private val height: Float, private val corner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(0f, 0f, size.width, min(height, size.height), CornerRadius(corner)))

    override fun equals(other: Any?) = other is GrowShape && other.height == height && other.corner == corner
    override fun hashCode() = height.hashCode() * 31 + corner.hashCode()
}

/** Keeps the scrolling of the open folder from pulling the drawer closed. */
private val KeepScroll = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = available
    override suspend fun onPostFling(consumed: Velocity, available: Velocity) = available
}

/** A folder open over the library: all its apps, with their names. It grows out of its card. */
@Composable
internal fun FolderPanel(
    open: OpenFolder,
    progress: () -> Float,
    labels: Map<String, String>,
    columns: Int,
    iconScale: Float,
    showLabels: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    dragSource: AppDragSource?,
    onClose: () -> Unit,
) {
    val theme = LocalTheme.current
    val corner = cornerRadius(30.dp)
    // the corners of the card it grows from (a card is rounded by 0.15 of its side)
    val cornerScale = cornerRadius(100.dp) / 100.dp
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tile = drawerTileSize(columns, iconScale)
        val rowHeight = tile + (if (showLabels) 36.dp else 14.dp)
        val rows = (open.folder.apps.size + columns - 1) / columns
        val width = maxWidth - 32.dp
        val header = 66.dp
        val room = (maxHeight - topInset - bottomInset - 96.dp).coerceAtLeast(220.dp)
        val height = (header + rowHeight * rows + 16.dp).coerceAtMost(room).coerceAtLeast(width * 0.62f)
        val left = 16.dp
        val top = topInset + ((maxHeight - topInset - bottomInset - height) * 0.42f).coerceAtLeast(24.dp)
        val density = LocalDensity.current
        val leftPx = with(density) { left.toPx() }
        val topPx = with(density) { top.toPx() }
        val widthPx = with(density) { width.toPx() }
        val heightPx = with(density) { height.toPx() }
        val cornerPx = with(density) { corner.toPx() }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress().coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.42f))
                .pointerInput(Unit) { detectTapGestures { onClose() } },
        )
        Box(
            Modifier
                .offset(left, top)
                .size(width, height)
                .graphicsLayer {
                    val p = progress()
                    val o = open.origin
                    val start = (o.width / widthPx).coerceIn(0.05f, 1f)
                    val scale = start + (1f - start) * p
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    translationX = (o.left - leftPx) * (1f - p)
                    translationY = (o.top - topPx) * (1f - p)
                    if (p < 0.999f) {
                        // it starts as the card (square) and opens downwards to its size
                        val cardCorner = o.width * 0.15f * cornerScale
                        val grown = o.height / start + (heightPx - o.height / start) * p
                        shape = GrowShape(grown, cardCorner / start + (cornerPx - cardCorner / start) * p)
                        clip = true
                    } else {
                        clip = false
                    }
                }
                .nestedScroll(KeepScroll)
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            GlassBox(
                modifier = Modifier.fillMaxSize(),
                shape = GlassShape(corner),
                style = PanelStyle,
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = ((progress() - 0.2f) / 0.5f).coerceIn(0f, 1f) },
                ) {
                    BasicText(
                        open.folder.title,
                        style = textStyle(21.dp.textSize(), theme.textPrimary, FontWeight.Medium, LabelShadow),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 10.dp),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 12.dp),
                    ) {
                        items(open.folder.apps, key = { it.key }, contentType = { "app" }) { app ->
                            AppTile(
                                app = app,
                                label = labels[app.key] ?: app.label,
                                tileSize = tile,
                                labelSize = 12.dp.textSize(),
                                labelBaseline = 15.dp,
                                labelHeight = if (showLabels) 30.dp else 8.dp,
                                showLabel = showLabels,
                                onClick = { bounds -> onApp(app, bounds) },
                                onLongClick = { onAppLongPress(app) },
                                dragSource = dragSource,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------- search

/**
 * The search of the library: centred while idle ("Biblioteca de Apps"), it
 * moves to the start when touched, and "Cancelar" comes in beside it.
 */
@Composable
internal fun LibrarySearchBar(
    query: String,
    onQuery: (String) -> Unit,
    onFocus: (Boolean) -> Unit,
    onGo: () -> Unit,
    onCancel: () -> Unit,
    placeholder: String,
    centered: Boolean,
    showCancel: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val atStart by animateFloatAsState(
        if (!centered || focused || query.isNotEmpty()) 1f else 0f,
        spring(dampingRatio = 0.86f, stiffness = 520f),
        label = "search",
    )
    var boxWidth by remember { mutableIntStateOf(0) }
    var placeholderWidth by remember { mutableIntStateOf(0) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        GlassBox(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .onSizeChanged { boxWidth = it.width }
                .pointerInput(Unit) { detectTapGestures { focusRequester.requestFocus() } },
            shape = GlassShape.Pill,
            style = GlassStyle.Pill,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val content = 30.dp.toPx() + placeholderWidth
                        val shift = ((boxWidth - content) / 2f - 16.dp.toPx()).coerceAtLeast(0f)
                        translationX = shift * (1f - atStart)
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(16.dp))
                Glyph(Modifier.size(20.dp)) { search(theme.icon) }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        BasicText(
                            placeholder,
                            style = textStyle(16.dp.textSize(), theme.textMuted),
                            maxLines = 1,
                            onTextLayout = { placeholderWidth = it.size.width },
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        singleLine = true,
                        textStyle = textStyle(16.dp.textSize(), theme.textPrimary),
                        cursorBrush = SolidColor(theme.violetLight),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { onGo() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged {
                                if (it.isFocused != focused) {
                                    focused = it.isFocused
                                    onFocus(it.isFocused)
                                }
                            },
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .pressable(pressedScale = 0.85f) { onQuery("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph(Modifier.size(16.dp)) { close(theme.icon) }
                    }
                }
                Spacer(Modifier.width(8.dp))
            }
        }
        AnimatedVisibility(
            visible = showCancel,
            enter = fadeIn() + expandHorizontally(spring(dampingRatio = 0.9f, stiffness = 600f)),
            exit = fadeOut() + shrinkHorizontally(spring(dampingRatio = 1f, stiffness = 700f)),
        ) {
            BasicText(
                "Cancelar",
                style = textStyle(15.dp.textSize(), theme.violetLight, FontWeight.Medium),
                modifier = Modifier
                    .padding(start = 14.dp, end = 2.dp)
                    .pressable(pressedScale = 0.9f, onClick = onCancel),
            )
        }
    }
}

// --------------------------------------------------------------- A-Z list

private sealed interface ListEntry {
    val key: String
}

private class LetterEntry(val letter: String) : ListEntry {
    override val key = "letter:$letter"
}

private class AppEntry(val app: AppInfo, val label: String) : ListEntry {
    override val key = app.key
}

private val Letters = ('A'..'Z').map { it.toString() } + "#"

private fun letterOf(label: String): String {
    val c = normalize(label).firstOrNull { !it.isWhitespace() }?.uppercaseChar() ?: return "#"
    return if (c in 'A'..'Z') c.toString() else "#"
}

/**
 * Every app by name, with the letters as headers and an index on the side to
 * jump to a letter; while searching, just what was found.
 */
@Composable
internal fun AppList(
    apps: List<AppInfo>,
    filtered: List<AppInfo>,
    searching: Boolean,
    labels: Map<String, String>,
    state: LazyListState,
    bottomInset: Dp,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    dragSource: AppDragSource?,
    modifier: Modifier = Modifier,
) {
    // by letter, in the order of the language; names that start with something else at the end
    val sections = remember(apps, labels) {
        val collator = Collator.getInstance(Locale.forLanguageTag("pt-BR")).apply { strength = Collator.PRIMARY }
        val named = apps.map { AppEntry(it, labels[it.key] ?: it.label) }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
        val byLetter = named.groupBy { letterOf(it.label) }
        val entries = ArrayList<ListEntry>(named.size + Letters.size)
        val index = HashMap<String, Int>()
        for (letter in Letters) {
            val group = byLetter[letter] ?: continue
            index[letter] = entries.size
            entries += LetterEntry(letter)
            entries += group
        }
        entries to index
    }
    val found = remember(filtered, labels) { filtered.map { AppEntry(it, labels[it.key] ?: it.label) } }
    val entries = if (searching) found else sections.first
    LaunchedEffect(filtered, searching) {
        if (searching) state.scrollToItem(0)
    }
    var active by remember { mutableStateOf<String?>(null) }
    val theme = LocalTheme.current
    val feel = rememberDrawerFeel()
    Box(modifier) {
        NoStretch {
        LazyColumn(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .nestedScroll(feel.connection)
                .watchFinger(feel),
            contentPadding = PaddingValues(start = 22.dp, end = 40.dp, top = 4.dp, bottom = bottomInset + 24.dp),
        ) {
            items(entries, key = { it.key }, contentType = { if (it is LetterEntry) 0 else 1 }) { entry ->
                Box(Modifier.feelItem(feel)) {
                    when (entry) {
                        is LetterEntry -> BasicText(
                            entry.letter,
                            style = textStyle(14.dp.textSize(), theme.textSecondary, FontWeight.Medium),
                            modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
                        )
                        is AppEntry -> AppRow(entry.app, entry.label, onApp, onAppLongPress, dragSource)
                    }
                }
            }
        }
        }
        if (!searching) {
            LetterIndex(
                index = sections.second,
                onLetter = { active = it },
                state = state,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp),
            )
        }
        AnimatedVisibility(
            visible = active != null,
            enter = fadeIn() + scaleIn(initialScale = 0.7f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val shownLetter = remember { arrayOf("A") }
            active?.let { shownLetter[0] = it }
            GlassBox(
                modifier = Modifier.size(84.dp),
                shape = GlassShape(26.dp),
                style = GlassStyle.Card,
                contentAlignment = Alignment.Center,
            ) {
                BasicText(shownLetter[0], style = textStyle(40.dp.textSize(), theme.textPrimary, FontWeight.Medium))
            }
        }
    }
}

@Composable
private fun AppRow(
    app: AppInfo,
    label: String,
    onApp: (AppInfo, AndroidRect?) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    dragSource: AppDragSource?,
) {
    val theme = LocalTheme.current
    val icon = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val divider = theme.divider.copy(alpha = 0.45f)
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .pressAndDrag(
                onClick = { onApp(app, icon[0]?.windowRect()) },
                onLongClick = { onAppLongPress(app) },
                onDragStart = { start -> dragSource?.start(app, start.heldBy(icon[0])) },
                pressedScale = 0.97f,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassBox(
            modifier = Modifier
                .size(44.dp)
                .onPlaced { icon[0] = it },
            shape = GlassShape(44.dp * 0.31f),
            style = GlassStyle.Tile,
            contentAlignment = Alignment.Center,
            layer = false,
        ) {
            AppIconImage(app, 44.dp * 0.8f)
        }
        Spacer(Modifier.width(14.dp))
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .drawBehind {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7.dp.toPx())
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicText(
                label,
                style = textStyle(16.dp.textSize(), theme.textPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** What the finger carries out of a row: the icon, under the finger. */
private fun DragStart.heldBy(icon: LayoutCoordinates?): DragStart {
    val c = icon?.takeIf { it.isAttached } ?: return this
    val b = c.shownBounds()
    return DragStart(pointer, position, Rect(position - Offset(b.width / 2f, b.height / 2f), b.size))
}

/** The letters on the side of the list: touching or sliding over them jumps to that letter. */
@Composable
private fun LetterIndex(
    index: Map<String, Int>,
    onLetter: (String?) -> Unit,
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf<String?>(null) }
    val step = 17.dp
    Column(
        modifier
            .width(30.dp)
            .pointerInput(index) {
                val h = step.toPx()
                fun pick(y: Float) {
                    val i = (y / h).toInt().coerceIn(0, Letters.size - 1)
                    val letter = Letters[i]
                    if (letter == active) return
                    active = letter
                    onLetter(letter)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    // the letter, or the next one that has apps
                    val target = Letters.drop(i).firstNotNullOfOrNull { index[it] }
                        ?: Letters.take(i).reversed().firstNotNullOfOrNull { index[it] }
                        ?: return
                    scope.launch { state.scrollToItem(target) }
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pick(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        pick(change.position.y)
                    }
                    active = null
                    onLetter(null)
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (letter in Letters) {
            val on = letter == active
            Box(
                Modifier
                    .size(width = 30.dp, height = step)
                    .padding(horizontal = 6.dp)
                    .clip(CircleShape)
                    .then(if (on) Modifier.background(theme.violet.copy(alpha = 0.7f)) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    letter,
                    style = textStyle(
                        11.dp.textSize(),
                        when {
                            on -> Color.White
                            letter in index -> theme.violetLight
                            else -> theme.textMuted.copy(alpha = 0.45f)
                        },
                        FontWeight.Medium,
                    ),
                )
            }
        }
    }
}
