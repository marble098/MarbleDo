package com.marble098.marbledo.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.text.BidiFormatter
import com.marble098.marbledo.MainActivity
import com.marble098.marbledo.R
import com.marble098.marbledo.financeCurrencyRes
import com.marble098.marbledo.formatFinanceAmount
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.Habit
import com.marbledo.domain.model.HabitEntry
import com.marbledo.domain.model.Task
import com.marbledo.domain.model.enabledOccasionCultures
import com.marbledo.domain.repository.FinanceSnapshot
import com.marbledo.domain.util.NotificationDigest
import com.marbledo.domain.util.NotificationPlanBuilder
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.Occasion
import com.marbledo.feature.calendar.OccasionCategory
import com.marbledo.feature.calendar.OccasionCatalog
import com.marbledo.feature.calendar.OccasionIndex
import com.marbledo.feature.calendar.PersianDateUtils
import com.marbledo.feature.calendar.dayOfMonthIn
import com.marbledo.feature.calendar.enabledOccasionCategories
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The quiet daily card that keeps the status-bar date and the day's plan in the shade.
 *
 * It answers three questions in order, and nothing else:
 *
 *  1. **What day is it?** The weekday and the Jalali date, with a chip for the day's state.
 *  2. **What do I do next?** Up to two tasks, each with *when* it is due in words. A task from two
 *     days ago used to be shown with its clock only ("۱۰:۰۰"), which reads as ten o'clock today.
 *  3. **What else is there today?** At most two single lines out of: today's occasion, a payment that
 *     is near or late, today's habits, the next public holiday.
 *
 * Everything is derived here so Settings can render the same model with Compose and the shade can
 * render it with `RemoteViews`; a string is formatted once and appears identically in both.
 *
 * The words never count hours ("in 3 hours"): the card is redrawn when something changes and after
 * midnight, so anything finer than a day would be wrong most of the time it is on screen.
 */
object PersistentCalendarNotification {
    const val NOTIFICATION_ID = 8_412
    // The pre-overhaul synthetic summary is removed on refresh and cancellation.
    private const val SUMMARY_TAG = "calendar.summary"

    enum class StatusIconState { ACTIVE, OFF, PERMISSION_MISSING, BLOCKED }

    /** The part of the day that does not come from the task list. */
    data class DayExtras(
        val finance: FinanceSnapshot = FinanceSnapshot(),
        val habits: List<Habit> = emptyList(),
        val habitEntries: List<HabitEntry> = emptyList(),
    )

