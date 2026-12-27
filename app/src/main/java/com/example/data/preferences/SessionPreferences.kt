package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.luxoraDataStore by preferencesDataStore(name = "luxora_nexus_prefs")

data class StoredSession(
    val activeUid: String?,
    val sessionToken: String?,
    val expiresAtMs: Long,
    val languageCode: String,
    val backendBaseUrl: String
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val ACTIVE_UID = stringPreferencesKey("active_uid")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val EXPIRES_AT = longPreferencesKey("expires_at_ms")
        val LANGUAGE = stringPreferencesKey("language_code")
        val BACKEND_URL = stringPreferencesKey("backend_base_url")
    }

    val sessionFlow: Flow<StoredSession> = context.luxoraDataStore.data.map { prefs ->
        val expiry = prefs[Keys.EXPIRES_AT] ?: 0L
        val valid = expiry > System.currentTimeMillis()
        StoredSession(
            activeUid = if (valid) prefs[Keys.ACTIVE_UID] else null,
            sessionToken = if (valid) prefs[Keys.SESSION_TOKEN] else null,
            expiresAtMs = if (valid) expiry else 0L,
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            backendBaseUrl = prefs[Keys.BACKEND_URL] ?: DEFAULT_BACKEND_URL
        )
    }

    suspend fun saveSession(uid: String, token: String, ttlHours: Long = 24L) {
        val expiresAt = System.currentTimeMillis() + ttlHours * 60L * 60L * 1000L
        context.luxoraDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_UID] = uid
            prefs[Keys.SESSION_TOKEN] = token
            prefs[Keys.EXPIRES_AT] = expiresAt
        }
    }

    suspend fun clearSession() {
        context.luxoraDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_UID)
            prefs.remove(Keys.SESSION_TOKEN)
            prefs.remove(Keys.EXPIRES_AT)
        }
    }

    suspend fun saveLanguage(code: String) {
        context.luxoraDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = code
        }
    }

    suspend fun saveBackendUrl(url: String) {
        val normalized = url.trim().trimEnd('/')
        context.luxoraDataStore.edit { prefs ->
            prefs[Keys.BACKEND_URL] = normalized
        }
    }

    companion object {
        const val DEFAULT_BACKEND_URL = "https://luxora-nexus-backend.onrender.com"
    }
}
