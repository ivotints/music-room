package com.musicroom.event

import com.musicroom.common.error.ApiException
import com.musicroom.track.TrackEntity
import com.musicroom.track.TrackRepository
import com.musicroom.track.TrackResponse
import com.musicroom.ws.EventUpdatePublisher
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Service
class EventService(
    private val eventRepository: EventRepository,
    private val eventTrackRepository: EventTrackRepository,
    private val eventVoteRepository: EventVoteRepository,
    private val eventInviteRepository: EventInviteRepository,
    private val trackRepository: TrackRepository,
    private val eventUpdatePublisher: EventUpdatePublisher,
) {
    @Transactional
    fun create(ownerId: UUID, request: EventCreateRequest): EventResponse {
        validateLicense(request)
        val event = eventRepository.save(
            EventEntity(
                ownerId = ownerId,
                title = request.title.trim(),
                visibility = request.visibility,
                voteLicense = request.voteLicense,
                latitude = request.latitude,
                longitude = request.longitude,
                radiusMeters = request.radiusMeters,
                startsAt = request.startsAt,
                endsAt = request.endsAt,
            ),
        )

        request.trackIds.distinct().forEachIndexed { position, trackId ->
            val track = findTrack(trackId)
            eventTrackRepository.save(
                EventTrackEntity(
                    eventId = event.id,
                    trackId = track.id,
                    position = position,
                    addedBy = ownerId,
                ),
            )
        }
        return toResponse(event)
    }

    @Transactional(readOnly = true)
    fun list(userId: UUID): List<EventResponse> =
        eventRepository.findAllByOrderByCreatedAtDesc()
            .filter { event ->
                event.visibility == EventVisibility.PUBLIC ||
                    event.ownerId == userId ||
                    eventInviteRepository.existsByEventIdAndUserId(event.id, userId)
            }
            .map(::toResponse)

    @Transactional(readOnly = true)
    fun get(userId: UUID, eventId: UUID): EventResponse {
        val event = findEvent(eventId)
        ensureCanView(userId, event)
        return toResponse(event)
    }

    @Transactional
    fun invite(ownerId: UUID, eventId: UUID, invitedUserId: UUID) {
        val event = findEvent(eventId)
        if (event.ownerId != ownerId) {
            throw ApiException(HttpStatus.FORBIDDEN, "NOT_EVENT_OWNER", "Only the event owner can invite users")
        }
        eventInviteRepository.save(
            EventInviteEntity(eventId = event.id, userId = invitedUserId),
        )
    }

    @Transactional
    fun vote(
        userId: UUID,
        eventId: UUID,
        trackId: UUID,
        request: VoteRequest,
    ): EventQueueResponse {
        val event = eventRepository.findByIdForVote(eventId)
            ?: throw ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found")
        ensureCanView(userId, event)
        ensureVoteAllowed(userId, event, request)
        findTrack(trackId)

        if (!eventTrackRepository.existsById(EventTrackId(eventId, trackId))) {
            throw ApiException(HttpStatus.NOT_FOUND, "TRACK_NOT_IN_EVENT", "Track is not in this event")
        }
        if (eventVoteRepository.existsByEventIdAndTrackIdAndUserId(eventId, trackId, userId)) {
            throw ApiException(HttpStatus.CONFLICT, "ALREADY_VOTED", "You already voted for this track")
        }

        eventVoteRepository.save(
            EventVoteEntity(eventId = eventId, trackId = trackId, userId = userId),
        )
        event.updatedAt = Instant.now()
        eventRepository.save(event)
        val queue = queue(userId, eventId)
        eventUpdatePublisher.publish(eventId, queue)
        return queue
    }

    @Transactional
    fun unvote(userId: UUID, eventId: UUID, trackId: UUID): EventQueueResponse {
        val event = eventRepository.findByIdForVote(eventId)
            ?: throw ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found")
        ensureCanView(userId, event)
        val id = EventVoteId(eventId, trackId, userId)
        if (!eventVoteRepository.existsById(id)) {
            throw ApiException(HttpStatus.NOT_FOUND, "VOTE_NOT_FOUND", "Vote not found")
        }
        eventVoteRepository.deleteById(id)
        event.updatedAt = Instant.now()
        eventRepository.save(event)
        val queue = queue(userId, eventId)
        eventUpdatePublisher.publish(eventId, queue)
        return queue
    }

    @Transactional(readOnly = true)
    fun queue(userId: UUID, eventId: UUID): EventQueueResponse {
        val event = findEvent(eventId)
        ensureCanView(userId, event)
        val tracks = eventTrackRepository.findByEventIdOrderByPosition(eventId)
        val items = tracks.map { eventTrack ->
            val track = findTrack(eventTrack.trackId)
            QueueItemResponse(
                track = track.toResponse(),
                position = eventTrack.position,
                voteCount = eventVoteRepository.countByEventIdAndTrackId(eventId, eventTrack.trackId),
                votedByMe = eventVoteRepository.existsByEventIdAndTrackIdAndUserId(
                    eventId,
                    eventTrack.trackId,
                    userId,
                ),
            )
        }.sortedWith(
            compareByDescending<QueueItemResponse> { it.voteCount }
                .thenBy { it.position },
        )
        return EventQueueResponse(eventId = eventId, items = items)
    }

    private fun ensureCanView(userId: UUID, event: EventEntity) {
        if (
            event.visibility == EventVisibility.PRIVATE &&
            event.ownerId != userId &&
            !eventInviteRepository.existsByEventIdAndUserId(event.id, userId)
        ) {
            throw ApiException(HttpStatus.FORBIDDEN, "EVENT_NOT_VISIBLE", "Event is private")
        }
    }

    private fun ensureVoteAllowed(
        userId: UUID,
        event: EventEntity,
        request: VoteRequest,
    ) {
        val now = Instant.now()
        if (event.startsAt != null && now.isBefore(event.startsAt)) {
            throw ApiException(HttpStatus.FORBIDDEN, "EVENT_NOT_STARTED", "Event has not started")
        }
        if (event.endsAt != null && now.isAfter(event.endsAt)) {
            throw ApiException(HttpStatus.FORBIDDEN, "EVENT_ENDED", "Event has ended")
        }

        when (event.voteLicense) {
            VoteLicense.EVERYONE -> Unit
            VoteLicense.INVITED -> {
                if (
                    event.ownerId != userId &&
                    !eventInviteRepository.existsByEventIdAndUserId(event.id, userId)
                ) {
                    throw ApiException(HttpStatus.FORBIDDEN, "VOTE_NOT_INVITED", "Voting is invite-only")
                }
            }
            VoteLicense.GEO -> {
                val latitude = request.latitude
                val longitude = request.longitude
                val eventLatitude = event.latitude
                val eventLongitude = event.longitude
                val radius = event.radiusMeters
                if (
                    latitude == null ||
                    longitude == null ||
                    eventLatitude == null ||
                    eventLongitude == null ||
                    radius == null ||
                    haversineMeters(latitude, longitude, eventLatitude, eventLongitude) > radius
                ) {
                    throw ApiException(
                        HttpStatus.FORBIDDEN,
                        "OUTSIDE_EVENT_AREA",
                        "You are outside the event area",
                    )
                }
            }
        }
    }

    private fun validateLicense(request: EventCreateRequest) {
        if (
            request.voteLicense == VoteLicense.GEO &&
            (request.latitude == null || request.longitude == null || request.radiusMeters == null)
        ) {
            throw ApiException(
                HttpStatus.BAD_REQUEST,
                "GEO_LICENSE_INCOMPLETE",
                "GEO voting requires latitude, longitude and radiusMeters",
            )
        }
        if (
            request.startsAt != null &&
            request.endsAt != null &&
            request.endsAt.isBefore(request.startsAt)
        ) {
            throw ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_EVENT_TIME",
                "endsAt must be after startsAt",
            )
        }
    }

    private fun findEvent(eventId: UUID): EventEntity =
        eventRepository.findById(eventId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found")
        }

    private fun findTrack(trackId: UUID): TrackEntity =
        trackRepository.findById(trackId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "TRACK_NOT_FOUND", "Track not found")
        }

    private fun toResponse(event: EventEntity): EventResponse =
        EventResponse(
            id = event.id,
            ownerId = event.ownerId,
            title = event.title,
            visibility = event.visibility,
            voteLicense = event.voteLicense,
            latitude = event.latitude,
            longitude = event.longitude,
            radiusMeters = event.radiusMeters,
            startsAt = event.startsAt,
            endsAt = event.endsAt,
            createdAt = event.createdAt,
            updatedAt = event.updatedAt,
        )

    private fun TrackEntity.toResponse(): TrackResponse =
        TrackResponse(
            id = id,
            title = title,
            artist = artist,
            mediaPath = mediaPath,
            durationMs = durationMs,
            license = license,
            sourceUrl = sourceUrl,
            createdAt = createdAt,
        )

    private fun haversineMeters(
        latitude1: Double,
        longitude1: Double,
        latitude2: Double,
        longitude2: Double,
    ): Double {
        val earthRadiusMeters = 6_371_000.0
        val lat1 = Math.toRadians(latitude1)
        val lat2 = Math.toRadians(latitude2)
        val deltaLat = lat2 - lat1
        val deltaLon = Math.toRadians(longitude2 - longitude1)
        val a = sin(deltaLat / 2) * sin(deltaLat / 2) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
        return earthRadiusMeters * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
