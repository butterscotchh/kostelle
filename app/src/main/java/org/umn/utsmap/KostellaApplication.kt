package org.umn.utsmap

import android.app.Application
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.di.AppContainer
import org.umn.utsmap.notification.KostellaNotificationHelper
import org.umn.utsmap.util.NetworkMonitor
import org.umn.utsmap.worker.SyncScheduler

class KostellaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        KostellaNotificationHelper.ensureNotificationChannels(this)
        container = AppContainer(this)
        KostellaRepository.attachContainer(container)

        NetworkMonitor.start(this) {
            SyncScheduler.enqueueImmediateSync(this)
        }
        SyncScheduler.schedulePeriodicSync(this)
    }
}
