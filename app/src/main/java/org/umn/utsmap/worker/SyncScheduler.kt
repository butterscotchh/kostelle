package org.umn.utsmap.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

object SyncScheduler {
    const val TAG_SYNC = "TAG_SYNC"
    const val TAG_IMMEDIATE_SYNC = "TAG_IMMEDIATE_SYNC"
    const val TAG_PERIODIC_SYNC = "TAG_PERIODIC_SYNC"
    private const val UNIQUE_IMMEDIATE_SYNC = "kostella_immediate_sync"
    private const val UNIQUE_PERIODIC_SYNC = "kostella_periodic_sync"

    private val connectedConstraints: Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun enqueueImmediateSync(context: Context) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(connectedConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .addTag(TAG_SYNC)
            .addTag(TAG_IMMEDIATE_SYNC)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(
                UNIQUE_IMMEDIATE_SYNC,
                ExistingWorkPolicy.KEEP,
                request
            )
    }

    fun cancelPendingImmediateSync(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(UNIQUE_IMMEDIATE_SYNC)
    }

    fun schedulePeriodicSync(context: Context) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(connectedConstraints)
            .addTag(TAG_SYNC)
            .addTag(TAG_PERIODIC_SYNC)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_SYNC,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }

    fun observeSyncWorkState(context: Context): Flow<WorkInfo.State?> {
        return WorkManager.getInstance(context.applicationContext)
            .getWorkInfosByTagFlow(TAG_SYNC)
            .map { infos ->
                val running = infos.firstOrNull { it.state == WorkInfo.State.RUNNING }
                if (running != null) return@map WorkInfo.State.RUNNING

                val immediateEnqueued = infos.firstOrNull {
                    it.tags.contains(TAG_IMMEDIATE_SYNC) && it.state == WorkInfo.State.ENQUEUED
                }
                if (immediateEnqueued != null) return@map WorkInfo.State.ENQUEUED

                infos.firstOrNull { it.tags.contains(TAG_IMMEDIATE_SYNC) }?.state
                    ?: infos.firstOrNull { it.state != WorkInfo.State.ENQUEUED }?.state
                    ?: WorkInfo.State.SUCCEEDED
            }
    }
}
