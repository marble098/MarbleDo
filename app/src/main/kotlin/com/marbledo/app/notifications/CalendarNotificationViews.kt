package com.marble098.marbledo.notifications

import android.app.PendingIntent
import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import com.marble098.marbledo.R
import com.marbledo.core.designsystem.MarbleContrast
import java.time.LocalDate

/**
 * Turns a [NotificationCard] into the `RemoteViews` SystemUI draws.
 *
 * A custom view fails all or nothing: an action on an id the layout does not have, or a widget outside
 * the allowlist, drops the whole row with its status-bar icon. This builder therefore touches the ids
 * that belong to one look only inside `if (look.…) { … }`, and the tests read this file and compare it
 * with the eight layouts.
 *
 * **Colour is decided in one place.** The card is drawn inside SystemUI's shade, which follows the
 * wallpaper or the phone's own theme, so it paints its own plate and states every colour on top of it,
 * all from one [NotificationPalette] that was checked with [MarbleContrast].
 *
 * **Only first-class actions.** Colours arrive through `setTextColor`, `setImageViewResource` and
 * `setImageViewBitmap`, never through the reflective `setInt(…)` a locked-down SystemUI rejects.
 */
internal object CalendarNotificationViews {

    /** What a tap on each part of the card does. */
    class Taps(
        val calendar: PendingIntent,
        val habits: PendingIntent,
        val finance: PendingIntent,
        val day: (LocalDate) -> PendingIntent,
        val task: (Long) -> PendingIntent,
        val done: (Long) -> PendingIntent,
    )

    private class DayIds(val cell: Int, val name: Int, val mark: Int, val number: Int, val dot: Int)
    private class TaskIds(val row: Int, val tick: Int, val title: Int, val meta: Int)
    private class LineIds(val row: Int, val icon: Int, val text: Int, val meta: Int)

    private val DAYS = listOf(
        DayIds(R.id.notification_day_0, R.id.notification_day_0_name, R.id.notification_day_0_mark, R.id.notification_day_0_number, R.id.notification_day_0_dot),
        DayIds(R.id.notification_day_1, R.id.notification_day_1_name, R.id.notification_day_1_mark, R.id.notification_day_1_number, R.id.notification_day_1_dot),
        DayIds(R.id.notification_day_2, R.id.notification_day_2_name, R.id.notification_day_2_mark, R.id.notification_day_2_number, R.id.notification_day_2_dot),
        DayIds(R.id.notification_day_3, R.id.notification_day_3_name, R.id.notification_day_3_mark, R.id.notification_day_3_number, R.id.notification_day_3_dot),
        DayIds(R.id.notification_day_4, R.id.notification_day_4_name, R.id.notification_day_4_mark, R.id.notification_day_4_number, R.id.notification_day_4_dot),
        DayIds(R.id.notification_day_5, R.id.notification_day_5_name, R.id.notification_day_5_mark, R.id.notification_day_5_number, R.id.notification_day_5_dot),
        DayIds(R.id.notification_day_6, R.id.notification_day_6_name, R.id.notification_day_6_mark, R.id.notification_day_6_number, R.id.notification_day_6_dot),
    )
    private val TASKS = listOf(
        TaskIds(R.id.notification_task_row, R.id.notification_task_tick, R.id.notification_task_title, R.id.notification_task_meta),
        TaskIds(R.id.notification_task_second_row, R.id.notification_task_second_tick, R.id.notification_task_second_title, R.id.notification_task_second_meta),
    )
    private val OCCASIONS = LineIds(R.id.notification_occasions_row, R.id.notification_occasions_icon, R.id.notification_occasions_text, R.id.notification_occasions_meta)
    private val PAYMENT = LineIds(R.id.notification_payment_row, R.id.notification_payment_icon, R.id.notification_payment_text, R.id.notification_payment_meta)
    private val HABITS = LineIds(R.id.notification_habits_row, R.id.notification_habits_icon, R.id.notification_habits_text, R.id.notification_habits_meta)

    /** Room beside the card on a phone: the shade's own margins and the padding of its content. */
    private const val SHADE_MARGINS_DP = 72f

