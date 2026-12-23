@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.marbledo.core.designsystem

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

// The controls an iOS Settings page is made of. Screens in every module build from these, so the
// whole app shares one row height, one switch, one segmented control and one sheet.

// ---- Titles -------------------------------------------------------------------------------------

/** The large title at the top of a page, with an optional line above it and actions beside it. */
@Composable
fun IosLargeTitle(
    title: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = MarbleSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        Column(Modifier.weight(1f)) {
            if (!caption.isNullOrBlank()) {
                Text(
                    caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        }
        // The buttons are 48 dp targets around a smaller circle; the circle is what lines up with the
        // edge of the blocks below.
        if (actions != null) Row(Modifier.offset(x = CIRCLE_INSET + MarbleSpacing.xs), content = actions)
    }
}

/** The bar of a pushed page: a round back button and a centred title. */
@Composable
fun IosPageHeader(title: String, backLabel: String, onBack: () -> Unit, modifier: Modifier = Modifier, state: LazyListState? = null) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Pinned over a list, the bar gets its page colour only once rows are under it.
    val veiled by remember(state) {
        derivedStateOf { state != null && (state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0) }
    }
    val veil by animateFloatAsState(if (veiled) 1f else 0f, MarbleMotion.fastEffects(), label = "iosPageHeader")
    val page = MaterialTheme.colorScheme.background
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                if (veil > 0f) {
                    val reach = size.height + 14.dp.toPx()
                    drawRect(
                        Brush.verticalGradient(0f to page.copy(alpha = veil), 0.76f to page.copy(alpha = veil), 1f to page.copy(alpha = 0f), endY = reach),
                        size = Size(size.width, reach),
                    )
                }
            }
            .padding(horizontal = if (state != null) MarbleSpacing.lg else 0.dp)
            .heightIn(min = IosMetrics.pageBar),
        contentAlignment = Alignment.Center,
    ) {
        IosCircleButton(
            icon = if (rtl) Icons.Outlined.ChevronRight else Icons.Outlined.ChevronLeft,
            contentDescription = backLabel,
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart).offset(x = -CIRCLE_INSET),
        )
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 56.dp).semantics { heading() },
        )
    }
}

/** The grey label above a block of cells. */
@Composable
fun IosSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke(this)
    }
}

/** The small grey explanation under a block of cells. */
@Composable
fun IosSectionFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = IosMetrics.inset),
    )
}

// ---- Groups and rows ----------------------------------------------------------------------------

/**
 * One block of cells with its optional header and footer outside the block, as Settings draws them.
 * Rows go directly into [content] with an [IosSeparator] between them.
 */
@Composable
fun IosGroup(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    headerTrailing: (@Composable RowScope.() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
        if (header != null) IosSectionHeader(header, trailing = headerTrailing)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(IosMetrics.groupRadius))
                .background(MaterialTheme.colorScheme.surface)
                .padding(contentPadding),
            verticalArrangement = verticalArrangement,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { content() }
        }
        if (footer != null) IosSectionFooter(footer)
    }
}

/** The hairline between two rows. It starts level with the title and runs to the trailing edge. */
@Composable
fun IosSeparator(modifier: Modifier = Modifier, startInset: Dp = IosMetrics.inset, endInset: Dp = IosMetrics.inset) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset)
            .height(0.75.dp)
            .background(iosSeparatorColor()),
    )
}

/** The coloured square with a white glyph that opens a Settings row. */
@Composable
fun IosIconTile(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = IosMetrics.tile,
) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.27f)).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.62f))
    }
}

/** The disclosure arrow. It points into the page, so it turns with the writing direction. */
@Composable
fun IosChevron(modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Icon(
        Icons.Outlined.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline,
        modifier = modifier.size(20.dp).scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f),
    )
}

