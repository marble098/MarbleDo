package com.marble098.marbledo.notifications

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.util.LruCache
import androidx.core.content.res.ResourcesCompat
import com.marbledo.core.designsystem.CounterBitmap
import kotlin.math.roundToInt

/**
 * The few pieces of the daily card that `RemoteViews` cannot draw by itself.
 *
 * A card may not run reflective tint calls, and SystemUI never loads a font out of an app, so every
 * shape in a theme colour and every large number arrives as a picture. Each picture is drawn at the
 * exact size of its view in `scripts/generate_notification_layouts.py`: nothing is scaled, so a
 * corner stays a circle and a digit stays sharp.
 */
internal object NotificationCardArtwork {
    /** `TILE`, `NUMERAL`, `DAY_MARK`, `DOT` and `MARK` in the generator. */
    const val TILE_DP = 44f
    private const val NUMERAL_MAX_WIDTH_DP = 50f
    const val NUMERAL_HEIGHT_DP = 38f
    const val DAY_MARK_DP = 28f
    private const val DOT_DP = 4f
    const val MARK_DP = 18f

    /** The width of a banner cap in the layout, which is also the radius of the card. */
    const val BAND_CAP_DP = 20f

    /** `BAND_HEIGHT` in the generator. A taller cap would stretch the band: see [bandCap]. */
    const val BAND_CAP_HEIGHT_DP = 54f

    private const val PROGRESS_DP = 3f

    // The tile is a small sheet of paper on the card, so it keeps its own two colours.
    private const val TILE_LIGHT = 0xFFFFFFFF.toInt()
    private const val TILE_DARK = 0xFF1A1A1D.toInt()
    private const val WEEKDAY_LIGHT = 0xFFD9281E.toInt()
    private const val WEEKDAY_DARK = 0xFFFF6A5E.toInt()

    private val cache = LruCache<String, Bitmap>(48)

    private fun cached(context: Context, key: String, widthDp: Float, heightDp: Float, draw: Canvas.(Float) -> Unit): Bitmap? = runCatching {
        val metrics = context.resources.displayMetrics
        val fullKey = "$key:${metrics.densityDpi}"
        synchronized(cache) { cache.get(fullKey)?.takeIf { !it.isRecycled }?.let { return@runCatching it } }
        val bitmap = Bitmap.createBitmap(
            (widthDp * metrics.density).roundToInt().coerceAtLeast(1),
            (heightDp * metrics.density).roundToInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        bitmap.density = metrics.densityDpi
        Canvas(bitmap).draw(metrics.density)
        synchronized(cache) { cache.put(fullKey, bitmap) }
        bitmap
    }.getOrNull()

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float) = paint(color).apply { style = Paint.Style.STROKE; strokeWidth = width }

    /**
     * The day as a calendar's own icon: [label] small and red over the number. It is the large icon of
     * the collapsed row and the lead of the classic card. On a public holiday the number is red too.
     */
    fun calendarTile(context: Context, label: String, dayDigits: String, holiday: Boolean, dark: Boolean): Bitmap? =
        cached(context, "tile:$label:$dayDigits:$holiday:$dark", TILE_DP, TILE_DP) { density ->
            val side = width.toFloat()
            val radius = side * 0.235f
            val line = density
            val red = if (dark) WEEKDAY_DARK else WEEKDAY_LIGHT
            drawRoundRect(RectF(0f, 0f, side, side), radius, radius, paint(if (dark) TILE_DARK else TILE_LIGHT))
            drawRoundRect(
                RectF(line / 2, line / 2, side - line / 2, side - line / 2), radius - line / 2, radius - line / 2,
                stroke(if (dark) 0x2EFFFFFF else 0x1F000000, line),
            )
            val word = paint(red).apply {
                typeface = NotificationArtwork.vazirTypeface(context, 700)
                textAlign = Paint.Align.CENTER
                textSize = side * 0.225f
            }
            // A long weekday ("چهارشنبه", "Wednesday") gets smaller instead of leaving the tile.
            val room = side * 0.86f
            val wide = word.measureText(label)
            if (wide > room) word.textSize *= room / wide
            drawText(label, side / 2, side * 0.3f, word)
            val ink = if (holiday) red else if (dark) Color.WHITE else 0xFF111114.toInt()
            // One size for every day, so "۸" does not look larger than "۲۸".
            val size = side * 0.56f
            NotificationArtwork.DigitRun(CounterBitmap.typeface(context, 600), dayDigits, 0.05f)
                .draw(this, size, centerX = side / 2, centerY = side * 0.665f, color = ink)
        }

