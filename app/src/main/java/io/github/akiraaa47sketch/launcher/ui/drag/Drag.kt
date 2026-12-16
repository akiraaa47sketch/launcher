package io.github.akiraaa47sketch.launcher.ui.drag

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import io.github.akiraaa47sketch.launcher.data.AppDrop
import io.github.akiraaa47sketch.launcher.data.AppGrid
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.BlockDrop
import io.github.akiraaa47sketch.launcher.data.DOCK_COUNT
import io.github.akiraaa47sketch.launcher.data.DRAWER_KEY
import io.github.akiraaa47sketch.launcher.data.HomeLayout
import io.github.akiraaa47sketch.launcher.data.HomePage
import io.github.akiraaa47sketch.launcher.data.MAX_ROW_ITEMS
import io.github.akiraaa47sketch.launcher.data.PageFits
import io.github.akiraaa47sketch.launcher.data.Slot
import io.github.akiraaa47sketch.launcher.data.WidgetRow
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.home.AppIconImage
import io.github.akiraaa47sketch.launcher.ui.home.GridGeometry
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.trash
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Where a drag began: the finger and the bounds of what it holds, in root px. */
@Immutable
class DragStart(val pointer: PointerId, val position: Offset, val bounds: Rect)

/** Starts carrying an app away from where it is shown. */
fun interface AppDragSource {
    fun start(app: AppInfo, start: DragStart)
}

/** What is being carried. */
@Immutable
sealed interface DragPayload {
    /** An app, from a place of the home screen or from the drawer ([Slot.Drawer]). */
    data class App(val app: AppInfo, val from: Slot) : DragPayload

    /** A widget of the row [row]. */
    data class Widget(val item: Long, val row: Long) : DragPayload

    /** A whole block (a grid of apps, in edit mode). */
    data class Block(val block: Long) : DragPayload
}

/** The places at the top of the screen that do something with what is dropped on them. */
enum class DropZone(val title: String) {
    Remove("Remover"),
    Uninstall("Desinstalar"),
}

/** Where what is carried would go if the finger was lifted now. */
@Immutable
sealed interface DragTarget {
    /** [over]: for a drop onto another app ([AppDrop.Into]), its place as shown. */
    data class App(val drop: AppDrop, val over: Slot? = null) : DragTarget
    data class Block(val drop: BlockDrop) : DragTarget
    data class Zone(val zone: DropZone) : DragTarget
}

/** One drag: what is carried, where its ghost is and how the home screen would look after the drop. */
@Stable
class DragSession internal constructor(
    val payload: DragPayload,
    internal val pointer: PointerId,
    /** Where the finger holds the ghost, from its top-left corner (px). */
    internal val grab: Offset,
    /** Size of the ghost (px). */
    val size: Size,
    val zones: List<DropZone>,
    /** The layout when the drag began. */
    internal val base: HomeLayout,
) {
    internal var finger = Offset.Zero
    internal var candidate: DragTarget? = null

    var topLeft by mutableStateOf(Offset.Zero)
        internal set
    var scale by mutableFloatStateOf(1f)
        internal set
    var alpha by mutableFloatStateOf(1f)
        internal set
    var target by mutableStateOf<DragTarget?>(null)
        internal set

    /** The layout to show meanwhile: the drop already made (and an empty page at the end, to drop on). */
    var preview by mutableStateOf<HomeLayout?>(null)
        internal set

    /** The place of the carried app, kept empty while it is carried. */
    var hiddenApp by mutableStateOf<Slot?>(null)
        internal set

    /** The finger was lifted: the ghost is flying to its place. */
    var landing by mutableStateOf(false)
        internal set

    /** The folder the app was dropped into (its key): the ghost flies into it. */
    var landingKey by mutableStateOf<String?>(null)
        internal set

    /** The place (as shown) of the app the carried one is held over: they would make a folder. */
    val folding: Slot?
        get() = if (landing) null else (target as? DragTarget.App)?.takeIf { it.drop is AppDrop.Into }?.over

    /** The last place the app would have gone to, before it was held over another app. */
    internal var place: DragTarget? = null

    val hiddenItem: Long? = (payload as? DragPayload.Widget)?.item
    val hiddenBlock: Long? = (payload as? DragPayload.Block)?.block

    internal val center: Offset get() = topLeft + Offset(size.width / 2f, size.height / 2f)
}

/** What a part of the screen is, for working out where a drop goes. */
internal sealed interface SpotInfo {
    val key: String

    data class Page(val page: Int) : SpotInfo {
        override val key get() = "page:$page"
    }

    /** A block of a page, without the space above it. */
    data class Block(val page: Int, val block: Long) : SpotInfo {
        override val key get() = "block:$block"
    }

