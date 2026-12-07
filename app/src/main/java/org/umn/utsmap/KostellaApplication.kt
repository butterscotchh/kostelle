package org.umn.utsmap

import android.app.Application
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.di.AppContainer

class KostellaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        KostellaRepository.attachLocalRepository(container.localRepository)
    }
}
