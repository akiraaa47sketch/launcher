package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.PressInteraction
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import io.github.akiraaa47sketch.launcher.ui.glass.GlassPositions
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import io.github.akiraaa47sketch.launcher.data.AppInfo
import io.github.akiraaa47sketch.launcher.data.BadgeStyle
import io.github.akiraaa47sketch.launcher.data.Folder
import io.github.akiraaa47sketch.launcher.data.LocalIconSource
import io.github.akiraaa47sketch.launcher.ui.drag.AppDragSource
import io.github.akiraaa47sketch.launcher.ui.drag.DragStart
import io.github.akiraaa47sketch.launcher.ui.drag.pressAndDrag
import io.github.akiraaa47sketch.launcher.ui.glass.GlassBox
import io.github.akiraaa47sketch.launcher.ui.glass.GlassShape
import io.github.akiraaa47sketch.launcher.ui.glass.GlassStyle
import io.github.akiraaa47sketch.launcher.ui.icons.Glyph
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.dots
import io.github.akiraaa47sketch.launcher.ui.icons.Glyphs.plus
import io.github.akiraaa47sketch.launcher.ui.theme.LabelShadow
import io.github.akiraaa47sketch.launcher.ui.theme.LocalTheme
import io.github.akiraaa47sketch.launcher.ui.theme.textStyle
import androidx.compose.ui.text.font.FontWeight
import android.graphics.Rect as AndroidRect
import kotlin.math.roundToInt

/** Changes whenever installed apps change, so icons are reloaded. */
val LocalIconVersion = compositionLocalOf { 0 }

/** The folders of the home screen, by key, for their icons. */
val LocalFolders = compositionLocalOf { emptyMap<String, Folder>() }

/** How many notifications each app has (by package) and how that is shown on the icons. */
@Immutable
class Badges(val counts: Map<String, Int> = emptyMap(), val style: BadgeStyle = BadgeStyle.Off) {
    /** The notifications of an app, or of all the apps of a folder. */
    fun of(app: AppInfo, folders: Map<String, Folder>): Int {
        if (style == BadgeStyle.Off || counts.isEmpty()) return 0
        if (!app.isFolder) return counts[app.packageName] ?: 0
        val packages = folders[app.key]?.apps.orEmpty().map { it.substringBefore('/') }.distinct()
        return packages.sumOf { counts[it] ?: 0 }
    }
}

val LocalBadges = compositionLocalOf { Badges() }

/** The red of the marks of notifications. */
private val BadgeRed = Color(0xFFFF3B30)

/** Going down when touched: quick, so the touch feels answered at once. */
private val PressDown = tween<Float>(durationMillis = 90, easing = FastOutSlowInEasing)

/** Coming back up: a soft spring with a hint of overshoot, as on the iPhone. */
private val PressBack = spring<Float>(dampingRatio = 0.62f, stiffness = 420f, visibilityThreshold = 0.0005f)

/** ...and with a bounce, for the widgets. */
private val PressBounce = spring<Float>(dampingRatio = 0.42f, stiffness = 520f, visibilityThreshold = 0.0005f)

