package com.marbledo.core.designsystem

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * The measurements of an iOS grouped list. Every screen takes its cells, icon tiles and corner
 * radii from here, so a row on the finance page is exactly as tall as a row in Settings.
 */
object IosMetrics {
    /** Corner radius of one block of cells. A single row of [rowHeight] reads as a capsule. */
    val groupRadius = 26.dp

    /** The shortest a tappable row gets. It is above the 48 dp touch target on its own. */
    val rowHeight = 52.dp

    /** Leading and trailing inset of a cell's content. */
    val inset = 16.dp

    /** The coloured square behind a row's icon. */
    val tile = 30.dp
    val tileRadius = 8.dp

    /** Gap between the tile and the row's title. */
    val tileGap = 14.dp

    /** Where a separator starts under a row with a tile: past the tile, level with the title. */
    val tileSeparatorInset = inset + tile + tileGap

    /** Space between two blocks of cells. */
    val groupGap = 20.dp
}

/** The iOS system palette, used for icon tiles and status colours. It never carries small text. */
object IosColors {
    val Blue = Color(0xFF007AFF)
    val Green = Color(0xFF34C759)
    val Orange = Color(0xFFFF9500)
    val Red = Color(0xFFFF3B30)
    val Pink = Color(0xFFFF2D55)
    val Purple = Color(0xFFAF52DE)
    val Indigo = Color(0xFF5856D6)
    val Teal = Color(0xFF30B0C7)
    val Yellow = Color(0xFFFFB800)
    val Brown = Color(0xFFA2845E)
    val Gray = Color(0xFF8E8E93)
}

/** Follows the app's own theme, not the system flag: DARK on a light phone is still dark. */
@Composable
fun iosIsDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** The translucent grey behind segmented controls, chips and search fields. */
@Composable
fun iosFill(): Color = if (iosIsDark()) Color(0x3D787880) else Color(0x1F787880)

/** The hairline between two cells of one block. */
@Composable
fun iosSeparatorColor(): Color = if (iosIsDark()) Color(0x8C545458) else Color(0x333C3C43)

/** A positive amount or a finished state: green that stays readable as text on a cell. */
@Composable
fun iosPositive(): Color = if (iosIsDark()) Color(0xFF30D158) else Color(0xFF1F8038)

/** A state that needs attention soon: orange that stays readable as text on a cell. */
@Composable
fun iosWarning(): Color = if (iosIsDark()) Color(0xFFFF9F0A) else Color(0xFFB25000)

/**
 * The outline of one cell inside a block that a lazy list draws item by item. Only the first and
 * last cells are rounded, so consecutive items join into one group.
 */
fun iosCellShape(first: Boolean, last: Boolean): Shape {
    val round = CornerSize(IosMetrics.groupRadius)
    val square = CornerSize(0.dp)
    return RoundedCornerShape(
        topStart = if (first) round else square,
        topEnd = if (first) round else square,
        bottomEnd = if (last) round else square,
        bottomStart = if (last) round else square,
    )
}

/** Paints one lazy list item as a cell of a grouped block. */
@Composable
fun Modifier.iosCell(first: Boolean, last: Boolean): Modifier =
    clip(iosCellShape(first, last)).background(MaterialTheme.colorScheme.surface)

/**
 * Touch feedback of an iOS row: the whole cell turns grey while the finger is down and clears when
 * it lifts. Keyboard focus and pointer hover use a lighter version of the same wash, so the row a
 * keyboard user is on is still visible.
 */
object IosPressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        IosPressNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = PRESS_HASH

    private const val PRESS_HASH = 0x105
}

private class IosPressNode(
    private val interactionSource: InteractionSource,
) : Modifier.Node(), DrawModifierNode {
    private val active = mutableListOf<Interaction>()

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> active.add(interaction)
                    is PressInteraction.Release -> active.remove(interaction.press)
                    is PressInteraction.Cancel -> active.remove(interaction.press)
                    is FocusInteraction.Focus -> active.add(interaction)
                    is FocusInteraction.Unfocus -> active.remove(interaction.focus)
                    is HoverInteraction.Enter -> active.add(interaction)
                    is HoverInteraction.Exit -> active.remove(interaction.enter)
                }
                invalidateDraw()
            }
        }
    }

    override fun onDetach() {
        active.clear()
    }

    override fun ContentDrawScope.draw() {
        val alpha = when {
            active.any { it is PressInteraction.Press } -> PRESSED_ALPHA
            active.isNotEmpty() -> FOCUSED_ALPHA
            else -> 0f
        }
        if (alpha > 0f) drawRect(IosColors.Gray, alpha = alpha)
        drawContent()
    }
}

private const val PRESSED_ALPHA = 0.28f
private const val FOCUSED_ALPHA = 0.14f
