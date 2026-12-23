package com.marble098.marbledo.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.marbledo.core.data.db.MarbleDatabase
import com.marbledo.core.data.repository.RoomFinanceRepository
import com.marbledo.core.data.repository.RoomHabitRepository
import com.marbledo.core.data.repository.RoomTaskRepository
import com.marbledo.core.data.settings.SettingsRepository
import com.marbledo.feature.calendar.OccasionRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Rebuilds the status-bar date icon. The six-hourly periodic run keeps it fresh, every normal run arms a one-time
 * refresh for the next local midnight so the day number changes on time, and resuming the app refreshes it too.
 * A midnight run never arms another midnight run; the next normal run does that.
 */
class PersistentCalendarNotificationWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            if (!redraw(applicationContext)) {
                cancelScheduled(applicationContext)
                return@withContext Result.success()
            }
            if (!inputData.getBoolean(KEY_MIDNIGHT_RUN, false)) {
                scheduleMidnightRefresh(applicationContext)
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "marbledo-persistent-calendar-refresh"
        const val IMMEDIATE_WORK_NAME = "marbledo-persistent-calendar-refresh-now"
        const val MIDNIGHT_WORK_NAME = "marbledo-persistent-calendar-midnight"
        private const val RETURN_WORK_NAME = "marbledo-persistent-calendar-return"
        private const val KEY_MIDNIGHT_RUN = "midnight_run"

        /** How long the card stays on a day that was tapped in its strip before it shows today again. */
        const val RETURN_SECONDS = 90L

        /**
         * Reads everything the card needs and posts it, turned to [picked] when a day was tapped. False
         * means the notification is switched off, and has been removed.
         */
        internal suspend fun redraw(context: Context, picked: LocalDate? = null): Boolean {
            val settings = SettingsRepository(context).settings.first()
            if (!settings.persistentDateNotificationEnabled) {
                PersistentCalendarNotification.cancel(context)
                return false
            }
            val database = MarbleDatabase.create(context)
            val tasks = RoomTaskRepository(database.taskDao()).snapshot()
            val occasions = OccasionRepository(context).also { it.load() }.state.value.catalog
            val habits = RoomHabitRepository(database.habitDao()).snapshot()
            PersistentCalendarNotification.update(
                context = context,
                settings = settings,
                tasks = tasks,
                catalog = occasions,
                extras = PersistentCalendarNotification.DayExtras(
                    finance = RoomFinanceRepository(database).snapshot(),
                    habits = habits.habits,
                    habitEntries = habits.entries,
                ),
                picked = picked,
            )
            return true
        }

        /** Puts the card back on today once nobody is reading the other day any more. */
        fun scheduleReturn(context: Context) {
            val request = OneTimeWorkRequestBuilder<PersistentCalendarNotificationWorker>()
                .setInitialDelay(RETURN_SECONDS, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(RETURN_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }

        fun cancelReturn(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(RETURN_WORK_NAME)
        }

        fun ensurePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<PersistentCalendarNotificationWorker>(
                6,
                TimeUnit.HOURS,
                1,
                TimeUnit.HOURS,
            ).build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        fun cancelScheduled(context: Context) {
            val workManager = WorkManager.getInstance(context.applicationContext)
            workManager.cancelUniqueWork(WORK_NAME)
            workManager.cancelUniqueWork(MIDNIGHT_WORK_NAME)
        }

        fun refreshNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<PersistentCalendarNotificationWorker>().build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        /** Queues one refresh for a minute after the next local midnight, replacing any earlier midnight job. */
        fun scheduleMidnightRefresh(context: Context, nowMillis: Long = System.currentTimeMillis()) {
            val zone = ZoneId.systemDefault()
            val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
            val delayMillis = Duration.between(now, nextMidnight).toMillis() + 60_000L
            val request = OneTimeWorkRequestBuilder<PersistentCalendarNotificationWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(Data.Builder().putBoolean(KEY_MIDNIGHT_RUN, true).build())
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                MIDNIGHT_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
