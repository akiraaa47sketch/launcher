package io.github.akiraaa47sketch.launcher.ui

import android.os.Build
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import io.github.akiraaa47sketch.launcher.BuildConfig
import io.github.akiraaa47sketch.launcher.data.BadgeStyle
import io.github.akiraaa47sketch.launcher.data.ColorMode
import io.github.akiraaa47sketch.launcher.data.DrawerStyle
import io.github.akiraaa47sketch.launcher.data.IslandColor
import io.github.akiraaa47sketch.launcher.data.IslandTap
import io.github.akiraaa47sketch.launcher.data.ISLAND_OFFSET_MAX
import io.github.akiraaa47sketch.launcher.data.ISLAND_OFFSET_MIN
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.PageEffect
import io.github.akiraaa47sketch.launcher.data.PullDown
import io.github.akiraaa47sketch.launcher.data.ScreenEffect
import io.github.akiraaa47sketch.launcher.data.OpenEffect
import io.github.akiraaa47sketch.launcher.data.VolumeColor
import io.github.akiraaa47sketch.launcher.data.VolumeSide
import io.github.akiraaa47sketch.launcher.ui.volume.volumeFill
import io.github.akiraaa47sketch.launcher.data.SystemWallpaperProblem
import io.github.akiraaa47sketch.launcher.data.WallpaperSource
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.data.WidgetProvider
import io.github.akiraaa47sketch.launcher.ui.glass.GlassSettings
import io.github.akiraaa47sketch.launcher.ui.home.PackageIconImage
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.arrange
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.battery
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.bell
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.calendar
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.check
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.dots
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.download
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.gear
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.glass as glassGlyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.handset
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.headphones
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.home
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.image
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.info
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.island
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.location
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.lock
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.note
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.palette
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pencil
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.phone
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.pin
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.plus
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.refresh
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.search
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.speaker
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.speed
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.timer
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.vibrate
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.widgets
import io.github.akiraaa47sketch.launcher.ui.sheets.ChoiceChips
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSlider
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSwitch
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetButton
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetRow
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetSection
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetText
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetTitle
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.Palette

/** The sheets opened from the home screen. */
enum class Sheet { HomeMenu, Appearance, Wallpaper, Settings, Music, City, Widgets, Note, Volume, Island, Clock, Look, Albums }

@Composable
fun HomeMenuContent(
    onEdit: () -> Unit,
    onWidgets: () -> Unit,
    onWallpaper: () -> Unit,
    onAppearance: () -> Unit,
    onSettings: () -> Unit,
) {
    SheetTitle("Tela inicial")
    SheetRow("Editar tela inicial", { pencil(it) }, "Arrastar, redimensionar e remover widgets", onClick = onEdit)
    SheetRow("Adicionar widget", { widgets(it) }, "Relógio, clima, agenda, música, apps…", onClick = onWidgets)
    SheetRow("Papel de parede", { image(it) }, "Do celular, da galeria ou o original", onClick = onWallpaper)
    SheetRow("Aparência", { palette(it) }, "Vidro, bloom, cores, ícones e animações", onClick = onAppearance)
    SheetRow("Configurações", { gear(it) }, "Clima, música, 120 Hz e mais", onClick = onSettings)
}

private fun percent(v: Float) = "${(v * 100).toInt()}%"

/** How clear a part of the launcher is, with its original look named. */
private fun clearness(v: Float, original: Float) = when {
    v < 0.03f -> "Sólido"
    v > 0.97f -> "Transparente"
    abs(v - original) < 0.025f -> "Original"
    else -> percent(v)
}

