package io.github.akiraaa47sketch.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Folders on the home screen: made by dropping an app on another, opened, taken apart. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FolderLayoutTest {

    // page 0: rows 1 (clock 2, weather 3), 4 (battery 5, media 6), 7 (search 8), favorites 9
    // page 1: apps 10, page 2: apps 11; dock x, -, z and the drawer button
    private val layout = HomeLayout.build(
        favorites = listOf("a", "b", null, "d", "e", "f", "g", "h"),
        dock = listOf("x", null, "z"),
        appPages = listOf(listOf("p1", "p2", "p3", "p4", "p5"), listOf("q1")),
        labels = emptyMap(),
    )

    private fun apps(layout: HomeLayout, block: Long) = (layout.block(block) as AppGrid).apps

    /** p3 dropped on p1: a folder of the two where p1 was. */
    private val made = layout.withAppInto("p3", Slot.Grid(1, 10, 2, false), AppDrop.Into(Slot.Grid(1, 10, 0, false)), "Social")!!
    private val folder = FOLDER_PREFIX + layout.nextId

    @Test
    fun twoAppsMakeAFolderWhereTheOneDroppedOnWas() {
        assertEquals(listOf(folder, "p2", "p4", "p5"), apps(made.layout, 10))
        assertEquals(Folder("Social", listOf("p1", "p3")), made.layout.folders[folder])
        assertEquals(Slot.Grid(1, 10, 0, false), made.at)
        assertTrue(isFolderKey(folder))
        assertEquals(layout.nextId + 1, made.layout.nextId)
        // the apps are still on the home screen, inside it
        assertTrue(made.layout.contains("p1"))
        assertTrue(made.layout.contains("p3"))
        assertEquals("p3", made.layout.appAt(Slot.Folder(folder, 1)))
        assertTrue(made.layout.appKeys.containsAll(listOf("p1", "p3")))

        // dropped on an app after it in a grid that closes its gaps: the place moves back with it
        val after = layout.withAppInto("p1", Slot.Grid(1, 10, 0, false), AppDrop.Into(Slot.Grid(1, 10, 3, false)), "Pasta")!!
        assertEquals(listOf("p2", "p3", folder, "p5"), apps(after.layout, 10))
        assertEquals(Folder("Pasta", listOf("p4", "p1")), after.layout.folders[folder])

        // in the dock and in a grid that keeps its gaps, the same
        val dock = layout.withAppInto("p1", Slot.Grid(1, 10, 0, false), AppDrop.Into(Slot.Dock(0)), "Pasta")!!
        assertEquals(listOf(folder, null, "z", DRAWER_KEY), dock.layout.dock)
        assertEquals(listOf("p2", "p3", "p4", "p5"), apps(dock.layout, 10))
        val fixed = layout.withAppInto("q1", Slot.Grid(2, 11, 0, false), AppDrop.Into(Slot.Grid(0, 9, 1, true)), "Pasta")!!
        assertEquals(listOf("a", folder, null, "d", "e", "f", "g", "h"), apps(fixed.layout, 9))
    }

    @Test
    fun moreAppsJoinAtTheEnd() {
        val fromDrawer = made.layout.withAppInto("n", Slot.Drawer, AppDrop.Into(Slot.Grid(1, 10, 0, false)), "x")!!
        assertEquals(listOf("p1", "p3", "n"), fromDrawer.layout.folders[folder]!!.apps)
        // the folder keeps its name
        assertEquals("Social", fromDrawer.layout.folders[folder]!!.name)
        val fromDock = made.layout.withAppInto("x", Slot.Dock(0), AppDrop.Into(Slot.Grid(1, 10, 0, false)), "x")!!
        assertEquals(listOf("p1", "p3", "x"), fromDock.layout.folders[folder]!!.apps)
        assertEquals(listOf(null, null, "z", DRAWER_KEY), fromDock.layout.dock)
    }

    @Test
    fun whatCantGoIntoAFolder() {
        val into = AppDrop.Into(Slot.Grid(1, 10, 0, false))
        // a folder into another, the drawer button, an app into its own folder or onto itself
        val other = made.layout.withAppInto("p4", Slot.Grid(1, 10, 2, false), AppDrop.Into(Slot.Grid(1, 10, 3, false)), "Outra")!!.layout
        val second = FOLDER_PREFIX + made.layout.nextId
        assertNull(other.withAppInto(second, Slot.Grid(1, 10, 2, false), into, "x"))
        assertNull(made.layout.withAppInto(DRAWER_KEY, Slot.Dock(3), into, "x"))
        assertNull(made.layout.withAppInto("p1", Slot.Folder(folder, 0), into, "x"))
        assertNull(layout.withAppInto("p1", Slot.Grid(1, 10, 0, false), into, "x"))
        // nothing there, or the drawer button there
        assertNull(layout.withAppInto("p1", Slot.Grid(1, 10, 0, false), AppDrop.Into(Slot.Dock(1)), "x"))
        assertNull(layout.withAppInto("p1", Slot.Grid(1, 10, 0, false), AppDrop.Into(Slot.Dock(3)), "x"))
        // moving into is only for withAppInto
        assertNull(layout.withAppMoved("p1", Slot.Grid(1, 10, 0, false), into))
    }

    @Test
    fun aFolderMovesLikeAnApp() {
        val moved = made.layout.withAppMoved(folder, Slot.Grid(1, 10, 0, false), AppDrop.Dock(1))!!
        assertEquals(listOf("x", folder, "z", DRAWER_KEY), moved.layout.dock)
        assertEquals(listOf("p2", "p4", "p5"), apps(moved.layout, 10))
        assertEquals(Folder("Social", listOf("p1", "p3")), moved.layout.folders[folder])
        // onto a full dock it swaps places with the app there, like an app
        val full = made.layout.copy(dock = listOf("x", "y", "z", DRAWER_KEY))
        val swapped = full.withAppMoved(folder, Slot.Grid(1, 10, 0, false), AppDrop.Dock(1))!!
        assertEquals(listOf("x", folder, "z", DRAWER_KEY), swapped.layout.dock)
        assertEquals(listOf("y", "p2", "p4", "p5"), apps(swapped.layout, 10))
        // but an app carried out of a folder doesn't: the other app would go into the folder
        assertNull(full.withAppMoved("p3", Slot.Folder(folder, 1), AppDrop.Dock(1)))
    }

    @Test
    fun takingAppsOutAndTheLastOneTakesItsPlace() {
        val three = made.layout.withAppInto("p4", Slot.Grid(1, 10, 2, false), AppDrop.Into(Slot.Grid(1, 10, 0, false)), "x")!!.layout
        assertEquals(listOf(folder, "p2", "p5"), apps(three, 10))
        // out of the folder: right after it
        val out = three.withAppOutOfFolder(Slot.Folder(folder, 1))
        assertEquals(listOf("p1", "p4"), out.folders[folder]!!.apps)
        assertEquals(listOf(folder, "p3", "p2", "p5"), apps(out, 10))
        // one app left: the folder becomes that app
        val last = out.withAppOutOfFolder(Slot.Folder(folder, 0))
        assertTrue(last.folders.isEmpty())
        assertEquals(listOf("p4", "p1", "p3", "p2", "p5"), apps(last, 10))
        // carried away (to the dock): the same
        val carried = made.layout.withAppMoved("p3", Slot.Folder(folder, 1), AppDrop.Dock(1))!!.layout
        assertEquals(listOf("x", "p3", "z", DRAWER_KEY), carried.dock)
        assertTrue(carried.folders.isEmpty())
        assertEquals(listOf("p1", "p2", "p4", "p5"), apps(carried, 10))
    }

    @Test
    fun undoingAFolderPutsItsAppsInItsPlace() {
        val three = made.layout.withAppInto("n", Slot.Drawer, AppDrop.Into(Slot.Grid(1, 10, 0, false)), "x")!!.layout
        val undone = three.withFolderUndone(folder)
        assertEquals(listOf("p1", "p3", "n", "p2", "p4", "p5"), apps(undone, 10))
        assertTrue(undone.folders.isEmpty())
        // no room on the page: the first takes its place, the others go to the last page of apps
        val tight = three.withFolderUndone(folder) { _, _, _ -> false }
        assertEquals(listOf("p1", "p2", "p4", "p5"), apps(tight, 10))
        assertTrue(tight.contains("p3"))
        assertTrue(tight.contains("n"))
        assertTrue(tight.folders.isEmpty())
        // in the dock
        val dock = layout.withAppInto("p1", Slot.Grid(1, 10, 0, false), AppDrop.Into(Slot.Dock(0)), "Pasta")!!.layout
        val fromDock = dock.withFolderUndone(folder)
        assertEquals("x", fromDock.dock[0])
        assertTrue(fromDock.contains("p1"))
    }

    @Test
    fun foldersNoLongerOnTheHomeScreenGoAway() {
        // taken off the home screen: its apps stay in the drawer only
        val removed = made.layout.withoutGridSlot(10, 0).withTidyFolders()
        assertTrue(removed.folders.isEmpty())
        assertFalse(removed.contains("p1"))
        // a folder of one app becomes that app
        val single = made.layout.copy(folders = mapOf(folder to Folder("Social", listOf("p1")))).withTidyFolders()
        assertEquals(listOf("p1", "p2", "p4", "p5"), apps(single, 10))
        assertTrue(single.folders.isEmpty())
        // tidy layouts stay as they are
        assertEquals(made.layout, made.layout.withTidyFolders())
    }

    @Test
    fun renamingAndSaving() {
        val renamed = made.layout.withFolderName(folder, "Jogos")
        assertEquals("Jogos", renamed.folders[folder]!!.name)
        assertEquals(renamed, renamed.withFolderName(folder, "Jogos"))
        // saved and read back
        val read = HomeLayout.fromJson(renamed.toJson())
        assertEquals(renamed, read)
        assertEquals(Folder("Jogos", listOf("p1", "p3")), read!!.folders[folder])
        // a new folder after reading gets a new key
        val next = read.withAppInto("p4", Slot.Grid(1, 10, 2, false), AppDrop.Into(Slot.Grid(1, 10, 3, false)), "x")!!
        assertEquals(2, next.layout.folders.size)
    }
}
