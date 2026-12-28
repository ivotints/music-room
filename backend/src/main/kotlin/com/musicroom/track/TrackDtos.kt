package com.musicroom.track

import java.time.Instant
import java.util.UUID

data class TrackResponse(
    val id: UUID,
    val title: String,
    val artist: String,
    val mediaPath: String,
    val durationMs: Long?,
    val license: String,
    val sourceUrl: String?,
    val createdAt: Instant,
)
