package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.TransformOrigin
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.key
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.akiraaa47sketch.launcher.data.DOCK_COUNT
import io.github.akiraaa47sketch.launcher.data.PageEffect
import io.github.akiraaa47sketch.launcher.ui.drag.AppDragSource
import io.github.akiraaa47sketch.launcher.ui.drag.DragController
import io.github.akiraaa47sketch.launcher.ui.drag.DragPayload
import io.github.akiraaa47sketch.launcher.ui.drag.DragStart
import io.github.akiraaa47sketch.launcher.ui.drag.SpotInfo
import io.github.akiraaa47sketch.launcher.ui.drag.dragSpot
import io.github.akiraaa47sketch.launcher.ui.drag.longPressFirst
import io.github.akiraaa47sketch.launcher.ui.drag.tapHoldDrag
import kotlin.math.abs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import io.github.akiraaa47sketch.launcher.ui.motion.NoStretch
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.akiraaa47sketch.launcher.ui.motion.rememberScrollFeel
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import io.github.akiraaa47sketch.launcher.data.AgendaEvent
import io.github.akiraaa47sketch.launcher.data.AppGrid
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.Block
import io.github.akiraaa47sketch.launcher.data.CalendarState
import io.github.akiraaa47sketch.launcher.data.AlbumEntry
import io.github.akiraaa47sketch.launcher.data.ClockStyle
import io.github.akiraaa47sketch.launcher.data.WidgetLook
import io.github.akiraaa47sketch.launcher.data.WidgetParts
import io.github.akiraaa47sketch.launcher.data.LyricsState
import io.github.akiraaa47sketch.launcher.data.TimerWidgetState
import io.github.akiraaa47sketch.launcher.data.WaterState
import io.github.akiraaa47sketch.launcher.data.HomeLayout
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.data.Slot
import io.github.akiraaa47sketch.launcher.data.Weather
import io.github.akiraaa47sketch.launcher.data.WidgetItem
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.data.WidgetRow
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.check
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.chevronDown
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.chevronLeft
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.chevronRight
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.chevronUp
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.dots
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.glass
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.image
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.join
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.page
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pencil
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.palette
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.split
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.trash
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.widgets
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlin.math.roundToInt
import kotlin.math.min
import android.graphics.Rect as AndroidRect

/** The saved layout with the apps it points to. */
@Immutable
data class HomeModel(
    val layout: HomeLayout = HomeLayout(),
    val apps: Map<String, AppInfo> = emptyMap(),
) {
    /** The folders, shown and moved like apps. */
    private val folderApps: Map<String, AppInfo> by lazy {
        layout.folders.mapValues { (key, folder) -> AppInfo.folder(key, folder.name) }
    }

    fun app(key: String?): AppInfo? = key?.let { apps[it] ?: folderApps[it] }
    fun label(app: AppInfo) = layout.labels[app.key] ?: app.label
}

/** What the widgets show. */
@Immutable
data class WidgetData(
    val now: Long = 0L,
    val is24h: Boolean = true,
    val calendar: CalendarState = CalendarState.NoEvents,
    val agenda: List<AgendaEvent>? = null,
    val hasCalendar: Boolean = false,
    val weather: Weather? = null,
    val battery: BatteryInfo = BatteryInfo(100, false),
    val media: MediaState = MediaState(),
    val mediaSourceLabel: String? = null,
    val liveProgress: Boolean = true,
    val lyrics: LyricsState = LyricsState.Off,
    /** The widgets move on their own (waves, clouds). */
    val live: Boolean = true,
    /** The albums of the albums widget. */
    val albums: List<AlbumEntry> = emptyList(),
)

/** Everything the home screen can ask for. */
interface HomeActions {
    fun openApp(app: AppInfo, bounds: AndroidRect?) {}
    fun appMenu(app: AppInfo?, slot: Slot) {}
    fun emptySlot(slot: Slot) {}
    fun openDrawer() {}

    /** A swipe up pulls the drawer: [distance] px so far. */
    fun drawerPull(distance: Float) {}

    /** ...and lets it go at [velocity] px/s (negative: up). */
    fun drawerRelease(distance: Float, velocity: Float) {
        if (velocity < -300f || distance > 150f) openDrawer()
    }

    fun openSearch() {}
    fun openVoice() {}
    fun openLens() {}
    fun openClock() {}
    fun openCalendar() {}
    fun weatherClick() {}
    fun openBattery() {}
    fun mediaPlayPause() {}
    fun mediaNext() {}
    fun mediaPrevious() {}
    fun mediaShuffle() {}
    fun mediaOutput() {}
    fun mediaOpen() {}
    fun mediaGrantAccess() {}
    /** Jumps to [ms] into the song. */
    fun mediaSeek(ms: Long) {}

    /** Jumps [deltaMs] back (negative) or ahead in the song. */
    fun mediaJump(deltaMs: Long) {}

    /** Repeat: off → all → one song. */
    fun mediaRepeat() {}

    /** Plays the song [id] of the player's queue. */
    fun mediaQueueItem(id: Long) {}

    /** One of the player's own buttons (like…). */
    fun mediaAction(action: String) {}

    /** Plays the album [key] of the albums widget. */
    fun playAlbum(key: String) {}

    /** Adds and takes away the albums of the albums widget. */
    fun manageAlbums() {}

    /** The lyrics widget asks to look lyrics up (the user agreed to it). */
    fun enableLyrics() {}
    fun retryLyrics() {}

    /** What a widget keeps (the timer's minutes, the glasses of water), as its style. */
    fun widgetState(item: Long, state: String) {}

    /** Starts the clock app's timer for [minutes], without opening it. */
    fun startTimer(minutes: Int) {}

