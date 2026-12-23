package com.marble098.marbledo.ui

import com.marbledo.core.designsystem.iosFill
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.marble098.marbledo.R
import com.marbledo.core.designsystem.LocalReduceMotion
import com.marbledo.core.designsystem.MarbleMotion
import com.marbledo.core.designsystem.MarbleTextStyles
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.util.TextNormalizer

/**
 * The activity ring of the day: it fills from the top as today's tasks get done, with the share in
 * the middle. The fill runs with the reading direction, and it jumps instead of growing when the
 * user reduces motion.
 */
@Composable
fun FocusOrbit(
    completed: Int,
    total: Int,
    numeralMode: NumeralMode,
    isRtl: Boolean = false,
    modifier: Modifier = Modifier,
    orbitSize: Dp = 96.dp,
) {
    val reduceMotion = LocalReduceMotion.current
    val progress = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    // The ring is a spatial change (it grows into a new size), so it rides the theme's spatial
    // spring like every Material component around it instead of a hand-written tween.
    val animatedProgressValue by animateFloatAsState(
        targetValue = progress,
        animationSpec = MarbleMotion.spatial(),
        label = "orbitProgress",
    )
    val animatedProgress = if (reduceMotion) progress else animatedProgressValue
    val trackColor = iosFill()
    val fillColor = MaterialTheme.colorScheme.primary
    val percentage = (animatedProgress * 100).toInt()
    // TalkBack summary uses the settled progress, not the per-frame animated value (D-9).
    val progressDescription = TextNormalizer.formatDigits(
        stringResource(R.string.dash_progress, (progress * 100).toInt()),
        numeralMode,
    )

    Box(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = progressDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(orbitSize)) {
            val stroke = 8.dp.toPx()
            val radius = (orbitSize.toPx() - stroke) / 2f
            val center = Offset(orbitSize.toPx() / 2f, orbitSize.toPx() / 2f)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            // Fill — clockwise in LTR, counter-clockwise in RTL
            drawArc(
                color = fillColor,
                startAngle = -90f,
                sweepAngle = animatedProgress * 360f * if (isRtl) -1f else 1f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                TextNormalizer.formatDigits(
                    stringResource(R.string.dash_percent, percentage),
                    numeralMode,
                ),
                style = MarbleTextStyles.cardTitle,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                TextNormalizer.formatDigits("$completed / $total", numeralMode),
                style = MarbleTextStyles.microLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
