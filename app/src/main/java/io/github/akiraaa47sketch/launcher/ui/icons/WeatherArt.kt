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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import io.github.akiraaa47sketch.launcher.data.WeatherKind
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import kotlin.math.min
import kotlin.math.sin

private const val W = 71f
private const val H = 54f

/**
 * Glossy, lavender weather illustrations (moon + cloud like the reference). With a
 * [time] (seconds) they live: the clouds drift, the rain and the snow fall, the sun
 * glows and turns its rays, the stars twinkle, the lightning flashes.
 */
@Composable
fun WeatherArt(kind: WeatherKind, isDay: Boolean, modifier: Modifier = Modifier, time: () -> Float = { 0f }) {
    val t = LocalTheme.current
    Canvas(modifier) {
        val s = time()
        val u = min(size.width / W, size.height / H)
        // the clouds drift a little, the one behind the other way
        val drift = sin(s * 0.55f) * 1.6f
        translate((size.width - W * u) / 2f, (size.height - H * u) / 2f) {
            when (kind) {
                WeatherKind.Clear -> if (isDay) sun(Offset(35.5f, 27f), 16f, u, s) else {
                    stars(t, u, s)
                    moon(t, Offset(33f, 28f), 19f, u, s)
                }
                WeatherKind.PartlyCloudy -> {
                    if (isDay) sun(Offset(40f, 19f), 13f, u, s) else moon(t, Offset(36f, 21f), 17f, u, s)
                    translate(drift * u, 0f) { cloud(t, u, dx = 0f, dy = 0f, scale = 1f, back = false) }
                }
                WeatherKind.Cloudy -> {
                    translate(-drift * u, 0f) { cloud(t, u, dx = 10f, dy = -9f, scale = 0.78f, back = true) }
                    translate(drift * u, 0f) { cloud(t, u, dx = 0f, dy = 0f, scale = 1f, back = false) }
                }
                WeatherKind.Fog -> {
                    cloud(t, u, dx = 2f, dy = -7f, scale = 0.9f, back = false)
                    val c = t(Color(0xFFCDB9F7))
                    val slide = sin(s * 0.8f) * 3f
                    drawLine(c, Offset((12f + slide) * u, 49f * u), Offset((52f + slide) * u, 49f * u), 3f * u, StrokeCap.Round)
                    drawLine(c.copy(alpha = 0.7f), Offset((20f - slide) * u, 53f * u), Offset((62f - slide) * u, 53f * u), 3f * u, StrokeCap.Round)
                }
                WeatherKind.Drizzle, WeatherKind.Rain -> {
                    val count = if (kind == WeatherKind.Rain) 3 else 2
                    val speed = if (kind == WeatherKind.Rain) 1.6f else 1.05f
                    for (i in 0 until count) {
                        val x = 24f + i * 11f
                        // each drop falls from the cloud and fades, one after the other
                        val p = if (s == 0f) 0.22f else (s * speed + i * 0.37f) % 1f
                        val fall = p * 9f
                        drop(t, Offset((x - p * 1.5f) * u, (44f + fall) * u), u, alpha = 1f - p * p)
                    }
                    translate(drift * 0.6f * u, 0f) { cloud(t, u, dx = 2f, dy = -9f, scale = 0.9f, back = false) }
                }
                WeatherKind.Storm -> {
                    // a flash, twice, every few seconds
                    val f = (s % 3.4f)
                    val flash = if (s == 0f) 1f else if (f < 0.08f || f in 0.18f..0.3f) 1f else 0.25f
                    translate(drift * 0.6f * u, 0f) { cloud(t, u, dx = 2f, dy = -9f, scale = 0.9f, back = false) }
                    bolt(u, flash)
                }
                WeatherKind.Snow -> {
                    for ((i, xy) in listOf(24f to 47f, 35f to 51f, 46f to 47f).withIndex()) {
                        val p = if (s == 0f) 0f else (s * 0.35f + i * 0.33f) % 1f
                        val x = xy.first + sin(s * 1.6f + i * 2f) * 1.8f
                        val y = 44f + p * 11f
                        val a = if (s == 0f) 0.92f else 0.92f * (1f - p * p)
                        drawCircle(Color.White.copy(alpha = a), 2.4f * u, Offset(x * u, (if (s == 0f) xy.second else y) * u))
                    }
                    translate(drift * 0.6f * u, 0f) { cloud(t, u, dx = 2f, dy = -9f, scale = 0.9f, back = false) }
                }
            }
        }
    }
}

