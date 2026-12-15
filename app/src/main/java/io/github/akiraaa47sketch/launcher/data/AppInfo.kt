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
) {
    val packageName: String get() = component.packageName
}

/** A place on the home screen an app can live in. */
sealed interface Slot {
    data class Favorite(val index: Int) : Slot
    data class Dock(val index: Int) : Slot
    data class Page(val page: Int, val index: Int) : Slot
    data object Drawer : Slot
}
