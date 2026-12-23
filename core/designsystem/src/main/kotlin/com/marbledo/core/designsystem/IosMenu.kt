package com.marbledo.core.designsystem

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.marble098.marbledo.core.designsystem.R

// Everything that floats over the page: the pull-down menu and the window an alert lives in.

/**
 * The pull-down menu. It grows out of the control that opened it, from the corner nearest to it, and
 * shrinks back into it. The window is larger than the card by [MENU_BLEED] on every side, so the soft
 * shadow is never cut off by the window's own edge.
 */
@Composable
fun IosMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shown = remember { MutableTransitionState(false) }
    shown.targetState = expanded
    if (!shown.currentState && !shown.targetState) return

    val dismiss by rememberUpdatedState(onDismissRequest)
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(TransformOrigin(0.5f, 0f)) }
    val position = remember(density) { MenuPosition(density) { origin = it } }
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberTransition(shown, label = "iosMenu")
    val size by transition.animateFloat(
        transitionSpec = {
            when {
                reduceMotion -> snap()
                targetState -> IosMotion.spring(response = 0.34f, damping = 0.82f)
                else -> tween(200, easing = IosMotion.PageEasing)
            }
        },
        label = "iosMenuSize",
    ) { open -> if (open) 1f else 0.3f }
    val opacity by transition.animateFloat(
        transitionSpec = { if (reduceMotion) snap() else tween(if (targetState) 140 else 170) },
        label = "iosMenuAlpha",
    ) { open -> if (open) 1f else 0f }

    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismissRequest,
        // While it shrinks away the menu no longer takes touches from the page.
        properties = PopupProperties(focusable = expanded, clippingEnabled = false),
    ) {
        val colors = MaterialTheme.colorScheme
        val tallest = with(density) { LocalWindowInfo.current.containerSize.height.toDp() } - 96.dp
        // The layer is the padded box, not the card: a fading layer is cut at its own bounds, and
        // around the card alone that cut a square out of the shadow.
        Box(
            Modifier
                .pointerInput(Unit) { detectTapGestures { dismiss() } }
                .graphicsLayer {
                    scaleX = size
                    scaleY = size
                    alpha = opacity
                    transformOrigin = origin
                }
                .padding(MENU_BLEED),
        ) {
            Column(
                modifier
                    .iosShadow(MENU_SHAPE, IosElevation.MENU)
                    .clip(MENU_SHAPE)
                    .background(colors.surfaceContainerHigh)
                    .border(0.5.dp, colors.outlineVariant.copy(alpha = 0.45f), MENU_SHAPE)
                    // A tap between two lines belongs to the menu, not to the space around it.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .width(IntrinsicSize.Max)
                    .widthIn(min = 220.dp, max = 300.dp)
                    .heightIn(max = tallest)
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp),
                content = content,
            )
        }
    }
}

/**
 * A line of a menu. The tick of the current choice or the glyph of an action leads, and the words
 * follow, so every line of one menu starts at the same place.
 */
@Composable
fun IosMenuItem(
    text: String,
    onClick: () -> Unit,
    selected: Boolean? = null,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val ink = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MENU_LINE_SHAPE)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier)
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            when {
                selected != null -> Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp).alpha(if (selected) 1f else 0f),
                )
                icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected != null && icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            trailing?.invoke()
        }
    }
}

/** The thin gap that separates a group of menu lines, such as the one that deletes, from the rest. */
@Composable
fun IosMenuDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .heightIn(min = 0.75.dp)
            .background(iosSeparatorColor())
            .clearAndSetSemantics { },
    )
}

private val MENU_SHAPE = RoundedCornerShape(24.dp)
private val MENU_LINE_SHAPE = RoundedCornerShape(18.dp)
private val MENU_BLEED = 48.dp

/**
 * Hangs the menu under its control, or above it when there is no room, lined up with the side of the
 * control that is nearer to the screen's edge. It never touches the edge itself.
 */
internal class MenuPosition(
    private val density: Density,
    private val onOrigin: (TransformOrigin) -> Unit,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = with(density) {
        val bleed = MENU_BLEED.roundToPx()
        val gap = 6.dp.roundToPx()
        val margin = 12.dp.roundToPx()
        val width = popupContentSize.width - 2 * bleed
        val height = popupContentSize.height - 2 * bleed
        val centre = anchorBounds.left + anchorBounds.width / 2

        val wanted = if (centre * 2 < windowSize.width) anchorBounds.left else anchorBounds.right - width
        val left = wanted.coerceIn(margin, maxOf(margin, windowSize.width - margin - width))

        val under = anchorBounds.bottom + gap
        val above = anchorBounds.top - gap - height
        val below = under + height <= windowSize.height - margin || above < margin
        val top = (if (below) under else above).coerceIn(margin, maxOf(margin, windowSize.height - margin - height))

        onOrigin(
            TransformOrigin(
                pivotFractionX = (bleed + (centre - left).coerceIn(0, maxOf(0, width))).toFloat() / popupContentSize.width.coerceAtLeast(1),
                pivotFractionY = (bleed + if (below) 0 else height).toFloat() / popupContentSize.height.coerceAtLeast(1),
            ),
        )
        IntOffset(left - bleed, top - bleed)
    }
}

/**
 * The window of an alert or a floating picker. It covers the screen, so a wide soft shadow has room,
 * and a tap beside the card closes it. The card comes in slightly too large and settles, as an iOS
 * alert does; closing only fades. Both are window animations, so the caller can simply stop composing.
 */
@Composable
fun IosFloatingWindow(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismissRequest)
    val still = LocalReduceMotion.current
    val dark = iosIsDark()
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setWindowAnimations(if (still) 0 else R.style.IosAlertWindow)
            window?.setDimAmount(if (dark) 0.48f else 0.26f)
        }
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { dismiss() } }
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.pointerInput(Unit) { detectTapGestures { } }) { content() }
        }
    }
}

/** A page over everything else. It comes up from the bottom edge and leaves the same way, as on iOS. */
@Composable
fun IosCoverWindow(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    val still = LocalReduceMotion.current
    val dark = iosIsDark()
    Dialog(onDismissRequest, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setWindowAnimations(if (still) 0 else R.style.IosCoverWindow)
            window?.setDimAmount(0f)
            // The status bar lies on this page now, so its symbols follow the page.
            window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !dark }
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
    }
}
