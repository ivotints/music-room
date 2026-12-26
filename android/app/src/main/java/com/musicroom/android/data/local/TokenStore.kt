package com.musicroom.android.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.sessionStore by preferencesDataStore("session")

class TokenStore(private val context: Context) {
    private val accessKey = stringPreferencesKey("access_token")
    private val refreshKey = stringPreferencesKey("refresh_token")
    private val migrationMutex = Mutex()
    private var migrationComplete = false

    private val securePreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "musicroom_secure_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    suspend fun accessToken(): String? {
        migrateLegacyTokens()
        return securePreferences.getString(ACCESS_TOKEN, null)
    }

    suspend fun refreshToken(): String? {
        migrateLegacyTokens()
        return securePreferences.getString(REFRESH_TOKEN, null)
    }

    suspend fun save(accessToken: String, refreshToken: String) {
        securePreferences.edit()
            .putString(ACCESS_TOKEN, accessToken)
            .putString(REFRESH_TOKEN, refreshToken)
            .apply()

        context.sessionStore.edit {
            it.clear()
        }
    }

    suspend fun clear() {
        securePreferences.edit().clear().apply()
        context.sessionStore.edit { it.clear() }
    }

    private suspend fun migrateLegacyTokens() {
        migrationMutex.withLock {
            if (migrationComplete) return

            val legacy = context.sessionStore.data.first()
            val accessToken = legacy[accessKey]
            val refreshToken = legacy[refreshKey]

            if (accessToken != null && refreshToken != null) {
                securePreferences.edit()
                    .putString(ACCESS_TOKEN, accessToken)
                    .putString(REFRESH_TOKEN, refreshToken)
                    .apply()
                context.sessionStore.edit { it.clear() }
            }

            migrationComplete = true
        }
    }

    companion object {
        private const val ACCESS_TOKEN = "access_token"
        private const val REFRESH_TOKEN = "refresh_token"
    }
}
