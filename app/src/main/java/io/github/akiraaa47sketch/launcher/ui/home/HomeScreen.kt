package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.CalendarState
import io.github.akiraaa47sketch.launcher.data.MediaState
import io.github.akiraaa47sketch.launcher.data.Slot
import io.github.akiraaa47sketch.launcher.data.Weather
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.dots
import io.github.akiraaa47sketch.launcher.ui.theme.Palette
import io.github.akiraaa47sketch.launcher.ui.theme.textSize
import kotlin.math.min
import android.graphics.Rect as AndroidRect

/** The apps of the home screen, resolved from the saved layout. */
@Immutable
data class HomeApps(
    val favorites: List<AppInfo?> = List(8) { null },
    val dock: List<AppInfo?> = List(3) { null },
    val pages: List<List<AppInfo>> = emptyList(),
    val labels: Map<String, String> = emptyMap(),
) {
    fun label(app: AppInfo) = labels[app.key] ?: app.label
}

/** Everything the home screen can ask for. */
interface HomeActions {
    fun openApp(app: AppInfo, bounds: AndroidRect?) {}
    fun appMenu(app: AppInfo?, slot: Slot) {}
    fun emptySlot(slot: Slot) {}
    fun openDrawer() {}
    fun openSearch() {}
    fun openVoice() {}
    fun openLens() {}
    fun openClock() {}
    fun openCalendar() {}
    fun weatherClick() {}
    fun openBattery() {}
    fun mediaPlayPause() {}
    fun mediaNext() {}
    fun mediaPrevious() {}
    fun mediaShuffle() {}
    fun mediaOutput() {}
    fun mediaOpen() {}
    fun mediaGrantAccess() {}
    fun homeMenu() {}
    fun swipeDown() {}
}

// Reference geometry (dp of a 411 x 914 dp phone).
private const val REF_WIDTH = 411f
private const val REF_CONTENT_HEIGHT = 914f - 46f - 24f
private const val GRID_MARGIN = 8.9f
private const val TILE = 64f
private const val LABEL_AREA = 24f
private const val ROW_PITCH = 110f

/** x of the center of grid column [i] (reference dp, from the screen's left). */
private fun columnCenter(i: Int) = GRID_MARGIN + (i + 0.5f) * (REF_WIDTH - 2 * GRID_MARGIN) / 4f

@Composable
fun HomeScreen(
    apps: HomeApps,
    now: Long,
    is24h: Boolean,
    calendar: CalendarState,
    weather: Weather?,
    battery: BatteryInfo,
    media: MediaState,
    mediaSourceLabel: String?,
    pagerState: PagerState,
    topInset: Dp,
    bottomInset: Dp,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    liveProgress: Boolean = true,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val ux = maxWidth.value / REF_WIDTH
        val uy = min(ux, (maxHeight - topInset - bottomInset).value / REF_CONTENT_HEIGHT)
        val metrics = Metrics(ux, uy)
        val currentActions by rememberUpdatedState(actions)
        CompositionLocalProvider(LocalMetrics provides metrics) {
            Column(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onLongPress = { currentActions.homeMenu() })
                    }
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                val threshold = 56.dp.toPx()
                                if (total < -threshold) currentActions.openDrawer()
                                else if (total > threshold) currentActions.swipeDown()
                            },
                            onVerticalDrag = { _, amount -> total += amount },
                        )
                    },
            ) {
                val topGap = max(topInset + metrics.y(14f), metrics.y(61.6f))
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    beyondViewportPageCount = 1,
                ) { page ->
                    if (page == 0) {
                        MainPage(
                            apps, now, is24h, calendar, weather, battery, media, mediaSourceLabel,
                            topGap, liveProgress, actions,
                        )
                    } else {
                        AppsPage(apps, page - 1, topGap, actions)
                    }
                }
                PageDots(
                    count = pagerState.pageCount,
                    current = pagerState.currentPage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.y(14f)),
                )
                Spacer(Modifier.height(metrics.y(20.4f)))
                Dock(apps, actions)
                Spacer(Modifier.height(max(bottomInset, 8.dp) + metrics.y(0.5f)))
            }
        }
    }
}

