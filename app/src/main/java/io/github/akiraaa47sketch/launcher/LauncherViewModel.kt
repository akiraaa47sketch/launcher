package io.github.akiraaa47sketch.launcher

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.AppRepository
import io.github.akiraaa47sketch.launcher.data.CalendarRepository
import io.github.akiraaa47sketch.launcher.data.CalendarState
import io.github.akiraaa47sketch.launcher.data.DefaultLayout
import io.github.akiraaa47sketch.launcher.data.HomeLayout
import io.github.akiraaa47sketch.launcher.data.IconLoader
import io.github.akiraaa47sketch.launcher.data.LayoutStore
import io.github.akiraaa47sketch.launcher.data.MediaRepository
import io.github.akiraaa47sketch.launcher.data.WallpaperRepository
import io.github.akiraaa47sketch.launcher.data.WeatherRepository
import io.github.akiraaa47sketch.launcher.ui.home.HomeApps
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    val apps = AppRepository(application, viewModelScope)
    val icons = IconLoader(application, apps)
    private val layoutStore = LayoutStore(application)
    val wallpapers = WallpaperRepository(application)
    val weather = WeatherRepository(application)
    val media = MediaRepository(application)
    private val calendarRepository = CalendarRepository(application)

    private val _calendar = MutableStateFlow<CalendarState>(CalendarState.NoEvents)
    val calendar: StateFlow<CalendarState> = _calendar.asStateFlow()

    /** Emits when the home button is pressed while the launcher is already open. */
    val homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val home: StateFlow<HomeApps> = combine(apps.apps, layoutStore.layout) { list, layout -> resolve(list, layout) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeApps())

    init {
        apps.onPackageChanged = { icons.forget(it) }
        apps.start()
        viewModelScope.launch { wallpapers.load() }
        viewModelScope.launch {
            apps.loaded.first { it }
            if (layoutStore.layout.value == null) {
                layoutStore.save(DefaultLayout.build(application, apps.apps.value))
            }
        }
        viewModelScope.launch {
            while (isActive) {
                weather.refreshIfStale()
                delay(10 * 60 * 1000L)
            }
        }
    }

    private fun resolve(list: List<AppInfo>, layout: HomeLayout?): HomeApps {
        if (layout == null) return HomeApps()
        val byKey = list.associateBy { it.key }
        return HomeApps(
            favorites = layout.favorites.map { key -> key?.let { byKey[it] } },
            dock = layout.dock.map { key -> key?.let { byKey[it] } },
            pages = layout.pages.map { page -> page.mapNotNull { byKey[it] } }.filter { it.isNotEmpty() },
            labels = layout.labels,
        )
    }

    fun onResume() {
        media.start()
        refreshCalendar()
        viewModelScope.launch { weather.refreshIfStale() }
    }

    fun onPause() = Unit

    fun refreshCalendar() {
        viewModelScope.launch { _calendar.value = calendarRepository.nextEventToday() }
    }

    fun refreshWeather() {
        viewModelScope.launch { weather.refresh() }
    }

    fun hasCalendarPermission() = calendarRepository.hasPermission()

    /** True only the first time, so the permission dialog isn't shown on every start. */
    fun shouldAskPermissions(): Boolean {
        if (prefs.getBoolean("asked_permissions", false)) return false
        prefs.edit().putBoolean("asked_permissions", true).apply()
        return true
    }

    fun setWeatherCity(city: String) {
        weather.city = city
        weather.useLocation = false
        refreshWeather()
    }

    fun setUseLocation(use: Boolean) {
        weather.useLocation = use
        refreshWeather()
    }

    // ---------------------------------------------------------------- layout

    fun setFavorite(index: Int, app: AppInfo?) = layoutStore.update { it.withFavorite(index, app?.key) }

    fun setDock(index: Int, app: AppInfo?) = layoutStore.update { it.withDock(index, app?.key) }

    /** Adds the app to the last home page; false if it's already on the home screen. */
    fun addToHome(app: AppInfo): Boolean {
        val layout = layoutStore.layout.value ?: return false
        if (layout.contains(app.key)) return false
        layoutStore.save(layout.withAddedToPages(app.key))
        return true
    }

    fun removeFromPage(page: Int, app: AppInfo) = layoutStore.update { it.withRemovedFromPage(page, app.key) }

    // ------------------------------------------------------------- wallpaper

    fun setWallpaper(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(wallpapers.setCustom(uri)) }
    }

    fun resetWallpaper() {
        viewModelScope.launch { wallpapers.resetToDefault() }
    }

    fun applyWallpaperToSystem(onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(wallpapers.applyToSystem()) }
    }

    override fun onCleared() {
        apps.stop()
        media.stop()
    }
}
