package io.github.akiraaa47sketch.launcher.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import io.github.akiraaa47sketch.launcher.data.WeatherKind
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import kotlin.math.min

private const val W = 71f
private const val H = 54f

/** Glossy, lavender weather illustrations (moon + cloud like the reference). */
@Composable
fun WeatherArt(kind: WeatherKind, isDay: Boolean, modifier: Modifier = Modifier) {
    val t = LocalTheme.current
    Canvas(modifier) {
        val u = min(size.width / W, size.height / H)
        translate((size.width - W * u) / 2f, (size.height - H * u) / 2f) {
            when (kind) {
                WeatherKind.Clear -> if (isDay) sun(Offset(35.5f, 27f), 16f, u) else moon(t, Offset(33f, 28f), 19f, u)
                WeatherKind.PartlyCloudy -> {
                    if (isDay) sun(Offset(40f, 19f), 13f, u) else moon(t, Offset(36f, 21f), 17f, u)
                    cloud(t, u, dx = 0f, dy = 0f, scale = 1f, back = false)
                }
                WeatherKind.Cloudy -> {
                    cloud(t, u, dx = 10f, dy = -9f, scale = 0.78f, back = true)
                    cloud(t, u, dx = 0f, dy = 0f, scale = 1f, back = false)
                }
                WeatherKind.Fog -> {
                    cloud(t, u, dx = 2f, dy = -7f, scale = 0.9f, back = false)
                    val c = t(Color(0xFFCDB9F7))
                    drawLine(c, Offset(12f * u, 49f * u), Offset(52f * u, 49f * u), 3f * u, StrokeCap.Round)
                    drawLine(c.copy(alpha = 0.7f), Offset(20f * u, 53f * u), Offset(62f * u, 53f * u), 3f * u, StrokeCap.Round)
                }
                WeatherKind.Drizzle, WeatherKind.Rain -> {
                    cloud(t, u, dx = 2f, dy = -9f, scale = 0.9f, back = false)
                    val count = if (kind == WeatherKind.Rain) 3 else 2
                    for (i in 0 until count) {
                        val x = 24f + i * 11f
                        drop(t, Offset(x * u, 46f * u), u)
                    }
                }
                WeatherKind.Storm -> {
                    cloud(t, u, dx = 2f, dy = -9f, scale = 0.9f, back = false)
                    bolt(u)
                }
                WeatherKind.Snow -> {
                    cloud(t, u, dx = 2f, dy = -9f, scale = 0.9f, back = false)
                    for ((x, y) in listOf(24f to 47f, 35f to 51f, 46f to 47f)) {
                        drawCircle(Color.White.copy(alpha = 0.92f), 2.4f * u, Offset(x * u, y * u))
                    }
                }
            }
        }
    }
}

private fun circle(cx: Float, cy: Float, r: Float) = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }

private fun union(parts: List<Path>): Path = parts.drop(1).fold(parts.first()) { acc, p ->
    Path().apply { op(acc, p, PathOperation.Union) }
}

/**
 * A wide cloud made of translucent, overlapping puffs (darker ones behind,
 * lighter ones in front), like the glassy cloud of the reference.
 */