    data class NotificationBoxContent(
        /** Weekday, day, month and year of the Jalali calendar: the card's only date. */
        val title: String,
        /** The state the chip states: overdue first, then today, then an occasion-only day. */
        val state: NotificationState,
        /** The chip's word: "۳ عقب‌افتاده" or "امروز". Stated once, in the header chip. */
        val stateLabel: String,
        /** The heading of the tasks, with how many are open: "کارها · ۶". */
        val tasksLabel: String,
        /** How much of today is done, "۱ از ۴ امروز انجام شد"; null while nothing is. */
        val tasksSummary: String?,
        /** The task the card is about: the most urgent late one, or the next one due. */
        val taskTitle: String?,
        /** When it is due, in words that carry the day: "۱۳:۰۰", "دیروز", "فردا ۱۱:۰۰". */
        val taskMetaLine: String?,
        val taskOverdue: Boolean,
        /** A second task, expanded only, so two things can be read without opening the app. */
        val secondTaskTitle: String?,
        val secondTaskMetaLine: String?,
        val secondTaskOverdue: Boolean,
        /** What the card says instead of a title when nothing is due. */
        val emptyTaskText: String,
        val hasTask: Boolean = taskTitle != null,
        /** Today's occasions, or the next public holiday on a day without one. */
        val occasionsLine: String = "",
        /** "تعطیل" on a holiday, or how far away the next one is. */
        val occasionsMeta: String? = null,
        /** The nearest payment with its amount, and the day it is due. */
        val paymentLine: String = "",
        val paymentMeta: String? = null,
        val paymentOverdue: Boolean = false,
        /** "عادت‌های امروز" with "۱ از ۳" beside it. */
        val habitsLine: String = "",
        val habitsMeta: String? = null,
        /** The task id the card and its actions target; null when there is nothing to act on. */
        val focusTaskId: Long?,
        val overdueCount: Int,
        /** The list behind the grouped overdue reminder, already in reading order. */
        val overdueTasks: List<Task>,
        val mood: NotificationMood,
        /** Unchanged day number and mood policy for the status-bar icon. */
        val dayDigits: String,
        /** The large badge belongs to the primary Persian date, not the status-bar calendar. */
        val badgeDayDigits: String,
        val monthLabel: String,
    ) {
        val hasOccasions: Boolean get() = occasionsLine.isNotBlank()
        val hasPayment: Boolean get() = paymentLine.isNotBlank()
        val hasHabits: Boolean get() = habitsLine.isNotBlank()

        /** False when the card ends with the tasks and needs no line under them. */
        val hasDigest: Boolean get() = hasOccasions || hasPayment || hasHabits

        /** Everything a reader needs from the custom card, in the order it is drawn. */
        fun accessibilityText(expanded: Boolean): String {
            val lines = mutableListOf<String?>(title, stateLabel)
            if (hasTask) {
                if (expanded) lines += listOf(tasksLabel, tasksSummary)
                lines += listOf(taskTitle, taskMetaLine)
                if (expanded) lines += listOf(secondTaskTitle, secondTaskMetaLine)
            } else {
                lines += emptyTaskText
            }
            if (expanded) {
                lines += listOf(occasionsLine, occasionsMeta, paymentLine, paymentMeta, habitsLine, habitsMeta)
            }
            return lines.filterNot { it.isNullOrBlank() }.joinToString(". ")
        }
    }

    @Volatile private var lastPostedSignature: Int = 0

    /**
     * When the current signature was last posted. A notification that SystemUI could not expand
     * stays "active" in [NotificationManager] while nothing is drawn, so freshness is the only
     * signal the app has that a re-post can heal a vanished row.
     */
    @Volatile private var lastPostedAtMillis: Long = 0L

    fun update(context: Context, settings: AppSettings, tasks: List<Task>, catalog: OccasionCatalog,
        nowMillis: Long = System.currentTimeMillis(), extras: DayExtras = DayExtras()) {
        if (!settings.persistentDateNotificationEnabled || !canPostNotifications(context)) {
            cancel(context)
            return
        }
        // Notification rendering is a nicety; an OEM rendering failure must never crash the app.
        runCatching { updateInternal(context, settings, tasks, catalog, nowMillis, extras) }
    }

