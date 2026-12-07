package org.umn.utsmap.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.jan.supabase.exceptions.HttpRequestException
import org.umn.utsmap.KostellaApplication
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.di.AppContainer
import org.umn.utsmap.notification.KostellaNotificationHelper
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? KostellaApplication)?.container
            ?: AppContainer(applicationContext)
        KostellaRepository.attachContainer(container)

        val pendingBefore = KostellaRepository.getPendingSyncCountOnce()
        val syncResult = KostellaRepository.syncNow()

        return if (syncResult.isSuccess) {
            if (pendingBefore > 0) {
                KostellaNotificationHelper.showSyncCompletedNotification(
                    context = applicationContext,
                    syncedItemCount = pendingBefore
                )
            }
            Result.success()
        } else {
            val error = syncResult.exceptionOrNull()
            val isTransientNetwork = error is UnknownHostException ||
                error is ConnectException ||
                error is SocketTimeoutException ||
                error is HttpRequestException
            if (isTransientNetwork && runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
}
