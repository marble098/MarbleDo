package com.marbledo.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

// Where a scrolling page meets the edges of the screen. Nothing is cut with a hard line: a page fades
// out under the status bar and above the tab bar, and a row of chips runs to the edge of the screen.

/** Fades the last [height] of a page into the page colour, so rows do not end in a hard line. */
@Composable
fun Modifier.iosBottomFade(height: Dp = 22.dp): Modifier {
    val page = MaterialTheme.colorScheme.background
    return drawWithContent {
        drawContent()
        val reach = height.toPx().coerceAtMost(size.height)
        drawRect(
            Brush.verticalGradient(listOf(page.copy(alpha = 0f), page), startY = size.height - reach, endY = size.height),
            topLeft = Offset(0f, size.height - reach),
            size = Size(size.width, reach),
        )
    }
}

/** The same at the top of a list that scrolls under a fixed header; it is only there while rows are. */
@Composable
fun Modifier.iosTopFade(state: LazyListState, height: Dp = 22.dp): Modifier {
    val page = MaterialTheme.colorScheme.background
    return drawWithContent {
        drawContent()
        val reach = height.toPx().coerceAtMost(size.height)
        val shown = if (state.firstVisibleItemIndex > 0) 1f else (state.firstVisibleItemScrollOffset / reach).coerceIn(0f, 1f)
        if (shown > 0f) {
            drawRect(
                Brush.verticalGradient(listOf(page.copy(alpha = shown), page.copy(alpha = 0f)), endY = reach),
                size = Size(size.width, reach),
            )
        }
    }
}

/**
 * The top of a scrolling page. Once the large title has left, a small centred one takes its place, and
 * rows fade out under it. Lay it over the list, inside the same box.
 */
@Composable
fun BoxScope.IosTitleBar(title: String, state: LazyListState, modifier: Modifier = Modifier, large: Dp = 64.dp) {
    val away = with(LocalDensity.current) { large.toPx() }
    val soft = with(LocalDensity.current) { 20.dp.toPx() }
    val passed by remember(state, away) {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > away }
    }
    val shown by animateFloatAsState(if (passed) 1f else 0f, MarbleMotion.effects(), label = "iosTitleBar")
    val page = MaterialTheme.colorScheme.background
    Box(
        modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(56.dp)
            .drawBehind {
                // A short veil follows the first pixels of scrolling, the full bar comes with the title.
                val started = if (state.firstVisibleItemIndex > 0) 1f else (state.firstVisibleItemScrollOffset / soft).coerceIn(0f, 1f)
                val solid = 0.72f * shown
                val reach = size.height * (0.32f + 0.68f * shown)
                if (started > 0f) {
                    drawRect(
                        Brush.verticalGradient(
                            0f to page.copy(alpha = started),
                            solid to page.copy(alpha = started),
                            1f to page.copy(alpha = 0f),
                            endY = reach,
                        ),
                        size = Size(size.width, reach),
                    )
                }
            }
            // The large title is still in the list for a screen reader; this copy would read twice.
            .clearAndSetSemantics { },
        contentAlignment = Alignment.TopCenter,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp, start = 64.dp, end = 64.dp).graphicsLayer {
                alpha = shown
                translationY = (1f - shown) * 10.dp.toPx()
            },
        )
    }
}

/**
 * Lets a horizontally scrolling row leave the page's margin and run to the edge of the screen, the way
 * chips do on iOS. The row then needs [inset] as its own content padding.
 */
fun Modifier.iosBleed(inset: Dp = MarbleSpacing.lg): Modifier = layout { measurable, constraints ->
    val side = inset.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = side * 2))
    layout((placeable.width - side * 2).coerceAtLeast(0), placeable.height) { placeable.place(-side, 0) }
}