    class Grid(val page: Int, val block: Long, val geometry: GridGeometry) : SpotInfo {
        override val key get() = "grid:$block"
    }

    data class Item(val item: Long) : SpotInfo {
        override val key get() = "item:$item"
    }

    /** The dock; [centers] are the x of its places (px from its left), [tile] the size of its tiles (px). */
    class Dock(val centers: List<Float>, val tile: Float = 0f) : SpotInfo {
        override val key get() = "dock"
    }

    /** Where the carried thing will land. */
    data object Placeholder : SpotInfo {
        override val key get() = "placeholder"
    }

    data class Zone(val zone: DropZone) : SpotInfo {
        override val key get() = "zone:${zone.name}"
    }
}

/**
 * Carries apps and widgets around the home screen: the screen tells it where its
 * parts are ([dragSpot]), a long press and a move start a drag ([start]) and the
 * host ([dragHost]) follows the finger until it is lifted.
 */
@Stable
class DragController(private val scope: CoroutineScope) {
    var session by mutableStateOf<DragSession?>(null)
        private set

    internal val spots = HashMap<String, SpotNode>()
    private val snapshots = HashMap<Long, GraphicsLayer>()
    internal var graphics: GraphicsContext? = null

    /** The layout on the home screen. */
    var layout: () -> HomeLayout = { HomeLayout() }
    var fits: PageFits = { _, _, _ -> true }
    var zonesFor: (DragPayload) -> List<DropZone> = { emptyList() }
    var onStart: (DragPayload) -> Unit = {}

    /** The thing would now go somewhere else (a tick is felt). */
    var onTarget: () -> Unit = {}

    /** Puts what was carried where it was dropped: the layout afterwards, or null if nothing changed. */
    var onDrop: (DragPayload, DragTarget) -> HomeLayout? = { _, _ -> null }
    var onEnd: (DragPayload) -> Unit = {}

    /** Shows the page next to the current one (-1, +1), when the finger waits at an edge. */
    var flipPage: suspend (Int) -> Unit = {}

    /** Shows a page: at once, or sliding. */
    var showPage: (page: Int, animate: Boolean) -> Unit = { _, _ -> }

    internal var rootSize = IntSize.Zero
    internal var density = 1f

    private var edgeJob: Job? = null
    private var edgeSide = 0
    private var flipping = false

    // an app held over another: after a moment it would go into it
    private var intoJob: Job? = null
    private var intoWaiting: DragTarget.App? = null
    private var intoReady: DragTarget.App? = null

    // -------------------------------------------------------- snapshots

    /** The picture of a widget or block, drawn by it and shown as its ghost while it is carried. */
    internal fun snapshot(id: Long): GraphicsLayer? =
        snapshots[id] ?: graphics?.createGraphicsLayer()?.also { snapshots[id] = it }

    internal fun snapshotOrNull(id: Long): GraphicsLayer? = snapshots[id]

    /** Lets go of the pictures of widgets and blocks that are no longer on the home screen. */
    fun keepSnapshots(ids: Set<Long>) {
        val carried = setOfNotNull(session?.hiddenItem, session?.hiddenBlock)
        val gone = snapshots.keys.filter { it !in ids && it !in carried }
        gone.forEach { id -> snapshots.remove(id)?.let { graphics?.releaseGraphicsLayer(it) } }
    }

    // ----------------------------------------------------------- the drag

    fun start(payload: DragPayload, start: DragStart) {
        if (session != null) return
        stopInto()
        val base = layout()
        val s = DragSession(
            payload = payload,
            pointer = start.pointer,
            grab = start.position - start.bounds.topLeft,
            size = start.bounds.size,
            zones = zonesFor(payload),
            base = base,
        )
        s.finger = start.position
        s.topLeft = start.bounds.topLeft
        s.hiddenApp = (payload as? DragPayload.App)?.from?.takeIf { it !is Slot.Drawer }
        s.preview = base.withTrailingPage()
        session = s
        onStart(payload)
        scope.launch {
            animate(1f, LIFT, animationSpec = spring(dampingRatio = 0.6f, stiffness = 600f)) { v, _ ->
                if (!s.landing) s.scale = v
            }
        }
        retarget(s)
    }

    internal fun move(position: Offset) {
        val s = session ?: return
        if (s.landing) return
        s.finger = position
        s.topLeft = position - s.grab
        watchEdges(s)
        if (!flipping) retarget(s)
    }

