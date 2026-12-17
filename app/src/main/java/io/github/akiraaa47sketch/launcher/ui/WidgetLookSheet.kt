package io.github.akiraaa47sketch.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.akiraaa47sketch.launcher.data.ClockColor
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.data.WidgetLook
import io.github.akiraaa47sketch.launcher.data.WidgetParts
import io.github.akiraaa47sketch.launcher.data.WidgetTint
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.glass
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.widgets
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSlider
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSwitch
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetButton
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetRow
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetSection
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTitle
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlin.math.roundToInt

/** The tallest the widget is shown in the sheet. */
private val PreviewMaxHeight = 230.dp

/**
 * The look of one of the launcher's widgets, with the widget itself on top showing each
 * change at once (like the digital clock's): its colour, its font and weight, the colour
 * of its numbers, the size of its text, which parts show, its card of glass and how
 * clear it is.
 *
 * @param homeGlass how solid the glass of the home screen is (0..1), for the slider of a
 *   widget that follows it.
 */
@Composable
fun WidgetLookContent(
    kind: WidgetKind,
    look: WidgetLook,
    homeGlass: Float,
    preview: @Composable (Modifier) -> Unit,
    update: (WidgetLook) -> Unit,
) {
    SheetTitle(kind.title, "Do seu jeito: cor, fonte, vidro e o que aparece")
    WidgetPreviewBox(kind, preview)

    SheetSection("Cor")
    TintGrid(look.tint) { update(look.copy(tint = it)) }

    SheetSection("Fonte")
    val weight = look.fontWeight(450)
    FontGrid(look.font, weight, if (WidgetParts.hasNumbers(kind)) look.digits else ClockColor.White) {
        update(look.copy(font = it))
    }
    GlassSlider("Peso", look.weight ?: 0.375f, { update(look.copy(weight = it)) }) {
        if (look.weight == null) "Como foi desenhado" else weightName(it)
    }
    if (WidgetParts.hasTextSize(kind)) {
        GlassSlider("Tamanho do texto", look.textSize, { update(look.copy(textSize = it)) }) {
            when {
                it in 0.47f..0.53f -> "Normal"
                it < 0.5f -> "Menor"
                else -> "Maior"
            }
        }
    }
    if (WidgetParts.hasNumbers(kind)) {
        SheetSection("Cor dos números")
        ColorRow(look.digits) { update(look.copy(digits = it)) }
    }

    val parts = WidgetParts.of(kind)
    if (parts.isNotEmpty()) {
        SheetSection("Mostrar")
        parts.forEach { part ->
            val on = look.shows(part)
            SheetRow(
                part.title, { widgets(it) }, if (on) part.on else part.off,
                trailing = { GlassSwitch(on) },
            ) { update(look.withPart(part, !on)) }
        }
    }

    SheetSection("Vidro")
    SheetRow(
        "Cartão de vidro", { glass(it, look.card) },
        if (look.card) "O widget sobre um cartão de vidro" else "Direto no papel de parede, com sombra nos textos",
        trailing = { GlassSwitch(look.card) },
    ) { update(look.copy(card = !look.card)) }
    if (look.card) {
        // the slider goes as the appearance's: to the right, clearer
        val clear = 1f - (look.glass ?: homeGlass)
        GlassSlider("Transparência", clear, { update(look.copy(glass = 1f - it)) }) {
            if (look.glass == null) "Como a tela inicial" else "${(it * 100).roundToInt()}%"
        }
        if (look.glass != null) {
            SheetRow("Igual à tela inicial", { glass(it, true) }, "A transparência de Aparência → Transparência") {
                update(look.copy(glass = null))
            }
        }
    }
    SheetButton("Voltar ao original") { update(WidgetLook()) }
}

/** The widget at its shape on the home screen, as big as fits on top of the sheet. */
@Composable
private fun WidgetPreviewBox(kind: WidgetKind, preview: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(
        Modifier
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // as wide as on a phone 411 dp wide (the widgets are designed for it), as tall as it fits
        val designWidth = (maxWidth * (kind.width / 374.4f)).coerceAtLeast(150.dp)
        val ratio = kind.height / kind.width
        var w: Dp = min(designWidth, maxWidth)
        var h: Dp = w * ratio
        if (h > PreviewMaxHeight) {
            w = PreviewMaxHeight / ratio
            h = PreviewMaxHeight
        }
        Box(Modifier.size(w, h)) { preview(Modifier.size(w, h)) }
    }
}

/** The colours of a widget, five in a row: the theme's, then each colour. */
@Composable
private fun TintGrid(chosen: WidgetTint, onSelect: (WidgetTint) -> Unit) {
    val theme = LocalTheme.current
    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WidgetTint.entries.chunked(5).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                line.forEach { tint ->
                    val colors = remember(tint, theme) { (tint.shift?.let(::ThemeColors) ?: theme).ring }
                    val on = tint == chosen
                    val grow by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "tint")
                    Column(
                        Modifier
                            .size(58.dp)
                            .semantics {
                                contentDescription = "Cor ${tint.title}"
                                selected = on
                            }
                            .pressable(pressedScale = 0.86f, bounce = true) { onSelect(tint) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    val s = 0.86f + 0.14f * grow
                                    scaleX = s
                                    scaleY = s
                                }
                                .border(2.dp, Color.White.copy(alpha = grow), CircleShape)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(colors)),
                        )
                        Spacer(Modifier.height(3.dp))
                        BasicText(
                            tint.title,
                            style = textStyle(10.5.dp.textSize(), if (on) theme.textPrimary else theme.textMuted),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
