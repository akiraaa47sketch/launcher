package io.github.akiraaa47sketch.launcher.ui

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.akiraaa47sketch.launcher.data.PullDown
import io.github.akiraaa47sketch.launcher.data.ScreenEffect
import io.github.akiraaa47sketch.launcher.data.OpenEffect
import io.github.akiraaa47sketch.launcher.data.ClockStyle
import io.github.akiraaa47sketch.launcher.data.AddResult
import io.github.akiraaa47sketch.launcher.data.PlayResult
import io.github.akiraaa47sketch.launcher.data.SPOTIFY
import io.github.akiraaa47sketch.launcher.data.WidgetLook
import io.github.akiraaa47sketch.launcher.ui.home.WidgetPreview
import io.github.akiraaa47sketch.launcher.R
import io.github.akiraaa47sketch.launcher.island.HeadsUp
import io.github.akiraaa47sketch.launcher.island.Notice
import io.github.akiraaa47sketch.launcher.ui.home.LocalCascade
import io.github.akiraaa47sketch.launcher.ui.home.TILE_CORNER
import io.github.akiraaa47sketch.launcher.ui.home.RevealShape
import io.github.akiraaa47sketch.launcher.ui.panel.ControlCenter
import io.github.akiraaa47sketch.launcher.ui.panel.ControlCenterBackdrop
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBody
import io.github.akiraaa47sketch.launcher.ui.panel.ControlCenterActions
import io.github.akiraaa47sketch.launcher.ui.panel.ControlCenterData
import io.github.akiraaa47sketch.launcher.ui.panel.PanelShortcut
import io.github.akiraaa47sketch.launcher.ui.panel.QuickTile
import kotlin.math.max
import android.Manifest
import android.app.Activity
import android.app.ActivityOptions
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.TransformOrigin
import kotlinx.coroutines.async
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.akiraaa47sketch.launcher.data.BlockDrop
import io.github.akiraaa47sketch.launcher.data.DrawerStyle
import io.github.akiraaa47sketch.launcher.data.HomeLayout
import io.github.akiraaa47sketch.launcher.data.VolumeSide
import io.github.akiraaa47sketch.launcher.data.WidgetRow
import io.github.akiraaa47sketch.launcher.ui.drag.AppDragSource
import io.github.akiraaa47sketch.launcher.ui.drag.DragController
import io.github.akiraaa47sketch.launcher.ui.drag.DragGhost
import io.github.akiraaa47sketch.launcher.ui.drag.DragPayload
import io.github.akiraaa47sketch.launcher.ui.drag.DragTarget
import io.github.akiraaa47sketch.launcher.ui.drag.DropZone
import io.github.akiraaa47sketch.launcher.ui.drag.DropZones
import io.github.akiraaa47sketch.launcher.ui.drag.dragHost
import io.github.akiraaa47sketch.launcher.ui.drawer.drawerTileSize
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import io.github.akiraaa47sketch.launcher.ui.volume.VolumeHud
import io.github.akiraaa47sketch.launcher.ui.volume.volumeFill
import io.github.akiraaa47sketch.launcher.volume.VolumeKeyService
import kotlinx.coroutines.delay
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.akiraaa47sketch.launcher.LauncherViewModel
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.GlassHostView
import io.github.akiraaa47sketch.launcher.data.IconTheme
import io.github.akiraaa47sketch.launcher.data.LocalIconSource
import io.github.akiraaa47sketch.launcher.data.Slot
import io.github.akiraaa47sketch.launcher.data.WidgetItem
import io.github.akiraaa47sketch.launcher.data.WidgetProvider
import io.github.akiraaa47sketch.launcher.ui.drawer.AppDrawer
import io.github.akiraaa47sketch.launcher.ui.drawer.LibraryMetrics
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.glass.WallpaperBackdrop
import io.github.akiraaa47sketch.launcher.island.LiveNotifications
import io.github.akiraaa47sketch.launcher.ui.home.Badges
import io.github.akiraaa47sketch.launcher.ui.home.EditActions
import io.github.akiraaa47sketch.launcher.ui.home.FolderPopup
import io.github.akiraaa47sketch.launcher.ui.home.LocalBadges
import io.github.akiraaa47sketch.launcher.ui.home.LocalFolders
import io.github.akiraaa47sketch.launcher.ui.home.OpenFolder
import io.github.akiraaa47sketch.launcher.ui.home.EditState
import io.github.akiraaa47sketch.launcher.ui.home.HomeActions
import io.github.akiraaa47sketch.launcher.ui.home.HomeScreen
import io.github.akiraaa47sketch.launcher.ui.home.HostedContent
import io.github.akiraaa47sketch.launcher.ui.home.LocalIconVersion
import io.github.akiraaa47sketch.launcher.ui.home.WidgetData
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.arrange as arrangeGlyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.home as homeGlyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.info
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pencil
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.swap
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.trash
import io.github.akiraaa47sketch.launcher.ui.sheets.AppSheetHeader
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSheet
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetRow
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTextField
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTitle
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import io.github.akiraaa47sketch.launcher.util.SystemActions
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import android.graphics.Rect as AndroidRect

private data class AppMenu(val app: AppInfo?, val slot: Slot)

/** Said when the drawer button is taken off the home screen. */
private const val DRAWER_BUTTON_GONE = "Botão da gaveta removido. Para trazer de volta: Configurações"

/**
 * The drawer opening: soft, with a hint of bounce at the end. It carries on with the
 * speed of the finger, and ends below a tenth of a pixel of movement, so the last
 * frames at 120 Hz don't jump to the end.
 */
private val DrawerOpenSpring = spring<Float>(dampingRatio = 0.84f, stiffness = 330f, visibilityThreshold = 0.0001f)

/** The drawer closing: a little quicker, and without bouncing back at the bottom. */
private val DrawerCloseSpring = spring<Float>(dampingRatio = 1f, stiffness = 400f, visibilityThreshold = 0.0001f)

private fun drawerSpring(open: Boolean) = if (open) DrawerOpenSpring else DrawerCloseSpring

/** The control center opening and closing: quick, with a hint of bounce. */
private val PanelSpring = spring<Float>(dampingRatio = 0.86f, stiffness = 420f, visibilityThreshold = 0.0005f)

/** The dive into an app's icon (see [OpenEffect.Dive]): quick, easing into it. */
private val DiveSpec = tween<Float>(320, easing = CubicBezierEasing(0.3f, 0f, 0.2f, 1f))

/** The app starts growing this long after the screen starts diving. */
private const val DIVE_LEAD_MS = 60L

/** The full control center springs a little more: its modules land with a small bounce. */
private val FullSpring = spring<Float>(dampingRatio = 0.76f, stiffness = 360f, visibilityThreshold = 0.0005f)

/** The part of the home screen above [bottom] (px): the rest is under the drawer. */
private class TopPart(private val bottom: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect(0f, 0f, size.width, bottom.coerceIn(0f, size.height)))

    override fun equals(other: Any?) = other is TopPart && other.bottom == bottom
    override fun hashCode() = bottom.hashCode()
}

/** Below the top edge of the drawer, its rounded corners still show the home screen. */
private val DRAWER_CORNER_ROOM = 64.dp

/** Where a new widget goes: below [after] on [page], or where there is room. */
private data class PickTarget(val page: Int, val after: Long?)

