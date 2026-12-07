package org.umn.utsmap.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.kostellaDataStore: DataStore<Preferences> by preferencesDataStore(name = "kostella_prefs")

data class StoredSessionPrefs(
    val activeRole: String = "NONE",
    val isGuest: Boolean = false,
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val lastSyncAtMillis: Long = 0L
)

class SessionPreferences(private val context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val ACTIVE_ROLE = stringPreferencesKey("active_role")
        val IS_GUEST = booleanPreferencesKey("is_guest")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val FULL_NAME = stringPreferencesKey("full_name")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
    }

    val prefsFlow: Flow<StoredSessionPrefs> = appContext.kostellaDataStore.data.map { prefs ->
        StoredSessionPrefs(
            activeRole = prefs[Keys.ACTIVE_ROLE] ?: "NONE",
            isGuest = prefs[Keys.IS_GUEST] ?: false,
            userId = prefs[Keys.USER_ID] ?: "",
            email = prefs[Keys.EMAIL] ?: "",
            fullName = prefs[Keys.FULL_NAME] ?: "",
            lastSyncAtMillis = prefs[Keys.LAST_SYNC_AT] ?: 0L
        )
    }

    suspend fun getSnapshot(): StoredSessionPrefs = prefsFlow.first()

    suspend fun saveAuthenticatedSession(
        userId: String,
        email: String,
        fullName: String,
        role: String
    ) {
        appContext.kostellaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_ROLE] = role
            prefs[Keys.IS_GUEST] = false
            prefs[Keys.USER_ID] = userId
            prefs[Keys.EMAIL] = email
            prefs[Keys.FULL_NAME] = fullName
        }
    }

    suspend fun saveGuestSession() {
        appContext.kostellaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_ROLE] = "TENANT"
            prefs[Keys.IS_GUEST] = true
            prefs[Keys.USER_ID] = ""
            prefs[Keys.EMAIL] = ""
            prefs[Keys.FULL_NAME] = "Guest"
        }
    }

    suspend fun clearSession() {
        appContext.kostellaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_ROLE] = "NONE"
            prefs[Keys.IS_GUEST] = false
            prefs[Keys.USER_ID] = ""
            prefs[Keys.EMAIL] = ""
            prefs[Keys.FULL_NAME] = ""
        }
    }

    suspend fun updateLastSyncTimestamp(timestampMillis: Long) {
        appContext.kostellaDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_AT] = timestampMillis
        }
    }
}
