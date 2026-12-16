package io.github.akiraaa47sketch.launcher.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.pow

/**
 * How much an app is used: every opening adds one, and the total halves every
 * [HALF_LIFE] ms, so what was used lately counts more ("frecency").
 */
@Immutable
data class Usage(val score: Float, val last: Long) {
    fun at(now: Long): Float =
        if (score <= 0f) 0f else score * 0.5.pow((now - last).coerceAtLeast(0L) / HALF_LIFE).toFloat()

    fun opened(now: Long) = Usage(at(now) + 1f, now)

    companion object {
        val None = Usage(0f, 0L)
        const val HALF_LIFE = 5.0 * 24 * 3600 * 1000
    }
}

/** The apps opened from the launcher, kept on the phone: they make the suggestions of the library. */
class AppUsage(context: Context) {
    private val prefs = context.getSharedPreferences("usage", Context.MODE_PRIVATE)
    private val _usage = MutableStateFlow(read(prefs.getString("apps", null)))
    val usage: StateFlow<Map<String, Usage>> = _usage.asStateFlow()

    fun opened(key: String, now: Long = System.currentTimeMillis()) {
        val next = _usage.value.toMutableMap()
        next[key] = (next[key] ?: Usage.None).opened(now)
        if (next.size > KEEP) {
            // the least used are forgotten
            next.entries.sortedBy { it.value.at(now) }.take(next.size - KEEP).forEach { next.remove(it.key) }
        }
        _usage.value = next
        prefs.edit().putString("apps", write(next)).apply()
    }

    companion object {
        private const val KEEP = 200

        internal fun write(usage: Map<String, Usage>): String = JSONObject().apply {
            usage.forEach { (key, u) -> put(key, JSONArray().put(u.score.toDouble()).put(u.last)) }
        }.toString()

        internal fun read(json: String?): Map<String, Usage> {
            if (json == null) return emptyMap()
            return runCatching {
                val o = JSONObject(json)
                o.keys().asSequence().associateWith { key ->
                    val a = o.getJSONArray(key)
                    Usage(a.getDouble(0).toFloat(), a.getLong(1))
                }
            }.getOrDefault(emptyMap())
        }
    }
}

/** A folder of the library: the suggestions, the apps added lately or a category. */
@Immutable
data class LibraryFolder(val id: String, val title: String, val apps: List<AppInfo>)

/** The apps grouped in folders, like the App Library of the iPhone. */
object AppLibrary {
    const val SUGGESTIONS = "suggestions"
    const val RECENT = "recent"
    const val SUGGESTION_COUNT = 4
    const val RECENT_COUNT = 8

    /**
     * [apps] in alphabetical order; [home] the apps of the home screen, the dock
     * first (they are suggested while nothing has been used yet).
     */
    fun build(
        apps: List<AppInfo>,
        usage: Map<String, Usage>,
        home: List<String>,
        now: Long,
        /** The order the user arranged the folders in (see [arranged]). */
        order: List<String> = emptyList(),
    ): List<LibraryFolder> = arranged(build(apps, usage, home, now), order)

    /**
     * [folders] in the order the user arranged them ([order]: their ids, the first
     * first). Folders that weren't there then (a new category) come after them, in
     * the order they have; ids of folders that are gone are passed over.
     */
    fun arranged(folders: List<LibraryFolder>, order: List<String>): List<LibraryFolder> {
        if (order.isEmpty() || folders.size < 2) return folders
        val rank = HashMap<String, Int>(order.size)
        order.forEachIndexed { i, id -> rank.putIfAbsent(id, i) }
        // a stable sort: the new folders keep their own order, at the end
        return folders.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
    }

    /** [ids] with the one at [from] taken out and put at [to]. */
    fun moved(ids: List<String>, from: Int, to: Int): List<String> {
        if (from !in ids.indices || to !in ids.indices || from == to) return ids
        return ids.toMutableList().apply { add(to, removeAt(from)) }
    }

    private fun build(
        apps: List<AppInfo>,
        usage: Map<String, Usage>,
        home: List<String>,
        now: Long,
    ): List<LibraryFolder> {
        if (apps.isEmpty()) return emptyList()
        val score = HashMap<String, Float>(apps.size)
        for (app in apps) score[app.key] = usage[app.key]?.at(now) ?: 0f
        fun scoreOf(app: AppInfo) = score[app.key] ?: 0f
        val byKey = apps.associateBy { it.key }
        val folders = ArrayList<LibraryFolder>()

        val suggested = LinkedHashSet<String>()
        apps.filter { scoreOf(it) > 0.05f }
            .sortedByDescending(::scoreOf)
            .take(SUGGESTION_COUNT)
            .forEach { suggested += it.key }
        for (key in home) {
            if (suggested.size >= SUGGESTION_COUNT) break
            if (key in byKey) suggested += key
        }
        if (suggested.isNotEmpty()) {
            folders += LibraryFolder(SUGGESTIONS, "Sugestões", suggested.map(byKey::getValue))
        }

        val recent = apps.filter { it.installedAt > 0L }.sortedByDescending { it.installedAt }.take(RECENT_COUNT)
        if (recent.isNotEmpty()) folders += LibraryFolder(RECENT, "Adições Recentes", recent)

        // the categories used the most come first; in each, the apps used the most
        apps.groupBy { it.category }
            .map { (category, list) -> category to list.sortedByDescending(::scoreOf) }
            .sortedWith(
                compareByDescending<Pair<AppCategory, List<AppInfo>>> { (_, list) -> list.sumOf { scoreOf(it).toDouble() } }
                    .thenBy { (category, _) -> category.ordinal },
            )
            .forEach { (category, list) -> folders += LibraryFolder(category.name, category.title, list) }
        return folders
    }
}
