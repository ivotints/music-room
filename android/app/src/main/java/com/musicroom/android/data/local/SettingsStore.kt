package com.musicroom.android.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

class SettingsStore(private val context: Context) {
    private val key = stringPreferencesKey("backend_url")

    val backendUrl = context.dataStore.data.map { it[key] ?: EMULATOR_URL }

    suspend fun saveBackendUrl(url: String) {
        context.dataStore.edit { it[key] = url }
    }

    companion object {
        const val EMULATOR_URL = "http://10.0.2.2:8080"
        const val PHONE_URL = "http://<LAN-IP>:8080"
    }
}