package dev.yasir.reelcap.service

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * FULL FLAVOR ONLY. Every 15 minutes, makes sure the fallback monitor is running.
 * Android 12+ may refuse to start a foreground service from the background.
 * That's expected: the monitor restarts the next time the app is opened.
 */
class WatchdogWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        runCatching { UsageMonitorService.start(applicationContext) }
            .onFailure { Log.i(TAG, "monitor not restarted from background: ${it.message}") }
        return Result.success()
    }

    companion object {
        private const val TAG = "Watchdog"
        private const val WORK_NAME = "fg_watchdog"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WatchdogWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