/** Sliders of the glass and the look of the apps; changes show right away. */
@Composable
fun AppearanceContent(
    settings: LauncherSettings,
    /** The marks of notifications need the access to them. */
    notificationAccess: Boolean = true,
    /** Opens the library with its folders ready to be moved around. */
    onArrangeLibrary: () -> Unit = {},
    update: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    fun glass(change: (GlassSettings) -> GlassSettings) = update { it.copy(glass = change(it.glass)) }
    val g = settings.glass
    SheetTitle("Aparência", "As mudanças aparecem na hora atrás deste painel")
    SheetSection("Vidro")
    SheetRow(
        "Efeito de vidro", { glassGlyph(it) },
        if (g.enabled) "Cards e ícones de vidro sobre o papel de parede" else "Desligado: fundos sólidos, sem desfoque nem brilho",
        trailing = { GlassSwitch(g.enabled) },
    ) { glass { it.copy(enabled = !it.enabled) } }
    if (g.enabled) {
        GlassSlider("Desfoque", g.blur, { v -> glass { it.copy(blur = v) } })
        GlassSlider("Cor do vidro", g.opacity, { v -> glass { it.copy(opacity = v) } })
        GlassSlider("Brilho das bordas", g.edges, { v -> glass { it.copy(edges = v) } })
        GlassSlider("Espessura", g.thickness, { v -> glass { it.copy(thickness = v) } })
    }
    GlassSlider("Cantos arredondados", g.corners, { v -> glass { it.copy(corners = v) } })
    if (g.enabled) {
        GlassSlider("Bloom (brilho em volta)", g.bloom, { v -> glass { it.copy(bloom = v) } }) {
            if (it < 0.01f) "Desligado" else percent(it)
        }
        if (Build.VERSION.SDK_INT < 31 && g.bloom > 0.01f) {
            SheetText("No Android 11 ou anterior o bloom aparece só em volta do vidro.")
        }
    }
    GlassSlider("Escurecer o fundo", g.dim, { v -> glass { it.copy(dim = v) } }) {
        if (it < 0.01f) "Nada" else percent(it)
    }
    SheetSection("Transparência")
    SheetText("Para a direita, mais transparente: só as bordas do vidro sobre o papel de parede")
    // the sliders show how clear each part is; the settings keep how solid it is
    GlassSlider("Tela inicial (ícones e widgets)", 1f - settings.homeGlass, { v -> update { it.copy(homeGlass = 1f - v) } }) {
        clearness(it, 0.5f)
    }
    GlassSlider("Notificações e central", 1f - settings.panelOpacity, { v -> update { it.copy(panelOpacity = 1f - v) } }) {
        clearness(it, 0.4f)
    }
    GlassSlider("Gaveta de apps", 1f - settings.drawerGlass, { v -> update { it.copy(drawerGlass = 1f - v) } }) {
        clearness(it, 0.5f)
    }
    SheetSection("Cor")
    ChoiceChips(
        options = ColorMode.entries,
        selected = settings.colorMode,
        label = { it.title },
        onSelect = { mode -> update { it.copy(colorMode = mode) } },
        swatch = { mode -> if (mode == ColorMode.Auto) null else mode.shift(null)(Palette.Violet) },
    )
    SheetSection("Apps")
    GlassSlider("Tamanho dos ícones", settings.iconSize, { v -> update { it.copy(iconSize = v) } }) {
        "${(80 + 40 * it).toInt()}%"
    }
    ChoiceChips(
        options = listOf(4, 5),
        selected = settings.columns,
        label = { "$it colunas" },
        onSelect = { n -> update { it.copy(columns = n) } },
    )
    SheetText("Gaveta de apps")
    ChoiceChips(
        options = DrawerStyle.entries,
        selected = settings.drawerStyle,
        label = { it.title },
        onSelect = { style -> update { it.copy(drawerStyle = style) } },
    )
    if (settings.drawerStyle == DrawerStyle.Library) {
        SheetRow(
            "Organizar pastas", { arrange(it) },
            if (settings.libraryOrder.isEmpty()) "Automática: as mais usadas primeiro. Toque para mudar"
            else "Na sua ordem: toque para mudar",
            onClick = onArrangeLibrary,
        )
        if (settings.libraryOrder.isNotEmpty()) {
            SheetRow("Ordem automática das pastas", { refresh(it) }, "As mais usadas primeiro") {
                update { it.copy(libraryOrder = emptyList()) }
            }
        }
    }
    SheetRow("Nomes dos apps", { search(it) }, trailing = { GlassSwitch(settings.showLabels) }) {
        update { it.copy(showLabels = !it.showLabels) }
    }
    SheetRow(
        "Ícones temáticos", { palette(it) }, "Os ícones na cor do launcher (a escolhida em Cor)",
        trailing = { GlassSwitch(settings.themedIcons) },
    ) { update { it.copy(themedIcons = !it.themedIcons) } }
    if (settings.themedIcons) {
        SheetRow(
            "Também nos outros apps", { widgets(it) }, "Apps sem ícone temático ganham um, feito do ícone deles",
            trailing = { GlassSwitch(settings.themedAll) },
        ) { update { it.copy(themedAll = !it.themedAll) } }
    }
    SheetText("Marcas de notificação nos ícones")
    ChoiceChips(
        options = BadgeStyle.entries,
        selected = settings.badges,
        label = { it.title },
        onSelect = { style -> update { it.copy(badges = style) } },
    )
    if (!notificationAccess && settings.badges != BadgeStyle.Off) {
        SheetText("Para as marcas aparecerem, dê ao launcher o acesso às notificações (em Configurações › Controle de música).")
    }
    SheetRow("Dock", { home(it) }, "A barra de apps fixa embaixo", trailing = { GlassSwitch(settings.showDock) }) {
        update { it.copy(showDock = !it.showDock) }
    }
    SheetSection("Animações")
    SheetText("Ao passar as páginas")
    ChoiceChips(
        options = PageEffect.entries,
        selected = settings.pageEffect,
        label = { it.title },
        onSelect = { effect -> update { it.copy(pageEffect = effect) } },
    )
    SheetText("Ao abrir um app")
    ChoiceChips(
        options = OpenEffect.entries,
        selected = settings.openEffect,
        label = { it.title },
        onSelect = { effect -> update { it.copy(openEffect = effect) } },
    )
    SheetText("Ao sair de um app")
    ChoiceChips(
        options = ScreenEffect.entries,
        selected = settings.returnEffect,
        label = { it.title },
        onSelect = { effect -> update { it.copy(returnEffect = effect) } },
    )
    SheetText("Ao desbloquear o celular")
    ChoiceChips(
        options = ScreenEffect.entries,
        selected = settings.unlockEffect,
        label = { it.title },
        onSelect = { effect -> update { it.copy(unlockEffect = effect) } },
    )
    if (Build.VERSION.SDK_INT < 31 && (settings.returnEffect == ScreenEffect.Blur || settings.unlockEffect == ScreenEffect.Blur)) {
        SheetText("No Android 11 ou anterior o desfoque vira um esmaecer.")
    }
    SheetButton("Voltar ao visual original") {
        update {
            it.copy(
                glass = GlassSettings(), colorMode = ColorMode.Auto, iconSize = 0.5f, columns = 4,
                showLabels = true, showDock = true, pageEffect = PageEffect.Slide,
                returnEffect = ScreenEffect.Zoom, unlockEffect = ScreenEffect.Blur, openEffect = OpenEffect.Dive,
                drawerStyle = DrawerStyle.Library, themedIcons = false, themedAll = true, badges = BadgeStyle.Dot,
            )
        }
    }
}