    /** The clock app's timers. */
    fun showTimers() {}
    fun homeMenu() {}
    /** Two quick taps on an empty part of the home screen. */
    fun doubleTap() {}
    fun swipeDown() {}

    /** A swipe down pulls the control center: [distance] px so far. */
    fun panelPull(distance: Float) {}

    /**
     * ...and lets it go at [velocity] px/s (positive: down); [far] when it went far
     * enough to count as a swipe.
     */
    fun panelRelease(distance: Float, velocity: Float, far: Boolean) {
        if (far) swipeDown()
    }
    fun editNote(item: Long) {}

    /** The look of a digital clock (from the bar of the home screen being edited). */
    fun editClock(item: Long) {}

    /** The look of any other of the launcher's widgets: its colour, font, glass and parts. */
    fun editLook(item: Long) {}

    /** Long press on a widget: edit the home screen with it selected. */
    fun widgetLongPress(block: Long, item: Long?) {}
}

/** The home screen while it is being edited: what is selected and what can be done. */
@Immutable
data class EditState(val block: Long? = null, val item: Long? = null)

interface EditActions {
    fun select(block: Long?, item: Long?) {}
    fun rowHeight(block: Long, height: Float) {}
    fun split(block: Long, index: Int, fraction: Float) {}
    fun moveBlock(block: Long, delta: Int) {}
    fun moveItem(item: Long, delta: Int) {}
    fun joinUp(item: Long) {}
    fun splitOut(item: Long) {}
    fun toPage(block: Long, page: Int) {}
    fun remove(block: Long, item: Long?) {}
    fun editNote(item: Long) {}

    /** The look of a digital clock: its font, size, stretch and colour. */
    fun editClock(item: Long) {}
    fun editLook(item: Long) {}
    fun toggleGlass(item: Long) {}
    fun addWidget(page: Int, after: Long?) {}
    fun addPage() {}
    fun wallpaper() {}
    fun done() {}
}

/** Draws another app's widget. */
typealias HostedContent = @Composable (item: WidgetItem.Hosted, modifier: Modifier) -> Unit

// Reference geometry (dp of a 411 x 914 dp phone).
private const val REF_WIDTH = 411f
private const val REF_CONTENT_HEIGHT = 914f - 46f - 24f
private const val GRID_MARGIN = 8.9f
internal const val TILE = 64f
internal const val LABEL_AREA = 24f

/** The scale of the home screen on a screen of this size (dp), from the reference phone. */
internal fun homeMetrics(width: Dp, height: Dp, topInset: Dp, bottomInset: Dp): Metrics {
    val ux = width.value / REF_WIDTH
    return Metrics(ux, min(ux, (height - topInset - bottomInset).value / REF_CONTENT_HEIGHT))
}
private const val ROW_PITCH = 110f
private const val DOCK_HEIGHT = 90f

/** How much smaller the pages get while something is carried. */
private const val SPRING_LOAD_SHRINK = 0.12f

/** x of the center of dock place [i] (reference dp, from the screen's left). */
private fun columnCenter(i: Int) = GRID_MARGIN + (i + 0.5f) * (REF_WIDTH - 2 * GRID_MARGIN) / 4f

