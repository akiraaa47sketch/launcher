package io.github.akiraaa47sketch.launcher

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.akiraaa47sketch.launcher.data.PageEffect
import io.github.akiraaa47sketch.launcher.data.ScreenEffect
import io.github.akiraaa47sketch.launcher.data.WidgetRow
import android.media.AudioManager
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Goes through the menus of the real activity: the home menu, the appearance, adding and editing widgets. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class LauncherFlowTest {

    @get:Rule(order = 0)
    val fresh = FreshStart()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openHomeMenu() {
        // a long press on an empty part of the home screen
        compose.onRoot().performTouchInput { longClick(Offset(width / 2f, height * 0.8f)) }
        compose.waitForIdle()
        compose.onNodeWithText("Editar tela inicial").assertExists()
    }

    @Test
    fun homeMenuAndAppearance() {
        compose.waitForIdle()
        openHomeMenu()
        compose.onRoot().captureRoboImage("screenshots/flow_home_menu.png")
        compose.onNodeWithText("Aparência").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Bloom (brilho em volta)").assertExists()
        // dragging the bloom slider changes the settings
        compose.onNodeWithText("Bloom (brilho em volta)").performTouchInput {
            // the slider is just below its title
            swipeRight(startX = 10f, endX = width.toFloat(), durationMillis = 200)
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/flow_appearance.png")
        // the animations, further down
        val vm = compose.activity.viewModels()
        // (the chips scroll sideways: the sheet is scrolled to the row under them)
        compose.onNodeWithText("Ao sair de um app").performScrollTo()
        compose.onNodeWithText("Cartas").performClick()
        // the first row of screen effects is the one after an app; the second, after unlocking
        compose.onNodeWithText("Ao desbloquear o celular").performScrollTo()
        compose.onAllNodesWithText("Nenhum")[0].performClick()
        compose.onNodeWithText("Voltar ao visual original").performScrollTo()
        compose.onAllNodesWithText("Zoom")[1].performClick()
        compose.waitForIdle()
        assertEquals(PageEffect.Cards, vm.settings.value.pageEffect)
        assertEquals(ScreenEffect.None, vm.settings.value.returnEffect)
        assertEquals(ScreenEffect.Zoom, vm.settings.value.unlockEffect)
        compose.onRoot().captureRoboImage("screenshots/flow_animations.png")
    }

    @Test
    fun addAWidgetAndEditIt() {
        val vm = compose.activity.viewModels()
        compose.waitForIdle()
        openHomeMenu()
        compose.onNodeWithText("Adicionar widget").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/flow_widget_picker.png")
        compose.onNodeWithText("Nota").performScrollTo().performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        // the note is on the home screen, selected, in edit mode
        val layout = vm.layout!!
        val note = layout.pages.flatMap { it.blocks }.filterIsInstance<io.github.akiraaa47sketch.launcher.data.WidgetRow>()
            .flatMap { it.items }.filterIsInstance<io.github.akiraaa47sketch.launcher.data.WidgetItem.BuiltIn>()
            .single { it.kind == io.github.akiraaa47sketch.launcher.data.WidgetKind.Note }
        compose.onAllNodesWithText("Nota · arraste a barra de baixo para mudar a altura").fetchSemanticsNodes().let {
            assertEquals(1, it.size)
        }
        compose.onRoot().captureRoboImage("screenshots/flow_added_note.png")
        // done: the edit bar goes, the dock comes back
        compose.onNodeWithText("Nota · arraste a barra de baixo para mudar a altura").assertExists()
        assertTrue(note.id > 0)
    }

    @Test
    fun longPressOnAWidgetEditsIt() {
        compose.waitForIdle()
        // (the permissions asked at the first start)
        val shadow = Shadows.shadowOf(compose.activity)
        while (shadow.nextStartedActivity != null) Unit
        compose.onNodeWithText("Pesquisar...").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Pesquisa · arraste a barra de baixo para mudar a altura").assertExists()
        // the long press didn't also open the search
        assertNull(shadow.nextStartedActivity)
        compose.onRoot().captureRoboImage("screenshots/flow_long_press.png")
        // back: nothing selected; back again: editing ends
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Pronto").assertExists()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Pronto").assertDoesNotExist()
        // a plain tap still opens the search
        compose.onNodeWithText("Pesquisar...").performClick()
        compose.waitForIdle()
        assertNotNull(shadow.nextStartedActivity)
    }

    /**
     * Drags a handle in steps, letting the screen update between them (as on a
     * phone), and returns where the handle ended up relative to the finger.
     */
    private fun drag(tag: String, by: Offset, steps: Int = 8): Offset {
        val node = compose.onNodeWithTag(tag)
        val start = node.fetchSemanticsNode().boundsInRoot.center
        node.performTouchInput { down(center) }
        repeat(steps) {
            compose.onRoot().performTouchInput { moveBy(by / steps.toFloat()) }
            compose.waitForIdle()
        }
        val handle = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
        return handle - (start + by)
    }

    @Test
    fun dragsResizeWidgets() {
        val vm = compose.activity.viewModels()
        compose.waitForIdle()
        val rows = { vm.layout!!.pages[0].blocks.filterIsInstance<WidgetRow>() }
        val density = compose.activity.resources.displayMetrics.density

        // taller search bar: the handle under it follows the finger
        val search = rows()[2]
        compose.onNodeWithText("Pesquisar...").performTouchInput { longClick() }
        compose.waitForIdle()
        val heightMiss = drag("height-handle", Offset(0f, 30f * density))
        assertEquals("the handle stays under the finger", 0f, heightMiss.y, 2f)
        assertEquals(search.height + 30f, rows()[2].height, 1f)

        // wider music card: the bar between the battery and the music follows the finger
        val pair = rows()[1]
        compose.onNodeWithText("Toque para permitir").performTouchInput { longClick() }
        compose.waitForIdle()
        val splitMiss = drag("divider-handle", Offset(-40f * density, 0f))
        assertEquals("the bar stays under the finger", 0f, splitMiss.x, 2f)
        val shared = rows()[1]
        assertTrue("weights ${shared.items.map { it.weight }}", shared.items[1].weight > pair.items[1].weight + 30f)
        assertEquals(pair.items.sumOf { it.weight.toDouble() }, shared.items.sumOf { it.weight.toDouble() }, 0.01)
        compose.onRoot().captureRoboImage("screenshots/flow_resized.png")
    }

    @Test
    fun musicCardExplainsTheAccess() {
        compose.waitForIdle()
        compose.onNodeWithText("Toque para permitir").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("1. Permitir configurações restritas").assertExists()
        compose.onRoot().captureRoboImage("screenshots/flow_music.png")
    }

    @Test
    fun settingsAndWallpaper() {
        compose.waitForIdle()
        openHomeMenu()
        compose.onNodeWithText("Configurações").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Taxa de atualização máxima").assertExists()
        compose.onNodeWithText("Mostrar FPS").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/flow_settings.png")
        // back closes the sheet
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Taxa de atualização máxima").assertDoesNotExist()
        openHomeMenu()
        compose.onNodeWithText("Papel de parede").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Do celular").assertExists()
        compose.onRoot().captureRoboImage("screenshots/flow_wallpaper.png")
    }

    /** A sheet pulled down from its top goes away, like back does. */
    @Test
    fun pullingASheetDownClosesIt() {
        compose.waitForIdle()
        openHomeMenu()
        compose.onNodeWithText("Configurações").performClick()
        compose.waitForIdle()
        // a short pull springs back
        compose.onNodeWithText("Glass Launcher").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 60f, durationMillis = 600)
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Taxa de atualização máxima").assertExists()
        // a long one closes the sheet
        compose.onNodeWithText("Glass Launcher").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 900f, durationMillis = 300)
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Taxa de atualização máxima").assertDoesNotExist()
        // the handle above the title pulls it down too
        openHomeMenu()
        compose.onNodeWithText("Configurações").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Glass Launcher").performTouchInput {
            val handle = -19.dp.toPx()
            swipeDown(startY = handle, endY = handle + 900f, durationMillis = 300)
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Taxa de atualização máxima").assertDoesNotExist()
    }

    /** The volume keys on the home screen: the glass bar instead of the system's. */
    @Test
    fun volumeKeysShowTheGlassBar() {
        val audio = compose.activity.getSystemService(AudioManager::class.java)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, max / 2, 0)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Volume").assertDoesNotExist()
        fun press(code: Int): Boolean {
            var taken = false
            compose.runOnUiThread {
                taken = compose.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code)) and
                    compose.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
            }
            return taken
        }
        assertTrue(press(KeyEvent.KEYCODE_VOLUME_UP))
        assertTrue(press(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(max / 2 + 2, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
        compose.mainClock.advanceTimeBy(700)
        compose.onNodeWithContentDescription("Volume").assertExists()
        compose.onRoot().captureRoboImage("screenshots/flow_volume.png")
        // it goes away by itself
        compose.mainClock.advanceTimeBy(2500)
        compose.onNodeWithContentDescription("Volume").assertDoesNotExist()

        // turned off, the keys go to the system as before
        compose.runOnUiThread { compose.activity.viewModels().updateSettings { it.copy(volumeHud = false) } }
        compose.waitForIdle()
        assertFalse(compose.activity.viewModels().handlesVolumeKeys())
        press(KeyEvent.KEYCODE_VOLUME_DOWN)
        compose.mainClock.advanceTimeBy(700)
        compose.onNodeWithContentDescription("Volume").assertDoesNotExist()
        compose.runOnUiThread { compose.activity.viewModels().updateSettings { it.copy(volumeHud = true) } }
    }

    private fun MainActivity.viewModels(): LauncherViewModel =
        androidx.lifecycle.ViewModelProvider(this)[LauncherViewModel::class.java]
}
