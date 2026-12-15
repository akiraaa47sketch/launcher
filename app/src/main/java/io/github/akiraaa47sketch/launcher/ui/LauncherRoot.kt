package io.github.akiraaa47sketch.launcher.ui

import android.Manifest
import android.app.ActivityOptions
import android.content.pm.PackageManager
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.akiraaa47sketch.launcher.BuildConfig
import io.github.akiraaa47sketch.launcher.LauncherViewModel
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.LocalIconSource
import io.github.akiraaa47sketch.launcher.data.Slot
import io.github.akiraaa47sketch.launcher.ui.drawer.AppDrawer
import io.github.akiraaa47sketch.launcher.ui.glass.WallpaperBackdrop
import io.github.akiraaa47sketch.launcher.ui.home.HomeActions
import io.github.akiraaa47sketch.launcher.ui.home.HomeScreen
import io.github.akiraaa47sketch.launcher.ui.home.LocalIconVersion
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.download
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.home as homeGlyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.image
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.info
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.location
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pin
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.refresh
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.swap
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.trash
import io.github.akiraaa47sketch.launcher.ui.sheets.AppSheetHeader
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSheet
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSwitch
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetRow
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTextField
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTitle
import io.github.akiraaa47sketch.launcher.util.SystemActions
import android.graphics.Rect as AndroidRect

private data class AppMenu(val app: AppInfo?, val slot: Slot)

