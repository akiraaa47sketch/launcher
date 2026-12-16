package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ReflowSpring = spring(
    dampingRatio = 0.8f,
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

/**
 * Places children where a layout wants them and, when they change order, slides
 * each one from where it was to where it goes. The sliding is done by the layout
 * (not by a layer), so the glass of the children keeps showing what is behind it.
 * Children are told apart by their layoutId. Changes of size alone (a row being
 * made taller, the icons made bigger) don't slide: the children follow at once.
 */
internal class Reflow(private val scope: CoroutineScope) {
    private val slides = HashMap<Any, Animatable<IntOffset, AnimationVector2D>>()
    private var order: List<Any> = emptyList()

    fun Placeable.PlacementScope.placeAll(placeables: List<Placeable>, keys: List<Any>, targets: List<IntOffset>) {
        val reordered = order.isNotEmpty() && keys != order
        order = keys
        for (i in placeables.indices) {
            val key = keys[i]
            val target = targets[i]
            var slide = slides[key]
            if (slide == null) {
                slide = Animatable(target, IntOffset.VectorConverter)
                slides[key] = slide
            } else if (slide.targetValue != target) {
                if (reordered || slide.isRunning) {
                    val s = slide
                    scope.launch { s.animateTo(target, ReflowSpring) }
                } else {
                    slide = Animatable(target, IntOffset.VectorConverter)
                    slides[key] = slide
                }
            }
            placeables[i].place(slide.value)
        }
        if (slides.size > keys.size) slides.keys.retainAll(keys.toSet())
    }
}

/** Where the cells of a [ReflowGrid] are, as last measured (px). */
internal class GridGeometry {
    var columns = 1
    var padding = 0
    var cellWidth = 0f
    var rowHeight = 0
    var rowGap = 0

    /** Size of the glass tiles of the apps (px), at the top of the cells. */
    var tile = 0f
}

/**
 * A grid of [columns] cells, filled row by row; each child is as wide as a cell and
 * the rows are as high as the tallest child. Children that change places slide.
 */
@Composable
internal fun ReflowGrid(
    columns: Int,
    rowGap: Dp,
    padding: Dp,
    modifier: Modifier = Modifier,
    geometry: GridGeometry = remember { GridGeometry() },
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val reflow = remember { Reflow(scope) }
    Layout(content, modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val pad = padding.roundToPx()
        val cell = (width - 2 * pad).coerceAtLeast(0) / columns.toFloat()
        val cellWidth = cell.toInt()
        val placeables = measurables.map { it.measure(Constraints(minWidth = cellWidth, maxWidth = cellWidth)) }
        val rowHeight = placeables.maxOfOrNull { it.height } ?: 0
        val gap = rowGap.roundToPx()
        val rows = (placeables.size + columns - 1) / columns
        geometry.columns = columns
        geometry.padding = pad
        geometry.cellWidth = cell
        geometry.rowHeight = rowHeight
        geometry.rowGap = gap
        val height = if (rows == 0) 0 else rows * rowHeight + (rows - 1) * gap
        val keys = measurables.mapIndexed { i, m -> m.layoutId ?: i }
        val targets = placeables.indices.map { i ->
            IntOffset(pad + ((i % columns) * cell).roundToInt(), (i / columns) * (rowHeight + gap))
        }
        layout(width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            with(reflow) { placeAll(placeables, keys, targets) }
        }
    }
}

/** Children one below the other, as wide as the column; those that change places slide. */
@Composable
internal fun ReflowColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val reflow = remember { Reflow(scope) }
    Layout(content, modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val placeables = measurables.map {
            it.measure(Constraints(minWidth = 0, maxWidth = width, minHeight = 0, maxHeight = Constraints.Infinity))
        }
        val keys = measurables.mapIndexed { i, m -> m.layoutId ?: i }
        var y = 0
        val targets = placeables.map { p -> IntOffset(0, y).also { y += p.height } }
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else y.coerceAtLeast(constraints.minHeight)
        layout(width, height) {
            with(reflow) { placeAll(placeables, keys, targets) }
        }
    }
}

/** Children centred on the given x (px) and on the height; those that change places slide. */
@Composable
internal fun ReflowAt(centers: List<Float>, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val reflow = remember { Reflow(scope) }
    Layout(content, modifier) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val keys = measurables.mapIndexed { i, m -> m.layoutId ?: i }
        val height = constraints.maxHeight
        val targets = placeables.mapIndexed { i, p ->
            IntOffset((centers.getOrElse(i) { 0f } - p.width / 2f).roundToInt(), (height - p.height) / 2)
        }
        layout(constraints.maxWidth, height) {
            with(reflow) { placeAll(placeables, keys, targets) }
        }
    }
}