@Composable
fun HomeScreen(
    model: HomeModel,
    data: WidgetData,
    settings: LauncherSettings,
    pagerState: PagerState,
    topInset: Dp,
    bottomInset: Dp,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    edit: EditState? = null,
    editActions: EditActions = object : EditActions {},
    hosted: HostedContent = { _, m -> Box(m) },
    /** Gets the height the pages have for blocks, in reference dp. */
    onCapacity: (Float) -> Unit = {},
    /** Carries apps and widgets around (none in the previews of the tests). */
    drag: DragController? = null,
    /** How pages look while they slide. */
    pageEffect: PageEffect = PageEffect.Slide,
) {
    val density = LocalDensity.current
    val edge = rememberScrollFeel(Orientation.Horizontal, reach = 72.dp)
    // the glass reads where it is while the rows of the pages slide one after the other
    if (pageEffect == PageEffect.Slide) {
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.currentPage + pagerState.currentPageOffsetFraction }.collect {
                GlassPositions.refresh()
                withFrameNanos { }
                GlassPositions.refresh()
            }
        }
    }
    // carrying something: the pages shrink a little, leaving room above them for "Remover"
    val carrying = drag?.session != null
    val springLoad = remember { Animatable(0f) }
    LaunchedEffect(carrying) {
        springLoad.animateTo(if (carrying) 1f else 0f, spring(dampingRatio = 0.82f, stiffness = 420f))
    }
    LaunchedEffect(springLoad) {
        snapshotFlow { springLoad.value }.collect {
            GlassPositions.refresh()
            withFrameNanos { }
            GlassPositions.refresh()
        }
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val metrics = homeMetrics(maxWidth, maxHeight, topInset, bottomInset)
        val currentActions by rememberUpdatedState(actions)
        val currentEdit by rememberUpdatedState(editActions)
        val editing = edit != null
        val cascade = LocalCascade.current
        // where the home screen is: the finger is followed on the screen, not on the home screen
        // (it shrinks while the drawer comes, which would make the drawer lag behind the finger)
        val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
        CompositionLocalProvider(LocalMetrics provides metrics) {
            Column(
                Modifier
                    .fillMaxSize()
                    .onPlaced { place[0] = it }
                    .pointerInput(editing) {
                        if (editing) {
                            detectTapGestures { currentEdit.select(null, null) }
                        } else {
                            detectTapGestures(
                                onDoubleTap = { currentActions.doubleTap() },
                                onLongPress = { currentActions.homeMenu() },
                            )
                        }
                    }
                    .pointerInput(editing) {
                        if (editing) return@pointerInput
                        var total = 0f
                        // the finger's height on the screen at the last event (NaN: none yet)
                        var lastY = Float.NaN
                        val tracker = VelocityTracker()
                        fun screenY(position: Offset): Float =
                            place[0]?.takeIf { it.isAttached }?.localToRoot(position)?.y ?: position.y
                        detectVerticalDragGestures(
                            onDragStart = {
                                total = 0f
                                lastY = Float.NaN
                                tracker.resetTracking()
                            },
                            onDragEnd = {
                                val velocity = tracker.calculateVelocity().y
                                if (total < 0f) {
                                    currentActions.drawerRelease(-total, velocity)
                                } else {
                                    currentActions.panelRelease(total, velocity, far = total > 56.dp.toPx())
                                }
                            },
                            onDragCancel = {
                                if (total < 0f) currentActions.drawerRelease(-total, 0f)
                                else currentActions.panelRelease(0f, 0f, far = false)
                            },
                            onVerticalDrag = { change, amount ->
                                val y = screenY(change.position)
                                // the first move brings the part past the touch slop
                                total += if (lastY.isNaN()) amount else y - lastY
                                lastY = y
                                tracker.addPosition(change.uptimeMillis, Offset(0f, y))
                                currentActions.drawerPull((-total).coerceAtLeast(0f))
                                currentActions.panelPull(total.coerceAtLeast(0f))
                            },
                        )
                    },
            ) {
                val topGap = max(topInset + metrics.y(14f), metrics.y(61.6f))
                // past the first and the last page the pages give like rubber (instead of Android's stretch)
                NoStretch {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            onCapacity((with(density) { size.height.toDp() } - topGap).value / metrics.uy)
                        }
                        .graphicsLayer {
                            val shrink = 1f - SPRING_LOAD_SHRINK * springLoad.value
                            scaleX = shrink
                            scaleY = shrink
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        }
                        .nestedScroll(edge.connection),
                    beyondViewportPageCount = 1,
                    key = { it },
                    flingBehavior = PagerDefaults.flingBehavior(pagerState, snapAnimationSpec = PageSnap),
                ) { page ->
                    val blocks = model.layout.pages.getOrNull(page)?.blocks.orEmpty()
                    ReflowColumn(
                        Modifier
                            .fillMaxSize()
                            // (moved inside the pager, so that the finger it follows isn't moved with it)
                            .graphicsLayer { translationX = edge.offset }
                            .pageEffect(pageEffect, pagerState, page)
                            .dragSpot(drag, SpotInfo.Page(page)),
                    ) {
                        Spacer(Modifier.layoutId("top").height(topGap))
                        blocks.forEachIndexed { index, block ->
                            key(block.id) {
                                Box(
                                    Modifier
                                        .layoutId(block.id)
                                        .padding(top = metrics.y(block.gap))
                                        .cascadeIn(cascade, index)
                                        .slideCascade(pageEffect, pagerState, page, index),
                                ) {
                                    when (block) {
                                        is WidgetRow -> WidgetRowView(block, page, model.layout, data, actions, edit, editActions, hosted, drag)
                                        is AppGrid -> AppGridView(block, page, model, settings, actions, edit, editActions, drag)
                                    }
                                }
                            }
                        }
                        if (editing && blocks.isEmpty()) Box(Modifier.layoutId("hint")) { EmptyPageHint() }
                    }
                }
                }
                PageDots(
                    count = pagerState.pageCount,
                    position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.y(14f)),
                )
                Spacer(Modifier.height(metrics.y(20.4f)))
                Box(Modifier.fillMaxWidth().cascadeIn(cascade, Int.MAX_VALUE)) {
                    BottomBar(edit, model, settings, pagerState.currentPage, actions, editActions, drag)
                }
                Spacer(Modifier.height(max(bottomInset, 8.dp) + metrics.y(0.5f)))
            }
        }
    }
}

// ------------------------------------------------------------------ blocks

/** The layout units of a widget, from the size it has and the size it was designed for. */
@Composable
private fun WidgetFrame(kind: WidgetKind?, modifier: Modifier, content: @Composable () -> Unit) {
    if (kind == null) {
        Box(modifier) { content() }
        return
    }
    BoxWithConstraints(modifier) {
        val ux = maxWidth.value / kind.width
        val uy = maxHeight.value / kind.height
        CompositionLocalProvider(LocalMetrics provides Metrics(ux, uy, min(ux, uy))) {
            content()
        }
    }
}