private val outlines = object : LinkedHashMap<List<Float>, Path>(8, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<List<Float>, Path>?) = size > 16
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
    // the silhouette is the same from one frame to the next: it is made once
    val outline = synchronized(outlines) {
        outlines.getOrPut(listOf(u, dx, dy, scale)) {
            union(
                (backPuffs + frontPuffs).map { (cx, cy, rr) -> circle(x(cx), y(cy), r(rr)) } +
                    Path().apply { addRoundRect(RoundRect(Rect(x(4.5f), y(44f), x(67.5f), y(54f)), CornerRadius(r(5f)))) },
            )
        }
    }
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

private fun DrawScope.moon(t: ThemeColors, center: Offset, r: Float, u: Float, s: Float = 0f) {
    val c = Offset(center.x * u, center.y * u)
    val radius = r * u
    val glow = radius * (1.7f + 0.12f * sin(s * 0.9f))
    drawCircle(
        Brush.radialGradient(listOf(t(Color(0x447C3AED)), Color.Transparent), center = c, radius = glow),
        radius = glow, center = c,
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

/** A few stars around the moon, twinkling. */
private fun DrawScope.stars(t: ThemeColors, u: Float, s: Float) {
    val color = t(Color(0xFFEDE4FF))
    for ((i, star) in listOf(Triple(10f, 14f, 1.3f), Triple(58f, 9f, 1.1f), Triple(62f, 38f, 0.9f), Triple(14f, 42f, 0.8f)).withIndex()) {
        val (x, y, size) = star
        val a = 0.55f + 0.45f * sin(s * 1.7f + i * 1.9f)
        drawCircle(color.copy(alpha = a * 0.9f), size * u, Offset(x * u, y * u))
    }
}

private fun DrawScope.sun(center: Offset, r: Float, u: Float, s: Float = 0f) {
    val c = Offset(center.x * u, center.y * u)
    val radius = r * u
    val glow = radius * (1.9f + 0.14f * sin(s * 1.3f))
    drawCircle(
        Brush.radialGradient(listOf(Color(0x66FFB347), Color.Transparent), center = c, radius = glow),
        radius = glow, center = c,
    )
    // soft rays, turning slowly
    rotate(s * 14f, c) {
        for (i in 0 until 8) {
            rotate(i * 45f, c) {
                drawLine(
                    Color(0x8CFFC965),
                    Offset(c.x, c.y - radius * 1.28f), Offset(c.x, c.y - radius * 1.52f),
                    radius * 0.13f, StrokeCap.Round,
                )
            }
        }
    }
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFF4CC), Color(0xFFFFC965), Color(0xFFFF9A3D)),
            center = Offset(c.x - radius * 0.35f, c.y - radius * 0.35f), radius = radius * 1.5f,
        ),
        radius = radius, center = c,
    )
}

private fun DrawScope.drop(t: ThemeColors, top: Offset, u: Float, alpha: Float = 1f) {
    drawLine(
        Brush.verticalGradient(listOf(t(Color(0xFFE6DAFF)), t(Color(0xFF9F7CF0))), startY = top.y, endY = top.y + 7f * u),
        Offset(top.x + 1.6f * u, top.y), Offset(top.x - 0.8f * u, top.y + 6.5f * u), 2.8f * u, StrokeCap.Round,
        alpha = alpha.coerceIn(0f, 1f),
    )
}

private fun DrawScope.bolt(u: Float, flash: Float = 1f) {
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
    if (flash > 0.5f) {
        drawCircle(
            Brush.radialGradient(listOf(Color(0x55FFE58A), Color.Transparent), center = Offset(36f * u, 47f * u), radius = 16f * u),
            radius = 16f * u, center = Offset(36f * u, 47f * u), alpha = flash,
        )
    }
    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFFF0A8), Color(0xFFFFB938)), startY = 39f * u, endY = 56f * u), alpha = 0.4f + 0.6f * flash)
}
