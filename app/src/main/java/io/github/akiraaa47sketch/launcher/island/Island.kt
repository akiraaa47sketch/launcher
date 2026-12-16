package io.github.akiraaa47sketch.launcher.island

import android.app.PendingIntent
import android.app.RemoteInput
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.akiraaa47sketch.launcher.data.MediaState

/** What a notification that lasts is about. */
enum class LiveKind {
    /** A call coming in: the phone rings. */
    Ringing,

    /** A call going on. */
    Call,

    /** Turn-by-turn directions (Maps, Waze…). */
    Navigation,

    /** A time counting down: a timer. */
    Timer,

    /** A time counting up: a stopwatch, a recording, a workout… */
    Stopwatch,
}

/** How a button of a notification looks in the island. */
enum class ActionTone { Plain, Accept, Decline }

/** A button of a notification (answer, hang up, pause, reply…). */
@Immutable
data class LiveAction(
    val title: String,
    val tone: ActionTone,
    val intent: PendingIntent?,
    /** Where a typed answer goes, for a button that answers (none for the others). */
    val inputs: List<RemoteInput> = emptyList(),
) {
    /** A button that takes a typed answer (Reply). */
    val replies: Boolean get() = inputs.isNotEmpty()
}

/** A notification that lasts (a call, a timer, directions), as the island shows it. */
@Immutable
data class LiveNote(
    val key: String,
    val packageName: String,
    val kind: LiveKind,
    val title: String,
    val text: String = "",
    /** The picture of the notification (the caller's photo, the next turn), if any. */
    val picture: ImageBitmap? = null,
    /** The small one-colour icon of the app. */
    val icon: ImageBitmap? = null,
    /** The colour the app gave the notification (0: none). */
    val color: Int = 0,
    /** The clock time (as System.currentTimeMillis) the time counts up from or down to. */
    val clock: Long? = null,
    val actions: List<LiveAction> = emptyList(),
    /** What a tap opens (the call screen, the timer…). */
    val open: PendingIntent? = null,
    /** When it was posted, to put the newest first among two of a kind. */
    val postedAt: Long = 0,
)

/** A notification that comes and goes (a message, an e-mail…), as the island tells it. */
@Immutable
data class Notice(
    val key: String,
    val packageName: String,
    /** The name of the app. */
    val app: String,
    val title: String,
    /** What it says: the last messages of a chat, one a line. */
    val text: String = "",
    /** The photo of who wrote, or the notification's picture. */
    val picture: ImageBitmap? = null,
    /** The app's icon, in colour. */
    val icon: ImageBitmap? = null,
    val actions: List<LiveAction> = emptyList(),
    /** What a tap opens (the chat, the e-mail…). */
    val open: PendingIntent? = null,
    /** Whether the user may clear it. */
    val clearable: Boolean = true,
    /** Whether opening it clears it, like a tap in the notifications. */
    val autoCancel: Boolean = false,
    val postedAt: Long = 0,
    /** Grows with each notification told: the next message of the same chat is news again. */
    val serial: Long = 0,
    /** Told with the phone locked: only that something came. */
    val locked: Boolean = false,
    /** The app's channel it came in (where its pop-up can be turned off). */
    val channel: String? = null,
) {
    /** Only that something came, for a locked phone: no names, no words, no buttons. */
    fun hidden(): Notice = copy(
        title = app,
        text = "Nova notificação",
        picture = null,
        actions = emptyList(),
        clearable = false,
        locked = true,
    )
}

/** One thing the island keeps showing while it lasts. */
@Immutable
sealed interface Live {
    val id: String

    data class Music(val media: MediaState) : Live {
        override val id: String get() = MUSIC
    }

    data class Note(val note: LiveNote) : Live {
        override val id: String get() = note.key
    }

    companion object {
        const val MUSIC = "music"
    }
}

/** The ringer of the phone. */
enum class RingerMode { Sound, Vibrate, Silent }

