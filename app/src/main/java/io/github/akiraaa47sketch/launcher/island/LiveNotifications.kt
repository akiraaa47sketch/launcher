package io.github.akiraaa47sketch.launcher.island

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * What the island and the icons learn from the notifications, fed by the notification
 * listener (the access the music card already asks for):
 * - the ones that last (calls, directions, timers, stopwatches), shown while they last;
 * - the ones that come and go (messages, e-mails…), told once when they come;
 * - which apps have notifications, for the marks on their icons.
 */
object LiveNotifications {

    private val byKey = LinkedHashMap<String, LiveNote>()
    private val _notes = MutableStateFlow<List<LiveNote>>(emptyList())
    val notes: StateFlow<List<LiveNote>> = _notes.asStateFlow()

    private val _connected = MutableStateFlow(false)

    /** Whether the notification listener is connected (the user gave the access). */
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _notice = MutableStateFlow<Notice?>(null)

    /** The last notification worth telling (null once it has gone). */
    val notice: StateFlow<Notice?> = _notice.asStateFlow()
    private var serial = 0L

    /** What each notification said when it was last seen: the same again isn't news. */
    private val told = HashMap<String, String>()

    /** When the user answered a notification from the island: its update isn't news. */
    private val answered = HashMap<String, Long>()

    private class Badge(val pkg: String, val count: Int, val summary: Boolean)
    private val badgeByKey = HashMap<String, Badge>()
    private val _badges = MutableStateFlow<Map<String, Int>>(emptyMap())

    /** The apps with notifications, and how many (for the marks on their icons). */
    val badges: StateFlow<Map<String, Int>> = _badges.asStateFlow()

    private var listener: WeakReference<NotificationListenerService>? = null

    private val shadeByKey = HashMap<String, Notice>()
    private val _shade = MutableStateFlow<List<Notice>>(emptyList())

    /**
     * The notifications as the launcher's notification center lists them: the ones that
     * come and go (messages, e-mails, reminders, downloads done…), newest first.
     */
    val shade: StateFlow<List<Notice>> = _shade.asStateFlow()

    /** Every notification at once, when the listener connects. */
    @MainThread
    fun reset(context: Context, all: List<StatusBarNotification>, ranking: NotificationListenerService.RankingMap? = null) {
        _connected.value = true
        if (context is NotificationListenerService) listener = WeakReference(context)
        byKey.clear()
        told.clear()
        badgeByKey.clear()
        shadeByKey.clear()
        for (sbn in all) {
            val note = read(context, sbn)
            val listed = readNotice(context, sbn, all = true)
            if (listed != null) shadeByKey[sbn.key] = listed
            if (note != null) byKey[sbn.key] = note else listed?.takeIf { isNews(sbn) }?.let { told[sbn.key] = said(it) }
            badge(context, sbn, ranking)
        }
        publish()
        publishBadges()
        publishShade()
    }

    @MainThread
    fun posted(context: Context, sbn: StatusBarNotification, ranking: NotificationListenerService.RankingMap? = null) {
        val note = read(context, sbn)
        val changed = if (note != null) {
            byKey[sbn.key] = note
            true
        } else {
            byKey.remove(sbn.key) != null
        }
        if (changed) publish()
        if (badge(context, sbn, ranking)) publishBadges()
        // read once: the notification center lists it, the island may tell it
        val listed = readNotice(context, sbn, all = true)
        if (listed != null) {
            shadeByKey[sbn.key] = listed
            publishShade()
        } else if (shadeByKey.remove(sbn.key) != null) {
            publishShade()
        }
        if (note == null) tell(sbn, ranking, listed?.takeIf { isNews(sbn) })
    }

    @MainThread
    fun removed(key: String) {
        if (byKey.remove(key) != null) publish()
        if (badgeByKey.remove(key) != null) publishBadges()
        if (shadeByKey.remove(key) != null) publishShade()
        told.remove(key)
        answered.remove(key)
        if (_notice.value?.key == key) _notice.value = null
    }

    /** The listener disconnected: the notifications aren't known any more. */
    @MainThread
    fun clear() {
        _connected.value = false
        listener = null
        byKey.clear()
        told.clear()
        answered.clear()
        badgeByKey.clear()
        shadeByKey.clear()
        _notice.value = null
        publish()
        publishBadges()
        publishShade()
    }

    private fun publishShade() {
        _shade.value = shadeByKey.values.sortedByDescending { it.postedAt }
    }

    private fun publish() {
        _notes.value = byKey.values.toList()
    }

    private fun publishBadges() {
        val counts = HashMap<String, Int>()
        val summaries = HashSet<String>()
        for (b in badgeByKey.values) {
            if (b.summary) summaries += b.pkg else counts[b.pkg] = (counts[b.pkg] ?: 0) + b.count
        }
        // an app that only left the summary of its group still has something
        for (pkg in summaries) if (pkg !in counts) counts[pkg] = 1
        if (counts != _badges.value) _badges.value = counts
    }

