package com.musicroom.android.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.sessionStore by preferencesDataStore("session")

class TokenStore(private val context: Context) {
    private val access = stringPreferencesKey("access_token")
    private val refresh = stringPreferencesKey("refresh_token")

    suspend fun accessToken() = context.sessionStore.data.first()[access]
    suspend fun refreshToken() = context.sessionStore.data.first()[refresh]

    suspend fun save(accessToken: String, refreshToken: String) {
        context.sessionStore.edit {
            it[access] = accessToken
            it[refresh] = refreshToken
        }
    }

    suspend fun clear() {
        context.sessionStore.edit { it.clear() }
    }
}