/** Something the island tells for a moment, then goes back to what it showed. */
@Immutable
sealed interface IslandAlert {
    data class Charging(val level: Int) : IslandAlert
    data class Ringer(val mode: RingerMode) : IslandAlert
    data class Headphones(val name: String, val wired: Boolean) : IslandAlert
}

/** What the island shows now. */
@Immutable
sealed interface IslandShow {
    /** Nothing: the island has gone into the camera. */
    data object Hidden : IslandShow

    /** The small pill around the camera. */
    data class Compact(val live: Live) : IslandShow

    /** The big one, with the controls (after a long press). */
    data class Expanded(val live: Live) : IslandShow

    /** A wide pill for a moment (charging, silent mode, headphones). */
    data class Alert(val alert: IslandAlert, val id: Long) : IslandShow

    /** A notification that just came: wide for a moment, or big ([open]) to read and answer it. */
    data class Banner(val notice: Notice, val open: Boolean = false) : IslandShow
}

/** What the island chooses to show, from everything going on. */
object IslandRules {
    /** Music stays this long after a pause, so that a quick pause doesn't make the island blink. */
    const val MUSIC_GRACE_MS = 8_000L

    /** How long an alert stays. */
    const val ALERT_MS = 2_600L

    /** The big island goes back to small after this long without a touch. */
    const val EXPANDED_MS = 8_000L

    /** How long a notification stays when nothing else is said (the settings choose). */
    const val NOTICE_MS = 5_000L

    private fun rank(live: Live): Int = when (live) {
        is Live.Music -> 4
        is Live.Note -> when (live.note.kind) {
            LiveKind.Ringing -> 0
            LiveKind.Call -> 1
            LiveKind.Navigation -> 2
            LiveKind.Timer -> 3
            LiveKind.Stopwatch -> 5
        }
    }

    /** Whether the music is worth showing: playing, or paused only a moment ago. */
    fun musicShown(media: MediaState, pausedAt: Long?, now: Long): Boolean {
        if (!media.active || media.remembered) return false
        if (media.isPlaying) return true
        return pausedAt != null && now - pausedAt in 0 until MUSIC_GRACE_MS
    }

    /** Everything that lasts, the most important first: calls, directions, timers, music. */
    fun lives(music: MediaState?, notes: List<LiveNote>): List<Live> {
        val all = notes.map { Live.Note(it) } + listOfNotNull(music?.let { Live.Music(it) })
        return all.sortedWith(
            compareBy<Live> { rank(it) }.thenByDescending { (it as? Live.Note)?.note?.postedAt ?: 0L },
        )
    }

    /**
     * What the island shows: what the user opened (a player, a notification to read),
     * else a call that rings (it opens by itself), else a notification that just came,
     * else an alert, else the most important thing going on.
     *
     * @param expanded the [Live.id] the user opened, if any.
     * @param closed the ringing call the user closed (it stays small).
     * @param banner the notification being told, if any.
     */
    fun show(
        lives: List<Live>,
        alert: IslandShow.Alert?,
        expanded: String?,
        closed: String?,
        banner: IslandShow.Banner? = null,
    ): IslandShow {
        if (expanded != null) lives.firstOrNull { it.id == expanded }?.let { return IslandShow.Expanded(it) }
        if (banner != null && banner.open) return banner
        val first = lives.firstOrNull()
        if (first is Live.Note && first.note.kind == LiveKind.Ringing && first.id != closed) return IslandShow.Expanded(first)
        if (banner != null) return banner
        if (alert != null) return alert
        return first?.let { IslandShow.Compact(it) } ?: IslandShow.Hidden
    }

    /** "4:05", or "1:02:09" past an hour, for a time that counts up from or down to [clock]. */
    fun clockText(clock: Long, kind: LiveKind, now: Long): String {
        val ms = if (kind == LiveKind.Timer) clock - now else now - clock
        // a timer shows the second it is in (4:05 until it is 4:04), like the clock app
        val seconds = if (kind == LiveKind.Timer) (ms.coerceAtLeast(0) + 999) / 1000 else ms.coerceAtLeast(0) / 1000
        val h = seconds / 3600
        val m = seconds / 60 % 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}