    /** The finger was lifted. */
    internal fun release() {
        val s = session ?: return
        if (s.landing) return
        stopEdges()
        stopInto()
        s.landing = true
        val target = s.target
        val after = target?.let { onDrop(s.payload, it) }
        val into = (target as? DragTarget.App)?.drop as? AppDrop.Into
        when {
            target is DragTarget.Zone -> vanish(s)
            after != null && into != null -> {
                // into the folder: made just now, or the one it was dropped on
                val folder = (after.folders.keys - s.base.folders.keys).firstOrNull() ?: s.base.appAt(into.at)
                s.landingKey = folder
                s.hiddenApp = null
                s.preview = after
                (folder?.let(after::slotOf) as? Slot.Grid)?.let { showPage(it.page, false) }
                land(s)
            }
            after != null -> {
                s.preview = after
                landedPage(s, after)?.let { showPage(it, false) }
                land(s)
            }
            s.payload is DragPayload.App && s.payload.from.isAway -> vanish(s)
            else -> goBack(s)
        }
    }

    /** Puts the carried thing back where it was (the home button was pressed). */
    fun cancel() {
        val s = session ?: return
        if (s.landing) return
        stopEdges()
        stopInto()
        s.landing = true
        if (s.payload is DragPayload.App && s.payload.from.isAway) vanish(s) else goBack(s)
    }

    /** The drawer or a folder: places the ghost can't fly back to (they are closed by now). */
    private val Slot.isAway: Boolean get() = this == Slot.Drawer || this is Slot.Folder

    private fun goBack(s: DragSession) {
        s.target = null
        s.preview = s.base
        s.hiddenApp = (s.payload as? DragPayload.App)?.from?.takeIf { it !is Slot.Drawer }
        val page = when (val p = s.payload) {
            is DragPayload.App -> (p.from as? Slot.Grid)?.block?.let(s.base::pageOf)
            is DragPayload.Widget -> s.base.pageOf(p.row)
            is DragPayload.Block -> s.base.pageOf(p.block)
        }
        if (page != null && page >= 0) showPage(page, true)
        land(s)
    }

    private fun landedPage(s: DragSession, after: HomeLayout): Int? = when (val p = s.payload) {
        is DragPayload.App -> (s.hiddenApp as? Slot.Grid)?.block?.let(after::pageOf)
        is DragPayload.Widget -> after.rowOfItem(p.item)?.id?.let(after::pageOf)
        is DragPayload.Block -> after.pageOf(p.block)
    }?.takeIf { it >= 0 }

    /** The ghost flies into its place (followed frame by frame: the place may still be moving). */
    private fun land(s: DragSession) {
        scope.launch {
            val fromCenter = s.center
            val fromScale = s.scale
            val start = withFrameNanos { it }
            var t = 0f
            while (t < 1f) {
                val now = withFrameNanos { it }
                t = ((now - start) / LAND_NANOS).coerceIn(0f, 1f)
                val e = FastOutSlowInEasing.transform(t)
                val dest = spots[SpotInfo.Placeholder.key]?.bounds
                if (dest == null || dest.width < 1f) {
                    s.alpha = 1f - e
                    continue
                }
                // into a folder it gets as small as the apps in it, and fades
                val into = s.landingKey != null
                val scaleTo = min(dest.width / s.size.width, dest.height / s.size.height) * if (into) 0.3f else 1f
                val center = lerp(fromCenter, dest.center, e)
                s.scale = lerp(fromScale, scaleTo, e)
                if (into) s.alpha = 1f - e * e
                s.topLeft = center - Offset(s.size.width / 2f, s.size.height / 2f)
            }
            end(s)
        }
    }

    private fun vanish(s: DragSession) {
        scope.launch {
            val fromScale = s.scale
            animate(0f, 1f, animationSpec = tween(180)) { v, _ ->
                s.alpha = 1f - v
                s.scale = lerp(fromScale, 0.6f, v)
            }
            end(s)
        }
    }

    private fun end(s: DragSession) {
        if (session === s) session = null
        onEnd(s.payload)
    }

    // ------------------------------------------------------------ edges

    private fun watchEdges(s: DragSession) {
        val edge = EDGE_DP * density
        val side = when {
            pageAt(s.finger) == null -> 0
            s.finger.x < edge -> -1
            s.finger.x > rootSize.width - edge -> 1
            else -> 0
        }
        if (side == edgeSide) return
        stopEdges()
        edgeSide = side
        if (side == 0) return
        edgeJob = scope.launch {
            delay(EDGE_WAIT_MS)
            while (isActive) {
                flipping = true
                // the page change goes on even if the finger leaves the edge meanwhile
                scope.launch { flipPage(side) }.join()
                flipping = false
                session?.takeIf { !it.landing }?.let(::retarget)
                delay(EDGE_AGAIN_MS)
            }
        }
    }

    private fun stopEdges() {
        edgeJob?.cancel()
        edgeJob = null
        edgeSide = 0
        flipping = false
    }

    // ---------------------------------------------------------- targets