@Composable
fun WallpaperContent(
    source: WallpaperSource,
    problem: SystemWallpaperProblem?,
    onSystem: () -> Unit,
    onGallery: () -> Unit,
    onOriginal: () -> Unit,
    onApply: () -> Unit,
) {
    val tick: @Composable () -> Unit = { Tick() }
    SheetTitle("Papel de parede", "O vidro e as cores se ajustam a qualquer imagem")
    SheetRow(
        "Do celular", { phone(it, false) },
        when {
            source == WallpaperSource.System && problem != null -> problem.message
            else -> "O mesmo papel de parede do sistema"
        },
        trailing = if (source == WallpaperSource.System && problem == null) tick else null,
        onClick = onSystem,
    )
    SheetRow(
        "Escolher da galeria", { image(it) }, "Uma foto sua",
        trailing = if (source == WallpaperSource.Gallery) tick else null,
        onClick = onGallery,
    )
    SheetRow(
        "Original", { refresh(it) }, "O fundo roxo de vidro",
        trailing = if (source == WallpaperSource.Original) tick else null,
        onClick = onOriginal,
    )
    if (source != WallpaperSource.System) {
        SheetRow("Usar também no sistema", { download(it) }, "Aplica esta imagem no celular e na tela de bloqueio", onClick = onApply)
    }
}

