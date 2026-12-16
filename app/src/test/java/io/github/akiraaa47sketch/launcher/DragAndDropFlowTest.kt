package io.github.akiraaa47sketch.launcher

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import org.robolectric.shadows.ShadowToast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.lifecycle.ViewModelProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.akiraaa47sketch.launcher.data.AppGrid
import io.github.akiraaa47sketch.launcher.data.DRAWER_KEY
import io.github.akiraaa47sketch.launcher.data.Folder
import io.github.akiraaa47sketch.launcher.data.isFolderKey
import io.github.akiraaa47sketch.launcher.data.HomeLayout
import io.github.akiraaa47sketch.launcher.data.WidgetItem
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.data.WidgetRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowLauncherApps

/** Carries apps and widgets around the real home screen with a finger. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class DragAndDropFlowTest {

    // App 01..App 08 fill the favorites, the others go to the second page; the dock has only the drawer button
    private val labels = (1..20).map { "App %02d".format(it) }

    private fun key(n: Int) = "com.example.app$n/.Main"

    @get:Rule(order = 0)
    val installed = FreshStart {
        val context = RuntimeEnvironment.getApplication()
        val launcherApps = Shadow.extract<ShadowLauncherApps>(context.getSystemService(LauncherApps::class.java))
        labels.forEachIndexed { i, label ->
            launcherApps.addActivity(Process.myUserHandle(), activity(context, "com.example.app${i + 1}", label))
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val vm get() = ViewModelProvider(compose.activity)[LauncherViewModel::class.java]
    private val layout: HomeLayout get() = vm.layout!!
    private val favorites get() = (layout.pages[0].blocks.last() as AppGrid).apps

    private fun activity(context: Context, pkg: String, label: String): LauncherActivityInfo {
        val info = ActivityInfo().apply {
            packageName = pkg
            name = "$pkg.Main"
            nonLocalizedLabel = label
            applicationInfo = ApplicationInfo().apply { packageName = pkg }
        }
        // (hidden classes of the framework)
        val states = Class.forName("android.content.pm.IncrementalStatesInfo")
        val incremental = states.getConstructor(Boolean::class.javaPrimitiveType, Float::class.javaPrimitiveType, Long::class.javaPrimitiveType)
            .newInstance(false, 1f, 0L)
        val internalClass = Class.forName("android.content.pm.LauncherActivityInfoInternal")
        val internal = internalClass.getConstructor(ActivityInfo::class.java, states, UserHandle::class.java)
            .newInstance(info, incremental, Process.myUserHandle())
        return LauncherActivityInfo::class.java.getDeclaredConstructor(Context::class.java, internalClass)
            .apply { isAccessible = true }
            .newInstance(context, internal)
    }

    // ------------------------------------------------------------ the finger

    private var finger = Offset.Zero

    /** Holds the finger down until the long press, then moves a little: what is under it is picked up. */
    private fun pickUp(at: Offset) {
        finger = at
        compose.onRoot().performTouchInput {
            down(at)
            val still = viewConfiguration.longPressTimeoutMillis + 150
            repeat((still / 25).toInt()) { moveTo(at, delayMillis = 25) }
        }
        compose.waitForIdle()
        moveTo(at + Offset(0f, -40f), steps = 2)
        // the pages shrink a little meanwhile
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
    }

    /** Moves the finger in steps, letting the screen follow, as on a phone. */
    private fun moveTo(to: Offset, steps: Int = 10) {
        val from = finger
        for (i in 1..steps) {
            val p = from + (to - from) * (i / steps.toFloat())
            compose.onRoot().performTouchInput { moveTo(p) }
            compose.waitForIdle()
        }
        finger = to
    }

    /** How far the carried icon is from the finger: it stays where it was grabbed when the drag began. */
    private var hang = Offset.Zero

    /**
     * Picks up the app at [at] and carries it: the long press, then a move past the
     * touch slop, which starts the drag (until then the app's menu is open).
     */
    private fun carry(at: Offset) {
        pickUp(at)
        val start = at + Offset(0f, -64f)
        moveTo(start, steps = 1)
        hang = at - start
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
    }

    /** Moves the finger so that the carried icon ends at [to] (apps go by the icon). */
    private fun aim(to: Offset, steps: Int = 10) = moveTo(to - hang, steps)

    private fun drop() {
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
    }

    /** Where a text is on the screen (the next page, made ahead of time, is outside it: no size). */
    private fun bounds(text: String): Rect =
        compose.onAllNodesWithText(text).fetchSemanticsNodes().map { it.boundsInRoot }.single { onScreen(it) }

    private fun onScreen(r: Rect): Boolean {
        val root = compose.onRoot().fetchSemanticsNode().size
        return r.width > 0f && r.height > 0f && r.center.x in 0f..root.width.toFloat() && r.center.y in 0f..root.height.toFloat()
    }

    private val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    /** What can be touched on the screen now (the drawer, made ahead of time, waits below it). */
    private fun touchable(): List<Rect> =
        compose.onAllNodes(clickable, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }.filter(::onScreen)

    /** The glass tile just above the name of an app. */
    private fun tileOf(label: String): Offset = tileBounds(label).center

    private fun tileBounds(label: String): Rect {
        val name = bounds(label)
        return touchable().filter { it.center.y < name.center.y && name.center.x in it.left..it.right }
            .maxBy { it.center.y }
    }

    /** The right part of an app's tile: there the carried app goes after it (in the middle it would go into it). */
    private fun rightOf(label: String): Offset = tileBounds(label).let { it.center + Offset(it.width * 0.42f, 0f) }

    /** The places of the dock (the drawer button is one of them), left to right. */
    private fun dockTiles(): List<Offset> {
        val height = compose.onRoot().fetchSemanticsNode().size.height
        return touchable()
            .filter { it.center.y > height * 0.86f && it.width < it.height * 1.3f }
            .sortedBy { it.left }
            .map { it.center }
    }

    private fun skipFirstStart() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        assertEquals(labels.take(8).indices.map { key(it + 1) }, favorites)
    }

    // ------------------------------------------------------------------ tests

    /** Past the first page the pages give like rubber and come back; a swipe goes to the next page. */
    @Test
    fun thePagesGiveAtTheEnds() {
        skipFirstStart()
        val rest = bounds("App 01")
        val density = compose.activity.resources.displayMetrics.density
        val start = Offset(rest.center.x, rest.bottom + 40f * density)
        finger = start
        compose.onRoot().performTouchInput { down(start) }
        moveTo(start + Offset(300f * density, 0f))
        // to the right with the finger, but much less than it went
        val pulled = bounds("App 01").left - rest.left
        assertTrue("pulled $pulled", pulled > 8f * density)
        assertTrue("pulled $pulled", pulled < 72f * density)
        drop()
        assertEquals(rest.left, bounds("App 01").left, 1f)
        // halfway to the second page: its rows come in one a little after the other
        finger = start
        compose.onRoot().performTouchInput { down(start) }
        moveTo(start - Offset(rest.center.x * 0.9f, 0f))
        compose.onRoot().captureRoboImage("screenshots/home_sliding.png")
        drop()
        // a swipe the other way goes to the second page
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("App 01").fetchSemanticsNodes().none { onScreen(it.boundsInRoot) })
        assertTrue(compose.onAllNodesWithText("App 09").fetchSemanticsNodes().any { onScreen(it.boundsInRoot) })
    }

    @Test
    fun anAppGoesToTheDock() {
        skipFirstStart()
        val dock = dockTiles()
        assertEquals("4 places, the last with the drawer button", 4, dock.size)
        pickUp(tileOf("App 01"))
        moveTo(dock[1])
        compose.onRoot().captureRoboImage("screenshots/drag_app.png")
        drop()
        assertEquals(listOf(null, key(1), null, DRAWER_KEY), layout.dock)
        assertNull(favorites[0])
        // and the menu opened by the long press went away
        assertEquals(0, compose.onAllNodesWithText("Informações do app").fetchSemanticsNodes().size)
    }

    /** The drawer button goes anywhere, still opens the drawer, and can be taken away and brought back. */
    @Test
    fun theDrawerButtonMoves() {
        skipFirstStart()
        pickUp(dockTiles()[3])
        moveTo(dockTiles()[0])
        compose.onRoot().captureRoboImage("screenshots/drag_drawer_button.png")
        drop()
        assertEquals(listOf(DRAWER_KEY, null, null, null), layout.dock)

        // a tap on it, now on the left, opens the drawer (with its search field)
        compose.onRoot().performTouchInput { click(dockTiles()[0]) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().count { onScreen(it.boundsInRoot) })
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        // dropped on "Remover" it goes, and the settings bring it back to the dock
        pickUp(dockTiles()[0])
        moveTo(finger + Offset(0f, -300f), steps = 6)
        moveTo(bounds("Remover").center)
        drop()
        assertEquals(listOf(null, null, null, null), layout.dock)
        assertEquals("Botão da gaveta removido. Para trazer de volta: Configurações", ShadowToast.getTextOfLatestToast())
        vm.setDrawerButton(true)
        compose.waitForIdle()
        assertEquals(listOf(null, null, null, DRAWER_KEY), layout.dock)
    }

    @Test
    fun appsMakeRoomInTheGrid() {
        skipFirstStart()
        carry(tileOf("App 01"))
        aim(rightOf("App 06"))
        drop()
        assertEquals(listOf(2, 3, 4, 5, 6, 1, 7, 8).map(::key), favorites)
    }

    @Test
    fun anAppHeldOverAnotherMakesAFolder() {
        skipFirstStart()
        carry(tileOf("App 01"))
        aim(tileOf("App 06"))
        // a moment over the middle of App 06: it would go into it
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/drag_into.png")
        // nothing moved out of the way meanwhile
        drop()
        val folder = favorites[5]!!
        assertTrue(isFolderKey(folder))
        assertEquals(listOf(null, 2, 3, 4, 5, null, 7, 8).map { it?.let(::key) }, favorites.mapIndexed { i, k -> if (i == 5) null else k })
        assertEquals(Folder("Pasta", listOf(key(6), key(1))), layout.folders[folder])

        // a tap opens it, with its two apps and its name
        compose.onRoot().performTouchInput { click(tileOf("Pasta")) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/drag_folder_open.png")
        // (the drawer, made ahead of time, has them too, below the screen)
        assertTrue(compose.onAllNodesWithText("App 06").fetchSemanticsNodes().any { onScreen(it.boundsInRoot) })
        assertTrue(compose.onAllNodesWithText("App 01").fetchSemanticsNodes().any { onScreen(it.boundsInRoot) })

        // a third app joins it
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("App 06").fetchSemanticsNodes().none { onScreen(it.boundsInRoot) })
        carry(tileOf("App 02"))
        aim(tileOf("Pasta"))
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        drop()
        assertEquals(listOf(key(6), key(1), key(2)), layout.folders[folder]!!.apps)
    }

    @Test
    fun anAppDroppedOnRemoveLeavesTheHomeScreen() {
        skipFirstStart()
        pickUp(tileOf("App 03"))
        moveTo(finger + Offset(0f, -200f), steps = 4)
        val remove = bounds("Remover")
        moveTo(remove.center)
        compose.onRoot().captureRoboImage("screenshots/drag_remove.png")
        drop()
        assertNull(favorites[2])
        assertEquals(listOf(1, 2, null, 4, 5, 6, 7, 8).map { it?.let(::key) }, favorites)
    }

    @Test
    fun anAppFromTheDrawerGoesToTheHomeScreen() {
        skipFirstStart()
        val dock = dockTiles()
        // the drawer button is the last of the dock
        compose.onRoot().performTouchInput { click(dock[3]) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/drag_drawer_open.png")
        // the apps of the test belong to no category: their folder is "Outros"
        compose.onNodeWithContentDescription("Abrir Outros").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        pickUp(tileOf("App 15"))
        compose.onRoot().captureRoboImage("screenshots/drag_drawer_picked.png")
        moveTo(dock[2], steps = 14)
        compose.onRoot().captureRoboImage("screenshots/drag_drawer_over_dock.png")
        drop()
        assertEquals(listOf(null, null, key(15), DRAWER_KEY), layout.dock)
    }

    @Test
    fun anAppHeldAtTheEdgeGoesToTheNextPage() {
        skipFirstStart()
        val width = compose.onRoot().fetchSemanticsNode().size.width.toFloat()
        pickUp(tileOf("App 04"))
        moveTo(Offset(width - 12f, finger.y), steps = 6)
        // waiting at the edge turns the page
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        moveTo(Offset(width / 2f, finger.y), steps = 4)
        compose.onRoot().captureRoboImage("screenshots/drag_next_page.png")
        drop()
        val second = (layout.pages[1].blocks.single() as AppGrid).apps
        // below the apps of that page: after the last one
        assertEquals((9..20).map(::key) + key(4), second)
        assertNull(favorites[3])
    }

    @Test
    fun aWidgetMovesToTheTop() {
        skipFirstStart()
        val first = layout.pages[0].blocks.map { it.id }
        val search = layout.pages[0].blocks.filterIsInstance<WidgetRow>().single { row ->
            row.items.any { it is WidgetItem.BuiltIn && it.kind == WidgetKind.Search }
        }
        val clockRow = layout.pages[0].blocks.first()
        pickUp(bounds("Pesquisar...").center)
        // over the top of the clock (the highest thing that can be touched), on the page shrunk meanwhile
        val clock = touchable().minBy { it.top }
        moveTo(Offset(clock.center.x, clock.top + clock.height * 0.1f))
        compose.onRoot().captureRoboImage("screenshots/drag_widget.png")
        drop()
        val now = layout.pages[0].blocks.map { it.id }
        assertEquals(listOf(search.id) + first.filter { it != search.id }, now)
        assertEquals(clockRow.id, now[1])
    }
}