    /** The day of the editorial look: one large light number, in a picture exactly as wide as it is. */
    fun numeral(context: Context, dayDigits: String, color: Int): Bitmap? = runCatching {
        val density = context.resources.displayMetrics.density
        val run = NotificationArtwork.DigitRun(CounterBitmap.typeface(context, 300), dayDigits, 0.05f)
        // A tall digit fills the height; "۵" and "۰" are short by nature and stay so beside it.
        val size = run.fittedSize(NUMERAL_MAX_WIDTH_DP * density, NUMERAL_HEIGHT_DP * density * 0.94f)
            .coerceAtMost(NUMERAL_HEIGHT_DP * density * 1.36f)
        val inkWidth = run.width(size)
        cached(context, "numeral:$dayDigits:$color", inkWidth / density + 1f, NUMERAL_HEIGHT_DP) {
            run.draw(this, size, width / 2f, height / 2f, color)
        }
    }.getOrNull()

    /** What stands behind a day of the strip: a disc for the day on the card, a ring for today. */
    fun dayMark(context: Context, color: Int, filled: Boolean): Bitmap? =
        cached(context, "day:$color:$filled", DAY_MARK_DP, DAY_MARK_DP) { density ->
            val center = width / 2f
            if (filled) drawCircle(center, center, center, paint(color))
            else drawCircle(center, center, center - density * 0.9f, stroke(color, density * 1.5f))
        }

    fun dot(context: Context, color: Int): Bitmap? = cached(context, "dot:$color", DOT_DP, DOT_DP) {
        drawCircle(width / 2f, width / 2f, width / 2f, paint(color))
    }

    /** The open circle that ticks a task off, as in a list of reminders. */
    fun tick(context: Context, color: Int): Bitmap? = cached(context, "tick:$color", MARK_DP, MARK_DP) { density ->
        val center = width / 2f
        drawCircle(center, center, center - density, stroke(color, density * 1.6f))
    }

    /** A white glyph on a small rounded tile, the way a settings row starts. */
    fun iconTile(context: Context, drawableRes: Int, fill: Int): Bitmap? =
        cached(context, "icon:$drawableRes:$fill", MARK_DP, MARK_DP) { density ->
            val side = width.toFloat()
            val radius = side * 0.27f
            drawRoundRect(RectF(0f, 0f, side, side), radius, radius, paint(fill))
            val glyph = ResourcesCompat.getDrawable(context.resources, drawableRes, context.theme) ?: return@cached
            val inset = (3f * density).roundToInt()
            glyph.setBounds(inset, inset, width - inset, height - inset)
            glyph.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
            glyph.draw(this)
        }

    /**
     * The line between the strip and the tasks. It is a hairline until something is done and then fills
     * from the edge the text starts at. [widthDp] only has to be close: the view stretches the picture by
     * a few percent, which no eye sees on a 3 dp line.
     */
    fun progress(context: Context, fraction: Float, accent: Int, track: Int, widthDp: Float, rtl: Boolean): Bitmap? {
        val steps = (fraction.coerceIn(0f, 1f) * 100).roundToInt()
        return cached(context, "progress:$steps:$accent:$track:$widthDp:$rtl", widthDp, PROGRESS_DP) { density ->
            val wide = width.toFloat()
            val high = height.toFloat()
            if (steps == 0) {
                drawRect(0f, (high - density) / 2, wide, (high + density) / 2, paint(track))
                return@cached
            }
            drawRoundRect(RectF(0f, 0f, wide, high), high / 2, high / 2, paint(track))
            val filled = (wide * steps / 100f).coerceAtLeast(high)
            val from = if (rtl) wide - filled else 0f
            drawRoundRect(RectF(from, 0f, from + filled, high), high / 2, high / 2, paint(accent))
        }
    }

    /**
     * One cap of the banner band: a strip as wide as the radius of the card whose outer top corner is
     * round. [left] is the cap on the left edge of the screen, whatever the direction of the text.
     *
     * It is exactly as tall as the band. An ImageView reports the height of its bitmap when it is
     * measured, and a 160 dp cap once stretched the banner to 160 dp of solid accent.
     */
    fun bandCap(context: Context, color: Int, left: Boolean): Bitmap? =
        cached(context, "cap:$color:$left", BAND_CAP_DP, BAND_CAP_HEIGHT_DP) {
            val radius = width.toFloat()
            // Twice as wide as the cap, so that only the outer corner falls inside the picture.
            val from = if (left) 0f else -radius
            drawRoundRect(RectF(from, 0f, from + 2 * radius, height + radius), radius, radius, paint(color))
        }

    /** The flat middle of the band: a plain colour, which no stretching can distort. */
    fun bandFill(context: Context, color: Int): Bitmap? = cached(context, "fill:$color", 4f, 4f) { drawColor(color) }
}
