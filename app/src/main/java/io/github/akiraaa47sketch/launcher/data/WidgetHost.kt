package io.github.akiraaa47sketch.launcher.data

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

/** A widget another app offers, for the widget picker. */
@Immutable
class WidgetProvider(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    /** Smallest size, in dp. */
    val minWidth: Int,
    val minHeight: Int,
) {
    val packageName: String get() = info.provider.packageName
    val key: String get() = info.provider.flattenToString()
}

/**
 * Hosts other apps' widgets (Spotify, Google, Calendar…) on the home screen:
 * lists them, asks the system for permission to show one, runs its setup screen
 * and makes its views.
 */
class WidgetHostManager(private val context: Context) {

    private val host = GlassWidgetHost(context.applicationContext, HOST_ID)
    val manager: AppWidgetManager = AppWidgetManager.getInstance(context)

    fun startListening() {
        runCatching { host.startListening() }
    }

    fun stopListening() {
        runCatching { host.stopListening() }
    }

    fun providers(): List<WidgetProvider> {
        val pm = context.packageManager
        val density = context.resources.displayMetrics.density
        val labels = HashMap<String, String>()
        return runCatching { manager.installedProviders }.getOrDefault(emptyList())
            .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
            .map { info ->
                val pkg = info.provider.packageName
                val appLabel = labels.getOrPut(pkg) {
                    runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                }
                WidgetProvider(
                    info = info,
                    label = runCatching { info.loadLabel(pm) }.getOrNull()?.takeIf { it.isNotBlank() } ?: appLabel,
                    appLabel = appLabel,
                    minWidth = (info.minWidth / density).roundToInt(),
                    minHeight = (info.minHeight / density).roundToInt(),
                )
            }
            .sortedWith(compareBy({ it.appLabel.lowercase() }, { it.label.lowercase() }))
    }

    fun info(appWidgetId: Int): AppWidgetProviderInfo? = runCatching { manager.getAppWidgetInfo(appWidgetId) }.getOrNull()

    fun allocate(): Int = host.allocateAppWidgetId()

    fun delete(appWidgetId: Int) {
        runCatching { host.deleteAppWidgetId(appWidgetId) }
    }

    /** Removes the widgets the host still has but the home screen doesn't use. */
    fun deleteUnused(used: Collection<Int>) {
        val all = runCatching { host.appWidgetIds }.getOrNull() ?: return
        for (id in all) if (id !in used) delete(id)
    }

    /** Binds without asking, if the user already allowed this launcher to add widgets. */
    fun bindIfAllowed(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean = runCatching {
        manager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, info.provider, null)
    }.getOrDefault(false)

    /** The system dialog that asks to allow the launcher to show the widget. */
    fun bindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)

    fun needsSetup(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        if (Build.VERSION.SDK_INT >= 28 &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
        ) {
            return false
        }
        return true
    }

    /** Opens the widget's own setup screen; the answer comes to the activity's onActivityResult. */
    fun startSetup(activity: Activity, appWidgetId: Int): Boolean = runCatching {
        host.startAppWidgetConfigureActivityForResult(activity, appWidgetId, 0, REQUEST_SETUP, null)
        true
    }.getOrDefault(false)

    fun createView(context: Context, appWidgetId: Int): GlassHostView? {
        val info = info(appWidgetId) ?: return null
        return runCatching { host.createView(context, appWidgetId, info) as GlassHostView }.getOrNull()
    }

    companion object {
        const val HOST_ID = 0x61A5
        const val REQUEST_SETUP = 0x3E7
    }
}

private class GlassWidgetHost(context: Context, id: Int) : AppWidgetHost(context, id) {
    override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        GlassHostView(context)
}

/**
 * A widget view that is told its size in dp. (A long press on it, to edit the
 * home screen, is caught by the home screen before the widget sees it.)
 */
class GlassHostView(context: Context) : AppWidgetHostView(context) {

    private var lastSize: SizeF? = null

    /** Tells the widget how big it is (dp), so it can pick its layout. */
    fun setSizeDp(width: Float, height: Float) {
        val size = SizeF(width, height)
        if (size == lastSize) return
        lastSize = size
        runCatching {
            if (Build.VERSION.SDK_INT >= 31) {
                updateAppWidgetSize(Bundle(), listOf(size))
            } else {
                @Suppress("DEPRECATION")
                updateAppWidgetSize(Bundle(), width.toInt(), height.toInt(), width.toInt(), height.toInt())
            }
        }
    }
}
