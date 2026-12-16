package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import androidx.compose.runtime.Immutable
import io.github.akiraaa47sketch.launcher.ui.glass.GlassSettings
import io.github.akiraaa47sketch.launcher.ui.theme.HueShift
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/** Where the colour of the glass, the texts and the widgets comes from. */
enum class ColorMode(val title: String, val hue: Float?) {
    Auto("Automática", null),
    Original("Roxo", null),
    Blue("Azul", 262f),
    Cyan("Ciano", 212f),
    Green("Verde", 150f),
    Yellow("Amarelo", 95f),
    Orange("Laranja", 55f),
    Red("Vermelho", 25f),
    Pink("Rosa", 350f),
    Neutral("Neutro", null),
    ;

    /** The hue shift of the theme, given the colours of the wallpaper (for [Auto]). */
    fun shift(tone: WallpaperTone?): HueShift = when (this) {
        Original -> HueShift.None
        Neutral -> HueShift(0f, 0.12f)
        Auto -> tone?.let(WallpaperTone::shift) ?: HueShift.None
        else -> HueShift(wrapDegrees(hue!! - WallpaperTone.Reference.hue), 1f)
    }
}

internal fun wrapDegrees(d: Float): Float {
    var v = d % 360f
    if (v > 180f) v -= 360f
    if (v < -180f) v += 360f
    return if (abs(v) < 0.5f) 0f else v
}

/** How the pages of the home screen look while they slide. */
enum class PageEffect(val title: String) {
    Slide("Deslizar"),
    Depth("Profundidade"),
    Cards("Cartas"),
}

/**
 * How the home screen comes back after an app, or when the phone is unlocked
 * (the launcher's screen effects).
 */
enum class ScreenEffect(val title: String) {
    None("Nenhum"),
    /** It comes forward (it was the only one before). */
    Zoom("Zoom"),
    /** It comes into focus: blurred, then sharp (Android 12+; fades in before). */
    Blur("Desfoque"),
    /** The widgets and apps come up one row after another. */
    Cascade("Cascata"),
    /** A circle opens from the middle of the screen. */
    Reveal("Círculo"),
    /** It rises from below, fading in. */
    Rise("Subir"),
    /** It fades in from dark. */
    Fade("Esmaecer"),
}

/** What pulling down on the home screen opens. */
enum class PullDown(val title: String) {
    Panel("Central do launcher"),
    System("Barra do Android"),
}

/** How the drawer shows the apps. */
enum class DrawerStyle(val title: String) {
    /** Folders by category, with suggestions and the apps added lately (like the iPhone). */
    Library("Biblioteca"),
    /** Every app, in alphabetical order. */
    Grid("Grade"),
}

/** Which side of the screen the volume bar comes out of. */
enum class VolumeSide(val title: String) {
    Left("Esquerda"),
    Right("Direita"),
}

/**
 * The colour of the volume bar's fill: white (as on the iPhone), the launcher's colour
 * (the one chosen in Cor) or one of its own, as ARGB.
 */
enum class VolumeColor(val title: String, val argb: Long?) {
    White("Branco", 0xFFF4F1FA),
    Theme("Cor do tema", null),
    Blue("Azul", 0xFF0A84FF),
    Cyan("Ciano", 0xFF64D2FF),
    Green("Verde", 0xFF30D158),
    Yellow("Amarelo", 0xFFFFD60A),
    Orange("Laranja", 0xFFFF9F0A),
    Red("Vermelho", 0xFFFF453A),
    Pink("Rosa", 0xFFFF375F),
    Purple("Roxo", 0xFFBF5AF2),
}

/** How an app opens from the launcher. */
enum class OpenEffect(val title: String) {
    /** The home screen dives toward the icon while the app grows out of it (like the iPhone). */
    Dive("Mergulho"),
    /** The app grows out of its icon. */
    Icon("Do ícone"),
    /** The app is uncovered from its icon outward. */
    Reveal("Revelar"),
    /** The app comes in softly, growing a little as it fades in. */
    Soft("Suave"),
    /** Android's own animation. */
    System("Do sistema"),
}

/** What a tap on the small island does. */
enum class IslandTap(val title: String) {
    /** Opens the island, with the controls (like holding it). */
    Expand("Abre a ilha"),
    /** Opens the app (the player, the call, the timer). */
    OpenApp("Abre o app"),
}

