package io.github.akiraaa47sketch.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.ClockColor
import io.github.akiraaa47sketch.launcher.data.ClockFont
import io.github.akiraaa47sketch.launcher.data.ClockStyle
import io.github.akiraaa47sketch.launcher.ui.home.DigitalClockWidget
import io.github.akiraaa47sketch.launcher.ui.home.clockBrush
import io.github.akiraaa47sketch.launcher.ui.home.clockFamily
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.calendar
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.glass
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.timer
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSlider
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSwitch
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetButton
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetRow
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetSection
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTitle
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import kotlin.math.roundToInt

/** The name of a weight of the font (0..1). */
internal fun weightName(v: Float): String = when ((100 + v * 800).roundToInt()) {
    in 0..199 -> "Finíssimo"
    in 200..349 -> "Fino"
    in 350..449 -> "Normal"
    in 450..549 -> "Médio"
    in 550..749 -> "Forte"
    else -> "Pesado"
}

/**
 * The look of a digital clock, with the clock itself on top showing each change at
 * once: the font, its weight, how big and how stretched, the colour, the seconds, the
 * date and the card of glass.
 */
@Composable
fun ClockStyleContent(style: ClockStyle, now: Long, is24h: Boolean, update: (ClockStyle) -> Unit) {
    SheetTitle("Relógio digital", "Do seu jeito: fonte, tamanho, esticar e cor")
    // the clock as it will look
    Box(
        Modifier
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(150.dp),
    ) {
        DigitalClockWidget(now, is24h, {}, Modifier.fillMaxSize(), style)
    }
    SheetSection("Fonte")
    FontGrid(style.font, style.fontWeight, style.color) { font -> update(style.copy(font = font)) }
    GlassSlider("Peso", style.weight, { v -> update(style.copy(weight = v)) }) { weightName(it) }
    GlassSlider("Tamanho", style.size, { v -> update(style.copy(size = v)) })
    GlassSlider("Esticar", style.stretch, { v -> update(style.copy(stretch = v)) }) {
        if (it < 0.02f) "Normal" else "${(it * 100).roundToInt()}%"
    }
    SheetSection("Cor")
    ColorRow(style.color) { color -> update(style.copy(color = color)) }
    SheetSection("Mostrar")
    SheetRow(
        "Segundos", { timer(it) }, if (style.seconds) "Os segundos rolando ao lado" else "Só horas e minutos",
        trailing = { GlassSwitch(style.seconds) },
    ) { update(style.copy(seconds = !style.seconds)) }
    SheetRow(
        "Data em cima", { calendar(it) }, if (style.date) "O dia da semana e a data sobre as horas" else "Desligada",
        trailing = { GlassSwitch(style.date) },
    ) { update(style.copy(date = !style.date)) }
    SheetRow(
        "Cartão de vidro", { glass(it, style.card) },
        if (style.card) "As horas sobre um cartão de vidro" else "As horas direto no papel de parede, como no iPhone",
        trailing = { GlassSwitch(style.card) },
    ) { update(style.copy(card = !style.card)) }
    SheetButton("Voltar ao original") { update(ClockStyle()) }
}

/** The fonts, four in a row, each showing its digits in [color] and [weight] (100..900). */
@Composable
internal fun FontGrid(current: ClockFont, weight: Int, color: ClockColor, onSelect: (ClockFont) -> Unit) {
    val theme = LocalTheme.current
    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ClockFont.entries.chunked(4).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                line.forEach { font ->
                    val on = font == current
                    val lit by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "font")
                    Column(
                        Modifier
                            .weight(1f)
                            .semantics {
                                contentDescription = "Fonte ${font.title}"
                                selected = on
                            }
                            .pressable(pressedScale = 0.92f, bounce = true) { onSelect(font) }
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.07f + 0.1f * lit))
                            .border(1.5.dp, theme.lavender.copy(alpha = 0.9f * lit), RoundedCornerShape(18.dp))
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BasicText(
                            "12",
                            style = TextStyle(
                                brush = clockBrush(color, theme),
                                fontFamily = clockFamily(font, weight),
                                fontWeight = FontWeight(weight),
                                fontSize = 30.dp.textSize(),
                            ),
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(font.title, style = textStyle(11.dp.textSize(), theme.textSecondary), maxLines = 1)
                    }
                }
                repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** The colours, as round swatches; the chosen one has a ring and stands a little bigger. */
@Composable
internal fun ColorRow(chosen: ClockColor, onSelect: (ClockColor) -> Unit) {
    val theme = LocalTheme.current
    Row(
        Modifier
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ClockColor.entries.forEach { color ->
            val on = color == chosen
            val grow by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "swatch")
            Box(
                Modifier
                    .size(38.dp)
                    .semantics {
                        contentDescription = "Cor ${color.title}"
                        selected = on
                    }
                    .pressable(pressedScale = 0.86f, bounce = true) { onSelect(color) }
                    .graphicsLayer {
                        val s = 0.86f + 0.14f * grow
                        scaleX = s
                        scaleY = s
                    }
                    .border(2.dp, Color.White.copy(alpha = grow), CircleShape)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(clockBrush(color, theme)),
            )
        }
    }
}
