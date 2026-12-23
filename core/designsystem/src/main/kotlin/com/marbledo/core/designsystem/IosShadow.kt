package com.marbledo.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * How far a surface floats above the page. Each level is a wide, faint blur plus a short, slightly
 * darker one that keeps the edge readable, as iOS draws them.
 *
 * Android's own elevation is not used for these surfaces: its light sits above the top of the screen,
 * so a menu got a heavy smear on one side and below it, with the caster's square plate showing at the
 * bottom corners. A blurred copy of the shape is even on both sides at every position.
 */
enum class IosElevation(
    internal val blur: Dp,
    internal val drop: Dp,
    internal val light: Float,
    internal val dark: Float,
    internal val edgeBlur: Dp,
    internal val edgeLight: Float,
) {
    /** The raised thumb of a switch or a segmented control. */
    THUMB(blur = 8.dp, drop = 3.dp, light = 0.12f, dark = 0.24f, edgeBlur = 1.5.dp, edgeLight = 0.05f),

    /** The tab bar and the notice capsule. */
    BAR(blur = 26.dp, drop = 6.dp, light = 0.12f, dark = 0.55f, edgeBlur = 3.dp, edgeLight = 0.05f),

    /** A pull-down menu. */
    MENU(blur = 40.dp, drop = 10.dp, light = 0.18f, dark = 0.60f, edgeBlur = 4.dp, edgeLight = 0.05f),

    /** An alert or a floating picker. */
    ALERT(blur = 52.dp, drop = 16.dp, light = 0.20f, dark = 0.65f, edgeBlur = 6.dp, edgeLight = 0.05f),
}

/** Paints the shadow of [shape] behind the content. It has to come before `clip` and `background`. */
@Composable
fun Modifier.iosShadow(shape: Shape, level: IosElevation): Modifier {
    val dark = iosIsDark()
    return this
        .dropShadow(
            shape,
            Shadow(
                radius = level.blur,
                color = Color.Black,
                offset = DpOffset(0.dp, level.drop),
                alpha = if (dark) level.dark else level.light,
            ),
        )
        .dropShadow(
            shape,
            Shadow(
                radius = level.edgeBlur,
                color = Color.Black,
                offset = DpOffset(0.dp, level.edgeBlur / 3),
                alpha = if (dark) level.edgeLight * 3 else level.edgeLight,
            ),
        )
}
