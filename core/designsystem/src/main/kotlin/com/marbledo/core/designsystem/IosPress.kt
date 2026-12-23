package com.marbledo.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Touch feedback. iOS has three kinds: a row turns grey, a capsule sinks in, and bare words or a bare
// glyph go pale. All three answer the finger at once and take their time to let go.

/**
 * Touch feedback of a row: the whole cell turns grey under the finger and fades back when it lifts.
 * Keyboard focus and pointer hover use a lighter version of the same wash, so the row a keyboard user
 * is on is still visible. This is the app's default indication.
 */
object IosPressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = RowPressNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = 0x105
}

/** Touch feedback of bare words or a bare glyph: they go pale while the finger is down. */
object IosFadeIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = FadePressNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = 0x106
}

/**
 * Touch feedback of the grabber of a sheet. Its touch target is as wide as the sheet, so keyboard focus
 * is a small pill around the grabber instead of a band from edge to edge.
 */
internal object IosGrabberIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = FadePressNode(interactionSource, Size(60f, 17f))

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = 0x107
}

/**
 * Touch feedback of a capsule, a chip or a tile: it sinks in a little and darkens. Put `clickable`
 * with this indication **before** the background in the modifier chain, so the fill sinks with the
 * words on it.
 */
data class IosSinkIndication(
    private val shape: Shape = CircleShape,
    private val depth: Float = 0.04f,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        SinkPressNode(interactionSource, shape, depth)
}

/**
 * Follows the interactions of one control. [pressed] runs from 0 to 1 the moment a finger lands and
 * eases back after it lifts. A quick tap still shows the whole press, because the way back only starts
 * once the way in has finished.
 */
private abstract class PressNode(
    private val interactionSource: InteractionSource,
    private val pressMillis: Int,
    private val releaseMillis: Int,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private val presses = mutableListOf<Interaction>()
    private val focuses = mutableListOf<Interaction>()
    private val hovers = mutableListOf<Interaction>()
    private val animation = Animatable(0f)
    private var pressing: Job? = null

    protected val pressed: Float get() = animation.value
    private var focused by mutableStateOf(false)
    private var hovered by mutableStateOf(false)

    /** Focus is only news to someone who moves it with keys; a finger already knows where it is. */
    protected val highlighted: Boolean
        get() = hovered || (focused && currentValueOf(LocalInputModeManager).inputMode == InputMode.Keyboard)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> { presses.add(interaction); press() }
                    is PressInteraction.Release -> { presses.remove(interaction.press); if (presses.isEmpty()) release() }
                    is PressInteraction.Cancel -> { presses.remove(interaction.press); if (presses.isEmpty()) release() }
                    is FocusInteraction.Focus -> focuses.add(interaction)
                    is FocusInteraction.Unfocus -> focuses.remove(interaction.focus)
                    is HoverInteraction.Enter -> hovers.add(interaction)
                    is HoverInteraction.Exit -> hovers.remove(interaction.enter)
                }
                focused = focuses.isNotEmpty()
                hovered = hovers.isNotEmpty()
            }
        }
    }

    override fun onDetach() {
        presses.clear()
        focuses.clear()
        hovers.clear()
        pressing = null
        focused = false
        hovered = false
    }

    private fun press() {
        pressing = coroutineScope.launch {
            if (currentValueOf(LocalReduceMotion)) animation.snapTo(1f) else animation.animateTo(1f, tween(pressMillis))
        }
    }

    private fun release() {
        val before = pressing
        coroutineScope.launch {
            before?.join()
            if (currentValueOf(LocalReduceMotion)) animation.snapTo(0f)
            else animation.animateTo(0f, tween(releaseMillis, easing = IosMotion.PageEasing))
        }
    }
}

private class RowPressNode(source: InteractionSource) : PressNode(source, pressMillis = 40, releaseMillis = 420) {
    override fun ContentDrawScope.draw() {
        val rest = if (highlighted) FOCUSED_ALPHA else 0f
        val alpha = rest + (PRESSED_ALPHA - rest) * pressed
        if (alpha > 0f) drawRect(IosColors.Gray, alpha = alpha)
        drawContent()
    }
}

private class FadePressNode(
    source: InteractionSource,
    /** The size of the focus wash in dp, in the middle; the whole control when there is none. */
    private val wash: Size? = null,
) : PressNode(source, pressMillis = 50, releaseMillis = 380) {
    override fun ContentDrawScope.draw() {
        val alpha = 1f - FADE * pressed
        if (highlighted) {
            val area = wash?.let { Size(it.width.dp.toPx(), it.height.dp.toPx()) } ?: size
            drawRoundRect(
                IosColors.Gray,
                topLeft = Offset((size.width - area.width) / 2, 0f),
                size = area,
                alpha = FOCUSED_ALPHA,
                cornerRadius = CornerRadius(area.minDimension / 2),
            )
        }
        if (alpha >= 1f) {
            drawContent()
        } else {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint().also { it.alpha = alpha })
                drawContent()
                canvas.restore()
            }
        }
    }
}

private class SinkPressNode(
    source: InteractionSource,
    private val shape: Shape,
    private val depth: Float,
) : PressNode(source, pressMillis = 90, releaseMillis = 460) {
    override fun ContentDrawScope.draw() {
        val shade = SHADE * pressed + if (highlighted) FOCUSED_ALPHA else 0f
        scale(1f - depth * pressed) {
            this@draw.drawContent()
            if (shade > 0f) drawOutline(shape.createOutline(size, layoutDirection, this), Color.Black, alpha = shade)
        }
    }
}

private const val PRESSED_ALPHA = 0.28f
private const val FOCUSED_ALPHA = 0.14f
private const val FADE = 0.68f
private const val SHADE = 0.12f
