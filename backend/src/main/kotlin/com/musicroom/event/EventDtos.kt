package com.musicroom.event

import com.musicroom.track.TrackResponse
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class EventCreateRequest(
    @field:NotBlank
    @field:Size(max = 255)
    val title: String,
    val visibility: EventVisibility = EventVisibility.PUBLIC,
    val voteLicense: VoteLicense = VoteLicense.EVERYONE,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int? = null,
    val startsAt: Instant? = null,
    val endsAt: Instant? = null,
    val trackIds: List<UUID> = emptyList(),
)

data class VoteRequest(
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class EventResponse(
    val id: UUID,
    val ownerId: UUID,
    val title: String,
    val visibility: EventVisibility,
    val voteLicense: VoteLicense,
    val latitude: Double?,
    val longitude: Double?,
    val radiusMeters: Int?,
    val startsAt: Instant?,
    val endsAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class QueueItemResponse(
    val track: TrackResponse,
    val position: Int,
    val voteCount: Long,
    val votedByMe: Boolean,
)

data class EventQueueResponse(
    val eventId: UUID,
    val items: List<QueueItemResponse>,
)
