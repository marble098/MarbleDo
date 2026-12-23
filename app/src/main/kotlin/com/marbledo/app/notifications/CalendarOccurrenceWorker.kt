package com.marble098.marbledo.notifications

import android.Manifest
import android.app.PendingIntent
import android.app.NotificationManager
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.text.BidiFormatter
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.marble098.marbledo.MainActivity
import com.marble098.marbledo.R
import com.marbledo.core.data.settings.SettingsRepository
import com.marbledo.domain.model.AppThemeMode
import com.marbledo.domain.model.enabledOccasionCultures
import com.marbledo.domain.model.OccasionCulture
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.Occasion
import com.marbledo.feature.calendar.OccasionCatalog
import com.marbledo.feature.calendar.enabledOccasionCategories
import com.marbledo.feature.calendar.OccasionCategory
import com.marbledo.feature.calendar.OccasionIndex
import com.marbledo.feature.calendar.OccasionPlanner
import com.marbledo.feature.calendar.OccasionRepository
import com.marbledo.feature.calendar.PersianDate
import com.marbledo.feature.calendar.PersianDateUtils
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class CalendarOccurrenceWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val settings = SettingsRepository(applicationContext).settings.first()
            if (!settings.educationModeEnabled) clearEducationalNotifications(applicationContext)
            // One switch, one promise: the briefing respects both the occasion switch and its own
            // morning hour, and it posts on the silent channel when it does run.
            if (!settings.calendarNotificationsEnabled) return@withContext Result.success()
            val repository = OccasionRepository(applicationContext)
            repository.load()
            val today = PersianDateUtils.today()
            val enabledCategories = settings.enabledOccasionCategories()
            val index = OccasionIndex.build(
                catalog = repository.state.value.catalog,
                jalaliYears = listOf(today.year),
                lunarOffsetDays = settings.lunarOffsetDays,
                enabledCategories = enabledCategories,
                enabledCultures = settings.enabledOccasionCultures(),
            )
            val events = index.on(today.year, today.month, today.day)
            if (events.isNotEmpty()) {
                val notificationContext = applicationContext.forLanguage(settings.languageTag)
                // Channel labels are updated in the same language used for this notification.
                NotificationChannels.create(notificationContext)
                notifyOccurrence(
                    context = notificationContext,
                    events = events,
                    year = today.year,
                    month = today.month,
                    day = today.day,
                    languageTag = settings.languageTag,
                    numeralMode = settings.numeralMode,
                    themeMode = settings.themeMode,
                )
            }
            notifyUpcomingFavorites(
                settings = settings,
                catalog = repository.state.value.catalog,
                today = today,
                enabledCategories = enabledCategories,
            )
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    /** Reminds the user a few days before an occasion they starred, so there is time to prepare. */
    private fun notifyUpcomingFavorites(
        settings: AppSettings,
        catalog: OccasionCatalog,
        today: PersianDate,
        enabledCategories: Set<OccasionCategory>,
    ) {
        val leadDays = settings.occasionReminderLeadDays
        val favoriteIds = catalog.canonicalFavoriteIds(settings.favoriteOccasionIds)
        if (leadDays <= 0 || favoriteIds.isEmpty() || catalog.occasions.isEmpty()) return
        val index = OccasionIndex.build(
            catalog = catalog,
            jalaliYears = listOf(today.year, today.year + 1),
            lunarOffsetDays = settings.lunarOffsetDays,
            enabledCategories = enabledCategories,
            enabledCultures = settings.enabledOccasionCultures(),
        )
        val upcoming = OccasionPlanner.upcoming(
            index = index,
            jalaliYears = listOf(today.year, today.year + 1),
            nowEpochMillis = System.currentTimeMillis(),
            favoriteIds = favoriteIds,
            favoritesOnly = true,
            limit = MAX_UPCOMING_REMINDERS,
        ).filter { it.daysUntil == leadDays.toLong() }
        if (upcoming.isEmpty()) return
        val notificationContext = applicationContext.forLanguage(settings.languageTag)
        NotificationChannels.create(notificationContext)
        notifyUpcomingOccasions(
            context = notificationContext,
            occasions = upcoming.map { it.occasion },
            leadDays = leadDays,
            languageTag = settings.languageTag,
            numeralMode = settings.numeralMode,
            accent = notificationAccent(notificationContext, settings),
        )
    }

    private fun notifyUpcomingOccasions(
        context: Context,
        occasions: List<Occasion>,
        leadDays: Int,
        languageTag: String,
        numeralMode: NumeralMode,
        accent: Int,
    ) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return

        val bidi = BidiFormatter.getInstance(languageTag == "fa")
        val title = context.getString(R.string.calendar_notification_upcoming_title)
        val days = context.getString(
            R.string.calendar_notification_upcoming_days,
            TextNormalizer.formatDigits(leadDays.toString(), numeralMode),
        )
        val titles = occasions.map { bidi.unicodeWrap(it.title(languageTag)) }
        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
            .setSummaryText(days)
        titles.take(MAX_VISIBLE_EVENTS).forEach { inbox.addLine(it) }

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("marbledo://calendar")
            putExtra(MainActivity.EXTRA_DESTINATION, "calendar")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            UPCOMING_REQUEST_CODE,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val collapsedUpcoming = listOf(days, titles.firstOrNull().orEmpty()).filter { it.isNotBlank() }.joinToString(" · ")
        val notification = NotificationCompat.Builder(context, NotificationChannels.CALENDAR)
            .addExtras(Bundle().apply {
                putBoolean(EXTRA_EDUCATIONAL_CONTENT, occasions.any { it.category == OccasionCategory.EDUCATIONAL })
                putStringArrayList(EXTRA_CULTURES, ArrayList(occasions.flatMap { it.cultures }.map { it.key }.distinct()))
            })
            .setSmallIcon(R.drawable.ic_stat_calendar)
            // The indigo baked into this asset does not belong to any theme but the base one;
            // repaint its plate in the accent the alert already wears.
            .setLargeIcon(NotificationArtwork.tintedFallbackIcon(context, R.drawable.ic_notification_calendar_large, accent))
            .setColor(accent)
            .setContentTitle(title)
            .setContentText(collapsedUpcoming)
            .setNumber(occasions.size)
            .setStyle(inbox)
            .setContentIntent(pending)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(NotificationCompat.Builder(context, NotificationChannels.CALENDAR)
                .setSmallIcon(R.drawable.ic_stat_calendar)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(context.getString(R.string.notification_private))
                .setShowWhen(false).build())
            .setShowWhen(false)
            .setAutoCancel(true)
            .addAction(
                R.drawable.ic_stat_calendar,
                context.getString(R.string.calendar_notification_open),
                pending,
            )
            .build()
        NotificationManagerCompat.from(context).notify(UPCOMING_NOTIFICATION_ID, notification)
    }

    private fun notifyOccurrence(
        context: Context,
        events: List<Occasion>,
        year: Int,
        month: Int,
        day: Int,
        languageTag: String,
        numeralMode: NumeralMode,
        themeMode: AppThemeMode,
    ) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return

        val isRtl = languageTag == "fa"
        val bidi = BidiFormatter.getInstance(isRtl)
        val dayStart = PersianDateUtils.startOfJalaliDay(year, month, day) ?: System.currentTimeMillis()
        val dateLabel = PersianDateUtils.fullDateWithWeekday(
            epochMillis = dayStart,
            languageTag = languageTag,
            numeralMode = numeralMode,
        )
        val eventCount = context.resources.getQuantityString(
            R.plurals.calendar_notification_count,
            events.size,
            TextNormalizer.formatDigits(events.size.toString(), numeralMode),
        )
        val eventTitles = events.map { bidi.unicodeWrap(it.title(languageTag)) }
        val title = context.getString(R.string.calendar_notification_title)
        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle(dateLabel)
            .setSummaryText(eventCount)
        eventTitles.take(MAX_VISIBLE_EVENTS).forEach { inbox.addLine(it) }
        val hiddenCount = eventTitles.size - MAX_VISIBLE_EVENTS
        if (hiddenCount > 0) {
            inbox.addLine(
                context.resources.getQuantityString(
                    R.plurals.calendar_notification_more,
                    hiddenCount,
                    TextNormalizer.formatDigits(hiddenCount.toString(), numeralMode),
                ),
            )
        }

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("marbledo://calendar/$year/$month/$day")
            putExtra(MainActivity.EXTRA_DESTINATION, "calendar")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val requestCode = year * 10_000 + month * 100 + day
        val pending = PendingIntent.getActivity(
            context,
            requestCode,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val collapsedEvent = listOf(dateLabel, eventTitles.firstOrNull().orEmpty()).filter { it.isNotBlank() }.joinToString(" · ")
        val mood = NotificationArtwork.mood(
            hasHoliday = events.any(Occasion::isHoliday),
            hasReligiousOccasion = events.any { it.category == OccasionCategory.RELIGIOUS },
            hasOccasion = events.isNotEmpty(),
            tasksDueToday = 0,
        )
        // The badge wears the app theme's accent; the mood keeps its own chip on it.
        val themeAccent = notificationAccent(context, themeMode)
        val largeIcon = NotificationArtwork.dateBadge(
            context = context,
            dayDigits = TextNormalizer.formatDigits(day.toString(), numeralMode),
            monthLabel = PersianDateUtils.monthName(month, languageTag),
            mood = mood,
            accentColor = themeAccent,
        ) ?: NotificationArtwork.tintedFallbackIcon(context, R.drawable.ic_notification_calendar_large, themeAccent)
        // The shade tint follows the app theme, like every other notification. It used to be the
        // semantic mood colour here, which is why a per-day occasion alert kept the old indigo (or
        // the fixed red) after a theme switch while the rest of the app repainted.
        val accentColor = themeAccent

        // The once-a-day briefing goes out on the silent occasions channel: it is information
        // about the day, not an alarm, and it arrives at the hour the user picked.
        val notification = NotificationCompat.Builder(context, NotificationChannels.OCCASIONS)
            .addExtras(Bundle().apply {
                putBoolean(EXTRA_EDUCATIONAL_CONTENT, events.any { it.category == OccasionCategory.EDUCATIONAL })
                putStringArrayList(EXTRA_CULTURES, ArrayList(events.flatMap { it.cultures }.map { it.key }.distinct()))
            })
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setContentTitle(title)
            .setContentText(collapsedEvent)
            .setNumber(events.size)
            .setStyle(inbox)
            .setContentIntent(pending)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(NotificationCompat.Builder(context, NotificationChannels.OCCASIONS)
                .setSmallIcon(R.drawable.ic_stat_calendar)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(context.getString(R.string.notification_private))
                .setShowWhen(false).build())
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .addAction(
                R.drawable.ic_stat_calendar,
                context.getString(R.string.calendar_notification_open),
                pending,
            )
            .build()
        NotificationManagerCompat.from(context).notify(requestCode, notification)
    }

    companion object {
        private const val EXTRA_CULTURES = "com.marble098.marbledo.OCCASION_CULTURES"

        /** Withdraw already-posted mixed summaries when a culture pack is hidden. */
        fun clearHiddenCultureNotifications(context: Context, enabled: Set<OccasionCulture>) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val keys = enabled.map { it.key }.toSet()
            manager.activeNotifications.filter { posted ->
                // The daily briefing moved to its own channel; checking only the old one left a hidden
                // culture's notification standing in the shade.
                if (posted.notification.channelId !in setOf(NotificationChannels.CALENDAR, NotificationChannels.OCCASIONS)) false
                else posted.notification.extras.getStringArrayList(EXTRA_CULTURES)?.any { it !in keys }
                    ?: (enabled != OccasionCulture.all)
            }.forEach { manager.cancel(it.tag, it.id) }
        }

        private const val EXTRA_EDUCATIONAL_CONTENT = "com.marble098.marbledo.EDUCATIONAL_CONTENT"

        /** Remove already-posted mixed summaries too, not just future school reminders. */
        fun clearEducationalNotifications(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.activeNotifications.filter { it.notification.extras.getBoolean(EXTRA_EDUCATIONAL_CONTENT, false) }
                .forEach { manager.cancel(it.tag, it.id) }
        }

        const val WORK_NAME = "marbledo-calendar-occasions"
        const val WORK_TAG = "marbledo-calendar"
        private const val MAX_VISIBLE_EVENTS = 5
        private const val MAX_UPCOMING_REMINDERS = 5
        private const val UPCOMING_REQUEST_CODE = 6_400
        private const val UPCOMING_NOTIFICATION_ID = 6_400
    }
}

object CalendarNotificationWorkInitializer {
    /**
     * Arms the once-a-day briefing at [hour] (the user's "morning briefing hour", default 08:00).
     *
     * The hour comes from the [ReminderPreferences] mirror, not from DataStore: this runs from the
     * Application and from the boot receiver, where a suspending read would mean doing the work
     * twice. `UPDATE` re-arms the request whenever the hour or the settings change, and the
     * initial delay is always the *next* occurrence of that hour, so changing 08:00 to 20:00 does
     * not leave the old 08:00 alarm in place.
     */
    fun ensureDaily(context: Context, hour: Int = ReminderPreferences.occasionHour(context)) {
        val delay = ReminderPreferences.delayUntilHour(hour)
        val request = PeriodicWorkRequestBuilder<CalendarOccurrenceWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(CalendarOccurrenceWorker.WORK_TAG)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            CalendarOccurrenceWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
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
