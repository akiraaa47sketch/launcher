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

/** Places of the dock (the drawer button takes one of them, wherever the user puts it). */
const val DOCK_COUNT = 4
const val PAGE_SIZE = 20

/**
 * The button that opens the drawer. It sits in the layout like an app (in the dock
 * or in a grid), so it can be moved around or taken away.
 */
const val DRAWER_KEY = "launcher:drawer"

/** Most widgets that fit side by side in one row. */
const val MAX_ROW_ITEMS = 3

/** The beginning of the key of a folder of the home screen ("folder:12"). */
const val FOLDER_PREFIX = "folder:"

fun isFolderKey(key: String?): Boolean = key != null && key.startsWith(FOLDER_PREFIX)

/** A folder of the home screen: its name and its apps, in order (two at least). */
@Immutable
data class Folder(val name: String, val apps: List<String>)

/**
 * The widgets of the launcher. Sizes are in the dp of the reference screen
 * (411 dp wide): [width] and [height] are the size the widget is designed for
 * (and gets when added), heights can be changed between [minHeight] and [maxHeight].
 */
enum class WidgetKind(
    val title: String,
    val description: String,
    val width: Float,
    val height: Float,
    val minHeight: Float,
    val maxHeight: Float,
) {
    Clock("Relógio", "Hora, data e o próximo evento", 200.7f, 206.7f, 120f, 340f),
    Weather("Clima", "Temperatura, máxima e mínima", 159.1f, 206.7f, 120f, 340f),
    Battery("Bateria", "Carga da bateria", 122.2f, 146f, 96f, 280f),
    Media("Música", "Controle do que está tocando", 238.3f, 146f, 110f, 260f),
    Search("Pesquisa", "Barra de pesquisa", 374.4f, 53.8f, 44f, 90f),
    AnalogClock("Relógio analógico", "Ponteiros sobre vidro", 160f, 160f, 96f, 340f),
    DigitalClock("Relógio digital", "Só as horas, em números grandes", 200.7f, 110f, 56f, 340f),
    Agenda("Agenda", "Os próximos eventos da semana", 374.4f, 160f, 90f, 340f),
    Forecast("Previsão", "O clima dos próximos dias", 374.4f, 132f, 100f, 240f),
    Note("Nota", "Um lembrete escrito por você", 180f, 140f, 60f, 340f),
    Spacer("Espaço vazio", "Abre espaço entre os widgets", 374.4f, 40f, 8f, 340f),
    Player("Player de música", "Grande, nas cores da capa do que está tocando", 374.4f, 206.7f, 170f, 320f),
    Lyrics("Letra da música", "O que toca, com a letra acompanhando a música", 374.4f, 250f, 170f, 440f),
    Timer("Timer", "Gire o anel para escolher os minutos e toque para começar", 160f, 170f, 120f, 300f),
    Water("Água", "Um copo que enche a cada toque, até a meta do dia", 160f, 160f, 120f, 300f),
    Albums("Álbuns (Spotify)", "Escolha um álbum ou playlist e toque, com todos os controles", 374.4f, 380f, 250f, 560f),
}

/** One widget in a row: one of the launcher's own, or another app's widget. */
@Immutable
sealed interface WidgetItem {
    val id: Long

    /** Share of the row's width. */
    val weight: Float

    fun withWeight(weight: Float): WidgetItem

    data class BuiltIn(
        override val id: Long,
        val kind: WidgetKind,
        override val weight: Float = kind.width,
        /** The text of a note. */
        val text: String = "",
        /**
         * What it keeps: the look of the digital clock (a [ClockStyle]), the minutes of
         * the timer, the glasses of water.
         */
        val style: String = "",
        /** How it looks (a [WidgetLook]): its colour, font, glass and the parts it shows. */
        val look: String = "",
    ) : WidgetItem {
        override fun withWeight(weight: Float) = copy(weight = weight)
    }

    data class Hosted(
        override val id: Long,
        val appWidgetId: Int,
        /** The provider component, flattened. */
        val provider: String,
        override val weight: Float = 374.4f,
        /** Draw glass behind it. */
        val glass: Boolean = true,
    ) : WidgetItem {
        override fun withWeight(weight: Float) = copy(weight = weight)
    }
}

/** A horizontal band of a page. [gap] is the space above it (reference dp). */
@Immutable
sealed interface Block {
    val id: Long
    val gap: Float

    fun withGap(gap: Float): Block
}

/** Where a dragged app can be dropped. */
@Immutable
sealed interface AppDrop {
    /** Place [index] of the grid [block]: the app ends there, the others make room. */
    data class Cell(val block: Long, val index: Int) : AppDrop

    data class Dock(val index: Int) : AppDrop

    /** A new grid of apps at the end of [page] (a new page when it doesn't exist yet). */
    data class NewGrid(val page: Int) : AppDrop

    /**
     * Onto the app or folder at [at] (a place of the layout as it was before the
     * drag): two apps make a folder there, a folder takes the app.
     */
    data class Into(val at: Slot) : AppDrop
}

/** Where a dragged widget (or a whole block) can be dropped. */
@Immutable
sealed interface BlockDrop {
    /** Next to the widgets of the row [row], at [index]. */
    data class IntoRow(val row: Long, val index: Int) : BlockDrop

    /** A row of its own on [page], above the block [before] (at the end when null). */
    data class Between(val page: Int, val before: Long?) : BlockDrop
}

/** The layout after an app was moved, and the place it ended in. */
data class AppMove(val layout: HomeLayout, val at: Slot)

/** The layout after a widget was moved, and the row it ended in. */
data class WidgetMove(val layout: HomeLayout, val row: Long)

/**
 * Whether a page still fits on the screen after a change: [page] of [after] compared
 * with the same page of [before] (a page that was already too full may stay so).
 */