@Composable
private fun WidgetRowView(
    row: WidgetRow,
    page: Int,
    layout: HomeLayout,
    data: WidgetData,
    actions: HomeActions,
    edit: EditState?,
    editActions: EditActions,
    hosted: HostedContent,
    drag: DragController?,
) {
    val m = LocalMetrics.current
    val density = LocalDensity.current
    val theme = LocalTheme.current
    val haptics = LocalHapticFeedback.current
    val carried = drag?.session?.hiddenItem
    val selectedRow = edit?.block == row.id
    // the height and widths being dragged, until the finger is lifted
    var dragHeight by remember(row.id) { mutableStateOf<Float?>(null) }
    var dragSplit by remember(row.id) { mutableStateOf<Pair<Int, Float>?>(null) }
    val height = dragHeight ?: row.height
    val weights = row.items.map { it.weight }.toMutableList().also { w ->
        dragSplit?.let { (i, f) ->
            if (i + 1 < w.size) {
                val t = w[i] + w[i + 1]
                w[i] = t * f
                w[i + 1] = t * (1f - f)
            }
        }
    }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    Box(
        Modifier
            .dragSpot(drag, SpotInfo.Block(page, row.id))
            .padding(start = m.x(row.padStart), end = m.x(row.padEnd))
            .fillMaxWidth()
            .height(m.y(height))
            .onSizeChanged { rowSize = it },
    ) {
        Row(Modifier.fillMaxSize()) {
            row.items.forEachIndexed { i, item ->
                if (i > 0) Spacer(Modifier.width(m.x(row.spacing)))
                key(item.id) {
                    val hidden = item.id == carried
                    val snapshot = remember(drag, item.id) { drag?.snapshot(item.id) }
                    val startDrag: ((DragStart) -> Unit)? = drag?.let { d ->
                        { start -> d.start(DragPayload.Widget(item.id, row.id), start) }
                    }
                    Box(
                        Modifier
                            .weight(weights[i].coerceAtLeast(1f))
                            .fillMaxHeight()
                            .dragSpot(drag, SpotInfo.Item(item.id))
                            .then(if (hidden) Modifier.dragSpot(drag, SpotInfo.Placeholder) else Modifier)
                            .carriable(hidden, snapshot, theme.lavender),
                    ) {
                        WidgetView(item, data, actions, editing = edit != null, row = row, hosted = hosted, onDragStart = startDrag)
                        if (edit != null && !hidden) {
                            EditOverlay(
                                selected = edit.item == item.id,
                                dimmed = edit.block != null && edit.block != row.id,
                                onSelect = { editActions.select(row.id, item.id) },
                                onLongPress = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    editActions.select(row.id, item.id)
                                },
                                onDragStart = startDrag,
                            )
                        }
                    }
                }
            }
        }
        if (selectedRow && carried == null) {
            val currentRow by rememberUpdatedState(row)
            // what the row was when the finger went down
            val start = remember { floatArrayOf(0f) }
            // dividers between widgets: drag to share the width
            if (row.items.size > 1) {
                val spacingPx = with(density) { m.x(row.spacing).toPx() }
                val available = (rowSize.width - spacingPx * (row.items.size - 1)).coerceAtLeast(1f)
                val total = weights.sum()
                var x = 0f
                for (i in 0 until row.items.size - 1) {
                    x += available * weights[i] / total
                    val center = x + spacingPx / 2f + spacingPx * i
                    val pairWidth = available * (weights[i] + weights[i + 1]) / total
                    DividerHandle(
                        centerX = with(density) { center.toDp() },
                        onStart = { start[0] = weights[i] / (weights[i] + weights[i + 1]) },
                        onDrag = { dx -> dragSplit = i to (start[0] + dx / pairWidth).coerceIn(0.18f, 0.82f) },
                        onEnd = {
                            dragSplit?.let { (index, f) -> editActions.split(currentRow.id, index, f) }
                            dragSplit = null
                        },
                    )
                }
            }
            HeightHandle(
                modifier = Modifier.align(Alignment.BottomCenter),
                onStart = { start[0] = currentRow.height },
                onDrag = { dy ->
                    val r = currentRow
                    dragHeight = (start[0] + with(density) { dy.toDp().value } / m.uy).coerceIn(r.minHeight, r.maxHeight)
                },
                onEnd = {
                    dragHeight?.let { editActions.rowHeight(currentRow.id, it) }
                    dragHeight = null
                },
            )
        }
    }
}

/**
 * Reports how far (px) the finger is from where it went down, measured on the
 * screen: the handle moves with the size it changes, so distances measured on
 * the handle itself would shrink, and the handle would lag behind the finger.
 */
@Composable
private fun Modifier.dragOnScreen(
    vertical: Boolean,
    onStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
): Modifier {
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val currentStart by rememberUpdatedState(onStart)
    val currentDrag by rememberUpdatedState(onDrag)
    val currentEnd by rememberUpdatedState(onEnd)
    return onPlaced { coordinates[0] = it }.pointerInput(vertical) {
        fun onScreen(position: Offset): Float {
            val p = coordinates[0]?.takeIf { it.isAttached }?.localToRoot(position) ?: position
            return if (vertical) p.y else p.x
        }
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val from = onScreen(down.position)
            val follow = { change: PointerInputChange ->
                change.consume()
                currentDrag(onScreen(change.position) - from)
            }
            val drag = if (vertical) {
                awaitVerticalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            } else {
                awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            } ?: return@awaitEachGesture
            currentStart()
            follow(drag)
            if (vertical) verticalDrag(drag.id, follow) else horizontalDrag(drag.id, follow)
            currentEnd()
        }
    }
}

@Composable
private fun WidgetView(
    item: WidgetItem,
    data: WidgetData,
    actions: HomeActions,
    editing: Boolean,
    row: WidgetRow,
    hosted: HostedContent,
    onDragStart: ((DragStart) -> Unit)? = null,
) {
    val kind = (item as? WidgetItem.BuiltIn)?.kind
    val fill = Modifier.fillMaxSize()
    val frame = fill.longPressFirst(onLongPress = { actions.widgetLongPress(row.id, item.id) }, onDragStart = onDragStart)
    WidgetFrame(kind, frame) {
        when (item) {
            is WidgetItem.Hosted -> hosted(item, fill)
            is WidgetItem.BuiltIn -> {
                val look = remember(item.look) { WidgetLook.fromJson(item.look) }
                StyledWidget(look) { BuiltInWidget(item, data, actions, editing, fill) }
            }
        }
    }
}

/**
 * One of the launcher's widgets as it will look with [look] (in the sheet where its
 * look is chosen): its real data, nothing to tap.
 */
@Composable
fun WidgetPreview(item: WidgetItem.BuiltIn, look: WidgetLook, data: WidgetData, modifier: Modifier = Modifier) {
    val actions = remember { object : HomeActions {} }
    WidgetFrame(item.kind, modifier) {
        StyledWidget(look) { BuiltInWidget(item, data.copy(live = false, liveProgress = false), actions, true, Modifier.fillMaxSize()) }
    }
}