    private fun retarget(s: DragSession) {
        val candidate = when (val p = s.payload) {
            // the finger or the icon over "Remover" (the icon may hang below the finger)
            is DragPayload.App -> (zoneAt(s, s.finger) ?: zoneAt(s, s.center))?.also { stopInto() } ?: appTarget(s, p)
            else -> zoneAt(s, s.finger) ?: blockTarget(s)
        }
        if (candidate == s.candidate && s.preview != null) return
        s.candidate = candidate
        val before = s.target
        when (val p = s.payload) {
            is DragPayload.App -> {
                val drop = (candidate as? DragTarget.App)?.drop
                if (drop is AppDrop.Into) {
                    // over another app: the screen stays as it is, that app opens up into a folder
                    s.target = candidate
                    if (s.target != before) onTarget()
                    return
                }
                s.place = candidate
                val move = drop?.let { s.base.withAppMoved(p.app.key, p.from, it, fits) }
                s.target = if (drop != null && move == null) null else candidate
                s.preview = (move?.layout ?: s.base).withTrailingPage()
                s.hiddenApp = move?.at ?: p.from.takeIf { it !is Slot.Drawer }
            }
            is DragPayload.Widget -> {
                val drop = (candidate as? DragTarget.Block)?.drop
                val move = drop?.let { s.base.withWidgetMoved(p.item, it, fits) }
                s.target = if (drop != null && move == null) null else candidate
                s.preview = (move?.layout ?: s.base).withTrailingPage()
            }
            is DragPayload.Block -> {
                val drop = (candidate as? DragTarget.Block)?.drop as? BlockDrop.Between
                val moved = drop?.let { s.base.withBlockMovedTo(p.block, it.page, it.before, fits) }
                s.target = if (candidate is DragTarget.Block && moved == null) null else candidate
                s.preview = (moved ?: s.base).withTrailingPage()
            }
        }
        if (s.target != before && s.target != null) onTarget()
    }

    private fun zoneAt(s: DragSession, p: Offset): DragTarget.Zone? {
        if (s.zones.isEmpty()) return null
        val zones = s.zones.mapNotNull { z -> spots[SpotInfo.Zone(z).key]?.bounds?.let { z to it } }
        if (zones.isEmpty() || p.y > zones.maxOf { it.second.bottom } + ZONE_REACH_DP * density) return null
        return DragTarget.Zone(zones.minBy { abs(it.second.center.x - p.x) }.first)
    }

    private fun pageAt(p: Offset): SpotInfo.Page? = pageNodeAt(p)?.info as SpotInfo.Page?

    private fun pageNodeAt(p: Offset): SpotNode? =
        spots.values.firstOrNull { node -> node.info is SpotInfo.Page && node.bounds?.contains(p) == true }

    /** The page in the middle of the screen. */
    private fun shownPage(): SpotNode? {
        val middle = rootSize.width / 2f
        return spots.values.filter { it.info is SpotInfo.Page }
            .minByOrNull { node -> node.bounds?.let { abs(it.center.x - middle) } ?: Float.MAX_VALUE }
    }

    private fun boundsOf(info: SpotInfo): Rect? = spots[info.key]?.bounds

