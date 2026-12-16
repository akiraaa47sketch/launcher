package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Lists the launchable apps of every profile and keeps the list current. */
class AppRepository(private val context: Context, private val scope: CoroutineScope) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val infos = ConcurrentHashMap<String, LauncherActivityInfo>()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    /** Bumped whenever an app changes, so icons get reloaded. */
    private val _iconVersion = MutableStateFlow(0)
    val iconVersion: StateFlow<Int> = _iconVersion.asStateFlow()

    var onPackageChanged: ((String) -> Unit)? = null

    private var reloadJob: Job? = null

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageAdded(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageChanged(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            packageNames.forEach { changed(it) }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            packageNames.forEach { changed(it) }
    }

    fun start() {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        reload()
    }

    fun stop() {
        launcherApps.unregisterCallback(callback)
    }

    private fun changed(packageName: String) {
        onPackageChanged?.invoke(packageName)
        _iconVersion.value++
        reload()
    }

    fun reload() {
        reloadJob?.cancel()
        reloadJob = scope.launch(Dispatchers.IO) {
            val me = Process.myUserHandle()
            val found = HashMap<String, LauncherActivityInfo>()
            val list = ArrayList<AppInfo>()
            val profiles = runCatching { launcherApps.profiles }.getOrDefault(listOf(me))
            val installTimes = HashMap<String, Long>()
            for (user in profiles) {
                val main = user == me
                val serial = if (main) 0L else userManager.getSerialNumberForUser(user)
                val activities = runCatching { launcherApps.getActivityList(null, user) }.getOrDefault(emptyList())
                for (info in activities) {
                    val component = info.componentName
                    if (component.packageName == context.packageName) continue
                    val key = component.flattenToShortString() + if (main) "" else "#$serial"
                    found[key] = info
                    val label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                        ?: component.packageName
                    val app = info.applicationInfo
                    @Suppress("DEPRECATION")
                    val category = AppCategories.of(
                        packageName = component.packageName,
                        label = label,
                        declared = app?.category ?: ApplicationInfo.CATEGORY_UNDEFINED,
                        isGame = app != null && app.flags and ApplicationInfo.FLAG_IS_GAME != 0,
                        isSystem = app != null && app.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                    )
                    val installed = installTimes.getOrPut(component.packageName) {
                        runCatching { info.firstInstallTime }.getOrDefault(0L)
                    }
                    list += AppInfo(key, component, user, label, main, category, installed)
                }
            }
            val collator = Collator.getInstance(Locale.forLanguageTag("pt-BR")).apply {
                strength = Collator.PRIMARY
            }
            list.sortWith { a, b -> collator.compare(a.label, b.label) }
            infos.clear()
            infos.putAll(found)
            _apps.value = list
            _loaded.value = true
        }
    }

    fun activityInfo(key: String): LauncherActivityInfo? = infos[key]

    fun find(key: String): AppInfo? = _apps.value.firstOrNull { it.key == key }

    fun launch(app: AppInfo, sourceBounds: Rect?, options: Bundle?): Boolean = try {
        launcherApps.startMainActivity(app.component, app.user ?: Process.myUserHandle(), sourceBounds, options)
        true
    } catch (e: Exception) {
        false
    }

    fun openDetails(app: AppInfo) {
        runCatching {
            launcherApps.startAppDetailsActivity(app.component, app.user ?: Process.myUserHandle(), null, null)
        }
    }

    fun isSystemApp(app: AppInfo): Boolean {
        val info = infos[app.key]?.applicationInfo ?: return true
        return info.flags and ApplicationInfo.FLAG_SYSTEM != 0
    }
}
