package com.marbledo.feature.countdown

import com.marbledo.core.designsystem.MarbleMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.marbledo.core.designsystem.CounterDigits
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.LocalReduceMotion
import com.marbledo.core.designsystem.shrinkToWidth
import com.marbledo.domain.model.CountdownTheme
import com.marbledo.domain.util.TextNormalizer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// The twelve countdown faces. Every face has the same three parts and nothing else: a scene of its own,
// one big number (the days, or the clock on the last day) and the small reading next to it. A number
// always carries its unit, because "24 06 12 45" in four boxes says nothing on its own.
//
// Scenes move in the draw phase only: they read their phase inside Canvas, so a moving sky never
// recomposes the digits above it.

/** The corner of a face. It sits 12 to 16 dp inside a block of 26 dp, and this is the concentric curve. */
internal val FaceCorner = 18.dp

/** Renders the live countdown in [theme]. [compact] is the still preview of the gallery. */
@Composable
fun CountdownFace(
    title: String,
    dueAtEpochMillis: Long,
    theme: CountdownTheme,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    corner: Dp = FaceCorner,
) {
    val units = rememberCountdownUnits(dueAtEpochMillis, live = !compact)
    val spoken = "$title، ${countdownValueLine(units, includeSeconds = false)}"
    // The face is one image for a screen reader: the title and the time left, without the seconds.
    val surface = modifier
        .fillMaxWidth()
        .height(if (compact) 128.dp else 204.dp)
        .clip(RoundedCornerShape(corner))
        .clearAndSetSemantics { contentDescription = spoken }
    val face = FaceSpec(units, if (compact) 0.66f else 1f, moving = !compact)
    Box(surface) {
        when (theme) {
            CountdownTheme.MARBLE_ORB -> MarbleOrbFace(face)
            CountdownTheme.AURORA_VEIL -> AuroraVeilFace(face)
            CountdownTheme.NEON_GRID -> NeonGridFace(face)
            CountdownTheme.FLIP_STUDIO -> FlipStudioFace(face)
            CountdownTheme.GLASS_LAYERS -> GlassLayersFace(face)
            CountdownTheme.ORBITAL_RINGS -> OrbitalRingsFace(face)
            CountdownTheme.TERMINAL_MATRIX -> TerminalMatrixFace(face)
            CountdownTheme.LIQUID_TIDE -> LiquidTideFace(face)
            CountdownTheme.PAPER_TYPE -> PaperTypeFace(face)
            CountdownTheme.STELLAR_NIGHT -> StellarNightFace(face)
            CountdownTheme.MOMENT_BLOCKS -> MomentBlocksFace(face)
            CountdownTheme.DIAL_GAUGE -> DialGaugeFace(face)
        }
    }
}

/** What a face needs: the time, how big it is drawn, and whether its scene moves. */
private class FaceSpec(val units: CountdownUnits, val scale: Float, val moving: Boolean) {
    fun of(size: Dp): Dp = size * scale
}

// ---------------------------------------------------------------- shared readings

/** A phase between 0 and 1 for the scene. Read it in the draw phase. */
@Composable
private fun phase(face: FaceSpec, millis: Int, label: String, turns: Boolean = false): State<Float> {
    val resumed = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.RESUMED)
    if (!face.moving || !resumed || LocalReduceMotion.current) return remember { mutableFloatStateOf(0.35f) }
    return rememberInfiniteTransition(label).animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(millis, easing = if (turns) LinearEasing else FastOutSlowInEasing),
            if (turns) RepeatMode.Restart else RepeatMode.Reverse,
        ),
        label = label,
    )
}

@Composable
private fun digits(value: Long, pad: Int = 1): String {
    val mode = LocalNumeralMode.current
    return remember(value, pad, mode) { TextNormalizer.formatDigits(value.toString().padStart(pad, '0'), mode) }
}

@Composable
private fun clock(units: CountdownUnits): String {
    val mode = LocalNumeralMode.current
    return remember(units, mode) {
        fun two(value: Int) = value.toString().padStart(2, '0')
        TextNormalizer.formatDigits("${two(units.hours)}:${two(units.minutes)}:${two(units.seconds)}", mode)
    }
}

/**
 * The reading most faces share: the days large with their word, the clock under them. On the last day
 * the clock itself becomes the large number, and at the end one line says so.
 */
@Composable
private fun Reading(
    face: FaceSpec,
    ink: Color,
    soft: Color,
    modifier: Modifier = Modifier,
    align: Alignment.Horizontal = Alignment.Start,
    big: Dp = 82.dp,
    small: Dp = 27.dp,
    weight: FontWeight = FontWeight.SemiBold,
    smallWeight: FontWeight = weight,
    shadow: Shadow? = null,
    caret: @Composable () -> Unit = {},
) {
    val units = face.units
    Column(modifier, horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(face.of(18.dp))) {
        when {
            units.isFinished -> Finished(face, ink)
            units.days > 0L -> {
                Row(Modifier.shrinkToWidth(if (align == Alignment.CenterHorizontally) 0.5f else 0f)) {
                    CounterDigits(digits(units.days), face.of(big), Modifier.alignByBaseline(), color = ink, weight = weight, shadow = shadow)
                    Text(
                        stringResource(if (units.days == 1L) R.string.countdown_unit_day_one else R.string.countdown_unit_days_inline),
                        style = unitStyle(face, 19.dp),
                        color = soft,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline().padding(start = face.of(8.dp)),
                    )
                }
                Row(Modifier.shrinkToWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CounterDigits(clock(units), face.of(small), color = soft, weight = smallWeight, shadow = shadow)
                    caret()
                }
            }
            else -> Row(Modifier.shrinkToWidth(), verticalAlignment = Alignment.CenterVertically) {
                CounterDigits(clock(units), face.of(big * 0.72f), color = ink, weight = weight, shadow = shadow)
                caret()
            }
        }
    }
}

