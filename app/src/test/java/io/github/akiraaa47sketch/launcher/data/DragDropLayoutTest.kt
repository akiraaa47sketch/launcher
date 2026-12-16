package io.github.akiraaa47sketch.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Moving apps, widgets and blocks around, as drag and drop does. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DragDropLayoutTest {

    // page 0: rows 1 (clock 2, weather 3), 4 (battery 5, media 6), 7 (search 8), favorites 9
    // page 1: apps 10, page 2: apps 11; dock x, -, z and the drawer button
    private val layout = HomeLayout.build(
        favorites = listOf("a", "b", null, "d", "e", "f", "g", "h"),
        dock = listOf("x", null, "z"),
        appPages = listOf(listOf("p1", "p2", "p3", "p4", "p5"), listOf("q1")),
        labels = emptyMap(),
    )

    private fun apps(layout: HomeLayout, block: Long) = (layout.block(block) as AppGrid).apps
    private fun ids(layout: HomeLayout, page: Int) = layout.pages[page].blocks.map { it.id }
    private fun items(layout: HomeLayout, row: Long) = (layout.block(row) as WidgetRow).items.map { it.id }

    // ------------------------------------------------------------------ apps

    @Test
    fun appsChangePlacesInAGridThatClosesItsGaps() {
        val forward = layout.withAppMoved("p3", Slot.Grid(1, 10, 2, false), AppDrop.Cell(10, 0))!!
        assertEquals(listOf("p3", "p1", "p2", "p4", "p5"), apps(forward.layout, 10))
        assertEquals(Slot.Grid(1, 10, 0, false), forward.at)

        val back = layout.withAppMoved("p1", Slot.Grid(1, 10, 0, false), AppDrop.Cell(10, 4))!!
        assertEquals(listOf("p2", "p3", "p4", "p5", "p1"), apps(back.layout, 10))

        // dropped past the last app: it goes last
        val end = layout.withAppMoved("p2", Slot.Grid(1, 10, 1, false), AppDrop.Cell(10, 9))!!
        assertEquals(listOf("p1", "p3", "p4", "p5", "p2"), apps(end.layout, 10))
        assertEquals(4, (end.at as Slot.Grid).index)
    }

    @Test
    fun anAppFromAnotherPageIsInsertedAndLeavesItsPlace() {
        val moved = layout.withAppMoved("q1", Slot.Grid(2, 11, 0, false), AppDrop.Cell(10, 2))!!
        assertEquals(listOf("p1", "p2", "q1", "p3", "p4", "p5"), apps(moved.layout, 10))
        assertEquals(emptyList<String?>(), apps(moved.layout, 11))
    }

    @Test
    fun aFixedGridMovesAppsTowardsTheNearestGap() {
        // straight into the gap
        val gap = layout.withAppMoved("n", Slot.Drawer, AppDrop.Cell(9, 2))!!
        assertEquals(listOf("a", "b", "n", "d", "e", "f", "g", "h"), apps(gap.layout, 9))
        // on an app: the apps between it and the gap move one step
        val first = layout.withAppMoved("n", Slot.Drawer, AppDrop.Cell(9, 0))!!
        assertEquals(listOf("n", "a", "b", "d", "e", "f", "g", "h"), apps(first.layout, 9))
        val later = layout.withAppMoved("n", Slot.Drawer, AppDrop.Cell(9, 5))!!
        assertEquals(listOf("a", "b", "d", "e", "f", "n", "g", "h"), apps(later.layout, 9))
        // moving inside the grid, its own place is a gap too, but the nearest one is used
        val inside = layout.withAppMoved("h", Slot.Grid(0, 9, 7, true), AppDrop.Cell(9, 0))!!
        assertEquals(listOf("h", "a", "b", "d", "e", "f", "g", null), apps(inside.layout, 9))
        val near = layout.withAppMoved("a", Slot.Grid(0, 9, 0, true), AppDrop.Cell(9, 6))!!
        assertEquals(listOf(null, "b", "d", "e", "f", "g", "a", "h"), apps(near.layout, 9))
    }

    @Test
    fun withoutRoomAppsSwapPlacesButNothingComesFromTheDrawer() {
        val full = layout.withAppMoved("c", Slot.Drawer, AppDrop.Cell(9, 2))!!.layout
        val swapped = full.withAppMoved("x", Slot.Dock(0), AppDrop.Cell(9, 1))!!
        assertEquals("x", apps(swapped.layout, 9)[1])
        assertEquals("b", swapped.layout.dock[0])
        assertNull(full.withAppMoved("n", Slot.Drawer, AppDrop.Cell(9, 1)))
    }

    @Test
    fun theDockShiftsAndSwaps() {
        val shifted = layout.withAppMoved("q1", Slot.Grid(2, 11, 0, false), AppDrop.Dock(0))!!
        assertEquals(listOf("q1", "x", "z", DRAWER_KEY), shifted.layout.dock)
        assertEquals(Slot.Dock(0), shifted.at)
        val full = shifted.layout
        assertNull(full.withAppMoved("n", Slot.Drawer, AppDrop.Dock(1)))
        val swapped = full.withAppMoved("p1", Slot.Grid(1, 10, 0, false), AppDrop.Dock(1))!!
        assertEquals(listOf("q1", "p1", "z", DRAWER_KEY), swapped.layout.dock)
        assertEquals("x", apps(swapped.layout, 10)[0])
    }

    @Test
    fun anAppCanStartANewGridOnANewPage() {
        val moved = layout.withAppMoved("p1", Slot.Grid(1, 10, 0, false), AppDrop.NewGrid(3))!!
        assertEquals(4, moved.layout.pages.size)
        val grid = moved.layout.pages[3].blocks.single() as AppGrid
        assertEquals(listOf("p1"), grid.apps)
        assertEquals(layout.nextId, grid.id)
        assertEquals(layout.nextId + 1, moved.layout.nextId)
        assertEquals(listOf("p2", "p3", "p4", "p5"), apps(moved.layout, 10))
    }

    @Test
    fun aPageWithoutRoomTakesNoMoreApps() {
        val never: PageFits = { _, _, _ -> false }
        // into a grid without room: a swap with the app there, if the moved one has a place to give
        val swapped = layout.withAppMoved("x", Slot.Dock(0), AppDrop.Cell(10, 1), never)!!
        assertEquals(listOf("p1", "x", "p3", "p4", "p5"), apps(swapped.layout, 10))
        assertEquals("p2", swapped.layout.dock[0])
        assertNull(layout.withAppMoved("n", Slot.Drawer, AppDrop.Cell(10, 1), never))
        assertNull(layout.withAppMoved("n", Slot.Drawer, AppDrop.NewGrid(1), never))
        // the same page, rearranged, still fits
        assertNotNull(layout.withAppMoved("p1", Slot.Grid(1, 10, 0, false), AppDrop.Cell(10, 3), never))
    }

    // --------------------------------------------------------------- widgets

    @Test
    fun aWidgetAloneInItsRowGoesIntoAnotherRow() {
        val moved = layout.withWidgetMoved(8, BlockDrop.IntoRow(1, 1))!!
        assertEquals(1L, moved.row)
        assertEquals(listOf(2L, 8L, 3L), items(moved.layout, 1))
        assertNull(moved.layout.block(7))
        // three is the most a row takes
        assertNull(moved.layout.withWidgetMoved(5, BlockDrop.IntoRow(1, 0)))
    }

    @Test
    fun aWidgetTakenOutOfARowGetsARowOfItsOwn() {
        val moved = layout.withWidgetMoved(3, BlockDrop.Between(0, before = 7))!!
        assertEquals(layout.nextId, moved.row)
        assertEquals(listOf(1L, 4L, layout.nextId, 7L, 9L), ids(moved.layout, 0))
        assertEquals(listOf(2L), items(moved.layout, 1))
        val row = moved.layout.block(moved.row) as WidgetRow
        assertEquals(206.7f, row.height, 0.01f)
        assertEquals(HomeLayout.NEW_ROW_GAP, row.gap)
    }

    @Test
    fun aWidgetAloneTakesItsRowAlong() {
        val moved = layout.withWidgetMoved(8, BlockDrop.Between(0, before = 1))!!
        assertEquals(7L, moved.row)
        assertEquals(listOf(7L, 1L, 4L, 9L), ids(moved.layout, 0))
        // the row that was first now has space above it
        assertEquals(HomeLayout.NEW_ROW_GAP, moved.layout.block(1)!!.gap)
        assertEquals((layout.block(7) as WidgetRow).height, (moved.layout.block(7) as WidgetRow).height)
    }

    @Test
    fun widgetsChangeOrderInsideTheirRow() {
        val moved = layout.withWidgetMoved(2, BlockDrop.IntoRow(1, 1))!!
        assertEquals(listOf(3L, 2L), items(moved.layout, 1))
    }

    @Test
    fun blocksAndWidgetsGoToOtherPages() {
        val block = layout.withBlockMovedTo(9, 1, null)!!
        assertEquals(listOf(10L, 9L), ids(block, 1))
        assertEquals(listOf(1L, 4L, 7L), ids(block, 0))

        val widget = layout.withWidgetMoved(2, BlockDrop.Between(3, null))!!
        assertEquals(4, widget.layout.pages.size)
        assertEquals(listOf(2L), items(widget.layout, widget.row))
        assertTrue(widget.layout.pages[3].blocks.single().id == widget.row)

        assertNull(layout.withBlockMovedTo(9, 1, null) { _, _, _ -> false })
    }
}
