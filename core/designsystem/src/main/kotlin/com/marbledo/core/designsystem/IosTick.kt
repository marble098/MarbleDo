package com.marbledo.core.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The round tick of a list: a thin ring that fills from its centre, after which the check mark is
 * drawn stroke by stroke. It only draws; the row or box around it owns the touch and the semantics.
 */
@Composable
fun IosTick(
    checked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    fill: Color = IosColors.Green,
    ring: Color = MaterialTheme.colorScheme.outline,
) {
    val done by animateFloatAsState(
        if (checked) 1f else 0f,
        if (LocalReduceMotion.current) MarbleMotion.effects() else IosMotion.spring(if (checked) 0.42f else 0.26f),
        label = "iosTick",
    )
    val mark = if (fill == Color.White) Color.Black else Color.White
    Canvas(modifier.size(size)) {
        val line = this.size.minDimension * 0.072f
        val radius = this.size.minDimension / 2f - line
        val centre = Offset(this.size.width / 2f, this.size.height / 2f)
        val grown = (done * 1.5f).coerceAtMost(1f)
        if (grown < 1f) drawCircle(ring, radius, centre, style = Stroke(line))
        if (grown > 0f) drawCircle(fill, (radius + line / 2f) * grown, centre)
        val drawn = ((done - 0.35f) / 0.65f).coerceIn(0f, 1f)
        if (drawn > 0f) {
            val unit = this.size.minDimension
            val check = Path().apply {
                moveTo(centre.x - unit * 0.200f, centre.y + unit * 0.010f)
                lineTo(centre.x - unit * 0.055f, centre.y + unit * 0.155f)
                lineTo(centre.x + unit * 0.215f, centre.y - unit * 0.150f)
            }
            val measure = PathMeasure().apply { setPath(check, false) }
            val part = Path()
            measure.getSegment(0f, measure.length * drawn, part, true)
            drawPath(part, mark, style = Stroke(unit * 0.088f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** The system's activity indicator: eight spokes, one step at a time, the leading one the darkest. */
@Composable
fun IosSpinner(modifier: Modifier = Modifier, size: Dp = 20.dp, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    val turn = if (LocalReduceMotion.current) {
        0f
    } else {
        rememberInfiniteTransition(label = "iosSpinner").animateFloat(
            initialValue = 0f,
            targetValue = SPOKES.toFloat(),
            animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing)),
            label = "iosSpinnerTurn",
        ).value
    }
    Canvas(modifier.size(size)) {
        val unit = this.size.minDimension
        val lead = turn.toInt()
        repeat(SPOKES) { spoke ->
            val age = (lead - spoke).mod(SPOKES)
            rotate(360f / SPOKES * spoke) {
                drawLine(
                    color = color.copy(alpha = 1f - age * 0.11f),
                    start = Offset(unit / 2f, unit * 0.06f),
                    end = Offset(unit / 2f, unit * 0.26f),
                    strokeWidth = unit * 0.1f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private const val SPOKES = 8