@Composable
private fun MainPage(
    apps: HomeApps,
    now: Long,
    is24h: Boolean,
    calendar: CalendarState,
    weather: Weather?,
    battery: BatteryInfo,
    media: MediaState,
    mediaSourceLabel: String?,
    topGap: Dp,
    liveProgress: Boolean,
    actions: HomeActions,
) {
    val m = LocalMetrics.current
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(topGap))
        Row(
            Modifier
                .padding(horizontal = m.x(18.3f))
                .fillMaxWidth()
                .height(m.y(206.7f)),
        ) {
            ClockWidget(
                now = now, is24h = is24h, calendar = calendar,
                onClock = actions::openClock, onCalendar = actions::openCalendar,
                modifier = Modifier
                    .width(m.x(200.7f))
                    .fillMaxHeight(),
            )
            Spacer(Modifier.width(m.x(14.6f)))
            WeatherWidget(
                weather = weather, onClick = actions::weatherClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        Spacer(Modifier.height(m.y(23.7f)))
        Row(
            Modifier
                .padding(start = m.x(19.5f), end = m.x(17.5f))
                .fillMaxWidth()
                .height(m.y(146f)),
        ) {
            BatteryWidget(
                battery = battery, onClick = actions::openBattery,
                modifier = Modifier
                    .width(m.x(122.2f))
                    .fillMaxHeight(),
            )
            Spacer(Modifier.width(m.x(13.5f)))
            MediaWidget(
                media = media,
                sourceLabel = mediaSourceLabel,
                liveProgress = liveProgress,
                onPlayPause = actions::mediaPlayPause,
                onNext = actions::mediaNext,
                onPrevious = actions::mediaPrevious,
                onShuffle = actions::mediaShuffle,
                onOutput = actions::mediaOutput,
                onOpen = actions::mediaOpen,
                onGrantAccess = actions::mediaGrantAccess,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        Spacer(Modifier.height(m.y(25.8f)))
        SearchBar(
            onSearch = actions::openSearch,
            onVoice = actions::openVoice,
            onLens = actions::openLens,
            modifier = Modifier
                .padding(horizontal = m.x(18.3f))
                .fillMaxWidth()
                .height(m.y(53.8f)),
        )
        Spacer(Modifier.height(m.y(29.8f)))
        for (row in 0..1) {
            if (row > 0) Spacer(Modifier.height(m.y(ROW_PITCH - TILE - LABEL_AREA)))
            AppRow((0..3).map { col -> row * 4 + col }) { index ->
                val app = apps.favorites.getOrNull(index)
                val slot = Slot.Favorite(index)
                HomeAppTile(app, app?.let(apps::label), slot, actions)
            }
        }
    }
}

@Composable
private fun AppsPage(apps: HomeApps, pageIndex: Int, topGap: Dp, actions: HomeActions) {
    val m = LocalMetrics.current
    val list = apps.pages.getOrNull(pageIndex).orEmpty()
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(topGap + m.y(4f)))
        list.chunked(4).forEachIndexed { row, items ->
            if (row > 0) Spacer(Modifier.height(m.y(ROW_PITCH - TILE - LABEL_AREA)))
            AppRow(items.indices.toList()) { col ->
                val app = items[col]
                HomeAppTile(app, apps.label(app), Slot.Page(pageIndex, row * 4 + col), actions)
            }
        }
    }
}

@Composable
private fun AppRow(indices: List<Int>, item: @Composable (Int) -> Unit) {
    val m = LocalMetrics.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = m.x(GRID_MARGIN)),
    ) {
        for (i in 0 until 4) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                if (i < indices.size) item(indices[i])
            }
        }
    }
}

@Composable
private fun HomeAppTile(app: AppInfo?, label: String?, slot: Slot, actions: HomeActions) {
    val m = LocalMetrics.current
    AppTile(
        app = app,
        label = label,
        tileSize = m.s(TILE),
        labelSize = m.s(11.3f).textSize(),
        labelBaseline = m.y(13.8f),
        labelHeight = m.y(LABEL_AREA),
        onClick = { bounds -> if (app != null) actions.openApp(app, bounds) else actions.emptySlot(slot) },
        onLongClick = { actions.appMenu(app, slot) },
    )
}

@Composable
private fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val m = LocalMetrics.current
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(m.s(7.2f), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (count > 1) {
            repeat(count) { i ->
                val color by animateColorAsState(
                    if (i == current) Palette.TextPrimary else Palette.TextPrimary.copy(alpha = 0.2f),
                    label = "dot",
                )
                Box(
                    Modifier
                        .size(m.s(7.2f))
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun Dock(apps: HomeApps, actions: HomeActions) {
    val m = LocalMetrics.current
    val dockStart = 14.7f
    GlassBox(
        modifier = Modifier
            .padding(start = m.x(dockStart), end = m.x(15f))
            .fillMaxWidth()
            .height(m.y(90f)),
        shape = GlassShape(m.s(30f)),
        style = GlassStyle.Dock,
        contentAlignment = Alignment.CenterStart,
    ) {
        val tile = m.s(58f)
        for (i in 0..3) {
            val center = m.x(columnCenter(i) - dockStart)
            Box(Modifier.offset(x = center - tile / 2)) {
                if (i < 3) {
                    val app = apps.dock.getOrNull(i)
                    val slot = Slot.Dock(i)
                    AppTile(
                        app = app, label = null, tileSize = tile,
                        labelSize = m.s(12f).textSize(), labelBaseline = 0.dp, labelHeight = 0.dp,
                        onClick = { bounds -> if (app != null) actions.openApp(app, bounds) else actions.emptySlot(slot) },
                        onLongClick = { actions.appMenu(app, slot) },
                        showLabel = false,
                        iconScale = 0.94f,
                    )
                } else {
                    GlassTile(size = tile, onClick = actions::openDrawer) {
                        Glyph(Modifier.size(tile * 0.6f)) { dots(Palette.Lavender.copy(alpha = 0.92f)) }
                    }
                }
            }
        }
    }
}
