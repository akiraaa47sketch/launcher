package io.github.akiraaa47sketch.launcher.data

import androidx.compose.runtime.Immutable
import io.github.akiraaa47sketch.launcher.ui.theme.HueShift
import org.json.JSONObject

/** The colour of one widget: the launcher's (it follows the theme), or one of its own. */
enum class WidgetTint(val title: String, val mode: ColorMode?) {
    Theme("Do tema", null),
    Purple("Roxo", ColorMode.Original),
    Blue("Azul", ColorMode.Blue),
    Cyan("Ciano", ColorMode.Cyan),
    Green("Verde", ColorMode.Green),
    Yellow("Amarelo", ColorMode.Yellow),
    Orange("Laranja", ColorMode.Orange),
    Red("Vermelho", ColorMode.Red),
    Pink("Rosa", ColorMode.Pink),
    Neutral("Neutro", ColorMode.Neutral),
    ;

    /** How the launcher's purple turns into this colour (null: the theme's own). */
    val shift: HueShift? get() = mode?.shift(null)

    /** The hue it stands for (Oklab degrees), null for [Theme] and [Neutral]. */
    val hue: Float?
        get() = when (this) {
            Theme, Neutral -> null
            Purple -> WallpaperTone.Reference.hue
            else -> mode?.hue
        }
}

/** Something a widget can show or hide, with whether it shows when the widget is added. */
@Immutable
data class WidgetPart(val key: String, val title: String, val on: String, val off: String, val default: Boolean = true)

/** What can be changed of each widget, besides the colours, the font and the glass. */
object WidgetParts {
    fun of(kind: WidgetKind): List<WidgetPart> = when (kind) {
        WidgetKind.Clock -> listOf(
            WidgetPart("weekday", "Dia da semana", "Em cima das horas", "Escondido"),
            WidgetPart("date", "Data", "Embaixo das horas", "Escondida"),
            WidgetPart("event", "Próximo evento", "A linha da agenda embaixo", "Escondido"),
        )
        WidgetKind.Weather -> listOf(
            WidgetPart("art", "Desenho do clima", "O sol, as nuvens, a chuva…", "Escondido"),
            WidgetPart("description", "Descrição", "Ex.: Parcialmente nublado", "Escondida"),
            WidgetPart("city", "Cidade", "Com o alfinete", "Escondida"),
            WidgetPart("range", "Máxima e mínima", "Embaixo, com as setas", "Escondidas"),
        )
        WidgetKind.Battery -> listOf(
            WidgetPart("icon", "Celular no meio", "O desenho do celular dentro do anel", "Escondido"),
            WidgetPart("water", "Água no anel", "A carga como água balançando", "Só o anel"),
            WidgetPart("label", "Texto embaixo", "Bateria / Carregando", "Só a porcentagem"),
        )
        WidgetKind.Media -> listOf(
            WidgetPart("badge", "App que toca", "O ícone do app no canto", "Escondido"),
            WidgetPart("progress", "Barra da música", "O quanto já tocou", "Escondida"),
            WidgetPart("shuffle", "Aleatório", "O botão de aleatório", "Escondido"),
            WidgetPart("output", "Saída de áudio", "Escolher onde tocar", "Escondido"),
        )
        WidgetKind.Search -> listOf(
            WidgetPart("logo", "Logo do Google", "O G colorido", "Escondido"),
            WidgetPart("mic", "Microfone", "Pesquisa por voz", "Escondido"),
            WidgetPart("lens", "Google Lens", "A câmera colorida", "Escondida"),
        )
        WidgetKind.AnalogClock -> listOf(
            WidgetPart("seconds", "Ponteiro dos segundos", "Correndo, fininho", "Escondido", default = false),
            WidgetPart("numbers", "Números", "12, 3, 6 e 9 no mostrador", "Só as marcas", default = false),
            WidgetPart("ticks", "Marcas", "Das horas e dos minutos", "Mostrador limpo"),
            WidgetPart("date", "Data", "O dia no mostrador", "Escondida"),
        )
        WidgetKind.Agenda -> listOf(
            WidgetPart("header", "Título e data", "Agenda e o dia de hoje em cima", "Só os eventos"),
            WidgetPart("dots", "Bolinhas", "Uma bolinha antes de cada evento", "Escondidas"),
        )
        WidgetKind.Forecast -> listOf(
            WidgetPart("art", "Desenhos", "Um desenho do clima de cada dia", "Só os números"),
            WidgetPart("min", "Mínima", "A mínima ao lado da máxima", "Só a máxima"),
        )
        WidgetKind.Note -> listOf(
            WidgetPart("icon", "Lápis", "Em cima do texto", "Só o texto"),
            WidgetPart("center", "Texto no meio", "Centralizado", "À esquerda", default = false),
        )
        WidgetKind.Player -> listOf(
            WidgetPart("cover", "Cores da capa", "O player se pinta com a capa", "Na cor escolhida, sobre o vidro"),
            WidgetPart("source", "App que toca", "O ícone e o nome do app", "Escondido"),
            WidgetPart("shuffle", "Aleatório", "O botão de aleatório", "Escondido"),
            WidgetPart("output", "Saída de áudio", "Escolher onde tocar", "Escondido"),
        )
        WidgetKind.Lyrics -> listOf(
            WidgetPart("cover", "Cores da capa", "O widget se pinta com a capa", "Na cor escolhida, sobre o vidro"),
        )
        WidgetKind.Timer -> listOf(
            WidgetPart("marks", "Marcas", "Uma a cada cinco minutos", "Anel limpo"),
            WidgetPart("caption", "Texto de ajuda", "Gire o anel · toque para iniciar", "Escondido"),
        )
        WidgetKind.Water -> listOf(
            WidgetPart("ml", "Mililitros", "Quanto você já bebeu", "Escondido"),
            WidgetPart("minus", "Botão −", "Para tirar um copo", "Escondido"),
        )
        WidgetKind.Albums -> listOf(
            WidgetPart("cover", "Cores da capa", "O widget se pinta com a capa", "Na cor escolhida, sobre o vidro"),
            WidgetPart("shelf", "Álbuns e fila", "Seus álbuns embaixo dos botões", "Só o player"),
            WidgetPart("jump", "Voltar e avançar 15 s", "Os botões de 15 segundos", "Escondidos"),
            WidgetPart("extras", "Botões do app", "Curtir e outros botões que o app oferece", "Escondidos"),
        )
        WidgetKind.DigitalClock, WidgetKind.Spacer -> emptyList()
    }

