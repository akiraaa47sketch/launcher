package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** What a rolling text shows, and what it showed before (while it rolls). */
@Stable
private class Roll {
    var current: TextLayoutResult? = null
    var from: TextLayoutResult? = null
    var progress by mutableFloatStateOf(1f)
}

/**
 * A text whose changed characters roll: the old ones go up and fade away while
 * the new ones come from below ([down]: the other way round, for a number that
 * went down). The whole text is drawn and clipped around each character, so a
 * gradient across the text looks the same as before. Only drawing changes while
 * it rolls (nothing is measured again).
 */
@Composable
fun RollingText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    down: Boolean = false,
    /** The text is centered where it is placed (an old text of another length stays centered). */
    centered: Boolean = false,
) {
    val roll = remember { Roll() }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(text) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        animate(0f, 1f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 230f, visibilityThreshold = 0.002f)) { v, _ ->
            roll.progress = v
        }
        roll.from = null
        roll.progress = 1f
    }
    val goesDown by rememberUpdatedState(down)
    BasicText(
        text = text,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            val before = roll.current
            roll.current = result
            if (before != null && before.layoutInput.text.text != result.layoutInput.text.text) {
                roll.from = before
                roll.progress = 0f
            }
        },
        modifier = modifier.drawWithContent {
            val old = roll.from
            val new = roll.current
            val p = roll.progress
            if (old == null || new == null || p >= 1f) {
                drawContent()
            } else {
                drawRoll(old, new, p, if (goesDown) -1f else 1f, centered)
            }
        },
    )
}

/** [RollingText] placed like [TextAt]: its first baseline [baseline] below the top of the parent. */
@Composable
internal fun BoxScope.RollingTextAt(
    text: String,
    style: TextStyle,
    start: Dp,
    baseline: Dp,
    end: Dp = 0.dp,
    align: Alignment = Alignment.TopStart,
    down: Boolean = false,
) {
    RollingText(
        text = text,
        style = style,
        down = down,
        centered = align == Alignment.TopCenter || align == Alignment.Center,
        modifier = Modifier
            .align(align)
            .paddingFromBaseline(top = baseline)
            .padding(start = start, end = end),
    )
}

private fun DrawScope.drawRoll(old: TextLayoutResult, new: TextLayoutResult, p: Float, dir: Float, centered: Boolean) {
    val a = old.layoutInput.text.text
    val b = new.layoutInput.text.text
    val h = size.height
    val travel = h * 0.7f
    val outY = -dir * travel * p
    val inY = dir * travel * (1f - p)
    val outAlpha = (1f - p * 1.6f).coerceIn(0f, 1f)
    val inAlpha = (p * 1.5f).coerceIn(0f, 1f)
    if (a.length != b.length || b.isEmpty()) {
        // another length: the whole text rolls
        val dx = if (centered) (new.size.width - old.size.width) / 2f else 0f
        clipRect(-h, 0f, size.width + h, h) {
            drawText(old, alpha = outAlpha, topLeft = Offset(dx, outY))
            drawText(new, alpha = inAlpha, topLeft = Offset(0f, inY))
        }
        resetAlpha(new)
        return
    }
    for (i in b.indices) {
        val box = new.getBoundingBox(i)
        val left = if (i == 0) -h else box.left
        val right = if (i == b.lastIndex) size.width + h else box.right
        if (a[i] == b[i]) {
            clipRect(left, -h, right, 2f * h) { drawText(new, alpha = 1f) }
        } else {
            clipRect(left, 0f, right, h) {
                drawText(old, alpha = outAlpha, topLeft = Offset(0f, outY))
                drawText(new, alpha = inAlpha, topLeft = Offset(0f, inY))
            }
        }
    }
    resetAlpha(new)
}

/**
 * The paint of a text keeps the last alpha it was drawn with, and the text draws
 * itself with that paint again once it stops rolling: put it back to opaque.
 */
private fun DrawScope.resetAlpha(layout: TextLayoutResult) {
    clipRect(0f, 0f, 0f, 0f) { drawText(layout, alpha = 1f) }
}

/** Remembers whether [value] went down the last time it changed. */
@Composable
internal fun rememberFalling(value: Int?): Boolean {
    val last = remember { arrayOf(value) }
    val falling = remember { booleanArrayOf(false) }
    if (value != last[0]) {
        val before = last[0]
        if (before != null && value != null) falling[0] = value < before
        last[0] = value
    }
    return falling[0]
}