/**
 * Shrinks a little while pressed; long press optional. With [bounce] it springs
 * back with a little bounce, the glass inside following it (for the widgets).
 *
 * A quick tap still shows the whole press: the press goes all the way down before
 * it comes back (in a list the press is only told when the finger lifts, and
 * would otherwise barely show).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pressable(
    onLongClick: (() -> Unit)? = null,
    pressedScale: Float = 0.94f,
    bounce: Boolean = false,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(interaction, pressedScale, bounce) {
        val scope = this
        var down: Job? = null
        interaction.interactions.collect { i ->
            when (i) {
                is PressInteraction.Press -> down = scope.launch { scale.animateTo(pressedScale, PressDown) }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val pressing = down
                    scope.launch {
                        pressing?.join()
                        scale.animateTo(1f, if (bounce) PressBounce else PressBack)
                    }
                }
            }
        }
    }
    if (bounce) {
        LaunchedEffect(Unit) {
            snapshotFlow { scale.value }.collect {
                GlassPositions.refresh()
                withFrameNanos { }
                GlassPositions.refresh()
            }
        }
    }
    return this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            onLongClick = onLongClick,
            onClick = onClick,
        )
}

@Composable
fun AppIconImage(app: AppInfo, size: Dp, modifier: Modifier = Modifier, colorFilter: ColorFilter? = null) {
    when {
        app.isDrawerButton -> DrawerButtonIcon(size, modifier)
        app.isFolder -> FolderIcon(app.key, size, modifier)
        else -> KeyIconImage(app.key, size, modifier, app.label, colorFilter)
    }
}

/** The icon of the app with this key. */
@Composable
fun KeyIconImage(
    key: String,
    size: Dp,
    modifier: Modifier = Modifier,
    description: String? = null,
    colorFilter: ColorFilter? = null,
) {
    val source = LocalIconSource.current
    val version = LocalIconVersion.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    val icon: ImageBitmap? by produceState(source.cached(key, px), key, px, version, source) {
        value = source.load(key, px) ?: value
    }
    Box(modifier.size(size)) {
        icon?.let { Image(it, contentDescription = description, modifier = Modifier.fillMaxSize(), colorFilter = colorFilter) }
    }
}

/** A folder: its apps, small, two by two (up to four) or three by three (the first nine). */
@Composable
fun FolderIcon(key: String, size: Dp, modifier: Modifier = Modifier) {
    val apps = LocalFolders.current[key]?.apps.orEmpty()
    // up to four apps big, two by two; more, small, three by three
    val across = if (apps.size <= 4) 2 else 3
    val shown = apps.take(across * across)
    val grid = size * 0.86f
    val cell = grid * if (across == 2) 0.44f else 0.29f
    val step = (grid - cell) / (across - 1)
    // the rows in the middle (two apps: side by side, halfway down)
    val rows = (shown.size + across - 1) / across
    val top = (grid - cell - step * (rows - 1).coerceAtLeast(0)) / 2f
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(Modifier.size(grid)) {
            shown.forEachIndexed { i, app ->
                KeyIconImage(app, cell, Modifier.offset(x = step * (i % across), y = top + step * (i / across)))
            }
        }
    }
}

/** The dots of the drawer button, as big as an app icon of [size] looks. */
@Composable
fun DrawerButtonIcon(size: Dp, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Glyph(Modifier.size(size * 0.64f)) { dots(theme.lavender.copy(alpha = 0.92f)) }
    }
}

@Composable
fun PackageIconImage(packageName: String, size: Dp, modifier: Modifier = Modifier, colorFilter: ColorFilter? = null) {
    val source = LocalIconSource.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    var icon by remember(packageName, px, source) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(packageName, px, source) { icon = source.loadLogo(packageName, px) }
    Box(modifier.size(size)) {
        icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), colorFilter = colorFilter) }
    }
}

/** A thick glass squircle holding something (an app icon, the drawer dots…). */
@Composable
fun GlassTile(
    size: Dp,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    /** Moving on after the long press carries the tile away (see [pressAndDrag]). */
    onDragStart: ((DragStart) -> Unit)? = null,
    /** Notifications of the app: a mark at the corner (see [LocalBadges]). */
    badge: Int = 0,
    /** An app is held over it: it opens up into a folder. */
    folding: Boolean = false,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val press = if (onDragStart != null) {
        Modifier.pressAndDrag(onClick = onClick, onLongClick = onLongClick ?: {}, onDragStart = onDragStart)
    } else {
        Modifier.pressable(onLongClick = onLongClick, pressedScale = 0.9f, onClick = onClick)
    }
    val fold by animateFloatAsState(
        if (folding) 1f else 0f,
        spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "fold",
    )
    Box(modifier.size(size).then(press), contentAlignment = Alignment.Center) {
        if (fold > 0.01f) {
            val theme = LocalTheme.current
            Box(
                Modifier
                    .requiredSize(size * 1.18f)
                    .graphicsLayer {
                        val s = 0.85f + 0.15f * fold
                        scaleX = s
                        scaleY = s
                        alpha = fold.coerceIn(0f, 1f)
                    }
                    .background(theme.textPrimary.copy(alpha = 0.22f), RoundedCornerShape(size * 0.36f)),
            )
        }
        GlassBox(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1f - 0.1f * fold
                    scaleX = s
                    scaleY = s
                },
            shape = GlassShape(size * TILE_CORNER),
            style = GlassStyle.Tile,
            contentAlignment = Alignment.Center,
            // an icon is one bitmap: cheaper drawn again than kept in a layer of its own
            layer = false,
            content = content,
        )
        NotificationBadge(badge, size)
    }
}

