package io.github.akiraaa47sketch.launcher

import androidx.activity.ComponentActivity
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import io.github.akiraaa47sketch.launcher.ui.motion.NoStretch
import io.github.akiraaa47sketch.launcher.ui.motion.ScrollFeel
import io.github.akiraaa47sketch.launcher.ui.motion.feelItem
import io.github.akiraaa47sketch.launcher.ui.motion.rememberScrollFeel
import io.github.akiraaa47sketch.launcher.ui.motion.rubberBand
import io.github.akiraaa47sketch.launcher.ui.motion.watchFinger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/** How lists feel: rubber at the ends, a bounce, and items trailing behind the finger. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class ScrollFeelTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val density get() = compose.activity.resources.displayMetrics.density
    private lateinit var feel: ScrollFeel

    private fun list(pullStart: Boolean = true) {
        compose.setContent {
            feel = rememberScrollFeel(Orientation.Vertical, reach = 60.dp, trail = 16.dp, pullStart = pullStart)
            NoStretch {
                LazyColumn(
                    state = rememberLazyListState(),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("list")
                        .nestedScroll(feel.connection)
                        .watchFinger(feel),
                ) {
                    items(40) { i ->
                        Box(Modifier.feelItem(feel).fillMaxWidth().height(80.dp)) { BasicText("item $i") }
                    }
                }
            }
        }
    }

    private fun top(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun theRubberGivesLessAndLess() {
        val reach = 100f
        assertEquals(0f, rubberBand(0f, reach))
        // as much as the finger at first, then less and less, never past the reach
        assertTrue(rubberBand(10f, reach) in 4f..10f)
        assertTrue(rubberBand(400f, reach) < 400f * 0.5f)
        assertTrue(rubberBand(100_000f, reach) < reach)
        // the other way the same
        assertEquals(-rubberBand(50f, reach), rubberBand(-50f, reach))
    }

    @Test
    fun pulledPastTheEndItGivesAndComesBack() {
        list()
        compose.onNodeWithTag("list").performScrollToIndex(39)
        compose.waitForIdle()
        val rest = top("item 39")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("list").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -30f * density)) }
        }
        compose.mainClock.advanceTimeBy(50)
        val pulled = rest - top("item 39")
        // up with the finger, but much less than it went, and no more than the reach
        assertTrue("pulled $pulled", pulled > 10f * density)
        assertTrue("pulled $pulled", pulled <= 60f * density)
        compose.onNodeWithTag("list").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue(abs(top("item 39") - rest) < 1f)
        assertEquals(0f, feel.offset)
    }

    @Test
    fun aPullPastTheStartCanBeLeftToAParent() {
        list(pullStart = false)
        val rest = top("item 0")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("list").performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(0f, 30f * density)) }
        }
        compose.mainClock.advanceTimeBy(50)
        assertEquals(0f, feel.offset)
        assertTrue(abs(top("item 0") - rest) < 1f)
        compose.onNodeWithTag("list").performTouchInput { up() }
    }

    @Test
    fun aFlingThatHitsTheTopBouncesOffIt() {
        list()
        compose.onNodeWithTag("list").performScrollToIndex(6)
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("list").performTouchInput { swipeDown(durationMillis = 80) }
        // on past the top for a moment...
        var most = 0f
        repeat(60) {
            compose.mainClock.advanceTimeBy(16)
            most = maxOf(most, feel.offset)
        }
        assertTrue("bounced $most", most > 2f * density)
        // ...and back
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(0f, feel.offset)
    }

    @Test
    fun itemsAwayFromTheFingerTrailBehindIt() {
        list()
        compose.onNodeWithTag("list").performScrollToIndex(10)
        compose.waitForIdle()
        val gap = top("item 18") - top("item 14")
        compose.mainClock.autoAdvance = false
        // the finger near the top of the list, going up
        compose.onNodeWithTag("list").performTouchInput {
            down(Offset(centerX, 100f * density))
            repeat(6) {
                moveBy(Offset(0f, -8f * density))
                advanceEventTime(16)
            }
        }
        compose.mainClock.advanceTimeBy(16)
        // the items farther down are behind (lower) than where the scroll put them
        assertTrue(feel.lag > 0f)
        val moving = top("item 18") - top("item 14")
        assertTrue("gap $gap, while moving $moving", moving > gap + 1f)
        compose.onNodeWithTag("list").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue(abs(top("item 18") - top("item 14") - gap) < 1f)
    }
}
