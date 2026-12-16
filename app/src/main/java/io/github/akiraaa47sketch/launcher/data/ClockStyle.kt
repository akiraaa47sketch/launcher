package io.github.akiraaa47sketch.launcher.data

import androidx.compose.runtime.Immutable
import org.json.JSONObject

/** The fonts of the digital clock. */
enum class ClockFont(val title: String) {
    /** The phone's own font, in every weight. */
    Classic("Clássica"),
    Rounded("Redonda"),
    Serif("Serifa"),
    /** Narrow and tall: it fits more height in the same width. */
    Tall("Alta"),
    Mono("Mono"),
    Future("Futurista"),
    Stencil("Estêncil"),
}

/** The colour of the digits of the digital clock. */
enum class ClockColor(val title: String, val colors: List<Long>) {
    /** The lavender glow of the launcher's big digits (follows the colour theme). */
    Glow("Lavanda", emptyList()),
    White("Branco", listOf(0xFFFFFFFF, 0xFFFFFFFF)),
    Sunset("Pôr do sol", listOf(0xFFFFC47E, 0xFFFF7A9C, 0xFFC77DFF)),
    Ocean("Oceano", listOf(0xFF9BF6FF, 0xFF4FACFE, 0xFF7B6CFF)),
    Mint("Menta", listOf(0xFFD4FFE4, 0xFF6EE7B7, 0xFF2BB5A0)),
    Gold("Dourado", listOf(0xFFFFF3C4, 0xFFF7C873, 0xFFE0A030)),
    Rose("Rosa", listOf(0xFFFFE1EC, 0xFFFF9EC4, 0xFFFF5C9A)),
}

/**
 * How one digital clock looks: its font and weight, how big and how stretched its
 * digits are (like the iPhone's lock screen clock), their colour, and what else it shows.
 * Kept with the widget on the home screen ([WidgetItem.BuiltIn.style]).
 */
@Immutable
data class ClockStyle(
    val font: ClockFont = ClockFont.Classic,
    /** 0 thin .. 1 black; each font goes as far as it can. */
    val weight: Float = 0.45f,
    /** How much of the widget the digits fill (0..1). */
    val size: Float = 0.8f,
    /** 0 the digits as drawn .. 1 almost twice as tall. */
    val stretch: Float = 0f,
    val color: ClockColor = ClockColor.Glow,
    val seconds: Boolean = false,
    /** The day and date over the digits. */
    val date: Boolean = false,
    /** On a card of glass; off, the digits stand right on the wallpaper. */
    val card: Boolean = true,
) {
    /** The weight of the font (100..900). */
    val fontWeight: Int get() = (100 + weight.coerceIn(0f, 1f) * 800).toInt()

    /** How much taller than wide the digits are drawn. */
    val stretchScale: Float get() = 1f + 0.9f * stretch.coerceIn(0f, 1f)

    fun toJson(): String = JSONObject()
        .put("font", font.name)
        .put("weight", weight.toDouble())
        .put("size", size.toDouble())
        .put("stretch", stretch.toDouble())
        .put("color", color.name)
        .put("seconds", seconds)
        .put("date", date)
        .put("card", card)
        .toString()

    companion object {
        /** The style kept in a widget; anything missing or unknown is the original look. */
        fun fromJson(json: String?): ClockStyle {
            if (json.isNullOrBlank()) return ClockStyle()
            return runCatching {
                val o = JSONObject(json)
                val d = ClockStyle()
                fun f(name: String, default: Float) = o.optDouble(name, default.toDouble()).toFloat().coerceIn(0f, 1f)
                ClockStyle(
                    font = runCatching { ClockFont.valueOf(o.optString("font")) }.getOrDefault(d.font),
                    weight = f("weight", d.weight),
                    size = f("size", d.size),
                    stretch = f("stretch", d.stretch),
                    color = runCatching { ClockColor.valueOf(o.optString("color")) }.getOrDefault(d.color),
                    seconds = o.optBoolean("seconds", d.seconds),
                    date = o.optBoolean("date", d.date),
                    card = o.optBoolean("card", d.card),
                )
            }.getOrDefault(ClockStyle())
        }
    }
}
