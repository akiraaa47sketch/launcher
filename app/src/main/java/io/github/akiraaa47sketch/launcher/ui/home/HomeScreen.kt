package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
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
import io.github.akiraaa47sketch.launcher.data.HomeLayout
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.MAX_ROW_ITEMS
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
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.split
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.trash
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.widgets
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlin.math.roundToInt
import kotlin.math.ceil
import kotlin.math.min
import android.graphics.Rect as AndroidRect

/** The saved layout with the apps it points to. */
@Immutable
data class HomeModel(
    val layout: HomeLayout = HomeLayout(),
    val apps: Map<String, AppInfo> = emptyMap(),
) {
    fun app(key: String?): AppInfo? = key?.let(apps::get)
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
)

/** Everything the home screen can ask for. */
interface HomeActions {
    fun openApp(app: AppInfo, bounds: AndroidRect?) {}
    fun appMenu(app: AppInfo?, slot: Slot) {}
    fun emptySlot(slot: Slot) {}
    fun openDrawer() {}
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
    fun homeMenu() {}
    fun swipeDown() {}
    fun editNote(item: Long) {}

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
private const val TILE = 64f
private const val LABEL_AREA = 24f
private const val ROW_PITCH = 110f
private const val DOCK_HEIGHT = 90f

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
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        val ux = maxWidth.value / REF_WIDTH
        val uy = min(ux, (maxHeight - topInset - bottomInset).value / REF_CONTENT_HEIGHT)
        val metrics = Metrics(ux, uy)
        val currentActions by rememberUpdatedState(actions)
        val currentEdit by rememberUpdatedState(editActions)
        val editing = edit != null
        CompositionLocalProvider(LocalMetrics provides metrics) {
            Column(
                Modifier
                    .fillMaxSize()
                    .pointerInput(editing) {
                        if (editing) {
                            detectTapGestures { currentEdit.select(null, null) }
                        } else {
                            detectTapGestures(onLongPress = { currentActions.homeMenu() })
                        }
                    }
                    .pointerInput(editing) {
                        if (editing) return@pointerInput
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                val threshold = 56.dp.toPx()
                                if (total < -threshold) currentActions.openDrawer()
                                else if (total > threshold) currentActions.swipeDown()
                            },
                            onVerticalDrag = { _, amount -> total += amount },
                        )
                    },
            ) {
                val topGap = max(topInset + metrics.y(14f), metrics.y(61.6f))
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            onCapacity((with(density) { size.height.toDp() } - topGap).value / uy)
                        },
                    beyondViewportPageCount = 1,
                    key = { it },
                ) { page ->
                    val blocks = model.layout.pages.getOrNull(page)?.blocks.orEmpty()
                    Column(Modifier.fillMaxSize()) {
                        Spacer(Modifier.height(topGap))
                        blocks.forEach { block ->
                            Spacer(Modifier.height(metrics.y(block.gap)))
                            when (block) {
                                is WidgetRow -> WidgetRowView(block, page, model.layout, data, actions, edit, editActions, hosted)
                                is AppGrid -> AppGridView(block, page, model, settings, actions, edit, editActions)
                            }
                        }
                        if (editing && blocks.isEmpty()) EmptyPageHint()
                    }
                }
                PageDots(
                    count = pagerState.pageCount,
                    current = pagerState.currentPage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.y(14f)),
                )
                Spacer(Modifier.height(metrics.y(20.4f)))
                when {
                    edit != null -> EditBar(edit, model.layout, pagerState.currentPage, editActions)
                    settings.showDock -> Dock(model, settings, actions)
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
) {
    val m = LocalMetrics.current
    val density = LocalDensity.current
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
            .padding(start = m.x(row.padStart), end = m.x(row.padEnd))
            .fillMaxWidth()
            .height(m.y(height))
            .onSizeChanged { rowSize = it },
    ) {
        Row(Modifier.fillMaxSize()) {
            row.items.forEachIndexed { i, item ->
                if (i > 0) Spacer(Modifier.width(m.x(row.spacing)))
                val itemModifier = Modifier
                    .weight(weights[i].coerceAtLeast(1f))
                    .fillMaxHeight()
                Box(itemModifier) {
                    WidgetView(item, data, actions, editing = edit != null, row = row, hosted = hosted)
                    if (edit != null) {
                        EditOverlay(
                            selected = edit.item == item.id,
                            dimmed = edit.block != null && edit.block != row.id,
                            onSelect = { editActions.select(row.id, item.id) },
                        )
                    }
                }
            }
        }
        if (selectedRow) {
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
) {
    val kind = (item as? WidgetItem.BuiltIn)?.kind
    val fill = Modifier.fillMaxSize()
    val currentActions by rememberUpdatedState(actions)
    val frame = fill.pointerInput(row.id, item.id) {
        detectLongPressFirst { currentActions.widgetLongPress(row.id, item.id) }
    }
    WidgetFrame(kind, frame) {
        when (item) {
            is WidgetItem.Hosted -> hosted(item, fill)
            is WidgetItem.BuiltIn -> when (item.kind) {
                WidgetKind.Clock -> ClockWidget(
                    now = data.now, is24h = data.is24h, calendar = data.calendar,
                    onClock = actions::openClock, onCalendar = actions::openCalendar, modifier = fill,
                )
                WidgetKind.Weather -> WeatherWidget(data.weather, actions::weatherClick, fill)
                WidgetKind.Battery -> BatteryWidget(data.battery, actions::openBattery, fill)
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
                WidgetKind.Agenda -> AgendaWidget(data.agenda, data.hasCalendar, data.now, actions::openCalendar, fill)
                WidgetKind.Forecast -> ForecastWidget(data.weather, actions::weatherClick, fill)
                WidgetKind.Note -> NoteWidget(item.text, { actions.editNote(item.id) }, fill)
                WidgetKind.Spacer -> Box(fill)
            }
        }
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
) {
    val m = LocalMetrics.current
    val columns = settings.columns
    val tile = m.s(TILE * settings.iconScale)
    val labelArea = if (settings.showLabels) LABEL_AREA else 6f
    val rows = ceil(grid.apps.size / columns.toFloat()).toInt()
    Box(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            for (r in 0 until rows) {
                if (r > 0) Spacer(Modifier.height(m.y(ROW_PITCH - TILE - LABEL_AREA)))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = m.x(GRID_MARGIN)),
                ) {
                    for (c in 0 until columns) {
                        val index = r * columns + c
                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            if (index < grid.apps.size) {
                                val key = grid.apps[index]
                                val app = model.app(key)
                                val slot = Slot.Grid(page, grid.id, index, grid.fixed)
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
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (edit != null) {
            EditOverlay(
                selected = edit.block == grid.id,
                dimmed = edit.block != null && edit.block != grid.id,
                onSelect = { editActions.select(grid.id, null) },
                modifier = Modifier.padding(horizontal = m.x(GRID_MARGIN)),
            )
        }
    }
}

// --------------------------------------------------------------- edit mode

/**
 * A long press that wins over the buttons inside a widget: it sees the touches
 * before them (initial pass) and, once it fires, takes the rest of the gesture,
 * so the widget doesn't also get a click. Moving the finger (to change pages)
 * cancels it.
 */
private suspend fun PointerInputScope.detectLongPressFirst(onLongPress: () -> Unit) {
    val slop = viewConfiguration.touchSlop
    val timeout = viewConfiguration.longPressTimeoutMillis
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val ended = withTimeoutOrNull(timeout) {
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes
                    .firstOrNull { it.id == down.id } ?: break
                if (!change.pressed || (change.position - down.position).getDistance() > slop) break
            }
        }
        if (ended == null) {
            onLongPress()
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/** Outline of a block while editing; takes the taps so the widget isn't used. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.EditOverlay(
    selected: Boolean,
    dimmed: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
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
            .pointerInput(Unit) { detectTapGestures(onLongPress = { onSelect() }) { onSelect() } },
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

@Composable
private fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(m.s(7.2f), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (count > 1) {
            repeat(count) { i ->
                val color by animateColorAsState(
                    if (i == current) theme.textPrimary else theme.textPrimary.copy(alpha = 0.2f),
                    label = "dot",
                )
                Box(
                    Modifier
                        .size(m.s(7.2f))
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun Dock(model: HomeModel, settings: LauncherSettings, actions: HomeActions) {
    val m = LocalMetrics.current
    val theme = LocalTheme.current
    val dockStart = 14.7f
    GlassBox(
        modifier = Modifier
            .padding(start = m.x(dockStart), end = m.x(15f))
            .fillMaxWidth()
            .height(m.y(DOCK_HEIGHT)),
        shape = GlassShape(m.s(30f)),
        style = GlassStyle.Dock,
        contentAlignment = Alignment.CenterStart,
    ) {
        val tile = m.s(58f * settings.iconScale.coerceAtMost(1.1f))
        for (i in 0..3) {
            val center = m.x(columnCenter(i) - dockStart)
            Box(Modifier.offset(x = center - tile / 2)) {
                if (i < 3) {
                    val app = model.app(model.layout.dock.getOrNull(i))
                    val slot = Slot.Dock(i)
                    AppTile(
                        app = app, label = null, tileSize = tile,
                        labelSize = m.s(12f).textSize(), labelBaseline = 0.dp, labelHeight = 0.dp,
                        onClick = { bounds -> if (app != null) actions.openApp(app, bounds) else actions.emptySlot(slot) },
                        onLongClick = { actions.appMenu(app, slot) },
                        showLabel = false,
                        iconScale = 0.94f,
                    )
                } else {
                    GlassTile(size = tile, onClick = actions::openDrawer) {
                        Glyph(Modifier.size(tile * 0.6f)) { dots(theme.lavender.copy(alpha = 0.92f)) }
                    }
                }
            }
        }
    }
}