/** The word under or beside a number. It belongs to the picture, so it scales with the face. */
@Composable
private fun unitStyle(face: FaceSpec, size: Dp): TextStyle {
    val height = with(androidx.compose.ui.platform.LocalDensity.current) { face.of(size).toSp() }
    return MaterialTheme.typography.titleMedium.copy(fontSize = height, lineHeight = height * 1.3f, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Finished(face: FaceSpec, ink: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(face.of(8.dp))) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = ink, modifier = Modifier.size(face.of(44.dp)))
        Text(stringResource(R.string.countdown_finished), style = unitStyle(face, 24.dp), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A digit card, panel or block with its unit: the four of them make a face without a big number. */
@Composable
private fun Units(face: FaceSpec, content: @Composable RowScope.(index: Int, value: String, unit: String, share: Float) -> Unit) {
    val units = face.units
    if (units.isFinished) return
    Row(
        Modifier.fillMaxSize().padding(horizontal = face.of(18.dp), vertical = face.of(20.dp)),
        horizontalArrangement = Arrangement.spacedBy(face.of(10.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content(0, digits(units.days, 2), stringResource(if (units.days == 1L) R.string.countdown_unit_day_one else R.string.countdown_unit_days_inline), (units.days % 30L) / 30f)
        content(1, digits(units.hours.toLong(), 2), stringResource(R.string.countdown_unit_hours), units.hours / 24f)
        content(2, digits(units.minutes.toLong(), 2), stringResource(R.string.countdown_unit_minutes), units.minutes / 60f)
        content(3, digits(units.seconds.toLong(), 2), stringResource(R.string.countdown_unit_seconds), units.seconds / 60f)
    }
}

/** The end of a face without a big number. [plate] is the material its numbers stood on. */
@Composable
private fun BoxScope.CentredFinish(face: FaceSpec, ink: Color, plate: Modifier = Modifier) {
    if (!face.units.isFinished) return
    Box(
        Modifier.align(Alignment.Center).then(plate).padding(horizontal = face.of(34.dp), vertical = face.of(20.dp)),
        contentAlignment = Alignment.Center,
    ) { Finished(face, ink) }
}

/** Where a scene puts its object: on the trailing side, because the number starts at the leading one. */
private fun DrawScope.trailing(fraction: Float): Float =
    size.width * if (layoutDirection == LayoutDirection.Rtl) 1f - fraction else fraction

private fun DrawScope.glow(color: Color, centre: Offset, radius: Float, alpha: Float) = drawCircle(
    Brush.radialGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.35f), Color.Transparent), centre, radius),
    radius,
    centre,
)

// ---------------------------------------------------------------- 1. Marble orb

@Composable
private fun BoxScope.MarbleOrbFace(face: FaceSpec) {
    val turn = phase(face, 11_000, "orb")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(Color(0xFF2A2350), Color(0xFF120E26)), Offset.Zero, Offset(size.width, size.height)))
        val radius = size.minDimension * 0.36f
        val centre = Offset(trailing(0.79f), size.height * 0.5f)
        glow(Color(0xFF8E7BFF), centre, radius * 2.1f, 0.42f)
        // Contact shadow: the marble rests on something instead of floating in the card.
        drawOval(
            Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent), Offset(centre.x, centre.y + radius * 1.12f), radius * 0.9f),
            Offset(centre.x - radius * 0.9f, centre.y + radius * 0.96f),
            Size(radius * 1.8f, radius * 0.32f),
        )
        val ball = Path().apply { addOval(androidx.compose.ui.geometry.Rect(centre, radius)) }
        clipPath(ball) {
            drawRect(
                Brush.radialGradient(
                    0f to Color(0xFFF4F0FF),
                    0.32f to Color(0xFFC9BCFF),
                    0.68f to Color(0xFF7C68DC),
                    1f to Color(0xFF2C2262),
                    center = centre - Offset(radius * 0.36f, radius * 0.42f),
                    radius = radius * 1.75f,
                ),
            )
            // Veins. They drift slowly, so the stone turns without a visible axis.
            val drift = (turn.value - 0.5f) * radius * 0.5f
            VEINS.forEachIndexed { index, vein ->
                val path = Path().apply {
                    moveTo(centre.x - radius * 1.1f, centre.y + radius * vein[0] + drift * 0.6f)
                    cubicTo(
                        centre.x - radius * 0.4f + drift, centre.y + radius * vein[1],
                        centre.x + radius * 0.3f - drift, centre.y + radius * vein[2],
                        centre.x + radius * 1.1f, centre.y + radius * vein[3] - drift * 0.6f,
                    )
                }
                drawPath(path, Color.White.copy(alpha = 0.42f - index * 0.07f), style = Stroke(radius * (0.045f - index * 0.007f), cap = StrokeCap.Round))
                drawPath(path, Color.White.copy(alpha = 0.10f), style = Stroke(radius * 0.16f, cap = StrokeCap.Round))
            }
            // The dark side, and the light that comes back from below.
            drawRect(Brush.radialGradient(0.62f to Color.Transparent, 1f to Color(0xFF0E0A22).copy(alpha = 0.78f), center = centre - Offset(radius * 0.22f, radius * 0.28f), radius = radius * 1.32f))
            glow(Color(0xFFB7A6FF), centre + Offset(radius * 0.42f, radius * 0.72f), radius * 0.62f, 0.5f)
        }
        glow(Color.White, centre - Offset(radius * 0.38f, radius * 0.46f), radius * 0.34f, 0.95f)
        drawCircle(Color.White.copy(alpha = 0.22f), radius - 0.5.dp.toPx(), centre, style = Stroke(1.dp.toPx()))
    }
    Reading(face, Color.White, Color(0xFFCFC5F7), Modifier.align(Alignment.CenterStart).fillMaxWidth(0.535f).padding(start = face.of(22.dp)))
}

