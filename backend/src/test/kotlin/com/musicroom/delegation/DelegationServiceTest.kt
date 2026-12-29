package com.musicroom.delegation

import com.musicroom.common.error.ApiException
import com.musicroom.device.DeviceEntity
import com.musicroom.device.DeviceRepository
import com.musicroom.friend.FriendshipEntity
import com.musicroom.friend.FriendshipRepository
import com.musicroom.friend.FriendshipStatus
import com.musicroom.track.TrackEntity
import com.musicroom.track.TrackRepository
import com.musicroom.user.UserEntity
import com.musicroom.user.UserRepository
import com.musicroom.ws.DeviceUpdatePublisher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.time.Instant
import java.util.Optional
import java.util.UUID

class DelegationServiceTest {
    private lateinit var deviceRepository: DeviceRepository
    private lateinit var delegationRepository: DeviceDelegationRepository
    private lateinit var playbackStateRepository: DevicePlaybackStateRepository
    private lateinit var friendshipRepository: FriendshipRepository
    private lateinit var userRepository: UserRepository
    private lateinit var trackRepository: TrackRepository
    private lateinit var deviceUpdatePublisher: DeviceUpdatePublisher
    private lateinit var delegationService: DelegationService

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
        deviceRepository = mock(DeviceRepository::class.java)
        delegationRepository = mock(DeviceDelegationRepository::class.java)
        playbackStateRepository = mock(DevicePlaybackStateRepository::class.java)
        friendshipRepository = mock(FriendshipRepository::class.java)
        userRepository = mock(UserRepository::class.java)
        trackRepository = mock(TrackRepository::class.java)
        deviceUpdatePublisher = mock(DeviceUpdatePublisher::class.java)
        delegationService = DelegationService(
            deviceRepository,
            delegationRepository,
            playbackStateRepository,
            friendshipRepository,
            userRepository,
            trackRepository,
            deviceUpdatePublisher,
        )
    }

    @Test
    fun `grant requires accepted friendship`() {
        val ownerId = UUID.randomUUID()
        val strangerId = UUID.randomUUID()
        val device = device(ownerId)

        `when`(deviceRepository.findById(device.id)).thenReturn(Optional.of(device))
        `when`(userRepository.existsById(strangerId)).thenReturn(true)
        `when`(friendshipRepository.findByUserPair(ownerId, strangerId)).thenReturn(null)

        val ex = assertThrows(ApiException::class.java) {
            delegationService.grant(ownerId, device.id, strangerId)
        }
        assertEquals(HttpStatus.FORBIDDEN, ex.status)
        assertEquals("NOT_FRIENDS", ex.code)
    }

    @Test
    fun `grant succeeds for accepted friend`() {
        val ownerId = UUID.randomUUID()
        val friendId = UUID.randomUUID()
        val device = device(ownerId)
        val friendUser = UserEntity(id = friendId, email = "friend@test.com", displayName = "Friend")
        val delegation = DeviceDelegationEntity(device.id, friendId, ownerId)

        `when`(deviceRepository.findById(device.id)).thenReturn(Optional.of(device))
        `when`(userRepository.existsById(friendId)).thenReturn(true)
        `when`(friendshipRepository.findByUserPair(ownerId, friendId)).thenReturn(
            FriendshipEntity(requesterId = ownerId, addresseeId = friendId, status = FriendshipStatus.ACCEPTED),
        )
        `when`(delegationRepository.existsByDeviceIdAndDelegateUserId(device.id, friendId)).thenReturn(false)
        `when`(
            delegationRepository.saveAndFlush(
                anyNonNull(DeviceDelegationEntity::class.java, delegation),
            ),
        ).thenReturn(delegation)
        `when`(delegationRepository.findByDeviceIdOrderByCreatedAtAsc(device.id))
            .thenReturn(listOf(delegation))
        `when`(userRepository.findAllById(listOf(friendId))).thenReturn(listOf(friendUser))

        val result = delegationService.grant(ownerId, device.id, friendId)

        assertEquals(1, result.size)
        assertEquals(friendId, result.first().delegateUserId)
    }

    @Test
    fun `sendCommand denies unauthorized user`() {
        val ownerId = UUID.randomUUID()
        val strangerId = UUID.randomUUID()
        val device = device(ownerId)

        `when`(deviceRepository.findById(device.id)).thenReturn(Optional.of(device))
        `when`(delegationRepository.existsByDeviceIdAndDelegateUserId(device.id, strangerId)).thenReturn(false)

        val ex = assertThrows(ApiException::class.java) {
            delegationService.sendCommand(
                strangerId,
                device.id,
                PlaybackCommandRequest(action = PlaybackAction.PLAY),
            )
        }
        assertEquals(HttpStatus.FORBIDDEN, ex.status)
        assertEquals("DELEGATION_ACCESS_DENIED", ex.code)
    }

    @Test
    fun `delegated friend can send SET_TRACK command and publish WS event`() {
        val ownerId = UUID.randomUUID()
        val friendId = UUID.randomUUID()
        val device = device(ownerId)
        val track = TrackEntity(
            id = UUID.randomUUID(),
            title = "Clair de Lune",
            artist = "Debussy",
            mediaPath = "/media/tracks/clair.ogg",
            durationMs = 200_000,
            license = "PUBLIC_DOMAIN",
            sourceUrl = null,
            createdAt = Instant.now(),
        )
        val state = DevicePlaybackStateEntity(deviceId = device.id)

        `when`(deviceRepository.findById(device.id)).thenReturn(Optional.of(device))
        `when`(delegationRepository.existsByDeviceIdAndDelegateUserId(device.id, friendId)).thenReturn(true)
        `when`(playbackStateRepository.findById(device.id)).thenReturn(Optional.of(state))
        `when`(trackRepository.existsById(track.id)).thenReturn(true)
        `when`(trackRepository.findById(track.id)).thenReturn(Optional.of(track))
        `when`(
            playbackStateRepository.saveAndFlush(
                anyNonNull(DevicePlaybackStateEntity::class.java, state),
            ),
        ).thenAnswer { it.arguments[0] }

        val response = delegationService.sendCommand(
            friendId,
            device.id,
            PlaybackCommandRequest(action = PlaybackAction.SET_TRACK, trackId = track.id),
        )

        assertTrue(response.isPlaying)
        assertEquals(track.id, response.currentTrack?.id)
        assertEquals(friendId, response.updatedBy)
        verify(deviceUpdatePublisher).publishCommand(
            deviceId = eqNonNull(device.id),
            action = eqNonNull(PlaybackAction.SET_TRACK),
            trackId = eqNonNull(track.id),
            positionMs = eqNonNull(0L),
            issuedBy = eqNonNull(friendId),
            state = eqNonNull(response),
        )
    }

    private fun device(ownerId: UUID) = DeviceEntity(
        id = UUID.randomUUID(),
        userId = ownerId,
        clientDeviceId = "android-1",
        name = "Pixel 8",
        platform = "ANDROID",
    )
}