    private fun layout(look: NotificationLook, rtl: Boolean): Int = when (look) {
        NotificationLook.CLASSIC -> if (rtl) R.layout.notification_classic_rtl else R.layout.notification_classic_ltr
        NotificationLook.MINIMAL -> if (rtl) R.layout.notification_minimal_rtl else R.layout.notification_minimal_ltr
        NotificationLook.EDITORIAL -> if (rtl) R.layout.notification_editorial_rtl else R.layout.notification_editorial_ltr
        NotificationLook.BANNER -> if (rtl) R.layout.notification_banner_rtl else R.layout.notification_banner_ltr
    }

    /** The first task in bold. It is a span because the same view also says that there is no task. */
    private fun emphasized(title: String?): CharSequence? = title?.let {
        SpannableString(it).apply { setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
    }

    private fun plateRes(dark: Boolean): Int =
        if (dark) R.drawable.notification_card_plate_dark else R.drawable.notification_card_plate_light

    private fun hairlineRes(dark: Boolean): Int =
        if (dark) R.drawable.notification_hairline_dark else R.drawable.notification_hairline_light

    fun create(
        context: Context,
        card: NotificationCard,
        look: NotificationLook,
        colors: NotificationPalette,
        rtl: Boolean,
        taps: Taps? = null,
    ): RemoteViews {
        val accent = colors.accent.toInt()
        val onAccent = colors.onAccent.toInt()
        val text = colors.text.toInt()
        val muted = colors.muted.toInt()
        val urgent = colors.overdue.toInt()
        val state = card.state
        val stateHue = colors.stateHue(state).toInt()
        // The state's word and mark. On a pill both take the state's hue checked against the pill's
        // own fill; as a dot and a word they take the hue checked against the plate; on the band the
        // word is the band's ink and only the dot keeps the hue, lifted until it reads there.
        val stateInk = when {
            look.chipPill -> NotificationChipFills.ink(colors, state)
            look.band -> onAccent
            else -> stateHue
        }
        val stateMark = when {
            look.chipPill -> stateInk
            look.band -> MarbleContrast.readable(stateHue, accent, MarbleContrast.UI_MINIMUM)
            else -> stateHue
        }

        return RemoteViews(context.packageName, layout(look, rtl)).apply {
            fun bitmap(id: Int, picture: android.graphics.Bitmap?) {
                if (picture != null) setImageViewBitmap(id, picture)
            }
            fun show(id: Int, visible: Boolean) = setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)
            fun words(id: Int, value: CharSequence?, color: Int) {
                setTextViewText(id, value ?: "")
                setTextColor(id, color)
            }

            // The plate first. Every colour below was checked against this fill.
            setImageViewResource(R.id.notification_card_plate, plateRes(colors.isDark))
            setContentDescription(R.id.notification_root, card.spoken())

            // ---- the header: the date, the state, the other calendars ------------------------------
            words(R.id.notification_title, card.headline(look), if (look.band) onAccent else text)
            words(R.id.notification_dates, card.otherDates, if (look.band) onAccent else muted)
            words(R.id.notification_state_label, card.stateLabel, stateInk)
            bitmap(R.id.notification_state_icon, NotificationArtwork.tintedVector(
                context, if (look.chipPill) state.iconRes() else R.drawable.ic_notification_state_dot, stateMark,
            ))
            if (taps != null) setOnClickPendingIntent(R.id.notification_header, taps.calendar)
            if (look.chipPill) {
                setImageViewResource(R.id.notification_state_chip_plate, NotificationChipFills.drawable(state, colors.isDark))
            }
            if (look.badge) {
                bitmap(R.id.notification_badge, NotificationCardArtwork.calendarTile(context, card.weekday, card.dayNumber, card.isHoliday, colors.isDark))
            }
            if (look.numeral) {
                bitmap(R.id.notification_numeral, NotificationCardArtwork.numeral(context, card.dayNumber, if (card.isHoliday) urgent else accent))
            }
            if (look.headerDivider) {
                setImageViewResource(R.id.notification_header_divider, hairlineRes(colors.isDark))
            }
            if (look.band) {
                // Three slices: the caps are never scaled and the fill is flat. Which cap is on the
                // left depends on the direction of the layout.
                bitmap(R.id.notification_band_start, NotificationCardArtwork.bandCap(context, accent, left = !rtl))
                bitmap(R.id.notification_band_fill, NotificationCardArtwork.bandFill(context, accent))
                bitmap(R.id.notification_band_end, NotificationCardArtwork.bandCap(context, accent, left = rtl))
            }

            // ---- the strip: seven days, one of them on the card ------------------------------------
            DAYS.zip(card.days).forEach { (ids, day) ->
                words(ids.name, day.name, muted)
                words(ids.number, day.number, if (day.isShown) onAccent else if (day.isHoliday) urgent else text)
                if (day.isShown || day.isToday) bitmap(ids.mark, NotificationCardArtwork.dayMark(context, accent, filled = day.isShown))
                setViewVisibility(ids.mark, if (day.isShown || day.isToday) View.VISIBLE else View.INVISIBLE)
                bitmap(ids.dot, NotificationCardArtwork.dot(context, accent))
                setViewVisibility(ids.dot, if (day.isBusy) View.VISIBLE else View.INVISIBLE)
                setContentDescription(ids.cell, day.spoken)
                if (taps != null) setOnClickPendingIntent(ids.cell, taps.day(day.date))
            }

            // ---- the tasks -----------------------------------------------------------------------
            bitmap(R.id.notification_progress, NotificationCardArtwork.progress(
                context, card.progress, accent, if (colors.isDark) NOTIFICATION_HAIRLINE_DARK.toInt() else NOTIFICATION_HAIRLINE_LIGHT.toInt(),
                widthDp = (context.resources.configuration.screenWidthDp - SHADE_MARGINS_DP).coerceIn(240f, 480f), rtl = rtl,
            ))
            TASKS.forEachIndexed { index, ids ->
                val task = card.tasks.getOrNull(index)
                // Without a task the first row says so, and has nothing to tick.
                show(ids.row, task != null || index == 0)
                show(ids.tick, task != null)
                words(ids.title, if (index == 0) emphasized(task?.title) ?: card.emptyText else task?.title, if (task != null) text else muted)
                words(ids.meta, task?.due, if (task?.isLate == true) urgent else muted)
                show(ids.meta, task?.due != null)
                if (task != null) {
                    bitmap(ids.tick, NotificationCardArtwork.tick(context, if (task.isLate) urgent else muted))
                    setContentDescription(ids.tick, context.getString(R.string.notification_tick, task.title))
                    if (taps != null) {
                        setOnClickPendingIntent(ids.row, taps.task(task.id))
                        setOnClickPendingIntent(ids.tick, taps.done(task.id))
                    }
                }
            }

            // ---- the digest, hidden row by row and whole on an empty day ---------------------------
            show(R.id.notification_digest_container, card.lines.isNotEmpty())
            setImageViewResource(R.id.notification_digest_divider, hairlineRes(colors.isDark))
            fun line(ids: LineIds, line: NotificationLine?, icon: Int, fill: Int, valueInk: Int, tap: PendingIntent?) {
                show(ids.row, line != null)
                bitmap(ids.icon, NotificationCardArtwork.iconTile(context, icon, fill))
                words(ids.text, line?.text, text)
                words(ids.meta, line?.value, if (line?.isUrgent == true) urgent else valueInk)
                show(ids.meta, line?.value != null)
                if (line != null && tap != null) setOnClickPendingIntent(ids.row, tap)
            }
            line(OCCASIONS, card.occasions, R.drawable.ic_notification_occasion_star, NotificationTiles.OCCASION, colors.occasion.toInt(), taps?.calendar)
            line(PAYMENT, card.payment, R.drawable.ic_notification_payment, NotificationTiles.PAYMENT, muted, taps?.finance)
            line(HABITS, card.habits, R.drawable.ic_notification_habit, NotificationTiles.HABITS, muted, taps?.habits)
        }
    }
}

/**
 * The tiles behind the white marks of the digest, one colour for each kind. They are shapes and not
 * text, and each is dark enough for its white mark to stand out from it (3:1).
 */
internal object NotificationTiles {
    const val OCCASION = 0xFF8E4EC6.toInt()
    const val PAYMENT = 0xFF248A3D.toInt()
    const val HABITS = 0xFFC93400.toInt()
}
