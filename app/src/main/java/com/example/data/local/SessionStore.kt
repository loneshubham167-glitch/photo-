package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "photo_select_pro_session"
)

enum class SessionRole {
    NONE,
    PHOTOGRAPHER,
    CLIENT
}

data class UserSession(
    val role: SessionRole = SessionRole.NONE,
    val userId: String = "",
    val deviceNotificationsEnabled: Boolean = false
)

/**
 * Stores non-sensitive session pointers and UI preferences.
 * Passwords and Google Drive OAuth access tokens are NEVER stored in DataStore.
 */
class SessionStore(private val context: Context) {
    private object Keys {
        val ROLE = stringPreferencesKey("session_role")
        val USER_ID = stringPreferencesKey("session_user_id")
        val DEVICE_ALERTS = booleanPreferencesKey("device_alerts_enabled")
    }

    val sessionFlow: Flow<UserSession> = context.sessionDataStore.data.map { prefs ->
        val roleName = prefs[Keys.ROLE] ?: SessionRole.NONE.name
        val role = SessionRole.entries.firstOrNull { it.name == roleName } ?: SessionRole.NONE
        UserSession(
            role = role,
            userId = prefs[Keys.USER_ID].orEmpty(),
            deviceNotificationsEnabled = prefs[Keys.DEVICE_ALERTS] ?: false
        )
    }

    suspend fun saveSession(role: SessionRole, userId: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ROLE] = role.name
            prefs[Keys.USER_ID] = userId
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ROLE] = SessionRole.NONE.name
            prefs[Keys.USER_ID] = ""
        }
    }

    suspend fun setDeviceAlertsEnabled(enabled: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.DEVICE_ALERTS] = enabled
        }
    }
}