/** The mark of an app with notifications: a red dot, or the number in a red pill. It pops in and out. */
@Composable
private fun BoxScope.NotificationBadge(count: Int, tile: Dp) {
    val style = LocalBadges.current.style
    // the last number stays while the mark shrinks away
    val last = remember { intArrayOf(0) }
    if (count > 0) last[0] = count
    val shown by animateFloatAsState(
        if (count > 0 && style != BadgeStyle.Off) 1f else 0f,
        spring(dampingRatio = 0.5f, stiffness = 480f),
        label = "badge",
    )
    if (shown <= 0.01f || last[0] == 0) return
    val dot = style != BadgeStyle.Count
    val height = if (dot) tile * 0.24f else tile * 0.33f
    val text = if (last[0] > 99) "99+" else last[0].toString()
    val fontSize = with(LocalDensity.current) { (height * 0.62f).toSp() }
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .offset(x = height * 0.3f, y = -height * 0.3f)
            .graphicsLayer {
                scaleX = shown
                scaleY = shown
                alpha = shown.coerceIn(0f, 1f)
            }
            .height(height)
            .widthIn(min = height)
            .background(BadgeRed, CircleShape)
            .semantics { contentDescription = if (last[0] == 1) "1 notificação" else "${last[0]} notificações" },
        contentAlignment = Alignment.Center,
    ) {
        if (!dot) {
            BasicText(
                text,
                style = textStyle(fontSize, Color.White, FontWeight.SemiBold),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = height * 0.26f),
            )
        }
    }
}

/** How round the glass tiles of the apps are: radius / side (before the corner setting). */
const val TILE_CORNER = 0.31f

/** App icon in a glass tile, with its name below. */
@Composable
fun AppTile(
    app: AppInfo?,
    label: String?,
    tileSize: Dp,
    labelSize: TextUnit,
    labelBaseline: Dp,
    labelHeight: Dp,
    onClick: (AndroidRect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    /** Size of the icon, as a fraction of the tile. */
    iconScale: Float = 0.8f,
    /** Long press and move: the app is carried away. */
    dragSource: AppDragSource? = null,
    /** For the glass tile alone (without the name). */
    tileModifier: Modifier = Modifier,
    /** An app is held over this one: they would make a folder. */
    folding: Boolean = false,
) {
    // the layout coordinates, kept without causing recompositions; read when tapped
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val theme = LocalTheme.current
    val badge = app?.let { LocalBadges.current.of(it, LocalFolders.current) } ?: 0
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        GlassTile(
            size = tileSize,
            modifier = tileModifier.onPlaced { place[0] = it },
            onLongClick = onLongClick,
            badge = badge,
            folding = folding,
            onDragStart = if (app != null && dragSource != null) {
                { start -> dragSource.start(app, start) }
            } else {
                null
            },
            onClick = {
                val r = place[0]?.takeIf { it.isAttached }?.boundsInWindow()
                onClick(r?.let { AndroidRect(it.left.roundToInt(), it.top.roundToInt(), it.right.roundToInt(), it.bottom.roundToInt()) })
            },
        ) {
            if (app != null) {
                AppIconImage(app, tileSize * iconScale)
            } else {
                Glyph(Modifier.size(tileSize * 0.34f)) { plus(theme.icon.copy(alpha = 0.55f)) }
            }
        }
        if (showLabel) {
            Box(Modifier.fillMaxWidth().height(labelHeight)) {
                if (label != null) {
                    BasicText(
                        text = label,
                        style = textStyle(labelSize, theme.textPrimary, FontWeight.Normal, LabelShadow)
                            .copy(textAlign = TextAlign.Center),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .paddingFromBaseline(top = labelBaseline)
                            .padding(horizontal = tileSize * 0.04f),
                    )
                }
            }
        }
    }
}