typealias PageFits = (before: HomeLayout, after: HomeLayout, page: Int) -> Boolean

@Immutable
data class WidgetRow(
    override val id: Long,
    override val gap: Float,
    val height: Float,
    val items: List<WidgetItem>,
    val padStart: Float = 18.3f,
    val padEnd: Float = 18.3f,
    val spacing: Float = 14.6f,
) : Block {
    val minHeight: Float
        get() = items.maxOfOrNull { (it as? WidgetItem.BuiltIn)?.kind?.minHeight ?: 60f } ?: 8f
    val maxHeight: Float
        get() = items.minOfOrNull { (it as? WidgetItem.BuiltIn)?.kind?.maxHeight ?: 420f } ?: 420f

    override fun withGap(gap: Float) = copy(gap = gap)
}

/**
 * A grid of apps. A [fixed] grid keeps its empty places (they show a "+"),
 * the others close the gaps.
 */
@Immutable
data class AppGrid(
    override val id: Long,
    override val gap: Float,
    val apps: List<String?>,
    val fixed: Boolean = false,
) : Block {
    override fun withGap(gap: Float) = copy(gap = gap)
}

@Immutable
data class HomePage(val blocks: List<Block>)

/** What sits where on the home screen. */
@Immutable
data class HomeLayout(
    val pages: List<HomePage> = listOf(HomePage(emptyList())),
    val dock: List<String?> = List(DOCK_COUNT) { null },
    val labels: Map<String, String> = emptyMap(),
    val nextId: Long = 1,
    /** The folders, by their key ("folder:12"), which sits in the grids or the dock like an app. */
    val folders: Map<String, Folder> = emptyMap(),
) {
    // ------------------------------------------------------------- queries

    fun contains(key: String) = key in dock || pages.any { page ->
        page.blocks.any { it is AppGrid && key in it.apps }
    } || folders.values.any { key in it.apps }

    /** The keys in the grids and the dock (apps, folders and the drawer button), the dock first. */
    private val placedKeys: List<String>
        get() = (dock + pages.flatMap { page -> page.blocks.filterIsInstance<AppGrid>().flatMap { it.apps } }).filterNotNull()

    /** The apps of the home screen: the dock first, then page by page, those of the folders in their place (without the drawer button). */
    val appKeys: List<String>
        get() = placedKeys.flatMap { key -> folders[key]?.apps ?: listOf(key) }
            .filter { it != DRAWER_KEY && !isFolderKey(it) }.distinct()

    fun pageOf(blockId: Long): Int = pages.indexOfFirst { page -> page.blocks.any { it.id == blockId } }

    fun block(id: Long): Block? = pages.firstNotNullOfOrNull { page -> page.blocks.firstOrNull { it.id == id } }

    fun rowOfItem(itemId: Long): WidgetRow? = pages.firstNotNullOfOrNull { page ->
        page.blocks.firstOrNull { it is WidgetRow && it.items.any { item -> item.id == itemId } } as WidgetRow?
    }

    fun item(itemId: Long): WidgetItem? = rowOfItem(itemId)?.items?.firstOrNull { it.id == itemId }

    fun hasWidget(kind: WidgetKind): Boolean = pages.any { page ->
        page.blocks.any { block -> block is WidgetRow && block.items.any { (it as? WidgetItem.BuiltIn)?.kind == kind } }
    }

    val hostedIds: List<Int>
        get() = pages.flatMap { page ->
            page.blocks.filterIsInstance<WidgetRow>().flatMap { row ->
                row.items.filterIsInstance<WidgetItem.Hosted>().map { it.appWidgetId }
            }
        }

    /**
     * Height of the blocks of [page], in reference dp, when a row of apps is
     * [appRow] high and has [columns] apps.
     */
    fun contentHeight(page: Int, columns: Int, appRow: Float): Float =
        pages.getOrNull(page)?.blocks.orEmpty().sumOf { block ->
            val h = when (block) {
                is WidgetRow -> block.height
                is AppGrid -> {
                    val rows = (block.apps.size + columns - 1) / columns
                    if (rows == 0) 0f else rows * appRow + (rows - 1) * APP_ROW_GAP
                }
            }
            (block.gap + h).toDouble()
        }.toFloat()

    /** The first page from [from] on with [need] reference dp free (or a new page at the end). */
    fun pageWithRoom(from: Int, need: Float, capacity: Float, columns: Int, appRow: Float): Int {
        for (p in from.coerceAtLeast(0) until pages.size) {
            if (pages[p].blocks.isEmpty() || contentHeight(p, columns, appRow) + need <= capacity) return p
        }
        return pages.size
    }

    // ---------------------------------------------------------------- apps

    fun withApp(place: Slot, key: String?): HomeLayout = when (place) {
        Slot.Drawer -> if (key != null) withAddedApp(key) else this
        is Slot.Dock -> copy(dock = dock.toMutableList().also { if (place.index in it.indices) it[place.index] = key })
        is Slot.Grid -> mapBlock(place.block) { block ->
            if (block !is AppGrid) return@mapBlock block
            val apps = block.apps.toMutableList()
            when {
                place.index in apps.indices -> apps[place.index] = key
                key != null -> apps += key
            }
            block.copy(apps = if (block.fixed) apps else apps.filterNotNull())
        }
        is Slot.Folder -> withSlotSet(place, key)
    }

    /** Takes a place out of a grid (the places after it move back). */
    fun withoutGridSlot(blockId: Long, index: Int): HomeLayout = mapBlock(blockId) { block ->
        if (block !is AppGrid || index !in block.apps.indices) block
        else block.copy(apps = block.apps.filterIndexed { i, _ -> i != index })
    }

    /** Puts the app in the last grid of the last page with room; false if it's already there. */
    fun withAddedApp(key: String): HomeLayout {
        if (contains(key)) return this
        for (p in pages.indices.reversed()) {
            val grid = pages[p].blocks.lastOrNull { it is AppGrid && !it.fixed } as AppGrid? ?: continue
            if (grid.apps.size < PAGE_SIZE) return mapBlock(grid.id) { (it as AppGrid).copy(apps = it.apps + key) }
            break
        }
        return copy(
            pages = pages + HomePage(listOf(AppGrid(nextId, APPS_PAGE_GAP, listOf(key)))),
            nextId = nextId + 1,
        )
    }

    // ------------------------------------------------------------- widgets

    /** Adds a row with [item] below [afterBlock] (or at the end of [page]). */
    fun withNewRow(page: Int, item: WidgetItem, height: Float, afterBlock: Long? = null): HomeLayout {
        val row = WidgetRow(nextId, NEW_ROW_GAP, height, listOf(item))
        return insertBlock(page, row, afterBlock).copy(nextId = nextId + 1)
    }

    fun withNewAppGrid(page: Int, afterBlock: Long? = null): HomeLayout {
        val grid = AppGrid(nextId, NEW_ROW_GAP, List(4) { null }, fixed = true)
        return insertBlock(page, grid, afterBlock).copy(nextId = nextId + 1)
    }

    private fun insertBlock(page: Int, block: Block, afterBlock: Long?): HomeLayout {
        val pages = ensurePage(page)
        val blocks = pages[page].blocks.toMutableList()
        val at = afterBlock?.let { id -> blocks.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }
        if (at == null) blocks += block else blocks.add(at + 1, block)
        return copy(pages = pages.replace(page, HomePage(blocks)))
    }

    private fun ensurePage(page: Int): List<HomePage> =
        if (page < pages.size) pages else pages + List(page - pages.size + 1) { HomePage(emptyList()) }

    fun newId(): Pair<Long, HomeLayout> = nextId to copy(nextId = nextId + 1)

    fun withoutItem(itemId: Long): HomeLayout = mapPages { blocks ->
        blocks.mapNotNull { block ->
            if (block !is WidgetRow || block.items.none { it.id == itemId }) return@mapNotNull block
            val items = block.items.filter { it.id != itemId }
            if (items.isEmpty()) null else block.copy(items = items)
        }
    }

    fun withoutBlock(blockId: Long): HomeLayout = mapPages { blocks -> blocks.filter { it.id != blockId } }

    /** Moves a block up (-1) or down (+1) in its page. */
    fun withBlockMoved(blockId: Long, delta: Int): HomeLayout = mapPages { blocks ->
        val i = blocks.indexOfFirst { it.id == blockId }
        val j = i + delta
        if (i < 0 || j !in blocks.indices) return@mapPages blocks
        blocks.toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }
    }

    /** Moves a widget left (-1) or right (+1) in its row. */
    fun withItemMoved(itemId: Long, delta: Int): HomeLayout = mapRowOf(itemId) { row ->
        val i = row.items.indexOfFirst { it.id == itemId }
        val j = i + delta
        if (j !in row.items.indices) return@mapRowOf row
        row.copy(items = row.items.toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t })
    }

    /** Can the widget go up, next to the widgets of the row above it? */
    fun canJoinUp(itemId: Long): Boolean {
        val row = rowOfItem(itemId) ?: return false
        val page = pages.getOrNull(pageOf(row.id)) ?: return false
        val above = page.blocks.getOrNull(page.blocks.indexOf(row) - 1) as? WidgetRow ?: return false
        return above.items.size < MAX_ROW_ITEMS
    }

    /** Puts the widget at the end of the row above it. */
    fun withItemJoinedUp(itemId: Long): HomeLayout {
        if (!canJoinUp(itemId)) return this
        val row = rowOfItem(itemId)!!
        val item = row.items.first { it.id == itemId }
        return mapPages { blocks ->
            val i = blocks.indexOf(row)
            if (i < 1) return@mapPages blocks
            val above = blocks[i - 1] as WidgetRow
            val rest = row.items.filter { it.id != itemId }
            val joined = above.copy(
                items = above.items + item,
                height = above.height.coerceAtLeast(item.minHeight()).coerceAtMost(item.maxHeight()),
            )
            blocks.toMutableList().apply {
                this[i - 1] = joined
                if (rest.isEmpty()) removeAt(i) else this[i] = row.copy(items = rest)
            }
        }
    }

    /** Takes a widget out of a row of several into a row of its own, below. */
    fun withItemSplit(itemId: Long): HomeLayout {
        val row = rowOfItem(itemId) ?: return this
        if (row.items.size < 2) return this
        val item = row.items.first { it.id == itemId }
        val newRow = WidgetRow(nextId, NEW_ROW_GAP, row.height, listOf(item))
        return mapPages { blocks ->
            val i = blocks.indexOf(row)
            if (i < 0) return@mapPages blocks
            blocks.toMutableList().apply {
                this[i] = row.copy(items = row.items.filter { it.id != itemId })
                add(i + 1, newRow)
            }
        }.copy(nextId = nextId + 1)
    }

    fun withRowHeight(blockId: Long, height: Float): HomeLayout = mapBlock(blockId) { block ->
        if (block is WidgetRow) block.copy(height = height.coerceIn(block.minHeight, block.maxHeight)) else block
    }

    /** Sets how the width is shared by the widgets [index] and [index] + 1 of a row. */
    fun withSplit(blockId: Long, index: Int, leftFraction: Float): HomeLayout = mapBlock(blockId) { block ->
        if (block !is WidgetRow || index + 1 !in block.items.indices) return@mapBlock block
        val a = block.items[index]
        val b = block.items[index + 1]
        val total = a.weight + b.weight
        val f = leftFraction.coerceIn(0.18f, 0.82f)
        block.copy(
            items = block.items.toMutableList().also {
                it[index] = a.withWeight(total * f)
                it[index + 1] = b.withWeight(total * (1f - f))
            },
        )
    }

    fun withNote(itemId: Long, text: String): HomeLayout = mapRowOf(itemId) { row ->
        row.copy(
            items = row.items.map {
                if (it.id == itemId && it is WidgetItem.BuiltIn) it.copy(text = text) else it
            },
        )
    }

    fun withStyle(itemId: Long, style: String): HomeLayout = mapRowOf(itemId) { row ->
        row.copy(
            items = row.items.map {
                if (it.id == itemId && it is WidgetItem.BuiltIn) it.copy(style = style) else it
            },
        )
    }

    fun withLook(itemId: Long, look: String): HomeLayout = mapRowOf(itemId) { row ->
        row.copy(
            items = row.items.map {
                if (it.id == itemId && it is WidgetItem.BuiltIn) it.copy(look = look) else it
            },
        )
    }

    fun withHostedGlass(itemId: Long, glass: Boolean): HomeLayout = mapRowOf(itemId) { row ->
        row.copy(items = row.items.map { if (it.id == itemId && it is WidgetItem.Hosted) it.copy(glass = glass) else it })
    }

    /** Moves a block to the end of another page (made if needed). */
    fun withBlockOnPage(blockId: Long, target: Int): HomeLayout {
        val from = pageOf(blockId)
        if (from < 0 || target < 0 || from == target) return this
        val block = block(blockId) ?: return this
        val pages = ensurePage(target).toMutableList()
        pages[from] = HomePage(pages[from].blocks.filter { it.id != blockId })
        pages[target] = HomePage(pages[target].blocks + block)
        return copy(pages = pages)
    }

    fun withNewPage(): HomeLayout = copy(pages = pages + HomePage(emptyList()))

    // ------------------------------------------------------ drawer button

    val hasDrawerButton: Boolean get() = contains(DRAWER_KEY)

    /** The dock as it was before the drawer button could move: 3 places and the button at the end. */
    internal fun withDrawerButtonAfterDock(): HomeLayout {
        if (hasDrawerButton) return this
        val slots = (dock + List(DOCK_COUNT) { null }).take(DOCK_COUNT).toMutableList()
        if (slots.last() != null) return this
        slots[DOCK_COUNT - 1] = DRAWER_KEY
        return copy(dock = slots)
    }

    /**
     * Shows or hides the drawer button. Hidden, its place gets empty (a grid that
     * closes its gaps closes it); shown again, it takes the last free place of the
     * dock, or goes after the last app.
     */
    fun withDrawerButton(show: Boolean): HomeLayout {
        if (show == hasDrawerButton) return this
        if (!show) {
            val dockIndex = dock.indexOf(DRAWER_KEY)
            if (dockIndex >= 0) return withSlotSet(Slot.Dock(dockIndex), null)
            for (page in pages) for (block in page.blocks) {
                if (block !is AppGrid) continue
                val i = block.apps.indexOf(DRAWER_KEY)
                if (i < 0) continue
                return if (block.fixed) withSlotSet(Slot.Grid(0, block.id, i, true), null) else withoutGridSlot(block.id, i)
            }
            return this
        }
        val free = dock.indexOfLast { it == null }
        if (free >= 0) return withSlotSet(Slot.Dock(free), DRAWER_KEY)
        return withAddedApp(DRAWER_KEY)
    }

    // ------------------------------------------------------- drag and drop

    /** The app at a place of the home screen (null for an empty place or the drawer). */
    fun appAt(slot: Slot): String? = when (slot) {
        Slot.Drawer -> null
        is Slot.Dock -> dock.getOrNull(slot.index)
        is Slot.Grid -> (block(slot.block) as? AppGrid)?.apps?.getOrNull(slot.index)
        is Slot.Folder -> folders[slot.folder]?.apps?.getOrNull(slot.index)
    }

    /** What is at [slot] replaced by [key], without closing any gap. */
    private fun withSlotSet(slot: Slot, key: String?): HomeLayout = when (slot) {
        Slot.Drawer -> this
        is Slot.Dock -> copy(dock = dock.toMutableList().also { if (slot.index in it.indices) it[slot.index] = key })
        is Slot.Grid -> mapBlock(slot.block) { block ->
            if (block !is AppGrid || slot.index !in block.apps.indices) block
            else block.copy(apps = block.apps.toMutableList().also { it[slot.index] = key })
        }
        is Slot.Folder -> {
            val folder = folders[slot.folder]
            when {
                folder == null || slot.index !in folder.apps.indices -> this
                key != null -> copy(folders = folders + (slot.folder to folder.copy(apps = folder.apps.toMutableList().also { it[slot.index] = key })))
                else -> withFolderApps(slot.folder, folder.apps.filterIndexed { i, _ -> i != slot.index })
            }
        }
    }

    /** The app taken out of its place: a grid that closes its gaps closes it, others keep it empty. */
    private fun withLifted(source: Slot): HomeLayout = when (source) {
        Slot.Drawer -> this
        is Slot.Grid -> if ((block(source.block) as? AppGrid)?.fixed != false) withSlotSet(source, null)
        else withoutGridSlot(source.block, source.index)
        else -> withSlotSet(source, null)
    }

    /**
     * Moves the app [key] from [from] (the drawer: a new copy) to [to]. A free place
     * takes it; in places that keep their gaps (the dock, fixed grids) the apps
     * between it and the nearest free place move one step; a grid that closes its
     * gaps makes room. When there is no room, the app there swaps places with the
     * moved one, unless it comes from the drawer: then null (it can't go there).
     */
    fun withAppMoved(key: String, from: Slot, to: AppDrop, fits: PageFits = { _, _, _ -> true }): AppMove? {
        if (to is AppDrop.Into) return null
        val source = if (from !is Slot.Drawer && appAt(from) == key) from else Slot.Drawer
        val lifted = withLifted(source)

        /** Where there is no room: the app at [target] goes where the moved one was (not into a folder). */
        fun swap(target: Slot): AppMove? {
            if (source == Slot.Drawer || source is Slot.Folder || target == source) return null
            val occupant = appAt(target) ?: return null
            return AppMove(withSlotSet(target, key).withSlotSet(source, occupant), target)
        }

        return when (to) {
            is AppDrop.Dock -> {
                val slots = placeAmong(lifted.dock, to.index, key)
                if (slots != null) AppMove(lifted.copy(dock = slots), Slot.Dock(to.index)) else swap(Slot.Dock(to.index))
            }
            is AppDrop.Cell -> {
                val grid = lifted.block(to.block) as? AppGrid ?: return null
                val page = lifted.pageOf(grid.id)
                if (grid.fixed) {
                    val target = Slot.Grid(page, grid.id, to.index, true)
                    val slots = placeAmong(grid.apps, to.index, key)
                    if (slots != null) AppMove(lifted.mapBlock(grid.id) { grid.copy(apps = slots) }, target) else swap(target)
                } else {
                    val at = to.index.coerceIn(0, grid.apps.size)
                    val moved = lifted.mapBlock(grid.id) { grid.copy(apps = grid.apps.toMutableList().apply { add(at, key) }) }
                    if (fits(this, moved, page)) AppMove(moved, Slot.Grid(page, grid.id, at, false))
                    else swap(Slot.Grid(page, grid.id, at, false))
                }
            }
            is AppDrop.NewGrid -> {
                if (to.page < 0) return null
                val pages = lifted.ensurePage(to.page)
                val blocks = pages[to.page].blocks
                val grid = AppGrid(lifted.nextId, if (blocks.isEmpty()) APPS_PAGE_GAP else NEW_ROW_GAP, listOf(key))
                val moved = lifted.copy(
                    pages = pages.replace(to.page, HomePage(blocks + grid)),
                    nextId = lifted.nextId + 1,
                )
                if (fits(this, moved, to.page)) AppMove(moved, Slot.Grid(to.page, grid.id, 0, false)) else null
            }
            is AppDrop.Into -> null
        }
    }

    // ------------------------------------------------------------- folders

    /** The first place of [key] on the home screen (the dock first), not looking into folders. */
    fun slotOf(key: String): Slot? {
        dock.indexOf(key).takeIf { it >= 0 }?.let { return Slot.Dock(it) }
        pages.forEachIndexed { p, page ->
            for (block in page.blocks) {
                if (block !is AppGrid) continue
                val i = block.apps.indexOf(key)
                if (i >= 0) return Slot.Grid(p, block.id, i, block.fixed)
            }
        }
        return null
    }

    /**
     * Puts the app [key], from [from], onto the app or folder at [AppDrop.Into.at]:
     * the two apps make a folder named [name] in the place of the one dropped on,
     * a folder takes the app at its end. Null when it can't go there (the drawer
     * button, a folder into another, an app onto itself or into its own folder).
     */
    fun withAppInto(key: String, from: Slot, into: AppDrop.Into, name: String): AppMove? {
        if (key == DRAWER_KEY || isFolderKey(key)) return null
        val target = into.at
        val targetKey = appAt(target) ?: return null
        if (targetKey == DRAWER_KEY || targetKey == key || target is Slot.Folder) return null
        val source = if (from !is Slot.Drawer && appAt(from) == key) from else Slot.Drawer
        if (source == target || (source is Slot.Folder && source.folder == targetKey)) return null
        val lifted = withLifted(source)
        // the place dropped on, after the app left its own (a grid that closes its gaps moves back)
        val at = if (
            target is Slot.Grid && source is Slot.Grid && source.block == target.block &&
            source.index < target.index && (block(target.block) as? AppGrid)?.fixed == false
        ) {
            target.copy(index = target.index - 1)
        } else {
            target
        }
        if (lifted.appAt(at) != targetKey) return null
        val folder = lifted.folders[targetKey]
        if (folder != null) {
            val apps = if (key in folder.apps) folder.apps else folder.apps + key
            return AppMove(lifted.copy(folders = lifted.folders + (targetKey to folder.copy(apps = apps))), at)
        }
        val folderKey = FOLDER_PREFIX + lifted.nextId
        val made = lifted.withSlotSet(at, folderKey).copy(
            folders = lifted.folders + (folderKey to Folder(name, listOf(targetKey, key))),
            nextId = lifted.nextId + 1,
        )
        return AppMove(made, at)
    }

    fun withFolderName(folderKey: String, name: String): HomeLayout {
        val folder = folders[folderKey] ?: return this
        return if (folder.name == name) this else copy(folders = folders + (folderKey to folder.copy(name = name)))
    }

    /**
     * The folder with these apps. With one app left the folder gives its place to
     * it, with none it goes away.
     */
    private fun withFolderApps(folderKey: String, apps: List<String>): HomeLayout {
        val folder = folders[folderKey] ?: return this
        if (apps.size >= 2) return copy(folders = folders + (folderKey to folder.copy(apps = apps)))
        return copy(folders = folders - folderKey).withKeyReplaced(folderKey, apps.firstOrNull())
    }

    /** Every place holding [key] holds [by] instead (when null, a grid that closes its gaps closes it). */
    private fun withKeyReplaced(key: String, by: String?): HomeLayout = copy(
        dock = dock.map { if (it == key) by else it },
        pages = pages.map { page ->
            HomePage(
                page.blocks.map { block ->
                    if (block !is AppGrid || key !in block.apps) return@map block
                    val apps = block.apps.map { if (it == key) by else it }
                    block.copy(apps = if (block.fixed) apps else apps.filterNotNull())
                },
            )
        },
    )

    /**
     * The folder taken apart: its apps take its place in a grid that closes its gaps
     * (if the page has room), else the first takes its place and the others go to
     * the last page of apps.
     */
    fun withFolderUndone(folderKey: String, fits: PageFits = { _, _, _ -> true }): HomeLayout {
        val folder = folders[folderKey] ?: return this
        val slot = slotOf(folderKey)
        val without = copy(folders = folders - folderKey)
        if (slot is Slot.Grid) {
            val grid = block(slot.block) as? AppGrid
            if (grid != null && !grid.fixed) {
                val spread = without.mapBlock(grid.id) {
                    grid.copy(apps = grid.apps.toMutableList().apply { removeAt(slot.index); addAll(slot.index, folder.apps) })
                }
                if (fits(this, spread, slot.page)) return spread
            }
        }
        if (slot == null) return without
        val first = without.withSlotSet(slot, folder.apps.first())
        return folder.apps.drop(1).fold(first) { layout, key -> layout.withAddedApp(key) }
    }

    /** Takes an app out of its folder and puts it after the folder (or on the last page of apps). */
    fun withAppOutOfFolder(slot: Slot.Folder, fits: PageFits = { _, _, _ -> true }): HomeLayout {
        val key = appAt(slot) ?: return this
        val place = slotOf(slot.folder)
        val lifted = withSlotSet(slot, null)
        if (place is Slot.Grid) {
            val grid = lifted.block(place.block) as? AppGrid
            if (grid != null && !grid.fixed) {
                val after = (place.index + 1).coerceAtMost(grid.apps.size)
                val moved = lifted.mapBlock(grid.id) { grid.copy(apps = grid.apps.toMutableList().apply { add(after, key) }) }
                if (fits(this, moved, place.page)) return moved
            }
        }
        return if (lifted.contains(key)) lifted else lifted.withAddedApp(key)
    }

    /** Without the folders that are in no place any more; a folder of one app becomes that app. */
    fun withTidyFolders(): HomeLayout {
        val placed = placedKeys.filter(::isFolderKey).toSet()
        var layout = if (folders.keys.all { it in placed }) this else copy(folders = folders.filterKeys { it in placed })
        for ((key, folder) in layout.folders) {
            if (folder.apps.size < 2) layout = layout.withFolderApps(key, folder.apps)
        }
        return layout
    }

    /**
     * Moves a widget to another row or to a row of its own. A widget alone in its
     * row takes the row with it (same id, height and gap); taken out of a row of
     * several it gets a new row, as high as the one it leaves. Null when it can't
     * go there (a full row, or no room on the page).
     */
    fun withWidgetMoved(itemId: Long, to: BlockDrop, fits: PageFits = { _, _, _ -> true }): WidgetMove? {
        val row = rowOfItem(itemId) ?: return null
        val item = row.items.first { it.id == itemId }
        if (row.items.size == 1) {
            return when (to) {
                is BlockDrop.Between -> withBlockMovedTo(row.id, to.page, to.before, fits)?.let { WidgetMove(it, row.id) }
                is BlockDrop.IntoRow -> withoutBlock(row.id).intoRow(item, to, fits, this)
            }
        }
        val lifted = withoutItem(itemId)
        return when (to) {
            is BlockDrop.IntoRow -> lifted.intoRow(item, to, fits, this)
            is BlockDrop.Between -> {
                val height = row.height.coerceIn(item.minHeight(), item.maxHeight())
                val newRow = WidgetRow(lifted.nextId, NEW_ROW_GAP, height, listOf(item))
                val moved = lifted.copy(nextId = lifted.nextId + 1).withBlockInserted(to.page, newRow, to.before)
                if (moved != null && fits(this, moved, to.page)) WidgetMove(moved, newRow.id) else null
            }
        }
    }

    private fun intoRow(item: WidgetItem, to: BlockDrop.IntoRow, fits: PageFits, before: HomeLayout): WidgetMove? {
        val target = block(to.row) as? WidgetRow ?: return null
        if (target.items.size >= MAX_ROW_ITEMS) return null
        val items = target.items.toMutableList().apply { add(to.index.coerceIn(0, target.items.size), item) }
        val low = items.maxOf { it.minHeight() }
        val high = items.minOf { it.maxHeight() }
        val moved = mapBlock(target.id) {
            target.copy(items = items, height = if (low <= high) target.height.coerceIn(low, high) else low)
        }
        return if (fits(before, moved, pageOf(target.id))) WidgetMove(moved, target.id) else null
    }

    /** Moves a whole block to [page], above [before] (or to the end). Null if it doesn't fit there. */
    fun withBlockMovedTo(blockId: Long, page: Int, before: Long?, fits: PageFits = { _, _, _ -> true }): HomeLayout? {
        if (before == blockId) return null
        val block = block(blockId) ?: return null
        val moved = withoutBlock(blockId).withBlockInserted(page, block, before) ?: return null
        return if (fits(this, moved, page)) moved else null
    }

    /**
     * [block] put on [page] above [before] (or at the end). Away from the top of a
     * page a block keeps at least a little space above it.
     */
    private fun withBlockInserted(page: Int, block: Block, before: Long?): HomeLayout? {
        if (page < 0) return null
        val pages = ensurePage(page)
        val blocks = pages[page].blocks.toMutableList()
        val at = if (before == null) blocks.size else blocks.indexOfFirst { it.id == before }.takeIf { it >= 0 } ?: return null
        blocks.add(at, block)
        val spaced = blocks.mapIndexed { i, b -> if (i > 0 && b.gap < MIN_GAP) b.withGap(NEW_ROW_GAP) else b }
        return copy(pages = pages.replace(page, HomePage(spaced)))
    }

    /** Removes the empty pages (but always keeps the first one). */
    fun withoutEmptyPages(keep: Int = -1): HomeLayout {
        val kept = pages.filterIndexed { i, page -> i == 0 || i == keep || page.blocks.isNotEmpty() }
        return if (kept.size == pages.size) this else copy(pages = kept)
    }

    // ------------------------------------------------------------- helpers

    private fun WidgetItem.minHeight() = (this as? WidgetItem.BuiltIn)?.kind?.minHeight ?: 60f
    private fun WidgetItem.maxHeight() = (this as? WidgetItem.BuiltIn)?.kind?.maxHeight ?: 420f

    /**
     * [slots] with [key] at [index]: straight into a free place; else the apps
     * between [index] and the nearest free place move one step towards it. Null
     * when there is no free place.
     */
    private fun placeAmong(slots: List<String?>, index: Int, key: String): List<String?>? {
        if (index !in slots.indices) return null
        val list = slots.toMutableList()
        if (list[index] != null) {
            val hole = (1 until list.size).firstNotNullOfOrNull { d ->
                when {
                    index + d < list.size && list[index + d] == null -> index + d
                    index - d >= 0 && list[index - d] == null -> index - d
                    else -> null
                }
            } ?: return null
            if (hole > index) {
                for (i in hole downTo index + 1) list[i] = list[i - 1]
            } else {
                for (i in hole until index) list[i] = list[i + 1]
            }
        }
        list[index] = key
        return list
    }

    private fun mapPages(change: (List<Block>) -> List<Block>) =
        copy(pages = pages.map { HomePage(change(it.blocks)) })

    private fun mapBlock(id: Long, change: (Block) -> Block) =
        mapPages { blocks -> blocks.map { if (it.id == id) change(it) else it } }

    private fun mapRowOf(itemId: Long, change: (WidgetRow) -> WidgetRow) = mapPages { blocks ->
        blocks.map { if (it is WidgetRow && it.items.any { item -> item.id == itemId }) change(it) else it }
    }

    private fun <T> List<T>.replace(index: Int, value: T) = toMutableList().also { it[index] = value }

    // ---------------------------------------------------------------- json

    fun toJson(): String = JSONObject().apply {
        put("version", 3)
        put("nextId", nextId)
        put("dock", JSONArray(dock.map { it ?: "" }))
        put("labels", JSONObject(labels))
        put(
            "folders",
            JSONObject().also { o ->
                folders.forEach { (key, folder) ->
                    o.put(key, JSONObject().put("name", folder.name).put("apps", JSONArray(folder.apps)))
                }
            },
        )
        put(
            "pages",
            JSONArray(
                pages.map { page ->
                    JSONObject().put("blocks", JSONArray(page.blocks.map(::blockJson)))
                },
            ),
        )
    }.toString()

    private fun blockJson(block: Block): JSONObject = when (block) {
        is WidgetRow -> JSONObject()
            .put("type", "widgets").put("id", block.id).put("gap", block.gap.toDouble())
            .put("height", block.height.toDouble()).put("padStart", block.padStart.toDouble())
            .put("padEnd", block.padEnd.toDouble()).put("spacing", block.spacing.toDouble())
            .put(
                "items",
                JSONArray(
                    block.items.map { item ->
                        when (item) {
                            is WidgetItem.BuiltIn -> JSONObject()
                                .put("type", "builtin").put("id", item.id).put("kind", item.kind.name)
                                .put("weight", item.weight.toDouble()).put("text", item.text)
                                .apply { if (item.style.isNotEmpty()) put("style", item.style) }
                                .apply { if (item.look.isNotEmpty()) put("look", item.look) }
                            is WidgetItem.Hosted -> JSONObject()
                                .put("type", "hosted").put("id", item.id).put("appWidgetId", item.appWidgetId)
                                .put("provider", item.provider).put("weight", item.weight.toDouble())
                                .put("glass", item.glass)
                        }
                    },
                ),
            )
        is AppGrid -> JSONObject()
            .put("type", "apps").put("id", block.id).put("gap", block.gap.toDouble())
            .put("apps", JSONArray(block.apps.map { it ?: "" })).put("fixed", block.fixed)
    }

    companion object {
        /** Space above the first grid of a page of apps. */
        const val APPS_PAGE_GAP = 4f

        /** Space between two rows of apps. */
        const val APP_ROW_GAP = 22f
        const val NEW_ROW_GAP = 18f

        /** Less space than this above a block that isn't the first of its page looks like a mistake. */
        const val MIN_GAP = 9f

        fun fromJson(json: String): HomeLayout? = runCatching {
            val o = JSONObject(json)
            if (o.optInt("version", 1) < 2) return@runCatching fromV1(o)
            var maxId = 0L
            fun id(v: Long) = v.also { maxId = maxOf(maxId, it) }
            val pagesJson = o.optJSONArray("pages") ?: JSONArray()
            val pages = (0 until pagesJson.length()).map { p ->
                val blocksJson = pagesJson.getJSONObject(p).optJSONArray("blocks") ?: JSONArray()
                HomePage(
                    (0 until blocksJson.length()).mapNotNull { b ->
                        val bo = blocksJson.getJSONObject(b)
                        when (bo.optString("type")) {
                            "widgets" -> {
                                val itemsJson = bo.optJSONArray("items") ?: JSONArray()
                                val items = (0 until itemsJson.length()).mapNotNull { i ->
                                    val io = itemsJson.getJSONObject(i)
                                    when (io.optString("type")) {
                                        "builtin" -> runCatching {
                                            val kind = WidgetKind.valueOf(io.getString("kind"))
                                            WidgetItem.BuiltIn(
                                                id(io.getLong("id")), kind,
                                                io.optDouble("weight", kind.width.toDouble()).toFloat(),
                                                io.optString("text", ""),
                                                io.optString("style", ""),
                                                io.optString("look", ""),
                                            )
                                        }.getOrNull()
                                        "hosted" -> WidgetItem.Hosted(
                                            id(io.getLong("id")), io.getInt("appWidgetId"), io.getString("provider"),
                                            io.optDouble("weight", 374.4).toFloat(), io.optBoolean("glass", true),
                                        )
                                        else -> null
                                    }
                                }
                                if (items.isEmpty()) null else WidgetRow(
                                    id(bo.getLong("id")), bo.optDouble("gap", 0.0).toFloat(),
                                    bo.optDouble("height", 100.0).toFloat(), items,
                                    bo.optDouble("padStart", 18.3).toFloat(), bo.optDouble("padEnd", 18.3).toFloat(),
                                    bo.optDouble("spacing", 14.6).toFloat(),
                                )
                            }
                            "apps" -> {
                                val a = bo.optJSONArray("apps") ?: JSONArray()
                                AppGrid(
                                    id(bo.getLong("id")), bo.optDouble("gap", 0.0).toFloat(),
                                    (0 until a.length()).map { a.optString(it, "").ifEmpty { null } },
                                    bo.optBoolean("fixed", false),
                                )
                            }
                            else -> null
                        }
                    },
                )
            }.ifEmpty { listOf(HomePage(emptyList())) }
            val folders = folders(o.optJSONObject("folders"))
            folders.keys.forEach { key -> key.removePrefix(FOLDER_PREFIX).toLongOrNull()?.let(::id) }
            val layout = HomeLayout(
                pages = pages,
                dock = slots(o.optJSONArray("dock"), DOCK_COUNT),
                labels = labels(o.optJSONObject("labels")),
                nextId = maxOf(o.optLong("nextId", 1), maxId + 1),
                folders = folders,
            ).withTidyFolders()
            // before version 3 the drawer button was fixed after the 3 places of the dock
            if (o.optInt("version", 1) < 3) layout.withDrawerButtonAfterDock() else layout
        }.getOrNull()

        private fun slots(a: JSONArray?, count: Int): List<String?> =
            List(count) { i -> a?.optString(i, "")?.ifEmpty { null } }

        private fun labels(o: JSONObject?): Map<String, String> =
            o?.keys()?.asSequence()?.associateWith { o.getString(it) }.orEmpty()

        private fun folders(o: JSONObject?): Map<String, Folder> =
            o?.keys()?.asSequence()?.filter(::isFolderKey)?.associateWith { key ->
                val f = o.getJSONObject(key)
                val apps = f.optJSONArray("apps") ?: JSONArray()
                Folder(
                    f.optString("name", "Pasta"),
                    (0 until apps.length()).mapNotNull { apps.optString(it, "").ifEmpty { null } }.filter { !isFolderKey(it) },
                )
            }.orEmpty()

        /** The first layout format: 8 favorites under fixed widgets, a dock and pages of apps. */
        private fun fromV1(o: JSONObject): HomeLayout {
            val pagesJson = o.optJSONArray("pages") ?: JSONArray()
            val appPages = (0 until pagesJson.length()).map { p ->
                val a = pagesJson.getJSONArray(p)
                (0 until a.length()).map { a.getString(it) }
            }.filter { it.isNotEmpty() }
            return build(
                favorites = slots(o.optJSONArray("favorites"), FAVORITE_COUNT),
                dock = slots(o.optJSONArray("dock"), DOCK_COUNT),
                appPages = appPages,
                labels = labels(o.optJSONObject("labels")),
            )
        }

        /** The home screen of the reference picture, with these apps. */
        fun build(
            favorites: List<String?>,
            dock: List<String?>,
            appPages: List<List<String>>,
            labels: Map<String, String>,
        ): HomeLayout {
            var id = 1L
            fun next() = id++
            val main = HomePage(
                listOf(
                    WidgetRow(
                        next(), 0f, 206.7f,
                        listOf(WidgetItem.BuiltIn(next(), WidgetKind.Clock), WidgetItem.BuiltIn(next(), WidgetKind.Weather)),
                    ),
                    WidgetRow(
                        next(), 23.7f, 146f,
                        listOf(WidgetItem.BuiltIn(next(), WidgetKind.Battery), WidgetItem.BuiltIn(next(), WidgetKind.Media)),
                        padStart = 19.5f, padEnd = 17.5f, spacing = 13.5f,
                    ),
                    WidgetRow(next(), 25.8f, 53.8f, listOf(WidgetItem.BuiltIn(next(), WidgetKind.Search))),
                    AppGrid(next(), 29.8f, favorites, fixed = true),
                ),
            )
            val pages = listOf(main) + appPages.map { HomePage(listOf(AppGrid(next(), APPS_PAGE_GAP, it))) }
            val slots = (dock + List(DOCK_COUNT) { null }).take(DOCK_COUNT)
            return HomeLayout(pages = pages, dock = slots, labels = labels, nextId = id).withDrawerButtonAfterDock()
        }
    }
}

class LayoutStore(context: Context) {
    private val prefs = context.getSharedPreferences("home_layout", Context.MODE_PRIVATE)
    private val _layout = MutableStateFlow(prefs.getString("layout", null)?.let(HomeLayout::fromJson))

    /** null until the first layout has been built. */
    val layout: StateFlow<HomeLayout?> = _layout.asStateFlow()

    fun save(layout: HomeLayout) {
        _layout.value = layout
        prefs.edit().putString("layout", layout.toJson()).apply()
    }

    fun update(change: (HomeLayout) -> HomeLayout) {
        val current = _layout.value ?: return
        val next = change(current)
        if (next != current) save(next)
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
        return HomeLayout.build(
            favorites = favorites.map { it?.key },
            dock = dock.map { it?.key },
            appPages = rest.chunked(PAGE_SIZE).take(2),
            labels = labels,
        )
    }
}
