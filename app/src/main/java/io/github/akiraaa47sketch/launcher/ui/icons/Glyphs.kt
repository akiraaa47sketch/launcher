package io.github.akiraaa47sketch.launcher.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

/** A small drawn icon. */
@Composable
fun Glyph(modifier: Modifier, draw: DrawScope.() -> Unit) = Canvas(modifier, onDraw = draw)

/** Draws in a 24 x 24 grid centered in the canvas; `u` is one grid unit in px. */
inline fun DrawScope.grid24(block: DrawScope.(u: Float) -> Unit) {
    val u = size.minDimension / 24f
    translate((size.width - 24f * u) / 2f, (size.height - 24f * u) / 2f) { block(u) }
}

private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

private val googleG: List<Pair<Color, Path>> by lazy {
    listOf(
        Color(0xFFEA4335) to "M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 " +
            "14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z",
        Color(0xFF4285F4) to "M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 " +
            "5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z",
        Color(0xFFFBBC05) to "M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 " +
            "16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z",
        Color(0xFF34A853) to "M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 " +
            "2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z",
    ).map { (color, d) -> color to parse(d) }
}

private val pinPath: Path by lazy {
    parse(
        "M12,2C8.13,2 5,5.13 5,9c0,5.25 7,13 7,13s7,-7.75 7,-13c0,-3.87 -3.13,-7 -7,-7z" +
            "M12,11.5c-1.38,0 -2.5,-1.12 -2.5,-2.5s1.12,-2.5 2.5,-2.5 2.5,1.12 2.5,2.5 -1.12,2.5 -2.5,2.5z",
    ).apply { fillType = PathFillType.EvenOdd }
}

object Glyphs {

    private val GoogleBlue = Color(0xFF4285F4)
    private val GoogleRed = Color(0xFFEA4335)
    private val GoogleYellow = Color(0xFFFBBC04)
    private val GoogleGreen = Color(0xFF34A853)

    fun DrawScope.googleG() {
        val s = size.minDimension / 48f
        translate((size.width - 48f * s) / 2f, (size.height - 48f * s) / 2f) {
            scale(s, s, pivot = Offset.Zero) {
                googleG.forEach { (color, path) -> drawPath(path, color) }
            }
        }
    }

