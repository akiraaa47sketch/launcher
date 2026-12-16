package io.github.akiraaa47sketch.launcher.island

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Android's own pop-up of a notification (the "heads-up"), hidden while the island
 * tells the notifications instead, so the two don't land on each other.
 *
 * Only an app given WRITE_SECURE_SETTINGS can do it, and that is given once from a
 * computer (see [GRANT_COMMAND]). What the phone had before is kept, and put back as
 * soon as the island stops telling the notifications (or the setting is turned off).
 */
internal object HeadsUp {
    /** Settings.Global.HEADS_UP_NOTIFICATIONS_ENABLED (hidden from the SDK). */
    private const val KEY = "heads_up_notifications_enabled"
    private const val PREFS = "heads_up"
    private const val SAVED = "saved"

    /** The command that gives the permission, for the launcher with [packageName]. */
    fun grantCommand(packageName: String) =
        "adb shell pm grant $packageName ${Manifest.permission.WRITE_SECURE_SETTINGS}"

    fun canChange(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    /** Whether the pop-ups are hidden by the launcher now. */
    fun hidden(context: Context): Boolean = prefs(context).contains(SAVED)

    /**
     * Hides the pop-ups ([hide] true) or puts back what the phone had. Does nothing
     * without the permission. Returns whether the pop-ups are hidden by the launcher now.
     */
    fun set(context: Context, hide: Boolean): Boolean {
        val prefs = prefs(context)
        val saved = prefs.contains(SAVED)
        if (hide == saved) return saved
        if (!canChange(context)) {
            // the permission was taken away: nothing can be put back
            if (!hide) prefs.edit().remove(SAVED).apply()
            return false
        }
        val resolver = context.contentResolver
        return if (hide) {
            val was = runCatching { Settings.Global.getInt(resolver, KEY) }.getOrDefault(1)
            // already off on the phone: nothing to hide, nothing to put back
            if (was == 0) return false
            val done = runCatching { Settings.Global.putInt(resolver, KEY, 0) }.getOrDefault(false)
            if (done) prefs.edit().putInt(SAVED, was).commit()
            done
        } else {
            val was = prefs.getInt(SAVED, 1)
            runCatching { Settings.Global.putInt(resolver, KEY, was) }
            prefs.edit().remove(SAVED).commit()
            false
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
