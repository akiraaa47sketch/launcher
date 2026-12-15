package io.github.akiraaa47sketch.launcher

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performScrollTo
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
import io.github.akiraaa47sketch.launcher.data.AgendaEvent
import io.github.akiraaa47sketch.launcher.data.AppInfo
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

    @Test
    fun drawer() {
        render {
            Home(it)
            AppDrawer(
                apps = allApps.sortedBy { app -> app.label.lowercase() }, labels = emptyMap(),
                topInset = 46.dp, bottomInset = 24.dp, pickTitle = null,
                onApp = { _, _ -> }, onAppLongPress = {}, onClose = {},
            )
        }
        compose.onRoot().captureRoboImage("screenshots/drawer.png")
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
        // then over Galeria, where it is now
        val gallery = tile("Galeria").center
        compose.runOnIdle { controller.move(gallery) }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/dragging.png")
        val shown = controller.session!!.preview!!.pages[0].blocks.last() as AppGrid
        assertEquals(listOf(0, 1, 3, 4, 5, 2, 6, 7).map { favorites[it].key }, shown.apps)
    }
}