@Composable
fun LauncherRoot(vm: LauncherViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    val home by vm.home.collectAsStateWithLifecycle()
    val allApps by vm.apps.apps.collectAsStateWithLifecycle()
    val weather by vm.weather.weather.collectAsStateWithLifecycle()
    val media by vm.media.state.collectAsStateWithLifecycle()
    val calendar by vm.calendar.collectAsStateWithLifecycle()
    val wallpaper by vm.wallpapers.wallpaper.collectAsStateWithLifecycle()
    val iconVersion by vm.apps.iconVersion.collectAsStateWithLifecycle()
    val battery by rememberBatteryInfo()
    val now by rememberNow()
    val is24h = remember(now) { DateFormat.is24HourFormat(context) }

    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var pickFor by remember { mutableStateOf<Slot?>(null) }
    var menu by remember { mutableStateOf<AppMenu?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var cityOpen by remember { mutableStateOf(false) }
    var useLocation by remember { mutableStateOf(vm.weather.useLocation) }

    val pageCount by rememberUpdatedState(1 + home.pages.size)
    val pagerState = rememberPagerState { pageCount }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun hasLocationPermission() =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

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
        if (uri != null) vm.setWallpaper(uri) { ok -> if (!ok) toast("Não foi possível usar essa imagem") }
    }

    LaunchedEffect(Unit) {
        if (vm.shouldAskPermissions()) {
            firstRunPermissions.launch(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.READ_CALENDAR),
            )
        }
    }

    /** Closes the top-most overlay; false if there was none. */
    fun closeOverlay(): Boolean {
        when {
            cityOpen -> cityOpen = false
            settingsOpen -> settingsOpen = false
            menu != null -> menu = null
            drawerOpen -> {
                drawerOpen = false
                pickFor = null
            }
            else -> return false
        }
        focusManager.clearFocus()
        return true
    }

    LaunchedEffect(Unit) {
        vm.homePressed.collect {
            val closedSomething = closeOverlay()
            cityOpen = false
            settingsOpen = false
            menu = null
            drawerOpen = false
            pickFor = null
            if (!closedSomething && pagerState.currentPage != 0) pagerState.animateScrollToPage(0)
        }
    }
    BackHandler { closeOverlay() }

    fun launch(app: AppInfo, bounds: AndroidRect?) {
        val options = bounds?.let {
            ActivityOptions.makeClipRevealAnimation(view, it.left, it.top, it.width(), it.height()).toBundle()
        }
        val screenBounds = bounds?.let {
            val location = IntArray(2)
            view.getLocationOnScreen(location)
            AndroidRect(it).apply { offset(location[0], location[1]) }
        }
        if (!vm.apps.launch(app, screenBounds, options)) toast("Não foi possível abrir ${app.label}")
    }

    fun place(slot: Slot, app: AppInfo?) {
        when (slot) {
            is Slot.Favorite -> vm.setFavorite(slot.index, app)
            is Slot.Dock -> vm.setDock(slot.index, app)
            is Slot.Page -> if (app != null) vm.addToHome(app)
            Slot.Drawer -> Unit
        }
    }

    val actions = remember {
        object : HomeActions {
            override fun openApp(app: AppInfo, bounds: AndroidRect?) = launch(app, bounds)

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

            override fun mediaOpen() {
                if (!vm.media.openPlayer()) toast("Abra um app de música para controlar por aqui")
            }

            override fun mediaGrantAccess() {
                toast("Ative o \"Glass Launcher\" na lista")
                SystemActions.openNotificationAccess(context)
            }

            override fun homeMenu() {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                settingsOpen = true
            }

            override fun swipeDown() = SystemActions.expandNotifications(context)
        }
    }

    val mediaSourceLabel = media.packageName?.let { pkg -> allApps.firstOrNull { it.packageName == pkg }?.label }

    CompositionLocalProvider(
        LocalIconSource provides vm.icons,
        LocalIconVersion provides iconVersion,
    ) {
        WallpaperBackdrop(sharp = wallpaper?.sharp, blurred = wallpaper?.blurred?.asAndroidBitmap()) {
            HomeScreen(
                apps = home,
                now = now,
                is24h = is24h,
                calendar = calendar,
                weather = weather,
                battery = battery,
                media = media,
                mediaSourceLabel = mediaSourceLabel,
                pagerState = pagerState,
                topInset = topInset,
                bottomInset = bottomInset,
                actions = actions,
            )

            AnimatedVisibility(
                visible = drawerOpen,
                enter = slideInVertically(tween(320)) { it / 3 } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(260)) { it / 3 } + fadeOut(tween(200)),
            ) {
                AppDrawer(
                    apps = allApps,
                    labels = home.labels,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    pickTitle = if (pickFor != null) "Escolha um app" else null,
                    onApp = { app, bounds ->
                        val slot = pickFor
                        if (slot != null) {
                            place(slot, app)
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
                )
            }

            GlassSheet(value = menu, onDismiss = { menu = null }, bottomInset = bottomInset) { current ->
                val app = current.app
                if (app != null) AppSheetHeader(app, home.label(app)) else SheetTitle("Espaço livre")
                when (val slot = current.slot) {
                    is Slot.Favorite, is Slot.Dock -> {
                        SheetRow(if (app != null) "Trocar app" else "Escolher app", { swap(it) }) {
                            menu = null
                            pickFor = slot
                            drawerOpen = true
                        }
                        if (app != null) {
                            SheetRow("Remover daqui", { close(it) }) {
                                menu = null
                                place(slot, null)
                            }
                        }
                    }
                    is Slot.Page -> if (app != null) {
                        SheetRow("Remover da tela inicial", { close(it) }) {
                            menu = null
                            vm.removeFromPage(slot.page, app)
                        }
                    }
                    Slot.Drawer -> if (app != null) {
                        SheetRow("Adicionar à tela inicial", { homeGlyph(it) }) {
                            menu = null
                            toast(if (vm.addToHome(app)) "Adicionado à tela inicial" else "Já está na tela inicial")
                        }
                    }
                }
                if (app != null) {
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

            GlassSheet(value = if (settingsOpen) Unit else null, onDismiss = { settingsOpen = false }, bottomInset = bottomInset) {
                SheetTitle("Glass Launcher", "Versão ${BuildConfig.VERSION_NAME}")
                SheetRow("Escolher papel de parede", { image(it) }, "Uma foto da sua galeria") {
                    settingsOpen = false
                    wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                if (vm.wallpapers.hasCustom) {
                    SheetRow("Papel de parede original", { refresh(it) }, "Volta ao fundo roxo de vidro") {
                        settingsOpen = false
                        vm.resetWallpaper()
                    }
                }
                SheetRow("Aplicar na tela de bloqueio", { homeGlyph(it) }, "Usa este fundo também no sistema") {
                    vm.applyWallpaperToSystem { ok ->
                        toast(if (ok) "Papel de parede aplicado" else "Não foi possível aplicar")
                    }
                }
                SheetRow(
                    "Clima pela localização", { location(it) },
                    if (useLocation) "Usando a localização do celular" else "Desligado: usa a cidade escolhida",
                    trailing = { GlassSwitch(useLocation) },
                ) {
                    if (!useLocation && !hasLocationPermission()) {
                        locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    } else {
                        useLocation = !useLocation
                        vm.setUseLocation(useLocation)
                    }
                }
                SheetRow("Cidade do clima", { pin(it) }, vm.weather.city) {
                    settingsOpen = false
                    cityOpen = true
                }
                SheetRow(
                    "Controle de música", { note(it) },
                    if (media.hasAccess) "Acesso às notificações ativado" else "Permitir acesso às notificações",
                ) {
                    SystemActions.openNotificationAccess(context)
                }
                SheetRow("Tela inicial padrão", { homeGlyph(it) }, "Escolha o Glass Launcher como padrão") {
                    settingsOpen = false
                    SystemActions.openHomeSettings(context)
                }
                SheetRow("Baixar atualização", { download(it) }, "Abre a página de versões no GitHub") {
                    settingsOpen = false
                    SystemActions.openUrl(context, SystemActions.RELEASES_URL)
                }
            }

            GlassSheet(value = if (cityOpen) Unit else null, onDismiss = { cityOpen = false }, bottomInset = bottomInset) {
                SheetTitle("Cidade do clima", "Usada quando o clima não segue a localização")
                SheetTextField(
                    initial = vm.weather.city,
                    placeholder = "Ex.: Itapetininga",
                    buttonText = "Salvar",
                ) { text ->
                    vm.setWeatherCity(text)
                    useLocation = false
                    cityOpen = false
                    focusManager.clearFocus()
                }
            }
        }
    }
}
