package com.musicroom.android.data.remote

import kotlinx.serialization.json.Json
import retrofit2.HttpException

class PlaylistConflictException(
    val playlist: PlaylistResponse,
) : RuntimeException("Playlist was modified concurrently")

class PlaylistRepository(
    private val api: PlaylistApi,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun list(): List<PlaylistResponse> =
        api.list()

    suspend fun create(
        title: String,
        visibility: String = "PUBLIC",
        editLicense: String = "EVERYONE",
    ): PlaylistResponse =
        api.create(PlaylistCreateRequest(title.trim(), visibility, editLicense))

    suspend fun get(playlistId: String): PlaylistResponse =
        api.get(playlistId)

    suspend fun update(
        playlistId: String,
        title: String,
        visibility: String? = null,
        editLicense: String? = null,
        version: Long,
    ): PlaylistResponse =
        conflictAware {
            api.update(
                playlistId,
                PlaylistUpdateRequest(title.trim(), visibility, editLicense, version),
            )
        }

    suspend fun invite(playlistId: String, userId: String): PlaylistResponse =
        api.invite(playlistId, userId)

    suspend fun uninvite(playlistId: String, userId: String): PlaylistResponse =
        api.uninvite(playlistId, userId)

    suspend fun delete(playlistId: String, version: Long) {
        conflictAware {
            api.delete(playlistId, version)
        }
    }

    suspend fun addTrack(
        playlistId: String,
        trackId: String,
        version: Long,
    ): PlaylistResponse =
        conflictAware {
            api.addTrack(
                playlistId,
                PlaylistTrackAddRequest(trackId = trackId, version = version),
            )
        }

    suspend fun removeTrack(
        playlistId: String,
        trackId: String,
        version: Long,
    ): PlaylistResponse =
        conflictAware {
            api.removeTrack(playlistId, trackId, version)
        }

    suspend fun moveTrack(
        playlistId: String,
        trackId: String,
        beforeTrackId: String?,
        afterTrackId: String?,
        version: Long,
    ): PlaylistResponse =
        conflictAware {
            api.moveTrack(
                playlistId,
                trackId,
                PlaylistTrackMoveRequest(
                    beforeTrackId = beforeTrackId,
                    afterTrackId = afterTrackId,
                    version = version,
                ),
            )
        }

    private suspend fun <T> conflictAware(block: suspend () -> T): T =
        try {
            block()
        } catch (exception: HttpException) {
            if (exception.code() != 409) throw exception
            val body = exception.response()?.errorBody()?.string()
            val conflict = body?.let {
                try {
                    json.decodeFromString<PlaylistConflictResponse>(it)
                } catch (_: Exception) {
                    null
                }
            } ?: throw exception
            throw PlaylistConflictException(conflict.playlist)
        }
}
