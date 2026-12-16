package io.github.akiraaa47sketch.launcher.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** Let go past an end, the content goes back on this spring (no wobble, like the iPhone). */
private val Release = spring<Float>(dampingRatio = 1f, stiffness = 240f, visibilityThreshold = 0.5f)

/** A fling that hits an end goes on a little past it and comes back. */
private val Bounce = spring<Float>(dampingRatio = 1f, stiffness = 200f, visibilityThreshold = 0.5f)

/** What the items trailing behind a scroll follow it with. */
private val Trail = spring<Float>(dampingRatio = 0.9f, stiffness = 800f, visibilityThreshold = 0.5f)

/** How much of the trailing spring's distance the items lag (the rest would be too much). */
private const val TRAIL_SHARE = 0.35f

/**
 * How far content gives when a finger pulls it [d] px past an end: as much at first, less
 * and less, never more than [reach] (the iPhone's rubber band).
 */
fun rubberBand(d: Float, reach: Float): Float {
    if (reach <= 0f || d == 0f) return 0f
    val x = abs(d)
    return sign(d) * (1f - 1f / (x * 0.55f / reach + 1f)) * reach
}

/**
 * How something that scrolls feels, like on the iPhone. Pulled past an end, its content
 * gives like rubber and springs back when let go; a fling that hits an end goes on a
 * little past it and comes back. [offset] is how far the content is moved for that (px,
 * along the scroll), to be added where it is drawn.
 *
 * With a [trail], the items away from the finger also lag a little behind while it
 * scrolls, as if held to it by springs ([itemOffset]).
 *
 * The scrolling thing gets [connection] (nested scroll) and [watchFinger].
 */
@Stable
class ScrollFeel internal constructor(
    private val scope: CoroutineScope,
    private val orientation: Orientation,
    /** The most the content gives past an end (px). */
    private val reach: Float,
    /** The farthest an item trails behind (px; 0: they don't). */
    private val trail: Float,
    /** Whether a pull past the start is this one's (not when a parent uses it, like the drawer closing). */
    private val pullStart: Boolean,
) {
    /** How far the content is moved past an end (px; + past the start, − past the end). */
    var offset by mutableFloatStateOf(0f)
        private set

    // how far the finger has pulled past the end (offset is the rubber of it)
    private var pulled = 0f
    private var settling: Job? = null

    // where the content is (what it scrolled, added up) and a spring that follows it
    private var moved = 0f
    private val follower = Animatable(0f)
    private var following: Job? = null

    /** Where the finger is along the scroll (px from the start of the scrolling thing; NaN: none yet). */
    var finger = Float.NaN
        internal set

    /** Whether it scrolls up and down (else sideways). */
    val vertical: Boolean get() = orientation == Orientation.Vertical

    private fun along(o: Offset) = if (orientation == Orientation.Vertical) o.y else o.x
    private fun along(v: Velocity) = if (orientation == Orientation.Vertical) v.y else v.x
    private fun offsetOf(d: Float) = if (orientation == Orientation.Vertical) Offset(0f, d) else Offset(d, 0f)
    private fun velocityOf(d: Float) = if (orientation == Orientation.Vertical) Velocity(0f, d) else Velocity(d, 0f)

    private fun pullTo(p: Float) {
        pulled = p
        offset = rubberBand(p, reach)
    }

    /** How far the items trail behind (px, before the share of each item). */
    val lag: Float
        get() = if (trail <= 0f) 0f else ((follower.value - moved) * TRAIL_SHARE).coerceIn(-trail, trail)

    /**
     * How far an item whose middle is [center] px from the start of the scrolling thing,
     * [size] px long, is moved: the rubber at the ends, and its trail (the farther from
     * the finger, the more).
     */
    fun itemOffset(center: Float, size: Float): Float {
        val l = lag
        if (l == 0f || size <= 0f) return offset
        val from = if (finger.isNaN()) center else abs(center - finger)
        return offset + l * (from / size * 1.4f).coerceIn(0f, 1f)
    }

    val connection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val a = along(available)
            // pulled past an end, going back takes the rubber in before the content scrolls
            if (pulled != 0f && a != 0f && sign(a) != sign(pulled)) {
                settling?.cancel()
                val used = if (abs(a) > abs(pulled)) -pulled else a
                pullTo(pulled + used)
                return offsetOf(used)
            }
            return Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            follow(along(consumed))
            val a = along(available)
            if (source != NestedScrollSource.UserInput || a == 0f) return Offset.Zero
            if (a > 0f && pulled >= 0f && !pullStart) return Offset.Zero
            settling?.cancel()
            pullTo(pulled + a)
            return offsetOf(a)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (pulled == 0f) return Velocity.Zero
            // let go past an end: back, from the speed of the finger
            val v = along(available)
            settle(Release, v * 0.3f)
            return available
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val v = along(available)
            if (abs(v) < 60f || pulled != 0f) return Velocity.Zero
            // a fling that hit an end: on past it, and back
            val most = reach * 38f
            settle(Bounce, (v * 0.5f).coerceIn(-most, most))
            return velocityOf(v)
        }
    }

    private fun settle(spec: androidx.compose.animation.core.AnimationSpec<Float>, velocity: Float) {
        settling?.cancel()
        val from = offset
        pulled = 0f
        settling = scope.launch {
            animate(from, 0f, velocity, spec) { value, _ -> offset = value }
        }
    }

    private fun follow(delta: Float) {
        if (trail <= 0f || delta == 0f) return
        moved += delta
        if (following?.isActive != true || follower.targetValue != moved) {
            following = scope.launch { follower.animateTo(moved, Trail) }
        }
    }
}