private val VEINS = listOf(
    floatArrayOf(-0.35f, -0.85f, 0.35f, -0.15f),
    floatArrayOf(0.25f, 0.75f, -0.25f, 0.45f),
    floatArrayOf(-0.75f, -0.20f, -0.55f, -0.70f),
    floatArrayOf(0.70f, 0.30f, 0.95f, 0.15f),
)

// ---------------------------------------------------------------- 2. Aurora veil

@Composable
private fun BoxScope.AuroraVeilFace(face: FaceSpec) {
    val sway = phase(face, 9_000, "aurora")
    val stars = remember { stars(38, 5) }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF050B1E), Color(0xFF0C2340), Color(0xFF123A4C))))
        stars.forEach { (x, y, r) -> drawCircle(Color.White.copy(alpha = 0.25f + r * 0.5f), (0.5f + r * 0.8f).dp.toPx(), Offset(x * size.width, y * size.height * 0.7f)) }
        val move = sway.value - 0.5f
        CURTAINS.forEach { (color, base, tall, speed) ->
            // A curtain is a row of soft vertical rays that hang from one waving edge.
            // They stand edge to edge on whole pixels; overlapping ones showed as dark bars.
            val rays = 72
            repeat(rays) { index ->
                val t = index / (rays - 1f)
                val wave = sin(t * 5.4f + speed * 7f + move * speed * 3f) * 0.10f + sin(t * 11f - move * 4f) * 0.03f
                val foot = size.height * (base + wave)
                val height = size.height * (tall + sin(t * 9f + speed * 5f + move * 2.5f) * 0.08f)
                val left = (size.width * index / rays).roundToInt().toFloat()
                val wide = (size.width * (index + 1) / rays).roundToInt() - left
                val shine = 0.62f + 0.24f * sin(t * 41f + speed * 9f + move * 3f) + 0.14f * sin(t * 97f - move * 5f)
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.72f to color.copy(alpha = 0.30f),
                        0.95f to color.copy(alpha = 0.55f),
                        1f to Color.Transparent,
                        startY = foot - height,
                        endY = foot,
                    ),
                    Offset(left, foot - height),
                    Size(wide, height),
                    blendMode = BlendMode.Plus,
                    alpha = shine,
                )
            }
        }
        // Hills, so the sky has a ground.
        listOf(Triple(0.86f, 0.05f, Color(0xFF0A1C2B)), Triple(0.93f, 0.035f, Color(0xFF050E18))).forEachIndexed { index, (base, tall, color) ->
            val hill = Path().apply {
                moveTo(0f, size.height)
                var x = 0f
                while (x <= size.width + 1f) {
                    lineTo(x, size.height * (base - tall * sin(x / size.width * 7f + index * 2.2f) - tall * 0.5f * sin(x / size.width * 17f + index)))
                    x += size.width / 60f
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(hill, color)
        }
    }
    Reading(
        face, Color.White, Color(0xFFD5FFF3), Modifier.align(Alignment.Center).padding(bottom = face.of(12.dp)), Alignment.CenterHorizontally,
        big = 86.dp, weight = FontWeight.Light, smallWeight = FontWeight.SemiBold, shadow = Shadow(Color(0xB0041018), blurRadius = 18f),
    )
}

private class Curtain(val color: Color, val base: Float, val tall: Float, val speed: Float) {
    operator fun component1() = color
    operator fun component2() = base
    operator fun component3() = tall
    operator fun component4() = speed
}

private val CURTAINS = listOf(
    Curtain(Color(0xFF6B4BE0), 0.58f, 0.50f, 0.7f),
    Curtain(Color(0xFF22C7A0), 0.70f, 0.56f, 1.0f),
    Curtain(Color(0xFF63F2B6), 0.80f, 0.34f, 1.6f),
)

private fun stars(count: Int, seed: Int): List<Triple<Float, Float, Float>> {
    val random = Random(seed)
    return List(count) { Triple(random.nextFloat(), random.nextFloat(), random.nextFloat()) }
}

// ---------------------------------------------------------------- 3. Neon grid