@Composable
private fun Tick() {
    val theme = LocalTheme.current
    Glyph(Modifier.size(22.dp)) { check(theme.textPrimary) }
}

@Composable
fun SettingsContent(
    settings: LauncherSettings,
    update: ((LauncherSettings) -> LauncherSettings) -> Unit,
    useLocation: Boolean,
    city: String,
    musicAccess: Boolean,
    onLocation: () -> Unit,
    onCity: () -> Unit,
    onMusic: () -> Unit,
    onCalendar: () -> Unit,
    hasCalendar: Boolean,
    onDefaultHome: () -> Unit,
    onUpdate: () -> Unit,
    drawerButton: Boolean = true,
    onDrawerButton: () -> Unit = {},
    volumeEverywhere: Boolean = false,
    onVolumeEverywhere: () -> Unit = {},
    onIsland: () -> Unit = {},
) {
    val theme = LocalTheme.current
    SheetTitle("Glass Launcher", "Versão ${BuildConfig.VERSION_NAME}")
    SheetSection("Tela inicial")
    SheetRow(
        "Botão da gaveta", { dots(it) },
        if (drawerButton) "Segure e arraste o botão para mudar de lugar" else "Desligado: deslize para cima para ver os apps",
        trailing = { GlassSwitch(drawerButton) },
        onClick = onDrawerButton,
    )
    SheetRow(
        "Dois toques para bloquear", { lock(it) },
        when {
            !settings.doubleTapLock -> "Desligado"
            Build.VERSION.SDK_INT < 28 -> "Precisa do Android 9 ou mais novo"
            volumeEverywhere -> "Toque duas vezes num espaço vazio para apagar a tela"
            else -> "Falta ligar o acesso de acessibilidade (abaixo)"
        },
        trailing = { GlassSwitch(settings.doubleTapLock) },
    ) { update { it.copy(doubleTapLock = !it.doubleTapLock) } }
    if (settings.doubleTapLock && !volumeEverywhere && Build.VERSION.SDK_INT >= 28) {
        SheetRow(
            "Ligar o acesso para bloquear", { info(it) },
            "O mesmo acesso da ilha e do volume: toque para ver como",
            onClick = onVolumeEverywhere,
        )
    }
    SheetText("Puxar para baixo na tela inicial abre")
    ChoiceChips(
        options = PullDown.entries,
        selected = settings.pullDown,
        label = { it.title },
        onSelect = { pull -> update { it.copy(pullDown = pull) } },
    )
    if (settings.pullDown == PullDown.Panel) {
        SheetText("A transparência da central fica em Aparência")
    }
    SheetSection("Ilha")
    SheetRow(
        "Ilha estilo iPhone", { island(it) },
        when {
            !settings.island -> "Desligada: toque para ver as opções"
            volumeEverywhere -> "Música, chamadas, notificações e mais: toque para personalizar"
            else -> "Falta ligar o acesso: toque para ver"
        },
        trailing = { GlassSwitch(settings.island) },
        onClick = onIsland,
    )
    SheetSection("Volume")
    SheetRow(
        "Volume estilo iPhone", { speaker(it, 0.6f) },
        if (settings.volumeHud) "Barra de vidro ao apertar os botões de volume" else "Desligado: aparece a barra do sistema",
        trailing = { GlassSwitch(settings.volumeHud) },
    ) { update { it.copy(volumeHud = !it.volumeHud) } }
    if (settings.volumeHud) {
        SheetText("Lado da barra")
        ChoiceChips(
            options = VolumeSide.entries,
            selected = settings.volumeSide,
            label = { it.title },
            onSelect = { side -> update { it.copy(volumeSide = side) } },
        )
        SheetText("Cor da barra")
        ChoiceChips(
            options = VolumeColor.entries,
            selected = settings.volumeColor,
            label = { it.title },
            onSelect = { color -> update { it.copy(volumeColor = color) } },
            swatch = { color -> volumeFill(color, theme) },
        )
        SheetRow(
            "Em todos os apps", { widgets(it) },
            if (volumeEverywhere) "Ligado: a barra aparece por cima de qualquer app" else "Só na tela inicial: toque para ver como ligar",
            onClick = onVolumeEverywhere,
        )
    }
    SheetSection("Desempenho")
    SheetRow(
        "Taxa de atualização máxima", { speed(it) },
        "Usa 120 Hz (ou o máximo da tela) na tela inicial",
        trailing = { GlassSwitch(settings.highRefresh) },
    ) { update { it.copy(highRefresh = !it.highRefresh) } }
    SheetRow(
        "Mostrar FPS", { info(it) }, "Um contador de quadros no canto da tela",
        trailing = { GlassSwitch(settings.showFps) },
    ) { update { it.copy(showFps = !it.showFps) } }
    SheetSection("Widgets")
    SheetRow(
        "Clima pela localização", { location(it) },
        if (useLocation) "Usando a localização do celular" else "Desligado: usa a cidade escolhida",
        trailing = { GlassSwitch(useLocation) },
        onClick = onLocation,
    )
    SheetRow("Cidade do clima", { pin(it) }, city, onClick = onCity)
    SheetRow(
        "Controle de música", { note(it) },
        if (musicAccess) "Funcionando: o card mostra o que toca" else "Precisa de permissão: toque para ver como",
        onClick = onMusic,
    )
    SheetRow(
        "Calendário", { calendar(it) },
        if (hasCalendar) "Eventos aparecem no relógio e na agenda" else "Toque para permitir",
        onClick = onCalendar,
    )
    SheetRow(
        "Letras das músicas", { note(it) },
        if (settings.lyricsOnline) "Ligado: o widget Letra da música busca no LRCLIB (lrclib.net) o nome da música e do artista"
        else "Desligado: nada é enviado. Ligue para o widget Letra da música buscar as letras",
        trailing = { GlassSwitch(settings.lyricsOnline) },
    ) { update { it.copy(lyricsOnline = !it.lyricsOnline) } }
    SheetRow(
        "Widgets animados", { widgets(it) },
        if (settings.liveWidgets) "O clima, a bateria e a água se mexem sozinhos" else "Desligado: os widgets ficam parados (gasta menos bateria)",
        trailing = { GlassSwitch(settings.liveWidgets) },
    ) { update { it.copy(liveWidgets = !it.liveWidgets) } }
    SheetSection("Sistema")
    SheetRow("Tela inicial padrão", { home(it) }, "Escolha o Glass Launcher como padrão", onClick = onDefaultHome)
    SheetRow("Baixar atualização", { download(it) }, "Abre a página de versões no GitHub", onClick = onUpdate)
}

