package com.musicroom.delegation

import com.musicroom.common.error.ApiException
import com.musicroom.device.DeviceEntity
import com.musicroom.device.DeviceRepository
import com.musicroom.friend.FriendshipRepository
import com.musicroom.friend.FriendshipStatus
import com.musicroom.track.TrackEntity
import com.musicroom.track.TrackRepository
import com.musicroom.track.TrackResponse
import com.musicroom.user.UserRepository
import com.musicroom.ws.DeviceUpdatePublisher
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class DelegationService(
    private val deviceRepository: DeviceRepository,
    private val delegationRepository: DeviceDelegationRepository,
    private val playbackStateRepository: DevicePlaybackStateRepository,
    private val friendshipRepository: FriendshipRepository,
    private val userRepository: UserRepository,
    private val trackRepository: TrackRepository,
    private val deviceUpdatePublisher: DeviceUpdatePublisher,
) {
    @Transactional
    fun grant(ownerId: UUID, deviceId: UUID, delegateUserId: UUID): List<DeviceDelegationResponse> {
        val device = findOwnedDevice(ownerId, deviceId)
        if (ownerId == delegateUserId) {
            throw ApiException(
                HttpStatus.BAD_REQUEST,
                "CANNOT_DELEGATE_SELF",
                "You already own this device",
            )
        }
        if (!userRepository.existsById(delegateUserId)) {
            throw ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found")
        }
        val friendship = friendshipRepository.findByUserPair(ownerId, delegateUserId)
        if (friendship == null || friendship.status != FriendshipStatus.ACCEPTED) {
            throw ApiException(
                HttpStatus.FORBIDDEN,
                "NOT_FRIENDS",
                "Music control can only be delegated to accepted friends",
            )
        }
        if (!delegationRepository.existsByDeviceIdAndDelegateUserId(device.id, delegateUserId)) {
            delegationRepository.saveAndFlush(
                DeviceDelegationEntity(
                    deviceId = device.id,
                    delegateUserId = delegateUserId,
                    ownerId = ownerId,
                ),
            )
        }
        return listDeviceDelegations(ownerId, deviceId)
    }

    @Transactional
    fun revoke(ownerId: UUID, deviceId: UUID, delegateUserId: UUID): List<DeviceDelegationResponse> {
        val device = findOwnedDevice(ownerId, deviceId)
        if (delegationRepository.existsByDeviceIdAndDelegateUserId(device.id, delegateUserId)) {
            delegationRepository.deleteByDeviceIdAndDelegateUserId(device.id, delegateUserId)
        }
        return listDeviceDelegations(ownerId, deviceId)
    }

    @Transactional(readOnly = true)
    fun listDeviceDelegations(ownerId: UUID, deviceId: UUID): List<DeviceDelegationResponse> {
        findOwnedDevice(ownerId, deviceId)
        val delegations = delegationRepository.findByDeviceIdOrderByCreatedAtAsc(deviceId)
        if (delegations.isEmpty()) return emptyList()
        val usersById = userRepository.findAllById(delegations.map { it.delegateUserId })
            .associateBy { it.id }
        return delegations.mapNotNull { delegation ->
            val user = usersById[delegation.delegateUserId] ?: return@mapNotNull null
            DeviceDelegationResponse(
                deviceId = delegation.deviceId,
                delegateUserId = delegation.delegateUserId,
                delegateEmail = user.email,
                delegateDisplayName = user.displayName,
                createdAt = delegation.createdAt,
            )
        }
    }

    @Transactional(readOnly = true)
    fun listDelegatedToMe(userId: UUID): List<DelegatedDeviceResponse> {
        val delegations = delegationRepository.findByDelegateUserIdOrderByCreatedAtDesc(userId)
        if (delegations.isEmpty()) return emptyList()
        val devicesById = deviceRepository.findAllById(delegations.map { it.deviceId })
            .associateBy { it.id }
        val ownersById = userRepository.findAllById(delegations.map { it.ownerId })
            .associateBy { it.id }

        return delegations.mapNotNull { delegation ->
            val device = devicesById[delegation.deviceId] ?: return@mapNotNull null
            val owner = ownersById[delegation.ownerId]
            DelegatedDeviceResponse(
                deviceId = device.id,
                ownerId = device.userId,
                ownerDisplayName = owner?.displayName ?: "Unknown",
                deviceName = device.name,
                platform = device.platform,
                state = loadPlaybackState(device),
            )
        }
    }

    @Transactional(readOnly = true)
    fun getState(userId: UUID, deviceId: UUID): DevicePlaybackStateResponse {
        val device = findAccessibleDevice(userId, deviceId)
        return loadPlaybackState(device)
    }

    @Transactional
    fun sendCommand(
        userId: UUID,
        deviceId: UUID,
        request: PlaybackCommandRequest,
    ): DevicePlaybackStateResponse {
        val device = findAccessibleDevice(userId, deviceId)
        val state = playbackStateRepository.findById(deviceId).orElseGet {
            DevicePlaybackStateEntity(deviceId = deviceId)
        }

        when (request.action) {
            PlaybackAction.PLAY -> {
                if (request.trackId != null) {
                    ensureTrackExists(request.trackId)
                    state.currentTrackId = request.trackId
                }
                request.positionMs?.let { state.positionMs = it }
                state.isPlaying = true
            }
            PlaybackAction.PAUSE -> {
                request.positionMs?.let { state.positionMs = it }
                state.isPlaying = false
            }
            PlaybackAction.SEEK -> {
                val position = request.positionMs ?: throw ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PLAYBACK_COMMAND",
                    "positionMs is required for SEEK",
                )
                state.positionMs = position
            }
            PlaybackAction.SET_TRACK -> {
                val trackId = request.trackId ?: throw ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PLAYBACK_COMMAND",
                    "trackId is required for SET_TRACK",
                )
                ensureTrackExists(trackId)
                state.currentTrackId = trackId
                state.positionMs = request.positionMs ?: 0L
                state.isPlaying = true
            }
            PlaybackAction.NEXT, PlaybackAction.PREVIOUS -> {
                val tracks = trackRepository.findAll().sortedBy { it.id }
                if (tracks.isEmpty()) {
                    throw ApiException(
                        HttpStatus.NOT_FOUND,
                        "NO_TRACKS_AVAILABLE",
                        "No tracks available in catalog",
                    )
                }
                val currentIndex = tracks.indexOfFirst { it.id == state.currentTrackId }
                val nextIndex = if (currentIndex < 0) {
                    0
                } else if (request.action == PlaybackAction.NEXT) {
                    (currentIndex + 1) % tracks.size
                } else {
                    (currentIndex - 1 + tracks.size) % tracks.size
                }
                state.currentTrackId = tracks[nextIndex].id
                state.positionMs = 0L
                state.isPlaying = true
            }
        }

        state.updatedBy = userId
        state.updatedAt = Instant.now()
        val saved = playbackStateRepository.saveAndFlush(state)
        val response = toPlaybackResponse(device, saved)
        deviceUpdatePublisher.publishCommand(
            deviceId = deviceId,
            action = request.action,
            trackId = saved.currentTrackId,
            positionMs = saved.positionMs,
            issuedBy = userId,
            state = response,
        )
        return response
    }

    @Transactional
    fun updateState(
        ownerId: UUID,
        deviceId: UUID,
        request: PlaybackStateUpdateRequest,
    ): DevicePlaybackStateResponse {
        val device = findOwnedDevice(ownerId, deviceId)
        if (request.trackId != null) {
            ensureTrackExists(request.trackId)
        }
        val state = playbackStateRepository.findById(deviceId).orElseGet {
            DevicePlaybackStateEntity(deviceId = deviceId)
        }
        state.currentTrackId = request.trackId
        state.isPlaying = request.isPlaying
        state.positionMs = request.positionMs
        state.updatedBy = ownerId
        state.updatedAt = Instant.now()
        val saved = playbackStateRepository.saveAndFlush(state)
        val response = toPlaybackResponse(device, saved)
        deviceUpdatePublisher.publishState(deviceId, response)
        return response
    }

    private fun findOwnedDevice(ownerId: UUID, deviceId: UUID): DeviceEntity =
        deviceRepository.findById(deviceId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "DEVICE_NOT_FOUND", "Device not found")
        }.also { device ->
            if (device.userId != ownerId) {
                throw ApiException(
                    HttpStatus.FORBIDDEN,
                    "NOT_DEVICE_OWNER",
                    "Only the device owner can manage its delegations",
                )
            }
        }

    private fun findAccessibleDevice(userId: UUID, deviceId: UUID): DeviceEntity {
        val device = deviceRepository.findById(deviceId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "DEVICE_NOT_FOUND", "Device not found")
        }
        if (device.userId != userId &&
            !delegationRepository.existsByDeviceIdAndDelegateUserId(deviceId, userId)
        ) {
            throw ApiException(
                HttpStatus.FORBIDDEN,
                "DELEGATION_ACCESS_DENIED",
                "You do not have control access to this device",
            )
        }
        return device
    }

    private fun ensureTrackExists(trackId: UUID) {
        if (!trackRepository.existsById(trackId)) {
            throw ApiException(HttpStatus.NOT_FOUND, "TRACK_NOT_FOUND", "Track not found")
        }
    }

    private fun loadPlaybackState(device: DeviceEntity): DevicePlaybackStateResponse {
        val state = playbackStateRepository.findById(device.id).orElse(null)
            ?: DevicePlaybackStateEntity(deviceId = device.id)
        return toPlaybackResponse(device, state)
    }

    private fun toPlaybackResponse(
        device: DeviceEntity,
        state: DevicePlaybackStateEntity,
    ): DevicePlaybackStateResponse {
        val track = state.currentTrackId?.let { trackRepository.findById(it).orElse(null) }
        return DevicePlaybackStateResponse(
            deviceId = device.id,
            ownerId = device.userId,
            deviceName = device.name,
            platform = device.platform,
            currentTrack = track?.toResponse(),
            isPlaying = state.isPlaying,
            positionMs = state.positionMs,
            updatedBy = state.updatedBy,
            updatedAt = state.updatedAt,
        )
    }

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
}
