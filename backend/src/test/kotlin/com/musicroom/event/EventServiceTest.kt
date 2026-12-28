package com.musicroom.event

import com.musicroom.common.error.ApiException
import com.musicroom.track.TrackEntity
import com.musicroom.track.TrackRepository
import com.musicroom.ws.EventUpdatePublisher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.util.Optional
import java.util.UUID

class EventServiceTest {
    private lateinit var eventRepository: EventRepository
    private lateinit var eventTrackRepository: EventTrackRepository
    private lateinit var eventVoteRepository: EventVoteRepository
    private lateinit var eventInviteRepository: EventInviteRepository
    private lateinit var trackRepository: TrackRepository
    private lateinit var eventUpdatePublisher: EventUpdatePublisher
    private lateinit var eventService: EventService

    private fun <T> anyNonNull(clazz: Class<T>, fallback: T): T {
        any(clazz)
        return fallback
    }

    private fun <T> eqNonNull(value: T): T {
        eq(value)
        return value
    }

    @BeforeEach
    fun setUp() {
        eventRepository = mock(EventRepository::class.java)
        eventTrackRepository = mock(EventTrackRepository::class.java)
        eventVoteRepository = mock(EventVoteRepository::class.java)
        eventInviteRepository = mock(EventInviteRepository::class.java)
        trackRepository = mock(TrackRepository::class.java)
        eventUpdatePublisher = mock(EventUpdatePublisher::class.java)
        eventService = EventService(
            eventRepository,
            eventTrackRepository,
            eventVoteRepository,
            eventInviteRepository,
            trackRepository,
            eventUpdatePublisher,
        )
    }

    @Test
    fun `vote saves one event vote and publishes queue`() {
        val userId = UUID.randomUUID()
        val event = event(userId)
        val track = track()
        `when`(eventRepository.findByIdForVote(event.id)).thenReturn(event)
        `when`(trackRepository.findById(track.id)).thenReturn(Optional.of(track))
        `when`(eventTrackRepository.existsById(EventTrackId(event.id, track.id))).thenReturn(true)
        `when`(
            eventVoteRepository.existsByEventIdAndTrackIdAndUserId(
                event.id,
                track.id,
                userId,
            ),
        ).thenReturn(false)
        `when`(
            eventVoteRepository.save(
                anyNonNull(EventVoteEntity::class.java, EventVoteEntity(event.id, track.id, userId)),
            ),
        ).thenAnswer { it.arguments[0] }
        `when`(
            eventRepository.save(
                anyNonNull(EventEntity::class.java, event),
            ),
        ).thenAnswer { it.arguments[0] }
        `when`(eventRepository.findById(event.id)).thenReturn(Optional.of(event))
        `when`(eventTrackRepository.findByEventIdOrderByPosition(event.id))
            .thenReturn(listOf(EventTrackEntity(event.id, track.id, 0, userId)))
        `when`(eventVoteRepository.countByEventIdAndTrackId(event.id, track.id)).thenReturn(1)

        val response = eventService.vote(userId, event.id, track.id, VoteRequest())

        assertEquals(1, response.items.size)
        assertEquals(1L, response.items.first().voteCount)
        verify(eventVoteRepository).save(
            anyNonNull(EventVoteEntity::class.java, EventVoteEntity(event.id, track.id, userId)),
        )
        verify(eventUpdatePublisher).publish(
            eqNonNull(event.id),
            anyNonNull(EventQueueResponse::class.java, EventQueueResponse(event.id, emptyList())),
        )
    }

    @Test
    fun `duplicate vote returns conflict`() {
        val userId = UUID.randomUUID()
        val event = event(userId)
        val track = track()
        `when`(eventRepository.findByIdForVote(event.id)).thenReturn(event)
        `when`(trackRepository.findById(track.id)).thenReturn(Optional.of(track))
        `when`(eventTrackRepository.existsById(EventTrackId(event.id, track.id))).thenReturn(true)
        `when`(
            eventVoteRepository.existsByEventIdAndTrackIdAndUserId(
                event.id,
                track.id,
                userId,
            ),
        ).thenReturn(true)

        val ex = assertThrows(ApiException::class.java) {
            eventService.vote(userId, event.id, track.id, VoteRequest())
        }

        assertEquals(HttpStatus.CONFLICT, ex.status)
        assertEquals("ALREADY_VOTED", ex.code)
    }

    @Test
    fun `geo vote rejects location outside radius`() {
        val userId = UUID.randomUUID()
        val event = event(userId).apply {
            voteLicense = VoteLicense.GEO
            latitude = 0.0
            longitude = 0.0
            radiusMeters = 100
        }
        `when`(eventRepository.findByIdForVote(event.id)).thenReturn(event)

        val ex = assertThrows(ApiException::class.java) {
            eventService.vote(
                userId,
                event.id,
                UUID.randomUUID(),
                VoteRequest(latitude = 1.0, longitude = 0.0),
            )
        }

        assertEquals(HttpStatus.FORBIDDEN, ex.status)
        assertEquals("OUTSIDE_EVENT_AREA", ex.code)
    }

    private fun event(ownerId: UUID): EventEntity =
        EventEntity(
            ownerId = ownerId,
            title = "Test event",
            visibility = EventVisibility.PUBLIC,
            voteLicense = VoteLicense.EVERYONE,
        )

    private fun track(): TrackEntity =
        TrackEntity(
            title = "Track",
            artist = "Artist",
            mediaPath = "/media/tracks/test.ogg",
            license = "PUBLIC_DOMAIN",
        )
}