/** Everything about the island, on a page of its own. */
@Composable
fun IslandSettingsContent(
    settings: LauncherSettings,
    update: ((LauncherSettings) -> LauncherSettings) -> Unit,
    serviceOn: Boolean,
    notificationAccess: Boolean,
    onService: () -> Unit,
    onAccess: () -> Unit,
    /** Whether the launcher may hide Android's pop-ups (a permission given from a computer). */
    canHideHeadsUp: Boolean = false,
    onCopyCommand: () -> Unit = {},
) {
    SheetTitle("Ilha", "Em volta da câmera, por cima de qualquer app")
    SheetRow(
        "Ilha estilo iPhone", { island(it) },
        when {
            !settings.island -> "Desligada"
            serviceOn -> "Ligada"
            else -> "Ligada, mas falta o acesso abaixo"
        },
        trailing = { GlassSwitch(settings.island) },
    ) { update { it.copy(island = !it.island) } }
    if (!settings.island) return
    if (!serviceOn) {
        SheetRow(
            "Ligar a ilha", { info(it) }, "Precisa de um acesso de acessibilidade: toque para ver como",
            onClick = onService,
        )
    }
    if (!notificationAccess) {
        SheetRow(
            "Acesso às notificações", { bell(it) },
            "Música, chamadas e notificações vêm daqui: toque para ver como",
            onClick = onAccess,
        )
    }

    SheetSection("Toque na ilha")
    ChoiceChips(
        options = IslandTap.entries,
        selected = settings.islandTap,
        label = { it.title },
        onSelect = { tap -> update { it.copy(islandTap = tap) } },
    )
    SheetText(
        if (settings.islandTap == IslandTap.Expand) {
            "Um toque abre a ilha com os controles. Aberta, toque na capa ou no nome para ir ao app; deslize para cima para fechar."
        } else {
            "Um toque vai direto ao app. Segure ou puxe a ilha para baixo para abrir os controles."
        },
    )

    SheetSection("O que aparece")
    SheetRow(
        "Música", { note(it) }, "A capa e as barrinhas enquanto toca",
        trailing = { GlassSwitch(settings.islandMusic) },
    ) { update { it.copy(islandMusic = !it.islandMusic) } }
    SheetRow(
        "Chamadas, timers e GPS", { handset(it) }, "O que continua nas notificações, com o tempo correndo",
        trailing = { GlassSwitch(settings.islandLive) },
    ) { update { it.copy(islandLive = !it.islandLive) } }
    SheetRow(
        "Notificações", { bell(it) }, "Mensagens e avisos que chegam, para ler, responder e limpar",
        trailing = { GlassSwitch(settings.islandNotices) },
    ) { update { it.copy(islandNotices = !it.islandNotices) } }
    SheetRow(
        "Carregador", { battery(it, 0.6f) }, "A carga quando você liga o carregador",
        trailing = { GlassSwitch(settings.islandCharging) },
    ) { update { it.copy(islandCharging = !it.islandCharging) } }
    SheetRow(
        "Silencioso e vibrar", { vibrate(it) }, "Quando o modo do toque muda",
        trailing = { GlassSwitch(settings.islandRinger) },
    ) { update { it.copy(islandRinger = !it.islandRinger) } }
    SheetRow(
        "Fones de ouvido", { headphones(it) }, "Quando fones com fio ou Bluetooth conectam",
        trailing = { GlassSwitch(settings.islandHeadphones) },
    ) { update { it.copy(islandHeadphones = !it.islandHeadphones) } }

    if (settings.islandNotices) {
        SheetSection("Notificações")
        SheetText("Tempo na ilha")
        ChoiceChips(
            options = listOf(3, 5, 8),
            selected = settings.islandNoticeSeconds,
            label = { "$it segundos" },
            onSelect = { n -> update { it.copy(islandNoticeSeconds = n) } },
        )
        SheetRow(
            "Mostrar com o celular bloqueado", { phone(it, false) },
            if (settings.islandNoticeLocked) "Quem escreveu e a mensagem aparecem na tela de bloqueio" else "Bloqueado, só aparece o app",
            trailing = { GlassSwitch(settings.islandNoticeLocked) },
        ) { update { it.copy(islandNoticeLocked = !it.islandNoticeLocked) } }
        SheetRow(
            "Esconder o pop-up do Android", { bell(it) },
            when {
                !settings.islandHideHeadsUp -> "A notificação aparece na ilha e também no pop-up do sistema"
                canHideHeadsUp -> "Ligado: só a ilha mostra as notificações que chegam"
                else -> "Falta uma permissão: veja abaixo como dar"
            },
            trailing = { GlassSwitch(settings.islandHideHeadsUp) },
        ) { update { it.copy(islandHideHeadsUp = !it.islandHideHeadsUp) } }
        if (settings.islandHideHeadsUp && !canHideHeadsUp) {
            SheetText(
                "O Android só deixa esconder o pop-up com uma permissão dada uma vez pelo computador. " +
                    "Ligue a depuração USB, conecte o celular e rode no computador:",
            )
            SheetRow(
                "adb shell pm grant … WRITE_SECURE_SETTINGS", { download(it) },
                "Toque para copiar o comando completo",
                onClick = onCopyCommand,
            )
        }
        SheetText(
            "Toque na notificação para ler tudo, responder ou limpar; deslize para cima para dispensar. " +
                "O app aberto na tela não aparece na ilha. Sem a permissão acima, dá para desligar o " +
                "\"pop-up\" (mostrar na tela) de cada app nas configurações de notificação do Android.",
        )
    }

    SheetSection("Aparência")
    val span = (ISLAND_OFFSET_MAX - ISLAND_OFFSET_MIN).toFloat()
    GlassSlider(
        "Posição (altura na tela)", (settings.islandOffset - ISLAND_OFFSET_MIN) / span,
        { v -> update { it.copy(islandOffset = (ISLAND_OFFSET_MIN + v * span).roundToInt()) } },
    ) {
        val dp = (ISLAND_OFFSET_MIN + it * span).roundToInt()
        when {
            dp == 0 -> "Na câmera"
            dp > 0 -> "$dp dp abaixo"
            else -> "${-dp} dp acima"
        }
    }
    GlassSlider("Tamanho (altura da ilha)", settings.islandHeight, { v -> update { it.copy(islandHeight = v) } }) {
        "${(75 + 50 * it).roundToInt()}%"
    }
    SheetText("Cor das barrinhas da música")
    ChoiceChips(
        options = IslandColor.entries,
        selected = settings.islandColor,
        label = { it.title },
        onSelect = { c -> update { it.copy(islandColor = c) } },
    )
    SheetRow(
        "Contorno colorido", { palette(it) }, "Uma linha fina da cor da música em volta da ilha",
        trailing = { GlassSwitch(settings.islandGlow) },
    ) { update { it.copy(islandGlow = !it.islandGlow) } }
    SheetRow(
        "Vibrar ao abrir", { timer(it) }, "Uma vibração curta quando a ilha abre",
        trailing = { GlassSwitch(settings.islandHaptics) },
    ) { update { it.copy(islandHaptics = !it.islandHaptics) } }
    SheetButton("Voltar ao padrão") {
        val d = LauncherSettings()
        update {
            it.copy(
                islandMusic = d.islandMusic, islandLive = d.islandLive, islandNotices = d.islandNotices,
                islandCharging = d.islandCharging, islandRinger = d.islandRinger, islandHeadphones = d.islandHeadphones,
                islandNoticeSeconds = d.islandNoticeSeconds, islandNoticeLocked = d.islandNoticeLocked,
                islandTap = d.islandTap, islandColor = d.islandColor, islandGlow = d.islandGlow, islandHaptics = d.islandHaptics,
                islandOffset = d.islandOffset, islandHeight = d.islandHeight, islandHideHeadsUp = d.islandHideHeadsUp,
            )
        }
    }
}

