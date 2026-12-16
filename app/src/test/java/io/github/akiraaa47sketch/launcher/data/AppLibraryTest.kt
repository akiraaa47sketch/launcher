package io.github.akiraaa47sketch.launcher.data

import android.content.ComponentName
import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The folders of the app library: categories, suggestions and the apps added lately. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppLibraryTest {

    private val day = 24 * 3600 * 1000L
    private val now = 1_765_000_000_000L

    private fun app(pkg: String, label: String, installed: Long = 0L) =
        AppInfo("$pkg/.Main", ComponentName(pkg, "$pkg.Main"), null, label, true, AppCategories.of(pkg, label), installed)

    @Test
    fun wellKnownAppsGoToTheirFolders() {
        assertEquals(AppCategory.Social, AppCategories.of("com.whatsapp", "WhatsApp"))
        assertEquals(AppCategory.Social, AppCategories.of("com.instagram.android", "Instagram"))
        assertEquals(AppCategory.Entertainment, AppCategories.of("com.netflix.mediaclient", "Netflix"))
        assertEquals(AppCategory.Productivity, AppCategories.of("com.nu.production", "Nubank"))
        assertEquals(AppCategory.Shopping, AppCategories.of("br.com.brainweb.ifood", "iFood"))
        assertEquals(AppCategory.Travel, AppCategories.of("com.ubercab", "Uber"))
        assertEquals(AppCategory.Games, AppCategories.of("com.supercell.brawlstars", "Brawl Stars"))
        assertEquals(AppCategory.Utilities, AppCategories.of("com.android.settings", "Configurações"))
        assertEquals(AppCategory.Creativity, AppCategories.of("com.adobe.lrmobile", "Lightroom"))
        // the table wins over the family: Acrobat is not a creative app
        assertEquals(AppCategory.Productivity, AppCategories.of("com.adobe.reader", "Acrobat"))
    }

    @Test
    fun otherAppsByWhatTheyDeclareOrByTheirWords() {
        assertEquals(AppCategory.Games, AppCategories.of("com.studio.x", "X", declared = ApplicationInfo.CATEGORY_GAME))
        assertEquals(AppCategory.Reading, AppCategories.of("com.studio.x", "X", declared = ApplicationInfo.CATEGORY_NEWS))
        assertEquals(AppCategory.Games, AppCategories.of("com.studio.x", "X", isGame = true))
        assertEquals(AppCategory.Productivity, AppCategories.of("br.com.meubanco", "Meu Banco"))
        assertEquals(AppCategory.Productivity, AppCategories.of("com.example.carteira", "Carteira Pay"))
        assertEquals(AppCategory.Health, AppCategories.of("com.example.treino", "Treino em Casa"))
        assertEquals(AppCategory.Health, AppCategories.of("com.nike.ntc", "Nike Training Club"))
        assertEquals(AppCategory.Education, AppCategories.of("com.example.ingles", "Inglês Fácil"))
        assertEquals(AppCategory.Creativity, AppCategories.of("com.example.x", "Editor de Vídeo"))
        assertEquals(AppCategory.Entertainment, AppCategories.of("com.example.radio", "Rádio FM"))
        assertEquals(AppCategory.Shopping, AppCategories.of("com.example.delivery", "Pizza Delivery"))
        assertEquals(AppCategory.Travel, AppCategories.of("com.example.x", "Passagens Aéreas"))
        assertEquals(AppCategory.Reading, AppCategories.of("com.example.noticias", "Notícias"))
        assertEquals(AppCategory.Utilities, AppCategories.of("com.example.lanterna", "Lanterna"))
        assertEquals(AppCategory.Social, AppCategories.of("com.example.x", "Contatos"))
        // nothing to go by: a system app is a utility, the others are "Outros"
        assertEquals(AppCategory.Utilities, AppCategories.of("com.vendor.thing", "Thing", isSystem = true))
        assertEquals(AppCategory.Other, AppCategories.of("com.vendor.thing", "Thing"))
    }

    @Test
    fun theLibraryHasSuggestionsRecentAppsAndCategories() {
        val apps = listOf(
            app("com.whatsapp", "WhatsApp", now - 300 * day),
            app("com.instagram.android", "Instagram", now - 200 * day),
            app("com.netflix.mediaclient", "Netflix", now - 2 * day),
            app("com.spotify.music", "Spotify", now - 100 * day),
            app("com.nu.production", "Nubank", now - day),
            app("com.vendor.thing", "Thing"),
        ).sortedBy { it.label }
        var usage = emptyMap<String, Usage>()
        repeat(3) { usage = usage + ("com.spotify.music/.Main" to (usage["com.spotify.music/.Main"] ?: Usage.None).opened(now)) }
        usage = usage + ("com.nu.production/.Main" to Usage.None.opened(now - 20 * day))

        val folders = AppLibrary.build(apps, usage, home = listOf("com.whatsapp/.Main", "gone/.Main"), now = now)

        assertEquals(
            listOf(AppLibrary.SUGGESTIONS, AppLibrary.RECENT, "Entertainment", "Productivity", "Social", "Other"),
            folders.map { it.id },
        )
        // the most used first, then the home screen's apps
        assertEquals(listOf("Spotify", "Nubank", "WhatsApp"), folders[0].apps.map { it.label })
        // the latest installed first; apps without a date are left out
        assertEquals(listOf("Nubank", "Netflix", "Spotify", "Instagram", "WhatsApp"), folders[1].apps.map { it.label })
        // in a folder, the most used first
        assertEquals(listOf("Spotify", "Netflix"), folders[2].apps.map { it.label })
        assertEquals("Entretenimento", folders[2].title)
        assertEquals(listOf("Instagram", "WhatsApp"), folders[4].apps.map { it.label })
    }

    @Test
    fun usageFadesWithTimeAndIsKept() {
        val once = Usage.None.opened(now)
        assertEquals(1f, once.at(now), 1e-4f)
        assertEquals(0.5f, once.at(now + Usage.HALF_LIFE.toLong()), 1e-4f)
        val twice = once.opened(now + Usage.HALF_LIFE.toLong())
        assertEquals(1.5f, twice.at(now + Usage.HALF_LIFE.toLong()), 1e-4f)

        val saved = AppUsage.write(mapOf("a/.Main" to twice, "b/.Main" to once))
        val read = AppUsage.read(saved)
        assertEquals(twice.last, read.getValue("a/.Main").last)
        assertEquals(twice.score, read.getValue("a/.Main").score, 1e-4f)
        assertTrue(AppUsage.read("not json").isEmpty())
    }

    @Test
    fun foldersKeepTheOrderTheUserGaveThem() {
        val folders = listOf("a", "b", "c", "d").map { LibraryFolder(it, it, emptyList()) }
        // no order: as they come
        assertEquals(listOf("a", "b", "c", "d"), AppLibrary.arranged(folders, emptyList()).map { it.id })
        // the order given; a folder that is gone is passed over, a new one goes at the end
        assertEquals(
            listOf("c", "a", "b", "d"),
            AppLibrary.arranged(folders, listOf("c", "gone", "a", "b")).map { it.id },
        )
        // moving one: taken out and put at its new place
        assertEquals(listOf("b", "c", "a", "d"), AppLibrary.moved(listOf("a", "b", "c", "d"), 0, 2))
        assertEquals(listOf("d", "a", "b", "c"), AppLibrary.moved(listOf("a", "b", "c", "d"), 3, 0))
        assertEquals(listOf("a", "b"), AppLibrary.moved(listOf("a", "b"), 0, 5))

        val apps = listOf(
            app("com.whatsapp", "WhatsApp", installed = now - day),
            app("com.spotify.music", "Spotify", installed = now - 2 * day),
        )
        val built = AppLibrary.build(apps, emptyMap(), emptyList(), now).map { it.id }
        val reversed = AppLibrary.build(apps, emptyMap(), emptyList(), now, order = built.reversed()).map { it.id }
        assertEquals(built.reversed(), reversed)
    }
}