/** The colour of the island's music bars and outline. */
enum class IslandColor(val title: String) {
    Cover("Da capa"),
    Theme("Do tema"),
    White("Branco"),
}

/** The marks on the apps that have notifications. */
enum class BadgeStyle(val title: String) {
    Off("Desligadas"),
    Dot("Bolinha"),
    Count("Número"),
}

/** Everything the user can change in the look of the launcher. */
@Immutable
data class LauncherSettings(
    val glass: GlassSettings = GlassSettings(),
    val colorMode: ColorMode = ColorMode.Auto,
    /** App columns on the home screen and in the drawer (4 or 5). */
    val columns: Int = 4,
    /** Size of the app icons: 0..1, 0.5 is the original size. */
    val iconSize: Float = 0.5f,
    val showLabels: Boolean = true,
    val showDock: Boolean = true,
    /** Ask for the fastest refresh rate of the screen (120 Hz). */
    val highRefresh: Boolean = true,
    val showFps: Boolean = false,
    val pageEffect: PageEffect = PageEffect.Slide,
    /** How the home screen comes back after an app. */
    val returnEffect: ScreenEffect = ScreenEffect.Zoom,
    /** How the home screen shows when the phone is unlocked. */
    val unlockEffect: ScreenEffect = ScreenEffect.Blur,
    /** How an app opens. */
    val openEffect: OpenEffect = OpenEffect.Dive,
    /** The lyrics widget looks lyrics up on LRCLIB (sends the song's name and artist): off until turned on. */
    val lyricsOnline: Boolean = false,
    /** The widgets move on their own (the weather, the water of the battery and of the water widget). */
    val liveWidgets: Boolean = true,
    /** What pulling down on the home screen opens. */
    val pullDown: PullDown = PullDown.Panel,
    /**
     * How solid the control center is (0..1): how dark the home screen gets behind it
     * and how much colour its cards have over the wallpaper.
     */
    val panelOpacity: Float = 0.6f,
    /**
     * How solid the glass of the home screen is (its icons, widgets, dock and folders):
     * 0 clear, only the edges over the wallpaper; 0.5 the original look; 1 almost solid.
     */
    val homeGlass: Float = 0.5f,
    /** The same for the drawer: its background and the tiles of its apps. */
    val drawerGlass: Float = 0.5f,
    /** Two quick taps on an empty part of the home screen lock the phone. */
    val doubleTapLock: Boolean = true,
    val drawerStyle: DrawerStyle = DrawerStyle.Library,
    /**
     * The folders of the library in the order the user arranged them (their ids);
     * empty: the automatic order (the most used first).
     */
    val libraryOrder: List<String> = emptyList(),
    /** The volume keys show the launcher's glass bar (like the iPhone) instead of the system one. */
    val volumeHud: Boolean = true,
    val volumeSide: VolumeSide = VolumeSide.Left,
    val volumeColor: VolumeColor = VolumeColor.White,
    /** The island around the front camera (like the iPhone), over every app. */
    val island: Boolean = true,
    /** What plays, in the island. */
    val islandMusic: Boolean = true,
    /** Calls, timers and directions, in the island. */
    val islandLive: Boolean = true,
    /** The charger, for a moment. */
    val islandCharging: Boolean = true,
    /** Silent mode, vibrate and sound, for a moment. */
    val islandRinger: Boolean = true,
    /** Headphones that come in, for a moment. */
    val islandHeadphones: Boolean = true,
    /** The notifications that come, in the island, to read and answer. */
    val islandNotices: Boolean = true,
    /** How long a notification stays in the island (3, 5 or 8 s). */
    val islandNoticeSeconds: Int = 5,
    /** What the notifications say, also with the phone locked. */
    val islandNoticeLocked: Boolean = false,
    val islandTap: IslandTap = IslandTap.Expand,
    val islandColor: IslandColor = IslandColor.Cover,
    /** A thin line of colour around the island. */
    val islandGlow: Boolean = false,
    /** A little vibration when the island opens. */
    val islandHaptics: Boolean = true,
    /** How far down the island sits (dp, negative: up), to fit it around the camera. */
    val islandOffset: Int = 0,
    /** How tall the small island is: 0..1, 0.5 is the original height. */
    val islandHeight: Float = 0.5f,
    /**
     * Android's own pop-up of a notification is hidden while the island tells it
     * (needs a permission given once from a computer, see the island's page).
     */
    val islandHideHeadsUp: Boolean = false,
    /** The marks on the apps with notifications. */
    val badges: BadgeStyle = BadgeStyle.Dot,
    /** The icons in one colour, the launcher's (like Android's themed icons). */
    val themedIcons: Boolean = false,
    /** Themed icons also for the apps that have none of their own (made from their icon). */
    val themedAll: Boolean = true,
) {
    /** Any alert of the island (charger, ringer, headphones). */
    val islandAlerts: Boolean get() = islandCharging || islandRinger || islandHeadphones

    val iconScale: Float get() = 0.8f + 0.4f * iconSize

    /** The island's height, as a factor of the original one. */
    val islandHeightScale: Float get() = 0.75f + 0.5f * islandHeight

    fun toJson(): String = JSONObject().apply {
        put("blur", glass.blur.toDouble())
        put("opacity", glass.opacity.toDouble())
        put("edges", glass.edges.toDouble())
        put("thickness", glass.thickness.toDouble())
        put("corners", glass.corners.toDouble())
        put("bloom", glass.bloom.toDouble())
        put("dim", glass.dim.toDouble())
        put("glassOn", glass.enabled)
        put("color", colorMode.name)
        put("columns", columns)
        put("iconSize", iconSize.toDouble())
        put("labels", showLabels)
        put("dock", showDock)
        put("highRefresh", highRefresh)
        put("fps", showFps)
        put("pageEffect", pageEffect.name)
        put("returnEffect", returnEffect.name)
        put("unlockEffect", unlockEffect.name)
        put("openEffect", openEffect.name)
        put("lyricsOnline", lyricsOnline)
        put("liveWidgets", liveWidgets)
        put("pullDown", pullDown.name)
        put("panelOpacity", panelOpacity.toDouble())
        put("homeGlass", homeGlass.toDouble())
        put("drawerGlass", drawerGlass.toDouble())
        put("doubleTapLock", doubleTapLock)
        put("drawerStyle", drawerStyle.name)
        if (libraryOrder.isNotEmpty()) put("libraryOrder", JSONArray(libraryOrder))
        put("volumeHud", volumeHud)
        put("volumeSide", volumeSide.name)
        put("volumeColor", volumeColor.name)
        put("island", island)
        put("islandMusic", islandMusic)
        put("islandLive", islandLive)
        put("islandCharging", islandCharging)
        put("islandRinger", islandRinger)
        put("islandHeadphones", islandHeadphones)
        put("islandNotices", islandNotices)
        put("islandNoticeSeconds", islandNoticeSeconds)
        put("islandNoticeLocked", islandNoticeLocked)
        put("islandTap", islandTap.name)
        put("islandColor", islandColor.name)
        put("islandGlow", islandGlow)
        put("islandHaptics", islandHaptics)
        put("islandOffset", islandOffset)
        put("islandHeight", islandHeight.toDouble())
        put("islandHideHeadsUp", islandHideHeadsUp)
        put("badges", badges.name)
        put("themedIcons", themedIcons)
        put("themedAll", themedAll)
    }.toString()

    companion object {
        fun fromJson(json: String?): LauncherSettings {
            if (json == null) return LauncherSettings()
            return runCatching {
                val o = JSONObject(json)
                val d = LauncherSettings()
                fun f(name: String, default: Float) = o.optDouble(name, default.toDouble()).toFloat().coerceIn(0f, 1f)
                LauncherSettings(
                    glass = GlassSettings(
                        blur = f("blur", d.glass.blur),
                        opacity = f("opacity", d.glass.opacity),
                        edges = f("edges", d.glass.edges),
                        thickness = f("thickness", d.glass.thickness),
                        corners = f("corners", d.glass.corners),
                        bloom = f("bloom", d.glass.bloom),
                        dim = f("dim", d.glass.dim),
                        enabled = o.optBoolean("glassOn", d.glass.enabled),
                    ),
                    colorMode = runCatching { ColorMode.valueOf(o.optString("color")) }.getOrDefault(d.colorMode),
                    columns = o.optInt("columns", d.columns).coerceIn(4, 5),
                    iconSize = f("iconSize", d.iconSize),
                    showLabels = o.optBoolean("labels", d.showLabels),
                    showDock = o.optBoolean("dock", d.showDock),
                    highRefresh = o.optBoolean("highRefresh", d.highRefresh),
                    showFps = o.optBoolean("fps", d.showFps),
                    pageEffect = runCatching { PageEffect.valueOf(o.optString("pageEffect")) }.getOrDefault(d.pageEffect),
                    // the zoom was a switch before
                    returnEffect = runCatching { ScreenEffect.valueOf(o.optString("returnEffect")) }.getOrElse {
                        if (o.optBoolean("zoomOnReturn", true)) d.returnEffect else ScreenEffect.None
                    },
                    unlockEffect = runCatching { ScreenEffect.valueOf(o.optString("unlockEffect")) }.getOrDefault(d.unlockEffect),
                    openEffect = runCatching { OpenEffect.valueOf(o.optString("openEffect")) }.getOrDefault(d.openEffect),
                    lyricsOnline = o.optBoolean("lyricsOnline", d.lyricsOnline),
                    liveWidgets = o.optBoolean("liveWidgets", d.liveWidgets),
                    pullDown = runCatching { PullDown.valueOf(o.optString("pullDown")) }.getOrDefault(d.pullDown),
                    panelOpacity = o.optDouble("panelOpacity", d.panelOpacity.toDouble()).toFloat().coerceIn(0f, 1f),
                    homeGlass = f("homeGlass", d.homeGlass),
                    drawerGlass = f("drawerGlass", d.drawerGlass),
                    doubleTapLock = o.optBoolean("doubleTapLock", d.doubleTapLock),
                    drawerStyle = runCatching { DrawerStyle.valueOf(o.optString("drawerStyle")) }.getOrDefault(d.drawerStyle),
                    libraryOrder = o.optJSONArray("libraryOrder")?.let { a ->
                        (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotEmpty) }.distinct()
                    } ?: d.libraryOrder,
                    volumeHud = o.optBoolean("volumeHud", d.volumeHud),
                    volumeSide = runCatching { VolumeSide.valueOf(o.optString("volumeSide")) }.getOrDefault(d.volumeSide),
                    volumeColor = runCatching { VolumeColor.valueOf(o.optString("volumeColor")) }.getOrDefault(d.volumeColor),
                    island = o.optBoolean("island", d.island),
                    islandMusic = o.optBoolean("islandMusic", d.islandMusic),
                    islandLive = o.optBoolean("islandLive", d.islandLive),
                    // the three alerts were one switch before
                    islandCharging = o.optBoolean("islandCharging", o.optBoolean("islandAlerts", d.islandCharging)),
                    islandRinger = o.optBoolean("islandRinger", o.optBoolean("islandAlerts", d.islandRinger)),
                    islandHeadphones = o.optBoolean("islandHeadphones", o.optBoolean("islandAlerts", d.islandHeadphones)),
                    islandNotices = o.optBoolean("islandNotices", d.islandNotices),
                    islandNoticeSeconds = o.optInt("islandNoticeSeconds", d.islandNoticeSeconds).coerceIn(2, 15),
                    islandNoticeLocked = o.optBoolean("islandNoticeLocked", d.islandNoticeLocked),
                    islandTap = runCatching { IslandTap.valueOf(o.optString("islandTap")) }.getOrDefault(d.islandTap),
                    islandColor = runCatching { IslandColor.valueOf(o.optString("islandColor")) }.getOrDefault(d.islandColor),
                    islandGlow = o.optBoolean("islandGlow", d.islandGlow),
                    islandHaptics = o.optBoolean("islandHaptics", d.islandHaptics),
                    islandOffset = o.optInt("islandOffset", d.islandOffset).coerceIn(ISLAND_OFFSET_MIN, ISLAND_OFFSET_MAX),
                    islandHeight = f("islandHeight", d.islandHeight),
                    islandHideHeadsUp = o.optBoolean("islandHideHeadsUp", d.islandHideHeadsUp),
                    badges = runCatching { BadgeStyle.valueOf(o.optString("badges")) }.getOrDefault(d.badges),
                    themedIcons = o.optBoolean("themedIcons", d.themedIcons),
                    themedAll = o.optBoolean("themedAll", d.themedAll),
                )
            }.getOrDefault(LauncherSettings())
        }
    }
}

/** How far the island can be moved up and down (dp). */
const val ISLAND_OFFSET_MIN = -24
const val ISLAND_OFFSET_MAX = 60

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(LauncherSettings.fromJson(prefs.getString("settings", null)))
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    fun update(change: (LauncherSettings) -> LauncherSettings) {
        val next = change(_settings.value)
        if (next == _settings.value) return
        _settings.value = next
        prefs.edit().putString("settings", next.toJson()).apply()
    }
}
