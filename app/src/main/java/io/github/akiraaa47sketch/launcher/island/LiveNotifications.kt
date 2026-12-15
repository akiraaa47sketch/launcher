package io.github.akiraaa47sketch.launcher.island

import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.service.notification.StatusBarNotification
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The notifications that last and that the island shows: calls, directions, timers and
 * stopwatches. Fed by the notification listener (the access the music card already asks
 * for); everything else is left alone.
 */
object LiveNotifications {

    private val byKey = LinkedHashMap<String, LiveNote>()
    private val _notes = MutableStateFlow<List<LiveNote>>(emptyList())
    val notes: StateFlow<List<LiveNote>> = _notes.asStateFlow()

    private val _connected = MutableStateFlow(false)

    /** Whether the notification listener is connected (the user gave the access). */
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    /** Every notification at once, when the listener connects. */
    @MainThread
    fun reset(context: Context, all: List<StatusBarNotification>) {
        _connected.value = true
        byKey.clear()
        for (sbn in all) read(context, sbn)?.let { byKey[sbn.key] = it }
        publish()
    }

    @MainThread
    fun posted(context: Context, sbn: StatusBarNotification) {
        val note = read(context, sbn)
        when {
            note != null -> byKey[sbn.key] = note
            byKey.remove(sbn.key) == null -> return
        }
        publish()
    }

    @MainThread
    fun removed(key: String) {
        if (byKey.remove(key) != null) publish()
    }

    /** The listener disconnected: the notifications aren't known any more. */
    @MainThread
    fun clear() {
        _connected.value = false
        byKey.clear()
        publish()
    }

    private fun publish() {
        _notes.value = byKey.values.toList()
    }

    fun read(context: Context, sbn: StatusBarNotification): LiveNote? =
        read(context, sbn.key, sbn.packageName, sbn.notification, sbn.postTime)

    /** The island's view of one notification, or null if it isn't one that lasts. */
    fun read(context: Context, key: String, pkg: String, n: Notification?, postedAt: Long): LiveNote? {
        if (n == null || pkg == context.packageName) return null
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val extras = n.extras ?: Bundle.EMPTY
        // music has its own place in the island
        if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return null
        val ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0
        val chronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
        val countDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN)
        val call = if (Build.VERSION.SDK_INT >= 31 && n.category == Notification.CATEGORY_CALL) CallStyleExtras.read(extras) else null
        val kind = when {
            n.category == Notification.CATEGORY_CALL -> when {
                call?.type == CALL_TYPE_INCOMING -> LiveKind.Ringing
                call?.type == CALL_TYPE_ONGOING || call?.type == CALL_TYPE_SCREENING -> LiveKind.Call
                chronometer -> LiveKind.Call
                n.fullScreenIntent != null -> LiveKind.Ringing
                ongoing -> LiveKind.Call
                else -> return null
            }
            !ongoing -> return null
            n.category == CATEGORY_NAVIGATION -> LiveKind.Navigation
            chronometer -> if (countDown) LiveKind.Timer else LiveKind.Stopwatch
            n.category == CATEGORY_STOPWATCH -> LiveKind.Stopwatch
            else -> return null
        }

