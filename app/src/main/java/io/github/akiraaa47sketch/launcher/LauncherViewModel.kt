package io.github.akiraaa47sketch.launcher

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.akiraaa47sketch.launcher.data.QuickSettings
import io.github.akiraaa47sketch.launcher.data.AgendaEvent
import io.github.akiraaa47sketch.launcher.data.AddResult
import io.github.akiraaa47sketch.launcher.data.AlbumLibrary
import io.github.akiraaa47sketch.launcher.data.PlayResult
import androidx.compose.ui.graphics.asAndroidBitmap
import io.github.akiraaa47sketch.launcher.data.AppCategory
import io.github.akiraaa47sketch.launcher.data.AppDrop
import io.github.akiraaa47sketch.launcher.data.AppGrid
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.AppLibrary
import io.github.akiraaa47sketch.launcher.data.AppRepository
import io.github.akiraaa47sketch.launcher.data.AppUsage
import io.github.akiraaa47sketch.launcher.data.BlockDrop
import io.github.akiraaa47sketch.launcher.data.CalendarRepository
import io.github.akiraaa47sketch.launcher.data.CalendarState
import io.github.akiraaa47sketch.launcher.data.DRAWER_KEY
import io.github.akiraaa47sketch.launcher.data.DefaultLayout
import io.github.akiraaa47sketch.launcher.data.HomeLayout
import io.github.akiraaa47sketch.launcher.data.IconLoader
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.LayoutStore
import io.github.akiraaa47sketch.launcher.data.LibraryFolder
import io.github.akiraaa47sketch.launcher.data.LyricsQuery
import io.github.akiraaa47sketch.launcher.data.LyricsRepository
import io.github.akiraaa47sketch.launcher.data.MediaRepository
import io.github.akiraaa47sketch.launcher.data.PageFits
import io.github.akiraaa47sketch.launcher.data.SettingsStore
import io.github.akiraaa47sketch.launcher.data.VolumeControl
import io.github.akiraaa47sketch.launcher.data.VolumeEvent
import io.github.akiraaa47sketch.launcher.data.Slot
import io.github.akiraaa47sketch.launcher.data.WallpaperRepository
import io.github.akiraaa47sketch.launcher.data.WeatherRepository
import io.github.akiraaa47sketch.launcher.data.WidgetHostManager
import io.github.akiraaa47sketch.launcher.data.WidgetItem
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.data.WidgetProvider
import io.github.akiraaa47sketch.launcher.data.WidgetRow
import io.github.akiraaa47sketch.launcher.ui.home.HomeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    val apps = AppRepository(application, viewModelScope)
    val icons = IconLoader(application, apps)
    private val layoutStore = LayoutStore(application)
    private val settingsStore = SettingsStore(application)
    val wallpapers = WallpaperRepository(application, viewModelScope)
    val weather = WeatherRepository(application)
    val media = MediaRepository(application)
    val lyrics = LyricsRepository(application)
    val widgets = WidgetHostManager(application)

    /** The albums of the albums widget (also added from the share sheet, see [ShareActivity]). */
    val albums = AlbumLibrary.get(application)
    private val calendarRepository = CalendarRepository(application)
    private val usage = AppUsage(application)

    val settings: StateFlow<LauncherSettings> = settingsStore.settings

    private val _calendar = MutableStateFlow<CalendarState>(CalendarState.NoEvents)
    val calendar: StateFlow<CalendarState> = _calendar.asStateFlow()

    private val _agenda = MutableStateFlow<List<AgendaEvent>?>(null)
    val agenda: StateFlow<List<AgendaEvent>?> = _agenda.asStateFlow()

    /** Emits when the home button is pressed while the launcher is already open. */
    val homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** The media volume, which the volume keys change here with the launcher's own bar. */
    val volume = VolumeControl(application)
    val volumeEvents = MutableSharedFlow<VolumeEvent>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** What the control center's switches show and change. */
    val quick = QuickSettings(application)

    /** Whether the volume keys show the launcher's bar now (not during a call, or when turned off). */
    fun handlesVolumeKeys(): Boolean = settings.value.volumeHud && volume.handlesKeys()

    fun volumeKey(up: Boolean) {
        volumeEvents.tryEmit(volume.step(up))
    }

    /** Something was just put on the home screen: it is shown, selected, in edit mode. */
    data class Added(val page: Int, val block: Long, val item: Long?)

    val added = MutableSharedFlow<Added>(extraBufferCapacity = 4)

    val home: StateFlow<HomeModel> = combine(apps.apps, layoutStore.layout) { list, layout ->
        HomeModel(layout ?: HomeLayout(), list.associateBy { it.key } + (DRAWER_KEY to AppInfo.DrawerButton))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeModel())

    val layout: HomeLayout? get() = layoutStore.layout.value

    /** The folders of the app library (see [AppLibrary]). */
    val library: StateFlow<List<LibraryFolder>> = combine(
        apps.apps,
        usage.usage,
        layoutStore.layout,
        settings.map { it.libraryOrder }.distinctUntilChanged(),
    ) { list, used, layout, order ->
        withContext(Dispatchers.Default) {
            AppLibrary.build(list, used, layout?.appKeys ?: emptyList(), System.currentTimeMillis(), order)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The folders of the library, in the order the user put them ([ids], the first first). */
    fun arrangeLibrary(ids: List<String>) = updateSettings { it.copy(libraryOrder = ids) }

    /** The folders of the library go back to the automatic order (the most used first). */
    fun resetLibraryOrder() = updateSettings { it.copy(libraryOrder = emptyList()) }

    /** An app was opened from the launcher: it is suggested more in the library. */
    fun opened(app: AppInfo) = usage.opened(app.key)

    init {
        apps.onPackageChanged = { icons.forget(it) }
        apps.start()
        viewModelScope.launch { wallpapers.load(settings.value.glass.blur) }
        viewModelScope.launch {
            apps.loaded.first { it }
            if (layoutStore.layout.value == null) {
                layoutStore.save(DefaultLayout.build(application, apps.apps.value))
            }
            // widgets left behind by a setup that never finished
            layoutStore.layout.value?.let { widgets.deleteUnused(it.hostedIds) }
        }
        // the lyrics of what plays, looked up only when a lyrics widget is on the home screen
        viewModelScope.launch {
            combine(
                media.state.map { LyricsQuery.of(it) }.distinctUntilChanged(),
                settings.map { it.lyricsOnline }.distinctUntilChanged(),
                layoutStore.layout.map { it?.hasWidget(WidgetKind.Lyrics) == true }.distinctUntilChanged(),
            ) { query, online, shown -> Triple(query, online, shown) }
                .collectLatest { (query, online, shown) ->
                    // a song skipped right away isn't looked up
                    if (query != null && online && shown) delay(350)
                    lyrics.load(query, online, shown)
                }
        }
        // the albums heard are kept for the albums widget (only while one is on the home screen)
        viewModelScope.launch {
            combine(
                media.state.map { s ->
                    if (s.active && s.isPlaying && s.album.isNotBlank()) Triple(s.packageName, s.album, s.albumArtist) else null
                }.distinctUntilChanged(),
                layoutStore.layout.map { it?.hasWidget(WidgetKind.Albums) == true }.distinctUntilChanged(),
            ) { heard, shown -> heard.takeIf { shown } }
                .collectLatest { heard ->
                    if (heard == null) return@collectLatest
                    // the cover comes a moment after the name with some players
                    delay(1_500)
                    val art = media.coverBitmap ?: runCatching { media.state.value.art?.asAndroidBitmap() }.getOrNull()
                    albums.heard(heard.first, heard.second, heard.third, art)
                }
        }
        viewModelScope.launch {
            while (isActive) {
                weather.refreshIfStale()
                delay(10 * 60 * 1000L)
            }
        }
    }

    fun onStart() = widgets.startListening()

    fun onStop() = widgets.stopListening()

    fun onResume() {
        media.start()
        refreshCalendar()
        wallpapers.checkSystemChanged()
        viewModelScope.launch { weather.refreshIfStale() }
    }

    fun onPause() = Unit

    fun refreshCalendar() {
        viewModelScope.launch {
            _calendar.value = calendarRepository.nextEventToday()
            _agenda.value = calendarRepository.upcoming()
        }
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

    // -------------------------------------------------------------- settings

    fun updateSettings(change: (LauncherSettings) -> LauncherSettings) {
        settingsStore.update(change)
        wallpapers.setBlur(settings.value.glass.blur)
    }

    // ---------------------------------------------------------------- layout

    private fun edit(change: (HomeLayout) -> HomeLayout) = layoutStore.update { change(it).tidy() }

    /** Removes grids of apps that have no places left, and empty pages. */
    private fun HomeLayout.tidy(): HomeLayout {
        val pages = pages.map { page ->
            page.copy(blocks = page.blocks.filter { it !is AppGrid || it.apps.isNotEmpty() })
        }
        return copy(pages = pages).withTidyFolders().withoutEmptyPages(keep = editingPage)
    }

    /** While editing, the page being edited is kept even if empty. */
    var editingPage: Int = -1

    fun place(slot: Slot, app: AppInfo?) = edit { it.withApp(slot, app?.key) }

    fun removeGridSlot(slot: Slot.Grid) = edit { it.withoutGridSlot(slot.block, slot.index) }

    /** Shows or hides the button that opens the drawer (see [HomeLayout.withDrawerButton]). */
    fun setDrawerButton(show: Boolean) = edit { it.withDrawerButton(show) }

    /** Adds the app to the last page of apps; false if it's already on the home screen. */
    fun addToHome(app: AppInfo): Boolean {
        val layout = layoutStore.layout.value ?: return false
        if (layout.contains(app.key)) return false
        edit { it.withAddedApp(app.key) }
        return true
    }

    /** Reference dp the pages have for blocks (measured by the home screen). */
    var pageCapacity: Float = 700f

    private fun appRowHeight(): Float {
        val s = settings.value
        return 64f * s.iconScale + if (s.showLabels) 24f else 6f
    }

    /** The page to put a new block of [height] on: [page] if it fits there, else the next with room. */
    private fun pageFor(layout: HomeLayout, page: Int, height: Float, after: Long?): Int =
        if (after != null) page
        else layout.pageWithRoom(page, HomeLayout.NEW_ROW_GAP + height, pageCapacity, settings.value.columns, appRowHeight())

    /** Adds one of the launcher's widgets and shows it selected (see [added]). */
    fun addBuiltIn(kind: WidgetKind, page: Int, after: Long?) {
        var result: Added? = null
        edit { layout ->
            val target = pageFor(layout, page, kind.height, after)
            val (itemId, next) = layout.newId()
            result = Added(target, next.nextId, itemId)
            next.withNewRow(target, WidgetItem.BuiltIn(itemId, kind), kind.height, after)
        }
        result?.let(::announce)
    }

    /** Adds a row of places for apps. */
    fun addAppGrid(page: Int, after: Long?) {
        var result: Added? = null
        edit { layout ->
            val target = pageFor(layout, page, appRowHeight(), after)
            result = Added(target, layout.nextId, null)
            layout.withNewAppGrid(target, after)
        }
        result?.let(::announce)
    }

    private fun announce(added: Added) {
        editingPage = added.page
        this.added.tryEmit(added)
    }

    fun finishEditing() {
        editingPage = -1
        edit { it }
    }

    /** Adds an empty page at the end (kept while editing) and returns it. */
    fun addPage(): Int {
        val index = layoutStore.layout.value?.pages?.size ?: return 0
        editingPage = index
        edit { it.withNewPage() }
        return index
    }

    fun setRowHeight(block: Long, height: Float) = edit { it.withRowHeight(block, height) }

    fun setSplit(block: Long, index: Int, fraction: Float) = edit { it.withSplit(block, index, fraction) }

    fun moveBlock(block: Long, delta: Int) = edit { it.withBlockMoved(block, delta) }

    fun moveItem(item: Long, delta: Int) = edit { it.withItemMoved(item, delta) }

    fun joinUp(item: Long) = edit { it.withItemJoinedUp(item) }

    fun splitOut(item: Long) = edit { it.withItemSplit(item) }

    fun moveToPage(block: Long, page: Int) = edit { it.withBlockOnPage(block, page) }

    /**
     * Whether a page still fits on the screen after a change (a page that was
     * already too full may stay as full as it was).
     */
    val fits: PageFits = { before, after, page ->
        val columns = settings.value.columns
        val row = appRowHeight()
        val height = after.contentHeight(page, columns, row)
        height <= pageCapacity + 0.5f || height <= before.contentHeight(page, columns, row) + 0.5f
    }

    /** Puts a dragged app where it was dropped (onto another: a folder); false if it can't go there. */
    fun moveApp(key: String, from: Slot, to: AppDrop): Boolean {
        var moved = false
        edit { layout ->
            val move = if (to is AppDrop.Into) {
                layout.withAppInto(key, from, to, folderName(key, layout.appAt(to.at)))
            } else {
                layout.withAppMoved(key, from, to, fits)
            }
            move?.also { moved = true }?.layout ?: layout
        }
        return moved
    }

    /** The name of a new folder: the kind of its two apps when they are alike. */
    private fun folderName(a: String, b: String?): String {
        val all = apps.apps.value
        val first = all.firstOrNull { it.key == a }?.category
        val second = all.firstOrNull { it.key == b }?.category
        return if (first != null && first == second && first != AppCategory.Other) first.title.substringBefore(" e ") else "Pasta"
    }

    fun renameFolder(key: String, name: String) = edit { it.withFolderName(key, name.take(40)) }

    /** The folder taken apart, its apps put back on the home screen. */
    fun undoFolder(key: String) = edit { it.withFolderUndone(key, fits) }

    fun takeOutOfFolder(slot: Slot.Folder) = edit { it.withAppOutOfFolder(slot, fits) }

    /** Puts a dragged widget where it was dropped; the row it ended in, or null. */
    fun moveWidget(item: Long, to: BlockDrop): Long? {
        var row: Long? = null
        edit { layout -> layout.withWidgetMoved(item, to, fits)?.also { row = it.row }?.layout ?: layout }
        return row
    }

    /** Puts a dragged block on [page] above [before] (or at the end); false if it doesn't fit. */
    fun moveBlockTo(block: Long, page: Int, before: Long?): Boolean {
        var moved = false
        edit { layout -> layout.withBlockMovedTo(block, page, before, fits)?.also { moved = true } ?: layout }
        return moved
    }

    fun setNote(item: Long, text: String) = edit { it.withNote(item, text) }
    fun setStyle(item: Long, style: String) = edit { it.withStyle(item, style) }
    fun setLook(item: Long, look: String) = edit { it.withLook(item, look) }

    /** Plays an album of the albums widget. */
    suspend fun playAlbum(key: String): PlayResult? {
        val album = albums.albums.value.firstOrNull { it.key == key } ?: return null
        return media.play(album)
    }

    suspend fun addAlbumLink(text: String): AddResult = albums.addLink(text)

    fun enableLyrics() = updateSettings { it.copy(lyricsOnline = true) }

    fun retryLyrics() {
        viewModelScope.launch { lyrics.retry() }
    }

    fun toggleGlass(item: Long) = edit { layout ->
        val hosted = layout.item(item) as? WidgetItem.Hosted ?: return@edit layout
        layout.withHostedGlass(item, !hosted.glass)
    }

    /** Removes a widget (or a whole block when [item] is null). */
    fun remove(block: Long, item: Long?) {
        val layout = layoutStore.layout.value ?: return
        val removed = if (item != null) listOfNotNull(layout.item(item))
        else (layout.block(block) as? WidgetRow)?.items.orEmpty()
        removed.filterIsInstance<WidgetItem.Hosted>().forEach { widgets.delete(it.appWidgetId) }
        edit { if (item != null) it.withoutItem(item) else it.withoutBlock(block) }
    }

    // --------------------------------------------------- other apps' widgets

    private class PendingWidget(val appWidgetId: Int, val info: AppWidgetProviderInfo, val page: Int, val after: Long?)

    private var pending: PendingWidget? = null

    suspend fun widgetProviders(): List<WidgetProvider> = withContext(Dispatchers.IO) { widgets.providers() }

    /**
     * Starts adding another app's widget. Returns the system dialog to show when
     * the user must allow it first, or null when it was allowed already.
     */
    fun beginWidget(provider: WidgetProvider, page: Int, after: Long?): Intent? {
        pending?.let { widgets.delete(it.appWidgetId) }
        val id = widgets.allocate()
        pending = PendingWidget(id, provider.info, page, after)
        return if (widgets.bindIfAllowed(id, provider.info)) null else widgets.bindIntent(id, provider.info)
    }

    /** After the widget is allowed: opens its setup screen if it has one, or adds it. */
    fun continueWidget(activity: Activity) {
        val p = pending ?: return
        if (widgets.needsSetup(p.info) && widgets.startSetup(activity, p.appWidgetId)) return
        finishWidget(true)
    }

    /** Ends the adding of a widget: adds it, or gives the place back to the system. */
    fun finishWidget(ok: Boolean) {
        val p = pending ?: return
        pending = null
        if (!ok) {
            widgets.delete(p.appWidgetId)
            return
        }
        val density = getApplication<Application>().resources.displayMetrics.density
        val height = (p.info.minHeight / density).coerceIn(60f, 400f) + 12f
        var result: Added? = null
        edit { layout ->
            val target = pageFor(layout, p.page, height, p.after)
            val (id, next) = layout.newId()
            result = Added(target, next.nextId, id)
            val item = WidgetItem.Hosted(id, p.appWidgetId, p.info.provider.flattenToString())
            next.withNewRow(target, item, height, p.after)
        }
        result?.let(::announce)
    }

    // ------------------------------------------------------------- wallpaper

    fun setGalleryWallpaper(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(wallpapers.setGallery(uri)) }
    }

    fun useOriginalWallpaper() {
        viewModelScope.launch { wallpapers.useOriginal() }
    }

    fun useSystemWallpaper(onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(wallpapers.useSystem()) }
    }

    fun applyWallpaperToSystem(onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(wallpapers.applyToSystem()) }
    }

    override fun onCleared() {
        apps.stop()
        media.stop()
        quick.stop()
        wallpapers.close()
    }
}