/** How to let the music card see Spotify & co., step by step. */
@Composable
fun MusicContent(hasAccess: Boolean, onAppInfo: () -> Unit, onAccess: () -> Unit) {
    SheetTitle(
        "Controle de música",
        if (hasAccess) "Tudo certo: o card mostra o que está tocando" else "O card precisa ver as notificações de música",
    )
    if (hasAccess) {
        SheetText("Abra o Spotify (ou outro app de música) e dê play: a música aparece no card.")
        Spacer(Modifier.height(8.dp))
        SheetRow("Gerenciar acesso", { bell(it) }, "Acesso às notificações", onClick = onAccess)
        return
    }
    SheetText(
        "O Android só deixa um app ver o que está tocando com o \"acesso às notificações\". " +
            "Como o Glass Launcher foi instalado fora da Play Store, o Android pode bloquear essa opção " +
            "(aparece \"configuração restrita\"). Para liberar:",
    )
    SheetRow(
        "1. Permitir configurações restritas", { info(it) },
        "Em Informações do app, toque em ⋮ (canto de cima) e em \"Permitir configurações restritas\"",
        onClick = onAppInfo,
    )
    SheetRow(
        "2. Ativar o acesso às notificações", { bell(it) },
        "Ligue o Glass Launcher na lista e confirme",
        onClick = onAccess,
    )
    SheetText("Se não aparecer o ⋮ no passo 1, pule direto para o passo 2. Os botões ▶ ⏭ ⏮ do card funcionam mesmo sem o acesso.")
    Spacer(Modifier.height(8.dp))
}

