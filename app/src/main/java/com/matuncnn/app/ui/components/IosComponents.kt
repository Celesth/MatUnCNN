package com.matuncnn.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * BitChord's Apple Music-inspired UIKit-style building blocks, built with
 * Compose foundation + Material 3. The visual rules are deliberately strict:
 *
 * - black / white palette, with `surfaceVariant` grouped cards
 * - 14dp inset grouped cards, uppercase section headers, plain glyphs
 * - squircle pill buttons and segmented controls
 * - the wide iOS switch with its own green track
 * - a floating frosted pill bottom navigation bar
 */

val GroupShape = RoundedCornerShape(14.dp)
val GroupInset = 16.dp
val RowInset = 16.dp
val IconSize = 22.dp
val IconGap = 14.dp
val TextInset = RowInset + IconSize + IconGap

/** A superellipse capsule, BitChord's Liquid Glass pill silhouette. */
class SquirclePillShape(private val exponent: Float = 2.1f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val r = min(size.width, size.height) / 2f
        if (r <= 0f) return Outline.Rectangle(size.toRect())
        val w = size.width
        val h = size.height
        val path = Path()
        val power = 2.0 / exponent.toDouble()
        val steps = 24
        val quarter = PI / 2.0

        path.moveTo(r, 0f)
        path.lineTo(w - r, 0f)
        for (i in 1..steps) {
            val t = quarter * i / steps
            val x = sin(t).pow(power).toFloat()
            val y = cos(t).pow(power).toFloat()
            path.lineTo((w - r) + r * x, r - r * y)
        }
        path.lineTo(w, h - r)
        for (i in 1..steps) {
            val t = quarter * i / steps
            val x = cos(t).pow(power).toFloat()
            val y = sin(t).pow(power).toFloat()
            path.lineTo((w - r) + r * x, (h - r) + r * y)
        }
        path.lineTo(r, h)
        for (i in 1..steps) {
            val t = quarter * i / steps
            val x = sin(t).pow(power).toFloat()
            val y = cos(t).pow(power).toFloat()
            path.lineTo(r - r * x, (h - r) + r * y)
        }
        path.lineTo(0f, r)
        for (i in 1..steps) {
            val t = quarter * i / steps
            val x = cos(t).pow(power).toFloat()
            val y = sin(t).pow(power).toFloat()
            path.lineTo(r - r * x, r - r * y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

@Composable
fun IosLargeTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun IosSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(Locale.ROOT),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) trailing()
    }
}

/** Inset grouped settings card: flat `surfaceVariant`, 14dp rounded corners. */
@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    shape: Shape = GroupShape,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        content = content,
    )
}

