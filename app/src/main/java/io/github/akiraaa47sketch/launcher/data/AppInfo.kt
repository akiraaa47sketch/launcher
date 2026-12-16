package io.github.akiraaa47sketch.launcher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable

/** A launchable activity, as the launcher shows it. */
@Immutable
data class AppInfo(
    /** Stable id: "package/.Activity" (plus "#serial" for other profiles). */
    val key: String,
    val component: ComponentName,
    val user: UserHandle?,
    val label: String,
    val isMainProfile: Boolean = true,
    /** Its folder in the app library. */
    val category: AppCategory = AppCategory.Other,
    /** When it was installed (ms), 0 if unknown: the library shows the latest. */
    val installedAt: Long = 0L,
) {
    val packageName: String get() = component.packageName

    /** The drawer button, which the home screen shows and moves like an app. */
    val isDrawerButton: Boolean get() = key == DRAWER_KEY

    /** A folder of the home screen, shown and moved like an app (see [Folder]). */
    val isFolder: Boolean get() = isFolderKey(key)

    /** An app that can be opened (not the drawer button or a folder). */
    val isApp: Boolean get() = !isDrawerButton && !isFolder

    companion object {
        /** What the home screen knows of the drawer button. */
        val DrawerButton = AppInfo(
            key = DRAWER_KEY,
            component = ComponentName("io.github.akiraaa47sketch.launcher", "drawer"),
            user = null,
            label = "Apps",
        )

        /** What the home screen knows of a folder: its key and its name. */
        fun folder(key: String, name: String) = AppInfo(
            key = key,
            component = ComponentName("io.github.akiraaa47sketch.launcher", "folder"),
            user = null,
            label = name,
        )
    }
}

/** Where an app is: a place in a grid of the home screen, in the dock, or only in the drawer. */
sealed interface Slot {
    /** Place [index] of the grid [block] on [page]; [fixed] grids keep empty places. */
    data class Grid(val page: Int, val block: Long, val index: Int, val fixed: Boolean) : Slot
    data class Dock(val index: Int) : Slot

    /** Place [index] of the folder [folder] (its key). */
    data class Folder(val folder: String, val index: Int) : Slot
    data object Drawer : Slot
}
