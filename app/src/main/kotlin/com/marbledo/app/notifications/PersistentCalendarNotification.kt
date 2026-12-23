package com.marble098.marbledo.notifications

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.text.BidiFormatter
import com.marble098.marbledo.R
import com.marble098.marbledo.financeCurrencyRes
import com.marble098.marbledo.formatFinanceAmount
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.Habit
import com.marbledo.domain.model.HabitEntry
import com.marbledo.domain.model.Task
import com.marbledo.domain.model.enabledOccasionCultures
import com.marbledo.domain.repository.FinanceSnapshot
import com.marbledo.domain.util.NotificationDays
import com.marbledo.domain.util.NotificationDigest
import com.marbledo.domain.util.NotificationPayment
import com.marbledo.domain.util.NotificationPlanBuilder
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.Occasion
import com.marbledo.feature.calendar.OccasionCatalog
import com.marbledo.feature.calendar.OccasionCategory
import com.marbledo.feature.calendar.OccasionIndex
import com.marbledo.feature.calendar.PersianDateUtils
import com.marbledo.feature.calendar.dayOfMonthIn
import com.marbledo.feature.calendar.enabledOccasionCategories
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The quiet daily card that keeps the date in the status bar and the day's plan in the shade.
 *
 * Collapsed, it is the platform's own row: the date in three calendars, then the next task and when it
 * is due. Expanded, it answers four questions from the top down:
 *
 *  1. **What day is it?** The Jalali date with the state of the day, and under it the same day in the
 *     Gregorian and the lunar calendar.
 *  2. **What does the week look like?** Seven days from today on, with a dot where something is due.
 *     A tap shows that day in the card; after [PersistentCalendarNotificationWorker.RETURN_SECONDS]
 *     it goes back to today by itself.
 *  3. **What do I do next?** Up to two tasks, each with a circle that ticks it off.
 *  4. **What else is there?** An occasion, a payment, the habits, the next public holiday.
 *
 * SystemUI cuts a card that is too tall, buttons first, so [MAX_ROWS] bounds the third and the fourth
 * together. The words never count hours ("in 3 hours"): the card is redrawn when something changes and
 * after midnight, so anything finer than a day would be wrong most of the time it is on screen.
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

    /** What the last card was made of, so a tap in the strip redraws at once while the app is alive. */
    private data class Source(val settings: AppSettings, val tasks: List<Task>, val catalog: OccasionCatalog, val extras: DayExtras)

    @Volatile private var lastSource: Source? = null
    @Volatile private var lastPostedSignature: Int = 0

    /**
     * When the current signature was last posted. A notification that SystemUI could not expand
     * stays "active" in [NotificationManager] while nothing is drawn, so freshness is the only
     * signal the app has that a re-post can heal a vanished row.
     */
    @Volatile private var lastPostedAtMillis: Long = 0L

    /** Posts the card. [picked] is a day of the strip; every other caller leaves it out and gets today. */
    fun update(context: Context, settings: AppSettings, tasks: List<Task>, catalog: OccasionCatalog,
        nowMillis: Long = System.currentTimeMillis(), extras: DayExtras = DayExtras(), picked: LocalDate? = null) {
        if (!settings.persistentDateNotificationEnabled || !canPostNotifications(context)) {
            cancel(context)
            return
        }
        lastSource = Source(settings, tasks, catalog, extras)
        // Notification rendering is a nicety; an OEM rendering failure must never crash the app.
        runCatching { updateInternal(context, settings, tasks, catalog, nowMillis, extras, picked) }
    }

    /** Shows [date] in the card from what is still in memory; false when the process has just started. */
    internal fun show(context: Context, date: LocalDate): Boolean {
        val source = lastSource ?: return false
        update(context, source.settings, source.tasks, source.catalog, extras = source.extras, picked = date)
        return true
    }

    fun buildCard(context: Context, settings: AppSettings, tasks: List<Task>, catalog: OccasionCatalog,
        nowMillis: Long = System.currentTimeMillis(), extras: DayExtras = DayExtras(), picked: LocalDate? = null): NotificationCard {
        val resources = context.applicationContext.forLanguage(settings.languageTag).resources
        val language = settings.languageTag
        val zone = ZoneId.systemDefault()
        val now = Instant.ofEpochMilli(nowMillis)
        val today = now.atZone(zone).toLocalDate()
        val date = NotificationDays.shown(picked, today)
        val isToday = date == today
        fun startOf(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
        fun jalali(day: LocalDate) = PersianDateUtils.of(startOf(day), zone)
        fun digits(value: String) = TextNormalizer.formatDigits(value, settings.numeralMode)
        fun words(id: Int, vararg values: Any): String =
            resources.getString(id, *values.map { digits(it.toString()) }.toTypedArray())
        val bidi = BidiFormatter.getInstance(language == "fa")
        fun wrap(text: String): String = bidi.unicodeWrap(NotificationPlanBuilder.previewTitle(text))

        /** A day as a reader says it. Never the bare clock for another day than today. */
        fun day(daysUntil: Int): String = when {
            daysUntil == 0 -> words(R.string.notification_when_today)
            daysUntil == 1 -> words(R.string.notification_when_tomorrow)
            daysUntil == -1 -> words(R.string.notification_when_yesterday)
            daysUntil > 1 -> words(R.string.notification_when_in_days, daysUntil)
            else -> words(R.string.notification_when_days_ago, -daysUntil)
        }

        // ---- the date in three calendars ------------------------------------------------------
        val shown = jalali(date)
        val year = jalali(today).year
        val index = OccasionIndex.build(catalog, listOf(year, year + 1), settings.lunarOffsetDays,
            settings.enabledOccasionCategories(), zone, settings.enabledOccasionCultures())
        fun occasionsOn(day: LocalDate): List<Occasion> = jalali(day).let { index.on(it.year, it.month, it.day) }
        val weekday = PersianDateUtils.weekdayName(shown.weekdayIndex, language)
        val month = PersianDateUtils.monthName(shown.month, language)
        val gregorianMonth = PersianDateUtils.gregorianMonthNames(language)[date.monthValue - 1]
        val gregorian = if (language == "fa") "${date.dayOfMonth} $gregorianMonth" else "${gregorianMonth.take(3)} ${date.dayOfMonth}"
        val lunar = PersianDateUtils.lunarDate(startOf(date), language, settings.numeralMode, settings.lunarOffsetDays, zone, catalog.lunarAnchors)
        val gregorianYear = if (language == "fa") " ${date.year}" else ", ${date.year}"

        // ---- the tasks ------------------------------------------------------------------------
        // Today the card is about the next *actionable* task, so the late ones come first: they are
        // the ones the user can no longer do on time. Another day lists its own, by the clock.
        val plan = NotificationPlanBuilder.build(tasks, now, zone)
        val open = if (isToday) plan.overdueTasks + plan.todayTasks else NotificationDays.tasksOn(tasks, date, zone)
        val lateIds = plan.overdueTasks.mapTo(HashSet()) { it.id }
        fun line(task: Task): NotificationTask {
            val daysUntil = task.dueAtEpochMillis?.let { NotificationDigest.daysUntil(it, today, zone) }
            val clock = if (task.isAllDay) null
            else task.dueAtEpochMillis?.let { digits(Instant.ofEpochMilli(it).atZone(zone).format(CLOCK)) }
            val due = when {
                daysUntil == null -> null
                daysUntil == 0 || !isToday -> clock ?: words(R.string.notification_all_day)
                daysUntil == 1 -> listOfNotNull(day(1), clock).joinToString(" ")
                else -> day(daysUntil)
            }
            return NotificationTask(task.id, wrap(task.title), due, isLate = task.id in lateIds)
        }
        val visible = open.take(MAX_TASKS).ifEmpty { listOfNotNull(plan.nextTask.takeIf { isToday }) }
        // A long title wraps when it is alone, and takes a row of the digest when it is not.
        val wrapped = visible.any { it.title.length > ONE_LINE_TITLE }
        var free = (MAX_ROWS - visible.size.coerceAtLeast(1) - (if (wrapped) 1 else 0)).coerceAtLeast(1)

        // ---- the digest -----------------------------------------------------------------------
        val events = occasionsOn(date)
        val favorites = catalog.canonicalFavoriteIds(settings.favoriteOccasionIds)
        val titles = events
            .sortedWith(compareBy<Occasion> { if (it.id in favorites) 0 else 1 }.thenBy { if (it.isHoliday) 0 else 1 }.thenBy { it.id })
            .map { wrap(it.title(language)) }
        val isHoliday = events.any(Occasion::isHoliday)
        var occasions = titles.takeIf { it.isNotEmpty() }?.let { names ->
            free--
            val hidden = (names.size - MAX_VISIBLE_EVENTS).coerceAtLeast(0)
            NotificationLine(
                text = (names.take(MAX_VISIBLE_EVENTS) + listOfNotNull(
                    hidden.takeIf { it > 0 }?.let { words(R.string.notification_occasions_overflow, it) },
                )).joinToString(" · "),
                value = words(R.string.notification_holiday).takeIf { isHoliday },
            )
        }
        val due = if (free <= 0) null
        else if (isToday) NotificationDigest.nextPayment(extras.finance.debts, extras.finance.checks, today, zone)
        else NotificationDigest.paymentOn(extras.finance.debts, extras.finance.checks, date, today, zone)
        val payment = due?.let {
            free--
            NotificationLine(paymentText(it, settings, resources, ::wrap, ::words), day(it.daysUntil).takeIf { isToday }, isUrgent = it.daysUntil < 0)
        }
        val habits = NotificationDigest.habits(extras.habits, extras.habitEntries, today)?.takeIf { isToday && free > 0 }?.let {
            free--
            NotificationLine(resources.getString(R.string.notification_habits_today), words(R.string.notification_count_of, it.done, it.planned))
        }
        // The next holiday only fills a line nobody else needs.
        if (occasions == null && isToday && free > 0) {
            occasions = (1..HOLIDAY_LOOKAHEAD_DAYS).firstNotNullOfOrNull { ahead ->
                occasionsOn(today.plusDays(ahead.toLong())).firstOrNull(Occasion::isHoliday)?.let { holiday ->
                    NotificationLine(resources.getString(R.string.notification_next_holiday, wrap(holiday.title(language))), day(ahead))
                }
            }
        }

        // ---- the state ------------------------------------------------------------------------
        fun count(tasks: Int) = resources.getQuantityString(R.plurals.notification_open_tasks, tasks, digits(tasks.toString()))
        val ahead = NotificationDigest.daysUntil(startOf(date), today, zone)
        val state = when {
            isToday && plan.overdueCount > 0 -> NotificationState.OVERDUE
            open.isNotEmpty() || (isToday && plan.todayTotal > 0) -> NotificationState.TODAY
            titles.isNotEmpty() -> NotificationState.OCCASION
            else -> NotificationState.QUIET
        }
        val stateLabel = when {
            // The strip and the date say which day it is; the word says how far away it is.
            !isToday -> listOfNotNull(day(ahead), count(open.size).takeIf { open.size > MAX_TASKS }).joinToString(" · ")
            state == NotificationState.OVERDUE -> words(R.string.notification_overdue_chip, plan.overdueCount)
            state == NotificationState.TODAY -> if (open.isEmpty()) words(R.string.notification_all_done) else count(open.size)
            state == NotificationState.OCCASION -> words(if (isHoliday) R.string.notification_holiday else R.string.notification_occasion_chip)
            else -> words(R.string.notification_free_day)
        }
        val todayEvents = if (isToday) events else occasionsOn(today)
        return NotificationCard(
            date = date,
            isToday = isToday,
            title = digits("$weekday ${shown.day} $month ${shown.year}"),
            dateTitle = digits("${shown.day} $month ${shown.year}"),
            monthTitle = digits("$weekday · $month ${shown.year}"),
            weekday = weekday,
            dayNumber = digits(shown.day.toString()),
            otherDates = listOf(digits(gregorian + gregorianYear), lunar).joinToString("  ·  "),
            // The year is the part nobody looks up, and the row is one line on every phone.
            collapsedTitle = listOf(digits("$weekday ${shown.day} $month"), digits(gregorian), lunar.substringBeforeLast(' ')).joinToString(" · "),
            isHoliday = isHoliday,
            state = state,
            stateLabel = stateLabel,
            progress = if (isToday && plan.todayTotal > 0) plan.todayCompleted / plan.todayTotal.toFloat() else 0f,
            progressLabel = plan.takeIf { isToday && it.todayCompleted > 0 }
                ?.let { words(R.string.notification_tasks_done_today, it.todayCompleted, it.todayTotal) },
            tasks = visible.map(::line),
            emptyText = resources.getString(if (isToday) R.string.persistent_date_notification_no_task else R.string.notification_no_task_that_day),
            occasions = occasions,
            payment = payment,
            habits = habits,
            days = NotificationDays.load(tasks, extras.finance.debts, extras.finance.checks, today, zone).map { load ->
                val cell = jalali(load.date)
                val holiday = occasionsOn(load.date).any(Occasion::isHoliday)
                NotificationDay(
                    date = load.date,
                    name = PersianDateUtils.weekdayShort(cell.weekdayIndex, language),
                    number = digits(cell.day.toString()),
                    isToday = load.date == today,
                    isShown = load.date == date,
                    // Friday is the weekly day off, so it is red in the strip as it is in the calendar.
                    isHoliday = holiday || cell.weekdayIndex == FRIDAY,
                    isBusy = load.isBusy,
                    spoken = listOfNotNull(
                        digits("${PersianDateUtils.weekdayName(cell.weekdayIndex, language)} ${cell.day} ${PersianDateUtils.monthName(cell.month, language)}"),
                        words(R.string.notification_holiday).takeIf { holiday },
                        count(load.tasks).takeIf { load.tasks > 0 },
                    ).joinToString(", "),
                )
            },
            // Do not change the status-bar mark policy: holiday > religious > occasion > today's tasks.
            mood = NotificationArtwork.mood(todayEvents.any(Occasion::isHoliday),
                todayEvents.any { it.category == OccasionCategory.RELIGIOUS }, todayEvents.isNotEmpty(), plan.todayOpen),
            statusDigits = digits(dayOfMonthIn(nowMillis, settings.statusBarCalendar, zone).toString()),
        )
    }

    private fun paymentText(item: NotificationPayment, settings: AppSettings, resources: Resources,
        wrap: (String) -> String, words: (Int, Array<out Any>) -> String): String {
        val currency = financeCurrencyRes(item.currency)?.let(resources::getString) ?: item.currency
        val amount = "${formatFinanceAmount(item.amount, item.currency, settings.languageTag, settings.numeralMode)} $currency"
        val name = wrap(item.title).let { if (item.isReceivable) resources.getString(R.string.notification_payment_in, it) else it }
        val line = "$name · $amount"
        return if (item.more > 0) words(R.string.notification_payment_more, arrayOf<Any>(line, item.more)) else line
    }

    private fun updateInternal(context: Context, settings: AppSettings, tasks: List<Task>, catalog: OccasionCatalog, nowMillis: Long,
        extras: DayExtras, picked: LocalDate?) {
        val localized = context.applicationContext.forLanguage(settings.languageTag)
        NotificationChannels.create(localized)
        // The collapsed row and the status bar are always about today; only the open card can be
        // turned to another day.
        val today = buildCard(localized, settings, tasks, catalog, nowMillis, extras)
        val card = if (picked == null || picked == today.date) today
        else buildCard(localized, settings, tasks, catalog, nowMillis, extras, picked)
        // One palette decides the plate, the text and the accents, from the *app* theme's own
        // lightness. The old card mixed the theme accent with the system's night resources, so a
        // pinned theme in the "other" mode got half of the card in the wrong direction.
        val shade = notificationPalette(localized, settings.themeMode)
        val accent = shade.accent.toInt()
        val configuration = localized.resources.configuration
        val signature = listOf(today, card, settings.notificationDesign, settings.themeMode, shade, settings.languageTag, settings.statusBarIconStyle,
            configuration.uiMode, localized.resources.displayMetrics.densityDpi, configuration.fontScale, configuration.screenWidthDp).hashCode()
        val active = localized.getSystemService(NotificationManager::class.java)?.activeNotifications.orEmpty()
        val manager = NotificationManagerCompat.from(localized)
        // Remove the obsolete synthetic group summary from installations upgrading in place.
        if (active.any { it.tag == SUMMARY_TAG && it.id == NOTIFICATION_ID }) {
            manager.cancel(SUMMARY_TAG, NOTIFICATION_ID)
        }
        val isVisible = active.any { it.tag == null && it.id == NOTIFICATION_ID }
        // "Active" is not "rendered": if SystemUI failed to expand the custom view it keeps the
        // notification registered while drawing nothing, and a signature-only guard would then
        // never post it again. Re-posting after [REPOST_AFTER_MILLIS] makes the icon heal itself.
        val freshlyPosted = nowMillis - lastPostedAtMillis in 0..REPOST_AFTER_MILLIS
        if (signature == lastPostedSignature && isVisible && freshlyPosted) return

        val calendarIntent = NotificationActions.openDay(localized, requestCode = NOTIFICATION_ID)
        val smallIcon = NotificationArtwork.smallIcon(localized, today.statusDigits, today.mood, settings.statusBarIconStyle)
        val publicVersion = NotificationCompat.Builder(localized, NotificationChannels.PERSISTENT_DATE)
            .setSmallIcon(smallIcon).setContentTitle(today.collapsedTitle)
            .setContentText(localized.getString(R.string.notification_private)).setShowWhen(false).build()
        // A native collapsed row is reliably measured by SystemUI. The card remains available for
        // the four looks at ordinary sizes, with a native fallback for narrow screens and enlarged
        // text. Building a RemoteViews is not proof of OEM rendering.
        val useCard = configuration.fontScale <= 1.15f && configuration.screenWidthDp >= 360
        val expandedView = if (useCard) runCatching {
            CalendarNotificationViews.create(localized, card, NotificationLook.from(settings.notificationDesign), shade,
                rtl = settings.languageTag == "fa", taps = taps(localized))
        }.onFailure { Log.w(TAG, "expanded view failed; falling back to native text", it) }.getOrNull() else null
        val bidi = BidiFormatter.getInstance(settings.languageTag == "fa")
        fun line(vararg parts: String?): String = parts.filterNotNull().filter { it.isNotBlank() }
            .joinToString(" · ") { bidi.unicodeWrap(it) ?: it }
        val focus = today.focus
        val nextLine = if (focus != null) line(focus.title, focus.due) else line(today.emptyText, today.occasions?.text)
        val detailedText = buildList {
            add(line(today.otherDates))
            add(line(today.stateLabel, today.progressLabel))
            if (today.tasks.isEmpty()) add(today.emptyText)
            today.tasks.forEach { add(line(it.title, it.due)) }
            today.lines.forEach { add(line(it.text, it.value)) }
        }.filter { it.isNotBlank() }.joinToString("\n")
        // No large icon: it would take the width that the three dates need in the collapsed row.
        val builder = NotificationCompat.Builder(localized, NotificationChannels.PERSISTENT_DATE)
            .setSmallIcon(smallIcon)
            .setColor(accent)
            .setContentTitle(today.collapsedTitle)
            .setContentText(nextLine)
            .setSubText(today.stateLabel)
        if (expandedView != null) {
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomBigContentView(expandedView)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().setBigContentTitle(today.title).bigText(detailedText))
        }
        // A tap on the card opens the task it is about, and the calendar when there is none; the rows
        // of the card open what they are about.
        val cardIntent = focus?.let { NotificationActions.openTask(localized, it.id, requestCode = NOTIFICATION_ID) } ?: calendarIntent
        builder.setContentIntent(cardIntent).setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion).setShowWhen(false).setLocalOnly(true).setSilent(true)
            .setOnlyAlertOnce(true).setOngoing(true).setAutoCancel(false)
        // At most three actions, each with an icon and a TalkBack label, and all about the day on the
        // card: finish or postpone its first task, or go back when it is another day.
        if (!card.isToday) {
            builder.addAction(
                R.drawable.ic_stat_calendar,
                localized.getString(R.string.notification_back_to_today),
                NotificationActions.showDay(localized, today.date),
            )
        } else if (focus != null) {
            builder.addAction(
                R.drawable.ic_notification_done,
                localized.getString(R.string.notification_done),
                NotificationActions.done(localized, focus.id, requestCode = NOTIFICATION_ID + 2),
            )
            builder.addAction(
                R.drawable.ic_notification_snooze,
                localized.getString(R.string.notification_snooze),
                NotificationActions.snoozePicker(localized, focus.id, requestCode = NOTIFICATION_ID + 3),
            )
        } else {
            builder.addAction(
                R.drawable.ic_notification_open,
                localized.getString(R.string.calendar_notification_open),
                calendarIntent,
            )
        }
        builder.addAction(
            R.drawable.ic_notification_add,
            localized.getString(R.string.notification_new_task),
            NotificationActions.newTask(localized, requestCode = NOTIFICATION_ID + 4, date = card.date.takeIf { !card.isToday }),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(localized,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        manager.notify(NOTIFICATION_ID, builder.build())
        lastPostedSignature = signature
        lastPostedAtMillis = nowMillis
    }

    /** What each part of the card opens or does. The intents differ in their data, so none replaces another. */
    private fun taps(context: Context) = CalendarNotificationViews.Taps(
        calendar = NotificationActions.openDay(context, requestCode = NOTIFICATION_ID),
        habits = NotificationActions.openPage(context, "habits", requestCode = NOTIFICATION_ID),
        finance = NotificationActions.openPage(context, "finance", requestCode = NOTIFICATION_ID),
        day = { NotificationActions.showDay(context, it) },
        task = { NotificationActions.openTask(context, it, requestCode = NOTIFICATION_ID) },
        done = { NotificationActions.done(context, it, requestCode = NOTIFICATION_ID + 2) },
    )

    fun cancel(context: Context) {
        lastPostedSignature = 0
        lastPostedAtMillis = 0L
        lastSource = null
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

    private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private const val MAX_VISIBLE_EVENTS = 2
    private const val MAX_TASKS = 2

    /** Tasks and digest together, in rows: what keeps a full day inside the height SystemUI gives. */
    private const val MAX_ROWS = 4

    /** About how many letters of a title fit in one line beside the time. */
    private const val ONE_LINE_TITLE = 28
    private const val HOLIDAY_LOOKAHEAD_DAYS = 45
    private const val FRIDAY = 6

    /** How long a posted notification is trusted as "already on screen" before it is re-sent. */
    internal const val REPOST_AFTER_MILLIS = 30 * 60 * 1000L
    private const val TAG = "MarbleDateIcon"
}
