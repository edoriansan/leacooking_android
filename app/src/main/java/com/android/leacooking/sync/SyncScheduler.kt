package com.android.leacooking.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Schedules [SyncWorker] runs: once at app start (plus the recurring periodic work), and once
 * more after any significant local write. */
object SyncScheduler {
    private const val WORK_ON_START = "sync_on_start"
    private const val WORK_AFTER_WRITE = "sync_after_write"
    private const val WORK_PERIODIC = "sync_periodic"
    private const val PERIODIC_INTERVAL_MINUTES = 15L // WorkManager's enforced minimum

    private fun networkConstraints() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun scheduleOnAppStart(context: Context) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(networkConstraints())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(WORK_ON_START, ExistingWorkPolicy.KEEP, request)

        val periodicRequest = PeriodicWorkRequestBuilder<SyncWorker>(PERIODIC_INTERVAL_MINUTES, TimeUnit.MINUTES)
            .setConstraints(networkConstraints())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, periodicRequest)
    }

    fun scheduleAfterWrite(context: Context) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(networkConstraints())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(WORK_AFTER_WRITE, ExistingWorkPolicy.REPLACE, request)
    }
}