@Composable
fun LauncherRoot(vm: LauncherViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val home by vm.home.collectAsStateWithLifecycle()
    val allApps by vm.apps.apps.collectAsStateWithLifecycle()
    val weather by vm.weather.weather.collectAsStateWithLifecycle()
    val media by vm.media.state.collectAsStateWithLifecycle()
    val lyrics by vm.lyrics.state.collectAsStateWithLifecycle()
    val calendar by vm.calendar.collectAsStateWithLifecycle()
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val wallpaper by vm.wallpapers.wallpaper.collectAsStateWithLifecycle()
    val systemProblem by vm.wallpapers.systemProblem.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val iconVersion by vm.apps.iconVersion.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val albums by vm.albums.entries.collectAsStateWithLifecycle()
    val battery by rememberBatteryInfo()
    val now by rememberNow()
    val is24h = remember(now) { DateFormat.is24HourFormat(context) }
    val hasCalendar = remember(calendar, agenda) { vm.hasCalendarPermission() }

    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    // 0 closed .. 1 open: the drawer follows it (and the finger); it is made the first time it is needed
    val drawerProgress = remember { Animatable(if (drawerOpen) 1f else 0f) }
    var drawerComposed by remember { mutableStateOf(drawerOpen) }
    // the folders of the library being put in another order
    var arrangingLibrary by remember { mutableStateOf(false) }
    val drawerGrid = rememberLazyGridState()
    var rootHeight by remember { mutableFloatStateOf(1f) }
    var rootWidth by remember { mutableFloatStateOf(0f) }
    // the screen effects: the home screen coming back after an app, or after unlocking (0 → 1)
    val entrance = remember { Animatable(1f) }
    var entranceEffect by remember { mutableStateOf(ScreenEffect.None) }
    // the control center, pulled down over the home screen: 0 closed .. 1 open
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    val panelProgress = remember { Animatable(if (panelOpen) 1f else 0f) }
    val panelVelocity = remember { floatArrayOf(0f) }
    // the full control center, pulled down once more over the notifications: 0 hidden .. 1 open
    var fullOpen by rememberSaveable { mutableStateOf(false) }
    val fullProgress = remember { Animatable(if (fullOpen) 1f else 0f) }
    val fullVelocity = remember { floatArrayOf(0f) }
    // behind the menus: the wallpaper frosts and the home screen blurs
    val sheetFrost = remember { Animatable(0f) }
    // the home screen moving back behind the settings (not behind the menu of a held app: it may be carried)
    val recede = remember { Animatable(0f) }
    // an app opening: the whole screen dives toward its icon (0 → 1), around this point (0..1 of the screen)
    val dive = remember { Animatable(0f) }
    val divePivot = remember { floatArrayOf(0.5f, 0.5f) }
    val drag = remember { DragController(scope) }
    drag.graphics = LocalGraphicsContext.current
    var pickFor by remember { mutableStateOf<Slot?>(null) }
    var menu by remember { mutableStateOf<AppMenu?>(null) }
    var openFolder by remember { mutableStateOf<OpenFolder?>(null) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var edit by remember { mutableStateOf<EditState?>(null) }
    var noteFor by remember { mutableStateOf<Long?>(null) }
    // the digital clock whose look is being changed
    var clockFor by remember { mutableStateOf<Long?>(null) }
    // the widget whose look is being changed (any but the digital clock)
    var lookFor by remember { mutableStateOf<Long?>(null) }
    // a link of an album is being looked up
    var addingAlbum by remember { mutableStateOf(false) }
    var pickTarget by remember { mutableStateOf(PickTarget(0, null)) }
    var providers by remember { mutableStateOf<List<WidgetProvider>?>(null) }
    var useLocation by remember { mutableStateOf(vm.weather.useLocation) }
    var wantSystemWallpaper by remember { mutableStateOf(false) }
    var volumeEverywhere by remember { mutableStateOf(VolumeKeyService.isOn(context)) }

    // while something is carried the home screen shows where it would go
    val session = drag.session
    val shownLayout = session?.preview ?: home.layout
    val shownHome = if (shownLayout === home.layout) home else home.copy(layout = shownLayout)
    val pageCount by rememberUpdatedState(shownLayout.pages.size.coerceAtLeast(1))
    val pagerState = rememberPagerState { pageCount }

    // Android 15+: drawing the launcher asks for the fastest refresh rate (120 Hz), even
    // when no finger is on the screen (an animation started by a button)
    if (Build.VERSION.SDK_INT >= 35) {
        DisposableEffect(view, settings.highRefresh) {
            view.requestedFrameRate = if (settings.highRefresh) {
                android.view.View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
            } else {
                android.view.View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
            }
            onDispose { }
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val theme = remember(settings.colorMode, wallpaper?.tone) {
        ThemeColors(settings.colorMode.shift(wallpaper?.tone))
    }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    /** Opens a page of the system; false if there is none. */
    fun startIntent(intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    /** Starts the clock app's timer for [minutes] without opening it (its timers if it can't). */
    fun startClockTimer(minutes: Int) {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        if (startIntent(intent)) {
            toast(if (minutes == 1) "Timer de 1 minuto iniciado" else "Timer de $minutes minutos iniciado")
        } else if (!startIntent(Intent(AlarmClock.ACTION_SHOW_TIMERS))) {
            toast("Nenhum app de relógio encontrado")
        }
    }

    fun showClockTimers() {
        if (!startIntent(Intent(AlarmClock.ACTION_SHOW_TIMERS))) toast("Nenhum app de relógio encontrado")
    }

    fun hasLocationPermission() =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    // ----------------------------------------------------------- permissions

    val firstRunPermissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        vm.refreshWeather()
        vm.refreshCalendar()
    }
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refreshCalendar()
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            useLocation = true
            vm.setUseLocation(true)
        } else {
            toast("Sem localização: o clima usa a cidade escolhida")
        }
    }
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setGalleryWallpaper(uri) { ok -> if (!ok) toast("Não foi possível usar essa imagem") }
    }

    fun useSystemWallpaper() = vm.useSystemWallpaper { ok ->
        if (!ok) toast(vm.wallpapers.systemProblem.value?.message ?: "Não foi possível ler o papel de parede do celular")
    }

    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) useSystemWallpaper() else toast("Sem a permissão o papel de parede do celular não pode ser lido")
    }

    /** The phone's wallpaper can only be read with a permission (all files access on Android 13+). */
    fun chooseSystemWallpaper() {
        when {
            Build.VERSION.SDK_INT < 27 || vm.wallpapers.canReadSystem() -> useSystemWallpaper()
            Build.VERSION.SDK_INT < 33 -> storagePermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            else -> {
                wantSystemWallpaper = true
                toast("Ative a permissão para o Glass Launcher e volte")
                SystemActions.openAllFilesAccess(context)
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        volumeEverywhere = VolumeKeyService.isOn(context)
        if (wantSystemWallpaper) {
            wantSystemWallpaper = false
            if (vm.wallpapers.canReadSystem()) useSystemWallpaper()
            else toast("Sem a permissão o papel de parede do celular não pode ser lido")
        }
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) {
        if (vm.shouldAskPermissions()) {
            firstRunPermissions.launch(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.READ_CALENDAR),
            )
        }
    }

    // --------------------------------------------------------------- widgets

    val bindWidget = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && activity != null) vm.continueWidget(activity)
        else vm.finishWidget(false)
    }

    fun addProvider(provider: WidgetProvider, target: PickTarget) {
        val intent = vm.beginWidget(provider, target.page, target.after)
        when {
            intent != null -> runCatching { bindWidget.launch(intent) }.onFailure {
                vm.finishWidget(false)
                toast("Não foi possível adicionar esse widget")
            }
            activity != null -> vm.continueWidget(activity)
            else -> vm.finishWidget(true)
        }
    }

    LaunchedEffect(sheet) {
        if (sheet == Sheet.Widgets) providers = vm.widgetProviders()
    }

    suspend fun PagerState.showPage(page: Int) {
        withTimeoutOrNull(1000) { snapshotFlow { pageCount }.first { it > page } }
        animateScrollToPage(page.coerceAtMost(pageCount - 1))
    }

    // what was just added is shown selected, ready to be resized or moved
    LaunchedEffect(Unit) {
        vm.added.collect { added ->
            edit = EditState(added.block, added.item)
            pagerState.showPage(added.page)
        }
    }

    // while editing, the page on screen is the one kept even if it gets empty
    LaunchedEffect(edit != null) {
        if (edit != null) snapshotFlow { pagerState.settledPage }.collect { vm.editingPage = it }
    }

    fun startEditing(block: Long? = null, item: Long? = null) {
        vm.editingPage = pagerState.currentPage
        edit = EditState(block, item)
    }

    fun finishEditing() {
        edit = null
        vm.finishEditing()
    }

    // ------------------------------------------------------------- overlays

    /** Closes the top-most overlay; false if there was none. */
    fun closeOverlay(): Boolean {
        when {
            drag.session != null -> drag.cancel()
            sheet != null -> sheet = null
            panelOpen && fullOpen -> fullOpen = false
            panelOpen -> panelOpen = false
            menu != null -> menu = null
            openFolder != null -> openFolder = null
            drawerOpen -> {
                drawerOpen = false
                pickFor = null
            }
            edit?.block != null -> edit = EditState()
            edit != null -> finishEditing()
            else -> return false
        }
        focusManager.clearFocus()
        return true
    }

    LaunchedEffect(Unit) {
        vm.homePressed.collect {
            drag.cancel()
            val closedSomething = closeOverlay()
            sheet = null
            menu = null
            openFolder = null
            drawerOpen = false
            panelOpen = false
            pickFor = null
            if (edit != null) finishEditing()
            if (!closedSomething && pagerState.currentPage != 0) pagerState.animateScrollToPage(0)
        }
    }
    BackHandler { closeOverlay() }

    fun launch(app: AppInfo, bounds: AndroidRect?) {
        val effect = settings.openEffect
        val options = when (effect) {
            OpenEffect.System -> null
            OpenEffect.Soft -> ActivityOptions.makeCustomAnimation(context, R.anim.app_open_enter, R.anim.app_open_exit).toBundle()
            OpenEffect.Reveal -> bounds?.let {
                ActivityOptions.makeClipRevealAnimation(view, it.left, it.top, it.width(), it.height()).toBundle()
            }
            // the app grows out of its icon, as on the iPhone
            OpenEffect.Dive, OpenEffect.Icon -> bounds?.let {
                ActivityOptions.makeScaleUpAnimation(view, it.left, it.top, it.width(), it.height()).toBundle()
            }
        }
        val screenBounds = bounds?.let {
            val location = IntArray(2)
            view.getLocationOnScreen(location)
            AndroidRect(it).apply { offset(location[0], location[1]) }
        }

        fun start(): Boolean {
            val ok = vm.apps.launch(app, screenBounds, options)
            if (ok) vm.opened(app) else toast("Não foi possível abrir ${app.label}")
            return ok
        }
        if (effect != OpenEffect.Dive || bounds == null || view.width <= 0 || view.height <= 0) {
            start()
            return
        }
        // the screen dives toward the icon while the app grows out of it
        divePivot[0] = (bounds.exactCenterX() / view.width).coerceIn(0f, 1f)
        divePivot[1] = (bounds.exactCenterY() / view.height).coerceIn(0f, 1f)
        scope.launch {
            dive.snapTo(0f)
            val started = async {
                delay(DIVE_LEAD_MS)
                start()
            }
            dive.animateTo(1f, DiveSpec)
            // the app didn't come (or the launcher is still in front a while later): back
            if (!started.await()) {
                dive.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 300f))
                return@launch
            }
            delay(1500)
            if (view.hasWindowFocus()) dive.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 300f))
        }
    }

    /**
     * Lets the drawer go: it springs open or closed, keeping the speed of the finger
     * (progress/s). It starts moving in the frame the finger is lifted, not one later.
     */
    fun settleDrawer(open: Boolean, velocity: Float) {
        if (open != drawerOpen) {
            drawerOpen = open
            if (!open) {
                pickFor = null
                focusManager.clearFocus()
            }
        }
        scope.launch { drawerProgress.animateTo(if (open) 1f else 0f, drawerSpring(open), velocity) }
    }

    LaunchedEffect(drawerOpen) {
        if (drawerOpen) drawerComposed = true
        val target = if (drawerOpen) 1f else 0f
        // already going there (let go by the finger): it isn't started again
        if (drawerProgress.isRunning && drawerProgress.targetValue == target) return@LaunchedEffect
        if (drawerProgress.value == target) return@LaunchedEffect
        // opened by a button, back or home: from where it is, with the speed it has
        drawerProgress.animateTo(target, drawerSpring(drawerOpen))
    }

    /** How far the finger pulls down for the control center to be all open (px). */
    fun panelDistance() = (rootHeight * 0.42f).coerceAtLeast(1f)

    /** Lets the control center go: it springs open or closed, keeping the speed of the finger (progress/s). */
    fun settlePanel(open: Boolean, velocity: Float) {
        panelVelocity[0] = velocity
        if (open != panelOpen) {
            panelOpen = open
        } else {
            scope.launch { panelProgress.animateTo(if (open) 1f else 0f, PanelSpring, velocity) }
        }
    }

    LaunchedEffect(panelOpen) {
        // the full control center goes with the panel
        if (!panelOpen) fullOpen = false
        val velocity = panelVelocity[0]
        panelVelocity[0] = 0f
        panelProgress.animateTo(if (panelOpen) 1f else 0f, PanelSpring, velocity)
    }

    /** How far the finger pulls down for the full control center to be all open (px). */
    fun fullDistance() = (rootHeight * 0.3f).coerceAtLeast(1f)

    /** Lets the full control center go: it springs open or back to the notifications. */
    fun settleFull(open: Boolean, velocity: Float) {
        fullVelocity[0] = velocity
        if (open != fullOpen) {
            fullOpen = open
        } else {
            scope.launch { fullProgress.animateTo(if (open) 1f else 0f, FullSpring, velocity) }
        }
    }

    LaunchedEffect(fullOpen) {
        val velocity = fullVelocity[0]
        fullVelocity[0] = 0f
        fullProgress.animateTo(if (fullOpen) 1f else 0f, FullSpring, velocity)
    }
    val panelHidden by remember { derivedStateOf { panelProgress.value <= 0f } }

    val drawerHidden by remember { derivedStateOf { drawerProgress.value <= 0f } }
    val homeLayer = remember {
        Modifier.graphicsLayer {
            // the home screen moves back while the drawer comes, and isn't drawn under it
            val p = drawerProgress.value
            var visible = if (p >= 0.999f) 0f else 1f
            // and a little behind the settings, as on the iPhone
            var scale = (1f - 0.06f * p) * (1f - 0.035f * recede.value)
            val e = entrance.value
            when (entranceEffect) {
                ScreenEffect.Zoom -> scale *= 0.92f + 0.08f * e
                ScreenEffect.Rise -> {
                    translationY = (1f - e) * size.height * 0.14f
                    visible *= e.coerceIn(0f, 1f)
                }
                else -> Unit
            }
            scaleX = scale
            scaleY = scale
            // what the drawer covers isn't drawn (its glass hides it all): less to draw each frame
            if (p > 0.001f && visible > 0f) {
                val drawerTop = (1f - p) * size.height + DRAWER_CORNER_ROOM.toPx()
                val bottom = size.height / 2f + (drawerTop - translationY - size.height / 2f) / scale
                if (bottom < size.height) {
                    shape = TopPart(bottom)
                    clip = true
                }
            }
            // behind the menus and the control center it blurs (it fades a little before Android 12)
            val frost = max(sheetFrost.value, panelProgress.value).coerceIn(0f, 1f)
            if (frost > 0.001f) {
                if (Build.VERSION.SDK_INT >= 31) {
                    // a more solid control center blurs what is behind it more
                    val panelBlur = panelProgress.value * settings.panelOpacity * 14.dp.toPx()
                    val radius = frost * 20.dp.toPx() + panelBlur
                    renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                } else {
                    visible *= 1f - 0.4f * frost
                }
            }
            alpha = visible
        }
    }
    // the screen effects that take the wallpaper too: blurred into focus, a circle opening, from dark
    val screenLayer = remember {
        Modifier.graphicsLayer {
            val d = dive.value
            if (d > 0f) {
                // into the icon: closer, softer, darker
                val s = 1f + 0.22f * d
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(divePivot[0], divePivot[1])
                alpha = 1f - 0.45f * d
                if (Build.VERSION.SDK_INT >= 31) {
                    val radius = d * 16.dp.toPx()
                    if (radius > 0.5f) renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                }
                return@graphicsLayer
            }
            val e = entrance.value.coerceIn(0f, 1f)
            if (e >= 1f) return@graphicsLayer
            when (entranceEffect) {
                ScreenEffect.Blur -> if (Build.VERSION.SDK_INT >= 31) {
                    val radius = (1f - e) * 40.dp.toPx()
                    if (radius > 0.5f) renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                    alpha = 0.3f + 0.7f * e
                    val s = 1.05f - 0.05f * e
                    scaleX = s
                    scaleY = s
                } else {
                    alpha = e
                }
                ScreenEffect.Fade -> alpha = e
                ScreenEffect.Reveal -> {
                    clip = true
                    shape = RevealShape(e)
                }
                else -> Unit
            }
        }
    }
    val cascade: () -> Float = remember { { if (entranceEffect == ScreenEffect.Cascade) entrance.value else 1f } }
    val frost: () -> Float = remember { { max(sheetFrost.value, panelProgress.value) } }
    val drawerLayer = remember {
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = drawerProgress.value
                translationY = (1f - p) * size.height
                alpha = if (p <= 0f) 0f else 1f
            }
    }

    // the glass reads where it is while the drawer slides and the home screen moves back
    LaunchedEffect(Unit) {
        snapshotFlow { drawerProgress.value + entrance.value * 2f + recede.value * 4f }.collect {
            GlassPositions.refresh()
            withFrameNanos { }
            GlassPositions.refresh()
        }
    }

    // the drawer is made ahead of time, so that it opens at once
    LaunchedEffect(Unit) {
        delay(1500)
        drawerComposed = true
    }

    // ---------------------------------------------------------- screen effects

    // the screen went off since the home screen was last seen: it comes back as unlocked
    val wentDark = remember { booleanArrayOf(false) }
    // the launcher was left (an app was opened): it comes back as after an app
    val left = remember { booleanArrayOf(false) }
    // when it was last left (SystemClock.elapsedRealtime)
    val leftAt = remember { longArrayOf(0L) }
    // the effect the home screen was got ready for (it waits at its start, unseen), and the
    // wait for the home screen to be in sight to play it
    val pendingEffect = remember { arrayOfNulls<ScreenEffect>(1) }
    val pendingUnlock = remember { booleanArrayOf(false) }
    val entranceWait = remember { arrayOfNulls<Job>(1) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val windowInfo = LocalWindowInfo.current
    val keyguard = remember { context.getSystemService(KeyguardManager::class.java) }

    /**
     * Gets the home screen ready for [effect] while it can't be seen (it starts from
     * nothing); [unlock]: it plays once the lock screen has gone.
     */
    fun prepareEntrance(effect: ScreenEffect, unlock: Boolean) {
        entranceWait[0]?.cancel()
        entranceEffect = effect
        pendingEffect[0] = effect.takeIf { it != ScreenEffect.None }
        pendingUnlock[0] = unlock
        scope.launch { entrance.snapTo(if (effect == ScreenEffect.None) 1f else 0f) }
    }

    /** The home screen comes in with [effect]. */
    fun playEntrance(effect: ScreenEffect) {
        pendingEffect[0] = null
        entranceEffect = effect
        scope.launch {
            if (effect == ScreenEffect.None) {
                entrance.snapTo(1f)
                return@launch
            }
            entrance.snapTo(0f)
            entrance.animateTo(1f, entranceSpec(effect))
        }
    }

    /**
     * Plays the effect the home screen waits with as soon as it is in sight: its window
     * has the focus (the lock screen has it while it shows) and the phone says it is
     * unlocked. Phones tell these in any order, and some say "unlocked" before the home
     * screen is back, so nothing here waits for one message in particular; and the
     * home screen is never left at the start of an effect (blurred, dark) for long.
     */
    fun playWhenInSight() {
        if (pendingEffect[0] == null || entranceWait[0]?.isActive == true) return
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        entranceWait[0] = scope.launch {
            // the focus means the lock screen is gone (or going); without it, being unlocked
            // for a moment is enough (the notification shade may be over the home screen)
            var unlockedSince = 0L
            while (!windowInfo.isWindowFocused) {
                val now = SystemClock.uptimeMillis()
                when {
                    keyguard?.isKeyguardLocked == true -> unlockedSince = 0L
                    unlockedSince == 0L -> unlockedSince = now
                    now - unlockedSince > 500 -> break
                }
                delay(32)
            }
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@launch
            val effect = pendingEffect[0] ?: return@launch
            wentDark[0] = false
            left[0] = false
            playEntrance(effect)
        }
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                when (intent.action) {
                    // only when the home screen was on the screen (it may have just stopped because of it):
                    // back from the lock screen into an app, the launcher comes later as after an app
                    Intent.ACTION_SCREEN_OFF -> if (!left[0] || SystemClock.elapsedRealtime() - leftAt[0] < 2000) {
                        wentDark[0] = true
                        // ready under the lock screen, so that it doesn't show all at once first
                        prepareEntrance(settings.unlockEffect, unlock = true)
                    }
                    // some phones keep the home screen resumed while the screen is off
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> playWhenInSight()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    // the window getting the focus back (the lock screen went away)
    LaunchedEffect(Unit) {
        snapshotFlow { windowInfo.isWindowFocused }.collect { focused -> if (focused) playWhenInSight() }
    }
    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            left[0] = true
            leftAt[0] = SystemClock.elapsedRealtime()
            if (wentDark[0]) prepareEntrance(settings.unlockEffect, unlock = true)
            else prepareEntrance(settings.returnEffect, unlock = false)
            // the control center doesn't stay open behind an app
            panelOpen = false
            fullOpen = false
            scope.launch {
                panelProgress.snapTo(0f)
                fullProgress.snapTo(0f)
                // nor the dive into the app's icon: the screen is back in its place for the return
                dive.snapTo(0f)
            }
        }
    }
    LifecycleResumeEffect(Unit) {
        val back = pendingEffect[0]
        when {
            // back from an app: it comes in with the system's animation
            back != null && !pendingUnlock[0] -> {
                left[0] = false
                playEntrance(back)
            }
            back != null -> playWhenInSight()
            // anything left half-way (an effect cut short) is finished at once
            entrance.value < 1f && !entrance.isRunning -> scope.launch { entrance.snapTo(1f) }
        }
        if (dive.value > 0f && !dive.isRunning) scope.launch { dive.snapTo(0f) }
        onPauseOrDispose { entranceWait[0]?.cancel() }
    }

    val actions = remember {
        object : HomeActions {
            override fun openApp(app: AppInfo, bounds: AndroidRect?) {
                when {
                    app.isDrawerButton -> openDrawer()
                    app.isFolder -> openFolder = OpenFolder(app.key, bounds?.toRect())
                    else -> launch(app, bounds)
                }
            }

            override fun appMenu(app: AppInfo?, slot: Slot) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menu = AppMenu(app, slot)
            }

            override fun emptySlot(slot: Slot) {
                pickFor = slot
                drawerOpen = true
            }

            override fun openDrawer() {
                pickFor = null
                drawerOpen = true
            }

            override fun drawerPull(distance: Float) {
                if (distance > 0f) drawerComposed = true
                scope.launch { drawerProgress.snapTo((distance / rootHeight).coerceIn(0f, 1f)) }
            }

            override fun drawerRelease(distance: Float, velocity: Float) {
                val fraction = distance / rootHeight
                val open = velocity < -700f || (velocity < 700f && fraction > 0.3f)
                settleDrawer(open, -velocity / rootHeight)
            }

            override fun openSearch() = SystemActions.openSearch(context)
            override fun openVoice() = SystemActions.openVoiceSearch(context)
            override fun openLens() = SystemActions.openLens(context)
            override fun openClock() = SystemActions.openClock(context)

            override fun openCalendar() {
                if (vm.hasCalendarPermission()) {
                    SystemActions.openCalendar(context)
                } else {
                    calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                }
            }

            override fun weatherClick() {
                if (useLocation && !hasLocationPermission()) {
                    locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                } else {
                    vm.refreshWeather()
                    SystemActions.openWeather(context, weather?.city ?: vm.weather.city)
                }
            }

            override fun openBattery() = SystemActions.openBattery(context)
            override fun mediaPlayPause() = vm.media.playPause()
            override fun mediaNext() = vm.media.next()
            override fun mediaPrevious() = vm.media.previous()
            override fun mediaShuffle() = vm.media.toggleShuffle()
            override fun mediaOutput() = vm.media.openOutputSwitcher()
            override fun mediaSeek(ms: Long) = vm.media.seekTo(ms)
            override fun mediaJump(deltaMs: Long) = vm.media.jump(deltaMs)
            override fun mediaRepeat() = vm.media.cycleRepeat()
            override fun mediaQueueItem(id: Long) = vm.media.playQueueItem(id)
            override fun mediaAction(action: String) = vm.media.sendAction(action)

            override fun playAlbum(key: String) {
                scope.launch {
                    when (vm.playAlbum(key)) {
                        PlayResult.Opened -> toast("Abrindo no app de música…")
                        PlayResult.NotInstalled -> toast("O app desse álbum não está instalado")
                        else -> {}
                    }
                }
            }

            override fun manageAlbums() {
                sheet = Sheet.Albums
            }

            override fun enableLyrics() = vm.enableLyrics()
            override fun retryLyrics() = vm.retryLyrics()
            override fun widgetState(item: Long, state: String) = vm.setStyle(item, state)
            override fun startTimer(minutes: Int) = startClockTimer(minutes)
            override fun showTimers() = showClockTimers()

            override fun mediaOpen() {
                if (!vm.media.openPlayer()) toast("Abra um app de música para controlar por aqui")
            }

            override fun mediaGrantAccess() {
                sheet = Sheet.Music
            }

            override fun homeMenu() {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                sheet = Sheet.HomeMenu
            }

            override fun swipeDown() = SystemActions.expandNotifications(context)

            override fun doubleTap() {
                if (!settings.doubleTapLock) return
                when {
                    VolumeKeyService.lockScreen() -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    Build.VERSION.SDK_INT < 28 -> toast("Bloquear com dois toques precisa do Android 9 ou mais novo")
                    else -> {
                        // the lock needs the launcher's accessibility service: the page that tells how
                        toast("Para bloquear com dois toques, ligue o acesso de acessibilidade do Glass Launcher")
                        sheet = Sheet.Volume
                    }
                }
            }

            override fun panelPull(distance: Float) {
                if (settings.pullDown != PullDown.Panel) return
                if (distance <= 0f && panelProgress.value <= 0f) return
                scope.launch { panelProgress.snapTo((distance / panelDistance()).coerceIn(0f, 1f)) }
            }

            override fun panelRelease(distance: Float, velocity: Float, far: Boolean) {
                if (settings.pullDown != PullDown.Panel) {
                    if (far) swipeDown()
                    return
                }
                val fraction = distance / panelDistance()
                val open = velocity > 700f || (velocity > -700f && fraction > 0.35f)
                if (open) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                settlePanel(open, velocity / panelDistance())
            }

            override fun editNote(item: Long) {
                noteFor = item
                sheet = Sheet.Note
            }

            override fun editClock(item: Long) {
                clockFor = item
                sheet = Sheet.Clock
            }

            override fun editLook(item: Long) {
                lookFor = item
                sheet = Sheet.Look
            }

            override fun widgetLongPress(block: Long, item: Long?) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                startEditing(block, item)
            }
        }
    }

    val askedWrite = remember { longArrayOf(0L) }

    /** Brightness and rotation need a leave the user gives in the system's settings. */
    fun askWriteSettings() {
        val now = SystemClock.elapsedRealtime()
        if (now - askedWrite[0] < 2000) return
        askedWrite[0] = now
        toast("Permita que o Glass Launcher mude as configurações do sistema e volte")
        startIntent(vm.quick.writeSettingsAccess())
    }

    val panelActions = remember {
        object : ControlCenterActions {
            override fun dragBy(dy: Float) {
                scope.launch { panelProgress.snapTo((panelProgress.value + dy / panelDistance()).coerceIn(0f, 1f)) }
            }

            override fun dragEnd(velocity: Float) {
                val close = velocity < -700f || (velocity < 700f && panelProgress.value < 0.7f)
                settlePanel(!close, velocity / panelDistance())
            }

            override fun close() = settlePanel(false, 0f)

            override fun tile(tile: QuickTile) {
                val q = vm.quick
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                when (tile) {
                    // apps can't switch these themselves any more: the system's own panel opens
                    QuickTile.Wifi -> if (!q.toggleWifi()) startIntent(q.wifiPanel())
                    QuickTile.Data -> startIntent(q.internetPanel())
                    QuickTile.Bluetooth -> startIntent(q.bluetoothSettings())
                    QuickTile.Airplane -> startIntent(q.airplaneSettings())
                    QuickTile.Torch -> if (!q.toggleTorch()) toast("Não foi possível ligar a lanterna")
                    QuickTile.DoNotDisturb -> if (!q.toggleDnd()) {
                        toast("Permita o acesso ao Não perturbe para o Glass Launcher")
                        startIntent(q.dndAccessSettings())
                    }
                    QuickTile.Ringer -> if (!q.cycleRinger()) toast("O Android não deixou mudar o som")
                    QuickTile.Rotation -> if (!q.toggleRotation()) askWriteSettings()
                }
            }

            override fun tileSettings(tile: QuickTile) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val intent = when (tile) {
                    QuickTile.Wifi -> Intent(Settings.ACTION_WIFI_SETTINGS)
                    QuickTile.Data -> Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
                    QuickTile.Bluetooth -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    QuickTile.Airplane -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
                    QuickTile.Torch -> return
                    QuickTile.DoNotDisturb -> if (vm.quick.canChangeDnd()) {
                        Intent("android.settings.ZEN_MODE_SETTINGS")
                    } else {
                        vm.quick.dndAccessSettings()
                    }
                    QuickTile.Ringer -> Intent(Settings.ACTION_SOUND_SETTINGS)
                    QuickTile.Rotation -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
                }
                if (!startIntent(intent)) startIntent(Intent(Settings.ACTION_SETTINGS))
            }

            override fun brightness(value: Float) {
                if (!vm.quick.setBrightness(value)) askWriteSettings()
            }

            override fun autoBrightness() {
                if (!vm.quick.toggleAutoBrightness()) askWriteSettings()
            }

            override fun volume(): Float = vm.volume.level()
            override fun setVolume(value: Float): Float = vm.volume.set(value)
            override fun openSettings() {
                startIntent(Intent(Settings.ACTION_SETTINGS))
            }

            override fun systemShade() {
                settlePanel(false, 0f)
                SystemActions.expandNotifications(context)
            }

            override fun openNotice(notice: Notice) {
                val open = notice.open
                if (open == null) {
                    context.packageManager.getLaunchIntentForPackage(notice.packageName)?.let(::startIntent)
                } else {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= 34) {
                            val options = ActivityOptions.makeBasic()
                                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                            open.send(context, 0, null, null, null, null, options.toBundle())
                        } else {
                            open.send()
                        }
                    }.onFailure { context.packageManager.getLaunchIntentForPackage(notice.packageName)?.let(::startIntent) }
                }
                if (notice.autoCancel) LiveNotifications.cancel(notice.key)
                settlePanel(false, 0f)
            }

            override fun dismissNotice(notice: Notice) = LiveNotifications.cancel(notice.key)
            override fun clearAll() = LiveNotifications.cancelAll()

            override fun grantAccess() {
                settlePanel(false, 0f)
                sheet = Sheet.Music
            }

            override fun mediaPlayPause() = vm.media.playPause()
            override fun mediaNext() = vm.media.next()
            override fun mediaPrevious() = vm.media.previous()

            override fun mediaOpen() {
                settlePanel(false, 0f)
                if (!vm.media.openPlayer()) toast("Abra um app de música para controlar por aqui")
            }

            override fun fullDragBy(dy: Float) {
                scope.launch {
                    val f = fullProgress.value
                    val d = dy / fullDistance()
                    // pulled past open, it gives like rubber
                    val next = if (d > 0f && f >= 1f) f + d * 0.22f else f + d
                    fullProgress.snapTo(next.coerceIn(0f, 1.1f))
                }
            }

            override fun fullDragEnd(velocity: Float) {
                val f = fullProgress.value
                val open = velocity > 700f || (velocity > -700f && f > 0.4f)
                settleFull(open, velocity / fullDistance())
            }

            override fun closeFull() = settleFull(false, 0f)

            override fun shortcut(shortcut: PanelShortcut) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val q = vm.quick
                fun needAccess() {
                    toast("Ligue o acesso de acessibilidade do Glass Launcher para isso")
                    SystemActions.openAccessibility(context)
                }
                when (shortcut) {
                    PanelShortcut.Calculator -> {
                        val opened = startIntent(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))
                        if (!opened) {
                            // not every calculator says it is one: its name tells
                            val app = allApps.firstOrNull { it.label.contains("calc", ignoreCase = true) }
                            if (app != null) launch(app, null) else toast("Nenhuma calculadora encontrada")
                        }
                    }
                    PanelShortcut.Camera -> if (!startIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))) toast("Nenhuma câmera encontrada")
                    PanelShortcut.Alarm -> if (!startIntent(Intent(AlarmClock.ACTION_SHOW_ALARMS))) toast("Nenhum app de relógio encontrado")
                    PanelShortcut.Timers -> if (!startIntent(Intent(AlarmClock.ACTION_SHOW_TIMERS))) toast("Nenhum app de relógio encontrado")
                    PanelShortcut.Screenshot -> {
                        // the panel goes away first, so the screenshot shows what is under it
                        settlePanel(false, 0f)
                        scope.launch {
                            delay(700)
                            if (!VolumeKeyService.screenshot()) needAccess()
                        }
                    }
                    PanelShortcut.Location -> startIntent(q.locationSettings())
                    PanelShortcut.BatterySaver -> if (!startIntent(q.batterySaverSettings())) SystemActions.openBattery(context)
                    PanelShortcut.Mirror -> if (!startIntent(q.castSettings())) toast("O Android não tem a tela de espelhar")
                    PanelShortcut.Lock -> if (!VolumeKeyService.lockScreen()) needAccess()
                    PanelShortcut.Power -> if (!VolumeKeyService.powerMenu()) needAccess()
                    PanelShortcut.Battery -> SystemActions.openBattery(context)
                }
            }

            override fun startTimer(minutes: Int) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                startClockTimer(minutes)
            }
        }
    }

    val editActions = remember {
        object : EditActions {
            override fun select(block: Long?, item: Long?) {
                edit = EditState(block, item)
            }

            override fun rowHeight(block: Long, height: Float) = vm.setRowHeight(block, height)
            override fun split(block: Long, index: Int, fraction: Float) = vm.setSplit(block, index, fraction)
            override fun moveBlock(block: Long, delta: Int) = vm.moveBlock(block, delta)
            override fun moveItem(item: Long, delta: Int) = vm.moveItem(item, delta)

            override fun joinUp(item: Long) {
                vm.joinUp(item)
                vm.layout?.rowOfItem(item)?.let { edit = EditState(it.id, item) }
            }

            override fun splitOut(item: Long) {
                vm.splitOut(item)
                vm.layout?.rowOfItem(item)?.let { edit = EditState(it.id, item) }
            }

            override fun toPage(block: Long, page: Int) {
                vm.moveToPage(block, page)
                val target = vm.layout?.pageOf(block)?.takeIf { it >= 0 } ?: return
                vm.editingPage = target
                scope.launch { pagerState.showPage(target) }
            }

            override fun remove(block: Long, item: Long?) {
                vm.remove(block, item)
                edit = EditState()
            }

            override fun editNote(item: Long) = actions.editNote(item)
            override fun editClock(item: Long) = actions.editClock(item)
            override fun editLook(item: Long) = actions.editLook(item)
            override fun toggleGlass(item: Long) = vm.toggleGlass(item)

            override fun addWidget(page: Int, after: Long?) {
                pickTarget = PickTarget(page, after)
                sheet = Sheet.Widgets
            }

            override fun addPage() {
                val page = vm.addPage()
                edit = EditState()
                scope.launch { pagerState.showPage(page) }
            }

            override fun wallpaper() {
                sheet = Sheet.Wallpaper
            }

            override fun done() = finishEditing()
        }
    }

    // ------------------------------------------------------------ drag & drop

    drag.layout = { vm.layout ?: HomeLayout() }
    drag.fits = vm.fits
    drag.zonesFor = { payload ->
        when (payload) {
            is DragPayload.App -> buildList {
                if (payload.from !is Slot.Drawer) add(DropZone.Remove)
                if (payload.app.isApp && !vm.apps.isSystemApp(payload.app)) add(DropZone.Uninstall)
            }
            else -> listOf(DropZone.Remove)
        }
    }
    drag.onStart = { payload ->
        menu = null
        focusManager.clearFocus()
        when (payload) {
            is DragPayload.App -> when (payload.from) {
                Slot.Drawer -> {
                    pickFor = null
                    drawerOpen = false
                }
                // carried out of a folder: the folder closes
                is Slot.Folder -> openFolder = null
                else -> Unit
            }
            is DragPayload.Widget -> edit = EditState(payload.row, payload.item)
            is DragPayload.Block -> edit = EditState(payload.block)
        }
    }
    drag.onTarget = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    drag.onDrop = { payload, target ->
        when (payload) {
            is DragPayload.App -> when (target) {
                is DragTarget.App -> if (vm.moveApp(payload.app.key, payload.from, target.drop)) vm.layout else null
                is DragTarget.Zone -> {
                    if (target.zone == DropZone.Uninstall) {
                        SystemActions.uninstall(context, payload.app.packageName)
                    } else {
                        vm.place(payload.from, null)
                        if (payload.app.isDrawerButton) toast(DRAWER_BUTTON_GONE)
                    }
                    null
                }
                is DragTarget.Block -> null
            }
            is DragPayload.Widget -> when (target) {
                is DragTarget.Block -> vm.moveWidget(payload.item, target.drop)?.let { row ->
                    edit = EditState(row, payload.item)
                    vm.layout
                }
                is DragTarget.Zone -> {
                    vm.remove(payload.row, payload.item)
                    edit = EditState()
                    null
                }
                is DragTarget.App -> null
            }
            is DragPayload.Block -> when (target) {
                is DragTarget.Block -> (target.drop as? BlockDrop.Between)?.let { d ->
                    if (vm.moveBlockTo(payload.block, d.page, d.before)) vm.layout else null
                }
                is DragTarget.Zone -> {
                    vm.remove(payload.block, null)
                    edit = EditState()
                    null
                }
                is DragTarget.App -> null
            }
        }
    }
    drag.flipPage = { side ->
        val page = pagerState.currentPage + side
        if (page in 0 until pagerState.pageCount) pagerState.animateScrollToPage(page)
    }
    drag.showPage = { page, animate ->
        if (animate) scope.launch { pagerState.animateScrollToPage(page) } else pagerState.requestScrollToPage(page)
    }

    // the pictures of widgets that are gone are let go
    LaunchedEffect(home.layout) {
        drag.keepSnapshots(
            home.layout.pages.flatMap { page ->
                page.blocks.flatMap { block -> listOf(block.id) + ((block as? WidgetRow)?.items?.map { it.id } ?: emptyList()) }
            }.toSet(),
        )
    }

    // the icons of the drawer are made before it is opened
    val density = LocalDensity.current
    val drawerIconPx = with(density) { (drawerTileSize(settings.columns, settings.iconScale) * 0.8f).roundToPx() }
    val libraryStyle = settings.drawerStyle == DrawerStyle.Library
    LaunchedEffect(allApps, drawerIconPx, libraryStyle) {
        delay(800)
        if (!libraryStyle) vm.icons.preload(allApps.map { it.key }, drawerIconPx)
    }
    // the library: the big apps of each folder and the small ones of its corner
    LaunchedEffect(library, rootWidth, libraryStyle) {
        if (!libraryStyle || rootWidth <= 0f) return@LaunchedEffect
        delay(800)
        val m = LibraryMetrics(with(density) { rootWidth.toDp() })
        val big = with(density) { m.bigIcon.roundToPx() }
        val small = with(density) { m.smallIcon.roundToPx() }
        vm.icons.preload(library.flatMap { folder -> folder.apps.take(4).map { it.key } }.distinct(), big)
        vm.icons.preload(library.flatMap { folder -> folder.apps.drop(3).take(4).map { it.key } }.distinct(), small)
    }

    val hosted: HostedContent = remember {
        { item, modifier -> HostedWidget(vm, item, modifier) }
    }

    val mediaSourceLabel = media.packageName?.let { pkg -> allApps.firstOrNull { it.packageName == pkg }?.label }
    val data = WidgetData(
        now = now,
        is24h = is24h,
        calendar = calendar,
        agenda = agenda,
        hasCalendar = hasCalendar,
        weather = weather,
        battery = battery,
        media = media,
        mediaSourceLabel = mediaSourceLabel,
        lyrics = lyrics,
        live = settings.liveWidgets,
        albums = albums,
    )
    // the sheet shown last (its look is kept while it slides away)
    val lastSheet = remember { arrayOfNulls<Sheet>(1) }
    if (sheet != null) lastSheet[0] = sheet
    // the menus are frosted glass: what is behind them blurs (not behind the appearance sliders, to see them work)
    val frostedSheet = (sheet != null && sheet != Sheet.Appearance) || menu != null
    LaunchedEffect(frostedSheet) {
        sheetFrost.animateTo(if (frostedSheet) 1f else 0f, SheetFrostSpring)
    }
    val receded = sheet != null && sheet != Sheet.Appearance
    LaunchedEffect(receded) {
        recede.animateTo(if (receded) 1f else 0f, SheetFrostSpring)
    }

    // the control center listens to the switches only while it shows
    LifecycleStartEffect(panelHidden) {
        val listening = !panelHidden
        if (listening) vm.quick.start()
        onStopOrDispose { if (listening) vm.quick.stop() }
    }
    val quick by vm.quick.state.collectAsStateWithLifecycle()
    val shade by LiveNotifications.shade.collectAsStateWithLifecycle()

    val badgeCounts by LiveNotifications.badges.collectAsStateWithLifecycle()
    val badges = remember(badgeCounts, settings.badges) { Badges(badgeCounts, settings.badges) }
    // the icons in the launcher's colour: other pictures, so every icon is loaded again
    // the icons with a background take the roundness of the glass tiles, so that they fit in them
    val iconTheme = IconTheme(
        settings.themedIcons, settings.themedAll, theme.themedIcon.toArgb(),
        corner = IconTheme.cornerFor(TILE_CORNER * settings.glass.cornerScale),
    )
    vm.icons.theme = iconTheme
    CompositionLocalProvider(
        LocalIconSource provides vm.icons,
        LocalIconVersion provides iconVersion * 31 + iconTheme.hashCode(),
        LocalFolders provides shownHome.layout.folders,
        LocalBadges provides badges,
        LocalCascade provides cascade,
    ) {
        WallpaperBackdrop(
            sharp = wallpaper?.sharp,
            blurred = wallpaper?.blurred,
            modifier = screenLayer,
            settings = settings.glass,
            theme = theme,
            glassDarkening = wallpaper?.tone?.glassDarkening ?: 0f,
            frost = frost,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged {
                        rootHeight = it.height.toFloat().coerceAtLeast(1f)
                        rootWidth = it.width.toFloat()
                    }
                    .dragHost(drag),
            ) {
                GlassBody(settings.homeGlass) {
                HomeScreen(
                    modifier = homeLayer,
                    model = shownHome,
                    data = data,
                    settings = settings,
                    pagerState = pagerState,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    actions = actions,
                    edit = edit,
                    editActions = editActions,
                    hosted = hosted,
                    onCapacity = { vm.pageCapacity = it },
                    drag = drag,
                    pageEffect = settings.pageEffect,
                )
                }

                if (drawerComposed) {
                    Box(drawerLayer.then(if (drawerHidden) Modifier.clearAndSetSemantics { } else Modifier)) {
                        GlassBody(settings.drawerGlass) {
                        AppDrawer(
                            apps = allApps,
                            labels = home.layout.labels,
                            topInset = topInset,
                            bottomInset = bottomInset,
                            pickTitle = if (pickFor != null) "Escolha um app" else null,
                            onApp = { app, bounds ->
                                val slot = pickFor
                                if (slot != null) {
                                    vm.place(slot, app)
                                    pickFor = null
                                } else {
                                    launch(app, bounds)
                                }
                                focusManager.clearFocus()
                                drawerOpen = false
                            },
                            onAppLongPress = { app ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                menu = AppMenu(app, Slot.Drawer)
                            },
                            onClose = {
                                focusManager.clearFocus()
                                drawerOpen = false
                                pickFor = null
                            },
                            columns = settings.columns,
                            iconScale = settings.iconScale,
                            showLabels = settings.showLabels,
                            gridState = drawerGrid,
                            progress = { drawerProgress.value },
                            onDragBy = { dy ->
                                scope.launch { drawerProgress.snapTo((drawerProgress.value - dy / rootHeight).coerceIn(0f, 1f)) }
                            },
                            onDragEnd = { velocity ->
                                val close = velocity > 700f || (velocity > -700f && drawerProgress.value < 0.75f)
                                settleDrawer(!close, -velocity / rootHeight)
                            },
                            dragSource = remember(drag) {
                                AppDragSource { app, start -> drag.start(DragPayload.App(app, Slot.Drawer), start) }
                            },
                            visible = !drawerHidden,
                            style = settings.drawerStyle,
                            library = library,
                            arranging = arrangingLibrary,
                            onArranging = { arrangingLibrary = it },
                            onArranged = vm::arrangeLibrary,
                            onResetOrder = if (settings.libraryOrder.isNotEmpty()) vm::resetLibraryOrder else null,
                        )
                        }
                    }
                }

                GlassBody(settings.homeGlass) {
                FolderPopup(
                    open = openFolder,
                    model = shownHome,
                    settings = settings,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    onClose = {
                        focusManager.clearFocus()
                        openFolder = null
                    },
                    onApp = { app, bounds ->
                        openFolder = null
                        launch(app, bounds)
                    },
                    onAppMenu = { app, slot -> actions.appMenu(app, slot) },
                    onRename = vm::renameFolder,
                    drag = drag,
                )
                }

                // the control center, pulled down over the home screen
                if (!panelHidden) {
                    ControlCenterBackdrop(settings.panelOpacity, progress = { panelProgress.value }, full = { fullProgress.value })
                    ControlCenter(
                        data = ControlCenterData(
                            now = now,
                            is24h = is24h,
                            battery = battery,
                            quick = quick,
                            media = media,
                            notices = shade,
                            hasAccess = media.hasAccess,
                        ),
                        actions = panelActions,
                        progress = { panelProgress.value },
                        topInset = topInset,
                        bottomInset = bottomInset,
                        opacity = settings.panelOpacity,
                        full = { fullProgress.value },
                    )
                }

                if (settings.showFps) {
                    FpsMeter(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = topInset + 2.dp, end = 10.dp),
                    )
                }

                DropZones(drag, topInset)
                DragGhost(drag)

                GlassSheet(value = menu, onDismiss = { menu = null }, bottomInset = bottomInset) { current ->
                    val app = current.app
                    if (app != null) AppSheetHeader(app, home.label(app)) else SheetTitle("Espaço livre")
                    when (val slot = current.slot) {
                        is Slot.Grid, is Slot.Dock -> if (app?.isFolder == true) {
                            SheetRow("Renomear pasta", { pencil(it) }) {
                                menu = null
                                openFolder = OpenFolder(app.key, rename = true)
                            }
                            SheetRow("Desfazer pasta", { swap(it) }) {
                                menu = null
                                vm.undoFolder(app.key)
                            }
                            SheetRow("Remover daqui", { close(it) }) {
                                menu = null
                                vm.place(slot, null)
                                toast("Os apps continuam na gaveta")
                            }
                        } else {
                            SheetRow(if (app != null) "Trocar app" else "Escolher app", { swap(it) }) {
                                menu = null
                                pickFor = slot
                                drawerOpen = true
                            }
                            if (app != null || (slot is Slot.Grid && slot.fixed)) {
                                SheetRow(if (app != null) "Remover daqui" else "Tirar este espaço", { close(it) }) {
                                    menu = null
                                    if (app == null && slot is Slot.Grid) vm.removeGridSlot(slot) else vm.place(slot, null)
                                    if (app?.isDrawerButton == true) toast(DRAWER_BUTTON_GONE)
                                }
                            }
                            if (slot is Slot.Grid) {
                                SheetRow("Editar tela inicial", { pencil(it) }) {
                                    menu = null
                                    startEditing(slot.block)
                                }
                            }
                        }
                        is Slot.Folder -> {
                            SheetRow("Tirar da pasta", { homeGlyph(it) }) {
                                menu = null
                                vm.takeOutOfFolder(slot)
                            }
                        }
                        Slot.Drawer -> if (app != null) {
                            SheetRow("Adicionar à tela inicial", { homeGlyph(it) }) {
                                menu = null
                                toast(if (vm.addToHome(app)) "Adicionado à tela inicial" else "Já está na tela inicial")
                            }
                            if (libraryStyle && pickFor == null) {
                                SheetRow("Organizar pastas", { arrangeGlyph(it) }, "Mude as pastas da biblioteca de lugar") {
                                    menu = null
                                    arrangingLibrary = true
                                }
                            }
                        }
                    }
                    if (app != null && app.isApp) {
                        SheetRow("Informações do app", { info(it) }) {
                            menu = null
                            vm.apps.openDetails(app)
                        }
                        if (!vm.apps.isSystemApp(app)) {
                            SheetRow("Desinstalar", { trash(it) }, destructive = true) {
                                menu = null
                                SystemActions.uninstall(context, app.packageName)
                            }
                        }
                    }
                }

                val appearance = lastSheet[0] == Sheet.Appearance
                GlassSheet(
                    value = sheet,
                    onDismiss = { sheet = null },
                    bottomInset = bottomInset,
                    // the home screen stays visible behind the appearance sliders
                    scrim = if (appearance) 0.15f else 1f,
                    maxHeight = if (appearance) 0.56f else 0.88f,
                ) { current ->
                    when (current) {
                        Sheet.HomeMenu -> HomeMenuContent(
                            onEdit = {
                                sheet = null
                                startEditing()
                            },
                            onWidgets = {
                                pickTarget = PickTarget(pagerState.currentPage, null)
                                sheet = Sheet.Widgets
                            },
                            onWallpaper = { sheet = Sheet.Wallpaper },
                            onAppearance = { sheet = Sheet.Appearance },
                            onSettings = { sheet = Sheet.Settings },
                        )

                        Sheet.Appearance -> AppearanceContent(
                            settings,
                            notificationAccess = media.hasAccess,
                            update = vm::updateSettings,
                            onArrangeLibrary = {
                                sheet = null
                                pickFor = null
                                arrangingLibrary = true
                                drawerOpen = true
                            },
                        )

                        Sheet.Wallpaper -> WallpaperContent(
                            source = remember(wallpaper, systemProblem) { vm.wallpapers.source },
                            problem = systemProblem,
                            onSystem = {
                                sheet = null
                                chooseSystemWallpaper()
                            },
                            onGallery = {
                                sheet = null
                                wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onOriginal = {
                                sheet = null
                                vm.useOriginalWallpaper()
                            },
                            onApply = {
                                sheet = null
                                vm.applyWallpaperToSystem { ok ->
                                    toast(if (ok) "Papel de parede aplicado no celular" else "Não foi possível aplicar")
                                }
                            },
                        )

                        Sheet.Settings -> SettingsContent(
                            settings = settings,
                            update = vm::updateSettings,
                            useLocation = useLocation,
                            city = vm.weather.city,
                            musicAccess = media.hasAccess,
                            hasCalendar = hasCalendar,
                            onLocation = {
                                if (!useLocation && !hasLocationPermission()) {
                                    locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                } else {
                                    useLocation = !useLocation
                                    vm.setUseLocation(useLocation)
                                }
                            },
                            onCity = { sheet = Sheet.City },
                            onMusic = { sheet = Sheet.Music },
                            onCalendar = {
                                if (hasCalendar) SystemActions.openCalendar(context)
                                else calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onDefaultHome = {
                                sheet = null
                                SystemActions.openHomeSettings(context)
                            },
                            onUpdate = {
                                sheet = null
                                SystemActions.openUrl(context, SystemActions.RELEASES_URL)
                            },
                            drawerButton = home.layout.hasDrawerButton,
                            onDrawerButton = { vm.setDrawerButton(!home.layout.hasDrawerButton) },
                            volumeEverywhere = volumeEverywhere,
                            onVolumeEverywhere = { sheet = Sheet.Volume },
                            onIsland = { sheet = Sheet.Island },
                        )

                        Sheet.Island -> IslandSettingsContent(
                            settings = settings,
                            update = vm::updateSettings,
                            serviceOn = volumeEverywhere,
                            notificationAccess = media.hasAccess,
                            onService = { sheet = Sheet.Volume },
                            onAccess = { sheet = Sheet.Music },
                            canHideHeadsUp = remember(settings.islandHideHeadsUp) { HeadsUp.canChange(context) },
                            onCopyCommand = {
                                val command = HeadsUp.grantCommand(context.packageName)
                                context.getSystemService(ClipboardManager::class.java)
                                    ?.setPrimaryClip(ClipData.newPlainText("adb", command))
                                toast("Comando copiado: cole no terminal do computador")
                            },
                        )

                        Sheet.Volume -> VolumeContent(
                            isOn = volumeEverywhere,
                            onAccessibility = { SystemActions.openAccessibility(context) },
                            onAppInfo = { SystemActions.openAppSettings(context) },
                        )

                        Sheet.Music -> MusicContent(
                            hasAccess = media.hasAccess,
                            onAppInfo = { SystemActions.openAppSettings(context) },
                            onAccess = { SystemActions.openNotificationAccess(context) },
                        )

                        Sheet.City -> {
                            SheetTitle("Cidade do clima", "Usada quando o clima não segue a localização")
                            SheetTextField(
                                initial = vm.weather.city,
                                placeholder = "Ex.: Itapetininga",
                                buttonText = "Salvar",
                            ) { text ->
                                vm.setWeatherCity(text)
                                useLocation = false
                                sheet = null
                                focusManager.clearFocus()
                            }
                        }

                        Sheet.Widgets -> WidgetPickerContent(
                            providers = providers,
                            onBuiltIn = { kind ->
                                sheet = null
                                vm.addBuiltIn(kind, pickTarget.page, pickTarget.after)
                            },
                            onApps = {
                                sheet = null
                                vm.addAppGrid(pickTarget.page, pickTarget.after)
                            },
                            onProvider = { provider ->
                                sheet = null
                                addProvider(provider, pickTarget)
                            },
                        )

                        Sheet.Clock -> {
                            val id = clockFor
                            val saved = (id?.let(home.layout::item) as? WidgetItem.BuiltIn)?.style.orEmpty()
                            key(id) {
                                // shown at once in the sheet; kept a moment later, once the finger rests
                                var style by remember { mutableStateOf(ClockStyle.fromJson(saved)) }
                                LaunchedEffect(style) {
                                    delay(220)
                                    if (id != null) vm.setStyle(id, style.toJson())
                                }
                                ClockStyleContent(style, now, is24h) { style = it }
                            }
                        }

                        Sheet.Look -> {
                            val id = lookFor
                            val item = id?.let(home.layout::item) as? WidgetItem.BuiltIn
                            if (item != null) {
                                key(id) {
                                    // shown at once in the sheet; kept a moment later, once the finger rests
                                    var look by remember { mutableStateOf(WidgetLook.fromJson(item.look)) }
                                    LaunchedEffect(look) {
                                        delay(220)
                                        vm.setLook(id, look.toJson())
                                    }
                                    WidgetLookContent(
                                        kind = item.kind,
                                        look = look,
                                        homeGlass = settings.homeGlass,
                                        preview = { modifier -> WidgetPreview(item, look, data, modifier) },
                                    ) { look = it }
                                }
                            }
                        }

                        Sheet.Albums -> AlbumsContent(
                            albums = albums,
                            media = media,
                            adding = addingAlbum,
                            actions = object : AlbumsSheetActions {
                                fun addText(text: String) {
                                    addingAlbum = true
                                    scope.launch {
                                        val result = vm.addAlbumLink(text)
                                        addingAlbum = false
                                        when (result) {
                                            is AddResult.Added -> toast("${result.album.title}: no widget")
                                            is AddResult.Known -> toast("${result.album.title} já está no widget")
                                            AddResult.NotALink -> toast("Isso não é um link do Spotify")
                                        }
                                        focusManager.clearFocus()
                                    }
                                }

                                override fun paste() {
                                    val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                                    val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                                    if (text.isNullOrBlank()) toast("Nada copiado: copie o link no Spotify") else addText(text)
                                }

                                override fun add(text: String) = addText(text)

                                override fun keepPlaying() {
                                    val pkg = media.packageName ?: return
                                    vm.albums.heard(pkg, media.album, media.albumArtist, vm.media.coverBitmap, pin = true)
                                    toast("${media.album}: no widget")
                                }

                                override fun play(key: String) = actions.playAlbum(key)
                                override fun pin(key: String) = vm.albums.pin(key)
                                override fun remove(key: String) = vm.albums.remove(key)
                                override fun toFront(key: String) = vm.albums.move(key, -1)

                                override fun openSpotify() {
                                    val intent = context.packageManager.getLaunchIntentForPackage(SPOTIFY)
                                    if (intent == null) {
                                        toast("O Spotify não está instalado")
                                    } else {
                                        sheet = null
                                        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    }
                                }
                            },
                        )

                        Sheet.Note -> {
                            val id = noteFor
                            val text = (id?.let(home.layout::item) as? WidgetItem.BuiltIn)?.text.orEmpty()
                            SheetTitle("Nota")
                            key(id) {
                                SheetTextField(
                                    initial = text,
                                    placeholder = "Escreva aqui…",
                                    buttonText = "Salvar",
                                    singleLine = false,
                                ) { value ->
                                    if (id != null) vm.setNote(id, value.trim())
                                    sheet = null
                                    focusManager.clearFocus()
                                }
                            }
                        }
                    }
                }

                // the volume keys: a glass bar by the side buttons, like the iPhone's
                if (settings.volumeHud) {
                    VolumeHud(
                        events = vm.volumeEvents,
                        initialLevel = vm.volume::level,
                        onSet = vm.volume::set,
                        left = settings.volumeSide == VolumeSide.Left,
                        modifier = Modifier.fillMaxSize(),
                        levels = vm.volume,
                        fill = volumeFill(settings.volumeColor, LocalTheme.current),
                    )
                }
            }
        }
    }
}