/** The arrow of a row or header that unfolds in place: down when closed, up when open. */
@Composable
fun IosExpandChevron(expanded: Boolean, modifier: Modifier = Modifier) {
    val turn by animateFloatAsState(if (expanded) -90f else 90f, MarbleMotion.spatial(), label = "iosExpand")
    Icon(
        Icons.Outlined.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline,
        modifier = modifier.size(20.dp).rotate(turn),
    )
}

/** True once the text is so large that a title and its value no longer share a line. */
@Composable
private fun iosStacksValues(): Boolean = LocalDensity.current.fontScale >= STACKED_FONT_SCALE

private const val STACKED_FONT_SCALE = 1.3f

/**
 * The basic cell: an optional tile, a title with an optional second line, and a value, a custom
 * control or a chevron at the end. The row is the touch target, never the small parts inside it.
 */
@Composable
fun IosRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = IosColors.Blue,
    leading: (@Composable () -> Unit)? = null,
    value: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    titleStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    titleMaxLines: Int = 2,
    enabled: Boolean = true,
    chevron: Boolean = false,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .heightIn(min = IosMetrics.rowHeight)
            .padding(horizontal = IosMetrics.inset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
    ) {
        if (icon != null) IosIconTile(icon, iconColor)
        leading?.invoke()
        // With large text the value moves under the title, as it does on iOS: side by side it left
        // the title a column so narrow that single words broke in half.
        val below = value?.takeIf { iosStacksValues() }
        IosRowText(title, listOfNotNull(subtitle, below).joinToString("\n").ifBlank { null }, Modifier.weight(1f), titleColor, titleMaxLines, titleStyle)
        if ((value != null && below == null) || trailing != null || chevron) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.xs)) {
                if (value != null && below == null) {
                    Text(
                        value,
                        style = MaterialTheme.typography.bodyLarge,
                        color = valueColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 190.dp),
                    )
                }
                trailing?.invoke()
                if (chevron) IosChevron()
            }
        }
    }
}

/** Title and second line of a row. */
@Composable
fun IosRowText(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    titleMaxLines: Int = 2,
    titleStyle: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            title,
            style = titleStyle,
            color = titleColor,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A row that opens a pull-down menu with one ticked option: the current value and the double arrow
 * at the end. The whole row is the target, and the menu hangs from the value.
 */
@Composable
fun <T> IosMenuRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = IosColors.Blue,
    swatch: (@Composable (T) -> Color)? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val current = label(selected)
    val below = iosStacksValues()
    IosRow(
        title = title,
        modifier = modifier,
        subtitle = if (below) listOfNotNull(subtitle, current).joinToString("\n") else subtitle,
        icon = icon,
        iconColor = iconColor,
        onClick = { expanded = true },
        trailing = {
            Box {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (!below) {
                        Text(
                            current,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        Icons.Outlined.UnfoldMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IosMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    options.forEach { option ->
                        IosMenuItem(
                            text = label(option),
                            selected = option == selected,
                            onClick = { expanded = false; onSelect(option) },
                            trailing = swatch?.let { colorOf ->
                                { Box(Modifier.size(20.dp).clip(CircleShape).background(colorOf(option))) }
                            },
                        )
                    }
                }
            }
        },
    )
}

/** A row whose whole width toggles its switch. The switch itself is only drawn, not focusable. */
@Composable
fun IosSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = IosColors.Blue,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { on -> haptics.performHapticFeedback(iosToggleHaptic(on)); onCheckedChange(on) },
            )
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .heightIn(min = IosMetrics.rowHeight)
            .padding(horizontal = IosMetrics.inset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
    ) {
        if (icon != null) IosIconTile(icon, iconColor)
        IosRowText(title, subtitle, Modifier.weight(1f))
        IosSwitch(checked = checked, onCheckedChange = null, interactionSource = interaction)
    }
}

