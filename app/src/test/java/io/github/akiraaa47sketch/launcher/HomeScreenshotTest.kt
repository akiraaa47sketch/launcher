package io.github.akiraaa47sketch.launcher

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.graphicsLayer
import io.github.akiraaa47sketch.launcher.ui.home.CoverLooks
import io.github.akiraaa47sketch.launcher.ui.home.DigitalClockWidget
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.assert
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import io.github.akiraaa47sketch.launcher.data.VolumeEvent
import io.github.akiraaa47sketch.launcher.ui.SettingsContent
import io.github.akiraaa47sketch.launcher.ui.VolumeContent
import io.github.akiraaa47sketch.launcher.ui.volume.VolumeBar
import io.github.akiraaa47sketch.launcher.ui.volume.VolumeHud
import kotlinx.coroutines.flow.MutableSharedFlow
import io.github.akiraaa47sketch.launcher.data.AppGrid
import io.github.akiraaa47sketch.launcher.data.PageEffect
import io.github.akiraaa47sketch.launcher.data.Slot
import io.github.akiraaa47sketch.launcher.ui.drag.DragController
import io.github.akiraaa47sketch.launcher.ui.drag.DragGhost
import io.github.akiraaa47sketch.launcher.ui.drag.DragPayload
import io.github.akiraaa47sketch.launcher.ui.drag.DragStart
import io.github.akiraaa47sketch.launcher.ui.drag.DropZone
import io.github.akiraaa47sketch.launcher.ui.drag.DropZones
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.akiraaa47sketch.launcher.data.AppDrop
import io.github.akiraaa47sketch.launcher.data.BadgeStyle
import io.github.akiraaa47sketch.launcher.data.IconTheme
import io.github.akiraaa47sketch.launcher.data.IslandTap
import io.github.akiraaa47sketch.launcher.ui.IslandSettingsContent
import io.github.akiraaa47sketch.launcher.data.VolumeLevels
import io.github.akiraaa47sketch.launcher.data.VolumeStream
import io.github.akiraaa47sketch.launcher.ui.home.Badges
import io.github.akiraaa47sketch.launcher.ui.home.FolderPopup
import io.github.akiraaa47sketch.launcher.ui.home.LocalBadges
import io.github.akiraaa47sketch.launcher.ui.home.LocalFolders
import io.github.akiraaa47sketch.launcher.ui.home.OpenFolder
import io.github.akiraaa47sketch.launcher.data.AgendaEvent
import io.github.akiraaa47sketch.launcher.data.AppCategories
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.AppLibrary
import io.github.akiraaa47sketch.launcher.data.DrawerStyle
import io.github.akiraaa47sketch.launcher.data.LibraryFolder
import io.github.akiraaa47sketch.launcher.data.Usage
import io.github.akiraaa47sketch.launcher.data.CalendarState
import io.github.akiraaa47sketch.launcher.data.ColorMode
import io.github.akiraaa47sketch.launcher.data.DayForecast
import io.github.akiraaa47sketch.launcher.data.HomeLayout
import io.github.akiraaa47sketch.launcher.data.HomePage
import io.github.akiraaa47sketch.launcher.data.LauncherSettings
import io.github.akiraaa47sketch.launcher.data.LocalIconSource
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.data.WallpaperRepository
import io.github.akiraaa47sketch.launcher.data.WallpaperTone
import io.github.akiraaa47sketch.launcher.data.Weather
import io.github.akiraaa47sketch.launcher.data.WidgetItem
import io.github.akiraaa47sketch.launcher.data.WidgetKind
import io.github.akiraaa47sketch.launcher.data.WidgetRow
import io.github.akiraaa47sketch.launcher.ui.AppearanceContent
import io.github.akiraaa47sketch.launcher.ui.drawer.AppDrawer
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassMasks
import io.github.akiraaa47sketch.launcher.ui.glass.WallpaperBackdrop
import io.github.akiraaa47sketch.launcher.ui.home.BatteryInfo
import io.github.akiraaa47sketch.launcher.ui.home.EditActions
import io.github.akiraaa47sketch.launcher.ui.home.EditState
import io.github.akiraaa47sketch.launcher.ui.home.HomeActions
import io.github.akiraaa47sketch.launcher.ui.home.HomeModel
import io.github.akiraaa47sketch.launcher.ui.home.HomeScreen
import io.github.akiraaa47sketch.launcher.ui.home.HostedContent
import io.github.akiraaa47sketch.launcher.ui.home.WidgetData
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.info
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.swap
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.trash
import io.github.akiraaa47sketch.launcher.ui.sheets.AppSheetHeader
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSheet
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetRow
import io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import io.github.akiraaa47sketch.launcher.data.ClockColor
import io.github.akiraaa47sketch.launcher.data.ClockFont
import io.github.akiraaa47sketch.launcher.data.ClockStyle
import io.github.akiraaa47sketch.launcher.data.WaterState
import io.github.akiraaa47sketch.launcher.data.TimerWidgetState
import io.github.akiraaa47sketch.launcher.data.LyricsText
import io.github.akiraaa47sketch.launcher.data.Lyrics
import io.github.akiraaa47sketch.launcher.data.LyricsQuery
import io.github.akiraaa47sketch.launcher.data.LyricsState
import io.github.akiraaa47sketch.launcher.data.AlbumEntry
import io.github.akiraaa47sketch.launcher.data.QueueEntry
import io.github.akiraaa47sketch.launcher.data.SavedAlbum
import io.github.akiraaa47sketch.launcher.data.SpotifyType
import io.github.akiraaa47sketch.launcher.data.WidgetLook
import io.github.akiraaa47sketch.launcher.data.WidgetParts
import io.github.akiraaa47sketch.launcher.data.WidgetTint
import io.github.akiraaa47sketch.launcher.ui.WidgetLookContent
import io.github.akiraaa47sketch.launcher.ui.AlbumsContent
import io.github.akiraaa47sketch.launcher.ui.AlbumsSheetActions
import io.github.akiraaa47sketch.launcher.ui.home.WidgetPreview
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.runtime.mutableFloatStateOf
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBody
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