    /**
     * Apps go by the middle of the ghost: the icon is what the finger aims. Over an
     * app, the left half puts it before that app and the right half after it; held
     * over its middle for a moment, it goes into it (a folder).
     */
    private fun appTarget(s: DragSession, payload: DragPayload.App): DragTarget? {
        val c = s.center
        val shown = s.preview ?: s.base
        spots[SpotInfo.Dock(emptyList()).key]?.let { node ->
            val p = node.toLocal(c) ?: return@let
            val size = node.size
            val info = node.info as SpotInfo.Dock
            val centers = info.centers
            val reach = DOCK_REACH_DP * density
            if (centers.isNotEmpty() && p.x in 0f..size.width && p.y in -reach..(size.height + reach)) {
                val i = centers.indices.minBy { abs(centers[it] - p.x) }.coerceAtMost(DOCK_COUNT - 1)
                val hidden = (s.hiddenApp as? Slot.Dock)?.index ?: -1
                val over = shown.dock.getOrNull(i)
                if (over == null || i == hidden) {
                    stopInto()
                    return DragTarget.App(AppDrop.Dock(i))
                }
                val dx = p.x - centers[i]
                val dy = p.y - size.height / 2f
                if (isMiddle(dx, dy, info.tile) && canGoInto(payload, over)) {
                    val at = s.base.dock.nearestIndexOf(over, i)
                    if (at != null) return waitInto(s, DragTarget.App(AppDrop.Into(Slot.Dock(at)), over = Slot.Dock(i)))
                }
                stopInto()
                return DragTarget.App(AppDrop.Dock(beside(i, hidden, dx < 0).coerceIn(0, DOCK_COUNT - 1)))
            }
        }
        for (node in spots.values) {
            val info = node.info as? SpotInfo.Grid ?: continue
            // in the px of the grid as laid out (the page may be shown smaller)
            val p = node.toLocal(c) ?: continue
            val base = s.base.block(info.block) as? AppGrid ?: continue
            val grid = shown.block(info.block) as? AppGrid ?: base
            val g = info.geometry
            if (g.columns <= 0 || g.cellWidth <= 0f) continue
            // where the carried app is shown in this grid (-1: elsewhere)
            val hidden = (s.hiddenApp as? Slot.Grid)?.takeIf { it.block == grid.id }?.index ?: -1
            val count = if (grid.fixed) grid.apps.size else grid.apps.size + if (hidden >= 0) 0 else 1
            if (count == 0) continue
            val rows = (count + g.columns - 1) / g.columns
            val pitch = (g.rowHeight + g.rowGap).toFloat()
            val top = -g.rowGap / 2f
            var bottom = top + rows * pitch
            if (!grid.fixed && shown.pages.getOrNull(info.page)?.blocks?.lastOrNull()?.id == grid.id) {
                // the last grid of a page takes the room below it too
                boundsOf(SpotInfo.Page(info.page))?.let { page -> node.toLocal(Offset(c.x, page.bottom)) }
                    ?.let { bottom = max(bottom, it.y) }
            }
            if (p.x < 0f || p.x > node.size.width || p.y < top || p.y > bottom) continue
            val row = ((p.y - top) / pitch).toInt().coerceIn(0, rows - 1)
            val col = ((p.x - g.padding) / g.cellWidth).toInt().coerceIn(0, g.columns - 1)
            val index = row * g.columns + col
            if (grid.fixed && index >= count) {
                stopInto()
                return null
            }
            val over = grid.apps.getOrNull(index)
            if (over == null || index == hidden) {
                stopInto()
                return DragTarget.App(AppDrop.Cell(grid.id, index.coerceAtMost(count - 1)))
            }
            val dx = p.x - (g.padding + (col + 0.5f) * g.cellWidth)
            val dy = p.y - (row * pitch + g.tile / 2f)
            if (isMiddle(dx, dy, g.tile) && canGoInto(payload, over)) {
                val at = base.apps.nearestIndexOf(over, index)
                if (at != null) {
                    val into = AppDrop.Into(Slot.Grid(info.page, grid.id, at, grid.fixed))
                    return waitInto(s, DragTarget.App(into, over = Slot.Grid(info.page, grid.id, index, grid.fixed)))
                }
            }
            stopInto()
            return DragTarget.App(AppDrop.Cell(grid.id, beside(index, hidden, dx < 0).coerceIn(0, count - 1)))
        }
        stopInto()
        // room below the last block of a page: a new grid there
        val page = pageAt(c) ?: return null
        val last = s.base.pages.getOrNull(page.page)?.blocks?.lastOrNull() ?: return DragTarget.App(AppDrop.NewGrid(page.page))
        val lastBottom = boundsOf(SpotInfo.Block(page.page, last.id))?.bottom ?: return null
        return if (c.y > lastBottom + FREE_ROOM_DP * density) DragTarget.App(AppDrop.NewGrid(page.page)) else null
    }

    /** Over the middle of a tile of [tile] px: ([dx], [dy]) from its center. */
    private fun isMiddle(dx: Float, dy: Float, tile: Float) =
        tile > 0f && abs(dx) < tile * INTO_REACH && abs(dy) < tile * INTO_REACH

    /** Apps (not folders or the drawer button) go into other apps and folders, not into their own folder. */
    private fun canGoInto(payload: DragPayload.App, over: String) =
        payload.app.isApp && over != DRAWER_KEY && over != payload.app.key &&
            (payload.from as? Slot.Folder)?.folder != over

    /**
     * The place next to the app at [index]: before it or after it, the carried app
     * being shown at [hidden] (-1: elsewhere), which moves the others back by one.
     */
    private fun beside(index: Int, hidden: Int, before: Boolean): Int {
        val back = if (hidden in 0 until index) 1 else 0
        return if (before) index - back else index + 1 - back
    }

    /** Where [key] is in this list, nearest to [near] (the same app may be there twice). */
    private fun List<String?>.nearestIndexOf(key: String, near: Int): Int? =
        indices.filter { this[it] == key }.minByOrNull { abs(it - near) }

    /**
     * Held over the middle of another app: once it has been there a moment, it would
     * go into it. Meanwhile nothing changes (the place it had before is kept).
     */
    private fun waitInto(s: DragSession, into: DragTarget.App): DragTarget? {
        if (into == intoReady) return into
        if (into != intoWaiting) {
            intoWaiting = into
            intoReady = null
            intoJob?.cancel()
            intoJob = scope.launch {
                delay(INTO_WAIT_MS)
                intoReady = into
                session?.takeIf { it === s && !it.landing && !flipping }?.let(::retarget)
            }
        }
        return s.place.takeIf { it !is DragTarget.Zone }
    }