/** One choice of a list where exactly one row is ticked. */
@Composable
fun IosCheckRow(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = IosMetrics.rowHeight)
            .padding(horizontal = IosMetrics.inset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
    ) {
        leading?.invoke()
        IosRowText(title, subtitle, Modifier.weight(1f))
        // The tick keeps its place when it is absent, so a longer title does not re-wrap on a tap.
        val shown by animateFloatAsState(if (selected) 1f else 0f, MarbleMotion.fastEffects(), label = "iosTick")
        Icon(
            Icons.Outlined.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp).graphicsLayer {
                alpha = shown
                scaleX = 0.7f + 0.3f * shown
                scaleY = 0.7f + 0.3f * shown
            },
        )
    }
}

// ---- Controls -----------------------------------------------------------------------------------

/**
 * The iOS toggle: a wide green track and a white pill that slides along it and stretches while a
 * finger is on it. Pass a null [onCheckedChange] when the surrounding row already owns the toggle, and
 * hand over the row's [interactionSource] so the pill still answers the finger.
 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val dark = iosIsDark()
    val on = if (dark) Color(0xFF30D158) else IosColors.Green
    val off = if (dark) Color(0xFF48484A) else Color(0xFFDCDCE0)
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val track by animateColorAsState(if (checked) on else off, MarbleMotion.effects(), label = "iosSwitchTrack")
    val position by animateFloatAsState(if (checked) 1f else 0f, MarbleMotion.spatial(), label = "iosSwitchThumb")
    val stretch by animateDpAsState(if (pressed && enabled) 5.dp else 0.dp, MarbleMotion.fastEffects(), label = "iosSwitchStretch")
    Box(
        modifier
            .then(
                if (onCheckedChange != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .toggleable(
                            value = checked,
                            interactionSource = interaction,
                            indication = null,
                            enabled = enabled,
                            role = Role.Switch,
                            onValueChange = { next -> haptics.performHapticFeedback(iosToggleHaptic(next)); onCheckedChange(next) },
                        )
                } else {
                    Modifier
                },
            )
            // One layer for the whole control: faded apart, the pill's shadow showed through it.
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED_ALPHA; clip = true; shape = CircleShape }
            .size(width = SWITCH_WIDTH, height = 28.dp)
            .drawBehind { drawRect(track) },
        contentAlignment = Alignment.CenterStart,
    ) {
        val width = SWITCH_THUMB + stretch
        Box(
            Modifier
                .offset { IntOffset((2.dp + (SWITCH_WIDTH - 4.dp - width) * position).roundToPx(), 0) }
                .size(width = width, height = 24.dp)
                .iosShadow(CircleShape, IosElevation.THUMB)
                .background(Color.White, CircleShape),
        )
    }
}

private val SWITCH_WIDTH = 62.dp
private val SWITCH_THUMB = 36.dp

/** The tick a phone gives when something is switched on or off. */
internal fun iosToggleHaptic(on: Boolean): HapticFeedbackType =
    if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff

/** A grey capsule with one raised segment. Segments are tabs for accessibility services. */
@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector>? = null,
) {
    IosSegmentTrack(count = options.size, selectedIndex = selectedIndex, modifier = modifier) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            IosSegment(
                label = label,
                icon = icons?.getOrNull(index),
                selected = selected,
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = selected, role = Role.Tab) { onSelect(index) },
            )
        }
    }
}

/**
 * The capsule and the raised thumb of a segmented control. There is one thumb and it slides to the
 * segment that was tapped; [content] is one [IosSegment] of equal weight per option on top of it.
 */