@Composable
private fun BoxScope.NeonGridFace(face: FaceSpec) {
    val roll = phase(face, 2_600, "grid", turns = true)
    Canvas(Modifier.fillMaxSize()) {
        val horizon = size.height * 0.64f
        drawRect(Brush.verticalGradient(0f to Color(0xFF12032E), 0.7f to Color(0xFF4A0D63), 1f to Color(0xFF7A1B73), endY = horizon), size = Size(size.width, horizon))
        val sun = Offset(trailing(0.76f), horizon - size.height * 0.10f)
        val radius = size.height * 0.36f
        glow(Color(0xFFFF4FA0), sun, radius * 1.9f, 0.45f)
        clipRect(bottom = horizon) {
            drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFD36B), Color(0xFFFF7A59), Color(0xFFFF2E93)), sun.y - radius, sun.y + radius), radius, sun)
            // Slats that get thicker towards the horizon.
            repeat(6) { index ->
                val t = index / 5f
                val y = sun.y - radius * 0.12f + radius * 0.98f * t
                drawRect(Color(0xFF55105F), Offset(sun.x - radius, y), Size(radius * 2f, (1.5f + 4.5f * t).dp.toPx() * face.scale))
            }
        }
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2A0A4C), Color(0xFF0A0420)), horizon, size.height), Offset(0f, horizon), Size(size.width, size.height - horizon))
        val line = Color(0xFF35E6F2)
        repeat(9) { index ->
            val t = (index + roll.value) / 9f
            drawLine(line.copy(alpha = 0.15f + 0.6f * t), Offset(0f, horizon + (size.height - horizon) * t * t), Offset(size.width, horizon + (size.height - horizon) * t * t), 1.dp.toPx())
        }
        repeat(21) { index ->
            val t = index / 20f - 0.5f
            drawLine(
                Brush.verticalGradient(listOf(line.copy(alpha = 0.10f), line.copy(alpha = 0.6f)), horizon, size.height),
                Offset(size.width * (0.5f + t * 0.9f), horizon), Offset(size.width * (0.5f + t * 4.2f), size.height), 1.dp.toPx(),
            )
        }
        glow(line, Offset(size.width / 2f, horizon), size.width * 0.5f, 0.10f)
        drawLine(line, Offset(0f, horizon), Offset(size.width, horizon), 1.5.dp.toPx())
    }
    Reading(
        face, Color.White, Color(0xFF9CF7FF),
        // The last line stands in the sky; the horizon would run through its letters.
        Modifier.align(Alignment.CenterStart).fillMaxWidth(0.53f).padding(start = face.of(22.dp), bottom = if (face.units.isFinished) face.of(38.dp) else 0.dp),
        weight = FontWeight.Bold, smallWeight = FontWeight.SemiBold, shadow = Shadow(Color(0xFFFF2E93), blurRadius = 22f),
    )
}

// ---------------------------------------------------------------- 4. Flip studio

@Composable
private fun BoxScope.FlipStudioFace(face: FaceSpec) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF3F1EC), Color(0xFFDDD8CE))))
        // The edge of the desk.
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x1F5B4C33)), size.height * 0.62f, size.height), Offset(0f, size.height * 0.62f), Size(size.width, size.height * 0.38f))
    }
    Units(face) { _, value, unit, _ ->
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(face.of(10.dp))) {
            FlipCard(value, face)
            Text(unit, style = unitStyle(face, 14.dp), color = Color(0xFF5B5548), maxLines = 1)
        }
    }
    CentredFinish(
        face,
        Color(0xFFF7F5F0),
        Modifier.clip(RoundedCornerShape(face.of(14.dp))).drawBehind {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF3A3A3C), Color(0xFF242425))))
            drawRect(Color(0xFF0C0C0D), Offset(0f, size.height / 2f - 1.dp.toPx()), Size(size.width, 2.dp.toPx() * face.scale))
        },
    )
}

/**
 * A split-flap card. The upper leaf of the old number falls over the hinge, turns into the lower leaf
 * of the new one and lands; what lies behind and under it is already in place.
 */
@Composable
private fun FlipCard(value: String, face: FaceSpec) {
    var shown by remember { mutableStateOf(value) }
    // A new number starts with a new leaf, so not even one frame shows it before the leaf falls.
    val fall = remember(value) { Animatable(0f) }
    val still = !face.moving || LocalReduceMotion.current
    LaunchedEffect(value, still) {
        if (value == shown) return@LaunchedEffect
        if (!still) {
            fall.animateTo(0.5f, tween(170, easing = FastOutLinearInEasing))
            fall.animateTo(1f, tween(210, easing = LinearOutSlowInEasing))
        }
        shown = value
    }
    val height = face.of(108.dp)
    val shape = RoundedCornerShape(face.of(14.dp))
    Box(
        Modifier.fillMaxWidth().height(height).drawWithContent {
            // Two soft layers instead of an elevation: the card stands on the desk, lit from above.
            repeat(3) { step ->
                val grow = (step + 1) * 2.dp.toPx()
                drawRoundRect(Color(0xFF4B3F2A).copy(alpha = 0.07f), Offset(-grow * 0.4f, grow), Size(size.width + grow * 0.8f, size.height), CornerRadius(14.dp.toPx() * face.scale))
            }
            drawContent()
        }.clip(shape),
    ) {
        val moving = !still && value != shown
        Leaf(value, face, height, upper = true)
        Leaf(if (moving) shown else value, face, height, upper = false)
        if (moving) {
            val first = fall.value < 0.5f
            Leaf(
                if (first) shown else value, face, height, upper = first,
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    cameraDistance = 14f * density
                    rotationX = if (fall.value < 0.5f) -180f * fall.value else 180f * (1f - fall.value)
                },
                shade = if (first) fall.value else 1f - fall.value,
            )
        }
        // The hinge.
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(face.of(2.dp)).background(Color(0xFF0C0C0D)))
    }
}