    /** Google's four colour microphone. */
    fun DrawScope.googleMic() {
        val w = size.width
        val h = size.height
        val sw = w * 0.15f
        val capsuleW = w * 0.42f
        val capsuleH = h * 0.56f
        drawRoundRect(
            GoogleBlue, topLeft = Offset((w - capsuleW) / 2f, 0f), size = Size(capsuleW, capsuleH),
            cornerRadius = CornerRadius(capsuleW / 2f),
        )
        val arcTop = h * 0.28f
        val arcSize = Size(w - sw, h * 0.52f)
        val arcLeft = Offset(sw / 2f, arcTop)
        drawArc(GoogleRed, 90f, 90f, false, arcLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
        drawArc(GoogleYellow, 0f, 90f, false, arcLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
        drawLine(
            GoogleGreen, Offset(w / 2f, arcTop + arcSize.height + sw * 0.2f), Offset(w / 2f, h - sw / 2f),
            sw, StrokeCap.Round,
        )
    }

    /** Google Lens style camera. */
    fun DrawScope.googleLens() = grid24 { u ->
        val sw = 2.3f * u
        val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val l = 3f * u
        val t = 4.6f * u
        val r = 21f * u
        val b = 21f * u
        val c = 4.6f * u
        // top: blue, with the little camera bump
        val top = Path().apply {
            moveTo(l, t + c + 1.5f * u)
            lineTo(l, t + c)
            quadraticTo(l, t, l + c, t)
            lineTo(8.2f * u, t)
            lineTo(9.4f * u, 2.4f * u)
            lineTo(14.6f * u, 2.4f * u)
            lineTo(15.8f * u, t)
        }
        drawPath(top, GoogleBlue, style = stroke)
        // right: yellow
        val right = Path().apply {
            moveTo(15.8f * u + 0.01f, t)
            lineTo(r - c, t)
            quadraticTo(r, t, r, t + c)
            lineTo(r, 13.2f * u)
        }
        drawPath(right, GoogleYellow, style = stroke)
        // left and bottom: red
        val left = Path().apply {
            moveTo(l, t + c + 1.5f * u)
            lineTo(l, b - c)
            quadraticTo(l, b, l + c, b)
            lineTo(11.4f * u, b)
        }
        drawPath(left, GoogleRed, style = stroke)
        drawCircle(GoogleBlue, radius = 3.3f * u, center = Offset(12f * u, 12.8f * u))
        drawCircle(GoogleGreen, radius = 2.1f * u, center = Offset(18.6f * u, 18.6f * u))
    }

    fun DrawScope.pin(color: Color) {
        val s = size.minDimension / 24f
        translate((size.width - 24f * s) / 2f, (size.height - 24f * s) / 2f) {
            scale(s * 1.18f, s * 1.18f, pivot = Offset(12f, 12f)) { drawPath(pinPath, color) }
        }
    }

    fun DrawScope.calendar(color: Color) = grid24 { u ->
        val sw = 1.8f * u
        drawRoundRect(
            color, topLeft = Offset(3.4f * u, 4.8f * u), size = Size(17.2f * u, 16.4f * u),
            cornerRadius = CornerRadius(2.8f * u), style = Stroke(sw),
        )
        drawLine(color, Offset(3.4f * u, 9.6f * u), Offset(20.6f * u, 9.6f * u), sw)
        drawLine(color, Offset(8f * u, 2.6f * u), Offset(8f * u, 6.4f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(16f * u, 2.6f * u), Offset(16f * u, 6.4f * u), sw, StrokeCap.Round)
        drawArc(
            color, 180f, 260f, false, Offset(12.6f * u, 13.2f * u), Size(4.8f * u, 4.8f * u),
            style = Stroke(1.5f * u, cap = StrokeCap.Round),
        )
        val head = Path().apply {
            moveTo(11.6f * u, 14.2f * u)
            lineTo(14.4f * u, 14.6f * u)
            lineTo(12.4f * u, 16.8f * u)
            close()
        }
        drawPath(head, color)
    }

    fun DrawScope.arrowUp(color: Color) = grid24 { u ->
        val sw = 2f * u
        drawLine(color, Offset(12f * u, 21f * u), Offset(12f * u, 4f * u), sw, StrokeCap.Round)
        val head = Path().apply {
            moveTo(5.5f * u, 10.5f * u); lineTo(12f * u, 4f * u); lineTo(18.5f * u, 10.5f * u)
        }
        drawPath(head, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun DrawScope.arrowDown(color: Color) = grid24 { u ->
        val sw = 2f * u
        drawLine(color, Offset(12f * u, 3f * u), Offset(12f * u, 20f * u), sw, StrokeCap.Round)
        val head = Path().apply {
            moveTo(5.5f * u, 13.5f * u); lineTo(12f * u, 20f * u); lineTo(18.5f * u, 13.5f * u)
        }
        drawPath(head, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    /** Phone outline with a battery cap, as in the battery widget. */
    fun DrawScope.phone(color: Color, charging: Boolean) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        drawRoundRect(
            color, topLeft = Offset(sw / 2f, sw / 2f), size = Size(w - sw, h - sw),
            cornerRadius = CornerRadius(w * 0.2f), style = Stroke(sw),
        )
        // notch at the top and chin at the bottom, inside the frame
        val nubW = w * 0.36f
        val nubH = h * 0.065f
        drawRoundRect(
            color, topLeft = Offset((w - nubW) / 2f, sw * 0.5f), size = Size(nubW, nubH + sw * 0.5f),
            cornerRadius = CornerRadius(nubH * 0.6f),
        )
        drawRoundRect(
            color, topLeft = Offset((w - nubW) / 2f, h - sw - nubH), size = Size(nubW, nubH + sw * 0.5f),
            cornerRadius = CornerRadius(nubH * 0.6f),
        )
        if (charging) {
            val bolt = Path().apply {
                moveTo(w * 0.56f, h * 0.24f)
                lineTo(w * 0.30f, h * 0.55f)
                lineTo(w * 0.49f, h * 0.55f)
                lineTo(w * 0.42f, h * 0.78f)
                lineTo(w * 0.70f, h * 0.45f)
                lineTo(w * 0.51f, h * 0.45f)
                close()
            }
            drawPath(bolt, color)
        }
    }

    private fun DrawScope.roundedFill(path: Path, color: Color, u: Float) {
        drawPath(path, color)
        drawPath(path, color, style = Stroke(1.6f * u, join = StrokeJoin.Round))
    }

    fun DrawScope.shuffle(color: Color) = grid24 { u ->
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val a = Path().apply {
            moveTo(3f * u, 7f * u)
            lineTo(6.5f * u, 7f * u)
            cubicTo(11f * u, 7f * u, 12.5f * u, 17f * u, 17.5f * u, 17f * u)
            lineTo(20.5f * u, 17f * u)
        }
        val b = Path().apply {
            moveTo(3f * u, 17f * u)
            lineTo(6.5f * u, 17f * u)
            cubicTo(11f * u, 17f * u, 12.5f * u, 7f * u, 17.5f * u, 7f * u)
            lineTo(20.5f * u, 7f * u)
        }
        drawPath(a, color, style = stroke)
        drawPath(b, color, style = stroke)
        val h1 = Path().apply { moveTo(17.5f * u, 4f * u); lineTo(20.6f * u, 7f * u); lineTo(17.5f * u, 10f * u) }
        val h2 = Path().apply { moveTo(17.5f * u, 14f * u); lineTo(20.6f * u, 17f * u); lineTo(17.5f * u, 20f * u) }
        drawPath(h1, color, style = stroke)
        drawPath(h2, color, style = stroke)
    }

    fun DrawScope.skipPrevious(color: Color) = grid24 { u ->
        drawRoundRect(color, Offset(4.5f * u, 4.5f * u), Size(2.6f * u, 15f * u), CornerRadius(1.3f * u))
        val tri = Path().apply {
            moveTo(19.5f * u, 5.2f * u); lineTo(19.5f * u, 18.8f * u); lineTo(9.4f * u, 12f * u); close()
        }
        roundedFill(tri, color, u)
    }

    fun DrawScope.skipNext(color: Color) = grid24 { u ->
        drawRoundRect(color, Offset(16.9f * u, 4.5f * u), Size(2.6f * u, 15f * u), CornerRadius(1.3f * u))
        val tri = Path().apply {
            moveTo(4.5f * u, 5.2f * u); lineTo(4.5f * u, 18.8f * u); lineTo(14.6f * u, 12f * u); close()
        }
        roundedFill(tri, color, u)
    }

    fun DrawScope.play(color: Color) = grid24 { u ->
        val tri = Path().apply {
            moveTo(7.5f * u, 4.8f * u); lineTo(7.5f * u, 19.2f * u); lineTo(19f * u, 12f * u); close()
        }
        roundedFill(tri, color, u)
    }

    fun DrawScope.pause(color: Color) = grid24 { u ->
        drawRoundRect(color, Offset(6f * u, 4.5f * u), Size(4f * u, 15f * u), CornerRadius(1.6f * u))
        drawRoundRect(color, Offset(14f * u, 4.5f * u), Size(4f * u, 15f * u), CornerRadius(1.6f * u))
    }

    /**
     * [play] at 0 turning into [pause] at 1: the triangle splits down the middle,
     * its back becoming the left bar and its tip the right one.
     */
    fun DrawScope.playPause(color: Color, p: Float) = grid24 { u ->
        fun x(play: Float, pause: Float) = (play + (pause - play) * p) * u
        val path = Path().apply {
            moveTo(x(7.5f, 7.6f), x(4.8f, 6.1f))
            lineTo(x(13.25f, 8.4f), x(8.4f, 6.1f))
            lineTo(x(13.25f, 8.4f), x(15.6f, 17.9f))
            lineTo(x(7.5f, 7.6f), x(19.2f, 17.9f))
            close()
            moveTo(x(13.25f, 15.6f), x(8.4f, 6.1f))
            lineTo(x(19f, 16.4f), x(12f, 6.1f))
            lineTo(x(19f, 16.4f), x(12f, 17.9f))
            lineTo(x(13.25f, 15.6f), x(15.6f, 17.9f))
            close()
        }
        // the outline rounds the corners: as the triangle's at 0, as the bars' at 1
        drawPath(path, color)
        drawPath(path, color, style = Stroke((1.6f + 1.6f * p).coerceAtLeast(1f) * u, join = StrokeJoin.Round))
    }

    /** "Play on" (speaker / cast) icon: rings over a triangle. */
    fun DrawScope.output(color: Color) = grid24 { u ->
        val stroke = Stroke(1.8f * u, cap = StrokeCap.Round)
        drawArc(color, 140f, 260f, false, Offset(3f * u, 1.8f * u), Size(18f * u, 18f * u), style = stroke)
        drawArc(color, 140f, 260f, false, Offset(7f * u, 5.8f * u), Size(10f * u, 10f * u), style = stroke)
        drawCircle(color, 1.9f * u, Offset(12f * u, 10.8f * u))
        val tri = Path().apply {
            moveTo(12f * u, 15f * u); lineTo(17.2f * u, 22f * u); lineTo(6.8f * u, 22f * u); close()
        }
        roundedFill(tri, color, u)
    }

    fun DrawScope.dots(color: Color) {
        val step = size.minDimension / 3f
        val r = step * 0.27f
        for (row in 0..2) for (col in 0..2) {
            drawCircle(color, r, Offset(step * (col + 0.5f), step * (row + 0.5f)))
        }
    }

    fun DrawScope.search(color: Color) = grid24 { u ->
        val sw = 2.2f * u
        drawCircle(color, 6.6f * u, Offset(10.4f * u, 10.4f * u), style = Stroke(sw))
        drawLine(color, Offset(15.4f * u, 15.4f * u), Offset(20.5f * u, 20.5f * u), sw, StrokeCap.Round)
    }

    fun DrawScope.plus(color: Color) = grid24 { u ->
        val sw = 2.2f * u
        drawLine(color, Offset(12f * u, 5f * u), Offset(12f * u, 19f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), sw, StrokeCap.Round)
    }

    fun DrawScope.close(color: Color) = grid24 { u ->
        val sw = 2.2f * u
        drawLine(color, Offset(6f * u, 6f * u), Offset(18f * u, 18f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(18f * u, 6f * u), Offset(6f * u, 18f * u), sw, StrokeCap.Round)
    }

    fun DrawScope.note(color: Color) = grid24 { u ->
        drawCircle(color, 3.4f * u, Offset(8f * u, 17.5f * u))
        drawCircle(color, 3.4f * u, Offset(17.5f * u, 15.5f * u))
        val sw = 2f * u
        drawLine(color, Offset(10.4f * u, 17.5f * u), Offset(10.4f * u, 5.5f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(19.9f * u, 15.5f * u), Offset(19.9f * u, 3.5f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(10.4f * u, 5.5f * u), Offset(19.9f * u, 3.5f * u), sw * 1.4f, StrokeCap.Round)
    }

    fun DrawScope.image(color: Color) = grid24 { u ->
        val sw = 1.8f * u
        drawRoundRect(color, Offset(3f * u, 4f * u), Size(18f * u, 16f * u), CornerRadius(3f * u), style = Stroke(sw))
        drawCircle(color, 1.8f * u, Offset(9f * u, 9.5f * u))
        val m = Path().apply {
            moveTo(4f * u, 18.5f * u); lineTo(10f * u, 12.5f * u); lineTo(13.5f * u, 16f * u)
            lineTo(16f * u, 13.5f * u); lineTo(20f * u, 17.5f * u)
        }
        drawPath(m, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun DrawScope.refresh(color: Color) = grid24 { u ->
        drawArc(
            color, -60f, 300f, false, Offset(4.5f * u, 4.5f * u), Size(15f * u, 15f * u),
            style = Stroke(2f * u, cap = StrokeCap.Round),
        )
        val head = Path().apply {
            moveTo(20.2f * u, 3.4f * u); lineTo(20.4f * u, 9f * u); lineTo(15f * u, 8.4f * u); close()
        }
        drawPath(head, color)
    }

    fun DrawScope.info(color: Color) = grid24 { u ->
        drawCircle(color, 9f * u, Offset(12f * u, 12f * u), style = Stroke(1.9f * u))
        drawLine(color, Offset(12f * u, 11f * u), Offset(12f * u, 16.5f * u), 2f * u, StrokeCap.Round)
        drawCircle(color, 1.25f * u, Offset(12f * u, 7.6f * u))
    }

    fun DrawScope.trash(color: Color) = grid24 { u ->
        val sw = 1.9f * u
        drawLine(color, Offset(4f * u, 6.5f * u), Offset(20f * u, 6.5f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(9.5f * u, 3.5f * u), Offset(14.5f * u, 3.5f * u), sw, StrokeCap.Round)
        val body = Path().apply {
            moveTo(6f * u, 6.5f * u); lineTo(7.2f * u, 20f * u); lineTo(16.8f * u, 20f * u); lineTo(18f * u, 6.5f * u)
        }
        drawPath(body, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun DrawScope.swap(color: Color) = grid24 { u ->
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(4f * u, 8f * u), Offset(19f * u, 8f * u), 1.9f * u, StrokeCap.Round)
        drawPath(Path().apply { moveTo(15.5f * u, 4.5f * u); lineTo(19f * u, 8f * u); lineTo(15.5f * u, 11.5f * u) }, color, style = stroke)
        drawLine(color, Offset(20f * u, 16f * u), Offset(5f * u, 16f * u), 1.9f * u, StrokeCap.Round)
        drawPath(Path().apply { moveTo(8.5f * u, 12.5f * u); lineTo(5f * u, 16f * u); lineTo(8.5f * u, 19.5f * u) }, color, style = stroke)
    }

    fun DrawScope.home(color: Color) = grid24 { u ->
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path().apply {
            moveTo(4f * u, 11f * u); lineTo(12f * u, 4f * u); lineTo(20f * u, 11f * u)
            moveTo(6f * u, 9.5f * u); lineTo(6f * u, 20f * u); lineTo(18f * u, 20f * u); lineTo(18f * u, 9.5f * u)
        }
        drawPath(p, color, style = stroke)
    }

    fun DrawScope.download(color: Color) = grid24 { u ->
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(12f * u, 3.5f * u), Offset(12f * u, 15f * u), 1.9f * u, StrokeCap.Round)
        drawPath(Path().apply { moveTo(7f * u, 10.5f * u); lineTo(12f * u, 15.5f * u); lineTo(17f * u, 10.5f * u) }, color, style = stroke)
        drawLine(color, Offset(5f * u, 20f * u), Offset(19f * u, 20f * u), 1.9f * u, StrokeCap.Round)
    }

    /** A bell; with a slash across when the ringer is off. */
    fun DrawScope.bell(color: Color, slashed: Boolean = false) = grid24 { u ->
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path().apply {
            moveTo(6f * u, 17f * u)
            lineTo(6f * u, 11f * u)
            cubicTo(6f * u, 7f * u, 8.5f * u, 4.5f * u, 12f * u, 4.5f * u)
            cubicTo(15.5f * u, 4.5f * u, 18f * u, 7f * u, 18f * u, 11f * u)
            lineTo(18f * u, 17f * u)
            moveTo(4.5f * u, 17f * u); lineTo(19.5f * u, 17f * u)
        }
        drawPath(p, color, style = stroke)
        drawLine(color, Offset(10f * u, 20.5f * u), Offset(14f * u, 20.5f * u), 1.9f * u, StrokeCap.Round)
        if (slashed) drawLine(color, Offset(4f * u, 3.5f * u), Offset(20f * u, 20.5f * u), 2f * u, StrokeCap.Round)
    }

    fun DrawScope.location(color: Color) = grid24 { u ->
        drawCircle(color, 7.5f * u, Offset(12f * u, 12f * u), style = Stroke(1.9f * u))
        drawCircle(color, 2.6f * u, Offset(12f * u, 12f * u))
        for ((a, b) in listOf(
            Offset(12f, 1.5f) to Offset(12f, 4.5f), Offset(12f, 19.5f) to Offset(12f, 22.5f),
            Offset(1.5f, 12f) to Offset(4.5f, 12f), Offset(19.5f, 12f) to Offset(22.5f, 12f),
        )) drawLine(color, a * u, b * u, 1.9f * u, StrokeCap.Round)
    }

    private fun stroke(u: Float) = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun DrawScope.pencil(color: Color) = grid24 { u ->
        val p = Path().apply {
            moveTo(4f * u, 20f * u); lineTo(4.6f * u, 15.6f * u); lineTo(15.4f * u, 4.8f * u)
            lineTo(19.2f * u, 8.6f * u); lineTo(8.4f * u, 19.4f * u); close()
            moveTo(13f * u, 7.2f * u); lineTo(16.8f * u, 11f * u)
        }
        drawPath(p, color, style = stroke(u))
    }

    fun DrawScope.widgets(color: Color) = grid24 { u ->
        val st = stroke(u)
        drawRoundRect(color, Offset(3.5f * u, 3.5f * u), Size(7.5f * u, 7.5f * u), CornerRadius(2f * u), style = st)
        drawRoundRect(color, Offset(3.5f * u, 13f * u), Size(7.5f * u, 7.5f * u), CornerRadius(2f * u), style = st)
        drawRoundRect(color, Offset(13f * u, 13f * u), Size(7.5f * u, 7.5f * u), CornerRadius(2f * u), style = st)
        drawLine(color, Offset(16.75f * u, 3.5f * u), Offset(16.75f * u, 11f * u), 1.9f * u, StrokeCap.Round)
        drawLine(color, Offset(13f * u, 7.25f * u), Offset(20.5f * u, 7.25f * u), 1.9f * u, StrokeCap.Round)
    }

    fun DrawScope.gear(color: Color) = grid24 { u ->
        val c = Offset(12f * u, 12f * u)
        drawCircle(color, 3f * u, c, style = stroke(u))
        drawCircle(color, 6.6f * u, c, style = stroke(u))
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val dir = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
            drawLine(color, c + dir * (6.6f * u), c + dir * (9.4f * u), 2.6f * u, StrokeCap.Round)
        }
    }

    fun DrawScope.palette(color: Color) = grid24 { u ->
        val p = Path().apply {
            moveTo(12f * u, 3.5f * u)
            cubicTo(6.8f * u, 3.5f * u, 3.5f * u, 7.4f * u, 3.5f * u, 12f * u)
            cubicTo(3.5f * u, 16.8f * u, 7.2f * u, 20.5f * u, 12f * u, 20.5f * u)
            cubicTo(13.4f * u, 20.5f * u, 13.8f * u, 19.4f * u, 13.2f * u, 18.3f * u)
            cubicTo(12.5f * u, 17f * u, 13.3f * u, 15.6f * u, 14.8f * u, 15.6f * u)
            lineTo(16.6f * u, 15.6f * u)
            cubicTo(18.9f * u, 15.6f * u, 20.5f * u, 14f * u, 20.5f * u, 11.6f * u)
            cubicTo(20.5f * u, 7.1f * u, 16.8f * u, 3.5f * u, 12f * u, 3.5f * u)
            close()
        }
        drawPath(p, color, style = stroke(u))
        drawCircle(color, 1.4f * u, Offset(8f * u, 11.5f * u))
        drawCircle(color, 1.4f * u, Offset(10.5f * u, 7.6f * u))
        drawCircle(color, 1.4f * u, Offset(15f * u, 8.2f * u))
    }

    fun DrawScope.check(color: Color) = grid24 { u ->
        drawPath(
            Path().apply { moveTo(5f * u, 12.5f * u); lineTo(10f * u, 17.5f * u); lineTo(19.5f * u, 7f * u) },
            color, style = Stroke(2.3f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    fun DrawScope.chevronLeft(color: Color) = grid24 { u ->
        drawPath(
            Path().apply { moveTo(15f * u, 5f * u); lineTo(8f * u, 12f * u); lineTo(15f * u, 19f * u) },
            color, style = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    fun DrawScope.chevronRight(color: Color) = grid24 { u ->
        drawPath(
            Path().apply { moveTo(9f * u, 5f * u); lineTo(16f * u, 12f * u); lineTo(9f * u, 19f * u) },
            color, style = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    fun DrawScope.chevronUp(color: Color) = grid24 { u ->
        drawPath(
            Path().apply { moveTo(5f * u, 15f * u); lineTo(12f * u, 8f * u); lineTo(19f * u, 15f * u) },
            color, style = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    fun DrawScope.chevronDown(color: Color) = grid24 { u ->
        drawPath(
            Path().apply { moveTo(5f * u, 9f * u); lineTo(12f * u, 16f * u); lineTo(19f * u, 9f * u) },
            color, style = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    /** Two blocks joining side by side. */
    fun DrawScope.join(color: Color) = grid24 { u ->
        val st = stroke(u)
        drawRoundRect(color, Offset(2.5f * u, 6f * u), Size(8f * u, 12f * u), CornerRadius(2f * u), style = st)
        drawRoundRect(color, Offset(13.5f * u, 6f * u), Size(8f * u, 12f * u), CornerRadius(2f * u), style = st)
    }

    /** Two blocks one above the other. */
    fun DrawScope.split(color: Color) = grid24 { u ->
        val st = stroke(u)
        drawRoundRect(color, Offset(4f * u, 2.5f * u), Size(16f * u, 8f * u), CornerRadius(2f * u), style = st)
        drawRoundRect(color, Offset(4f * u, 13.5f * u), Size(16f * u, 8f * u), CornerRadius(2f * u), style = st)
    }

    fun DrawScope.speed(color: Color) = grid24 { u ->
        drawArc(color, 150f, 240f, false, Offset(3.5f * u, 4.5f * u), Size(17f * u, 17f * u), style = stroke(u))
        drawLine(color, Offset(12f * u, 13f * u), Offset(16.5f * u, 8.5f * u), 2.2f * u, StrokeCap.Round)
        drawCircle(color, 1.6f * u, Offset(12f * u, 13f * u))
    }

    fun DrawScope.page(color: Color) = grid24 { u ->
        drawRoundRect(color, Offset(5f * u, 3f * u), Size(14f * u, 18f * u), CornerRadius(2.5f * u), style = stroke(u))
        drawLine(color, Offset(12f * u, 9f * u), Offset(12f * u, 15f * u), 1.9f * u, StrokeCap.Round)
        drawLine(color, Offset(9f * u, 12f * u), Offset(15f * u, 12f * u), 1.9f * u, StrokeCap.Round)
    }

    /** A small screen inside four corners: the home screen zooming back in. */
    fun DrawScope.zoom(color: Color) = grid24 { u ->
        val st = stroke(u)
        drawRoundRect(color, Offset(8f * u, 8f * u), Size(8f * u, 8f * u), CornerRadius(2f * u), style = st)
        val corners = Path().apply {
            moveTo(3.5f * u, 8.5f * u); lineTo(3.5f * u, 3.5f * u); lineTo(8.5f * u, 3.5f * u)
            moveTo(15.5f * u, 3.5f * u); lineTo(20.5f * u, 3.5f * u); lineTo(20.5f * u, 8.5f * u)
            moveTo(20.5f * u, 15.5f * u); lineTo(20.5f * u, 20.5f * u); lineTo(15.5f * u, 20.5f * u)
            moveTo(8.5f * u, 20.5f * u); lineTo(3.5f * u, 20.5f * u); lineTo(3.5f * u, 15.5f * u)
        }
        drawPath(corners, color, style = st)
    }

    /** A speaker with as many waves as the volume [level] (0..1) asks for; crossed out at 0. */
    fun DrawScope.speaker(color: Color, level: Float) = grid24 { u ->
        val body = Path().apply {
            moveTo(3.4f * u, 9.2f * u); lineTo(6.9f * u, 9.2f * u); lineTo(11.2f * u, 5.2f * u)
            lineTo(11.2f * u, 18.8f * u); lineTo(6.9f * u, 14.8f * u); lineTo(3.4f * u, 14.8f * u); close()
        }
        roundedFill(body, color, u)
        if (level <= 0f) {
            drawLine(color, Offset(15f * u, 9.6f * u), Offset(19.8f * u, 14.4f * u), 1.8f * u, StrokeCap.Round)
            drawLine(color, Offset(19.8f * u, 9.6f * u), Offset(15f * u, 14.4f * u), 1.8f * u, StrokeCap.Round)
        } else {
            val stroke = Stroke(1.8f * u, cap = StrokeCap.Round)
            val waves = when {
                level < 0.34f -> 1
                level < 0.67f -> 2
                else -> 3
            }
            for (i in 0 until waves) {
                val r = (3.4f + 3f * i) * u
                drawArc(color, -48f, 96f, false, Offset(12f * u - r, 12f * u - r), Size(2 * r, 2 * r), style = stroke)
            }
        }
    }

    /** A pane of glass with two glints; crossed out when [on] is false. */
    fun DrawScope.glass(color: Color, on: Boolean = true) = grid24 { u ->
        drawRoundRect(color, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), CornerRadius(4.5f * u), style = stroke(u))
        drawLine(color, Offset(8f * u, 12.5f * u), Offset(12.5f * u, 8f * u), 1.7f * u, StrokeCap.Round)
        drawLine(color, Offset(9.5f * u, 15.5f * u), Offset(15.5f * u, 9.5f * u), 1.7f * u, StrokeCap.Round)
        if (!on) drawLine(color, Offset(3f * u, 3f * u), Offset(21f * u, 21f * u), 2f * u, StrokeCap.Round)
    }

    /** The handset of a phone, as on the call button: the ear at the top, the mouth at the bottom. */
    fun DrawScope.handset(color: Color) = grid24 { u ->
        val p = Path().apply {
            moveTo(4.4f * u, 3f * u)
            lineTo(7.9f * u, 3f * u)
            quadraticTo(9f * u, 3f * u, 9.1f * u, 4.1f * u)
            lineTo(9.4f * u, 7.1f * u)
            quadraticTo(9.5f * u, 8f * u, 8.9f * u, 8.6f * u)
            lineTo(7.3f * u, 10.2f * u)
            cubicTo(8.7f * u, 12.7f * u, 11.3f * u, 15.3f * u, 13.8f * u, 16.7f * u)
            lineTo(15.4f * u, 15.1f * u)
            quadraticTo(16f * u, 14.5f * u, 16.9f * u, 14.6f * u)
            lineTo(19.9f * u, 14.9f * u)
            quadraticTo(21f * u, 15f * u, 21f * u, 16.1f * u)
            lineTo(21f * u, 19.6f * u)
            quadraticTo(21f * u, 21f * u, 19.6f * u, 21f * u)
            cubicTo(10.4f * u, 21f * u, 3f * u, 13.6f * u, 3f * u, 4.4f * u)
            quadraticTo(3f * u, 3f * u, 4.4f * u, 3f * u)
            close()
        }
        drawPath(p, color)
    }

    /** A stopwatch: a round face with the button on top and one hand. */
    fun DrawScope.timer(color: Color) = grid24 { u ->
        val sw = 1.9f * u
        drawCircle(color, 7.6f * u, Offset(12f * u, 13.6f * u), style = Stroke(sw))
        drawLine(color, Offset(12f * u, 3.6f * u), Offset(12f * u, 5.8f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(9.8f * u, 3.2f * u), Offset(14.2f * u, 3.2f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(12f * u, 13.6f * u), Offset(12f * u, 9.4f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(18.2f * u, 6.4f * u), Offset(19.4f * u, 7.6f * u), sw, StrokeCap.Round)
    }

    fun DrawScope.headphones(color: Color) = grid24 { u ->
        drawArc(
            color, 180f, 180f, false, Offset(4f * u, 4.5f * u), Size(16f * u, 16f * u),
            style = Stroke(2f * u, cap = StrokeCap.Round),
        )
        drawRoundRect(color, Offset(3.2f * u, 12.6f * u), Size(4.6f * u, 7.6f * u), CornerRadius(2f * u))
        drawRoundRect(color, Offset(16.2f * u, 12.6f * u), Size(4.6f * u, 7.6f * u), CornerRadius(2f * u))
    }

    /** A phone shaking: the vibrate mode of the ringer. */
    fun DrawScope.vibrate(color: Color) = grid24 { u ->
        val sw = 1.9f * u
        drawRoundRect(color, Offset(8f * u, 4f * u), Size(8f * u, 16f * u), CornerRadius(2f * u), style = Stroke(sw))
        drawLine(color, Offset(4.6f * u, 8.5f * u), Offset(4.6f * u, 15.5f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(19.4f * u, 8.5f * u), Offset(19.4f * u, 15.5f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(1.8f * u, 10.2f * u), Offset(1.8f * u, 13.8f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(22.2f * u, 10.2f * u), Offset(22.2f * u, 13.8f * u), sw, StrokeCap.Round)
    }

    /** A phone with the island at the top. */
    fun DrawScope.island(color: Color) = grid24 { u ->
        drawRoundRect(color, Offset(5.5f * u, 2.5f * u), Size(13f * u, 19f * u), CornerRadius(3.2f * u), style = Stroke(1.7f * u))
        drawRoundRect(color, Offset(8.6f * u, 5f * u), Size(6.8f * u, 2.6f * u), CornerRadius(1.3f * u))
    }

    /** An alarm clock: a round face with two bells on top and two feet. */
    fun DrawScope.alarm(color: Color) = grid24 { u ->
        val sw = 1.9f * u
        drawCircle(color, 7.4f * u, Offset(12f * u, 13f * u), style = Stroke(sw))
        drawLine(color, Offset(12f * u, 13f * u), Offset(12f * u, 9.2f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(12f * u, 13f * u), Offset(14.6f * u, 14.6f * u), sw, StrokeCap.Round)
        drawArc(color, 200f, 70f, false, Offset(2.2f * u, 2.4f * u), Size(7f * u, 7f * u), style = Stroke(sw, cap = StrokeCap.Round))
        drawArc(color, 270f, 70f, false, Offset(14.8f * u, 2.4f * u), Size(7f * u, 7f * u), style = Stroke(sw, cap = StrokeCap.Round))
        drawLine(color, Offset(7.4f * u, 19.6f * u), Offset(6f * u, 21.4f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(16.6f * u, 19.6f * u), Offset(18f * u, 21.4f * u), sw, StrokeCap.Round)
    }

    /** A message: a speech bubble with a dot at its corner (the notifications). */
    fun DrawScope.message(color: Color) = grid24 { u ->
        val sw = 1.9f * u
        val p = Path().apply {
            moveTo(13.5f * u, 5f * u)
            lineTo(6.5f * u, 5f * u)
            quadraticTo(3.5f * u, 5f * u, 3.5f * u, 8f * u)
            lineTo(3.5f * u, 14.5f * u)
            quadraticTo(3.5f * u, 17.5f * u, 6.5f * u, 17.5f * u)
            lineTo(8f * u, 17.5f * u)
            lineTo(8f * u, 20.5f * u)
            lineTo(11.6f * u, 17.5f * u)
            lineTo(16f * u, 17.5f * u)
            quadraticTo(19f * u, 17.5f * u, 19f * u, 14.5f * u)
            lineTo(19f * u, 11.5f * u)
        }
        drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 2.8f * u, Offset(18.6f * u, 5.6f * u))
    }

    /** A battery lying down, filled as far as [level] (0..1) with [fill]. */
    fun DrawScope.battery(color: Color, level: Float, fill: Color = color) = grid24 { u ->
        drawRoundRect(color, Offset(1.6f * u, 6.6f * u), Size(18.4f * u, 10.8f * u), CornerRadius(3.2f * u), style = Stroke(1.5f * u))
        drawRoundRect(color, Offset(20.8f * u, 10f * u), Size(1.8f * u, 4f * u), CornerRadius(0.9f * u))
        val inner = 15.4f * u * level.coerceIn(0f, 1f)
        if (inner > 0f) drawRoundRect(fill, Offset(3.1f * u, 8.1f * u), Size(inner, 7.8f * u), CornerRadius(1.8f * u))
    }

    // ------------------------------------------------ the control center

    /** Wi-Fi: a dot and three arcs above it. */
    fun DrawScope.wifi(color: Color) = grid24 { u ->
        val st = Stroke(2f * u, cap = StrokeCap.Round)
        for (i in 0 until 3) {
            val r = (4.6f + 4.2f * i) * u
            drawArc(color, 225f, 90f, false, Offset(12f * u - r, 19f * u - r), Size(2 * r, 2 * r), style = st)
        }
        drawCircle(color, 1.7f * u, Offset(12f * u, 18.6f * u))
    }

    /** The Bluetooth rune. */
    fun DrawScope.bluetooth(color: Color) = grid24 { u ->
        val p = Path().apply {
            moveTo(6.5f * u, 7.5f * u); lineTo(17f * u, 16.5f * u); lineTo(12f * u, 21f * u)
            lineTo(12f * u, 3f * u); lineTo(17f * u, 7.5f * u); lineTo(6.5f * u, 16.5f * u)
        }
        drawPath(p, color, style = stroke(u))
    }

    /** An airplane seen from above, nose up. */
    fun DrawScope.airplane(color: Color) = grid24 { u ->
        val p = Path().apply {
            moveTo(12f * u, 2.5f * u)
            cubicTo(13.1f * u, 2.5f * u, 13.4f * u, 3.6f * u, 13.4f * u, 4.6f * u)
            lineTo(13.4f * u, 9.4f * u); lineTo(21f * u, 14f * u); lineTo(21f * u, 16f * u)
            lineTo(13.4f * u, 13.6f * u); lineTo(13.4f * u, 18.2f * u); lineTo(15.8f * u, 20f * u)
            lineTo(15.8f * u, 21.5f * u); lineTo(12f * u, 20.4f * u); lineTo(8.2f * u, 21.5f * u)
            lineTo(8.2f * u, 20f * u); lineTo(10.6f * u, 18.2f * u); lineTo(10.6f * u, 13.6f * u)
            lineTo(3f * u, 16f * u); lineTo(3f * u, 14f * u); lineTo(10.6f * u, 9.4f * u)
            lineTo(10.6f * u, 4.6f * u)
            cubicTo(10.6f * u, 3.6f * u, 10.9f * u, 2.5f * u, 12f * u, 2.5f * u)
            close()
        }
        drawPath(p, color)
    }

    /** A flashlight, with its light when [on]. */
    fun DrawScope.flashlight(color: Color, on: Boolean) = grid24 { u ->
        val head = Path().apply {
            moveTo(7f * u, 3.5f * u); lineTo(17f * u, 3.5f * u); lineTo(17f * u, 6.5f * u)
            lineTo(14.6f * u, 10f * u); lineTo(14.6f * u, 20f * u)
            quadraticTo(14.6f * u, 21.5f * u, 13.1f * u, 21.5f * u)
            lineTo(10.9f * u, 21.5f * u)
            quadraticTo(9.4f * u, 21.5f * u, 9.4f * u, 20f * u)
            lineTo(9.4f * u, 10f * u); lineTo(7f * u, 6.5f * u); close()
        }
        if (on) drawPath(head, color) else drawPath(head, color, style = stroke(u))
        drawCircle(if (on) Color.Black.copy(alpha = 0.55f) else color, 1.2f * u, Offset(12f * u, 13.5f * u))
    }

    /** A crescent moon: Do Not Disturb. */
    fun DrawScope.moon(color: Color) = grid24 { u ->
        val p = Path().apply {
            moveTo(14.5f * u, 3.2f * u)
            cubicTo(9.2f * u, 3.6f * u, 5.2f * u, 8f * u, 5.2f * u, 13.2f * u)
            cubicTo(5.2f * u, 18.6f * u, 9.6f * u, 21f * u, 13f * u, 21f * u)
            cubicTo(16.4f * u, 21f * u, 19.4f * u, 19.2f * u, 20.8f * u, 16.4f * u)
            cubicTo(15.4f * u, 17.2f * u, 10.8f * u, 13f * u, 11.2f * u, 8.2f * u)
            cubicTo(11.4f * u, 6.2f * u, 12.6f * u, 4.4f * u, 14.5f * u, 3.2f * u)
            close()
        }
        drawPath(p, color)
    }

    /** Four signal bars: mobile data. */
    fun DrawScope.signal(color: Color) = grid24 { u ->
        for (i in 0 until 4) {
            val h = (5f + 4f * i) * u
            drawRoundRect(color, Offset((3.5f + 4.6f * i) * u, 20.5f * u - h), Size(3f * u, h), CornerRadius(1f * u))
        }
    }

    /** A phone turning, with an arrow around it: automatic rotation. */
    fun DrawScope.rotate(color: Color) = grid24 { u ->
        val st = stroke(u)
        drawRoundRect(color, Offset(8.4f * u, 6.4f * u), Size(7.2f * u, 11.2f * u), CornerRadius(1.6f * u), style = st)
        drawArc(color, 200f, 110f, false, Offset(2.5f * u, 2.5f * u), Size(19f * u, 19f * u), style = st)
        drawArc(color, 20f, 110f, false, Offset(2.5f * u, 2.5f * u), Size(19f * u, 19f * u), style = st)
        drawLine(color, Offset(18.6f * u, 4.4f * u), Offset(18.9f * u, 7.4f * u), 1.9f * u, StrokeCap.Round)
        drawLine(color, Offset(5.4f * u, 19.6f * u), Offset(5.1f * u, 16.6f * u), 1.9f * u, StrokeCap.Round)
    }

    /** A sun: the brightness of the screen. */
    fun DrawScope.sun(color: Color) = grid24 { u ->
        drawCircle(color, 4.2f * u, Offset(12f * u, 12f * u))
        for (i in 0 until 8) {
            val a = Math.toRadians(45.0 * i)
            val c = kotlin.math.cos(a).toFloat()
            val s = kotlin.math.sin(a).toFloat()
            drawLine(color, Offset(12f + 7f * c, 12f + 7f * s) * u, Offset(12f + 9.4f * c, 12f + 9.4f * s) * u, 1.9f * u, StrokeCap.Round)
        }
    }
    /** A padlock: locking the screen. */
    fun DrawScope.lock(color: Color) = grid24 { u ->
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(5f * u, 10.5f * u), Size(14f * u, 10f * u), CornerRadius(2.6f * u), style = stroke)
        val shackle = Path().apply {
            moveTo(8f * u, 10.5f * u)
            lineTo(8f * u, 8f * u)
            cubicTo(8f * u, 5.2f * u, 9.8f * u, 3.5f * u, 12f * u, 3.5f * u)
            cubicTo(14.2f * u, 3.5f * u, 16f * u, 5.2f * u, 16f * u, 8f * u)
            lineTo(16f * u, 10.5f * u)
        }
        drawPath(shackle, color, style = stroke)
        drawCircle(color, 1.3f * u, Offset(12f * u, 15.5f * u))
    }

    // ------------------------------------------- the full control center

    /** A calculator: a screen and a grid of keys. */
    fun DrawScope.calculator(color: Color) = grid24 { u ->
        val st = stroke(u)
        drawRoundRect(color, Offset(5f * u, 2.8f * u), Size(14f * u, 18.4f * u), CornerRadius(2.6f * u), style = st)
        drawRoundRect(color, Offset(7.6f * u, 5.4f * u), Size(8.8f * u, 3.4f * u), CornerRadius(0.8f * u))
        for (row in 0 until 3) for (col in 0 until 3) {
            drawCircle(color, 1.05f * u, Offset((8.4f + 3.6f * col) * u, (11.6f + 3f * row) * u))
        }
    }

    /** A camera: the body, the bump on top and the lens. */
    fun DrawScope.camera(color: Color) = grid24 { u ->
        val st = stroke(u)
        val body = Path().apply {
            moveTo(4.5f * u, 7.5f * u)
            lineTo(7.8f * u, 7.5f * u)
            lineTo(9.4f * u, 5f * u)
            lineTo(14.6f * u, 5f * u)
            lineTo(16.2f * u, 7.5f * u)
            lineTo(19.5f * u, 7.5f * u)
            quadraticTo(21.5f * u, 7.5f * u, 21.5f * u, 9.5f * u)
            lineTo(21.5f * u, 17.5f * u)
            quadraticTo(21.5f * u, 19.5f * u, 19.5f * u, 19.5f * u)
            lineTo(4.5f * u, 19.5f * u)
            quadraticTo(2.5f * u, 19.5f * u, 2.5f * u, 17.5f * u)
            lineTo(2.5f * u, 9.5f * u)
            quadraticTo(2.5f * u, 7.5f * u, 4.5f * u, 7.5f * u)
            close()
        }
        drawPath(body, color, style = st)
        drawCircle(color, 3.6f * u, Offset(12f * u, 13.2f * u), style = st)
    }

    /** The corners of a frame: a screenshot. */
    fun DrawScope.screenshot(color: Color) = grid24 { u ->
        val sw = 1.9f * u
        val a = 3.5f * u
        val b = 20.5f * u
        val l = 5f * u
        for ((x, dx) in listOf(a to 1f, b to -1f)) for ((y, dy) in listOf(a to 1f, b to -1f)) {
            drawLine(color, Offset(x, y), Offset(x + dx * l, y), sw, StrokeCap.Round)
            drawLine(color, Offset(x, y), Offset(x, y + dy * l), sw, StrokeCap.Round)
        }
        drawCircle(color, 2.4f * u, Offset(12f * u, 12f * u))
    }

    /** Two screens, one over the other: mirroring the screen. */
    fun DrawScope.mirror(color: Color) = grid24 { u ->
        val st = stroke(u)
        drawRoundRect(color, Offset(2.8f * u, 4f * u), Size(13.6f * u, 9.6f * u), CornerRadius(1.8f * u), style = st)
        drawRoundRect(color, Offset(7.6f * u, 9.8f * u), Size(13.6f * u, 9.6f * u), CornerRadius(1.8f * u), style = st)
    }

    /** A battery with a plus: saving battery. */
    fun DrawScope.batterySaver(color: Color, on: Boolean) = grid24 { u ->
        val st = stroke(u)
        drawRoundRect(color, Offset(7f * u, 4.2f * u), Size(10f * u, 17f * u), CornerRadius(2.2f * u), style = if (on) androidx.compose.ui.graphics.drawscope.Fill else st)
        drawRoundRect(color, Offset(9.8f * u, 2.2f * u), Size(4.4f * u, 2f * u), CornerRadius(0.8f * u))
        val mark = if (on) Color.Black.copy(alpha = 0.6f) else color
        drawLine(mark, Offset(12f * u, 9.4f * u), Offset(12f * u, 16f * u), 1.9f * u, StrokeCap.Round)
        drawLine(mark, Offset(8.7f * u, 12.7f * u), Offset(15.3f * u, 12.7f * u), 1.9f * u, StrokeCap.Round)
    }

    /** The power sign: a ring open at the top and a line through the gap. */
    fun DrawScope.power(color: Color) = grid24 { u ->
        val st = Stroke(2f * u, cap = StrokeCap.Round)
        drawArc(color, 300f, 300f, false, Offset(4f * u, 4.6f * u), Size(16f * u, 16f * u), style = st)
        drawLine(color, Offset(12f * u, 2.8f * u), Offset(12f * u, 11.6f * u), 2f * u, StrokeCap.Round)
    }

    /** Four squares, one of them moving: arranging the folders. */
    fun DrawScope.arrange(color: Color) = grid24 { u ->
        val stroke = Stroke(1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val r = CornerRadius(1.8f * u)
        drawRoundRect(color, Offset(4f * u, 4f * u), Size(7f * u, 7f * u), r, style = stroke)
        drawRoundRect(color, Offset(13f * u, 4f * u), Size(7f * u, 7f * u), r, style = stroke)
        drawRoundRect(color, Offset(4f * u, 13f * u), Size(7f * u, 7f * u), r, style = stroke)
        drawRoundRect(color, Offset(13.5f * u, 13.5f * u), Size(7f * u, 7f * u), r)
    }

    /** Repeat: two arrows going round; [one] adds a small 1 (repeat the song). */
    fun DrawScope.repeatMode(color: Color, one: Boolean = false) = grid24 { u ->
        val stroke = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val top = Path().apply {
            moveTo(4f * u, 11.5f * u)
            lineTo(4f * u, 10f * u)
            cubicTo(4f * u, 8f * u, 5.5f * u, 6.5f * u, 7.5f * u, 6.5f * u)
            lineTo(19.5f * u, 6.5f * u)
        }
        val bottom = Path().apply {
            moveTo(20f * u, 12.5f * u)
            lineTo(20f * u, 14f * u)
            cubicTo(20f * u, 16f * u, 18.5f * u, 17.5f * u, 16.5f * u, 17.5f * u)
            lineTo(4.5f * u, 17.5f * u)
        }
        drawPath(top, color, style = stroke)
        drawPath(bottom, color, style = stroke)
        val h1 = Path().apply { moveTo(16.5f * u, 3.5f * u); lineTo(19.6f * u, 6.5f * u); lineTo(16.5f * u, 9.5f * u) }
        val h2 = Path().apply { moveTo(7.5f * u, 14.5f * u); lineTo(4.4f * u, 17.5f * u); lineTo(7.5f * u, 20.5f * u) }
        drawPath(h1, color, style = stroke)
        drawPath(h2, color, style = stroke)
        if (one) {
            drawLine(color, Offset(12.4f * u, 9.6f * u), Offset(12.4f * u, 14.6f * u), 1.7f * u, StrokeCap.Round)
            drawLine(color, Offset(12.4f * u, 9.6f * u), Offset(10.9f * u, 10.9f * u), 1.5f * u, StrokeCap.Round)
        }
    }

    /** An arrow going round back (or [ahead]) with the seconds it jumps written in it. */
    fun DrawScope.jump(color: Color, ahead: Boolean) = grid24 { u ->
        val stroke = Stroke(1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val mirror = if (ahead) -1f else 1f
        scale(mirror, 1f, pivot = Offset(12f * u, 12f * u)) {
            drawArc(color, -60f, 300f, false, Offset(3.5f * u, 3.8f * u), Size(17f * u, 17f * u), style = stroke)
            val head = Path().apply { moveTo(12.6f * u, 1.6f * u); lineTo(9.4f * u, 4.3f * u); lineTo(12.6f * u, 7f * u) }
            drawPath(head, color, style = stroke)
        }
        // "15": a one and a five, small, in the middle
        val sw = 1.5f * u
        drawLine(color, Offset(9.6f * u, 9.6f * u), Offset(9.6f * u, 15.6f * u), sw, StrokeCap.Round)
        val five = Path().apply {
            moveTo(15.2f * u, 9.6f * u)
            lineTo(12.3f * u, 9.6f * u)
            lineTo(12f * u, 12.2f * u)
            cubicTo(12.8f * u, 11.7f * u, 15.4f * u, 11.6f * u, 15.4f * u, 13.6f * u)
            cubicTo(15.4f * u, 15.8f * u, 12.6f * u, 16.1f * u, 11.9f * u, 14.9f * u)
        }
        drawPath(five, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    /** What plays next: lines of a list with a note. */
    fun DrawScope.queue(color: Color) = grid24 { u ->
        val sw = 2f * u
        drawLine(color, Offset(4f * u, 6f * u), Offset(16f * u, 6f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(4f * u, 11f * u), Offset(16f * u, 11f * u), sw, StrokeCap.Round)
        drawLine(color, Offset(4f * u, 16f * u), Offset(10f * u, 16f * u), sw, StrokeCap.Round)
        drawCircle(color, 2.4f * u, Offset(16f * u, 18f * u))
        drawLine(color, Offset(18.2f * u, 18f * u), Offset(18.2f * u, 10.5f * u), 1.8f * u, StrokeCap.Round)
        drawLine(color, Offset(18.2f * u, 10.5f * u), Offset(20.8f * u, 11.6f * u), 1.8f * u, StrokeCap.Round)
    }

    /** A link: two rings of a chain. */
    fun DrawScope.link(color: Color) = grid24 { u ->
        val stroke = Stroke(2f * u, cap = StrokeCap.Round)
        rotate(-45f, Offset(12f * u, 12f * u)) {
            drawRoundRect(color, Offset(2.5f * u, 8.5f * u), Size(10.5f * u, 7f * u), CornerRadius(3.5f * u), style = stroke)
            drawRoundRect(color, Offset(11f * u, 8.5f * u), Size(10.5f * u, 7f * u), CornerRadius(3.5f * u), style = stroke)
        }
    }

    /** An album: a record with its label. */
    fun DrawScope.disc(color: Color) = grid24 { u ->
        drawCircle(color, 9.2f * u, Offset(12f * u, 12f * u), style = Stroke(1.9f * u))
        drawCircle(color, 3.2f * u, Offset(12f * u, 12f * u))
        drawArc(color, 200f, 60f, false, Offset(6.2f * u, 6.2f * u), Size(11.6f * u, 11.6f * u), style = Stroke(1.3f * u, cap = StrokeCap.Round))
    }
}