@Composable
private fun BuiltInWidget(item: WidgetItem.BuiltIn, data: WidgetData, actions: HomeActions, editing: Boolean, fill: Modifier) {
    when (item.kind) {
        WidgetKind.Clock -> ClockWidget(
            now = data.now, is24h = data.is24h, calendar = data.calendar,
            onClock = actions::openClock, onCalendar = actions::openCalendar, modifier = fill,
        )
        WidgetKind.Weather -> WeatherWidget(data.weather, actions::weatherClick, fill, live = data.live && !editing)
        WidgetKind.Battery -> BatteryWidget(data.battery, actions::openBattery, fill, live = data.live && !editing)
        WidgetKind.Media -> MediaWidget(
            media = data.media,
            sourceLabel = data.mediaSourceLabel,
            liveProgress = data.liveProgress && !editing,
            onPlayPause = actions::mediaPlayPause,
            onNext = actions::mediaNext,
            onPrevious = actions::mediaPrevious,
            onShuffle = actions::mediaShuffle,
            onOutput = actions::mediaOutput,
            onOpen = actions::mediaOpen,
            onGrantAccess = actions::mediaGrantAccess,
            modifier = fill,
        )
        WidgetKind.Search -> SearchBar(actions::openSearch, actions::openVoice, actions::openLens, fill)
        WidgetKind.AnalogClock -> AnalogClockWidget(data.now, actions::openClock, fill)
        WidgetKind.DigitalClock -> DigitalClockWidget(
            data.now, data.is24h, actions::openClock, fill,
            style = remember(item.style) { ClockStyle.fromJson(item.style) },
        )
        WidgetKind.Agenda -> AgendaWidget(data.agenda, data.hasCalendar, data.now, actions::openCalendar, fill)
        WidgetKind.Forecast -> ForecastWidget(data.weather, actions::weatherClick, fill)
        WidgetKind.Note -> NoteWidget(item.text, { actions.editNote(item.id) }, fill)
        WidgetKind.Spacer -> Box(fill)
        WidgetKind.Lyrics -> LyricsWidget(
            media = data.media,
            lyrics = data.lyrics,
            sourceLabel = data.mediaSourceLabel,
            liveProgress = data.liveProgress && !editing,
            onPlayPause = actions::mediaPlayPause,
            onOpen = actions::mediaOpen,
            onGrantAccess = actions::mediaGrantAccess,
            onEnable = actions::enableLyrics,
            onRetry = actions::retryLyrics,
            onSeek = actions::mediaSeek,
            modifier = fill,
        )
        WidgetKind.Timer -> TimerWidget(
            state = remember(item.style) { TimerWidgetState.fromJson(item.style) },
            live = data.live && !editing,
            onChange = { actions.widgetState(item.id, it.toJson()) },
            onStart = actions::startTimer,
            onShowTimers = actions::showTimers,
            modifier = fill,
        )
        WidgetKind.Water -> WaterWidget(
            state = remember(item.style) { WaterState.fromJson(item.style) },
            now = data.now,
            live = data.live && !editing,
            onChange = { actions.widgetState(item.id, it.toJson()) },
            modifier = fill,
        )
        WidgetKind.Player -> PlayerWidget(
            media = data.media,
            sourceLabel = data.mediaSourceLabel,
            liveProgress = data.liveProgress && !editing,
            onPlayPause = actions::mediaPlayPause,
            onNext = actions::mediaNext,
            onPrevious = actions::mediaPrevious,
            onShuffle = actions::mediaShuffle,
            onOutput = actions::mediaOutput,
            onOpen = actions::mediaOpen,
            onGrantAccess = actions::mediaGrantAccess,
            onSeek = actions::mediaSeek,
            modifier = fill,
        )
        WidgetKind.Albums -> AlbumsWidget(
            media = data.media,
            albums = data.albums,
            sourceLabel = data.mediaSourceLabel,
            liveProgress = data.liveProgress && !editing,
            actions = actions,
            modifier = fill,
        )
    }
}

@Composable
private fun AppGridView(
    grid: AppGrid,
    page: Int,
    model: HomeModel,
    settings: LauncherSettings,
    actions: HomeActions,
    edit: EditState?,
    editActions: EditActions,
    drag: DragController?,
) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val haptics = LocalHapticFeedback.current
    val columns = settings.columns
    val tile = m.s(TILE * settings.iconScale)
    val labelArea = if (settings.showLabels) LABEL_AREA else 6f
    val session = drag?.session
    val hiddenIndex = (session?.hiddenApp as? Slot.Grid)?.takeIf { it.block == grid.id }?.index ?: -1
    val carried = session?.hiddenBlock == grid.id
    // the app held over another one, to make a folder
    val folding = (session?.folding as? Slot.Grid)?.takeIf { it.block == grid.id }?.index ?: -1
    val landingKey = session?.landingKey
    val geometry = remember { GridGeometry() }
    geometry.tile = with(LocalDensity.current) { tile.toPx() }
    val snapshot = remember(drag, grid.id) { drag?.snapshot(grid.id) }
    Box(
        Modifier
            .fillMaxWidth()
            .dragSpot(drag, SpotInfo.Block(page, grid.id))
            .then(if (carried) Modifier.dragSpot(drag, SpotInfo.Placeholder) else Modifier)
            .carriable(carried, snapshot, theme.lavender),
    ) {
        ReflowGrid(
            columns = columns,
            rowGap = m.y(ROW_PITCH - TILE - LABEL_AREA),
            padding = m.x(GRID_MARGIN),
            geometry = geometry,
            modifier = Modifier
                .fillMaxWidth()
                .dragSpot(drag, SpotInfo.Grid(page, grid.id, geometry)),
        ) {
            val seen = HashMap<String, Int>()
            grid.apps.forEachIndexed { index, key ->
                val app = model.app(key)
                // the same app twice is told apart by how many times it came before
                val id: Any = if (key == null) "empty:$index" else "$key#${seen.merge(key, 1) { a, b -> a + b }}"
                key(id) {
                    val slot = Slot.Grid(page, grid.id, index, grid.fixed)
                    val hidden = index == hiddenIndex
                    val landing = landingKey != null && key == landingKey
                    Box(
                        Modifier
                            .layoutId(id)
                            .then(if (hidden) Modifier.drawWithContent { } else Modifier),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (app != null || grid.fixed || key == null) {
                            AppTile(
                                app = app,
                                label = app?.let(model::label),
                                tileSize = tile,
                                labelSize = m.s(11.3f).textSize(),
                                labelBaseline = m.y(13.8f),
                                labelHeight = m.y(labelArea),
                                showLabel = settings.showLabels,
                                onClick = { bounds ->
                                    if (app != null) actions.openApp(app, bounds) else actions.emptySlot(slot)
                                },
                                onLongClick = { actions.appMenu(app, slot) },
                                dragSource = drag?.let { d -> AppDragSource { a, start -> d.start(DragPayload.App(a, slot), start) } },
                                tileModifier = if (hidden || landing) Modifier.dragSpot(drag, SpotInfo.Placeholder) else Modifier,
                                folding = index == folding,
                            )
                        }
                    }
                }
            }
        }
        if (edit != null && !carried) {
            EditOverlay(
                selected = edit.block == grid.id,
                dimmed = edit.block != null && edit.block != grid.id,
                onSelect = { editActions.select(grid.id, null) },
                onLongPress = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    editActions.select(grid.id, null)
                },
                onDragStart = drag?.let { d -> { start -> d.start(DragPayload.Block(grid.id), start) } },
                modifier = Modifier.padding(horizontal = m.x(GRID_MARGIN)),
            )
        }
    }
}