/** How to let the volume bar and the island show over the other apps, step by step. */
@Composable
fun VolumeContent(isOn: Boolean, onAccessibility: () -> Unit, onAppInfo: () -> Unit) {
    SheetTitle(
        "Por cima dos outros apps",
        if (isOn) "Ligado: o volume e a ilha aparecem em qualquer app" else "Precisa de um acesso de acessibilidade",
    )
    if (isOn) {
        SheetText(
            "Aperte os botões de volume em qualquer app: a barra aparece no lado da tela. " +
                "A ilha fica em volta da câmera, com a música, as chamadas e os timers. " +
                "Dois toques num espaço vazio da tela inicial bloqueiam o celular. " +
                "Em câmeras e despertadores os botões continuam com a função normal.",
        )
        Spacer(Modifier.height(8.dp))
        SheetRow("Gerenciar acesso", { gear(it) }, "Configurações de acessibilidade", onClick = onAccessibility)
        return
    }
    SheetText(
        "Para a barra de volume e a ilha aparecerem por cima dos outros apps (e para bloquear o celular com " +
            "dois toques na tela inicial), o Android pede um serviço de acessibilidade. O Glass Launcher só vê " +
            "os botões de volume e qual app está aberto: ele não lê nada do que aparece na tela.",
    )
    SheetRow(
        "1. Ligar \"Glass Launcher: volume e ilha\"", { island(it) },
        "Em Acessibilidade (às vezes dentro de \"Apps instalados\"), abra e ligue",
        onClick = onAccessibility,
    )
    SheetRow(
        "2. Se aparecer \"configuração restrita\"", { info(it) },
        "Em Informações do app, toque em ⋮ (canto de cima), em \"Permitir configurações restritas\" e volte ao passo 1",
        onClick = onAppInfo,
    )
    SheetText("O Android bloqueia esse acesso para apps instalados fora da Play Store até você permitir no passo 2.")
    Spacer(Modifier.height(8.dp))
}

/** The widgets that can be added: the launcher's own and the other apps'. */
@Composable
fun WidgetPickerContent(
    providers: List<WidgetProvider>?,
    onBuiltIn: (WidgetKind) -> Unit,
    onApps: () -> Unit,
    onProvider: (WidgetProvider) -> Unit,
) {
    SheetTitle("Adicionar widget", "Toque para pôr na tela inicial")
    SheetSection("Do Glass Launcher")
    WidgetKind.entries.forEach { kind ->
        SheetRow(kind.title, { widgets(it) }, kind.description) { onBuiltIn(kind) }
    }
    SheetRow("Apps", { plus(it) }, "Uma linha de apps com lugares livres", onClick = onApps)
    SheetSection("De outros apps")
    when {
        providers == null -> SheetText("Carregando…")
        providers.isEmpty() -> SheetText("Nenhum app instalado oferece widgets.")
        else -> providers.forEach { provider ->
            SheetRow(
                provider.label,
                { },
                "${provider.appLabel} · ${provider.minWidth}×${provider.minHeight} dp",
                leading = { PackageIconImage(provider.packageName, 30.dp) },
            ) { onProvider(provider) }
        }
    }
}