@Composable
fun IosSegmentTrack(
    count: Int,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val position by animateFloatAsState(selectedIndex.coerceAtLeast(0).toFloat(), MarbleMotion.spatial(), label = "iosSegmentThumb")
    val haptics = LocalHapticFeedback.current
    var last by remember { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex) {
        if (last != selectedIndex) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        last = selectedIndex
    }
    val raised = if (iosIsDark()) Color(0xFF636366) else Color.White
    Layout(
        contents = listOf(
            { Box(Modifier.iosShadow(CircleShape, IosElevation.THUMB).background(raised, CircleShape)) },
            {
                // Touch feedback of a segment is the thumb coming over, not a grey flash.
                CompositionLocalProvider(LocalIndication provides IosFadeIndication) {
                    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(SEGMENT_GAP), content = content)
                }
            },
        ),
        modifier = modifier.fillMaxWidth().clip(CircleShape).background(iosFill()).padding(3.dp),
    ) { (thumb, row), constraints ->
        val segments = row.first().measure(constraints)
        val gap = SEGMENT_GAP.toPx()
        val width = (segments.width - gap * (count - 1)) / count.coerceAtLeast(1)
        val pill = thumb.first().measure(Constraints.fixed(width.roundToInt().coerceAtLeast(0), segments.height))
        layout(segments.width, segments.height) {
            if (selectedIndex >= 0) pill.placeRelative((position * (width + gap)).roundToInt(), 0)
            segments.placeRelative(0, 0)
        }
    }
}

private val SEGMENT_GAP = 2.dp

/** One segment. The caller supplies its width and its `selectable` through [modifier]. */
@Composable
fun IosSegment(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Column(
        modifier
            .heightIn(min = 40.dp)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
        } else {
            // A word that does not fit gets a little smaller first; only then is it cut.
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = MaterialTheme.typography.labelLarge.fontSize * 0.7f,
                    maxFontSize = MaterialTheme.typography.labelLarge.fontSize,
                    stepSize = 0.5.sp,
                ),
            )
        }
    }
}

/**
 * A capsule filter. Same parameters as a Material filter chip, so a screen can switch to it without
 * changing its logic: grey at rest, filled with the tint when it is on.
 */
@Composable
fun IosChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        if (selected) colors.primary else iosOpaqueFill(),
        MarbleMotion.effects(),
        label = "iosChip",
    )
    // The words change with the fill. Switching at once, they were white on grey for a moment.
    val ink by animateColorAsState(if (selected) colors.onPrimary else colors.onSurface, MarbleMotion.effects(), label = "iosChipInk")
    Row(
        modifier
            .minimumInteractiveComponentSize()
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = CHIP_PRESS,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .drawBehind { drawRoundRect(fill, cornerRadius = CornerRadius(size.minDimension / 2)) }
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .heightIn(min = 34.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)) {
                leadingIcon?.invoke()
                label()
                trailingIcon?.invoke()
            }
        }
    }
}

private val CHIP_PRESS = IosSinkIndication(depth = 0.05f)
private val BUTTON_PRESS = IosSinkIndication(depth = 0.03f)

/** The grey of a chip or a secondary button, made opaque so nothing shows through it in motion. */
@Composable
private fun iosOpaqueFill(): Color = iosFill().compositeOver(MaterialTheme.colorScheme.surface)

enum class IosButtonStyle { FILLED, TINTED, GRAY, DESTRUCTIVE }

/** The large capsule button that closes a form or an empty state. */
@Composable
fun IosButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IosButtonStyle = IosButtonStyle.FILLED,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val (container, ink) = when (style) {
        IosButtonStyle.FILLED -> colors.primary to colors.onPrimary
        IosButtonStyle.TINTED -> colors.primaryContainer to colors.onPrimaryContainer
        IosButtonStyle.GRAY -> iosOpaqueFill() to colors.onSurface
        IosButtonStyle.DESTRUCTIVE -> colors.errorContainer to colors.onErrorContainer
    }
    IosCapsule(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        container = container,
        ink = ink,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        minHeight = 50.dp,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(20.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A borderless button: tinted words and nothing around them. Inside the action row of an [IosAlert]
 * the same button becomes the grey capsule an alert is closed with.
 */
@Composable
fun IosTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val inAlert = LocalIosAlertAction.current
    val ink = if (enabled) colors.contentColor else colors.disabledContentColor
    Row(
        modifier
            .then(if (inAlert) Modifier.fillMaxWidth().heightIn(min = 48.dp) else Modifier.minimumInteractiveComponentSize())
            .clickable(
                interactionSource = null,
                indication = if (inAlert) BUTTON_PRESS else IosFadeIndication,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .then(if (inAlert) Modifier.background(iosFill(), CircleShape) else Modifier)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)) { content() }
        }
    }
}

