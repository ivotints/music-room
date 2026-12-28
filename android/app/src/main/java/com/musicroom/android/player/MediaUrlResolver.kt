package com.musicroom.android.player

import com.musicroom.android.data.local.SettingsStore
import kotlinx.coroutines.flow.first
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class MediaUrlResolver(private val settings: SettingsStore) {
    suspend fun resolve(filename: String): String {
        val base = settings.backendUrl.first().toHttpUrlOrNull()
            ?: throw IllegalStateException("Invalid backend URL")

        return base.newBuilder()
            .addPathSegments("media/tracks")
            .addPathSegment(filename)
            .build()
            .toString()
    }
}