private fun DrawScope.cloud(t: ThemeColors, u: Float, dx: Float, dy: Float, scale: Float, back: Boolean) {
    fun x(v: Float) = (dx + 35.5f + (v - 35.5f) * scale) * u
    fun y(v: Float) = (dy + 54f + (v - 54f) * scale) * u
    fun r(v: Float) = v * scale * u
    val dim = if (back) 0.78f else 1f
    fun shade(c: Long) = t(Color(c)).let { Color(it.red * dim, it.green * dim, it.blue * dim, it.alpha) }

    val backPuffs = listOf(Triple(27.5f, 38f, 12.5f), Triple(44f, 37f, 12.5f))
    val frontPuffs = listOf(Triple(13.5f, 45f, 9f), Triple(58f, 44.5f, 9.5f), Triple(34f, 46f, 9f))
    val outline = union(
        (backPuffs + frontPuffs).map { (cx, cy, rr) -> circle(x(cx), y(cy), r(rr)) } +
            Path().apply { addRoundRect(RoundRect(Rect(x(4.5f), y(44f), x(67.5f), y(54f)), CornerRadius(r(5f)))) },
    )
    // soft shadow under the cloud
    translate(0f, 2f * u) { drawPath(outline, t(Color(0x33100420))) }

    // the body: one smooth silhouette, a little see-through (the moon shows behind it)
    drawPath(
        outline,
        Brush.verticalGradient(
            0f to shade(0xFFA58DDF), 0.55f to shade(0xFF7D63C4), 1f to shade(0xFF4E3796),
            startY = y(22f), endY = y(54f),
        ),
        alpha = 0.9f,
    )
    // soft lobes inside, lighter on top, for the fluffy, layered look
    clipPath(outline) {
        for ((cx, cy, rr) in backPuffs + frontPuffs) {
            val c = Offset(x(cx), y(cy))
            drawCircle(
                Brush.radialGradient(
                    0f to t(Color(0xFFE6DCFF)).copy(alpha = 0.50f * dim),
                    0.5f to t(Color(0xFFC9B8F4)).copy(alpha = 0.20f * dim),
                    1f to Color.Transparent,
                    center = Offset(c.x - r(rr) * 0.25f, c.y - r(rr) * 0.45f), radius = r(rr) * 1.1f,
                ),
                radius = r(rr) * 1.4f, center = c,
            )
        }
        drawRect(
            Brush.verticalGradient(0.62f to Color.Transparent, 1f to t(Color(0x55301A70)), startY = y(22f), endY = y(54f)),
        )
    }
    drawPath(outline, t(Color(0xFFE9DEFF)).copy(alpha = 0.18f), style = Stroke(0.7f * u))
}

private fun DrawScope.moon(t: ThemeColors, center: Offset, r: Float, u: Float) {
    val c = Offset(center.x * u, center.y * u)
    val radius = r * u
    drawCircle(
        Brush.radialGradient(listOf(t(Color(0x447C3AED)), Color.Transparent), center = c, radius = radius * 1.7f),
        radius = radius * 1.7f, center = c,
    )
    val crescent = Path().apply {
        op(
            circle(c.x, c.y, radius),
            circle(c.x + radius * 0.5f, c.y - radius * 0.38f, radius * 0.84f),
            PathOperation.Difference,
        )
    }
    drawPath(
        crescent,
        Brush.linearGradient(
            listOf(t(Color(0xFFBBA4F2)), t(Color(0xFF8B68DC)), t(Color(0xFF5E3DBE))),
            start = Offset(c.x - radius, c.y - radius * 0.2f), end = Offset(c.x + radius * 0.5f, c.y + radius),
        ),
    )
    drawPath(crescent, Color.White.copy(alpha = 0.22f), style = Stroke(0.7f * u))
}

private fun DrawScope.sun(center: Offset, r: Float, u: Float) {
    val c = Offset(center.x * u, center.y * u)
    val radius = r * u
    drawCircle(
        Brush.radialGradient(listOf(Color(0x66FFB347), Color.Transparent), center = c, radius = radius * 1.9f),
        radius = radius * 1.9f, center = c,
    )
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFF4CC), Color(0xFFFFC965), Color(0xFFFF9A3D)),
            center = Offset(c.x - radius * 0.35f, c.y - radius * 0.35f), radius = radius * 1.5f,
        ),
        radius = radius, center = c,
    )
}

private fun DrawScope.drop(t: ThemeColors, top: Offset, u: Float) {
    drawLine(
        Brush.verticalGradient(listOf(t(Color(0xFFE6DAFF)), t(Color(0xFF9F7CF0))), startY = top.y, endY = top.y + 7f * u),
        Offset(top.x + 1.6f * u, top.y), Offset(top.x - 0.8f * u, top.y + 6.5f * u), 2.8f * u, StrokeCap.Round,
    )
}

private fun DrawScope.bolt(u: Float) {
    val p = Path().apply {
        moveTo(38f * u, 39f * u)
        lineTo(29f * u, 49f * u)
        lineTo(35f * u, 49f * u)
        lineTo(31f * u, 56f * u)
        lineTo(43f * u, 45f * u)
        lineTo(37f * u, 45f * u)
        lineTo(41f * u, 39f * u)
        close()
    }
    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFFF0A8), Color(0xFFFFB938)), startY = 39f * u, endY = 56f * u))
}
