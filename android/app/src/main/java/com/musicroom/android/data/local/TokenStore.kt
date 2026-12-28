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
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.Base64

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

    suspend fun userId(): String? {
        migrateLegacyTokens()
        securePreferences.getString(USER_ID, null)?.let { return it }

        val accessToken = securePreferences.getString(ACCESS_TOKEN, null) ?: return null
        val decodedUserId = decodeUserId(accessToken) ?: return null
        securePreferences.edit().putString(USER_ID, decodedUserId).apply()
        return decodedUserId
    }

    suspend fun save(
        accessToken: String,
        refreshToken: String,
        userId: String? = null,
    ) {
        val editor = securePreferences.edit()
            .putString(ACCESS_TOKEN, accessToken)
            .putString(REFRESH_TOKEN, refreshToken)
        if (userId != null) {
            editor.putString(USER_ID, userId)
        }
        editor.apply()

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

    private fun decodeUserId(accessToken: String): String? =
        try {
            val payload = accessToken.split('.').getOrNull(1) ?: return null
            val json = Base64.getUrlDecoder().decode(payload)
            JSONObject(String(json, StandardCharsets.UTF_8))
                .optString("sub")
                .ifBlank { null }
        } catch (_: Exception) {
            null
        }

    companion object {
        private const val ACCESS_TOKEN = "access_token"
        private const val REFRESH_TOKEN = "refresh_token"
        private const val USER_ID = "user_id"
    }
}