/** One half of a flip card: the whole number, clipped at the hinge. */
@Composable
private fun Leaf(value: String, face: FaceSpec, height: Dp, upper: Boolean, modifier: Modifier = Modifier, shade: Float = 0f) {
    Box(
        modifier.fillMaxWidth().height(height).drawWithContent {
            val top = if (upper) 0f else size.height / 2f
            clipRect(top = top, bottom = top + size.height / 2f) {
                drawRect(
                    if (upper) Brush.verticalGradient(listOf(Color(0xFF3A3A3D), Color(0xFF2A2A2C)), 0f, size.height / 2f)
                    else Brush.verticalGradient(listOf(Color(0xFF212123), Color(0xFF2C2C2F)), size.height / 2f, size.height),
                )
                this@drawWithContent.drawContent()
                if (shade > 0f) drawRect(Color.Black.copy(alpha = shade * 0.7f))
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        CounterDigits(value, face.of(50.dp), Modifier.padding(horizontal = face.of(4.dp)).shrinkToWidth(), color = Color(0xFFF7F5F0), weight = FontWeight.SemiBold, rolls = false)
    }
}

// ---------------------------------------------------------------- 5. Glass layers

@Composable
private fun BoxScope.GlassLayersFace(face: FaceSpec) {
    val drift = phase(face, 10_000, "glass")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(Color(0xFF3D5AF1), Color(0xFF7A4BE8), Color(0xFFDB5BA8)), Offset.Zero, Offset(size.width, size.height)))
        val t = drift.value
        glow(Color(0xFF7FE7FF), Offset(size.width * (0.14f + t * 0.10f), size.height * 0.18f), size.height * 0.78f, 0.85f)
        glow(Color(0xFFFFB86B), Offset(size.width * (0.92f - t * 0.10f), size.height * 0.92f), size.height * 0.80f, 0.85f)
        glow(Color(0xFFB79BFF), Offset(size.width * 0.56f, size.height * (0.40f + t * 0.12f)), size.height * 0.62f, 0.55f)
    }
    Units(face) { _, value, unit, _ ->
        val shape = RoundedCornerShape(face.of(20.dp))
        Column(
            Modifier
                .weight(1f)
                .height(face.of(132.dp))
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0x59FFFFFF), Color(0x2EFFFFFF))))
                .border(1.dp, Brush.verticalGradient(listOf(Color(0xB3FFFFFF), Color(0x26FFFFFF))), shape),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(face.of(14.dp), Alignment.CenterVertically),
        ) {
            CounterDigits(value, face.of(44.dp), Modifier.padding(horizontal = face.of(6.dp)).shrinkToWidth(), color = Color.White, shadow = Shadow(Color(0x66241A66), Offset(0f, 2f), 8f))
            Text(unit, style = unitStyle(face, 14.dp).copy(shadow = Shadow(Color(0x66241A66), Offset(0f, 1f), 6f)), color = Color.White, maxLines = 1)
        }
    }
    val panel = RoundedCornerShape(face.of(20.dp))
    CentredFinish(
        face,
        Color.White,
        Modifier.clip(panel)
            .background(Brush.verticalGradient(listOf(Color(0x59FFFFFF), Color(0x2EFFFFFF))))
            .border(1.dp, Brush.verticalGradient(listOf(Color(0xB3FFFFFF), Color(0x26FFFFFF))), panel),
    )
}

// ---------------------------------------------------------------- 6. Orbital rings