    fun buildContent(context: Context, settings: AppSettings, tasks: List<Task>, catalog: OccasionCatalog,
        nowMillis: Long = System.currentTimeMillis(), extras: DayExtras = DayExtras()): NotificationBoxContent {
        val notificationContext = context.applicationContext.forLanguage(settings.languageTag)
        val zone = ZoneId.systemDefault()
        val today = PersianDateUtils.today(zone, nowMillis)
        val now = Instant.ofEpochMilli(nowMillis)
        val todayDate = now.atZone(zone).toLocalDate()
        val index = OccasionIndex.build(catalog, listOf(today.year, today.year + 1), settings.lunarOffsetDays,
            settings.enabledOccasionCategories(), zone, settings.enabledOccasionCultures())
        val events = index.on(today.year, today.month, today.day)
        val plan = NotificationPlanBuilder.build(tasks, now, zone)
        // Do not change the status-bar mark policy: holiday > religious > occasion > today's tasks.
        val mood = NotificationArtwork.mood(events.any(Occasion::isHoliday),
            events.any { it.category == OccasionCategory.RELIGIOUS }, events.isNotEmpty(), plan.todayOpen)
        fun digits(value: String) = TextNormalizer.formatDigits(value, settings.numeralMode)
        fun words(id: Int, vararg values: Any): String =
            notificationContext.getString(id, *values.map { digits(it.toString()) }.toTypedArray())
        val bidi = BidiFormatter.getInstance(settings.languageTag == "fa")
        fun wrap(text: String): String = bidi.unicodeWrap(NotificationPlanBuilder.previewTitle(text))

        /** A day as a reader says it. Never the bare clock for another day than today. */
        fun day(daysUntil: Int): String = when {
            daysUntil == 0 -> words(R.string.notification_when_today)
            daysUntil == 1 -> words(R.string.notification_when_tomorrow)
            daysUntil == -1 -> words(R.string.notification_when_yesterday)
            daysUntil > 1 -> words(R.string.notification_when_in_days, daysUntil)
            else -> words(R.string.notification_when_days_ago, -daysUntil)
        }

        // ---- the tasks ------------------------------------------------------------------------
        // The card is about the next *actionable* task, so the overdue list comes first: it is the
        // one the user can no longer do on time.
        val focus = plan.overdueTasks.firstOrNull() ?: plan.todayTasks.firstOrNull() ?: plan.nextTask
        val second = (plan.overdueTasks + plan.todayTasks).firstOrNull { it.id != focus?.id }
        fun taskMeta(task: Task?): String? {
            val due = task?.dueAtEpochMillis ?: return null
            val daysUntil = NotificationDigest.daysUntil(due, todayDate, zone)
            val clock = if (task.isAllDay) null
            else digits(Instant.ofEpochMilli(due).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)))
            return when (daysUntil) {
                0 -> clock ?: words(R.string.notification_all_day)
                1 -> listOfNotNull(day(1), clock).joinToString(" ")
                else -> day(daysUntil)
            }
        }
        fun isLate(task: Task?) = task != null && plan.overdueTasks.any { it.id == task.id }
        val openCount = plan.todayTasks.size + plan.overdueTasks.size
        // The section names how much is open ("کارها · ۴"), so the card states the size of the day
        // without a row for "and N more".
        val tasksLabel = notificationContext.getString(R.string.notification_tasks_section)
            .let { label -> if (openCount > 0) "$label · ${digits(openCount.toString())}" else label }
        val tasksSummary = plan.takeIf { it.todayCompleted > 0 }
            ?.let { words(R.string.notification_tasks_done_today, it.todayCompleted, it.todayTotal) }

        // ---- the digest -----------------------------------------------------------------------
        val favorites = catalog.canonicalFavoriteIds(settings.favoriteOccasionIds)
        val sortedEvents = events.sortedWith(compareBy<Occasion> { if (it.id in favorites) 0 else 1 }
            .thenBy { if (it.isHoliday) 0 else 1 }.thenBy { it.id })
        val shownEvents = sortedEvents.take(MAX_VISIBLE_EVENTS).map { wrap(it.title(settings.languageTag)) }
        val hiddenEvents = events.size - shownEvents.size
        val todayOccasions = (shownEvents + listOfNotNull(
            hiddenEvents.takeIf { it > 0 }?.let { words(R.string.notification_occasions_overflow, it) },
        )).joinToString(" · ")
        val payment = NotificationDigest.nextPayment(extras.finance.debts, extras.finance.checks, todayDate, zone)
        val habits = NotificationDigest.habits(extras.habits, extras.habitEntries, todayDate)
        // Two lines at most. An occasion today and a payment are about today; the habits follow, and
        // the next holiday only fills a line nobody else needs.
        val taken = listOf(todayOccasions.isNotBlank(), payment != null).count { it }
        val showHabits = habits != null && taken < MAX_DIGEST_LINES
        val nextHoliday = if (todayOccasions.isBlank() && taken + (if (showHabits) 1 else 0) < MAX_DIGEST_LINES) {
            (1..HOLIDAY_LOOKAHEAD_DAYS).firstNotNullOfOrNull { ahead ->
                val date = PersianDateUtils.of(todayDate.plusDays(ahead.toLong()).atStartOfDay(zone).toInstant().toEpochMilli(), zone)
                index.on(date.year, date.month, date.day).firstOrNull(Occasion::isHoliday)?.let { it to ahead }
            }
        } else {
            null
        }
        val paymentLine = payment?.let { item ->
            val currency = financeCurrencyRes(item.currency)?.let(notificationContext::getString) ?: item.currency
            val amount = "${formatFinanceAmount(item.amount, item.currency, settings.languageTag, settings.numeralMode)} $currency"
            val name = wrap(item.title).let { if (item.isReceivable) notificationContext.getString(R.string.notification_payment_in, it) else it }
            val line = "$name · $amount"
            if (item.more > 0) words(R.string.notification_payment_more, line, item.more) else line
        }

        // ---- the state ------------------------------------------------------------------------
        val state = when {
            plan.overdueCount > 0 -> NotificationState.OVERDUE
            plan.todayTotal > 0 -> NotificationState.TODAY
            todayOccasions.isNotBlank() -> NotificationState.OCCASION
            else -> NotificationState.QUIET
        }
        val stateLabel = when (state) {
            NotificationState.OVERDUE -> words(R.string.notification_overdue_chip, plan.overdueCount)
            NotificationState.TODAY -> words(R.string.notification_today_chip)
            NotificationState.OCCASION -> words(R.string.notification_occasion_chip)
            NotificationState.QUIET -> words(R.string.notification_quiet_chip)
        }
        return NotificationBoxContent(
            title = digits(
                "${PersianDateUtils.weekdayName(today.weekdayIndex, settings.languageTag)} " +
                    "${today.day} ${PersianDateUtils.monthName(today.month, settings.languageTag)} ${today.year}",
            ),
            state = state,
            stateLabel = stateLabel,
            tasksLabel = tasksLabel,
            tasksSummary = tasksSummary,
            taskTitle = focus?.let { wrap(it.title) },
            taskMetaLine = taskMeta(focus),
            taskOverdue = isLate(focus),
            secondTaskTitle = second?.let { wrap(it.title) },
            secondTaskMetaLine = taskMeta(second),
            secondTaskOverdue = isLate(second),
            emptyTaskText = notificationContext.getString(R.string.persistent_date_notification_no_task),
            occasionsLine = nextHoliday?.let { (holiday, _) ->
                notificationContext.getString(R.string.notification_next_holiday, wrap(holiday.title(settings.languageTag)))
            } ?: todayOccasions,
            occasionsMeta = nextHoliday?.let { (_, ahead) -> day(ahead) }
                ?: words(R.string.notification_holiday).takeIf { events.any(Occasion::isHoliday) },
            paymentLine = paymentLine.orEmpty(),
            paymentMeta = payment?.let { day(it.daysUntil) },
            paymentOverdue = payment != null && payment.daysUntil < 0,
            habitsLine = if (showHabits) notificationContext.getString(R.string.notification_habits_today) else "",
            habitsMeta = habits?.takeIf { showHabits }?.let { words(R.string.notification_count_of, it.done, it.planned) },
            focusTaskId = focus?.id,
            overdueCount = plan.overdueCount,
            overdueTasks = plan.overdueTasks,
            mood = mood,
            dayDigits = digits(dayOfMonthIn(nowMillis, settings.statusBarCalendar, zone).toString()),
            badgeDayDigits = digits(today.day.toString()),
            monthLabel = PersianDateUtils.monthName(today.month, settings.languageTag),
        )
    }

    private fun updateInternal(context: Context, settings: AppSettings, tasks: List<Task>, catalog: OccasionCatalog, nowMillis: Long,
        extras: DayExtras) {
        val notificationContext = context.applicationContext.forLanguage(settings.languageTag)
        NotificationChannels.create(notificationContext)
        val content = buildContent(notificationContext, settings, tasks, catalog, nowMillis, extras)
        // The shade follows the app theme: the section labels, the mood rule, the task plate, the
        // state chip and the date badge are painted from the palette of the theme the user picked,
        // so Ocean/Forest/Sunset/Rose also repaint the notification. Only the semantic states keep
        // their own hues (overdue red, occasion purple), because those carry meaning, not branding.
        // One palette decides the plate, the text and the accents, from the app theme's own
        // lightness. The old card mixed the theme accent with the *system's* night resources, so a
        // pinned theme in the "other" mode got half of the card in the wrong direction.
        val shade = notificationPalette(notificationContext, settings.themeMode)
        val accent = shade.accent.toInt()
        val signature = listOf(content, settings.notificationDesign, settings.themeMode, shade, settings.languageTag, settings.statusBarIconStyle,
            notificationContext.resources.configuration.uiMode,
            notificationContext.resources.displayMetrics.densityDpi, notificationContext.resources.configuration.fontScale,
            notificationContext.resources.configuration.screenWidthDp).hashCode()
        val active = notificationContext.getSystemService(NotificationManager::class.java)?.activeNotifications.orEmpty()
        val manager = NotificationManagerCompat.from(notificationContext)
        // Remove the obsolete synthetic group summary from installations upgrading in place.
        if (active.any { it.tag == SUMMARY_TAG && it.id == NOTIFICATION_ID }) {
            manager.cancel(SUMMARY_TAG, NOTIFICATION_ID)
        }
        val isVisible = active.any { it.tag == null && it.id == NOTIFICATION_ID }
        // "Active" is not "rendered": if SystemUI failed to expand the custom view it keeps the
        // notification registered while drawing nothing, and a signature-only guard would then
        // never post it again. Re-posting after [REPOST_AFTER_MILLIS] makes the icon heal itself
        // on the next refresh (hourly, at midnight, or when the app comes back to the foreground).
        val freshlyPosted = nowMillis - lastPostedAtMillis in 0..REPOST_AFTER_MILLIS
        if (signature == lastPostedSignature && isVisible && freshlyPosted) return
        fun destination(request: Int, uri: String, route: String) = PendingIntent.getActivity(notificationContext, request,
            Intent(notificationContext, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW; data = Uri.parse(uri)
                putExtra(MainActivity.EXTRA_DESTINATION, route)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val calendarIntent = destination(NOTIFICATION_ID, "marbledo://calendar/today", "calendar")
        val largeIcon = NotificationArtwork.dateBadge(notificationContext, content.badgeDayDigits, content.monthLabel, content.mood, accent)
            ?: NotificationArtwork.tintedFallbackIcon(notificationContext, R.drawable.ic_notification_calendar_large, accent)
        val smallIcon = NotificationArtwork.smallIcon(notificationContext, content.dayDigits, content.mood, settings.statusBarIconStyle)
        val publicVersion = NotificationCompat.Builder(notificationContext, NotificationChannels.PERSISTENT_DATE)
            .setSmallIcon(smallIcon).setContentTitle(content.title)
            .setContentText(notificationContext.getString(R.string.notification_private)).setShowWhen(false).build()
        // A native collapsed row is reliably measured by SystemUI. Custom expanded layouts
        // remain available for the four designs at ordinary sizes, with a native fallback for
        // narrow screens and enlarged text. Building a RemoteViews is not proof of OEM rendering.
        val configuration = notificationContext.resources.configuration
        val useCustomExpanded = configuration.fontScale <= 1.15f && configuration.screenWidthDp >= 360
        val expandedView = if (useCustomExpanded) runCatching {
            CalendarNotificationViews.create(
                notificationContext, content, largeIcon, true, settings.notificationDesign,
                settings.languageTag == "fa", accent, shade,
            )
        }.onFailure { Log.w(TAG, "expanded view failed; falling back to native text", it) }.getOrNull() else null
        val bidi = BidiFormatter.getInstance(settings.languageTag == "fa")
        fun line(vararg parts: String?): String = parts.filterNotNull().filter { it.isNotBlank() }
            .joinToString(" · ") { bidi.unicodeWrap(it) ?: it }
        // Collapsed, the row is the platform's own: the date as its title, the next task and when it
        // is due as its text, and the state beside the app's name.
        val nextLine = line(content.taskTitle ?: content.emptyTaskText, content.taskMetaLine)
        val collapsedText = if (content.hasTask) nextLine
        else line(content.emptyTaskText, content.occasionsLine.takeIf { content.hasOccasions })
        val detailedText = listOf(
            line(content.stateLabel, content.tasksSummary), nextLine, line(content.secondTaskTitle, content.secondTaskMetaLine),
            line(content.occasionsLine, content.occasionsMeta), line(content.paymentLine, content.paymentMeta),
            line(content.habitsLine, content.habitsMeta),
        ).filter { it.isNotBlank() }.distinct().joinToString("\n")
        // The card itself opens the task it is about: a tap on the notification is the fastest
        // route to the thing, so it deep-links to that task and only falls back to the calendar
        // when no task is focused.
        val focusTaskId = content.focusTaskId?.takeIf { it > 0 }
        val cardIntent = if (focusTaskId != null) {
            NotificationActions.openTask(notificationContext, focusTaskId, requestCode = NOTIFICATION_ID)
        } else {
            calendarIntent
        }
        val builder = NotificationCompat.Builder(notificationContext, NotificationChannels.PERSISTENT_DATE)
            .setSmallIcon(smallIcon)
            .setColor(accent)
            .setContentTitle(content.title)
            .setContentText(collapsedText)
            .setSubText(content.stateLabel)
        if (expandedView != null) {
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomBigContentView(expandedView)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(detailedText))
        }
        builder.setContentIntent(cardIntent).setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion).setShowWhen(false).setLocalOnly(true).setSilent(true)
            .setOnlyAlertOnce(true).setOngoing(true).setAutoCancel(false)
        // At most three actions, each with an icon and a TalkBack label: finish it, postpone it, write
        // down the next one. "Open" is gone from this card because a tap anywhere on it already opens
        // the task. Without a task the card opens the calendar and still offers a new one.
        if (focusTaskId != null) {
            builder.addAction(
                R.drawable.ic_notification_done,
                notificationContext.getString(R.string.notification_done),
                NotificationActions.done(notificationContext, focusTaskId, requestCode = NOTIFICATION_ID + 2),
            )
            builder.addAction(
                R.drawable.ic_notification_snooze,
                notificationContext.getString(R.string.notification_snooze),
                NotificationActions.snoozePicker(notificationContext, focusTaskId, requestCode = NOTIFICATION_ID + 3),
            )
        } else {
            builder.addAction(
                R.drawable.ic_notification_open,
                notificationContext.getString(R.string.calendar_notification_open),
                calendarIntent,
            )
        }
        builder.addAction(
            R.drawable.ic_notification_add,
            notificationContext.getString(R.string.notification_new_task),
            NotificationActions.newTask(notificationContext, requestCode = NOTIFICATION_ID + 4),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(notificationContext,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        manager.notify(NOTIFICATION_ID, builder.build())
        lastPostedSignature = signature
        lastPostedAtMillis = nowMillis
    }

    fun cancel(context: Context) {
        lastPostedSignature = 0
        lastPostedAtMillis = 0L
        runCatching {
            val manager = NotificationManagerCompat.from(context.applicationContext)
            manager.cancel(NOTIFICATION_ID)
            manager.cancel(SUMMARY_TAG, NOTIFICATION_ID)
        }
    }

    /** What the status-bar icon currently needs, shown as a diagnostics line in Settings. */
    fun statusIconState(context: Context, enabled: Boolean): StatusIconState = when {
        !enabled -> StatusIconState.OFF
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
            StatusIconState.PERMISSION_MISSING
        !canPostNotifications(context) || !channelAllowed(context) -> StatusIconState.BLOCKED
        else -> StatusIconState.ACTIVE
    }

    private fun channelAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val channel = context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(NotificationChannels.PERSISTENT_DATE)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun Context.forLanguage(languageTag: String): Context {
        val locale = Locale.forLanguageTag(languageTag)
        val configuration = Configuration(resources.configuration).apply {
            setLocale(locale)
            @Suppress("DEPRECATION")
            setLayoutDirection(locale)
        }
        return createConfigurationContext(configuration)
    }

    private const val MAX_VISIBLE_EVENTS = 2

    /** The digest is two rows at most: that is what keeps the card short on a full day. */
    private const val MAX_DIGEST_LINES = 2
    private const val HOLIDAY_LOOKAHEAD_DAYS = 45

    /** How long a posted notification is trusted as "already on screen" before it is re-sent. */
    internal const val REPOST_AFTER_MILLIS = 30 * 60 * 1000L
    private const val TAG = "MarbleDateIcon"
}