/** The filled capsule with free content, for buttons that carry more than one word and one icon. */
@Composable
fun IosFilledButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    minHeight: Dp = 48.dp,
    content: @Composable RowScope.() -> Unit,
) = IosCapsule(onClick, modifier, enabled, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, contentPadding, minHeight, content)

/** The grey capsule beside a filled one. */
@Composable
fun IosGrayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    minHeight: Dp = 48.dp,
    content: @Composable RowScope.() -> Unit,
) = IosCapsule(onClick, modifier, enabled, iosOpaqueFill(), MaterialTheme.colorScheme.primary, contentPadding, minHeight, content)

@Composable
private fun IosCapsule(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    container: Color,
    ink: Color,
    contentPadding: PaddingValues,
    minHeight: Dp = 48.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val fill by animateColorAsState(if (enabled) container else iosOpaqueFill(), MarbleMotion.effects(), label = "iosCapsule")
    Row(
        modifier
            // A lower capsule keeps a 48 dp target around it.
            .minimumInteractiveComponentSize()
            .heightIn(min = minHeight)
            .clickable(interactionSource = null, indication = BUTTON_PRESS, enabled = enabled, role = Role.Button, onClick = onClick)
            .drawBehind { drawRoundRect(fill, cornerRadius = CornerRadius(size.minDimension / 2)) }
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (enabled) ink else MaterialTheme.colorScheme.onSurfaceVariant) {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)) { content() }
        }
    }
}

/** A bare glyph that can be tapped: a 48 dp target that goes pale under the finger. */
@Composable
fun IosIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val ink = LocalContentColor.current
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clickable(interactionSource = null, indication = IosFadeIndication, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (enabled) ink else ink.copy(alpha = ink.alpha * DISABLED_ALPHA)) { content() }
    }
}

/** Minus and plus in one grey capsule. The value itself belongs to the row the stepper sits in. */
@Composable
fun IosStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    decreaseLabel: String,
    increaseLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.clip(CircleShape).background(iosFill()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IosIconButton(onClick = { onValueChange(value - 1) }, enabled = value > range.first) {
            Icon(Icons.Outlined.Remove, contentDescription = decreaseLabel, modifier = Modifier.size(20.dp))
        }
        Box(Modifier.size(width = 1.dp, height = 20.dp).background(iosSeparatorColor()))
        IosIconButton(onClick = { onValueChange(value + 1) }, enabled = value < range.last) {
            Icon(Icons.Outlined.Add, contentDescription = increaseLabel, modifier = Modifier.size(20.dp))
        }
    }
}

/** A round toolbar button, as iOS places them beside a large title. */
@Composable
fun IosCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
) {
    val colors = MaterialTheme.colorScheme
    val glyph = if (tint != Color.Unspecified) tint else if (filled) colors.onPrimary else colors.primary
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .size(CIRCLE)
            .clickable(interactionSource = null, indication = CIRCLE_PRESS, enabled = enabled, role = Role.Button, onClick = onClick)
            .background(if (filled) colors.primary else colors.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = glyph.copy(alpha = if (enabled) 1f else DISABLED_ALPHA),
            modifier = Modifier.size(22.dp),
        )
    }
}

private val CIRCLE = 40.dp

/** The part of a 48 dp target that lies outside the drawn circle, on each side. */
private val CIRCLE_INSET = (48.dp - CIRCLE) / 2
private val CIRCLE_PRESS = IosSinkIndication(depth = 0.08f)

/** A thin rounded progress line. */
@Composable
fun IosProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 6.dp,
) {
    val fraction by animateFloatAsState(progress.coerceIn(0f, 1f), MarbleMotion.spatial(), label = "iosProgress")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(iosFill())) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(color))
    }
}

