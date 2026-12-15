package io.github.akiraaa47sketch.launcher.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeLayoutTest {

    private val favorites = listOf("a/.A", "b/.B", null, "d/.D", "e/.E", "f/.F", "g/.G", "h/.H")
    private val layout = HomeLayout.build(
        favorites = favorites,
        dock = listOf("x/.X", null, "z/.Z"),
        appPages = listOf(listOf("p1/.P", "p2/.P"), listOf("q1/.Q")),
        labels = mapOf("e/.E" to "Câmera"),
    )

    private fun rows(layout: HomeLayout, page: Int = 0) = layout.pages[page].blocks.filterIsInstance<WidgetRow>()

    @Test
    fun theFirstPageIsTheReferencePicture() {
        val blocks = layout.pages[0].blocks
        assertEquals(4, blocks.size)
        assertEquals(listOf(WidgetKind.Clock, WidgetKind.Weather), (blocks[0] as WidgetRow).items.map { (it as WidgetItem.BuiltIn).kind })
        assertEquals(listOf(WidgetKind.Battery, WidgetKind.Media), (blocks[1] as WidgetRow).items.map { (it as WidgetItem.BuiltIn).kind })
        assertEquals(WidgetKind.Search, ((blocks[2] as WidgetRow).items.single() as WidgetItem.BuiltIn).kind)
        assertEquals(favorites, (blocks[3] as AppGrid).apps)
        assertTrue((blocks[3] as AppGrid).fixed)
        assertEquals(3, layout.pages.size)
        // every id is different, and the next one is free
        val ids = layout.pages.flatMap { p -> p.blocks.flatMap { b -> listOf(b.id) + ((b as? WidgetRow)?.items?.map { it.id } ?: emptyList()) } }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it < layout.nextId })
    }

    @Test
    fun jsonRoundTrip() {
        val (id, withId) = layout.newId()
        val edited = withId
            .withNewRow(1, WidgetItem.BuiltIn(id, WidgetKind.Note, text = "olá\n\"aspas\""), 140f)
            .let { l ->
                val (hid, next) = l.newId()
                next.withNewRow(2, WidgetItem.Hosted(hid, 42, "com.spotify.music/.Widget", glass = false), 120f)
            }
        assertEquals(edited, HomeLayout.fromJson(edited.toJson()))
    }

    @Test
    fun migratesTheFirstFormat() {
        val v1 = JSONObject()
            .put("favorites", JSONArray(favorites.map { it ?: "" }))
            .put("dock", JSONArray(listOf("x/.X", "", "z/.Z")))
            .put("pages", JSONArray(listOf(JSONArray(listOf("p1/.P", "p2/.P")), JSONArray(), JSONArray(listOf("q1/.Q")))))
            .put("labels", JSONObject(mapOf("e/.E" to "Câmera")))
            .toString()
        assertEquals(layout, HomeLayout.fromJson(v1))
    }

    @Test
    fun theDrawerButtonEndsTheDock() {
        assertEquals(listOf("x/.X", null, "z/.Z", DRAWER_KEY), layout.dock)
        assertTrue(layout.hasDrawerButton)
    }

    @Test
    fun layoutsOfVersion2GetTheDrawerButtonAfterTheDock() {
        val v2 = JSONObject(layout.withDrawerButton(false).toJson())
            .put("version", 2)
            .put("dock", JSONArray(listOf("x/.X", "", "z/.Z")))
            .toString()
        assertEquals(listOf("x/.X", null, "z/.Z", DRAWER_KEY), HomeLayout.fromJson(v2)!!.dock)
        // from version 3 on, a layout without the button stays without it
        val hidden = layout.withDrawerButton(false)
        assertFalse(HomeLayout.fromJson(hidden.toJson())!!.hasDrawerButton)
    }

    @Test
    fun theDrawerButtonMovesHidesAndComesBack() {
        // hidden, its place gets empty; shown again, it takes the last free place of the dock
        val hidden = layout.withDrawerButton(false)
        assertEquals(listOf("x/.X", null, "z/.Z", null), hidden.dock)
        assertFalse(hidden.hasDrawerButton)
        assertEquals(layout, hidden.withDrawerButton(true))
        // carried into the grid of the second page, like an app
        val page = layout.pages[1].blocks[0] as AppGrid
        val moved = layout.withAppMoved(DRAWER_KEY, Slot.Dock(3), AppDrop.Cell(page.id, 1))!!.layout
        assertEquals(listOf("p1/.P", DRAWER_KEY, "p2/.P"), (moved.block(page.id) as AppGrid).apps)
        assertEquals(listOf("x/.X", null, "z/.Z", null), moved.dock)
        // hidden from there, the grid closes the gap
        val gone = moved.withDrawerButton(false)
        assertEquals(listOf("p1/.P", "p2/.P"), (gone.block(page.id) as AppGrid).apps)
        // with a full dock it comes back after the last app
        val full = gone.copy(dock = listOf("x/.X", "y/.Y", "z/.Z", "w/.W"))
        val back = full.withDrawerButton(true)
        assertEquals(listOf("q1/.Q", DRAWER_KEY), (back.pages[2].blocks[0] as AppGrid).apps)
    }

    @Test
    fun brokenJsonGivesNothing() {
        assertNull(HomeLayout.fromJson("{not json"))
    }

    @Test
    fun appsInGrids() {
        val grid = layout.pages[0].blocks[3] as AppGrid
        // a fixed grid keeps the empty place
        val removed = layout.withApp(Slot.Grid(0, grid.id, 1, true), null)
        assertEquals(null, (removed.block(grid.id) as AppGrid).apps[1])
        assertEquals(8, (removed.block(grid.id) as AppGrid).apps.size)
        // other grids close the gap
        val page = layout.pages[1].blocks[0] as AppGrid
        val closed = layout.withApp(Slot.Grid(1, page.id, 0, false), null)
        assertEquals(listOf("p2/.P"), (closed.block(page.id) as AppGrid).apps)
        // an empty place can be taken away
        val shorter = layout.withoutGridSlot(grid.id, 2)
        assertEquals(favorites.filterIndexed { i, _ -> i != 2 }, (shorter.block(grid.id) as AppGrid).apps)
        // new apps go to the last page of apps, once
        val added = layout.withAddedApp("new/.N")
        assertEquals(listOf("q1/.Q", "new/.N"), (added.pages[2].blocks[0] as AppGrid).apps)
        assertEquals(added, added.withAddedApp("new/.N"))
        assertTrue(added.contains("new/.N"))
        assertTrue(layout.contains("x/.X"))
    }

    @Test
    fun widgetsJoinSplitAndResize() {
        val battery = rows(layout)[1].items[0]
        val media = rows(layout)[1].items[1]
        val search = rows(layout)[2].items[0]

        // the search bar goes up next to the battery and the music
        assertTrue(layout.canJoinUp(search.id))
        val joined = layout.withItemJoinedUp(search.id)
        assertEquals(listOf(battery.id, media.id, search.id), joined.rowOfItem(search.id)!!.items.map { it.id })
        // its old row is gone
        assertEquals(2, rows(joined).size)
        // a row is full with three
        val (noteId, withId) = joined.newId()
        val below = withId.withNewRow(0, WidgetItem.BuiltIn(noteId, WidgetKind.Note), 100f, afterBlock = rows(joined)[1].id)
        assertFalse(below.canJoinUp(noteId))

        // and back into a row of its own, just below
        val split = joined.withItemSplit(search.id)
        assertEquals(listOf(search.id), split.rowOfItem(search.id)!!.items.map { it.id })
        assertEquals(2, split.pages[0].blocks.indexOfFirst { it.id == split.rowOfItem(search.id)!!.id })

        // heights stay between what the widgets allow
        val row = rows(layout)[1]
        assertEquals(row.maxHeight, layout.withRowHeight(row.id, 9999f).let { (it.block(row.id) as WidgetRow).height })
        assertEquals(row.minHeight, layout.withRowHeight(row.id, 1f).let { (it.block(row.id) as WidgetRow).height })

        // the width is shared, within limits
        val shared = layout.withSplit(row.id, 0, 0.99f).block(row.id) as WidgetRow
        val total = row.items.sumOf { it.weight.toDouble() }.toFloat()
        assertEquals(total * 0.82f, shared.items[0].weight, 0.01f)
        assertEquals(total, shared.items.sumOf { it.weight.toDouble() }.toFloat(), 0.01f)

        // moving
        val swapped = layout.withItemMoved(battery.id, 1)
        assertEquals(listOf(media.id, battery.id), (swapped.block(row.id) as WidgetRow).items.map { it.id })
        val up = layout.withBlockMoved(row.id, -1)
        assertEquals(row.id, up.pages[0].blocks[0].id)
    }

    @Test
    fun removingAndPages() {
        val media = rows(layout)[1].items[1]
        val without = layout.withoutItem(media.id)
        assertNull(without.item(media.id))
        // a row without widgets goes away
        val battery = rows(layout)[1].items[0]
        val empty = without.withoutItem(battery.id)
        assertEquals(3, empty.pages[0].blocks.size)

        // a block can go to a page that doesn't exist yet
        val row = rows(layout)[0]
        val moved = layout.withBlockOnPage(row.id, 4)
        assertEquals(5, moved.pages.size)
        assertEquals(4, moved.pageOf(row.id))
        // empty pages go away, but the one being edited stays
        assertTrue(moved.pages[3].blocks.isEmpty())
        assertEquals(5, moved.withoutEmptyPages(keep = 3).pages.size)
        assertEquals(4, moved.withoutEmptyPages().pages.size)
        // the first page always stays
        val firstEmpty = layout.copy(pages = listOf(HomePage(emptyList())) + layout.pages.drop(1))
        assertEquals(3, firstEmpty.withoutEmptyPages().pages.size)
    }

    @Test
    fun newBlocksGoWhereThereIsRoom() {
        val columns = 4
        val appRow = 88f
        val full = layout.contentHeight(0, columns, appRow)
        // the reference page is nearly full: a big widget goes to the next page
        assertEquals(1, layout.pageWithRoom(0, 200f, full + 50f, columns, appRow))
        assertEquals(0, layout.pageWithRoom(0, 40f, full + 50f, columns, appRow))
        // no page has room: a new one
        assertEquals(3, layout.pageWithRoom(0, 900f, 700f, columns, appRow))

        val (id, next) = layout.newId()
        val added = next.withNewRow(1, WidgetItem.BuiltIn(id, WidgetKind.Agenda), 160f, afterBlock = null)
        assertEquals(1, added.pageOf(added.rowOfItem(id)!!.id))
        assertEquals(id + 1, added.rowOfItem(id)!!.id)
        assertEquals(id + 2, added.nextId)
    }
}