/**
 * A [ScrollFeel] for a list or a pager; the glass in it reads where it is while it moves.
 *
 * @param reach the most the content gives past an end.
 * @param trail the farthest an item trails behind while it scrolls (0: they don't).
 * @param pullStart whether a pull past the start is this one's.
 */
@Composable
fun rememberScrollFeel(
    orientation: Orientation,
    reach: Dp = 56.dp,
    trail: Dp = 0.dp,
    pullStart: Boolean = true,
): ScrollFeel {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val feel = remember(orientation, density, pullStart) {
        with(density) { ScrollFeel(scope, orientation, reach.toPx(), trail.toPx(), pullStart) }
    }
    LaunchedEffect(feel) {
        snapshotFlow { feel.offset + feel.lag }.collect {
            GlassPositions.refresh()
            withFrameNanos { }
            GlassPositions.refresh()
        }
    }
    return feel
}

/** Tells [feel] where the finger is (without taking the touches). */
fun Modifier.watchFinger(feel: ScrollFeel, vertical: Boolean = true): Modifier = pointerInput(feel) {
    awaitPointerEventScope {
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull() ?: continue
            if (change.pressed) feel.finger = if (vertical) change.position.y else change.position.x
        }
    }
}

/**
 * Moves an item of a list as [feel] says: past the ends with the rest of the content, and
 * trailing behind the scroll by how far it is from the finger. Only where it is drawn
 * changes (nothing is measured again).
 */
fun Modifier.feelItem(feel: ScrollFeel): Modifier = this then FeelItemElement(feel)

private data class FeelItemElement(val feel: ScrollFeel) : ModifierNodeElement<FeelItemNode>() {
    override fun create() = FeelItemNode(feel)
    override fun update(node: FeelItemNode) {
        node.feel = feel
    }
}

private class FeelItemNode(var feel: ScrollFeel) : Modifier.Node(), LayoutModifierNode, LayoutAwareModifierNode {
    // the middle of the item along the list, and how long the list is (px; from the last placing)
    private var center = 0f
    private var span = 0f

    private val layer: GraphicsLayerScope.() -> Unit = {
        val o = feel.itemOffset(center, span)
        if (feel.vertical) translationY = o else translationX = o
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.placeWithLayer(0, 0, layerBlock = layer) }
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        val parent = coordinates.parentLayoutCoordinates ?: return
        val at = coordinates.positionInParent()
        if (feel.vertical) {
            center = at.y + coordinates.size.height / 2f
            span = parent.size.height.toFloat()
        } else {
            center = at.x + coordinates.size.width / 2f
            span = parent.size.width.toFloat()
        }
    }
}

/**
 * Leaves out Android's own stretch (or glow) at the ends of what scrolls in [content]:
 * a [ScrollFeel] gives its rubber instead.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoStretch(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalOverscrollConfiguration provides null, content = content)
}
