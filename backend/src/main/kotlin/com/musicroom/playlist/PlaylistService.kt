package com.musicroom.playlist

import com.musicroom.common.error.ApiException
import com.musicroom.track.TrackRepository
import com.musicroom.user.UserRepository
import com.musicroom.ws.PlaylistUpdatePublisher
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
class PlaylistService(
    private val playlistRepository: PlaylistRepository,
    private val playlistTrackRepository: PlaylistTrackRepository,
    private val playlistInviteRepository: PlaylistInviteRepository,
    private val trackRepository: TrackRepository,
    private val userRepository: UserRepository,
    private val snapshotLoader: PlaylistSnapshotLoader,
    private val conflictResolver: PlaylistConflictResolver,
    private val updatePublisher: PlaylistUpdatePublisher,
) {
    @Transactional
    fun create(ownerId: UUID, request: PlaylistCreateRequest): PlaylistResponse {
        val playlist = playlistRepository.saveAndFlush(
            PlaylistEntity(
                ownerId = ownerId,
                title = request.title.trim(),
                visibility = request.visibility,
                editLicense = request.editLicense,
            ),
        )
        return snapshotLoader.load(playlist.id)
    }

    @Transactional(readOnly = true)
    fun list(userId: UUID): List<PlaylistResponse> =
        playlistRepository.findAllByOrderByCreatedAtDesc()
            .filter { canView(userId, it) }
            .map { snapshotLoader.load(it.id) }

    @Transactional(readOnly = true)
    fun get(userId: UUID, playlistId: UUID): PlaylistResponse {
        val playlist = findPlaylist(playlistId)
        ensureCanView(userId, playlist)
        return snapshotLoader.load(playlist.id)
    }

    @Transactional
    fun update(
        ownerId: UUID,
        playlistId: UUID,
        request: PlaylistUpdateRequest,
    ): PlaylistResponse {
        val playlist = findOwned(ownerId, playlistId)
        ensureVersion(playlist, request.version)
        playlist.title = request.title.trim()
        request.visibility?.let { playlist.visibility = it }
        request.editLicense?.let { playlist.editLicense = it }
        playlist.updatedAt = Instant.now()
        saveOrConflict(playlist)
        val response = snapshotLoader.load(playlistId)
        updatePublisher.publish(
            playlistId,
            "playlist.updated",
            response,
        )
        return response
    }

    @Transactional
    fun invite(ownerId: UUID, playlistId: UUID, invitedUserId: UUID): PlaylistResponse {
        val playlist = findOwned(ownerId, playlistId)
        if (!userRepository.existsById(invitedUserId)) {
            throw ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found")
        }
        if (!playlistInviteRepository.existsByPlaylistIdAndUserId(playlistId, invitedUserId)) {
            playlistInviteRepository.saveAndFlush(
                PlaylistInviteEntity(playlistId = playlistId, userId = invitedUserId),
            )
            playlist.updatedAt = Instant.now()
            saveOrConflict(playlist)
        }
        val response = snapshotLoader.load(playlistId)
        updatePublisher.publish(playlistId, "playlist.updated", response)
        return response
    }

    @Transactional
    fun uninvite(ownerId: UUID, playlistId: UUID, invitedUserId: UUID): PlaylistResponse {
        val playlist = findOwned(ownerId, playlistId)
        if (playlistInviteRepository.existsByPlaylistIdAndUserId(playlistId, invitedUserId)) {
            playlistInviteRepository.deleteByPlaylistIdAndUserId(playlistId, invitedUserId)
            playlist.updatedAt = Instant.now()
            saveOrConflict(playlist)
        }
        val response = snapshotLoader.load(playlistId)
        updatePublisher.publish(playlistId, "playlist.updated", response)
        return response
    }

    @Transactional
    fun delete(ownerId: UUID, playlistId: UUID, version: Long) {
        val playlist = findOwned(ownerId, playlistId)
        ensureVersion(playlist, version)
        try {
            playlistRepository.delete(playlist)
            playlistRepository.flush()
        } catch (ex: ObjectOptimisticLockingFailureException) {
            conflict(playlistId)
        }
        updatePublisher.publishDeleted(playlistId, version)
    }

    @Transactional
    fun addTrack(
        userId: UUID,
        playlistId: UUID,
        request: PlaylistTrackAddRequest,
    ): PlaylistResponse {
        val playlist = findEditable(userId, playlistId)
        ensureVersion(playlist, request.version)
        if (playlistTrackRepository.existsByPlaylistIdAndTrackId(playlistId, request.trackId)) {
            conflict(playlistId)
        }
        val track = trackRepository.findById(request.trackId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "TRACK_NOT_FOUND", "Track not found")
        }
        val tracks = playlistTrackRepository.findByPlaylistIdOrdered(playlistId)
        val position = computePosition(
            tracks = tracks,
            movingTrackId = null,
            beforeTrackId = request.beforeTrackId,
            afterTrackId = request.afterTrackId,
        )
        val resolvedPosition = if (position == null) {
            reindex(tracks)
            computePosition(
                tracks = tracks,
                movingTrackId = null,
                beforeTrackId = request.beforeTrackId,
                afterTrackId = request.afterTrackId,
            ) ?: throw ApiException(
                HttpStatus.BAD_REQUEST,
                "POSITION_SPACE_EXHAUSTED",
                "Could not calculate a playlist position",
            )
        } else {
            position
        }

        try {
            playlistTrackRepository.saveAndFlush(
                PlaylistTrackEntity(
                    playlistId = playlistId,
                    trackId = track.id,
                    position = resolvedPosition,
                    addedBy = userId,
                ),
            )
            playlist.updatedAt = Instant.now()
            playlistRepository.saveAndFlush(playlist)
        } catch (ex: ObjectOptimisticLockingFailureException) {
            conflict(playlistId)
        } catch (ex: DataIntegrityViolationException) {
            conflict(playlistId)
        }

        val response = snapshotLoader.load(playlistId)
        updatePublisher.publish(
            playlistId,
            "playlist.track.added",
            response,
            track.id,
            resolvedPosition,
        )
        return response
    }

    @Transactional
    fun removeTrack(
        userId: UUID,
        playlistId: UUID,
        trackId: UUID,
        version: Long,
    ): PlaylistResponse {
        val playlist = findEditable(userId, playlistId)
        ensureVersion(playlist, version)
        val playlistTrack = playlistTrackRepository.findByPlaylistIdAndTrackId(
            playlistId,
            trackId,
        ) ?: throw ApiException(
            HttpStatus.NOT_FOUND,
            "PLAYLIST_TRACK_NOT_FOUND",
            "Track is not in this playlist",
        )
        try {
            playlistTrackRepository.delete(playlistTrack)
            playlistTrackRepository.flush()
            playlist.updatedAt = Instant.now()
            playlistRepository.saveAndFlush(playlist)
        } catch (ex: ObjectOptimisticLockingFailureException) {
            conflict(playlistId)
        } catch (ex: DataIntegrityViolationException) {
            conflict(playlistId)
        }

        val response = snapshotLoader.load(playlistId)
        updatePublisher.publish(
            playlistId,
            "playlist.track.removed",
            response,
            trackId,
        )
        return response
    }

    @Transactional
    fun moveTrack(
        userId: UUID,
        playlistId: UUID,
        trackId: UUID,
        request: PlaylistTrackMoveRequest,
    ): PlaylistResponse {
        val playlist = findEditable(userId, playlistId)
        ensureVersion(playlist, request.version)
        val playlistTrack = playlistTrackRepository.findByPlaylistIdAndTrackId(
            playlistId,
            trackId,
        ) ?: throw ApiException(
            HttpStatus.NOT_FOUND,
            "PLAYLIST_TRACK_NOT_FOUND",
            "Track is not in this playlist",
        )
        val tracks = playlistTrackRepository.findByPlaylistIdOrdered(playlistId)
        val position = computePosition(
            tracks = tracks,
            movingTrackId = trackId,
            beforeTrackId = request.beforeTrackId,
            afterTrackId = request.afterTrackId,
        )
        val resolvedPosition = if (position == null) {
            reindex(tracks)
            computePosition(
                tracks = tracks,
                movingTrackId = trackId,
                beforeTrackId = request.beforeTrackId,
                afterTrackId = request.afterTrackId,
            ) ?: throw ApiException(
                HttpStatus.BAD_REQUEST,
                "POSITION_SPACE_EXHAUSTED",
                "Could not calculate a playlist position",
            )
        } else {
            position
        }

        try {
            playlistTrack.position = resolvedPosition
            playlistTrackRepository.saveAndFlush(playlistTrack)
            playlist.updatedAt = Instant.now()
            playlistRepository.saveAndFlush(playlist)
        } catch (ex: ObjectOptimisticLockingFailureException) {
            conflict(playlistId)
        } catch (ex: DataIntegrityViolationException) {
            conflict(playlistId)
        }

        val response = snapshotLoader.load(playlistId)
        updatePublisher.publish(
            playlistId,
            "playlist.track.moved",
            response,
            trackId,
            resolvedPosition,
        )
        return response
    }

    private fun findPlaylist(playlistId: UUID): PlaylistEntity =
        playlistRepository.findById(playlistId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "PLAYLIST_NOT_FOUND", "Playlist not found")
        }

    private fun canView(userId: UUID, playlist: PlaylistEntity): Boolean =
        playlist.visibility == PlaylistVisibility.PUBLIC ||
            playlist.ownerId == userId ||
            playlistInviteRepository.existsByPlaylistIdAndUserId(playlist.id, userId)

    private fun ensureCanView(userId: UUID, playlist: PlaylistEntity) {
        if (!canView(userId, playlist)) {
            throw ApiException(
                HttpStatus.FORBIDDEN,
                "PLAYLIST_ACCESS_DENIED",
                "You do not have access to this private playlist",
            )
        }
    }

    private fun findEditable(userId: UUID, playlistId: UUID): PlaylistEntity {
        val playlist = findPlaylist(playlistId)
        ensureCanView(userId, playlist)
        if (playlist.ownerId != userId && playlist.editLicense == PlaylistEditLicense.INVITED) {
            if (!playlistInviteRepository.existsByPlaylistIdAndUserId(playlist.id, userId)) {
                throw ApiException(
                    HttpStatus.FORBIDDEN,
                    "PLAYLIST_EDIT_FORBIDDEN",
                    "Only invited users can edit this playlist",
                )
            }
        }
        return playlist
    }

    private fun findOwned(ownerId: UUID, playlistId: UUID): PlaylistEntity =
        findPlaylist(playlistId).also { playlist ->
            if (playlist.ownerId != ownerId) {
                throw ApiException(
                    HttpStatus.FORBIDDEN,
                    "NOT_PLAYLIST_OWNER",
                    "Only the playlist owner can modify it",
                )
            }
        }

    private fun ensureVersion(playlist: PlaylistEntity, version: Long) {
        if (playlist.version != version) {
            conflict(playlist.id)
        }
    }

    private fun saveOrConflict(playlist: PlaylistEntity) {
        try {
            playlistRepository.saveAndFlush(playlist)
        } catch (ex: ObjectOptimisticLockingFailureException) {
            conflict(playlist.id)
        } catch (ex: DataIntegrityViolationException) {
            conflict(playlist.id)
        }
    }

    private fun conflict(playlistId: UUID): Nothing {
        val latest = conflictResolver.latest(playlistId)
        updatePublisher.publish(
            playlistId,
            "playlist.conflict",
            latest,
        )
        throw PlaylistConflictException(latest)
    }

    private fun reindex(tracks: List<PlaylistTrackEntity>) {
        tracks.forEachIndexed { index, track ->
            track.position = BigDecimal.valueOf(index.toLong())
        }
        playlistTrackRepository.saveAllAndFlush(tracks)
    }

    private fun computePosition(
        tracks: List<PlaylistTrackEntity>,
        movingTrackId: UUID?,
        beforeTrackId: UUID?,
        afterTrackId: UUID?,
    ): BigDecimal? {
        val remaining = tracks.filter { it.trackId != movingTrackId }
        val beforeIndex = beforeTrackId?.let { id ->
            remaining.indexOfFirst { it.trackId == id }.takeIf { it >= 0 }
                ?: throw ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PLAYLIST_POSITION",
                    "beforeTrackId is not in the playlist",
                )
        }
        val afterIndex = afterTrackId?.let { id ->
            remaining.indexOfFirst { it.trackId == id }.takeIf { it >= 0 }
                ?: throw ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PLAYLIST_POSITION",
                    "afterTrackId is not in the playlist",
                )
        }

        if (beforeTrackId != null && afterTrackId != null) {
            val before = beforeIndex ?: invalidPosition("beforeTrackId")
            val after = afterIndex ?: invalidPosition("afterTrackId")
            if (beforeTrackId == afterTrackId || after != before + 1) {
                throw ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PLAYLIST_POSITION",
                    "beforeTrackId and afterTrackId must be adjacent",
                )
            }
            return midpoint(
                remaining[before].position,
                remaining[after].position,
            )
        }

        if (beforeTrackId != null) {
            val beforeIndexValue = beforeIndex ?: invalidPosition("beforeTrackId")
            val before = remaining[beforeIndexValue]
            val previous = remaining.getOrNull(beforeIndexValue - 1)
            return if (previous == null) {
                before.position.subtract(BigDecimal.ONE)
            } else {
                midpoint(previous.position, before.position)
            }
        }

        if (afterTrackId != null) {
            val afterIndexValue = afterIndex ?: invalidPosition("afterTrackId")
            val after = remaining[afterIndexValue]
            val next = remaining.getOrNull(afterIndexValue + 1)
            return if (next == null) {
                after.position.add(BigDecimal.ONE)
            } else {
                midpoint(after.position, next.position)
            }
        }

        val last = remaining.lastOrNull()
        return last?.position?.add(BigDecimal.ONE) ?: BigDecimal.ZERO
    }

    private fun invalidPosition(field: String): Nothing =
        throw ApiException(
            HttpStatus.BAD_REQUEST,
            "INVALID_PLAYLIST_POSITION",
            "$field is not in the playlist",
        )

    private fun midpoint(lower: BigDecimal, upper: BigDecimal): BigDecimal? {
        val value = lower.add(upper)
            .divide(BigDecimal.valueOf(2), 18, RoundingMode.HALF_EVEN)
        return value.takeIf { it > lower && it < upper }
    }
}