/**
 * Renders the home screen with the data of the reference picture (Monday,
 * 15 December, 21:47, 24° in Itapetininga, Deftones playing…) so the result can
 * be compared with it. Run with `./gradlew recordRoborazziDebug`; the images go
 * to app/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class HomeScreenshotTest {

    init {
        // every piece of glass drawn at once, not on its own thread
        GlassMasks.synchronous = true
        CoverLooks.synchronous = true
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val now: Long = Calendar.getInstance().apply {
        set(2025, Calendar.DECEMBER, 15, 21, 47, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun app(pkg: String, label: String) =
        AppInfo("$pkg/.Main", ComponentName(pkg, "$pkg.Main"), null, label)

    private val favorites = listOf(
        app("com.android.vending", "Play Store"),
        app("com.google.android.youtube", "YouTube"),
        app("com.spotify.music", "Spotify"),
        app("com.discord", "Discord"),
        app("com.android.camera", "Câmera"),
        app("com.android.gallery", "Galeria"),
        app("com.android.settings", "Configurações"),
        app("com.whatsapp", "WhatsApp"),
    )
    private val dock = listOf(
        app("com.android.dialer", "Telefone"),
        app("com.google.android.apps.messaging", "Mensagens"),
        app("com.android.chrome", "Chrome"),
    )
    private val pages = listOf(
        listOf("Agenda", "Calculadora", "Contatos", "Drive", "Gmail", "Instagram", "Maps", "Netflix",
            "Notas", "Relógio", "Telegram", "Uber").map { app("com.example.${it.lowercase()}", it) },
        listOf("Arquivos", "Fotos", "Gravador", "Meet", "TikTok").map { app("com.example.${it.lowercase()}", it) },
    )
    private val allApps = favorites + dock + pages.flatten()

    private val layout = HomeLayout.build(
        favorites = favorites.map { it.key },
        dock = dock.map { it.key },
        appPages = pages.map { page -> page.map { it.key } },
        labels = emptyMap(),
    )

    private fun model(layout: HomeLayout = this.layout) = HomeModel(layout, allApps.associateBy { it.key })

    private val media = MediaState(
        hasAccess = true,
        active = true,
        title = "My Own Summer",
        artist = "Deftones",
        art = FakeIcons.albumArt(),
        isPlaying = true,
        position = 58_000,
        duration = 214_000,
        packageName = "com.spotify.music",
    )

    private val data: WidgetData
        get() {
            val day = 24 * 3600 * 1000L
            return WidgetData(
                now = now,
                is24h = true,
                calendar = CalendarState.NoEvents,
                agenda = listOf(
                    AgendaEvent("Dentista", now + 14 * 3600 * 1000L, now + 15 * 3600 * 1000L, false),
                    AgendaEvent("Aniversário da Ana", now + 2 * day, now + 3 * day, true),
                    AgendaEvent("Reunião do projeto", now + 3 * day + 3600 * 1000L, now + 3 * day + 7200 * 1000L, false),
                ),
                hasCalendar = true,
                weather = Weather(
                    24, 1, false, 31, 18, "Itapetininga", now,
                    days = listOf(
                        DayForecast("2025-12-15", 1, 31, 18),
                        DayForecast("2025-12-16", 3, 28, 19),
                        DayForecast("2025-12-17", 61, 24, 17),
                        DayForecast("2025-12-18", 95, 26, 18),
                        DayForecast("2025-12-19", 2, 30, 20),
                        DayForecast("2025-12-20", 0, 32, 21),
                    ),
                ),
                battery = BatteryInfo(78, false),
                media = media,
                mediaSourceLabel = "Spotify",
                liveProgress = false,
            )
        }

    private fun originalWallpaper(): Bitmap {
        val options = BitmapFactory.Options().apply { inScaled = false }
        return BitmapFactory.decodeResource(compose.activity.resources, R.drawable.wallpaper_default, options)
    }

    /** A bright, colourful picture unlike the original: teal sky, orange sun. */
    private fun sunsetWallpaper(): Bitmap {
        val w = 1080
        val h = 2400
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xFF0E4D5C.toInt(), 0xFF2A8C8C.toInt(), 0xFFF2A65A.toInt(), 0xFF8C3B2E.toInt()),
            floatArrayOf(0f, 0.45f, 0.72f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = RadialGradient(
            w * 0.7f, h * 0.62f, w * 0.35f,
            intArrayOf(0xFFFFE3A3.toInt(), 0x00FFB060), null, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return bitmap
    }

    private fun render(
        settings: LauncherSettings = LauncherSettings(),
        picture: Bitmap = originalWallpaper(),
        content: @Composable (LauncherSettings) -> Unit,
    ) {
        val blurred = WallpaperRepository.blurred(picture, settings.glass.blur)
        val tone = WallpaperTone.analyze(picture)
        val theme = ThemeColors(settings.colorMode.shift(tone))
        compose.setContent {
            CompositionLocalProvider(LocalIconSource provides FakeIcons) {
                WallpaperBackdrop(
                    sharp = picture.asImageBitmap(),
                    blurred = blurred,
                    settings = settings.glass,
                    theme = theme,
                    glassDarkening = tone.glassDarkening,
                ) { content(settings) }
            }
        }
    }

    @Composable
    private fun Home(
        settings: LauncherSettings,
        page: Int = 0,
        model: HomeModel = model(),
        edit: EditState? = null,
        editActions: EditActions = object : EditActions {},
        hosted: HostedContent = { _, m -> Box(m) },
        drag: DragController? = null,
        pageEffect: PageEffect = PageEffect.Slide,
        /** Part of the way to the next page (-0.5 to 0.5), as in the middle of a swipe. */
        pageOffset: Float = 0f,
        data: WidgetData = this.data,
        actions: HomeActions = object : HomeActions {},
    ) {
        HomeScreen(
            model = model,
            data = data,
            settings = settings,
            pagerState = rememberPagerState(initialPage = page, initialPageOffsetFraction = pageOffset) { model.layout.pages.size },
            topInset = 46.dp,
            bottomInset = 24.dp,
            actions = actions,
            edit = edit,
            editActions = editActions,
            hosted = hosted,
            drag = drag,
            pageEffect = pageEffect,
        )
    }

    @Test
    fun home() {
        render { Home(it) }
        compose.onRoot().captureRoboImage("screenshots/home.png")
    }

    /** Another cover: a warm gradient with a ring, unlike the first one. */
    private fun otherArt(): androidx.compose.ui.graphics.ImageBitmap {
        val size = 220
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFFE0563B.toInt(), 0xFF3B1A6B.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 14f
        paint.color = 0xCCFFE7B0.toInt()
        canvas.drawCircle(size / 2f, size / 2f, size * 0.28f, paint)
        return bitmap.asImageBitmap()
    }

    /** "Próxima" on the music card: the next song comes in from the right while the other leaves. */
    @Test
    fun musicSkip() {
        var playing by mutableStateOf(media)
        val next = media.copy(title = "Change (In the House of Flies)", artist = "Deftones", art = otherArt(), position = 0)
        render {
            Home(
                it,
                data = data.copy(media = playing),
                actions = object : HomeActions {
                    override fun mediaNext() {
                        playing = next
                    }
                },
            )
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Próxima").performClick()
        compose.mainClock.advanceTimeBy(140)
        compose.onRoot().captureRoboImage("screenshots/music_skip.png")
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Change (In the House of Flies)").assertExists()
        compose.onNodeWithText("My Own Summer").assertDoesNotExist()
        compose.onRoot().captureRoboImage("screenshots/music_skipped.png")
    }

    /** A minute later: the last digit of the clock rolls up, the others stay. */
    @Test
    fun clockRoll() {
        var time by mutableStateOf(now)
        var battery by mutableStateOf(BatteryInfo(78, false))
        render { Home(it, data = data.copy(now = time, battery = battery)) }
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread {
            time = now + 60_000L
            battery = BatteryInfo(79, true)
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onRoot().captureRoboImage("screenshots/clock_roll.png")
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("21:48").assertExists()
        compose.onNodeWithText("79%").assertExists()
        compose.onRoot().captureRoboImage("screenshots/clock_rolled.png")
    }

    @Test
    fun homeSecondPage() {
        render { Home(it, page = 1) }
        compose.onRoot().captureRoboImage("screenshots/home_page2.png")
    }

    /** Apps of every kind, with their folders worked out as on a phone. */
    private val libraryApps: List<AppInfo> by lazy {
        val more = listOf(
            "com.instagram.android" to "Instagram", "com.netflix.mediaclient" to "Netflix",
            "com.google.android.apps.maps" to "Maps", "com.ubercab" to "Uber", "org.telegram.messenger" to "Telegram",
            "com.zhiliaoapp.musically" to "TikTok", "com.google.android.gm" to "Gmail", "com.nu.production" to "Nubank",
            "com.picpay" to "PicPay", "br.com.brainweb.ifood" to "iFood", "com.mercadolibre" to "Mercado Livre",
            "com.duolingo" to "Duolingo", "com.strava" to "Strava", "com.amazon.kindle" to "Kindle",
            "com.dts.freefireth" to "Free Fire", "com.roblox.client" to "Roblox", "com.canva.editor" to "Canva",
            "com.google.android.apps.photos" to "Fotos", "com.google.android.calculator" to "Calculadora",
            "com.google.android.deskclock" to "Relógio", "com.google.android.apps.docs" to "Drive",
            "com.waze" to "Waze", "com.airbnb.android" to "Airbnb", "com.shopee.br" to "Shopee",
            "com.google.android.apps.youtube.music" to "YT Music", "com.calm.android" to "Calm",
            "com.google.android.apps.classroom" to "Classroom", "org.wikipedia" to "Wikipédia",
            "com.lemon.lvoverseas" to "CapCut", "com.supercell.clashroyale" to "Clash Royale",
            "com.example.notas" to "Notas", "com.example.lanterna" to "Lanterna", "com.example.bussola" to "Bússola",
            "com.example.radio" to "Rádio FM", "com.example.receitas" to "Receitas",
        ).map { (pkg, label) -> app(pkg, label) }
        (favorites + dock + more).mapIndexed { i, app ->
            app.copy(
                category = AppCategories.of(app.packageName, app.label),
                // the last ones were installed lately
                installedAt = now - (60 - i) * 24 * 3600 * 1000L,
            )
        }.sortedBy { it.label.lowercase() }
    }

    private fun libraryFolders(): List<LibraryFolder> {
        val used = listOf("WhatsApp", "Instagram", "Spotify", "YouTube", "Chrome", "iFood", "Nubank", "Maps")
        var usage = emptyMap<String, Usage>()
        used.forEachIndexed { i, label ->
            val key = libraryApps.first { it.label == label }.key
            repeat(8 - i) { usage = usage + (key to (usage[key] ?: Usage.None).opened(now - 3600_000L)) }
        }
        return AppLibrary.build(libraryApps, usage, layout.appKeys, now)
    }

    @Composable
    private fun Library(settings: LauncherSettings, pickTitle: String? = null) {
        AppDrawer(
            apps = libraryApps, labels = emptyMap(),
            topInset = 46.dp, bottomInset = 24.dp, pickTitle = pickTitle,
            onApp = { _, _ -> }, onAppLongPress = {}, onClose = {},
            columns = settings.columns, iconScale = settings.iconScale,
            library = remember { libraryFolders() },
        )
    }

    @Test
    fun drawer() {
        render {
            Home(it)
            Library(it)
        }
        compose.onRoot().captureRoboImage("screenshots/drawer.png")
    }

    @Test
    fun drawerGrid() {
        render {
            Home(it)
            AppDrawer(
                apps = allApps.sortedBy { app -> app.label.lowercase() }, labels = emptyMap(),
                topInset = 46.dp, bottomInset = 24.dp, pickTitle = null,
                onApp = { _, _ -> }, onAppLongPress = {}, onClose = {},
                style = DrawerStyle.Grid,
            )
        }
        compose.onRoot().captureRoboImage("screenshots/drawer_grid.png")
    }

    /** Held and carried, a folder of the library goes to another place, and the order is kept. */
    @Test
    fun drawerArranging() {
        val folders = libraryFolders()
        var arranged: List<String>? = null
        render {
            Home(it)
            var arranging by remember { mutableStateOf(false) }
            AppDrawer(
                apps = libraryApps, labels = emptyMap(),
                topInset = 46.dp, bottomInset = 24.dp, pickTitle = null,
                onApp = { _, _ -> }, onAppLongPress = {}, onClose = {},
                library = folders,
                arranging = arranging,
                onArranging = { on -> arranging = on },
                onArranged = { ids -> arranged = ids },
            )
        }
        fun titleAt(title: String) = compose.onAllNodesWithText(title).fetchSemanticsNodes().first().boundsInRoot.center
        val from = titleAt(folders[0].title)
        val to = titleAt(folders[3].title)
        // held still until it is picked up...
        compose.onRoot().performTouchInput {
            down(from)
            val still = viewConfiguration.longPressTimeoutMillis + 150
            repeat((still / 25).toInt()) { moveTo(from, delayMillis = 25) }
        }
        compose.waitForIdle()
        // ...then carried, in steps, over the fourth folder
        val steps = 12
        for (i in 1..steps) {
            val p = from + (to - from) * (i / steps.toFloat())
            compose.onRoot().performTouchInput { moveTo(p) }
            compose.waitForIdle()
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("screenshots/drawer_arranging.png")
        assertTrue(compose.onAllNodesWithText("Concluído").fetchSemanticsNodes().isNotEmpty())
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        assertEquals(AppLibrary.moved(folders.map { it.id }, 0, 3), arranged)
    }

    /** How many times a text is on the screen (the next page of the home screen waits beside it). */
    private fun shown(text: String): Int {
        val width = compose.onRoot().fetchSemanticsNode().size.width
        return compose.onAllNodesWithText(text).fetchSemanticsNodes().count {
            val r = it.boundsInRoot
            r.width > 0f && r.height > 0f && r.center.x in 0f..width.toFloat()
        }
    }

    /** A tap on the small apps of a folder opens it, grown out of its card. */
    @Test
    fun drawerFolder() {
        render {
            Home(it)
            Library(it)
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Abrir Social").performClick()
        compose.mainClock.advanceTimeBy(80)
        compose.onRoot().captureRoboImage("screenshots/drawer_folder_opening.png")
        compose.mainClock.advanceTimeBy(1000)
        compose.onRoot().captureRoboImage("screenshots/drawer_folder.png")
        assertEquals(1, shown("Telegram"))
    }

    /** Touching the search shows every app by name, with the letters on the side; typing narrows it. */
    @Test
    fun drawerSearch() {
        render {
            Home(it)
            Library(it)
        }
        compose.onNode(hasSetTextAction()).performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.onRoot().captureRoboImage("screenshots/drawer_list.png")
        compose.onNodeWithText("Cancelar").assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("ma")
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("screenshots/drawer_search.png")
        assertEquals(1, shown("Maps"))
        assertEquals(1, shown("Gmail"))
        assertEquals(0, shown("Netflix"))
    }

    @Test
    fun appMenu() {
        val spotify = favorites[2]
        render {
            Home(it)
            GlassSheet(value = spotify, onDismiss = {}, bottomInset = 24.dp) { app ->
                AppSheetHeader(app, app.label)
                SheetRow("Trocar app", { swap(it) }) {}
                SheetRow("Remover daqui", { close(it) }) {}
                SheetRow("Informações do app", { info(it) }) {}
                SheetRow("Desinstalar", { trash(it) }, destructive = true) {}
            }
        }
        compose.onRoot().captureRoboImage("screenshots/app_menu.png")
    }

    /** Editing, with the music card selected (its handles and the bar of actions). */
    @Test
    fun editMode() {
        val row = layout.pages[0].blocks[1] as WidgetRow
        render { Home(it, edit = EditState(row.id, row.items[1].id)) }
        compose.onRoot().captureRoboImage("screenshots/edit_mode.png")
    }

    /** Another app's widget selected: all its buttons fit the bar, and "vidro" turns its glass off. */
    @Test
    fun editHostedWidget() {
        val row = layout.pages[0].blocks[1] as WidgetRow
        val widget = WidgetItem.Hosted(9001, 42, "com.example/.Widget", weight = 120f)
        val withWidget = row.copy(items = listOf(row.items[0], widget, row.items[1]))
        val first = layout.pages[0].let { p -> p.copy(blocks = p.blocks.map { if (it.id == row.id) withWidget else it }) }
        val edited = layout.copy(pages = listOf(first) + layout.pages.drop(1))
        val toggled = mutableListOf<Long>()
        render {
            Home(
                it,
                model = model(edited),
                edit = EditState(row.id, widget.id),
                editActions = object : EditActions {
                    override fun toggleGlass(item: Long) {
                        toggled += item
                    }
                },
                hosted = { _, m ->
                    GlassBox(m, contentAlignment = Alignment.Center) {
                        BasicText(
                            "Widget de\noutro app",
                            style = TextStyle(color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center),
                        )
                    }
                },
            )
        }
        compose.onRoot().captureRoboImage("screenshots/edit_hosted.png")
        compose.onNodeWithText("vidro").performClick()
        assertEquals(listOf(widget.id), toggled)
    }

    /** A page of the newer widgets. */
    @Test
    fun moreWidgets() {
        var id = 1000L
        fun item(kind: WidgetKind, text: String = "") = WidgetItem.BuiltIn(id++, kind, text = text)
        val page = HomePage(
            listOf(
                WidgetRow(id++, 0f, 160f, listOf(item(WidgetKind.AnalogClock), item(WidgetKind.Note, "Comprar pão\nLigar pro João às 18h"))),
                WidgetRow(id++, 18f, 132f, listOf(item(WidgetKind.Forecast))),
                WidgetRow(id++, 18f, 170f, listOf(item(WidgetKind.Agenda))),
            ),
        )
        val withPage = layout.copy(pages = layout.pages + page)
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage)) }
        compose.onRoot().captureRoboImage("screenshots/more_widgets.png")
    }

    private fun playerPage(): HomeLayout {
        var id = 2000L
        val page = HomePage(
            listOf(
                WidgetRow(id++, 0f, 206.7f, listOf(WidgetItem.BuiltIn(id++, WidgetKind.Player))),
                WidgetRow(
                    id++, 18f, 146f,
                    listOf(WidgetItem.BuiltIn(id++, WidgetKind.Media), WidgetItem.BuiltIn(id++, WidgetKind.Battery)),
                ),
            ),
        )
        return layout.copy(pages = layout.pages + page)
    }

    /** The big music player, in the colours of the cover of what plays. */
    @Test
    fun musicPlayer() {
        val withPage = playerPage()
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage)) }
        compose.onRoot().captureRoboImage("screenshots/music_player.png")
    }

    /** Another cover, paused: the player takes its colours. */
    @Test
    fun musicPlayerOtherCover() {
        val withPage = playerPage()
        val other = media.copy(title = "Pôr do Sol", artist = "Banda Imaginária", art = otherArt(), isPlaying = false, position = 151_000)
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage), data = data.copy(media = other)) }
        compose.onRoot().captureRoboImage("screenshots/music_player_other.png")
    }

    /** Another wallpaper: the glass and the colours follow it. */
    @Test
    fun otherWallpaper() {
        render(picture = sunsetWallpaper()) { Home(it) }
        compose.onRoot().captureRoboImage("screenshots/other_wallpaper.png")
    }

    @Test
    fun bloom() {
        val settings = LauncherSettings().let { it.copy(glass = it.glass.copy(bloom = 0.8f, edges = 0.7f)) }
        render(settings) { Home(it) }
        compose.onRoot().captureRoboImage("screenshots/bloom.png")
    }

    @Test
    fun appearanceSheet() {
        val settings = LauncherSettings(colorMode = ColorMode.Cyan)
        render(settings) {
            Home(it)
            GlassSheet(value = Unit, onDismiss = {}, bottomInset = 24.dp, scrim = 0.15f, maxHeight = 0.56f) {
                AppearanceContent(settings) {}
            }
        }
        compose.onRoot().captureRoboImage("screenshots/appearance.png")
    }

    /** The animations, further down the same sheet. */
    @Test
    fun animationsSheet() {
        val settings = LauncherSettings(pageEffect = PageEffect.Cards)
        render(settings) {
            Home(it)
            GlassSheet(value = Unit, onDismiss = {}, bottomInset = 24.dp, scrim = 0.15f, maxHeight = 0.56f) {
                AppearanceContent(settings) {}
            }
        }
        compose.onNodeWithText("Voltar ao visual original").performScrollTo()
        compose.onRoot().captureRoboImage("screenshots/animations.png")
    }

    /** Pages passing as cards, in the middle of a swipe. */
    @Test
    fun cardsBetweenPages() {
        render { Home(it, pageEffect = PageEffect.Cards, pageOffset = 0.42f) }
        compose.onRoot().captureRoboImage("screenshots/cards.png")
    }

    /** Spotify carried over Galeria: the pages shrink, the apps between make room, "Remover" waits above. */
    @Test
    fun draggingAnApp() {
        var drag: DragController? = null
        render {
            val scope = rememberCoroutineScope()
            val controller = remember {
                DragController(scope).apply {
                    layout = { this@HomeScreenshotTest.layout }
                    zonesFor = { listOf(DropZone.Remove, DropZone.Uninstall) }
                }
            }
            drag = controller
            Box(Modifier.fillMaxSize()) {
                Home(it, model = model(controller.session?.preview ?: layout), drag = controller)
                DropZones(controller, 46.dp)
                DragGhost(controller)
            }
        }
        val controller = drag!!
        fun tile(label: String): Rect {
            val name = compose.onNodeWithText(label).fetchSemanticsNode().boundsInRoot
            return compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick), useUnmergedTree = true)
                .fetchSemanticsNodes().map { it.boundsInRoot }
                .filter { it.center.y < name.center.y && name.center.x in it.left..it.right }
                .maxBy { it.center.y }
        }
        val spotify = tile("Spotify")
        val grid = layout.pages[0].blocks.last() as AppGrid
        compose.runOnIdle {
            controller.start(
                DragPayload.App(favorites[2], Slot.Grid(0, grid.id, 2, fixed = true)),
                DragStart(PointerId(1), spotify.center, spotify),
            )
        }
        compose.waitForIdle()
        // a little up, still over its own place: the pages shrink
        compose.runOnIdle { controller.move(spotify.center - Offset(0f, 10f)) }
        compose.waitForIdle()
        // then over the right part of Galeria: it goes after it (over its middle it would go into it)
        val gallery = tile("Galeria").let { it.center + Offset(it.width * 0.42f, 0f) }
        compose.runOnIdle { controller.move(gallery) }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/dragging.png")
        val shown = controller.session!!.preview!!.pages[0].blocks.last() as AppGrid
        assertEquals(listOf(0, 1, 3, 4, 5, 2, 6, 7).map { favorites[it].key }, shown.apps)
    }

    /** The volume keys: the glass bar comes out of the left side, filled as loud as the sound is. */
    /** On Bluetooth headphones: the Bluetooth sign in the bar and the name of the device beside it, in blue. */
    @Test
    fun volumeBarBluetooth() {
        val events = MutableSharedFlow<VolumeEvent>(extraBufferCapacity = 8)
        render {
            Home(it)
            VolumeHud(
                events = events,
                initialLevel = { 0.5f },
                onSet = { v -> v },
                left = true,
                modifier = Modifier.fillMaxSize(),
                levels = object : io.github.akiraaa47sketch.launcher.data.VolumeLevels {
                    override fun level(stream: io.github.akiraaa47sketch.launcher.data.VolumeStream) = 0.5f
                    override fun set(stream: io.github.akiraaa47sketch.launcher.data.VolumeStream, fraction: Float) = fraction
                },
                fill = io.github.akiraaa47sketch.launcher.ui.volume.volumeFill(
                    io.github.akiraaa47sketch.launcher.data.VolumeColor.Blue,
                    io.github.akiraaa47sketch.launcher.ui.theme.ThemeColors(),
                ),
            )
        }
        compose.mainClock.autoAdvance = false
        events.tryEmit(VolumeEvent(0.44f, bluetooth = "Galaxy Buds2 Pro"))
        compose.mainClock.advanceTimeBy(900)
        compose.onNodeWithContentDescription("Som no Galaxy Buds2 Pro").assertExists()
        compose.onRoot().captureRoboImage("screenshots/volume_bluetooth.png")
    }

    @Test
    fun volumeBar() {
        val events = MutableSharedFlow<VolumeEvent>(extraBufferCapacity = 8)
        var set = -1f
        render {
            Home(it)
            VolumeHud(
                events = events,
                initialLevel = { 0.5f },
                onSet = { v -> set = v; v },
                left = true,
                modifier = Modifier.fillMaxSize(),
            )
        }
        compose.onNodeWithContentDescription("Volume").assertDoesNotExist()
        compose.mainClock.autoAdvance = false
        events.tryEmit(VolumeEvent(0.62f))
        compose.mainClock.advanceTimeBy(80)
        compose.onRoot().captureRoboImage("screenshots/volume_coming.png")
        compose.mainClock.advanceTimeBy(700)
        compose.onRoot().captureRoboImage("screenshots/volume.png")
        val bar = compose.onNodeWithContentDescription("Volume")
        bar.assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.62f, 0f..1f)))
        val bounds = bar.fetchSemanticsNode().boundsInRoot
        val density = compose.density.density
        // where the iPhone shows it: by the side buttons, a little above the middle
        assertEquals(11f, bounds.left / density, 1.5f)
        assertEquals(46f, bounds.width / density, 1.5f)
        assertEquals(150f, bounds.height / density, 1.5f)
        assertEquals(0.27f, bounds.top / compose.onRoot().fetchSemanticsNode().size.height, 0.01f)

        // up again at the top: the bar stretches up and comes back
        events.tryEmit(VolumeEvent(1f, pastEnd = 1))
        compose.mainClock.advanceTimeBy(110)
        compose.onRoot().captureRoboImage("screenshots/volume_stretch.png")
        compose.mainClock.advanceTimeBy(900)

        // the finger moves it down
        compose.mainClock.autoAdvance = true
        bar.performTouchInput {
            down(center)
            moveBy(Offset(0f, height * 0.1f))
            moveBy(Offset(0f, height * 0.2f))
            up()
        }
        compose.waitForIdle()
        assertEquals(0.7f, set, 0.03f)

        // and a moment after, it goes away
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(2500)
        compose.onNodeWithContentDescription("Volume").assertDoesNotExist()
    }

    /** Over another app (no wallpaper behind): the dark bar, on the right side, almost silent. */
    @Test
    fun volumeBarOverApps() {
        val events = MutableSharedFlow<VolumeEvent>(extraBufferCapacity = 8)
        compose.setContent {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF2F2F5)),
            ) {
                BasicText(
                    "Um app qualquer",
                    Modifier.align(Alignment.Center),
                    style = TextStyle(color = Color(0xFF222222), fontSize = 22.sp),
                )
                VolumeBar(
                    events = events,
                    initialLevel = { 0.2f },
                    onSet = { it },
                    left = false,
                    glass = false,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 240.dp, end = 11.dp),
                )
            }
        }
        compose.mainClock.autoAdvance = false
        events.tryEmit(VolumeEvent(0.13f))
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("screenshots/volume_apps.png")
        events.tryEmit(VolumeEvent(0f))
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("screenshots/volume_muted.png")
        compose.onNodeWithContentDescription("Volume")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0f, 0f..1f)))
    }

    /** The "•••" under the bar opens the other volumes: ring, notifications, alarm, calls. */
    @Test
    fun volumePanel() {
        val events = MutableSharedFlow<VolumeEvent>(extraBufferCapacity = 8)
        val levels = object : VolumeLevels {
            val values = mutableMapOf(
                VolumeStream.Ring to 0.6f,
                VolumeStream.Notification to 0.45f,
                VolumeStream.Alarm to 0.8f,
                VolumeStream.Call to 0.5f,
            )
            override fun level(stream: VolumeStream) = values[stream] ?: 0f
            override fun set(stream: VolumeStream, fraction: Float): Float {
                values[stream] = fraction
                return fraction
            }
        }
        render {
            Home(it)
            VolumeHud(
                events = events,
                initialLevel = { 0.5f },
                onSet = { v -> v },
                left = true,
                modifier = Modifier.fillMaxSize(),
                levels = levels,
            )
        }
        compose.mainClock.autoAdvance = false
        events.tryEmit(VolumeEvent(0.62f))
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("screenshots/volume_more.png")
        // the bar is where it was, with the "•••" under it
        val bar = compose.onNodeWithContentDescription("Volume").fetchSemanticsNode().boundsInRoot
        val density = compose.density.density
        assertEquals(11f, bar.left / density, 1.5f)
        assertEquals(46f, bar.width / density, 1.5f)
        val more = compose.onNodeWithContentDescription("Outros volumes")
        assertTrue(more.fetchSemanticsNode().boundsInRoot.top > bar.bottom)
        more.performClick()
        // (with the clock stopped, the tap's change of state is passed on by hand)
        compose.runOnUiThread { Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(700)
        compose.onRoot().captureRoboImage("screenshots/volume_panel.png")
        for (stream in listOf(VolumeStream.Ring, VolumeStream.Notification, VolumeStream.Alarm, VolumeStream.Call)) {
            compose.onNodeWithContentDescription(stream.title)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(levels.level(stream), 0f..1f)))
        }
        // the alarm set lower
        compose.onNodeWithContentDescription(VolumeStream.Alarm.title).performSemanticsAction(SemanticsActions.SetProgress) { it(0.3f) }
        assertEquals(0.3f, levels.level(VolumeStream.Alarm), 0.001f)
        // the "×" closes it
        compose.onNodeWithContentDescription("Fechar os outros volumes").performClick()
        compose.runOnUiThread { Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(700)
        compose.onNodeWithContentDescription(VolumeStream.Alarm.title).assertDoesNotExist()
    }

    /** Câmera and Galeria in a folder named "Fotos", and marks of notifications on WhatsApp, Discord and the folder. */
    private val folderLayout: HomeLayout by lazy {
        val camera = favorites[4].key
        val gallery = favorites[5].key
        layout.withAppInto(gallery, Slot.Grid(0, layout.pages[0].blocks.last().id, 5, true), AppDrop.Into(Slot.Grid(0, layout.pages[0].blocks.last().id, 4, true)), "Fotos")!!.layout
            .also { assertTrue(it.folders.values.single().apps == listOf(camera, gallery)) }
    }

    private val notifications = mapOf("com.whatsapp" to 3, "com.discord" to 12, "com.android.gallery" to 1, "com.google.android.apps.messaging" to 120)

    @Composable
    private fun WithMarks(style: BadgeStyle, layout: HomeLayout, content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalFolders provides layout.folders,
            LocalBadges provides Badges(notifications, style),
            content = content,
        )
    }

    @Test
    fun foldersAndDots() {
        render { WithMarks(BadgeStyle.Dot, folderLayout) { Home(it, model = model(folderLayout)) } }
        compose.onRoot().captureRoboImage("screenshots/folder_dots.png")
        compose.onNodeWithText("Fotos").assertExists()
        compose.onNodeWithText("Câmera").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("3 notificações").assertCountEquals(1)
    }

    @Test
    fun countsOnTheIcons() {
        render { WithMarks(BadgeStyle.Count, folderLayout) { Home(it, model = model(folderLayout)) } }
        compose.onRoot().captureRoboImage("screenshots/badge_counts.png")
        compose.onNodeWithText("12").assertExists()
        compose.onNodeWithText("99+").assertExists()
    }

    @Test
    fun anOpenFolder() {
        val key = folderLayout.folders.keys.single()
        var renamed: String? = null
        render { settings ->
            WithMarks(BadgeStyle.Dot, folderLayout) {
                Home(settings, model = model(folderLayout))
                FolderPopup(
                    open = OpenFolder(key),
                    model = model(folderLayout),
                    settings = settings,
                    topInset = 46.dp,
                    bottomInset = 24.dp,
                    onClose = {},
                    onApp = { _, _ -> },
                    onAppMenu = { _, _ -> },
                    onRename = { _, name -> renamed = name },
                )
            }
        }
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("screenshots/folder_open.png")
        compose.onNodeWithText("Câmera").assertExists()
        compose.onNodeWithText("Galeria").assertExists()
        // its name can be changed right there
        compose.onNode(hasSetTextAction()).performTextReplacement("Câmera e fotos")
        compose.onNode(hasSetTextAction()).performImeAction()
        assertEquals("Câmera e fotos", renamed)
    }

    @Test
    fun themedIcons() {
        val settings = LauncherSettings(colorMode = ColorMode.Cyan, themedIcons = true)
        val color = ThemeColors(settings.colorMode.shift(WallpaperTone.analyze(originalWallpaper()))).themedIcon.toArgb()
        FakeIcons.theme = IconTheme(on = true, all = true, color = color)
        try {
            render(settings) { Home(it) }
            compose.onRoot().captureRoboImage("screenshots/themed_icons.png")
        } finally {
            FakeIcons.theme = IconTheme()
        }
    }

    /** The island and volume parts of the settings, and how to turn them on over the other apps. */
    @Test
    fun volumeSettings() {
        val settings = LauncherSettings()
        var guide by mutableStateOf(false)
        var islandPage = false
        render(settings) {
            Home(it)
            GlassSheet(value = Unit, onDismiss = {}, bottomInset = 24.dp) {
                if (guide) {
                    VolumeContent(isOn = false, onAccessibility = {}, onAppInfo = {})
                } else {
                    SettingsContent(
                        settings = settings, update = {}, useLocation = false, city = "Itapetininga",
                        musicAccess = true, onLocation = {}, onCity = {}, onMusic = {}, onCalendar = {},
                        hasCalendar = true, onDefaultHome = {}, onUpdate = {},
                        onVolumeEverywhere = { guide = true },
                        onIsland = { islandPage = true },
                    )
                }
            }
        }
        // the island: a row that opens its own page
        compose.onNodeWithText("Ilha estilo iPhone").performScrollTo()
        compose.onNodeWithText("Falta ligar o acesso: toque para ver").assertExists()
        compose.onNodeWithText("Ilha estilo iPhone").performClick()
        assertTrue(islandPage)
        compose.onNodeWithText("Volume estilo iPhone").assertExists()
        compose.onNodeWithText("Esquerda").assertExists()
        compose.onNodeWithText("Em todos os apps").performScrollTo()
        compose.onRoot().captureRoboImage("screenshots/volume_settings.png")
        compose.onNodeWithText("Em todos os apps").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/volume_guide.png")
        compose.onNodeWithText("1. Ligar \"Glass Launcher: volume e ilha\"").assertExists()
        compose.onNodeWithText("2. Se aparecer \"configuração restrita\"").assertExists()
    }

    /** The island's own page of settings, from the top to the bottom. */
    @Test
    fun islandSettings() {
        val settings = LauncherSettings()
        render(settings) {
            Home(it)
            GlassSheet(value = Unit, onDismiss = {}, bottomInset = 24.dp) {
                IslandSettingsContent(
                    settings = settings, update = {}, serviceOn = false, notificationAccess = true,
                    onService = {}, onAccess = {},
                )
            }
        }
        compose.onNodeWithText("Ligada, mas falta o acesso abaixo").assertExists()
        compose.onNodeWithText(IslandTap.Expand.title).assertExists()
        compose.onRoot().captureRoboImage("screenshots/island_settings.png")
        compose.onNodeWithText("Fones de ouvido").performScrollTo()
        compose.onRoot().captureRoboImage("screenshots/island_settings_2.png")
        compose.onNodeWithText("Voltar ao padrão").performScrollTo()
        compose.onRoot().captureRoboImage("screenshots/island_settings_3.png")
    }

    /** The control center pulled down over the home screen, with notifications. */
    @Test
    fun controlCenter() = controlCenter(LauncherSettings(), "screenshots/control_center.png")

    /** The control center made as solid as it goes. */
    @Test
    fun controlCenterSolid() = controlCenter(LauncherSettings(panelOpacity = 1f), "screenshots/control_center_solid.png")

    /** The control center made as clear as it goes (as it was at first). */
    @Test
    fun controlCenterClear() = controlCenter(LauncherSettings(panelOpacity = 0f), "screenshots/control_center_clear.png")

    /** The full control center, pulled down once more over the notifications. */
    @Test
    fun fullControlCenter() {
        controlCenter(LauncherSettings(), "screenshots/control_center_full.png", full = { 1f })
        compose.onNodeWithContentDescription("Central de controle completa").assertExists()
        compose.onNodeWithContentDescription("Não perturbe: desligado").assertExists()
        compose.onNodeWithContentDescription("Wi‑Fi: ligado").assertExists()
    }

    /** Coming in: the modules on their way, one after the other. */
    @Test
    fun fullControlCenterHalfway() =
        controlCenter(LauncherSettings(), "screenshots/control_center_full_halfway.png", full = { 0.55f })

    /**
     * Pulling down again at the top of the notifications brings the full control
     * center; swiping up on it goes back to the notifications.
     */
    @Test
    fun pullingAgainOpensTheFullControlCenter() {
        var full by mutableFloatStateOf(0f)
        var ended = 0
        val actions = object : io.github.akiraaa47sketch.launcher.ui.panel.ControlCenterActions {
            override fun fullDragBy(dy: Float) {
                full = (full + dy / 700f).coerceIn(0f, 1.1f)
            }

            override fun fullDragEnd(velocity: Float) {
                ended++
                full = if (velocity > 700f || (velocity > -700f && full > 0.4f)) 1f else 0f
            }

            override fun closeFull() {
                full = 0f
            }
        }
        controlCenter(LauncherSettings(), null, full = { full }, actions = actions)
        compose.onNodeWithContentDescription("Central de controle completa").assertDoesNotExist()
        compose.onRoot().performTouchInput {
            swipeDown(startY = height * 0.3f, endY = height * 0.85f, durationMillis = 500)
        }
        compose.waitForIdle()
        assertEquals(1f, full)
        assertTrue(ended > 0)
        compose.onNodeWithContentDescription("Central de controle completa").assertExists()
        compose.onRoot().performTouchInput {
            swipeUp(startY = height * 0.9f, endY = height * 0.15f, durationMillis = 400)
        }
        compose.waitForIdle()
        assertEquals(0f, full)
        compose.onNodeWithContentDescription("Central de controle completa").assertDoesNotExist()
    }

    /** The minutes of the timer module: one by one up to half an hour, then five by five. */
    @Test
    fun timerSteps() {
        val minutes = io.github.akiraaa47sketch.launcher.ui.panel.timerMinutes(1)
        assertEquals(1, minutes)
        assertEquals(30, io.github.akiraaa47sketch.launcher.ui.panel.timerMinutes(30))
        assertEquals(35, io.github.akiraaa47sketch.launcher.ui.panel.timerMinutes(31))
        assertEquals(120, io.github.akiraaa47sketch.launcher.ui.panel.timerMinutes(80))
        for (m in listOf(1, 7, 30, 35, 60, 120)) {
            assertEquals(m, io.github.akiraaa47sketch.launcher.ui.panel.timerMinutes(io.github.akiraaa47sketch.launcher.ui.panel.timerSteps(m)))
        }
    }

    /** The home screen made clear: only the edges of the glass over the wallpaper. */
    @Test
    fun homeClear() {
        render(LauncherSettings(homeGlass = 0f)) { GlassBody(it.homeGlass) { Home(it) } }
        compose.onRoot().captureRoboImage("screenshots/home_clear.png")
    }

    /** The home screen made almost solid. */
    @Test
    fun homeSolid() {
        render(LauncherSettings(homeGlass = 1f)) { GlassBody(it.homeGlass) { Home(it) } }
        compose.onRoot().captureRoboImage("screenshots/home_solid.png")
    }

    private fun controlCenter(
        settings: LauncherSettings,
        file: String?,
        full: () -> Float = { 0f },
        actions: io.github.akiraaa47sketch.launcher.ui.panel.ControlCenterActions =
            object : io.github.akiraaa47sketch.launcher.ui.panel.ControlCenterActions {},
    ) {
        val notices = listOf(
            io.github.akiraaa47sketch.launcher.island.Notice(
                key = "1", packageName = "com.whatsapp", app = "WhatsApp", title = "Ana",
                text = "Chego em 10 minutos!", postedAt = now - 4 * 60_000L,
            ),
            io.github.akiraaa47sketch.launcher.island.Notice(
                key = "2", packageName = "com.google.android.gm", app = "Gmail", title = "Fatura de dezembro",
                text = "Sua fatura já está disponível.", postedAt = now - 2 * 3600_000L,
            ),
        )
        val quick = io.github.akiraaa47sketch.launcher.data.QuickState(
            wifi = true, bluetooth = true, hasTorch = true, brightness = 0.6f, canWriteSettings = true,
        )
        render(settings) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                renderEffect = androidx.compose.ui.graphics.BlurEffect(50f, 50f, androidx.compose.ui.graphics.TileMode.Decal)
            }) { Home(it) }
            io.github.akiraaa47sketch.launcher.ui.panel.ControlCenterBackdrop(it.panelOpacity, progress = { 1f }, full = full)
            io.github.akiraaa47sketch.launcher.ui.panel.ControlCenter(
                data = io.github.akiraaa47sketch.launcher.ui.panel.ControlCenterData(
                    now = now, is24h = true, battery = BatteryInfo(78, false), quick = quick,
                    media = media, notices = notices, hasAccess = true,
                ),
                actions = actions,
                progress = { 1f },
                topInset = 46.dp,
                bottomInset = 24.dp,
                opacity = it.panelOpacity,
                full = full,
            )
        }
        // under the full control center the notifications are out of reach
        if (full() < 0.5f) compose.onNodeWithText("Ana").assertExists()
        else compose.onNodeWithText("Ana").assertDoesNotExist()
        if (file != null) compose.onRoot().captureRoboImage(file)
    }

    /** The digital clock widget: only the time, large. */
    @Test
    fun digitalClock() {
        render {
            Box(Modifier.fillMaxSize().padding(top = 120.dp, start = 16.dp, end = 16.dp)) {
                DigitalClockWidget(now, true, {}, Modifier.fillMaxWidth().height(150.dp))
            }
        }
        compose.onRoot().captureRoboImage("screenshots/digital_clock.png")
    }

    /** Digital clocks with a personality: each font, stretched, coloured, with seconds and the date. */
    @Test
    fun digitalClockStyles() {
        val styles = listOf(
            ClockStyle(font = ClockFont.Tall, weight = 0.75f, stretch = 1f, color = ClockColor.Sunset, card = false),
            ClockStyle(font = ClockFont.Serif, weight = 0.3f, date = true, color = ClockColor.Gold),
            ClockStyle(font = ClockFont.Future, seconds = true, color = ClockColor.Ocean, size = 1f),
            ClockStyle(font = ClockFont.Rounded, weight = 1f, color = ClockColor.Mint, date = true, card = false),
            ClockStyle(font = ClockFont.Stencil, weight = 0.6f, stretch = 0.5f, color = ClockColor.Rose),
            ClockStyle(font = ClockFont.Mono, weight = 0.2f, color = ClockColor.White),
        )
        render {
            androidx.compose.foundation.layout.Column(
                Modifier.fillMaxSize().padding(top = 48.dp, start = 16.dp, end = 16.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            ) {
                styles.forEach { style ->
                    DigitalClockWidget(now, true, {}, Modifier.fillMaxWidth().height(if (style.stretch > 0.7f) 190.dp else 120.dp), style)
                }
            }
        }
        compose.onRoot().captureRoboImage("screenshots/digital_clock_styles.png")
    }

    /** The sheet where a digital clock gets its look, and a font picked in it. */
    @Test
    fun clockSheet() {
        var style by mutableStateOf(ClockStyle(stretch = 0.6f, color = ClockColor.Ocean))
        render {
            Home(it)
            GlassSheet(value = Unit, onDismiss = {}, bottomInset = 24.dp) {
                io.github.akiraaa47sketch.launcher.ui.ClockStyleContent(style, now, true) { next -> style = next }
            }
        }
        compose.onRoot().captureRoboImage("screenshots/clock_sheet.png")
        compose.onNodeWithContentDescription("Fonte Alta").performClick()
        compose.waitForIdle()
        assertEquals(ClockFont.Tall, style.font)
        compose.onNodeWithContentDescription("Cor Pôr do sol").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(ClockColor.Sunset, style.color)
        compose.onNodeWithText("Cartão de vidro").performScrollTo().performClick()
        compose.waitForIdle()
        assertFalse(style.card)
        compose.onRoot().captureRoboImage("screenshots/clock_sheet_2.png")
    }

    /** The glass turned off: solid, plain cards and tiles. */
    @Test
    fun glassOff() {
        val settings = LauncherSettings().let { it.copy(glass = it.glass.copy(enabled = false)) }
        render(settings) { Home(it) }
        compose.onRoot().captureRoboImage("screenshots/glass_off.png")
    }

    /** The settings sheet: frosted, over the blurred home screen. */
    @Test
    fun frostedSettings() {
        val settings = LauncherSettings()
        render(settings) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                renderEffect = androidx.compose.ui.graphics.BlurEffect(50f, 50f, androidx.compose.ui.graphics.TileMode.Decal)
            }) { Home(it) }
            GlassSheet(value = Unit, onDismiss = {}, bottomInset = 24.dp) {
                IslandSettingsContent(
                    settings = settings, update = {}, serviceOn = true, notificationAccess = true,
                    onService = {}, onAccess = {},
                )
            }
        }
        compose.onRoot().captureRoboImage("screenshots/frosted_settings.png")
        compose.onNodeWithText("Posição (altura na tela)").performScrollTo()
        compose.onRoot().captureRoboImage("screenshots/island_position.png")
    }

    private val lrc = """
        [00:14.00]Debaixo do céu de vidro
        [00:21.50]a cidade acende devagar
        [00:29.00]
        [00:35.00]cada luz é um aviso
        [00:41.00]que a noite vai chegar
        [00:47.00]e eu sigo o seu sinal
        [00:53.00]até o fim do refrão
        [00:59.00]
        [01:05.00]sem medo do final
    """.trimIndent()

    private val found = LyricsState.Found(LyricsQuery("My Own Summer", "Deftones", 214_000), Lyrics(LyricsText.parse(lrc), synced = true))

    private fun playfulPage(
        timer: TimerWidgetState = TimerWidgetState(minutes = 25),
        water: WaterState = WaterState(WaterState.dayOf(now), 5, 8),
    ): HomeLayout {
        var id = 3000L
        val page = HomePage(
            listOf(
                WidgetRow(id++, 0f, 250f, listOf(WidgetItem.BuiltIn(id++, WidgetKind.Lyrics))),
                WidgetRow(
                    id++, 18f, 170f,
                    listOf(
                        WidgetItem.BuiltIn(id++, WidgetKind.Timer, style = timer.toJson()),
                        WidgetItem.BuiltIn(id++, WidgetKind.Water, style = water.toJson()),
                    ),
                ),
                WidgetRow(
                    id++, 18f, 160f,
                    listOf(WidgetItem.BuiltIn(id++, WidgetKind.Weather), WidgetItem.BuiltIn(id++, WidgetKind.Battery)),
                ),
            ),
        )
        return layout.copy(pages = layout.pages + page)
    }

    /** The lyrics following the song (the line sung lit halfway), the timer, the water. */
    @Test
    fun lyricsAndPlayfulWidgets() {
        val withPage = playfulPage()
        val seeks = mutableListOf<Long>()
        val kept = mutableMapOf<Long, String>()
        var started = 0
        val actions = object : HomeActions {
            override fun mediaSeek(ms: Long) {
                seeks += ms
            }
            override fun widgetState(item: Long, state: String) {
                kept[item] = state
            }
            override fun startTimer(minutes: Int) {
                started = minutes
            }
        }
        val playing = data.copy(media = media.copy(position = 41_700), lyrics = found)
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage), data = playing, actions = actions) }
        compose.onRoot().captureRoboImage("screenshots/playful_widgets.png")
        compose.onNodeWithContentDescription("Timer: 25 minutos").assertExists()
        compose.onNodeWithContentDescription("Água: 5 de 8 copos").assertExists()

        // a tap on a line goes there in the song
        compose.onNodeWithContentDescription("cada luz é um aviso").performClick()
        compose.waitForIdle()
        assertEquals(listOf(35_000L), seeks)

        // a glass more, a glass less
        compose.onNodeWithContentDescription("Água: 5 de 8 copos").performClick()
        compose.waitForIdle()
        assertEquals(6, WaterState.fromJson(kept.getValue(3004L)).countOn(now))
        compose.onNodeWithContentDescription("Um copo a menos").performClick()
        compose.waitForIdle()
        assertEquals(4, WaterState.fromJson(kept.getValue(3004L)).countOn(now))

        // the middle of the timer starts it
        compose.onNodeWithContentDescription("Timer: 25 minutos").performClick()
        compose.waitForIdle()
        assertEquals(25, started)
        val timer = TimerWidgetState.fromJson(kept.getValue(3003L))
        assertTrue(timer.running(System.currentTimeMillis()))
        assertEquals(25 * 60_000L, timer.total)
    }

    /** A timer running, the goal of water reached, a stormy night, a phone charging. */
    @Test
    fun playfulWidgetsRunning() {
        val withPage = playfulPage(
            timer = TimerWidgetState(minutes = 5, endsAt = System.currentTimeMillis() + 192_400, total = 300_000),
            water = WaterState(WaterState.dayOf(now), 8, 8),
        )
        val stormy = data.copy(
            lyrics = LyricsState.Loading(LyricsQuery("My Own Summer", "Deftones", 0)),
            weather = data.weather?.copy(code = 95),
            battery = BatteryInfo(64, true),
        )
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage), data = stormy) }
        compose.onRoot().captureRoboImage("screenshots/playful_widgets_running.png")
        compose.onNodeWithText("meta batida!").assertExists()
    }

    /** Before the lyrics are looked up, the widget says what would be sent, and a tap turns it on. */
    @Test
    fun lyricsAskFirst() {
        val withPage = playfulPage()
        var enabled = false
        val actions = object : HomeActions {
            override fun enableLyrics() {
                enabled = true
            }
        }
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage), data = data.copy(lyrics = LyricsState.Off), actions = actions) }
        compose.onRoot().captureRoboImage("screenshots/lyrics_off.png")
        compose.onNodeWithText("Ver a letra do que toca").performClick()
        compose.waitForIdle()
        assertTrue(enabled)
    }

    // ------------------------------------------------------------------ styles and albums

    /** A square cover in two colours with a ring, for the albums of the shelf. */
    private fun cover(top: Long, bottom: Long, ring: Long = 0xCCFFFFFF): androidx.compose.ui.graphics.ImageBitmap {
        val size = 160
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, 0f, size.toFloat(), top.toInt(), bottom.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 10f
        paint.color = ring.toInt()
        canvas.drawCircle(size * 0.62f, size * 0.42f, size * 0.22f, paint)
        return bitmap.asImageBitmap()
    }

    private val shelf: List<AlbumEntry>
        get() = listOf(
            AlbumEntry(SavedAlbum("heard:com.spotify.music|around the fur|deftones", "Around the Fur", "Deftones", pinned = true, at = 5), FakeIcons.albumArt(160)),
            AlbumEntry(SavedAlbum("spotify:album:a1", "Pôr do Sol", "Banda Imaginária", uri = "spotify:album:a1", pinned = true, at = 4), otherArt()),
            AlbumEntry(SavedAlbum("spotify:playlist:p1", "Para correr", "Spotify", SpotifyType.Playlist, "spotify:playlist:p1", pinned = true, at = 3), cover(0xFF1DB954, 0xFF0B3D20)),
            AlbumEntry(SavedAlbum("spotify:album:a2", "Maré Alta", "Quarteto do Cais", uri = "spotify:album:a2", pinned = true, at = 2), cover(0xFF2B6CB0, 0xFF0A1F3D, 0xCCFFD27A)),
            AlbumEntry(SavedAlbum("heard:com.spotify.music|neon|cidade", "Neon", "Cidade", at = 1), cover(0xFFE04AA8, 0xFF2A0B3D)),
        )

    private val albumPlaying: MediaState
        get() = media.copy(
            album = "Around the Fur",
            albumArtist = "Deftones",
            shuffle = true,
            repeat = android.support.v4.media.session.PlaybackStateCompat.REPEAT_MODE_ALL,
            queue = listOf(
                QueueEntry(1, "My Own Summer (Shove It)", "Deftones"),
                QueueEntry(2, "Lhabia", "Deftones"),
                QueueEntry(3, "Mascara", "Deftones"),
                QueueEntry(4, "Around the Fur", "Deftones"),
                QueueEntry(5, "Rickets", "Deftones"),
                QueueEntry(6, "Be Quiet and Drive (Far Away)", "Deftones"),
            ),
            queueId = 1,
        )

    private fun albumsPage(look: WidgetLook = WidgetLook()): HomeLayout {
        val page = HomePage(listOf(WidgetRow(5001L, 0f, 400f, listOf(WidgetItem.BuiltIn(5002L, WidgetKind.Albums, look = look.toJson())))))
        return layout.copy(pages = layout.pages + page)
    }

    /** The albums widget: what plays, every control, the shelf of albums and what comes next. */
    @Test
    fun albumsWidget() {
        val withPage = albumsPage()
        val played = mutableListOf<String>()
        val jumps = mutableListOf<Long>()
        var repeats = 0
        val actions = object : HomeActions {
            override fun playAlbum(key: String) {
                played += key
            }
            override fun mediaJump(deltaMs: Long) {
                jumps += deltaMs
            }
            override fun mediaRepeat() {
                repeats++
            }
        }
        val playing = data.copy(media = albumPlaying, albums = shelf)
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage), data = playing, actions = actions) }
        compose.onRoot().captureRoboImage("screenshots/albums_widget.png")

        compose.onNodeWithContentDescription("Tocar Pôr do Sol").performClick()
        compose.waitForIdle()
        assertEquals(listOf("spotify:album:a1"), played)
        compose.onNodeWithContentDescription("Voltar 15 segundos").performClick()
        compose.onNodeWithContentDescription("Avançar 15 segundos").performClick()
        compose.waitForIdle()
        assertEquals(listOf(-15_000L, 15_000L), jumps)
        compose.onNodeWithContentDescription("Repetir", substring = true).performClick()
        compose.waitForIdle()
        assertEquals(1, repeats)

        // what comes next, the song playing lit
        compose.onNodeWithText("A seguir").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/albums_widget_queue.png")
    }

    /** No album yet, in another colour and font, without its glass. */
    @Test
    fun albumsWidgetEmptyStyled() {
        val look = WidgetLook(tint = WidgetTint.Cyan, font = ClockFont.Rounded, card = false)
        val withPage = albumsPage(look)
        val idle = data.copy(media = MediaState(hasAccess = true))
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage), data = idle) }
        compose.onNodeWithText("Adicione álbuns do Spotify").assertExists()
        compose.onRoot().captureRoboImage("screenshots/albums_widget_empty.png")
    }

    /** Every widget can have its own look: colour, font, glass and the parts it shows. */
    @Test
    fun styledWidgets() {
        fun part(kind: WidgetKind, key: String) = WidgetParts.of(kind).first { it.key == key }
        val clock = WidgetLook(tint = WidgetTint.Orange, font = ClockFont.Serif, digits = ClockColor.Sunset)
            .withPart(part(WidgetKind.Clock, "event"), false)
        val weather = WidgetLook(tint = WidgetTint.Cyan, font = ClockFont.Rounded, digits = ClockColor.Ocean)
        val analog = WidgetLook(tint = WidgetTint.Green)
            .withPart(part(WidgetKind.AnalogClock, "seconds"), true)
            .withPart(part(WidgetKind.AnalogClock, "numbers"), true)
        val battery = WidgetLook(card = false, font = ClockFont.Future, digits = ClockColor.White)
            .withPart(part(WidgetKind.Battery, "label"), false)
        val forecast = WidgetLook(tint = WidgetTint.Pink, font = ClockFont.Mono)
        val search = WidgetLook(tint = WidgetTint.Neutral, glass = 0.1f).withPart(part(WidgetKind.Search, "lens"), false)
        var id = 6000L
        fun item(kind: WidgetKind, look: WidgetLook) = WidgetItem.BuiltIn(id++, kind, look = look.toJson())
        val page = HomePage(
            listOf(
                WidgetRow(id++, 0f, 160f, listOf(item(WidgetKind.Clock, clock), item(WidgetKind.Weather, weather))),
                WidgetRow(id++, 18f, 160f, listOf(item(WidgetKind.AnalogClock, analog), item(WidgetKind.Battery, battery))),
                WidgetRow(id++, 18f, 132f, listOf(item(WidgetKind.Forecast, forecast))),
                WidgetRow(id++, 18f, 64f, listOf(item(WidgetKind.Search, search))),
            ),
        )
        val withPage = layout.copy(pages = layout.pages + page)
        render { Home(it, page = withPage.pages.size - 1, model = model(withPage)) }
        compose.onRoot().captureRoboImage("screenshots/styled_widgets.png")
    }

    /** The sheet where a widget gets its look, with the widget changing above. */
    @Test
    fun widgetLookSheet() {
        val item = WidgetItem.BuiltIn(7000L, WidgetKind.Weather)
        var look by mutableStateOf(WidgetLook())
        render {
            Home(it)
            GlassSheet(value = Unit, onDismiss = {}, bottomInset = 24.dp) {
                WidgetLookContent(
                    kind = item.kind,
                    look = look,
                    homeGlass = LauncherSettings().homeGlass,
                    preview = { modifier -> WidgetPreview(item, look, data, modifier) },
                ) { next -> look = next }
            }
        }
        compose.onNodeWithContentDescription("Cor ${WidgetTint.Orange.title}").performClick()
        compose.waitForIdle()
        assertEquals(WidgetTint.Orange, look.tint)
        compose.onNodeWithContentDescription("Fonte Redonda").performClick()
        compose.waitForIdle()
        assertEquals(ClockFont.Rounded, look.font)
        compose.onRoot().captureRoboImage("screenshots/widget_look_sheet.png")
        compose.onNodeWithText("Cidade").performScrollTo().performClick()
        compose.waitForIdle()
        assertFalse(look.shows(WidgetKind.Weather, "city"))
        compose.onRoot().captureRoboImage("screenshots/widget_look_sheet_2.png")
    }

    /** The albums of the widget: adding one, the one playing, the shelf. */
    @Test
    fun albumsSheet() {
        var added = ""
        render {
            Home(it)
            GlassSheet(value = Unit, onDismiss = {}, bottomInset = 24.dp) {
                AlbumsContent(
                    albums = shelf,
                    media = data.media.copy(title = "Luz da Rua", artist = "Cidade", album = "Neon", albumArtist = "Cidade"),
                    adding = false,
                    actions = object : AlbumsSheetActions {
                        override fun add(text: String) {
                            added = text
                        }
                    },
                )
            }
        }
        compose.onRoot().captureRoboImage("screenshots/albums_sheet.png")
        compose.onNodeWithText("Ou cole o link aqui").assertExists()
    }
}