@Composable
private fun BoxScope.OrbitalRingsFace(face: FaceSpec) {
    val units = face.units
    // Closed rings say "done"; empty ones would look like a countdown that has not started.
    val shares = if (units.isFinished) listOf(1f, 1f, 1f, 1f) else listOf((units.days % 30L) / 30f, units.hours / 24f, units.minutes / 60f, units.seconds / 60f)
    // The seconds ring sweeps instead of jumping, except at the turn of a minute.
    val sweep by animateFloatAsState(shares[3], if (face.moving && !LocalReduceMotion.current && units.seconds < 59) tween(900, easing = LinearEasing) else tween(0), label = "seconds")
    Box(Modifier.fillMaxSize().background(Color(0xFF0B0B0F)))
    Row(
        Modifier.fillMaxSize().padding(horizontal = face.of(22.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(face.of(24.dp)),
    ) {
        Canvas(Modifier.size(face.of(156.dp))) {
            val stroke = 13.dp.toPx() * face.scale
            val step = stroke + 3.dp.toPx() * face.scale
            RING_COLOURS.forEachIndexed { index, (from, to) ->
                val inset = stroke / 2f + index * step
                val box = Size(size.width - inset * 2f, size.height - inset * 2f)
                val share = (if (index == 3) sweep else shares[index]).coerceIn(0.004f, 1f)
                drawArc(to.copy(alpha = 0.20f), 0f, 360f, false, Offset(inset, inset), box, style = Stroke(stroke))
                val sign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                rotate(-90f) {
                    drawArc(
                        Brush.sweepGradient(if (sign > 0) listOf(from, to, from) else listOf(from, to, from).reversed(), center),
                        0f, sign * 360f * share, false, Offset(inset, inset), box, style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
        if (units.isFinished) {
            Finished(face, Color.White)
        } else {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(face.of(10.dp))) {
                val values = listOf(digits(units.days), digits(units.hours.toLong(), 2), digits(units.minutes.toLong(), 2), digits(units.seconds.toLong(), 2))
                val words = listOf(
                    stringResource(if (units.days == 1L) R.string.countdown_unit_day_one else R.string.countdown_unit_days_inline),
                    stringResource(R.string.countdown_unit_hours),
                    stringResource(R.string.countdown_unit_minutes),
                    stringResource(R.string.countdown_unit_seconds),
                )
                values.forEachIndexed { index, value ->
                    Row(horizontalArrangement = Arrangement.spacedBy(face.of(8.dp))) {
                        CounterDigits(value, face.of(30.dp), Modifier.alignByBaseline(), color = RING_COLOURS[index].second, weight = FontWeight.SemiBold)
                        Text(words[index], style = unitStyle(face, 15.dp), color = Color(0xFFB9BAC4), maxLines = 1, modifier = Modifier.alignByBaseline())
                    }
                }
            }
        }
    }
}

private val RING_COLOURS = listOf(
    Color(0xFFE0195B) to Color(0xFFFF5C8D),
    Color(0xFFF27A1A) to Color(0xFFFFB65C),
    Color(0xFF18B77E) to Color(0xFF63EDB0),
    Color(0xFF1F9BE8) to Color(0xFF6FD6FF),
)

// ---------------------------------------------------------------- 7. Terminal

@Composable
private fun BoxScope.TerminalMatrixFace(face: FaceSpec) {
    val blink = phase(face, 1_060, "caret", turns = true)
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFF07130C))
        glow(Color(0xFF1C7A43), Offset(size.width / 2f, size.height * 0.62f), size.width * 0.62f, 0.38f)
        val bar = 28.dp.toPx() * face.scale
        drawRect(Color(0xFF14251B), size = Size(size.width, bar))
        listOf(Color(0xFFFF5F57), Color(0xFFFEBC2E), Color(0xFF28C840)).forEachIndexed { index, color ->
            drawCircle(color, 4.5.dp.toPx() * face.scale, Offset((18f + index * 16f).dp.toPx() * face.scale, bar / 2f))
        }
        var y = bar
        while (y < size.height) {
            drawRect(Color.Black.copy(alpha = 0.22f), Offset(0f, y), Size(size.width, 1.dp.toPx()))
            y += 3.dp.toPx()
        }
        drawRect(Brush.radialGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.45f), center = center, radius = size.width * 0.62f))
    }
    val ink = Color(0xFF7DFFAE)
    val light = Shadow(Color(0xCC2BE37A), blurRadius = 16f)
    Reading(
        face, ink, Color(0xFF55D98A), Modifier.align(Alignment.Center).padding(top = face.of(24.dp), start = face.of(20.dp), end = face.of(20.dp)),
        big = 76.dp, small = 28.dp, weight = FontWeight.Bold, smallWeight = FontWeight.SemiBold, shadow = light,
    ) {
        Canvas(Modifier.padding(start = face.of(8.dp)).size(face.of(12.dp), face.of(22.dp))) {
            if (blink.value < 0.5f || !face.moving) drawRect(ink)
        }
    }
}

// ---------------------------------------------------------------- 8. Liquid tide

@Composable
private fun BoxScope.LiquidTideFace(face: FaceSpec) {
    val roll = phase(face, 5_200, "tide", turns = true)
    // The day fills the glass: full at the start of a day, almost empty when it is over. At the very end
    // it stays below the line that says so.
    val level = if (face.units.isFinished) 0.20f else 0.30f + (face.units.totalSeconds % 86_400L) / 86_400f * 0.42f
    val water: (Size, Float, Float) -> Path = { size, shift, lift ->
        Path().apply {
            val top = size.height * (1f - level) - lift
            moveTo(0f, size.height)
            var x = 0f
            while (x <= size.width + 1f) {
                val t = x / size.width * 2f * PI.toFloat()
                lineTo(x, top + sin(t * 1.0f + (roll.value + shift) * 2f * PI.toFloat()) * size.height * 0.035f + sin(t * 2f - (roll.value + shift) * 2f * PI.toFloat()) * size.height * 0.014f)
                x += size.width / 72f
            }
            lineTo(size.width, size.height)
            close()
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF2FBFF), Color(0xFFD6F0FA))))
        drawPath(water(size, 0.42f, size.height * 0.05f), Color(0xFF7FD3EA).copy(alpha = 0.6f))
        val front = water(size, 0f, 0f)
        drawPath(front, Brush.verticalGradient(listOf(Color(0xFF2FA9D6), Color(0xFF0B5C9E)), size.height * (1f - level), size.height))
        clipPath(front) {
            BUBBLES.forEach { (x, r, speed) ->
                val up = (roll.value * speed + x * 3f) % 1f
                drawCircle(Color.White.copy(alpha = 0.28f * (1f - up)), r.dp.toPx() * face.scale, Offset(size.width * x, size.height * (1.02f - up * level)), style = Stroke(1.2.dp.toPx()))
            }
        }
    }
    // The number is dark in the air and white under water; the wave itself is the border.
    val place = Modifier.align(Alignment.Center)
    listOf(false, true).forEach { under ->
        Box(
            Modifier.matchParentSize().drawWithContent {
                clipPath(water(size, 0f, 0f), if (under) ClipOp.Intersect else ClipOp.Difference) { this@drawWithContent.drawContent() }
            },
        ) {
            Reading(face, if (under) Color.White else Color(0xFF07456F), if (under) Color(0xFFE4F7FF) else Color(0xFF0D5C8C), place, Alignment.CenterHorizontally, weight = FontWeight.Bold, smallWeight = FontWeight.SemiBold)
        }
    }
}

private val BUBBLES = listOf(
    Triple(0.08f, 3.0f, 1f), Triple(0.19f, 5.0f, 2f), Triple(0.33f, 2.4f, 1f), Triple(0.47f, 4.0f, 2f),
    Triple(0.61f, 2.8f, 1f), Triple(0.74f, 5.4f, 1f), Triple(0.88f, 3.4f, 2f), Triple(0.95f, 2.2f, 1f),
)