    private fun stopInto() {
        intoJob?.cancel()
        intoJob = null
        intoWaiting = null
        intoReady = null
    }

    /** Widgets and blocks go by the finger: between two blocks, or into a row of widgets. */
    private fun blockTarget(s: DragSession): DragTarget? {
        // beside or above the (shrunk) pages: the page shown, at the nearest height
        val pageNode = pageNodeAt(s.finger) ?: shownPage() ?: return null
        val page = (pageNode.info as SpotInfo.Page).page
        val pageBounds = pageNode.bounds ?: return null
        val f = Offset(s.finger.x, s.finger.y.coerceIn(pageBounds.top, pageBounds.bottom))
        val shown = s.preview ?: s.base
        val blocks = shown.pages.getOrNull(page)?.blocks.orEmpty()
        val item = s.hiddenItem
        // the block that is only the carried thing: over it, nothing changes
        val placeholder = s.hiddenBlock ?: blocks.firstOrNull { b ->
            b is WidgetRow && b.items.size == 1 && b.items[0].id == item
        }?.id
        if (placeholder != null) {
            boundsOf(SpotInfo.Block(page, placeholder))?.let { r ->
                if (f.y >= r.top && f.y <= r.bottom && blocks.any { it.id == placeholder }) return s.candidate
            }
        }
        val others = blocks.filter { it.id != placeholder }.mapNotNull { b ->
            boundsOf(SpotInfo.Block(page, b.id))?.let { b to it }
        }
        fun between(before: Long?) = DragTarget.Block(BlockDrop.Between(page, before))
        for ((i, pair) in others.withIndex()) {
            val (b, r) = pair
            if (f.y < r.top) return between(b.id)
            if (f.y > r.bottom) continue
            if (b is WidgetRow && item != null) {
                val items = b.items.filter { it.id != item }
                val band = r.height * 0.25f
                if (items.size < MAX_ROW_ITEMS && f.y >= r.top + band && f.y <= r.bottom - band) {
                    val index = items.count { other -> (boundsOf(SpotInfo.Item(other.id))?.center?.x ?: Float.MAX_VALUE) < f.x }
                    return DragTarget.Block(BlockDrop.IntoRow(b.id, index))
                }
            }
            return if (f.y < r.center.y) between(b.id) else between(others.getOrNull(i + 1)?.first?.id)
        }
        return between(null)
    }

    private fun HomeLayout.withTrailingPage(): HomeLayout =
        if (pages.lastOrNull()?.blocks?.isEmpty() == true) this else copy(pages = pages + HomePage(emptyList()))

    private companion object {
        const val LIFT = 1.07f
        const val LAND_NANOS = 240_000_000f
        const val EDGE_DP = 30f
        const val EDGE_WAIT_MS = 420L
        const val EDGE_AGAIN_MS = 650L
        const val ZONE_REACH_DP = 10f
        const val DOCK_REACH_DP = 18f
        const val FREE_ROOM_DP = 10f

        /** How near the middle of an app the carried one must be to go into it (of the tile's size, each way). */
        const val INTO_REACH = 0.3f

        /** How long it waits over an app before it would go into it. */
        const val INTO_WAIT_MS = 300L
    }
}

// --------------------------------------------------------------- spots

internal class SpotNode(var controller: DragController, var info: SpotInfo) : Modifier.Node(), LayoutAwareModifierNode {
    private var coordinates: LayoutCoordinates? = null

    /** Where it is on the screen (root px), as shown: smaller while the page is shrunk. */
    val bounds: Rect?
        get() = coordinates?.takeIf { it.isAttached }?.shownBounds()

    /** A point of the screen (root px) in the px of this part, as laid out. */
    fun toLocal(point: Offset): Offset? =
        coordinates?.takeIf { it.isAttached }?.let { it.localPositionOf(it.findRootCoordinates(), point) }

    /** Its size as laid out (px). */
    val size: Size
        get() = coordinates?.takeIf { it.isAttached }?.size?.toSize() ?: Size.Zero

    override fun onPlaced(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        controller.spots[info.key] = this
    }

    fun update(controller: DragController, info: SpotInfo) {
        if (controller !== this.controller || info.key != this.info.key) unregister()
        this.controller = controller
        this.info = info
        if (coordinates != null) controller.spots[info.key] = this
    }

    override fun onDetach() {
        unregister()
        coordinates = null
    }

    private fun unregister() {
        if (controller.spots[info.key] === this) controller.spots.remove(info.key)
    }
}