/**
 * What can be carried: draws itself into [snapshot] (the ghost shows that
 * picture while it is carried) and, while carried ([hidden]), only an outline
 * of where it will land.
 */
private fun Modifier.carriable(hidden: Boolean, snapshot: GraphicsLayer?, color: androidx.compose.ui.graphics.Color): Modifier =
    drawWithContent {
        when {
            hidden -> {
                drawRoundRect(
                    color = color.copy(alpha = 0.10f),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                )
                drawRoundRect(
                    color = color.copy(alpha = 0.55f),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx())),
                    ),
                )
            }
            snapshot != null && drawContext.canvas.nativeCanvas.isHardwareAccelerated -> {
                snapshot.record { this@drawWithContent.drawContent() }
                drawLayer(snapshot)
            }
            else -> drawContent()
        }
    }

// --------------------------------------------------------------- edit mode

/** Outline of a block while editing; takes the taps so the widget isn't used. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.EditOverlay(
    selected: Boolean,
    dimmed: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: () -> Unit = onSelect,
    /** Long press and move: the block (or widget) is carried away. */
    onDragStart: ((DragStart) -> Unit)? = null,
) {
    val theme = LocalTheme.current
    val color by animateColorAsState(
        when {
            selected -> theme.textPrimary
            dimmed -> theme.lavender.copy(alpha = 0.25f)
            else -> theme.lavender.copy(alpha = 0.6f)
        },
        label = "outline",
    )
    Canvas(
        modifier
            .matchParentSize()
            .tapHoldDrag(onTap = onSelect, onLongPress = onLongPress, onDragStart = onDragStart),
    ) {
        outline(color, selected)
    }
}

