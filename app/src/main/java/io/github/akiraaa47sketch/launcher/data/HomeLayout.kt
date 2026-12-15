package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.Telephony
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

const val FAVORITE_COUNT = 8
const val DOCK_COUNT = 3
const val PAGE_SIZE = 20

/** What sits where on the home screen, by app key. */
@Immutable
data class HomeLayout(
    val favorites: List<String?> = List(FAVORITE_COUNT) { null },
    val dock: List<String?> = List(DOCK_COUNT) { null },
    val pages: List<List<String>> = emptyList(),
    val labels: Map<String, String> = emptyMap(),
) {
    fun contains(key: String) = key in favorites || key in dock || pages.any { key in it }

    fun withFavorite(index: Int, key: String?) =
        copy(favorites = favorites.toMutableList().also { it[index] = key })

    fun withDock(index: Int, key: String?) = copy(dock = dock.toMutableList().also { it[index] = key })

    fun withAddedToPages(key: String): HomeLayout {
        if (contains(key)) return this
        val newPages = pages.map { it.toMutableList() }.toMutableList()
        if (newPages.isEmpty() || newPages.last().size >= PAGE_SIZE) newPages += mutableListOf<String>()
        newPages.last() += key
        return copy(pages = newPages)
    }

    fun withRemovedFromPage(page: Int, key: String): HomeLayout {
        val newPages = pages.mapIndexed { i, list -> if (i == page) list - key else list }
            .filter { it.isNotEmpty() }
        return copy(pages = newPages)
    }

    fun toJson(): String = JSONObject().apply {
        put("favorites", JSONArray(favorites.map { it ?: "" }))
        put("dock", JSONArray(dock.map { it ?: "" }))
        put("pages", JSONArray(pages.map { JSONArray(it) }))
        put("labels", JSONObject(labels))
    }.toString()

    companion object {
        fun fromJson(json: String): HomeLayout? = runCatching {
            val o = JSONObject(json)
            fun slots(name: String, count: Int): List<String?> {
                val a = o.optJSONArray(name) ?: JSONArray()
                return List(count) { i -> a.optString(i, "").ifEmpty { null } }
            }
            val pagesJson = o.optJSONArray("pages") ?: JSONArray()
            val pages = (0 until pagesJson.length()).map { p ->
                val a = pagesJson.getJSONArray(p)
                (0 until a.length()).map { a.getString(it) }
            }.filter { it.isNotEmpty() }
            val labelsJson = o.optJSONObject("labels") ?: JSONObject()
            val labels = labelsJson.keys().asSequence().associateWith { labelsJson.getString(it) }
            HomeLayout(slots("favorites", FAVORITE_COUNT), slots("dock", DOCK_COUNT), pages, labels)
        }.getOrNull()
    }
}

class LayoutStore(context: Context) {
    private val prefs = context.getSharedPreferences("home_layout", Context.MODE_PRIVATE)
    private val _layout = MutableStateFlow(prefs.getString("layout", null)?.let(HomeLayout::fromJson))

    /** null until the first layout has been built. */
    val layout: StateFlow<HomeLayout?> = _layout.asStateFlow()

    fun save(layout: HomeLayout) {
        prefs.edit().putString("layout", layout.toJson()).apply()
        _layout.value = layout
    }

    fun update(change: (HomeLayout) -> HomeLayout) {
        val current = _layout.value ?: return
        save(change(current))
    }
}

/** Builds the first home screen, matching the reference picture where the apps exist. */
object DefaultLayout {

    fun build(context: Context, apps: List<AppInfo>): HomeLayout {
        val pm = context.packageManager
        val main = apps.filter { it.isMainProfile }
        val used = mutableSetOf<String>()

        fun pkg(vararg packages: String): AppInfo? = packages.firstNotNullOfOrNull { p ->
            main.firstOrNull { it.packageName == p && it.key !in used }
        }

        fun resolve(intent: Intent): AppInfo? {
            val info = runCatching { pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull()
            val p = info?.activityInfo?.packageName ?: return null
            if (p == "android" || p.contains("resolver")) return null
            return pkg(p)
        }

        fun take(app: AppInfo?): AppInfo? = app?.also { used += it.key }

        val labels = mutableMapOf<String, String>()
        val camera = take(
            resolve(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) ?: pkg(
                "com.google.android.GoogleCamera", "com.sec.android.app.camera", "com.android.camera",
                "com.motorola.camera3", "com.oplus.camera", "com.android.camera2", "com.huawei.camera",
                "org.codeaurora.snapcam",
            ),
        )
        val gallery = take(
            resolve(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)) ?: pkg(
                "com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery",
                "com.motorola.gallery", "com.coloros.gallery3d", "com.oneplus.gallery", "com.android.gallery3d",
            ),
        )
        val settings = take(pkg("com.android.settings"))
        camera?.let { labels[it.key] = "Câmera" }
        gallery?.let { labels[it.key] = "Galeria" }
        settings?.let { labels[it.key] = "Configurações" }

        val favorites = mutableListOf(
            take(pkg("com.android.vending")),
            take(pkg("com.google.android.youtube", "app.revanced.android.youtube", "com.google.android.apps.youtube.music")),
            take(pkg("com.spotify.music", "com.spotify.lite")),
            take(pkg("com.discord")),
            camera,
            gallery,
            settings,
            take(pkg("com.whatsapp", "com.whatsapp.w4b")),
        )

        val dialer = take(
            resolve(Intent(Intent.ACTION_DIAL)) ?: pkg(
                "com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer",
            ),
        )
        val smsPackage = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
        val messages = take(
            smsPackage?.let { pkg(it) } ?: pkg(
                "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms",
            ),
        )
        val browser = take(
            pkg("com.android.chrome") ?: resolve(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))),
        )
        val dock = listOf(dialer, messages, browser)

        // Empty favorite slots get the first other apps, so the grid looks full.
        val others = main.filter { it.key !in used }.toMutableList()
        for (i in favorites.indices) {
            if (favorites[i] == null && others.isNotEmpty()) favorites[i] = take(others.removeAt(0))
        }

        val rest = main.filter { it.key !in used }.map { it.key }
        val pages = rest.chunked(PAGE_SIZE).take(2)

        return HomeLayout(
            favorites = favorites.map { it?.key },
            dock = dock.map { it?.key },
            pages = pages,
            labels = labels,
        )
    }
}
