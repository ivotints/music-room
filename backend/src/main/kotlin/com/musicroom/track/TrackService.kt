package com.musicroom.track

import com.musicroom.common.error.ApiException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class TrackService(
    private val trackRepository: TrackRepository,
) {
    @Transactional(readOnly = true)
    fun list(query: String?): List<TrackResponse> =
        if (query.isNullOrBlank()) {
            trackRepository.findAllByOrderByTitleAsc()
        } else {
            trackRepository.search(query.trim())
        }.map(::toResponse)

    @Transactional(readOnly = true)
    fun get(trackId: UUID): TrackResponse =
        toResponse(
            trackRepository.findById(trackId).orElseThrow {
                ApiException(HttpStatus.NOT_FOUND, "TRACK_NOT_FOUND", "Track not found")
            },
        )

    private fun toResponse(track: TrackEntity): TrackResponse =
        TrackResponse(
            id = track.id,
            title = track.title,
            artist = track.artist,
            mediaPath = track.mediaPath,
            durationMs = track.durationMs,
            license = track.license,
            sourceUrl = track.sourceUrl,
            createdAt = track.createdAt,
        )
}
