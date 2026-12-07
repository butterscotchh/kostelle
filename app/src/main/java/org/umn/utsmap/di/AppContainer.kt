package org.umn.utsmap.di

import android.content.Context
import org.umn.utsmap.data.local.KostellaDatabase
import org.umn.utsmap.data.local.SessionPreferences
import org.umn.utsmap.data.remote.AuthRepository
import org.umn.utsmap.data.remote.SupabaseRemoteDataSource
import org.umn.utsmap.data.repository.KostellaLocalRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    private val database: KostellaDatabase by lazy {
        KostellaDatabase.getDatabase(appContext)
    }

    val sessionPreferences: SessionPreferences by lazy {
        SessionPreferences(appContext)
    }

    val remoteDataSource: SupabaseRemoteDataSource by lazy {
        SupabaseRemoteDataSource()
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(
            remoteDataSource = remoteDataSource,
            sessionPreferences = sessionPreferences
        )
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
