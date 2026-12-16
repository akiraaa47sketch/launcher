package io.github.akiraaa47sketch.launcher.island

import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.session.MediaSession
import android.os.Process
import android.service.notification.StatusBarNotification
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Which notifications the island shows, and what it takes from them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LiveNotificationsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val now = 1_765_843_620_000L

    private fun intent(name: String) =
        PendingIntent.getBroadcast(context, name.hashCode(), Intent(name), PendingIntent.FLAG_IMMUTABLE)

    private fun builder() = Notification.Builder(context, "test").setSmallIcon(Icon.createWithResource(context, android.R.drawable.ic_dialog_info))

    private fun read(n: Notification, pkg: String = "com.example.app") = LiveNotifications.read(context, "key", pkg, n, now)

    private fun action(title: String) = Notification.Action.Builder(null as Icon?, title, intent(title)).build()

    @Test
    fun aCallThatRingsAndAnsweredGoesOn() {
        val ana = Person.Builder().setName("Ana").build()
        val ringing = builder()
            .setStyle(Notification.CallStyle.forIncomingCall(ana, intent("decline"), intent("answer")))
            .setCategory(Notification.CATEGORY_CALL)
            .setFullScreenIntent(intent("screen"), true)
            .setContentIntent(intent("open"))
            .build()
        val note = read(ringing)!!
        assertEquals(LiveKind.Ringing, note.kind)
        assertEquals("Ana", note.title)
        assertEquals(listOf("Recusar" to ActionTone.Decline, "Atender" to ActionTone.Accept), note.actions.map { it.title to it.tone })
        assertEquals(intent("answer"), note.actions[1].intent)
        assertEquals(intent("open"), note.open)

        val going = builder()
            .setStyle(Notification.CallStyle.forOngoingCall(ana, intent("hang up")))
            .setCategory(Notification.CATEGORY_CALL)
            .setUsesChronometer(true)
            .setWhen(now - 42_000)
            .setOngoing(true)
            .build()
        val call = read(going)!!
        assertEquals(LiveKind.Call, call.kind)
        assertEquals(now - 42_000, call.clock)
        assertEquals(listOf("Desligar" to ActionTone.Decline), call.actions.map { it.title to it.tone })
    }

    @Test
    fun callsOfAppsWithoutTheCallStyle() {
        // WhatsApp and the like: a call notification that opens the whole screen
        val ringing = builder()
            .setCategory(Notification.CATEGORY_CALL)
            .setContentTitle("Bruno")
            .setContentText("Chamada de voz do WhatsApp")
            .setFullScreenIntent(intent("screen"), true)
            .addAction(action("Recusar"))
            .addAction(action("Atender"))
            .build()
        val note = read(ringing, "com.whatsapp")!!
        assertEquals(LiveKind.Ringing, note.kind)
        assertEquals("Bruno", note.title)
        assertEquals("Chamada de voz do WhatsApp", note.text)
        assertEquals(listOf(ActionTone.Decline, ActionTone.Accept), note.actions.map { it.tone })
        val going = builder().setCategory(Notification.CATEGORY_CALL).setContentTitle("Bruno").setOngoing(true)
            .addAction(action("Desligar")).build()
        assertEquals(LiveKind.Call, read(going, "com.whatsapp")!!.kind)
        // a call that went by isn't one
        assertNull(read(builder().setCategory(Notification.CATEGORY_CALL).setContentTitle("Bruno").build()))
    }

    @Test
    fun timersStopwatchesAndDirections() {
        val timer = builder()
            .setContentTitle("Macarrão")
            .setOngoing(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(now + 245_000)
            .addAction(action("Pausar"))
            .addAction(action("+1:00"))
            .build()
        val note = read(timer)!!
        assertEquals(LiveKind.Timer, note.kind)
        assertEquals("Macarrão", note.title)
        assertEquals(now + 245_000, note.clock)
        assertEquals(listOf("Pausar" to ActionTone.Plain, "+1:00" to ActionTone.Plain), note.actions.map { it.title to it.tone })
        assertNotNull(note.icon)

        val stopwatch = builder().setContentTitle("Corrida").setOngoing(true).setUsesChronometer(true).setWhen(now - 60_000).build()
        assertEquals(LiveKind.Stopwatch, read(stopwatch)!!.kind)

        val directions = builder()
            .setCategory("navigation")
            .setOngoing(true)
            .setContentTitle("200 m")
            .setContentText("Vire à direita na Rua XV de Novembro")
            .build()
        val turn = read(directions, "com.google.android.apps.maps")!!
        assertEquals(LiveKind.Navigation, turn.kind)
        assertEquals("200 m", turn.title)
        assertNull(turn.clock)
    }

    @Test
    fun everythingElseIsLeftAlone() {
        // a message
        assertNull(read(builder().setContentTitle("Ana").setContentText("Oi!").build()))
        // something that stays but has no time (a download, a VPN)
        assertNull(read(builder().setContentTitle("Baixando").setOngoing(true).build()))
        // music has its own place in the island
        val session = MediaSession(context, "test")
        val music = builder()
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken))
            .setOngoing(true)
            .setUsesChronometer(true)
            .build()
        assertNull(read(music))
        session.release()
        // a summary of a group, and the launcher's own notifications
        val summary = builder().setOngoing(true).setUsesChronometer(true).setGroup("g").setGroupSummary(true).build()
        assertNull(read(summary))
        val own = builder().setOngoing(true).setUsesChronometer(true).build()
        assertNull(read(own, context.packageName))
    }

    @Test
    fun replyButtonsStayInTheNotificationAndTheButtonsAreAtMostThree() {
        val reply = Notification.Action.Builder(null as Icon?, "Responder", intent("reply"))
            .addRemoteInput(android.app.RemoteInput.Builder("text").build())
            .build()
        val n = builder()
            .setCategory(Notification.CATEGORY_CALL)
            .setContentTitle("Bruno")
            .setFullScreenIntent(intent("screen"), true)
            .addAction(reply)
            .addAction(action("Recusar"))
            .addAction(action("recusar"))
            .addAction(action("Lembrar depois"))
            .addAction(action("Atender"))
            .build()
        val note = read(n)!!
        assertEquals(listOf("Recusar", "Lembrar depois", "Atender"), note.actions.map { it.title })
        assertEquals(ActionTone.Plain, LiveNotifications.tone("Lembrar depois"))
        assertEquals(ActionTone.Decline, LiveNotifications.tone("Hang up"))
        assertEquals(ActionTone.Accept, LiveNotifications.tone("ATENDER"))
    }

    @Test
    fun theListenerConnectsAndGoes() {
        LiveNotifications.reset(context, emptyList())
        assertTrue(LiveNotifications.connected.value)
        assertTrue(LiveNotifications.notes.value.isEmpty())
        LiveNotifications.clear()
        assertFalse(LiveNotifications.connected.value)
    }

    @Suppress("DEPRECATION")
    private fun posted(n: Notification, id: Int, pkg: String = "com.whatsapp"): StatusBarNotification {
        val sbn = StatusBarNotification(pkg, pkg, id, null, 0, 0, 0, n, Process.myUserHandle(), now)
        LiveNotifications.posted(context, sbn)
        return sbn
    }

    @Test
    fun messagesAreToldOnceAndMarkTheirAppsIcon() {
        LiveNotifications.reset(context, emptyList())
        val reply = Notification.Action.Builder(null as Icon?, "Responder", intent("reply"))
            .addRemoteInput(RemoteInput.Builder("text").setLabel("Responder").build())
            .build()
        val chat = builder()
            .setContentTitle("Ana")
            .setContentText("Chego em 10 minutos")
            .setContentIntent(intent("chat"))
            .setAutoCancel(true)
            .addAction(action("Marcar como lida"))
            .addAction(reply)
            .build()
        val first = posted(chat, id = 7)
        val notice = LiveNotifications.notice.value!!
        assertEquals(first.key, notice.key)
        assertEquals("Ana", notice.title)
        assertEquals("Chego em 10 minutos", notice.text)
        // the answer first
        assertEquals(listOf("Responder", "Marcar como lida"), notice.actions.map { it.title })
        assertTrue(notice.actions[0].replies)
        assertTrue(notice.autoCancel)
        assertTrue(notice.clearable)
        assertEquals(intent("chat"), notice.open)
        // a mark on the app's icon
        assertEquals(mapOf("com.whatsapp" to 1), LiveNotifications.badges.value)

        // the same again isn't news
        posted(chat, id = 7)
        assertEquals(notice.serial, LiveNotifications.notice.value!!.serial)
        assertEquals(mapOf("com.whatsapp" to 1), LiveNotifications.badges.value)
        // another chat is, and makes two
        posted(builder().setContentTitle("Bruno").setContentText("Oi").build(), id = 8)
        assertEquals("Bruno", LiveNotifications.notice.value!!.title)
        assertTrue(LiveNotifications.notice.value!!.serial > notice.serial)
        assertEquals(mapOf("com.whatsapp" to 2), LiveNotifications.badges.value)
        // read: one again
        LiveNotifications.removed(first.key)
        assertEquals(mapOf("com.whatsapp" to 1), LiveNotifications.badges.value)

        // things going on and the launcher's own make no mark; a count given by the app is kept
        posted(builder().setOngoing(true).setContentTitle("Baixando").build(), id = 9, pkg = "com.android.providers.downloads")
        posted(builder().setContentTitle("Ilha").build(), id = 10, pkg = context.packageName)
        posted(builder().setContentTitle("3 e-mails").setNumber(3).build(), id = 11, pkg = "com.google.android.gm")
        assertEquals(mapOf("com.whatsapp" to 1, "com.google.android.gm" to 3), LiveNotifications.badges.value)
        LiveNotifications.clear()
        assertTrue(LiveNotifications.badges.value.isEmpty())
        assertNull(LiveNotifications.notice.value)
    }

    @Test
    fun anAnswerTypedInTheIslandGoesToTheApp() {
        LiveNotifications.reset(context, emptyList())
        val sent = PendingIntent.getBroadcast(context, 1, Intent("answer"), PendingIntent.FLAG_MUTABLE)
        val reply = Notification.Action.Builder(null as Icon?, "Responder", sent)
            .addRemoteInput(RemoteInput.Builder("text").setLabel("Responder").build())
            .build()
        val chat = builder().setContentTitle("Ana").setContentText("Chego em 10 minutos").addAction(reply).build()
        posted(chat, id = 7)
        val notice = LiveNotifications.notice.value!!
        assertTrue(LiveNotifications.reply(context, notice, notice.actions[0], "Já vou"))
        val broadcast = shadowOf(context as Application).broadcastIntents.last { it.action == "answer" }
        assertEquals("Já vou", RemoteInput.getResultsFromIntent(broadcast)?.getCharSequence("text")?.toString())
        // the chat with the answer added isn't news
        val serial = LiveNotifications.notice.value!!.serial
        posted(builder().setContentTitle("Ana").setContentText("Você: Já vou").addAction(reply).build(), id = 7)
        assertEquals(serial, LiveNotifications.notice.value!!.serial)
        // a button that doesn't answer can't
        assertFalse(LiveNotifications.reply(context, notice, LiveAction("Marcar como lida", ActionTone.Plain, intent("read")), "x"))
    }
}