// ---------------------------------------------------------------- 9. Paper

@Composable
private fun BoxScope.PaperTypeFace(face: FaceSpec) {
    val units = face.units
    val grain = remember { stars(150, 21) }
    val red = Color(0xFFC8372D)
    val ink = Color(0xFF26211A)
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(Color(0xFFEFE5D2), Color(0xFFDCCDB2)), Offset.Zero, Offset(size.width, size.height)))
        grain.forEach { (x, y, r) -> drawCircle(Color(0xFF7A6440).copy(alpha = 0.05f + r * 0.09f), (0.3f + r * 0.6f).dp.toPx(), Offset(x * size.width, y * size.height)) }
    }
    if (units.isFinished) {
        // A stamp on the page, set by hand and so not quite straight.
        CentredFinish(face, red, Modifier.rotate(-5f).border(face.of(3.dp), red, RoundedCornerShape(face.of(12.dp))))
        return
    }
    Row(Modifier.fillMaxSize().padding(horizontal = face.of(24.dp)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(face.of(22.dp))) {
        // A tear-off calendar sheet with the days on it.
        val last = units.days <= 0L
        Column(
            Modifier
                .width(face.of(132.dp))
                .height(face.of(150.dp))
                .drawWithContent {
                    val curve = CornerRadius(14.dp.toPx() * face.scale)
                    val step = 4.dp.toPx() * face.scale
                    drawRoundRect(Color(0xFF6B5636).copy(alpha = 0.16f), Offset(0f, step * 1.7f), size, curve)
                    drawRoundRect(Color(0xFFEDE3CE), Offset(0f, step), size, curve)
                    drawRoundRect(Color(0xFFFBF6EA), Offset.Zero, size, curve)
                    drawContent()
                    val band = 34.dp.toPx() * face.scale
                    listOf(0.28f, 0.72f).forEach { x ->
                        drawCircle(Color(0xFF8E2018), 4.dp.toPx() * face.scale, Offset(size.width * x, band / 2f))
                    }
                }
                .clip(RoundedCornerShape(face.of(14.dp))),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(face.of(34.dp)).background(red))
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CounterDigits(digits(if (last) units.hours.toLong() else units.days), face.of(78.dp), Modifier.padding(horizontal = face.of(10.dp)).shrinkToWidth(), color = ink, weight = FontWeight.Bold)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(face.of(10.dp))) {
            Text(
                stringResource(if (last) R.string.countdown_unit_hours else if (units.days == 1L) R.string.countdown_unit_day_one else R.string.countdown_unit_days_inline),
                style = unitStyle(face, 26.dp).copy(fontWeight = FontWeight.Bold),
                color = ink,
                maxLines = 1,
            )
            Box(Modifier.width(face.of(36.dp)).height(face.of(3.dp)).background(red))
            CounterDigits(clock(units), face.of(27.dp), Modifier.shrinkToWidth(), color = Color(0xFF6A5A40), weight = FontWeight.SemiBold)
        }
    }
}

// ---------------------------------------------------------------- 10. Stellar night

@Composable
private fun BoxScope.StellarNightFace(face: FaceSpec) {
    val twinkle = phase(face, 3_400, "stars")
    val stars = remember { stars(90, 11) }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(Color(0xFF05060F), Color(0xFF101638), Color(0xFF2A2158)), Offset(0f, 0f), Offset(size.width, size.height)))
        // The band of the galaxy.
        rotate(-18f) {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x3D8C7BFF), Color(0x2E6FD6FF), Color.Transparent), size.height * 0.18f, size.height * 0.92f), Offset(-size.width * 0.2f, 0f), Size(size.width * 1.4f, size.height))
        }
        stars.forEachIndexed { index, (x, y, r) ->
            val shine = if (index % 3 == 0) 0.35f + 0.65f * twinkle.value else 0.55f + r * 0.35f
            drawCircle(Color.White.copy(alpha = shine * (0.35f + r * 0.6f)), (0.45f + r * r * 1.3f).dp.toPx(), Offset(x * size.width, y * size.height))
        }
        val moon = Offset(trailing(0.85f), size.height * 0.27f)
        val radius = size.height * 0.13f
        glow(Color(0xFFFFE7B0), moon, radius * 3.2f, 0.30f)
        val crescent = Path().apply { addOval(androidx.compose.ui.geometry.Rect(moon, radius)) }
        val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(moon + Offset(radius * 0.46f, -radius * 0.24f), radius * 0.86f)) }
        clipPath(bite, ClipOp.Difference) { drawPath(crescent, Brush.linearGradient(listOf(Color(0xFFFFF4D6), Color(0xFFF2CF85)), moon - Offset(radius, radius), moon + Offset(radius, radius))) }
        val points = CONSTELLATION.map { (x, y) -> Offset(trailing(x), y * size.height) }
        points.zipWithNext().forEach { (a, b) -> drawLine(Color(0xFFB9C4FF).copy(alpha = 0.38f), a, b, 1.dp.toPx()) }
        points.forEach { point ->
            glow(Color(0xFFB9C4FF), point, 9.dp.toPx() * face.scale, 0.5f)
            drawCircle(Color.White, 2.dp.toPx() * face.scale, point)
        }
    }
    Reading(face, Color.White, Color(0xFFC9D0FF), Modifier.align(Alignment.CenterStart).fillMaxWidth(0.62f).padding(start = face.of(22.dp)), big = 86.dp, weight = FontWeight.Light, smallWeight = FontWeight.SemiBold)
}