/**
 * Plain monochrome glyph. BitChord settings never use coloured icon tiles, so
 * this keeps the caller's layout footprint but draws the icon onBackground.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun IosIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 30.dp,
    iconSize: Dp = 17.dp,
    contentDescription: String? = null,
) {
    Box(modifier = modifier.size(badgeSize), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
fun IosDivider(startIndent: Dp = TextInset) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startIndent),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline,
    )
}

@Composable
fun IosPill(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Box(
        modifier = modifier
            .clip(SquirclePillShape())
            .background(container)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = content,
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = content,
                maxLines = 1,
            )
        }
    }
}

/**
 * BitChord's iOS switch: a wide capsule track that is iOS green when on, and a
 * white thumb that stretches toward where it is travelling while pressed.
 * Takes the same slot as a Material switch without dragging Material purple
 * into the black-and-white UI.
 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val position by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 700f),
        label = "iosSwitchThumb",
    )
    val stretch by animateFloatAsState(
        targetValue = if (pressed) 1.16f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 900f),
        label = "iosSwitchStretch",
    )
    val track by animateColorAsState(
        targetValue = when {
            checked && dark -> Color(0xFF30D158)
            checked -> Color(0xFF34C759)
            else -> Color(0xFF8E8E93).copy(alpha = if (dark) 0.36f else 0.24f)
        },
        label = "iosSwitchTrack",
    )
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val density = LocalDensity.current
    val travelPx = with(density) { (TrackWidth - ThumbWidth - ThumbPadding - ThumbPadding).roundToPx() }
    val paddingPx = with(density) { ThumbPadding.roundToPx() }

    val callback = onCheckedChange
    Box(
        modifier = modifier
            .size(width = TrackWidth, height = TrackHeight)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .then(
                if (callback != null) {
                    Modifier.toggleable(
                        value = checked,
                        enabled = enabled,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Switch,
                        onValueChange = { callback(it) },
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = TrackWidth, height = TrackHeight)
                .clip(CircleShape)
                .background(track),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset {
                        val x = paddingPx + (travelPx * position).roundToInt()
                        IntOffset(if (ltr) x else -x, 0)
                    }
                    .size(width = ThumbWidth, height = ThumbHeight)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(
                            pivotFractionX = if (checked == ltr) 1f else 0f,
                            pivotFractionY = 0.5f,
                        )
                        scaleX = stretch
                    }
                    .shadow(2.dp, CircleShape)
                    .background(Color.White, CircleShape),
            )
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun IosToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .heightIn(min = 52.dp)
            .padding(horizontal = RowInset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(IconSize),
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.45f),
            )
            Spacer(Modifier.width(IconGap))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.45f),
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        IosSwitch(
            checked = checked,
            onCheckedChange = if (enabled) onCheckedChange else null,
            enabled = enabled,
        )
    }
}

enum class IosButtonStyle { Primary, Tonal, Outline, Destructive }

/** Squircle pill button using BitChord's black / white primary inversion. */
@Composable
fun IosButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    style: IosButtonStyle = IosButtonStyle.Primary,
    height: Dp = 50.dp,
) {
    val shape = remember { SquirclePillShape() }
    val padding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)

    when (style) {
        IosButtonStyle.Primary -> Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(height),
            shape = shape,
            contentPadding = padding,
        ) {
            IosButtonContent(text = text, icon = icon)
        }

        IosButtonStyle.Tonal -> FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(height),
            shape = shape,
            contentPadding = padding,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                contentColor = MaterialTheme.colorScheme.onBackground,
            ),
        ) {
            IosButtonContent(text = text, icon = icon)
        }

        IosButtonStyle.Outline -> OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(height),
            shape = shape,
            contentPadding = padding,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            IosButtonContent(text = text, icon = icon)
        }

        IosButtonStyle.Destructive -> Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(height),
            shape = shape,
            contentPadding = padding,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                contentColor = MaterialTheme.colorScheme.error,
            ),
        ) {
            IosButtonContent(text = text, icon = icon)
        }
    }
}

@Composable
private fun IosButtonContent(text: String, icon: ImageVector?) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Apple's segmented control as BitChord draws it: a squircle grey track with a
 * sliding squircle pill for the selected segment (white on light, lifted grey
 * on dark).
 */
