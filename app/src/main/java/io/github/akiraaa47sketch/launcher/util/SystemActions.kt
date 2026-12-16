package io.github.akiraaa47sketch.launcher.util

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.annotation.RequiresApi
import io.github.akiraaa47sketch.launcher.media.MediaListenerService
import io.github.akiraaa47sketch.launcher.volume.VolumeKeyService

/** Intents to other apps and system screens, each with fallbacks. */
object SystemActions {

    private const val GOOGLE_APP = "com.google.android.googlequicksearchbox"
    const val RELEASES_URL = "https://github.com/akiraaa47sketch/launcher/releases/latest"

    private fun Context.tryStart(vararg intents: Intent): Boolean {
        for (intent in intents) {
            try {
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (e: ActivityNotFoundException) {
                // try the next one
            } catch (e: SecurityException) {
                // try the next one
            }
        }
        return false
    }

    fun openSearch(context: Context) {
        context.tryStart(
            Intent("android.search.action.GLOBAL_SEARCH").setPackage(GOOGLE_APP),
            Intent(Intent.ACTION_WEB_SEARCH).setPackage(GOOGLE_APP),
            Intent("android.search.action.GLOBAL_SEARCH"),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")),
        )
    }

    fun openVoiceSearch(context: Context) {
        context.tryStart(
            Intent(RecognizerIntent.ACTION_VOICE_SEARCH_HANDS_FREE).setPackage(GOOGLE_APP),
            Intent(RecognizerIntent.ACTION_WEB_SEARCH).setPackage(GOOGLE_APP),
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(RecognizerIntent.ACTION_WEB_SEARCH),
        )
    }

    fun openLens(context: Context) {
        context.tryStart(
            Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")).setPackage(GOOGLE_APP),
            Intent().setComponent(
                ComponentName(GOOGLE_APP, "com.google.android.apps.search.lens.LensExportedActivity"),
            ).putExtra("LensHomescreenShortcut", true),
            Intent.makeMainActivity(
                ComponentName("com.google.ar.lens", "com.google.vr.apps.ornament.app.lens.LensLauncherActivity"),
            ),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com")),
        )
    }

    fun openClock(context: Context) {
        context.tryStart(Intent(AlarmClock.ACTION_SHOW_ALARMS))
    }

    fun openCalendar(context: Context) {
        val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").also {
            ContentUris.appendId(it, System.currentTimeMillis())
        }.build()
        context.tryStart(
            Intent(Intent.ACTION_VIEW, uri),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR),
        )
    }

    fun openBattery(context: Context) {
        context.tryStart(
            Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
        )
    }

    fun openWeather(context: Context, city: String) {
        val q = Uri.encode("tempo $city")
        context.tryStart(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$q")),
        )
    }

    fun openNotificationAccess(context: Context) {
        val component = ComponentName(context, MediaListenerService::class.java).flattenToString()
        val detail = if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
        } else {
            null
        }
        context.tryStart(
            *listOfNotNull(detail, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)).toTypedArray(),
        )
    }

    /** The accessibility settings, with the volume service highlighted where the phone supports it. */
    fun openAccessibility(context: Context) {
        val component = ComponentName(context, VolumeKeyService::class.java).flattenToString()
        context.tryStart(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .putExtra(":settings:fragment_args_key", component)
                .putExtra(":settings:show_fragment_args", Bundle().apply { putString(":settings:fragment_args_key", component) }),
            Intent(Settings.ACTION_SETTINGS),
        )
    }

    fun openAppSettings(context: Context) {
        context.tryStart(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }

    /** "All files access", needed to read the phone's wallpaper on Android 13+. */
    @RequiresApi(30)
    fun openAllFilesAccess(context: Context) {
        context.tryStart(
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.fromParts("package", context.packageName, null)),
            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }

    fun openHomeSettings(context: Context) {
        context.tryStart(Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun uninstall(context: Context, packageName: String) {
        context.tryStart(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)))
    }

    fun openUrl(context: Context, url: String) {
        context.tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    /** Pulls down the notification shade (works on most phones). */
    @SuppressLint("WrongConstant")
    fun expandNotifications(context: Context) {
        runCatching {
            val service = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(service)
        }
    }
}
