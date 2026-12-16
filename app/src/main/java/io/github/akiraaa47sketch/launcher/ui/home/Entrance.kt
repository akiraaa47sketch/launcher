package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/**
 * The home screen coming in row after row (the "Cascata" screen effect): how far it
 * got, 0..1, read while drawing; 1 when no cascade is playing. Null: never.
 */
val LocalCascade = staticCompositionLocalOf<(() -> Float)?> { null }

/** How much later each row starts than the one above it (of the whole effect). */
private const val CASCADE_STEP = 0.11f

/** The rows after this one all come with the last. */
private const val CASCADE_ROWS = 6

/** The row [index] (from the top) comes up and fades in when its turn comes. */
fun Modifier.cascadeIn(progress: (() -> Float)?, index: Int): Modifier =
    if (progress == null) {
        this
    } else {
        graphicsLayer {
            val p = progress()
            if (p >= 1f) return@graphicsLayer
            val row = index.coerceIn(0, CASCADE_ROWS)
            val local = (p * (1f + CASCADE_STEP * CASCADE_ROWS) - CASCADE_STEP * row).coerceIn(0f, 1f)
            val e = FastOutSlowInEasing.transform(local)
            alpha = e
            translationY = (1f - e) * 46.dp.toPx()
            val s = 0.94f + 0.06f * e
            scaleX = s
            scaleY = s
        }
    }

/** A circle opening from the middle of the screen: [fraction] 0 (a dot) .. 1 (all the screen). */
data class RevealShape(val fraction: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = hypot(size.width, size.height) / 2f * fraction
        val center = Offset(size.width / 2f, size.height / 2f)
        return Outline.Generic(Path().apply { addOval(Rect(center, radius)) })
    }
}
