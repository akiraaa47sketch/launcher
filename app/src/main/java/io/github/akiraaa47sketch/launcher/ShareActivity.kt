package io.github.akiraaa47sketch.launcher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import io.github.akiraaa47sketch.launcher.data.AddResult
import io.github.akiraaa47sketch.launcher.data.AlbumLibrary

/**
 * "Share → Glass Launcher" from Spotify: the album (or playlist) shared goes to the
 * albums widget. Nothing is shown but a toast; it closes at once.
 */
class ShareActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = listOfNotNull(
            intent?.getStringExtra(Intent.EXTRA_TEXT),
            intent?.getStringExtra(Intent.EXTRA_SUBJECT),
            intent?.dataString,
        ).joinToString(" ")
        val app = applicationContext
        if (text.isBlank()) {
            Toast.makeText(app, "Nada para adicionar", Toast.LENGTH_SHORT).show()
        } else {
            AlbumLibrary.get(app).addLinkLater(text) { result ->
                val message = when (result) {
                    is AddResult.Added -> "${result.album.title}: no widget de álbuns"
                    is AddResult.Known -> "${result.album.title} já estava no widget: agora é o primeiro"
                    AddResult.NotALink -> "Isso não é um link do Spotify (álbum, playlist ou artista)"
                }
                Toast.makeText(app, message, Toast.LENGTH_LONG).show()
            }
        }
        finish()
    }
}
