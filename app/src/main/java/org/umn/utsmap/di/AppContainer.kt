package org.umn.utsmap.di

import android.content.Context
import org.umn.utsmap.data.local.KostellaDatabase
import org.umn.utsmap.data.repository.KostellaLocalRepository

class AppContainer(context: Context) {
    private val database: KostellaDatabase by lazy {
        KostellaDatabase.getDatabase(context)
    }

    val localRepository: KostellaLocalRepository by lazy {
        KostellaLocalRepository(
            kosDao = database.kosDao(),
            roomUnitDao = database.roomUnitDao(),
            applicationDao = database.rentalApplicationDao(),
            invoiceDao = database.invoiceDao(),
            notificationDao = database.notificationDao(),
            localAccountDao = database.localAccountDao()
        )
    }
}
