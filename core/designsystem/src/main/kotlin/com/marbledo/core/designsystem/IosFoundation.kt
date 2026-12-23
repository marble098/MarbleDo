package com.marbledo.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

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

    /** Height of the bar with the back button that stays above a pushed page. */
    val pageBar = 56.dp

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