/** The home screen moving back (and blurring) behind a menu: a spring with no wobble. */
private val SheetFrostSpring = spring<Float>(dampingRatio = 1f, stiffness = 300f, visibilityThreshold = 0.001f)

/** How long each screen effect takes, and how it moves. */
private fun entranceSpec(effect: ScreenEffect): AnimationSpec<Float> = when (effect) {
    ScreenEffect.Zoom -> spring(dampingRatio = 0.75f, stiffness = 260f)
    ScreenEffect.Rise -> spring(dampingRatio = 0.82f, stiffness = 220f)
    ScreenEffect.Blur -> tween(560, easing = FastOutSlowInEasing)
    // each row has its own easing
    ScreenEffect.Cascade -> tween(760, easing = LinearEasing)
    ScreenEffect.Reveal -> tween(540, easing = FastOutSlowInEasing)
    ScreenEffect.Fade -> tween(420, easing = LinearOutSlowInEasing)
    ScreenEffect.None -> snap()
}

/** Another app's widget, on glass (or as it is). */
@Composable
private fun HostedWidget(vm: LauncherViewModel, item: WidgetItem.Hosted, modifier: Modifier) {
    val available = remember(item.appWidgetId) { vm.widgets.info(item.appWidgetId) != null }
    val density = LocalDensity.current
    val content: @Composable () -> Unit = {
        if (!available) {
            val theme = LocalTheme.current
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BasicText("Widget indisponível", style = textStyle(13.dp.textSize(), theme.textMuted))
            }
        } else {
            val holder = remember { arrayOfNulls<GlassHostView>(1) }
            key(item.appWidgetId) {
                AndroidView(
                    factory = { ctx ->
                        vm.widgets.createView(ctx, item.appWidgetId)?.also { holder[0] = it } ?: FrameLayout(ctx)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size ->
                            with(density) { holder[0]?.setSizeDp(size.width.toDp().value, size.height.toDp().value) }
                        },
                )
            }
        }
    }
    if (item.glass) {
        GlassBox(modifier, shape = GlassShape(24.dp), style = GlassStyle.Card, bloom = false) { content() }
    } else {
        Box(modifier) { content() }
    }
}

/** A rectangle of the screen (window px) as Compose has them. */
private fun AndroidRect.toRect() = androidx.compose.ui.geometry.Rect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