private class SpotElement(val controller: DragController, val info: SpotInfo) : ModifierNodeElement<SpotNode>() {
    override fun create() = SpotNode(controller, info)
    override fun update(node: SpotNode) = node.update(controller, info)
    override fun equals(other: Any?) = other is SpotElement && other.controller === controller && other.info == info
    override fun hashCode() = System.identityHashCode(controller) * 31 + info.hashCode()
    override fun InspectorInfo.inspectableProperties() {
        name = "dragSpot"
    }
}

/** Tells the drags what this part of the screen is (nothing without a controller). */
internal fun Modifier.dragSpot(controller: DragController?, info: SpotInfo): Modifier =
    if (controller == null) this else this then SpotElement(controller, info)

/**
 * Follows the finger of a drag over everything inside (the home screen and the
 * drawer), seeing the touches before anything else and keeping them from it.
 */
fun Modifier.dragHost(controller: DragController): Modifier = this
    .onSizeChanged { controller.rootSize = it }
    .pointerInput(controller) {
        controller.density = density
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val s = controller.session ?: continue
                if (s.landing) continue
                val change = event.changes.firstOrNull { it.id == s.pointer } ?: continue
                event.changes.forEach { it.consume() }
                if (change.pressed) controller.move(change.position) else controller.release()
            }
        }
    }

// ------------------------------------------------------------- gestures

private enum class Press { Tap, LongPress, Cancel }

/** Waits for the end of a press: a tap, a long press, or nothing (the finger moved or was taken). */
private suspend fun AwaitPointerEventScope.awaitPress(
    down: PointerInputChange,
    pass: PointerEventPass,
    consumeTap: Boolean,
): Press {
    val slop = viewConfiguration.touchSlop
    var result = Press.LongPress
    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        while (true) {
            val change = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id }
            if (change == null || change.isConsumed) {
                result = Press.Cancel
                break
            }
            if (!change.pressed) {
                if (consumeTap) change.consume()
                result = Press.Tap
                break
            }
            if ((change.position - down.position).getDistance() > slop) {
                result = Press.Cancel
                break
            }
        }
    }
    return result
}

/**
 * After a long press: the finger lifted where it was (nothing more), or moved
 * away, which starts a drag. The touches are kept from everything else meanwhile.
 */
private suspend fun AwaitPointerEventScope.awaitHoldMove(
    down: PointerInputChange,
    pass: PointerEventPass,
    onMove: (PointerInputChange) -> Unit,
) {
    val slop = viewConfiguration.touchSlop
    while (true) {
        val change = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id } ?: return
        if (change.isConsumed) return
        change.consume()
        if (!change.pressed) return
        if ((change.position - down.position).getDistance() > slop) {
            onMove(change)
            return
        }
    }
}

private fun LayoutCoordinates.start(change: PointerInputChange): DragStart? {
    if (!isAttached) return null
    return DragStart(change.id, localToRoot(change.position), shownBounds())
}

/** The bounds on the screen (root px), with the scaling of the layers around. */
internal fun LayoutCoordinates.shownBounds(): Rect {
    val a = localToRoot(Offset.Zero)
    val b = localToRoot(Offset(size.width.toFloat(), size.height.toFloat()))
    return Rect(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y))
}

/**
 * Tap, long press and, after the long press, a drag: the finger moving on carries
 * the thing away ([onDragStart]). Moving before the long press leaves the touch to
 * the pages or the list (they scroll). Shrinks a little while pressed.
 */
@Composable
fun Modifier.pressAndDrag(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDragStart: (DragStart) -> Unit,
    pressedScale: Float = 0.9f,
): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, label = "press")
    val click by rememberUpdatedState(onClick)
    val longClick by rememberUpdatedState(onLongClick)
    val drag by rememberUpdatedState(onDragStart)
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onPlaced { place[0] = it }
        .semantics {
            onClick { click(); true }
            onLongClick { longClick(); true }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                pressed = true
                try {
                    when (awaitPress(down, PointerEventPass.Main, consumeTap = true)) {
                        Press.Tap -> click()
                        Press.Cancel -> Unit
                        Press.LongPress -> {
                            pressed = false
                            longClick()
                            awaitHoldMove(down, PointerEventPass.Main) { change ->
                                place[0]?.start(change)?.let(drag)
                            }
                        }
                    }
                } finally {
                    pressed = false
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * A long press that wins over the buttons inside a widget: it sees the touches
 * before them and, once it fires, keeps the rest of the touch from them (so they
 * don't get a click). Moving on after it starts a drag. Moving before it (to change
 * pages) cancels it.
 */
@Composable
fun Modifier.longPressFirst(onLongPress: () -> Unit, onDragStart: ((DragStart) -> Unit)? = null): Modifier {
    val long by rememberUpdatedState(onLongPress)
    val drag by rememberUpdatedState(onDragStart)
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onPlaced { place[0] = it }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (awaitPress(down, PointerEventPass.Initial, consumeTap = false) != Press.LongPress) return@awaitEachGesture
                long()
                awaitHoldMove(down, PointerEventPass.Initial) { change ->
                    drag?.let { d -> place[0]?.start(change)?.let(d) }
                }
            }
        }
}

