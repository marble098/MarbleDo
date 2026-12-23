@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.marbledo.core.designsystem

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * The app's single motion vocabulary, taken from the theme's motion scheme.
 *
 * [`MarbleTheme`] installs [IosMotionScheme], whose springs have the timing of iOS controls and never
 * overshoot. Every stock Material component picks it up on its own, and these helpers hand the same
 * springs to the app's own animations, so a chip, a card and a list row feel like one product.
 *
 *  * **effects** is for colour, alpha and elevation: fast and without a direction.
 *  * **spatial** is for position, size and progress: something physically moved.
 *
 * When reduced motion is on, every spec collapses to [snap], so custom animations stop too. Page
 * pushes and unfolding rows live in [IosMotion].
 */
object MarbleMotion {
    /** Colour, alpha and elevation changes. */
    @Composable
    fun <T> effects(): FiniteAnimationSpec<T> =
        if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.defaultEffectsSpec()

    /** The quicker effects spring, for small toggles inside a row. */
    @Composable
    fun <T> fastEffects(): FiniteAnimationSpec<T> =
        if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.fastEffectsSpec()

    /** Position, size and progress changes. */
    @Composable
    fun <T> spatial(): FiniteAnimationSpec<T> =
        if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.defaultSpatialSpec()
}