private fun DrawScope.outline(color: androidx.compose.ui.graphics.Color, selected: Boolean) {
    val w = if (selected) 2.5.dp.toPx() else 1.5.dp.toPx()
    val inset = -3.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset),
        cornerRadius = CornerRadius(24.dp.toPx()),
        style = Stroke(
            width = w,
            pathEffect = if (selected) null else PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx())),
        ),
    )
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.HeightHandle(
    modifier: Modifier,
    onStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
) {
    val theme = LocalTheme.current
    Box(
        modifier
            .offset(y = 14.dp)
            .size(64.dp, 30.dp)
            .testTag("height-handle")
            .dragOnScreen(vertical = true, onStart, onDrag, onEnd),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(46.dp, 14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(theme.textPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(22.dp, 2.dp)
                    .background(theme.playIcon.copy(alpha = 0.6f)),
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.DividerHandle(
    centerX: Dp,
    onStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
) {
    val theme = LocalTheme.current
    Box(
        Modifier
            .align(Alignment.CenterStart)
            .offset(x = centerX - 16.dp)
            .size(32.dp, 72.dp)
            .testTag("divider-handle")
            .dragOnScreen(vertical = false, onStart, onDrag, onEnd),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(12.dp, 48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(theme.textPrimary),
        )
    }
}

@Composable
private fun EmptyPageHint() {
    val theme = LocalTheme.current
    Box(Modifier.fillMaxWidth().padding(top = 120.dp), contentAlignment = Alignment.Center) {
        BasicText(
            "Página vazia: toque em Widgets para adicionar",
            style = textStyle(14.dp.textSize(), theme.textSecondary),
        )
    }
}

/** The bar that replaces the dock while editing. */
@Composable
private fun EditBar(edit: EditState, layout: HomeLayout, currentPage: Int, actions: EditActions) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val block = edit.block?.let(layout::block)
    val row = block as? WidgetRow
    val item = edit.item?.let { id -> row?.items?.firstOrNull { it.id == id } }
    val page = block?.let { layout.pageOf(it.id) } ?: currentPage
    val blocks = layout.pages.getOrNull(page)?.blocks.orEmpty()
    val index = blocks.indexOfFirst { it.id == block?.id }
    GlassBox(
        modifier = Modifier
            .padding(start = m.x(14.7f), end = m.x(15f))
            .fillMaxWidth()
            .height(m.y(DOCK_HEIGHT)),
        shape = GlassShape(m.s(30f)),
        style = GlassStyle.Dock,
        contentAlignment = Alignment.Center,
    ) {
        if (block == null) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EditButton("Widgets", { widgets(it) }) { actions.addWidget(currentPage, null) }
                EditButton("Página", { page(it) }) { actions.addPage() }
                EditButton("Fundo", { image(it) }) { actions.wallpaper() }
                EditButton("Pronto", { check(it) }, highlight = true) { actions.done() }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalArrangement = Arrangement.Center) {
                ActionRow(Modifier.fillMaxWidth()) {
                    if (index > 0) IconAction({ chevronUp(it) }) { actions.moveBlock(block.id, -1) }
                    if (index in 0 until blocks.size - 1) IconAction({ chevronDown(it) }) { actions.moveBlock(block.id, 1) }
                    if (row != null && item != null && row.items.size > 1) {
                        val i = row.items.indexOf(item)
                        if (i > 0) IconAction({ chevronLeft(it) }) { actions.moveItem(item.id, -1) }
                        if (i < row.items.size - 1) IconAction({ chevronRight(it) }) { actions.moveItem(item.id, 1) }
                        IconAction({ split(it) }) { actions.splitOut(item.id) }
                    }
                    if (item != null && layout.canJoinUp(item.id)) IconAction({ join(it) }) { actions.joinUp(item.id) }
                    if (page > 0) IconAction({ chevronLeft(it) }, badge = "pág.") { actions.toPage(block.id, page - 1) }
                    IconAction({ chevronRight(it) }, badge = "pág.") { actions.toPage(block.id, page + 1) }
                    if ((item as? WidgetItem.BuiltIn)?.kind == WidgetKind.Note) {
                        IconAction({ pencil(it) }) { actions.editNote(item.id) }
                    }
                    if (item is WidgetItem.BuiltIn && WidgetParts.styleable(item.kind)) {
                        IconAction({ palette(it) }, badge = "estilo") {
                            if (item.kind == WidgetKind.DigitalClock) actions.editClock(item.id) else actions.editLook(item.id)
                        }
                    }
                    if (item is WidgetItem.Hosted) {
                        IconAction({ glass(it, item.glass) }, badge = "vidro") { actions.toggleGlass(item.id) }
                    }
                    IconAction({ trash(it) }, destructive = true) { actions.remove(block.id, item?.id) }
                    IconAction({ check(it) }, highlight = true) { actions.select(null, null) }
                }
                val name = when {
                    item is WidgetItem.BuiltIn -> item.kind.title
                    item is WidgetItem.Hosted -> "Widget"
                    block is AppGrid -> "Apps"
                    else -> "Linha"
                }
                val hint = when {
                    row != null && row.items.size > 1 -> "$name · arraste as barras para mudar o tamanho"
                    row != null -> "$name · arraste a barra de baixo para mudar a altura"
                    else -> name
                }
                BasicText(
                    hint,
                    style = textStyle(11.dp.textSize(), theme.textMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun EditButton(text: String, icon: DrawScope.(androidx.compose.ui.graphics.Color) -> Unit, highlight: Boolean = false, onClick: () -> Unit) {
    val theme = LocalTheme.current
    val color = if (highlight) theme.textPrimary else theme.icon
    Column(
        Modifier
            .pressable(pressedScale = 0.9f, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (highlight) theme.violet.copy(alpha = 0.55f) else theme.textPrimary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Modifier.size(20.dp)) { icon(color) }
        }
        Spacer(Modifier.height(4.dp))
        BasicText(text, style = textStyle(11.dp.textSize(), theme.textPrimary, FontWeight.Medium))
    }
}

/** Buttons spread evenly across the bar, shrinking a little when too many to fit. */
@Composable
private fun ActionRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val n = measurables.size.coerceAtLeast(1)
        val full = 36.dp.roundToPx()
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else n * full
        val cell = minOf(full, width / n)
        val placeables = measurables.map { it.measure(Constraints.fixed(cell, cell)) }
        val gap = (width - n * cell) / (n + 1f)
        layout(width, cell) {
            placeables.forEachIndexed { i, p -> p.placeRelative((gap + i * (cell + gap)).roundToInt(), 0) }
        }
    }
}

@Composable
private fun IconAction(
    icon: DrawScope.(androidx.compose.ui.graphics.Color) -> Unit,
    badge: String? = null,
    destructive: Boolean = false,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = LocalTheme.current
    val color = when {
        destructive -> theme.destructive
        highlight -> theme.textPrimary
        else -> theme.icon
    }
    Box(
        Modifier
            .size(36.dp)
            .pressable(pressedScale = 0.85f, onClick = onClick)
            .clip(CircleShape)
            .background(if (highlight) theme.violet.copy(alpha = 0.55f) else theme.textPrimary.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(if (badge != null) 15.dp else 19.dp).offset(y = if (badge != null) (-4).dp else 0.dp)) { icon(color) }
        if (badge != null) {
            BasicText(
                badge,
                style = textStyle(8.dp.textSize(), color, FontWeight.Medium),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp),
            )
        }
    }
}

// ------------------------------------------------------------- dots, dock

/**
 * The page dots. They follow the finger: while the pages slide, the long dot
 * stretches from one page to the next instead of jumping half-way.
 */
@Composable
private fun PageDots(count: Int, position: () -> Float, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    if (count <= 1) {
        Box(modifier)
        return
    }
    val dot = m.s(7.2f)
    Canvas(modifier) {
        val d = dot.toPx()
        val at = position()
        val near = FloatArray(count) { i -> (1f - abs(at - i)).coerceIn(0f, 1f) }
        val total = count * d + near.sum() * d + d * (count - 1)
        var x = (size.width - total) / 2f
        val y = (size.height - d) / 2f
        for (i in 0 until count) {
            val width = d + d * near[i]
            drawRoundRect(
                theme.textPrimary.copy(alpha = 0.2f + 0.8f * near[i]),
                Offset(x, y),
                androidx.compose.ui.geometry.Size(width, d),
                CornerRadius(d / 2f),
            )
            x += width + d
        }
    }
}

@Composable
private fun Dock(model: HomeModel, settings: LauncherSettings, actions: HomeActions, drag: DragController?) {
    val m = LocalMetrics.current
    val density = LocalDensity.current
    val dockStart = 14.7f
    val centers = remember(m) { (0..3).map { with(density) { m.x(columnCenter(it) - dockStart).toPx() } } }
    val session = drag?.session
    val hiddenIndex = (session?.hiddenApp as? Slot.Dock)?.index ?: -1
    val folding = (session?.folding as? Slot.Dock)?.index ?: -1
    val landingKey = session?.landingKey
    val tile = m.s(58f * settings.iconScale.coerceAtMost(1.1f))
    val tilePx = with(density) { tile.toPx() }
    GlassBox(
        modifier = Modifier
            .padding(start = m.x(dockStart), end = m.x(15f))
            .fillMaxWidth()
            .height(m.y(DOCK_HEIGHT))
            .dragSpot(drag, SpotInfo.Dock(centers, tilePx)),
        shape = GlassShape(m.s(30f)),
        style = GlassStyle.Dock,
    ) {
        ReflowAt(centers, Modifier.fillMaxSize()) {
            val seen = HashMap<String, Int>()
            // four places; the drawer button is one of them, wherever it was put
            for (i in 0 until DOCK_COUNT) {
                val key = model.layout.dock.getOrNull(i)
                val id: Any = if (key == null) "empty:$i" else "$key#${seen.merge(key, 1) { a, b -> a + b }}"
                key(id) {
                    val app = model.app(key)
                    val slot = Slot.Dock(i)
                    val hidden = i == hiddenIndex
                    val landing = landingKey != null && key == landingKey
                    Box(
                        Modifier
                            .layoutId(id)
                            .then(if (hidden) Modifier.drawWithContent { } else Modifier),
                    ) {
                        AppTile(
                            app = app, label = null, tileSize = tile,
                            labelSize = m.s(12f).textSize(), labelBaseline = 0.dp, labelHeight = 0.dp,
                            onClick = { bounds -> if (app != null) actions.openApp(app, bounds) else actions.emptySlot(slot) },
                            onLongClick = { actions.appMenu(app, slot) },
                            showLabel = false,
                            iconScale = 0.9f,
                            dragSource = drag?.let { d -> AppDragSource { a, start -> d.start(DragPayload.App(a, slot), start) } },
                            tileModifier = if (hidden || landing) Modifier.dragSpot(drag, SpotInfo.Placeholder) else Modifier,
                            folding = i == folding,
                        )
                    }
                }
            }
        }
    }
}

/** The dock, or the bar of edit mode in its place: one slides away as the other comes. */
@Composable
private fun BottomBar(
    edit: EditState?,
    model: HomeModel,
    settings: LauncherSettings,
    currentPage: Int,
    actions: HomeActions,
    editActions: EditActions,
    drag: DragController?,
) {
    // what was being edited, still shown while the bar slides away
    val lastEdit = remember { arrayOfNulls<EditState>(1) }
    if (edit != null) lastEdit[0] = edit
    AnimatedContent(
        targetState = edit != null,
        transitionSpec = {
            (slideInVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) { it / 2 } + fadeIn(tween(200))) togetherWith
                (slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(140))) using SizeTransform(clip = false)
        },
        label = "bottomBar",
    ) { editing ->
        val shown = lastEdit[0]
        when {
            editing && shown != null -> EditBar(shown, model.layout, currentPage, editActions)
            !editing && settings.showDock -> Dock(model, settings, actions, drag)
        }
    }
}

/** A page settles on a soft spring, with the slightest overshoot. */
private val PageSnap = spring<Float>(dampingRatio = 0.84f, stiffness = 300f, visibilityThreshold = 0.5f)

/**
 * With [PageEffect.Slide], the rows of a page slide one a little after the other: a page
 * coming in brings its top row first, a page going away takes its bottom row first, and
 * they meet again where the page stops.
 */
private fun Modifier.slideCascade(effect: PageEffect, state: PagerState, page: Int, row: Int): Modifier =
    if (effect != PageEffect.Slide) this else graphicsLayer {
        val f = state.getOffsetDistanceInPages(page).coerceIn(-1f, 1f)
        if (f != 0f) translationX = f * size.width * SLIDE_CASCADE * (row + 1).coerceAtMost(5)
    }

/** How far apart the rows of a sliding page are, a share of the width per row. */
private const val SLIDE_CASCADE = 0.028f

/** How a page looks while it slides: [PageEffect.Slide] leaves it as it is. */
private fun Modifier.pageEffect(effect: PageEffect, state: PagerState, page: Int): Modifier =
    if (effect == PageEffect.Slide) this else graphicsLayer {
        val f = state.getOffsetDistanceInPages(page).coerceIn(-1f, 1f)
        when (effect) {
            PageEffect.Depth -> {
                val scale = 1f - 0.16f * abs(f)
                scaleX = scale
                scaleY = scale
            }
            PageEffect.Cards -> {
                cameraDistance = 12f * density
                rotationY = 28f * f
                val scale = 1f - 0.08f * abs(f)
                scaleX = scale
                scaleY = scale
            }
            PageEffect.Slide -> Unit
        }
    }