@Composable
fun PillSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (options.isEmpty()) return
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val trackColor = Color(0xFF767680).copy(alpha = if (light) 0.12f else 0.24f)
    val pillColor = if (light) Color.White else Color(0xFF636366)
    val labelColor = if (light) Color.Black else Color.White
    val selected = selectedIndex.coerceIn(0, options.lastIndex)
    val inset = 4.dp
    val segmentHeight = 34.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(SquirclePillShape())
            .background(trackColor),
    ) {
        val segmentWidth = ((maxWidth - inset - inset) / options.size.toFloat()).coerceAtLeast(0.dp)
        val pillOffset by animateDpAsState(
            targetValue = inset + segmentWidth * selected.toFloat(),
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
            label = "segmentOffset",
        )
        Box(
            modifier = Modifier
                .offset(x = pillOffset, y = inset)
                .width(segmentWidth)
                .height(segmentHeight)
                .clip(SquirclePillShape())
                .background(pillColor),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(inset),
        ) {
            options.forEachIndexed { index, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(segmentHeight)
                        .clip(SquirclePillShape())
                        .clickable(enabled = enabled) {
                            if (index != selected) onSelect(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = labelColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    PillSegmentedControl(
        options = options,
        selectedIndex = selectedIndex,
        onSelect = onSelected,
        modifier = modifier,
    )
}

/** One segment of BitChord's scrollable pill tab strip (used on Settings). */
@Composable
fun IosTabPill(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val selectedPill = if (light) Color.White else Color(0xFF636366)
    val content = if (selected) {
        if (light) Color.Black else Color.White
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier
            .clip(SquirclePillShape())
            .clickable(onClick = onClick),
        shape = SquirclePillShape(),
        color = if (selected) selectedPill else Color.Transparent,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = content)
            Spacer(Modifier.width(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                maxLines = 1,
            )
        }
    }
}

data class PillNavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/**
 * How much bottom room a scrolling page needs so its last row can clear the
 * floating glass dock (the pill plus the navigation-bar gesture area under it).
 */
@Composable
fun floatingBottomBarClearance(): Dp {
    val navigationBarInset = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    return navigationBarInset + 96.dp
}

/**
 * Floating liquid-glass pill bottom navigation, the transport/tab shape
 * BitChord uses for its root navigation. The whole bottom dock — including
 * the phone's navigation-bar gesture area — blurs the app content behind it
 * with Haze, fading in softly above the pill so there is no hard cut line.
 * The pill itself adds the translucent wash, sheen, shadow and bright rim.
 * Android 12+ gets the true RenderEffect
 * blur where available; older devices fall back to a translucent scrim so
 * the bar stays readable.
 */
@Composable
fun FloatingPillBottomBar(
    items: List<PillNavItem>,
    currentRoute: String?,
    onSelect: (PillNavItem) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = remember { SquirclePillShape() }
    val selectedPill = Color.White.copy(alpha = if (dark) 0.16f else 0.55f)
    val pillFill = if (dark) {
        Color(0xFF1C1C1E).copy(alpha = 0.50f)
    } else {
        Color.White.copy(alpha = 0.54f)
    }

    val dockStyle = remember(dark) {
        HazeStyle(
            backgroundColor = if (dark) Color.Black else Color.White,
            tints = listOf(
                HazeTint(
                    if (dark) Color(0xFF1C1C1E).copy(alpha = 0.30f)
                    else Color.White.copy(alpha = 0.26f)
                )
            ),
            blurRadius = 28.dp,
            noiseFactor = 0.05f,
            fallbackTint = HazeTint(
                if (dark) Color(0xFF0D0D0F).copy(alpha = 0.90f)
                else Color.White.copy(alpha = 0.90f)
            ),
        )
    }
    val dockMask = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.16f to Color.Black,
        )
    }
    val sheen = remember(dark) {
        Brush.verticalGradient(
            colors = if (dark) {
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.16f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.04f),
                )
            }
        )
    }
    val rim = remember(dark) {
        Brush.linearGradient(
            colors = if (dark) {
                listOf(
                    Color.White.copy(alpha = 0.50f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.26f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.95f),
                    Color.Black.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.70f),
                )
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .hazeEffect(state = hazeState, style = dockStyle) {
                mask = dockMask
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (dark) 0.35f else 0.10f),
                    spotColor = Color.Black.copy(alpha = if (dark) 0.45f else 0.16f),
                )
                .clip(shape)
                .background(color = pillFill, shape = shape)
                .background(brush = sheen, shape = shape)
                .border(0.8.dp, rim, shape)
                .padding(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = item.route == currentRoute
                val content = if (selected) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (selected) selectedPill else Color.Transparent)
                        .clickable { onSelect(item) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.title,
                        modifier = Modifier.size(22.dp),
                        tint = content,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = content,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Text-field colours for BitChord's grouped settings cards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun bitChordTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    disabledContainerColor = MaterialTheme.colorScheme.surface,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    disabledBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

// Kept private because IosSwitch's touch footprint is the row's 48dp slot.
private val TrackWidth = 64.dp
private val TrackHeight = 28.dp
private val ThumbWidth = 40.dp
private val ThumbHeight = 24.dp
private val ThumbPadding = 2.dp
