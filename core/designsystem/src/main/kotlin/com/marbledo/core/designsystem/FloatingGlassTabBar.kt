package com.marbledo.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One destination of the floating tab bar. */
data class GlassTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/** Shared by the shell and the bar: reserve space for two lines at enlarged font sizes. */
fun floatingTabBarHeight(fontScale: Float): Dp = 66.dp + (34.dp * (fontScale - 1f).coerceAtLeast(0f))

/**
 * The floating iOS tab bar: one capsule over the page, a glyph and a small label per tab, and a
 * second capsule under the tab that is open. The surface is opaque on purpose: it avoids capturing
 * and blurring the entire scrolling screen, keeps contrast independent of underlying content,
 * and allows the selection marker to stay within its own tab in both RTL and LTR.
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
    // A percentage would turn into a circle once the bar grows for large text; a fixed radius
    // of half the default height keeps the ends round at every size.
    val shape = RoundedCornerShape(33.dp)
    Surface(
        modifier = modifier.fillMaxWidth().height(barHeight),
        shape = shape,
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        border = BorderStroke(0.75.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = 10.dp,
    ) {
        Row(Modifier.fillMaxWidth().fillMaxHeight().padding(4.dp).selectableGroup()) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val ink = if (selected) scheme.onPrimaryContainer else scheme.onSurface
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(29.dp))
                        .background(if (selected) iosFill() else Color.Transparent)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = null,
                        tint = if (selected) scheme.primary else ink,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
