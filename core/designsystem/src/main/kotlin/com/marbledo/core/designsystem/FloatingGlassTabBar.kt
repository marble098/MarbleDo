package com.marbledo.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** One destination of the floating tab bar. */
data class GlassTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/** Shared by the shell and the bar: reserve space for two lines at enlarged font sizes. */
fun floatingTabBarHeight(fontScale: Float): Dp = 64.dp + (34.dp * (fontScale - 1f).coerceAtLeast(0f))

// A percentage would turn into a circle once the bar grows for large text; a fixed radius of half the
// default height keeps the ends round at every size.
private val BAR_SHAPE = RoundedCornerShape(32.dp)
private val MARK_SHAPE = RoundedCornerShape(28.dp)
private val TAB_PRESS = IosSinkIndication(MARK_SHAPE, depth = 0.06f)

/**
 * The floating iOS tab bar: one capsule over the page, a glyph and a small label per tab, and a
 * second capsule that slides under the tab that is open. The surface is opaque on purpose: it avoids
 * capturing and blurring the entire scrolling screen and keeps contrast independent of what is below.
 */
@Composable
fun FloatingGlassTabBar(
    items: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    barHeight: Dp,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val position by animateFloatAsState(selectedIndex.coerceAtLeast(0).toFloat(), MarbleMotion.spatial(), label = "tabMark")
    var last by remember { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex) {
        if (last != selectedIndex) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        last = selectedIndex
    }
    Layout(
        contents = listOf(
            { Box(Modifier.background(iosFill(), MARK_SHAPE)) },
            {
                Row(Modifier.selectableGroup()) {
                    items.forEachIndexed { index, item ->
                        val selected = index == selectedIndex
                        val ink by animateColorAsState(
                            if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                            MarbleMotion.effects(),
                            label = "tabInk",
                        )
                        val glyph by animateColorAsState(
                            if (selected) scheme.primary else scheme.onSurface,
                            MarbleMotion.effects(),
                            label = "tabGlyph",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(
                                    selected = selected,
                                    interactionSource = null,
                                    indication = TAB_PRESS,
                                    role = Role.Tab,
                                    onClick = { onSelect(index) },
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = null,
                                tint = glyph,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = ink,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .iosShadow(BAR_SHAPE, IosElevation.BAR)
            .background(scheme.surfaceContainerHigh, BAR_SHAPE)
            .border(0.5.dp, scheme.outlineVariant.copy(alpha = 0.5f), BAR_SHAPE)
            .padding(4.dp),
    ) { (mark, tabs), constraints ->
        val row = tabs.first().measure(constraints)
        val width = row.width.toFloat() / items.size
        val pill = mark.first().measure(Constraints.fixed(width.roundToInt(), row.height))
        layout(row.width, row.height) {
            pill.placeRelative((position * width).roundToInt(), 0)
            row.placeRelative(0, 0)
        }
    }
}