/** The grey search capsule with a clear button. */
@Composable
fun IosSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearLabel: String,
    modifier: Modifier = Modifier,
    onCell: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = placeholder },
        decorationBox = { field ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(if (onCell) iosFill() else colors.surface)
                    .heightIn(min = 46.dp)
                    .padding(start = 14.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
            ) {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    field()
                }
                if (value.isNotEmpty()) {
                    IosIconButton(onClick = { onValueChange("") }) {
                        Icon(
                            Icons.Filled.Cancel,
                            contentDescription = clearLabel,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    )
}

/**
 * A text field that is a cell: a plain rounded block with no outline and no underline. It keeps the
 * parameters of the Material field it replaces.
 */
@Composable
fun IosTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = RoundedCornerShape(IosMetrics.groupRadius),
    containerColor: Color = LocalIosFieldColor.current.takeOrElse { MaterialTheme.colorScheme.surface },
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = shape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            disabledContainerColor = containerColor,
            errorContainerColor = MaterialTheme.colorScheme.errorContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

// ---- Menus and sheets ---------------------------------------------------------------------------

/** The modal sheet: large rounded top corners, the grouped page colour and a short grabber. */
@Composable
fun IosSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val rows = LocalIndication.current
    // Material makes the grabber a button. A row wash behind it painted a grey band over the sheet.
    CompositionLocalProvider(LocalIndication provides IosGrabberIndication) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            tonalElevation = 0.dp,
            // iOS only dims what is behind a sheet a little, so the page stays recognisable.
            scrimColor = Color.Black.copy(alpha = if (iosIsDark()) 0.48f else 0.22f),
            dragHandle = { IosGrabber() },
        ) {
            CompositionLocalProvider(LocalIndication provides rows) { content() }
        }
    }
}

private val ALERT_SHAPE = RoundedCornerShape(34.dp)

/** True inside the action row of an alert, where text buttons become capsules. */
private val LocalIosAlertAction = compositionLocalOf { false }

/** What an [IosTextField] is painted with; an alert is already white, so its fields are grey. */
private val LocalIosFieldColor = compositionLocalOf { Color.Unspecified }

/**
 * The alert: a small rounded card with its title and message at the leading edge and capsule buttons
 * below. It has the slots of a Material dialog. Two short buttons share a row, with the cancelling one
 * first; long ones are stacked, as iOS does.
 */
@Composable
fun IosAlert(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    IosFloatingWindow(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = modifier.widthIn(max = 340.dp).fillMaxWidth().iosShadow(ALERT_SHAPE, IosElevation.ALERT),
            shape = ALERT_SHAPE,
            color = if (iosIsDark()) colors.surfaceContainerHigh else colors.surface,
            contentColor = colors.onSurface,
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                Column(
                    Modifier.weight(1f, fill = false).padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                ) {
                    icon?.invoke()
                    if (title != null) {
                        ProvideTextStyle(MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)) { title() }
                    }
                    if (text != null) {
                        CompositionLocalProvider(LocalIosFieldColor provides iosOpaqueFill()) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                        }
                    }
                }
                CompositionLocalProvider(LocalIosAlertAction provides true) {
                    IosAlertActions(confirmButton, dismissButton ?: {})
                }
            }
        }
    }
}

@Composable
private fun IosAlertActions(confirm: @Composable () -> Unit, dismiss: @Composable () -> Unit) {
    Layout(contents = listOf(dismiss, confirm), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) { (dismissed, confirmed), constraints ->
        val gap = 10.dp.roundToPx()
        val all = dismissed + confirmed
        val share = if (all.isEmpty()) 0 else (constraints.maxWidth - gap * (all.size - 1)) / all.size
        val sideBySide = all.all { it.maxIntrinsicWidth(Constraints.Infinity) <= share }
        // Stacked, the confirming button comes first.
        val order = if (sideBySide) all else confirmed + dismissed
        val width = if (sideBySide) share else constraints.maxWidth
        val placed = order.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }
        val height = if (sideBySide) placed.maxOfOrNull { it.height } ?: 0 else placed.sumOf { it.height } + gap * (placed.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            var offset = 0
            placed.forEach { item ->
                if (sideBySide) {
                    item.placeRelative(offset, 0)
                    offset += item.width + gap
                } else {
                    item.placeRelative(0, offset)
                    offset += item.height + gap
                }
            }
        }
    }
}

