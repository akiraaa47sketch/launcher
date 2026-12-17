package io.github.akiraaa47sketch.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.data.AlbumEntry
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.ui.home.pressable
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.chevronUp
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.disc
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.link
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.plus
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.trash
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetRow
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetSection
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetText
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTextField
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTitle
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme

/** What the albums sheet can do. */
interface AlbumsSheetActions {
    /** Adds the link copied (in the clipboard). */
    fun paste() {}

    /** Adds the link written in the field. */
    fun add(text: String) {}

    /** Keeps the album playing now on the shelf. */
    fun keepPlaying() {}

    fun play(key: String) {}
    fun pin(key: String) {}
    fun remove(key: String) {}

    /** Moves an album of the shelf one place toward the front. */
    fun toFront(key: String) {}

    /** Opens Spotify, to find an album to share. */
    fun openSpotify() {}
}

/**
 * The albums of the albums widget: how to add one (the link copied in Spotify, or
 * shared from it), the album playing now, the ones on the shelf (to play, move or take
 * away) and the ones heard lately (to keep).
 */
@Composable
fun AlbumsContent(albums: List<AlbumEntry>, media: MediaState, adding: Boolean, actions: AlbumsSheetActions) {
    SheetTitle("Álbuns e playlists", "Toque num álbum do widget e ele começa a tocar")
    SheetSection("Adicionar do Spotify")
    SheetRow(
        if (adding) "Adicionando…" else "Colar o link copiado", { link(it) },
        "No Spotify: abra o álbum ou a playlist → ⋯ → Compartilhar → Copiar link",
    ) { if (!adding) actions.paste() }
    // A new album empties the field (the field starts over).
    key(albums.count { it.album.pinned }) {
        SheetTextField(
            initial = "",
            placeholder = "Ou cole o link aqui",
            buttonText = if (adding) "Adicionando…" else "Adicionar",
            autoFocus = false,
        ) { text -> if (!adding && text.isNotBlank()) actions.add(text) }
    }
    SheetText(
        "Também dá para tocar em Compartilhar no Spotify e escolher Widget de álbuns. " +
            "O nome e a capa vêm do Spotify (só o link é enviado, sem precisar de conta).",
    )
    SheetRow("Abrir o Spotify", { note(it) }, "Para achar um álbum e compartilhar", onClick = actions::openSpotify)

    val keptAlready = albums.any { it.album.pinned && it.album.title.equals(media.album.trim(), ignoreCase = true) }
    if (media.active && media.album.isNotBlank() && !keptAlready) {
        SheetSection("Tocando agora")
        SheetRow(
            "Guardar este álbum", { plus(it) },
            listOf(media.album, media.albumArtist).filter { it.isNotBlank() }.joinToString(" · "),
            leading = media.art?.let { art -> { Cover(art) } },
            onClick = actions::keepPlaying,
        )
    }

    val pinned = albums.filter { it.album.pinned }
    val recent = albums.filter { !it.album.pinned }
    SheetSection("No widget")
    if (pinned.isEmpty()) {
        SheetText("Nenhum ainda: os álbuns que você ouve aparecem no widget como \"Ouvido há pouco\" até você guardá-los.")
    }
    pinned.forEachIndexed { index, entry ->
        SheetRow(
            entry.album.title, { disc(it) },
            listOf(entry.album.artist, entry.album.type.title).filter { it.isNotBlank() }.joinToString(" · "),
            leading = { Cover(entry.art) },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (index > 0) SmallButton("Mover para antes", { chevronUp(it) }) { actions.toFront(entry.album.key) }
                    SmallButton("Tirar do widget", { trash(it) }, destructive = true) { actions.remove(entry.album.key) }
                }
            },
        ) { actions.play(entry.album.key) }
    }
    if (recent.isNotEmpty()) {
        SheetSection("Ouvidos há pouco")
        recent.forEach { entry ->
            SheetRow(
                entry.album.title, { disc(it) },
                entry.album.artist.ifBlank { "Toque para tocar" },
                leading = { Cover(entry.art) },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SmallButton("Guardar no widget", { plus(it) }) { actions.pin(entry.album.key) }
                        SmallButton("Esquecer", { trash(it) }, destructive = true) { actions.remove(entry.album.key) }
                    }
                },
            ) { actions.play(entry.album.key) }
        }
    }
}

/** A cover in the circle of a row of the sheet. */
@Composable
private fun Cover(art: androidx.compose.ui.graphics.ImageBitmap?) {
    val theme = LocalTheme.current
    Box(
        Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.linearGradient(theme.albumPlaceholder)),
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) {
            Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Glyph(Modifier.size(20.dp)) { disc(theme.lavender) }
        }
    }
}

@Composable
private fun SmallButton(
    description: String,
    icon: androidx.compose.ui.graphics.drawscope.DrawScope.(androidx.compose.ui.graphics.Color) -> Unit,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = LocalTheme.current
    Box(
        Modifier
            .size(40.dp)
            .semantics { contentDescription = description }
            .pressable(pressedScale = 0.85f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(Modifier.size(20.dp)) { icon(if (destructive) theme.destructive else theme.icon) }
    }
}
