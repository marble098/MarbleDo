package com.marbledo.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * The rubber band of an iOS list. Past its end the content follows the finger ever more reluctantly,
 * and lets go with a spring; a fling that runs into the end gives a short bounce.
 */
internal object IosOverscrollFactory : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = IosOverscroll()

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = 0x107
}

private class IosOverscroll : OverscrollEffect {
    private val shift = Animatable(Offset.Zero, Offset.VectorConverter)
    private var pull = Offset.Zero
    private val layer = ShiftNode { shift.value }

    override val node: DelegatableNode get() = layer

    override val isInProgress: Boolean get() = shift.value != Offset.Zero

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        // Caught in the middle of a bounce, the band is held where it is.
        if (pull == Offset.Zero && shift.value != Offset.Zero && source == NestedScrollSource.UserInput) {
            pull = Offset(pullFor(shift.value.x, layer.size.x), pullFor(shift.value.y, layer.size.y))
        }
        // A finger that comes back first takes the slack out of the band, then scrolls the list.
        val slack = Offset(release(pull.x, delta.x), release(pull.y, delta.y))
        if (slack != Offset.Zero) moveTo(pull + slack)
        val left = delta - slack
        val used = performScroll(left)
        val over = left - used
        // Only a finger stretches the band; what a fling has left is handled when it ends.
        if (source == NestedScrollSource.UserInput && (abs(over.x) > 0.5f || abs(over.y) > 0.5f)) {
            moveTo(Offset(if (abs(over.x) > 0.5f) pull.x + over.x else pull.x, if (abs(over.y) > 0.5f) pull.y + over.y else pull.y))
            return delta
        }
        return slack + used
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        val stretched = pull != Offset.Zero
        val left = if (stretched) velocity else velocity - performFling(velocity)
        // Letting go of a stretched band only springs back. A fling that hit the end carries on a bit.
        val push = if (stretched) Offset.Zero else Offset(left.x.coerceIn(-MAX_PUSH, MAX_PUSH), left.y.coerceIn(-MAX_PUSH, MAX_PUSH))
        pull = Offset.Zero
        if (shift.value != Offset.Zero || abs(push.x) > MIN_PUSH || abs(push.y) > MIN_PUSH) {
            shift.animateTo(Offset.Zero, IosMotion.spring(response = 0.45f), initialVelocity = push)
        }
    }

    private fun moveTo(target: Offset) {
        pull = target
        val size = layer.size
        val next = Offset(band(target.x, size.x), band(target.y, size.y))
        layer.jump(shift, next)
    }

    /** The part of [delta] that undoes [pull], never more than all of it. */
    private fun release(pull: Float, delta: Float): Float = when {
        pull == 0f || delta == 0f || sign(pull) == sign(delta) -> 0f
        abs(delta) >= abs(pull) -> -pull
        else -> delta
    }

    /** UIKit's own formula: the further the finger goes, the less the content follows. */
    private fun band(pull: Float, length: Float): Float {
        if (pull == 0f || length <= 0f) return 0f
        return (1f - 1f / (abs(pull) * RUBBER / length + 1f)) * length * sign(pull)
    }

    /** The finger travel that [band] turns into [shown]. */
    private fun pullFor(shown: Float, length: Float): Float {
        if (shown == 0f || length <= 0f) return 0f
        val part = (abs(shown) / length).coerceAtMost(0.95f)
        return (1f / (1f - part) - 1f) * length / RUBBER * sign(shown)
    }

    private companion object {
        const val RUBBER = 0.55f
        const val MAX_PUSH = 5_000f
        const val MIN_PUSH = 120f
    }
}

/** Moves the scrolling content without measuring it again. */
private class ShiftNode(private val shift: () -> Offset) : Modifier.Node(), LayoutModifierNode {
    var size: Offset = Offset.Zero
        private set

    fun jump(animatable: Animatable<Offset, *>, target: Offset) {
        if (!isAttached) return
        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) { animatable.snapTo(target) }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        size = Offset(placeable.width.toFloat(), placeable.height.toFloat())
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val now = shift()
                translationX = now.x
                translationY = now.y
            }
        }
    }
}
