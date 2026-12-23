package com.marbledo.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.res.ResourcesCompat
import com.marble098.marbledo.core.designsystem.R
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The digits of every countdown: Estedad, cut down to numbers by `scripts/generate_counter_font.py`.
 * Its Persian zero is a ring instead of a dot, so "۲۰" is never read as "۲", and all digits have one
 * width, so a running clock stands still. It has no letters; words stay in the app's own font.
 */
val CounterFontFamily: FontFamily = FontFamily(
    Font(R.font.counter_light, FontWeight.Light),
    Font(R.font.counter_medium, FontWeight.SemiBold),
    Font(R.font.counter_bold, FontWeight.Bold),
)

/**
 * A number that rolls instead of blinking. A digit that changes slides down out of its place while the
 * next one follows it in, as in the iOS timer; the others do not move. The size is in dp on purpose:
 * these are pictures of a number inside a fixed face, and the words around them follow the font size.
 */
@Composable
fun CounterDigits(
    text: String,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    weight: FontWeight = FontWeight.SemiBold,
    brush: Brush? = null,
    shadow: Shadow? = null,
    rolls: Boolean = true,
) {
    val still = !rolls || LocalReduceMotion.current
    val height = with(LocalDensity.current) { size.toSp() }
    val base = TextStyle(
        fontFamily = CounterFontFamily,
        fontWeight = weight,
        fontSize = height,
        lineHeight = height * 1.16f,
        shadow = shadow,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val style = if (brush != null) base.copy(brush = brush) else base.copy(color = color)
    // A clock reads left to right in Persian as well.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier.digitLine(size).clearAndSetSemantics { contentDescription = text }) {
            text.forEachIndexed { index, char ->
                // Counted from the end, so the seconds keep their place when the hours lose a digit.
                key(text.length - index) {
                    if (still || !char.isDigit()) {
                        BasicText(char.toString(), Modifier.digitBox(size), style = style, maxLines = 1, softWrap = false)
                    } else {
                        AnimatedContent(char, transitionSpec = { ROLL }, label = "counterDigit") { digit ->
                            BasicText(digit.toString(), Modifier.digitBox(size), style = style, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

/** Digits are this high, in parts of the font size. */
private const val DIGIT_RISE = 0.7f

/**
 * Cuts the line box of a digit to the digit itself. The font keeps room above and below for letters it
 * does not have, so without this a number sat too high in its card and far from the line under it.
 */
private fun Modifier.digitBox(size: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val height = (size.toPx() * DIGIT_RISE).roundToInt()
    layout(placeable.width, height) { placeable.place(0, height - placeable[FirstBaseline]) }
}

/** The baseline of the whole number. It is stated here, because a rolling digit would carry its own along. */
private fun Modifier.digitLine(size: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height, mapOf(FirstBaseline to (size.toPx() * DIGIT_RISE).roundToInt())) { placeable.place(0, 0) }
}

private val ROLL = ContentTransform(
    targetContentEnter = slideInVertically(IosMotion.spring(0.38f)) { -it * 3 / 5 } + fadeIn(tween(220, delayMillis = 40)),
    initialContentExit = slideOutVertically(IosMotion.spring(0.38f)) { it * 3 / 5 } + fadeOut(tween(150)),
    sizeTransform = SizeTransform(clip = false),
)

/** Draws content that is wider than its place smaller instead of cutting it. [along] is 0 for the left end. */
fun Modifier.shrinkToWidth(along: Float = 0.5f): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints(maxHeight = constraints.maxHeight))
    val fits = !constraints.hasBoundedWidth || placeable.width <= constraints.maxWidth
    val scale = if (fits) 1f else constraints.maxWidth.toFloat() / placeable.width
    val width = (placeable.width * scale).roundToInt().coerceAtLeast(constraints.minWidth)
    layout(width, (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(((width - placeable.width * scale) * along).roundToInt(), 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
        }
    }
}

/** The same digits as a picture, for the widget and the notification, which cannot load a font. */
object CounterBitmap {
    @Volatile private var faces: Map<Int, Typeface> = emptyMap()

    /** [weight] is 300, 600 or 700, as in [CounterFontFamily]. */
    fun typeface(context: Context, weight: Int = 600): Typeface = faces[weight] ?: run {
        val res = when {
            weight < 450 -> R.font.counter_light
            weight < 650 -> R.font.counter_medium
            else -> R.font.counter_bold
        }
        val face = runCatching { ResourcesCompat.getFont(context.applicationContext ?: context, res) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        faces = faces + (weight to face)
        face
    }

    /** [text] cropped to its own ink from the top to the bottom, so its box is exactly the digits. */
    fun draw(context: Context, text: String, sizePx: Float, color: Int, weight: Int = 600): Bitmap {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = typeface(context, weight)
            textSize = sizePx
            this.color = color
        }
        // Every digit of the font is at most this high, so two numbers in a row share one line.
        val rise = sizePx * 0.74f
        val drop = sizePx * 0.04f
        val width = ceil(paint.measureText(text)).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, ceil(rise + drop).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(text, 0f, rise, paint)
        return bitmap
    }
}
