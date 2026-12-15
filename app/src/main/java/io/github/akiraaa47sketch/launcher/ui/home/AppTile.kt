package io.github.akiraaa47sketch.launcher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import io.github.akiraaa47sketch.launcher.data.AppInfo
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

/**
 * Shrinks a little while pressed; long press optional. With [bounce] it springs
 * back with a little bounce, the glass inside following it (for the widgets).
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
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = when {
            !bounce -> spring()
            pressed -> spring(stiffness = 1400f)
            else -> spring(dampingRatio = 0.42f, stiffness = 520f)
        },
        label = "press",
    )
    if (bounce) {
        LaunchedEffect(Unit) {
            snapshotFlow { scale }.collect {
                GlassPositions.refresh()
                withFrameNanos { }
                GlassPositions.refresh()
            }
        }
    }
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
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
    if (app.isDrawerButton) {
        DrawerButtonIcon(size, modifier)
        return
    }
    val source = LocalIconSource.current
    val version = LocalIconVersion.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    val icon: ImageBitmap? by produceState(source.cached(app.key, px), app.key, px, version, source) {
        value = source.load(app.key, px) ?: value
    }
    Box(modifier.size(size)) {
        icon?.let { Image(it, contentDescription = app.label, modifier = Modifier.fillMaxSize(), colorFilter = colorFilter) }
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
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    GlassBox(
        modifier = modifier
            .size(size)
            .then(
                if (onDragStart != null) {
                    Modifier.pressAndDrag(onClick = onClick, onLongClick = onLongClick ?: {}, onDragStart = onDragStart)
                } else {
                    Modifier.pressable(onLongClick = onLongClick, pressedScale = 0.9f, onClick = onClick)
                },
            ),
        shape = GlassShape(size * 0.31f),
        style = GlassStyle.Tile,
        contentAlignment = Alignment.Center,
        // an icon is one bitmap: cheaper drawn again than kept in a layer of its own
        layer = false,
        content = content,
    )
}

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
) {
    // the layout coordinates, kept without causing recompositions; read when tapped
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val theme = LocalTheme.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        GlassTile(
            size = tileSize,
            modifier = tileModifier.onPlaced { place[0] = it },
            onLongClick = onLongClick,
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