private val CONSTELLATION = listOf(0.60f to 0.78f, 0.69f to 0.62f, 0.78f to 0.70f, 0.86f to 0.58f, 0.94f to 0.74f)

// ---------------------------------------------------------------- 11. Moment blocks

@Composable
private fun BoxScope.MomentBlocksFace(face: FaceSpec) {
    Box(Modifier.fillMaxSize().background(Color(0xFF17171C)))
    Units(face) { index, value, unit, share ->
        val (tone, dark) = BLOCK_COLOURS[index]
        val filled by animateFloatAsState(share.coerceIn(0.04f, 1f), com.marbledo.core.designsystem.MarbleMotion.spatial(), label = "block")
        Column(
            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(face.of(20.dp))).drawWithContent {
                drawRect(dark)
                // The block drains as its unit runs out.
                val top = size.height * (1f - filled)
                drawRect(Brush.verticalGradient(listOf(tone, tone.copy(alpha = 0.82f)), top, size.height), Offset(0f, top), Size(size.width, size.height - top))
                drawContent()
            }.padding(vertical = face.of(14.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CounterDigits(value, face.of(42.dp), Modifier.padding(horizontal = face.of(6.dp)).shrinkToWidth(), color = Color.White, weight = FontWeight.Bold, shadow = Shadow(Color(0x59000000), Offset(0f, 1f), 6f))
            Text(unit, style = unitStyle(face, 14.dp).copy(shadow = Shadow(Color(0x73000000), Offset(0f, 1f), 5f)), color = Color.White, maxLines = 1)
        }
    }
    // The four blocks run together into one.
    CentredFinish(
        face,
        Color.White,
        Modifier.fillMaxSize().padding(horizontal = face.of(18.dp), vertical = face.of(20.dp)).clip(RoundedCornerShape(face.of(20.dp)))
            .background(Brush.horizontalGradient(BLOCK_COLOURS.map { it.first })),
    )
}

private val BLOCK_COLOURS = listOf(
    Color(0xFFE8452F) to Color(0xFF4A1F1B),
    Color(0xFFC96A05) to Color(0xFF46300F),
    Color(0xFF1C8A4C) to Color(0xFF14371F),
    Color(0xFF2472E8) to Color(0xFF16294D),
)

// ---------------------------------------------------------------- 12. Dial gauge

@Composable
private fun BoxScope.DialGaugeFace(face: FaceSpec) {
    val units = face.units
    val still = !face.moving || LocalReduceMotion.current
    // The second hand glides; at the turn of a minute it starts again without running backwards.
    val hand by animateFloatAsState(units.seconds.toFloat(), if (still || units.seconds == 59) tween(0) else tween(960, easing = LinearEasing), label = "hand")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(Color(0xFF2B2F3A), Color(0xFF14161C)), Offset.Zero, Offset(size.width, size.height)))
        val centre = Offset(trailing(0.76f), size.height / 2f)
        val radius = size.minDimension * 0.41f
        drawCircle(Color.Black.copy(alpha = 0.35f), radius * 1.06f, centre + Offset(0f, radius * 0.06f))
        drawCircle(Brush.linearGradient(listOf(Color(0xFF8B8F9C), Color(0xFF33363F), Color(0xFF777B88)), centre - Offset(radius, radius), centre + Offset(radius, radius)), radius * 1.04f, centre)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF23262F), Color(0xFF0D0E13)), centre, radius), radius * 0.97f, centre)
        repeat(60) { index ->
            val angle = (index * 6f - 90f) * PI.toFloat() / 180f
            val major = index % 5 == 0
            val way = Offset(cos(angle), sin(angle))
            drawLine(
                if (major) Color.White else Color(0xFF6F7484),
                centre + way * (radius * if (major) 0.78f else 0.84f), centre + way * (radius * 0.90f),
                (if (major) 2.2f else 1f).dp.toPx() * face.scale, StrokeCap.Round,
            )
        }
        fun needle(turn: Float, long: Float, wide: Float, color: Color, tail: Float = 0f) {
            val angle = (turn * 360f - 90f) * PI.toFloat() / 180f
            val way = Offset(cos(angle), sin(angle))
            drawLine(color, centre - way * (radius * tail), centre + way * (radius * long), wide.dp.toPx() * face.scale, StrokeCap.Round)
        }
        needle((units.hours % 12 + units.minutes / 60f) / 12f, 0.46f, 5.5f, Color.White)
        needle((units.minutes + units.seconds / 60f) / 60f, 0.70f, 4f, Color.White)
        needle(hand / 60f, 0.80f, 1.8f, Color(0xFFFF9F0A), tail = 0.18f)
        drawCircle(Color(0xFFFF9F0A), 4.5.dp.toPx() * face.scale, centre)
        drawCircle(Color(0xFF14161C), 1.8.dp.toPx() * face.scale, centre)
        // A reflection over the glass.
        clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(centre, radius * 0.97f)) }) {
            drawCircle(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent), centre.y - radius, centre.y), radius * 1.1f, centre - Offset(radius * 0.25f, radius * 0.75f))
        }
    }
    Reading(face, Color.White, Color(0xFFFFC46B), Modifier.align(Alignment.CenterStart).fillMaxWidth(0.47f).padding(start = face.of(22.dp)), big = 78.dp, small = 26.dp)
}
