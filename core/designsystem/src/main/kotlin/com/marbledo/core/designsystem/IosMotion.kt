@file:OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3ExpressiveApi::class)

package com.marbledo.core.designsystem

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.unveilIn
import androidx.compose.animation.veilOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * How things move in iOS Settings, in one place.
 *
 * Two families are enough for the whole app. A **page** travels on the navigation controller's
 * curve: it starts at once, covers most of the way early and glides into place over half a second.
 * A **control** moves on a spring without a visible bounce, described the way UIKit describes one:
 * by its response, the seconds it takes to settle.
 */
object IosMotion {
    /** The curve of a navigation push and of a sheet. */
    val PageEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val PAGE_MILLIS = 500

    /** The page underneath moves a third of the way, which is what gives the push its depth. */
    const val PARALLAX = 3

    /** How much the page underneath darkens while another one covers it. */
    internal const val VEIL_ALPHA = 0.10f

    fun <T> page(): FiniteAnimationSpec<T> = tween(PAGE_MILLIS, easing = PageEasing)

    /**
     * Where a page transition has to stand for the page to have travelled [travelled] of its way. A back
     * gesture is seeked through this, so the page stays under the finger instead of running ahead on
     * the curve.
     */
    fun pageFraction(travelled: Float): Float {
        var low = 0f
        var high = 1f
        repeat(18) {
            val middle = (low + high) / 2f
            if (PageEasing.transform(middle) < travelled) low = middle else high = middle
        }
        return low
    }

    /** A UIKit spring: [response] in seconds, [damping] 1 for no bounce at all. */
    fun <T> spring(response: Float, damping: Float = 1f): FiniteAnimationSpec<T> =
        spring(dampingRatio = damping, stiffness = stiffness(response))

    /** Stiffness of a unit mass whose undamped period is [response] seconds. */
    internal fun stiffness(response: Float): Float {
        val omega = 2.0 * Math.PI / response
        return (omega * omega).toFloat()
    }

    /**
     * A push or a pop. [forward] brings the new page in from the trailing edge and lets the old one
     * drift a third of the way out under a light veil; backward is the exact reverse.
     *
     * [covers] is for a pop whose new page is stacked *above* the old one: it slides over it from the
     * leading edge instead of being uncovered. [tracked] is for a transition a finger drives: it runs
     * straight, so the page follows the hand.
     */
    fun pageTransform(forward: Boolean, rtl: Boolean, covers: Boolean = forward, tracked: Boolean = false): ContentTransform {
        fun <T> page(): FiniteAnimationSpec<T> = if (tracked) tween(PAGE_MILLIS, easing = LinearEasing) else IosMotion.page()
        // Towards the trailing edge, in screen coordinates.
        val end = if (rtl) -1 else 1
        val from = if (forward) end else -end
        return if (covers) {
            ContentTransform(
                targetContentEnter = slideInHorizontally(page()) { width -> width * from },
                initialContentExit = slideOutHorizontally(page()) { width -> -width * from / PARALLAX } +
                    veilOut(page(), Color.Black.copy(alpha = VEIL_ALPHA)),
                targetContentZIndex = 1f,
                sizeTransform = SizeTransform(clip = false),
            )
        } else {
            ContentTransform(
                targetContentEnter = slideInHorizontally(page()) { width -> width * from / PARALLAX } +
                    unveilIn(page(), Color.Black.copy(alpha = VEIL_ALPHA)),
                initialContentExit = slideOutHorizontally(page()) { width -> -width * from },
                targetContentZIndex = -1f,
                sizeTransform = SizeTransform(clip = false),
            )
        }
    }

    /**
     * The next or the previous one of the same kind, such as a month: both travel the whole width side
     * by side, and nothing dims.
     */
    fun turn(forward: Boolean, rtl: Boolean): ContentTransform {
        val from = if (forward != rtl) 1 else -1
        return ContentTransform(
            targetContentEnter = slideInHorizontally(spring(0.42f)) { width -> width * from },
            initialContentExit = slideOutHorizontally(spring(0.42f)) { width -> -width * from },
            sizeTransform = SizeTransform(clip = true) { _, _ -> spring(0.42f) },
        )
    }

    /**
     * One thing in the place of another: a title, a panel inside a card. The old one is gone before the
     * new one shows, so two texts never lie on top of each other, and the size follows on a spring.
     */
    fun swap(): ContentTransform = ContentTransform(
        targetContentEnter = fadeIn(tween(180, delayMillis = 90)),
        initialContentExit = fadeOut(tween(90)),
        sizeTransform = SizeTransform(clip = false) { _, _ -> spring(0.36f) },
    )

    /** Another view of the same screen, all of one size: the new one fades in where the old one was. */
    fun view(): ContentTransform = ContentTransform(
        targetContentEnter = fadeIn(tween(220, delayMillis = 60)),
        initialContentExit = fadeOut(tween(90)),
        sizeTransform = null,
    )

    /** What every transition becomes when the user asked for less motion. */
    fun none(): ContentTransform = ContentTransform(EnterTransition.None, ExitTransition.None)

    /** Rows that unfold inside a group, and fold away faster than they came. */
    @Composable
    fun unfold(): EnterTransition =
        if (LocalReduceMotion.current) EnterTransition.None
        else expandVertically(spring(0.38f), expandFrom = Alignment.Top) + fadeIn(tween(220, delayMillis = 40))

    @Composable
    fun fold(): ExitTransition =
        if (LocalReduceMotion.current) ExitTransition.None
        else shrinkVertically(spring(0.34f), shrinkTowards = Alignment.Top) + fadeOut(tween(140))
}

/**
 * The springs every stock Material component animates with, set to the timing of iOS controls, so a
 * bottom sheet and a home-made switch settle at the same pace. No spring here overshoots.
 */
internal object IosMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = IosMotion.spring(0.42f)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = IosMotion.spring(0.30f)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = IosMotion.spring(0.55f)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = IosMotion.spring(0.32f)
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = IosMotion.spring(0.22f)
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = IosMotion.spring(0.45f)
}

/**
 * One page of the navigation: opaque, so nothing of the page below shows through while it slides, and
 * with the soft edge shadow a moving page casts on its neighbour. The shadow lies outside the page's
 * own bounds, so it is only ever visible during a transition.
 */
@Composable
fun IosPage(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val page = MaterialTheme.colorScheme.background
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                val reach = 14.dp.toPx()
                val shade = Color.Black.copy(alpha = 0.13f)
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, shade), startX = -reach, endX = 0f),
                    topLeft = Offset(-reach, 0f),
                    size = Size(reach, size.height),
                )
                drawRect(
                    Brush.horizontalGradient(listOf(shade, Color.Transparent), startX = size.width, endX = size.width + reach),
                    topLeft = Offset(size.width, 0f),
                    size = Size(reach, size.height),
                )
            }
            .background(page),
        content = content,
    )
}
