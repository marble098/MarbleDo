package com.marble098.marbledo.notifications

import java.time.LocalDate

/** One day of the strip under the date. */
data class NotificationDay(
    val date: LocalDate,
    /** "شن" or "Sat". */
    val name: String,
    /** The Jalali day number, in the user's digits. */
    val number: String,
    val isToday: Boolean,
    /** The day the card is showing now. */
    val isShown: Boolean,
    val isHoliday: Boolean,
    /** An open task or a payment is due on it. */
    val isBusy: Boolean,
    /** The day in full with how much is due on it, for a screen reader. */
    val spoken: String,
)

/** One task on the card: its title, and when it is due in words that carry the day. */
data class NotificationTask(val id: Long, val title: String, val due: String?, val isLate: Boolean)

/** One line about the rest of the day, with its value at the end. */
data class NotificationLine(val text: String, val value: String? = null, val isUrgent: Boolean = false)

/**
 * Everything the daily card says, already in words.
 *
 * The shade renders it with `RemoteViews` and Settings renders it with Compose, so a string is made
 * once and reads the same in both.
 */
data class NotificationCard(
    /** The day the card is about: today, or the day that was tapped in the strip. */
    val date: LocalDate,
    val isToday: Boolean,
    /** "چهارشنبه ۲ دی ۱۴۰۵": the whole Jalali date. */
    val title: String,
    /** The same without the weekday, for the look whose tile already says it. */
    val dateTitle: String,
    /** "چهارشنبه · دی ۱۴۰۵", for the look that sets the day as a large number. */
    val monthTitle: String,
    val weekday: String,
    val dayNumber: String,
    /** The same day in the Gregorian and the lunar calendar. */
    val otherDates: String,
    /** The three calendars in one line without the years, for the collapsed row. */
    val collapsedTitle: String,
    val isHoliday: Boolean,
    val state: NotificationState,
    /** The state in words: "۲ عقب‌افتاده", "۴ کار", "فردا". */
    val stateLabel: String,
    /** How much of today's tasks is done, 0 to 1. */
    val progress: Float = 0f,
    /** The same in words, "۱ از ۴ امروز انجام شد"; null while nothing is done. */
    val progressLabel: String? = null,
    /** At most two: the late ones first, then today's by the clock. */
    val tasks: List<NotificationTask>,
    /** What the card says in the place of a task when there is none. */
    val emptyText: String,
    /** The day's occasions, or the next public holiday when there is room for it. */
    val occasions: NotificationLine? = null,
    /** The nearest payment with its amount. */
    val payment: NotificationLine? = null,
    val habits: NotificationLine? = null,
    val days: List<NotificationDay> = emptyList(),
    val mood: NotificationMood,
    /** Today's number for the status bar, in the calendar chosen for it. */
    val statusDigits: String,
) {
    /** The task the buttons act on. */
    val focus: NotificationTask? get() = tasks.firstOrNull()

    val lines: List<NotificationLine> get() = listOfNotNull(occasions, payment, habits)

    /** The first words of the header, which depend on what the look already shows beside them. */
    fun headline(look: NotificationLook): String = when {
        look.badge -> dateTitle
        look.numeral -> monthTitle
        else -> title
    }

    /** The whole card in the order it is drawn, for a screen reader. */
    fun spoken(): String = buildList {
        add(title)
        add(otherDates)
        add(stateLabel)
        add(progressLabel)
        if (tasks.isEmpty()) add(emptyText)
        tasks.forEach { add(it.title); add(it.due) }
        lines.forEach { add(it.text); add(it.value) }
    }.filterNot { it.isNullOrBlank() }.joinToString(". ")
}

/**
 * The state the header names, in the order the card prefers to talk about it: something is late, there
 * is work, the day has an occasion, or it is free.
 */
enum class NotificationState { OVERDUE, TODAY, OCCASION, QUIET }

/** The mark that belongs to a state, on the pill of the classic look and in the Settings preview. */
internal fun NotificationState.iconRes(): Int = when (this) {
    NotificationState.OVERDUE -> com.marble098.marbledo.R.drawable.ic_notification_warning
    NotificationState.TODAY -> com.marble098.marbledo.R.drawable.ic_stat_calendar_tasks
    NotificationState.OCCASION -> com.marble098.marbledo.R.drawable.ic_notification_occasion_star
    NotificationState.QUIET -> com.marble098.marbledo.R.drawable.ic_stat_calendar
}
