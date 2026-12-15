package io.github.akiraaa47sketch.launcher

import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.island.ActionTone
import io.github.akiraaa47sketch.launcher.island.IslandAlert
import io.github.akiraaa47sketch.launcher.island.IslandShow
import io.github.akiraaa47sketch.launcher.island.Live
import io.github.akiraaa47sketch.launcher.island.LiveAction
import io.github.akiraaa47sketch.launcher.island.LiveKind
import io.github.akiraaa47sketch.launcher.island.LiveNote
import io.github.akiraaa47sketch.launcher.island.RingerMode
import io.github.akiraaa47sketch.launcher.ui.island.Island
import io.github.akiraaa47sketch.launcher.ui.island.IslandActions
import io.github.akiraaa47sketch.launcher.ui.island.IslandGeometry
import io.github.akiraaa47sketch.launcher.ui.island.IslandSizes
import io.github.akiraaa47sketch.launcher.ui.island.LocalIslandClock
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.battery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.roundToInt

/** The island around the camera, in each of its shapes, over the top of a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class IslandScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val density get() = compose.activity.resources.displayMetrics.density
    private val geometry by lazy {
        val w = compose.activity.resources.displayMetrics.widthPixels
        IslandGeometry(screenWidth = w, centerX = w / 2, centerY = (17 * density).roundToInt(), hole = (14 * density).roundToInt())
    }
    private val sizes by lazy { IslandSizes(geometry, density) }

    /** A fixed clock for the times of calls and timers. */
    private val now = 1_765_843_620_000L

    private val media = MediaState(
        hasAccess = true,
        active = true,
        title = "My Own Summer",
        artist = "Deftones",
        art = FakeIcons.albumArt(),
        isPlaying = true,
        position = 58_000,
        duration = 214_000,
        packageName = "com.spotify.music",
    )

    private var show by mutableStateOf<IslandShow>(IslandShow.Hidden)
    private val events = mutableListOf<String>()
    private val windows = mutableListOf<IntSize>()
    private var gone = 0

    private val actions = object : IslandActions {
        override fun open(show: IslandShow) { events += "open" }
        override fun expand(live: Live) { events += "expand:${live.id}" }
        override fun collapse() { events += "collapse" }
        override fun playPause() { events += "playPause" }
        override fun next() { events += "next" }
        override fun previous() { events += "previous" }
        override fun output() { events += "output" }
        override fun action(note: LiveNote, action: LiveAction) { events += "action:${action.title}" }
    }

    private fun start() {
        compose.setContent {
            CompositionLocalProvider(LocalIslandClock provides { now }) {
                Box(Modifier.fillMaxSize()) {
                    PhoneTop()
                    Island(
                        show = show,
                        geometry = geometry,
                        actions = actions,
                        onWindow = { windows += it },
                        onGone = { gone++ },
                    )
                    Lens()
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(100)
    }

    private fun set(next: IslandShow) = compose.runOnUiThread {
        show = next
        Snapshot.sendApplyNotifications()
    }

    private fun showing(next: IslandShow, settle: Long = 1400) {
        set(next)
        compose.mainClock.advanceTimeBy(settle)
    }

    private fun capture(name: String) = compose.onRoot().captureRoboImage("screenshots/$name.png")

    /** The wallpaper and the status bar of a phone, under the island. */
    @Composable
    private fun PhoneTop() {
        val wallpaper = BitmapFactory.decodeResource(
            compose.activity.resources,
            R.drawable.wallpaper_default,
            BitmapFactory.Options().apply { inScaled = false },
        ).asImageBitmap()
        Image(wallpaper, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        val text = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Box(Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 22.dp)) {
            BasicText("21:47", Modifier.align(Alignment.CenterStart), style = text)
            Canvas(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.1f).height(18.dp)) {
                battery(Color.White, 0.78f)
            }
        }
    }

    /** The front camera, over everything (it is in the glass of the screen). */
    @Composable
    private fun Lens() {
        val d = LocalDensity.current
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(geometry.centerX.toFloat(), geometry.centerY.toFloat())
            val r = geometry.hole / 2f
            drawCircle(Color(0xFF050507), r, c)
            drawCircle(Color(0xFF1C2230), r * 0.55f, c, style = Stroke(with(d) { 1.2.dp.toPx() }))
            drawCircle(Color(0x553C5A8C), r * 0.18f, c + Offset(-r * 0.22f, -r * 0.22f))
        }
    }

    private fun near(expected: Float, actual: Float, tolerance: Float = 2f * density) =
        assertTrue("expected $expected, was $actual", abs(expected - actual) <= tolerance)

    @Test
    fun music() {
        start()
        showing(IslandShow.Compact(Live.Music(media)))
        capture("island_music")
        val island = compose.onNodeWithContentDescription("Ilha: tocando My Own Summer, Deftones")
        val bounds = island.fetchSemanticsNode().boundsInRoot
        // a pill around the camera, 176 dp wide
        near(176 * density, bounds.width)
        near(sizes.height, bounds.height)
        near(geometry.centerX.toFloat(), bounds.center.x)
        near(geometry.centerY.toFloat(), bounds.center.y)
        // a long press opens it
        island.performTouchInput { longClick() }
        assertEquals(listOf("expand:music"), events)

        // halfway through the spring, then open
        set(IslandShow.Expanded(Live.Music(media)))
        compose.mainClock.advanceTimeBy(110)
        capture("island_music_opening")
        compose.mainClock.advanceTimeBy(1400)
        capture("island_music_open")
        val open = compose.onNodeWithContentDescription("Ilha: tocando My Own Summer, Deftones, aberta").fetchSemanticsNode().boundsInRoot
        near(sizes.wide, open.width)
        near(188 * density, open.height)
        compose.onNodeWithText("0:58").assertExists()
        compose.onNodeWithText("-2:36").assertExists()
        compose.onNodeWithContentDescription("Próxima").performClick()
        compose.onNodeWithContentDescription("Pausar").performClick()
        assertEquals(listOf("expand:music", "next", "playPause"), events)
        // swiping up closes it
        compose.onNodeWithContentDescription("Ilha: tocando My Own Summer, Deftones, aberta").performTouchInput { swipeUp() }
        assertEquals("collapse", events.last())
        // the window grew before the island did, and fits it when it settles
        val last = windows.last()
        assertEquals(IntSize(sizes.wide.roundToInt(), (sizes.top + 188 * density).roundToInt()), last)

        // paused: the bars lie down; then it goes back into the camera
        showing(IslandShow.Compact(Live.Music(media.copy(isPlaying = false))))
        capture("island_music_paused")
        val before = gone
        showing(IslandShow.Hidden)
        assertEquals(before + 1, gone)
        capture("island_hidden")
    }

    @Test
    fun callsTimersAndDirections() {
        start()
        val ringing = LiveNote(
            key = "call", packageName = "com.android.dialer", kind = LiveKind.Ringing, title = "Ana Souza",
            actions = listOf(LiveAction("Recusar", ActionTone.Decline, null), LiveAction("Atender", ActionTone.Accept, null)),
        )
        showing(IslandShow.Expanded(Live.Note(ringing)))
        capture("island_ringing")
        compose.onNodeWithText("Chamada recebida").assertExists()
        compose.onNodeWithText("Atender").performClick()
        assertEquals(listOf("action:Atender"), events)

        val call = ringing.copy(kind = LiveKind.Call, clock = now - 42_000, actions = listOf(LiveAction("Desligar", ActionTone.Decline, null)))
        showing(IslandShow.Compact(Live.Note(call)))
        capture("island_call")
        compose.onNodeWithText("0:42").assertExists()

        val timer = LiveNote(
            key = "timer", packageName = "com.google.android.deskclock", kind = LiveKind.Timer, title = "Timer",
            text = "Macarrão", clock = now + 245_000,
            actions = listOf(LiveAction("Pausar", ActionTone.Plain, null), LiveAction("+1:00", ActionTone.Plain, null)),
        )
        showing(IslandShow.Compact(Live.Note(timer)))
        capture("island_timer")
        compose.onNodeWithText("4:05").assertExists()
        showing(IslandShow.Expanded(Live.Note(timer)))
        capture("island_timer_open")
        compose.onNodeWithText("Macarrão").assertExists()

        val directions = LiveNote(
            key = "maps", packageName = "com.google.android.apps.maps", kind = LiveKind.Navigation,
            title = "200 m", text = "Vire à direita na Rua Sete",
        )
        showing(IslandShow.Compact(Live.Note(directions)))
        capture("island_directions")
        compose.onNodeWithText("200 m").assertExists()
    }

    @Test
    fun alerts() {
        start()
        showing(IslandShow.Alert(IslandAlert.Charging(76), 1))
        capture("island_charging")
        compose.onNodeWithText("Carregando").assertExists()
        compose.onNodeWithText("76%").assertExists()
        val bounds = compose.onNodeWithContentDescription("Ilha: carregando, 76%").fetchSemanticsNode().boundsInRoot
        near(286 * density, bounds.width)

        showing(IslandShow.Alert(IslandAlert.Ringer(RingerMode.Silent), 2))
        capture("island_silent")
        compose.onNodeWithText("Silencioso").assertExists()

        showing(IslandShow.Alert(IslandAlert.Ringer(RingerMode.Vibrate), 3))
        capture("island_vibrate")

        showing(IslandShow.Alert(IslandAlert.Headphones("Galaxy Buds2 Pro", wired = false), 4))
        capture("island_headphones")
        compose.onNodeWithText("Conectado").assertExists()
        // a tap on an alert
        compose.onNodeWithContentDescription("Ilha: Galaxy Buds2 Pro conectado").performClick()
        assertEquals(listOf("open"), events)
    }
}