    /** Whether [kind] has big numbers, whose colour can be chosen apart. */
    fun hasNumbers(kind: WidgetKind): Boolean = when (kind) {
        WidgetKind.Clock, WidgetKind.Weather, WidgetKind.Battery, WidgetKind.Timer,
        WidgetKind.Water, WidgetKind.Forecast,
        -> true
        else -> false
    }

    /** Whether [kind]'s text size can be chosen. */
    fun hasTextSize(kind: WidgetKind): Boolean = kind == WidgetKind.Note || kind == WidgetKind.Agenda

    /** The widgets with a look of their own to choose ("estilo" in the edit bar). */
    fun styleable(kind: WidgetKind): Boolean = kind != WidgetKind.Spacer
}

/**
 * How one of the launcher's widgets looks: its colour, its font (and how heavy), the
 * colour of its big numbers, its card of glass (and how clear it is), the size of its
 * text and which of its parts show. Kept with the widget ([WidgetItem.BuiltIn.look]).
 * Everything at its default is the widget as it was designed.
 */
@Immutable
data class WidgetLook(
    val tint: WidgetTint = WidgetTint.Theme,
    val font: ClockFont = ClockFont.Classic,
    /** 0 thin .. 1 black; null: each text keeps its own weight. */
    val weight: Float? = null,
    /** The colour of the big numbers ([ClockColor.Glow]: the widget's own). */
    val digits: ClockColor = ClockColor.Glow,
    /** On a card of glass; off, it stands right on the wallpaper. */
    val card: Boolean = true,
    /** How solid its glass is (0 clear .. 1 almost solid); null: as the home screen's. */
    val glass: Float? = null,
    /** 0 small .. 1 big; 0.5 as designed (the widgets with text to read). */
    val textSize: Float = 0.5f,
    /** The parts shown or hidden, when not as they come ([WidgetPart.default]). */
    val parts: Map<String, Boolean> = emptyMap(),
) {
    val isDefault: Boolean get() = this == WidgetLook()

    /** Whether [part] shows. */
    fun shows(part: WidgetPart): Boolean = parts[part.key] ?: part.default

    /** Whether the part [key] of [kind] shows (true for a part [kind] doesn't have). */
    fun shows(kind: WidgetKind, key: String): Boolean =
        WidgetParts.of(kind).firstOrNull { it.key == key }?.let(::shows) ?: true

    fun withPart(part: WidgetPart, on: Boolean): WidgetLook =
        copy(parts = if (on == part.default) parts - part.key else parts + (part.key to on))

    /** The weight of the font (100..900) for a text designed at [designed]. */
    fun fontWeight(designed: Int): Int = weight?.let { (100 + it.coerceIn(0f, 1f) * 800).toInt() } ?: designed

    /** How much bigger than designed the text is drawn (0.75 .. 1.35). */
    val textScale: Float get() = if (textSize < 0.5f) 0.75f + textSize * 0.5f else 1f + (textSize - 0.5f) * 0.7f

    fun toJson(): String = JSONObject().apply {
        if (tint != WidgetTint.Theme) put("tint", tint.name)
        if (font != ClockFont.Classic) put("font", font.name)
        weight?.let { put("weight", it.toDouble()) }
        if (digits != ClockColor.Glow) put("digits", digits.name)
        if (!card) put("card", false)
        glass?.let { put("glass", it.toDouble()) }
        if (textSize != 0.5f) put("textSize", textSize.toDouble())
        if (parts.isNotEmpty()) put("parts", JSONObject(parts.mapValues { it.value }))
    }.toString()

    companion object {
        /** The look kept in a widget; anything missing or unknown is as the widget was designed. */
        fun fromJson(json: String?): WidgetLook {
            if (json.isNullOrBlank()) return WidgetLook()
            return runCatching {
                val o = JSONObject(json)
                fun unit(name: String): Float? =
                    if (o.has(name)) o.optDouble(name, Double.NaN).toFloat().takeIf { !it.isNaN() }?.coerceIn(0f, 1f) else null
                val partsJson = o.optJSONObject("parts")
                val parts = buildMap {
                    partsJson?.keys()?.forEach { key -> put(key, partsJson.optBoolean(key, true)) }
                }
                WidgetLook(
                    tint = runCatching { WidgetTint.valueOf(o.optString("tint")) }.getOrDefault(WidgetTint.Theme),
                    font = runCatching { ClockFont.valueOf(o.optString("font")) }.getOrDefault(ClockFont.Classic),
                    weight = unit("weight"),
                    digits = runCatching { ClockColor.valueOf(o.optString("digits")) }.getOrDefault(ClockColor.Glow),
                    card = o.optBoolean("card", true),
                    glass = unit("glass"),
                    textSize = unit("textSize") ?: 0.5f,
                    parts = parts,
                )
            }.getOrDefault(WidgetLook())
        }
    }
}
