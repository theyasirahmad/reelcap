package com.vertus.focusguard.service

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.vertus.focusguard.data.db.FocusRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * WorkManager watchdog that runs every 15 minutes.
 * Checks if UsageMonitorService is alive and restarts it if not.
 * Also prunes old usage records.
 */
@HiltWorker
class WatchdogWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: FocusRepository
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG       = "Watchdog"
        private const val WORK_NAME = "fg_watchdog"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WatchdogWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.NONE)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 5, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            Log.d(TAG, "Watchdog scheduled")
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    override suspend fun doWork(): Result {
        return try {
            val config = repository.getConfig()

            if (config.isActive) {
                // Restart monitor service if not running
                UsageMonitorService.start(applicationContext)
                Log.d(TAG, "Watchdog: ensured monitor is running")
            }

            // Prune old records
            repository.pruneOldUsage()

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Watchdog error: ${e.message}")
            Result.retry()
        }
    }
}
