package com.marble098.marbledo.app.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.marbledo.core.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import com.marbledo.feature.calendar.OccasionRefreshResult
import com.marbledo.feature.calendar.OccasionRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Periodically refreshes the occasion catalog from the internet. The bundled seed and the last
 * cached feed stay usable offline, so a failed run never removes occasions from the calendar.
 */
class OccasionSyncWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val koin = org.koin.java.KoinJavaComponent.getKoin()
        if (!koin.get<SettingsRepository>().settings.first().occasionAutoUpdateEnabled) return@withContext Result.success()
        val repository = koin.get<OccasionRepository>()
        when (repository.refreshIfStale()) {
            OccasionRefreshResult.FAILED -> if (runAttemptCount < 2) Result.retry() else Result.success()
            else -> Result.success()
        }
    }

    companion object {
        const val WORK_NAME = "marbledo-occasion-sync"
        const val WORK_TAG = "marbledo-occasions"

        fun ensureDaily(context: Context) {
            val request = PeriodicWorkRequestBuilder<OccasionSyncWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .addTag(WORK_TAG)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