@Composable
private fun IosGrabber() {
    Box(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(width = 36.dp, height = 5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        )
    }
}

/** The bar at the top of a sheet: a centred title between a cancelling and a confirming action. */
@Composable
fun IosSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        Box(Modifier.widthIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { leading?.invoke() }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Box(Modifier.widthIn(min = 48.dp), contentAlignment = Alignment.CenterEnd) { trailing?.invoke() }
    }
}

/** The scrolling part of a sheet: grouped blocks with the page's own rhythm, clear of the gesture bar. */
@Composable
fun ColumnScope.IosSheetBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = MarbleSpacing.lg)
            .padding(top = MarbleSpacing.sm, bottom = MarbleSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap),
        content = content,
    )
}

/**
 * One column of the iOS time wheel: five rows, the middle one on a grey band is the value. It snaps
 * to a row, a tap on a row moves to it, and a screen reader changes it like a slider.
 */
@Composable
fun IosWheel(
    values: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val scope = rememberCoroutineScope()
    val rowPx = with(LocalDensity.current) { WHEEL_ROW.toPx() }
    val centre by remember(state, rowPx) {
        derivedStateOf { state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0 }
    }
    val report by rememberUpdatedState(onSelect)
    LaunchedEffect(state) {
        snapshotFlow { centre }.drop(1).collect { report(it.coerceIn(values.indices)) }
    }
    // A value set from outside, by the keyboard or a screen reader, moves the wheel too.
    LaunchedEffect(selectedIndex) {
        if (!state.isScrollInProgress && centre != selectedIndex) state.scrollToItem(selectedIndex)
    }
    Box(modifier.height(WHEEL_ROW * WHEEL_ROWS), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(WHEEL_ROW).clip(RoundedCornerShape(10.dp)).background(iosFill()))
        LazyColumn(
            state = state,
            flingBehavior = rememberSnapFlingBehavior(state),
            contentPadding = PaddingValues(vertical = WHEEL_ROW * (WHEEL_ROWS / 2)),
            modifier = Modifier.fillMaxSize().clearAndSetSemantics {
                contentDescription = label
                stateDescription = values.getOrElse(selectedIndex) { "" }
                progressBarRangeInfo = ProgressBarRangeInfo(selectedIndex.toFloat(), 0f..values.lastIndex.toFloat(), values.size - 2)
                setProgress { target -> report(target.roundToInt().coerceIn(values.indices)); true }
            },
        ) {
            itemsIndexed(values) { index, value ->
                val distance = abs(index - centre)
                Box(
                    Modifier.fillMaxWidth().height(WHEEL_ROW).clickable { scope.launch { state.animateScrollToItem(index) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        value,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(
                            alpha = when (distance) {
                                0 -> 1f
                                1 -> 0.5f
                                else -> 0.22f
                            },
                        ),
                    )
                }
            }
        }
    }
}

private val WHEEL_ROW = 38.dp
private const val WHEEL_ROWS = 5

/** What a page shows before it has any content: a glyph, one line of meaning and one action. */
@Composable
fun IosEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    iconColor: Color = IosColors.Gray,
    action: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(IosMetrics.groupRadius),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(MarbleSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
        ) {
            IosIconTile(icon, iconColor, size = 56.dp)
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = MarbleSpacing.xs),
            )
            if (!body.isNullOrBlank()) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (action != null) Box(Modifier.padding(top = MarbleSpacing.sm)) { action() }
        }
    }
}

private const val DISABLED_ALPHA = 0.4f
