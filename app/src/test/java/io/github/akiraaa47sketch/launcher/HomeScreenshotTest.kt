package io.github.akiraaa47sketch.launcher

import android.content.ComponentName
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.CalendarState
import io.github.akiraaa47sketch.launcher.data.LocalIconSource
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.data.Weather
import io.github.akiraaa47sketch.launcher.ui.drawer.AppDrawer
import io.github.akiraaa47sketch.launcher.ui.glass.WallpaperBackdrop
import io.github.akiraaa47sketch.launcher.ui.home.BatteryInfo
import io.github.akiraaa47sketch.launcher.ui.home.HomeActions
import io.github.akiraaa47sketch.launcher.ui.home.HomeApps
import io.github.akiraaa47sketch.launcher.ui.home.HomeScreen
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.close
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.info
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.swap
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.trash
import io.github.akiraaa47sketch.launcher.ui.sheets.AppSheetHeader
import io.github.akiraaa47sketch.launcher.ui.sheets.GlassSheet
import io.github.akiraaa47sketch.launcher.ui.sheets.SheetRow
import io.github.akiraaa47sketch.launcher.util.Blur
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

    private val home = HomeApps(
        favorites = listOf(
            app("com.android.vending", "Play Store"),
            app("com.google.android.youtube", "YouTube"),
            app("com.spotify.music", "Spotify"),
            app("com.discord", "Discord"),
            app("com.android.camera", "Câmera"),
            app("com.android.gallery", "Galeria"),
            app("com.android.settings", "Configurações"),
            app("com.whatsapp", "WhatsApp"),
        ),
        dock = listOf(
            app("com.android.dialer", "Telefone"),
            app("com.google.android.apps.messaging", "Mensagens"),
            app("com.android.chrome", "Chrome"),
        ),
        pages = listOf(
            listOf("Agenda", "Calculadora", "Contatos", "Drive", "Gmail", "Instagram", "Maps", "Netflix",
                "Notas", "Relógio", "Telegram", "Uber").map { app("com.example.${it.lowercase()}", it) },
            listOf("Arquivos", "Fotos", "Gravador", "Meet", "TikTok").map { app("com.example.${it.lowercase()}", it) },
        ),
    )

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

    private fun wallpaper(): Pair<ImageBitmap, ImageBitmap> {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val bitmap = BitmapFactory.decodeResource(compose.activity.resources, R.drawable.wallpaper_default, options)
        return bitmap.asImageBitmap() to Blur.blurred(bitmap).asImageBitmap()
    }

    private fun render(content: @Composable () -> Unit) {
        val (sharp, blurred) = wallpaper()
        compose.setContent {
            CompositionLocalProvider(LocalIconSource provides FakeIcons) {
                WallpaperBackdrop(sharp, blurred) { content() }
            }
        }
    }

    @Composable
    private fun Home(page: Int = 0) {
        HomeScreen(
            apps = home,
            now = now,
            is24h = true,
            calendar = CalendarState.NoEvents,
            weather = Weather(24, 1, false, 31, 18, "Itapetininga", now),
            battery = BatteryInfo(78, false),
            media = media,
            mediaSourceLabel = "Spotify",
            pagerState = rememberPagerState(initialPage = page) { 3 },
            topInset = 46.dp,
            bottomInset = 24.dp,
            actions = object : HomeActions {},
            liveProgress = false,
        )
    }

    @Test
    fun home() {
        render { Home() }
        compose.onRoot().captureRoboImage("screenshots/home.png")
    }

    @Test
    fun homeSecondPage() {
        render { Home(page = 1) }
        compose.onRoot().captureRoboImage("screenshots/home_page2.png")
    }

    @Test
    fun drawer() {
        val all = (home.favorites.filterNotNull() + home.dock.filterNotNull() + home.pages.flatten())
            .sortedBy { it.label.lowercase() }
        render {
            Home()
            AppDrawer(
                apps = all, labels = emptyMap(), topInset = 46.dp, bottomInset = 24.dp, pickTitle = null,
                onApp = { _, _ -> }, onAppLongPress = {}, onClose = {},
            )
        }
        compose.onRoot().captureRoboImage("screenshots/drawer.png")
    }

    @Test
    fun appMenu() {
        val spotify = home.favorites[2]!!
        render {
            Home()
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
}