/** Tap, long press and drag after the long press, for the outlines of edit mode. */
@Composable
fun Modifier.tapHoldDrag(onTap: () -> Unit, onLongPress: () -> Unit, onDragStart: ((DragStart) -> Unit)?): Modifier {
    val tap by rememberUpdatedState(onTap)
    val long by rememberUpdatedState(onLongPress)
    val drag by rememberUpdatedState(onDragStart)
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onPlaced { place[0] = it }
        .pointerInput(Unit) { detectTapHoldDrag({ tap() }, { long() }) { change -> drag?.let { d -> place[0]?.start(change)?.let(d) } } }
}

private suspend fun PointerInputScope.detectTapHoldDrag(
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onMove: (PointerInputChange) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        when (awaitPress(down, PointerEventPass.Main, consumeTap = true)) {
            Press.Tap -> onTap()
            Press.Cancel -> Unit
            Press.LongPress -> {
                onLongPress()
                awaitHoldMove(down, PointerEventPass.Main, onMove)
            }
        }
    }
}

// ----------------------------------------------------------------- views

private val GhostStyle = GlassStyle.Tile.copy(elevation = 16.dp)

/** What is being carried, under the finger. */
@Composable
fun DragGhost(controller: DragController) {
    val s = controller.session ?: return
    val density = LocalDensity.current
    val size = with(density) { DpSize(s.size.width.toDp(), s.size.height.toDp()) }
    Box(
        Modifier
            .offset { s.topLeft.round() }
            .size(size)
            .graphicsLayer {
                scaleX = s.scale
                scaleY = s.scale
                alpha = s.alpha
            },
    ) {
        when (val p = s.payload) {
            is DragPayload.App -> GlassBox(
                modifier = Modifier.fillMaxSize(),
                shape = GlassShape(size.width * 0.31f),
                style = GhostStyle,
                contentAlignment = Alignment.Center,
                layer = false,
            ) {
                AppIconImage(p.app, size.width * 0.8f)
            }
            is DragPayload.Widget -> Snapshot(controller.snapshotOrNull(p.item))
            is DragPayload.Block -> Snapshot(controller.snapshotOrNull(p.block))
        }
    }
}

@Composable
private fun Snapshot(layer: GraphicsLayer?) {
    if (layer == null) return
    Spacer(Modifier.fillMaxSize().drawBehind { drawSnapshot(layer) })
}

/** Draws a recorded picture (only possible on the GPU; the tests draw in software). */
internal fun DrawScope.drawSnapshot(layer: GraphicsLayer) {
    if (drawContext.canvas.nativeCanvas.isHardwareAccelerated) drawLayer(layer)
}

/** "Remover" and "Desinstalar" at the top while something is carried. */
@Composable
fun DropZones(controller: DragController, topInset: Dp) {
    val s = controller.session
    val last = remember { arrayOf(emptyList<DropZone>()) }
    if (s != null && s.zones.isNotEmpty()) last[0] = s.zones
    val hovered = (s?.target as? DragTarget.Zone)?.zone
    AnimatedVisibility(
        visible = s != null && !s.landing && s.zones.isNotEmpty(),
        enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 500f)) { -it } + fadeIn(tween(160)),
        exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(160)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = topInset + 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            for (zone in last[0]) {
                ZonePill(
                    zone = zone,
                    hovered = zone == hovered,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .dragSpot(controller, SpotInfo.Zone(zone)),
                )
            }
        }
    }
}

@Composable
private fun ZonePill(zone: DropZone, hovered: Boolean, modifier: Modifier) {
    val theme = LocalTheme.current
    val tint by animateColorAsState(
        if (hovered) theme.destructive.copy(alpha = 0.45f) else theme.destructive.copy(alpha = 0f),
        label = "zone",
    )
    GlassBox(modifier = modifier, shape = GlassShape.Pill, style = GlassStyle.Pill, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(tint),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            val color = if (hovered) theme.textPrimary else theme.icon
            Glyph(Modifier.size(18.dp)) { if (zone == DropZone.Uninstall) trash(color) else close(color) }
            Spacer(Modifier.width(8.dp))
            BasicText(zone.title, style = textStyle(14.dp.textSize(), theme.textPrimary, FontWeight.Medium))
        }
    }
}

private fun lerp(a: Offset, b: Offset, t: Float) = Offset(lerp(a.x, b.x, t), lerp(a.y, b.y, t))