        val title = (extras.getCharSequence(Notification.EXTRA_TITLE) ?: call?.name)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_TEXT) ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT))
            ?.toString()?.trim().orEmpty()
        val picture = (call?.photo ?: n.getLargeIcon())?.let { load(context, it, PICTURE_PX) }
        val icon = n.smallIcon?.let { load(context, it, ICON_PX) }

        val actions = buildList {
            call?.decline?.let { add(LiveAction("Recusar", ActionTone.Decline, it)) }
            call?.hangUp?.let { add(LiveAction("Desligar", ActionTone.Decline, it)) }
            call?.answer?.let { add(LiveAction("Atender", ActionTone.Accept, it)) }
            n.actions?.forEach { action ->
                // a reply needs typing: that stays in the notification
                if (!action.remoteInputs.isNullOrEmpty()) return@forEach
                val label = action.title?.toString()?.trim().orEmpty()
                if (label.isNotEmpty()) add(LiveAction(label, tone(label), action.actionIntent))
            }
        }.let(::distinct).take(3)

        return LiveNote(
            key = key,
            packageName = pkg,
            kind = kind,
            title = title,
            text = text,
            picture = picture,
            icon = icon,
            color = n.color,
            clock = n.`when`.takeIf { chronometer && it > 0 },
            actions = actions,
            open = n.contentIntent,
            postedAt = postedAt,
        )
    }

    /**
     * One button per thing it does: a call's buttons also come in its list of buttons
     * (in the phone's language), and some apps repeat a button.
     */
    private fun distinct(actions: List<LiveAction>): List<LiveAction> {
        val intents = HashSet<PendingIntent>()
        val titles = HashSet<String>()
        return actions.filter { a -> (a.intent == null || intents.add(a.intent)) && titles.add(a.title.lowercase()) }
    }

    /** Red for the buttons that end or refuse a call, green for the one that answers. */
    internal fun tone(label: String): ActionTone {
        val l = label.lowercase()
        return when {
            DECLINE.any { it in l } -> ActionTone.Decline
            ACCEPT.any { it in l } -> ActionTone.Accept
            else -> ActionTone.Plain
        }
    }

    private fun load(context: Context, icon: Icon, maxPx: Int): ImageBitmap? = runCatching {
        icon.loadDrawable(context)?.let { small(it, maxPx) }?.asImageBitmap()
    }.getOrNull()

    /** A drawable as a small bitmap, keeping its shape. */
    private fun small(d: Drawable, maxPx: Int): Bitmap {
        val w = d.intrinsicWidth.takeIf { it > 0 } ?: maxPx
        val h = d.intrinsicHeight.takeIf { it > 0 } ?: maxPx
        val scale = maxPx.toFloat() / max(w, h)
        return d.toBitmap(max(1, (w * scale).roundToInt()), max(1, (h * scale).roundToInt()), Bitmap.Config.ARGB_8888)
    }

    private val DECLINE = listOf("recusar", "desligar", "encerrar", "rejeitar", "decline", "hang up", "end call", "reject")
    private val ACCEPT = listOf("atender", "aceitar", "answer", "accept")

    private const val PICTURE_PX = 120
    private const val ICON_PX = 72

    // Notification.CallStyle.CALL_TYPE_* and the categories added in Android 12
    private const val CALL_TYPE_INCOMING = 1
    private const val CALL_TYPE_ONGOING = 2
    private const val CALL_TYPE_SCREENING = 3
    private const val CATEGORY_NAVIGATION = "navigation"
    private const val CATEGORY_STOPWATCH = "stopwatch"
}

/** What a call notification of Android 12 and later (Notification.CallStyle) carries. */
private class CallInfo(
    val type: Int,
    val name: CharSequence?,
    val photo: Icon?,
    val decline: PendingIntent?,
    val hangUp: PendingIntent?,
    val answer: PendingIntent?,
)

@RequiresApi(31)
private object CallStyleExtras {
    /** Notification.EXTRA_CALL_TYPE: set since Android 12, public since Android 14. */
    private const val EXTRA_CALL_TYPE = "android.callType"

    fun read(extras: Bundle): CallInfo {
        val person = parcel(extras, Notification.EXTRA_CALL_PERSON, Person::class.java)
        return CallInfo(
            type = extras.getInt(EXTRA_CALL_TYPE, 0),
            name = person?.name,
            photo = person?.icon,
            decline = parcel(extras, Notification.EXTRA_DECLINE_INTENT, PendingIntent::class.java),
            hangUp = parcel(extras, Notification.EXTRA_HANG_UP_INTENT, PendingIntent::class.java),
            answer = parcel(extras, Notification.EXTRA_ANSWER_INTENT, PendingIntent::class.java),
        )
    }

    @Suppress("DEPRECATION")
    private fun <T : Parcelable> parcel(extras: Bundle, name: String, type: Class<T>): T? = runCatching {
        if (Build.VERSION.SDK_INT >= 33) extras.getParcelable(name, type) else type.cast(extras.getParcelable(name))
    }.getOrNull()
}