    /** Takes in what [sbn] adds to the mark of its app; true if that changed. */
    private fun badge(context: Context, sbn: StatusBarNotification, ranking: NotificationListenerService.RankingMap?): Boolean {
        val n = sbn.notification
        val shown = n != null && sbn.packageName != context.packageName &&
            n.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) == 0 &&
            n.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) != true &&
            canShowBadge(sbn.key, ranking)
        val badge = if (shown) {
            Badge(sbn.packageName, n!!.number.takeIf { it > 0 } ?: 1, n.flags and Notification.FLAG_GROUP_SUMMARY != 0)
        } else {
            null
        }
        val before = badgeByKey[sbn.key]
        if (badge == null) return badgeByKey.remove(sbn.key) != null
        badgeByKey[sbn.key] = badge
        return before == null || before.count != badge.count || before.summary != badge.summary || before.pkg != badge.pkg
    }

    private fun canShowBadge(key: String, ranking: NotificationListenerService.RankingMap?): Boolean {
        val r = NotificationListenerService.Ranking()
        if (ranking == null || !ranking.getRanking(key, r)) return true
        return r.canShowBadge()
    }

    /** Tells a notification that comes (a message…), unless it is old news or quiet. [notice]: as the island tells it. */
    private fun tell(sbn: StatusBarNotification, ranking: NotificationListenerService.RankingMap?, notice: Notice?) {
        val n = sbn.notification ?: return
        if (notice == null) {
            told.remove(sbn.key)
            return
        }
        val said = said(notice)
        val before = told.put(sbn.key, said)
        // the same again, or an update that asks to be quiet
        if (before == said) return
        if (before != null && n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0) return
        // the user's own answer, added to the chat
        if (lastMessageIsMine(n.extras ?: Bundle.EMPTY)) return
        val answeredAt = answered[sbn.key]
        if (answeredAt != null && SystemClock.elapsedRealtime() - answeredAt < ANSWERED_QUIET_MS) return
        if (!alerts(sbn.key, ranking)) return
        _notice.value = notice.copy(serial = ++serial)
    }

    private fun said(notice: Notice) = notice.title + "\n" + notice.text

    /** Whether the phone would make itself heard for it (not silent, not held back by Do Not Disturb). */
    private fun alerts(key: String, ranking: NotificationListenerService.RankingMap?): Boolean {
        val r = NotificationListenerService.Ranking()
        if (ranking == null || !ranking.getRanking(key, r)) return true
        if (!r.matchesInterruptionFilter()) return false
        if (Build.VERSION.SDK_INT >= 28 && r.isSuspended) return false
        return r.importance >= NotificationManager.IMPORTANCE_DEFAULT
    }

    /** Clears a notification (as a swipe in the notifications would). */
    fun cancel(key: String) {
        listener?.get()?.let { runCatching { it.cancelNotification(key) } }
    }

    /** Clears every notification that can be cleared ("Clear all" of the notifications). */
    fun cancelAll() {
        listener?.get()?.let { runCatching { it.cancelAllNotifications() } }
    }

    /** The notification listener (to ask for Do Not Disturb), while connected. */
    internal val service: NotificationListenerService? get() = listener?.get()

    /**
     * Sends [text] as the answer of [action] (a Reply button), as the notifications would.
     * @return whether it went.
     */
    fun reply(context: Context, notice: Notice, action: LiveAction, text: String): Boolean {
        val intent = action.intent ?: return false
        val inputs = action.inputs.toTypedArray()
        if (inputs.isEmpty()) return false
        val results = Bundle()
        for (input in inputs) results.putCharSequence(input.resultKey, text)
        val fill = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        RemoteInput.addResultsToIntent(inputs, fill, results)
        if (Build.VERSION.SDK_INT >= 28) RemoteInput.setResultsSource(fill, RemoteInput.SOURCE_FREE_FORM_INPUT)
        val sent = runCatching { intent.send(context, 0, fill) }.isSuccess
        if (sent) answered[notice.key] = SystemClock.elapsedRealtime()
        return sent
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
     * Whether a notification is news the island may tell: not a quiet one (progress,
     * services, calls, timers…). See [readNotice].
     */
    private fun isNews(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification ?: return false
        val extras = n.extras ?: Bundle.EMPTY
        if (n.category in QUIET) return false
        if (extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)) return false
        return !(extras.getInt(Notification.EXTRA_PROGRESS_MAX) > 0 || extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE))
    }

    /**
     * A notification that comes and goes (a message, an e-mail, a reminder), as the island
     * tells it; null for the ones that last, quiet ones (progress, services) and music.
     * With [all], also the quiet ones that come and go (for the notification center).
     */
    fun readNotice(context: Context, sbn: StatusBarNotification, all: Boolean = false): Notice? {
        val n = sbn.notification ?: return null
        val pkg = sbn.packageName
        if (pkg == context.packageName) return null
        val lasting = Notification.FLAG_GROUP_SUMMARY or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE
        if (n.flags and lasting != 0) return null
        val extras = n.extras ?: Bundle.EMPTY
        if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return null
        if (!all && !isNews(sbn)) return null

        val messages = messages(extras)
        val conversation = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        val title = (conversation ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG) ?: extras.getCharSequence(Notification.EXTRA_TITLE))
            ?.toString()?.trim().orEmpty()
        val text = if (messages.isNotEmpty()) {
            // in a group, who said what
            messages.takeLast(MESSAGES).joinToString("\n") { (who, what) ->
                if (conversation != null && !who.isNullOrBlank()) "$who: $what" else what
            }
        } else {
            (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
                ?.toString()?.trim().orEmpty()
        }
        if (title.isEmpty() && text.isEmpty()) return null
        val (app, icon) = appOf(context, pkg)
        val picture = (n.getLargeIcon() ?: lastSenderIcon(extras))?.let { load(context, it, PICTURE_PX) }
        val actions = n.actions.orEmpty().mapNotNull { a ->
            val label = a.title?.toString()?.trim().orEmpty()
            if (label.isEmpty() || a.actionIntent == null) return@mapNotNull null
            val all = a.remoteInputs.orEmpty()
            val typed = all.filter { it.allowFreeFormInput }
            // only choices to pick from: that stays in the notification
            if (all.isNotEmpty() && typed.isEmpty()) return@mapNotNull null
            LiveAction(label, ActionTone.Plain, a.actionIntent, typed)
        }.sortedByDescending { it.replies }.let(::distinct).take(2)
        return Notice(
            key = sbn.key,
            packageName = pkg,
            app = app,
            title = title.ifEmpty { app },
            text = text,
            picture = picture,
            icon = icon,
            actions = actions,
            open = n.contentIntent,
            clearable = sbn.isClearable,
            autoCancel = n.flags and Notification.FLAG_AUTO_CANCEL != 0,
            postedAt = sbn.postTime,
            channel = if (Build.VERSION.SDK_INT >= 26) n.channelId else null,
        )
    }

    /** The messages of a chat (MessagingStyle): who (null: the user) and what. */
    private fun messages(extras: Bundle): List<Pair<String?, String>> = messageBundles(extras).mapNotNull { b ->
        val text = b.getCharSequence("text")?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val who = b.getCharSequence("sender")?.toString() ?: senderName(b)
        who to text
    }

    private fun lastMessageIsMine(extras: Bundle): Boolean {
        val last = messageBundles(extras).lastOrNull() ?: return false
        return last.getCharSequence("sender") == null && (Build.VERSION.SDK_INT < 28 || senderPerson(last) == null)
    }

    private fun lastSenderIcon(extras: Bundle): Icon? =
        if (Build.VERSION.SDK_INT >= 28) messageBundles(extras).lastOrNull()?.let { senderPerson(it)?.icon } else null

    private fun senderName(message: Bundle): String? =
        if (Build.VERSION.SDK_INT >= 28) senderPerson(message)?.name?.toString() else null

    @Suppress("DEPRECATION")
    private fun messageBundles(extras: Bundle): List<Bundle> = runCatching {
        val raw: Array<out Parcelable>? = if (Build.VERSION.SDK_INT >= 33) {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Parcelable::class.java)
        } else {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        }
        raw.orEmpty().filterIsInstance<Bundle>()
    }.getOrDefault(emptyList())

    /** Who sent a message, as a person (Android 9 and later). */
    @RequiresApi(28)
    @Suppress("DEPRECATION")
    private fun senderPerson(message: Bundle): Person? = runCatching {
        if (Build.VERSION.SDK_INT >= 33) message.getParcelable("sender_person", Person::class.java) else message.getParcelable("sender_person")
    }.getOrNull()

    private val apps = LruCache<String, Pair<String, ImageBitmap?>>(32)

    /** The name and the icon (in colour) of an app. */
    private fun appOf(context: Context, pkg: String): Pair<String, ImageBitmap?> {
        apps.get(pkg)?.let { return it }
        val pm = context.packageManager
        val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
        val label = info?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() } ?: pkg
        val icon = info?.let { runCatching { small(pm.getApplicationIcon(it), APP_ICON_PX).asImageBitmap() }.getOrNull() }
        return (label to icon).also { apps.put(pkg, it) }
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
    private const val APP_ICON_PX = 96

    /** The last messages of a chat that the island shows. */
    private const val MESSAGES = 4

    /** After an answer from the island, the chat's update (with the answer) isn't news for this long. */
    private const val ANSWERED_QUIET_MS = 15_000L

    /** Notifications that aren't news: calls, music, progress, services, directions… */
    private val QUIET = setOf(
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_TRANSPORT,
        Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SERVICE,
        Notification.CATEGORY_SYSTEM,
        Notification.CATEGORY_STATUS,
        Notification.CATEGORY_ALARM,
        "navigation",
        "stopwatch",
        "location_sharing",
    )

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
