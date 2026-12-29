package com.musicroom.playlist

import com.musicroom.common.error.ApiException
import com.musicroom.track.TrackEntity
import com.musicroom.track.TrackRepository
import com.musicroom.user.UserRepository
import com.musicroom.ws.PlaylistUpdatePublisher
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
import org.springframework.orm.ObjectOptimisticLockingFailureException
import java.math.BigDecimal
import java.time.Instant
import java.util.Optional
import java.util.UUID

class PlaylistServiceTest {
    private lateinit var playlistRepository: PlaylistRepository
    private lateinit var playlistTrackRepository: PlaylistTrackRepository
    private lateinit var playlistInviteRepository: PlaylistInviteRepository
    private lateinit var trackRepository: TrackRepository
    private lateinit var userRepository: UserRepository
    private lateinit var snapshotLoader: PlaylistSnapshotLoader
    private lateinit var conflictResolver: PlaylistConflictResolver
    private lateinit var updatePublisher: PlaylistUpdatePublisher
    private lateinit var playlistService: PlaylistService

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
        playlistRepository = mock(PlaylistRepository::class.java)
        playlistTrackRepository = mock(PlaylistTrackRepository::class.java)
        playlistInviteRepository = mock(PlaylistInviteRepository::class.java)
        trackRepository = mock(TrackRepository::class.java)
        userRepository = mock(UserRepository::class.java)
        snapshotLoader = PlaylistSnapshotLoader(
            playlistRepository,
            playlistTrackRepository,
            playlistInviteRepository,
            trackRepository,
        )
        conflictResolver = PlaylistConflictResolver(snapshotLoader)
        updatePublisher = mock(PlaylistUpdatePublisher::class.java)
        playlistService = PlaylistService(
            playlistRepository,
            playlistTrackRepository,
            playlistInviteRepository,
            trackRepository,
            userRepository,
            snapshotLoader,
            conflictResolver,
            updatePublisher,
        )
    }

    @Test
    fun `list filters private playlists unless user is owner or invited`() {
        val ownerId = UUID.randomUUID()
        val guestId = UUID.randomUUID()
        val publicPlaylist = playlist(ownerId, visibility = PlaylistVisibility.PUBLIC)
        val privateInvited = playlist(ownerId, visibility = PlaylistVisibility.PRIVATE)
        val privateSecret = playlist(ownerId, visibility = PlaylistVisibility.PRIVATE)

        `when`(playlistRepository.findAllByOrderByCreatedAtDesc())
            .thenReturn(listOf(publicPlaylist, privateInvited, privateSecret))
        `when`(playlistInviteRepository.existsByPlaylistIdAndUserId(privateInvited.id, guestId))
            .thenReturn(true)
        `when`(playlistInviteRepository.existsByPlaylistIdAndUserId(privateSecret.id, guestId))
            .thenReturn(false)

        stubSnapshot(publicPlaylist)
        stubSnapshot(privateInvited)

        val result = playlistService.list(guestId)

        assertEquals(listOf(publicPlaylist.id, privateInvited.id), result.map { it.id })
    }

    @Test
    fun `get private playlist denies uninvited user`() {
        val ownerId = UUID.randomUUID()
        val strangerId = UUID.randomUUID()
        val privatePlaylist = playlist(ownerId, visibility = PlaylistVisibility.PRIVATE)

        `when`(playlistRepository.findById(privatePlaylist.id)).thenReturn(Optional.of(privatePlaylist))
        `when`(playlistInviteRepository.existsByPlaylistIdAndUserId(privatePlaylist.id, strangerId))
            .thenReturn(false)

        val ex = assertThrows(ApiException::class.java) {
            playlistService.get(strangerId, privatePlaylist.id)
        }
        assertEquals(HttpStatus.FORBIDDEN, ex.status)
        assertEquals("PLAYLIST_ACCESS_DENIED", ex.code)
    }

    @Test
    fun `public playlist with INVITED license forbids uninvited edits but allows invited user`() {
        val ownerId = UUID.randomUUID()
        val invitedId = UUID.randomUUID()
        val strangerId = UUID.randomUUID()
        val playlist = playlist(
            ownerId = ownerId,
            visibility = PlaylistVisibility.PUBLIC,
            editLicense = PlaylistEditLicense.INVITED,
        )
        val track = track()

        `when`(playlistRepository.findById(playlist.id)).thenReturn(Optional.of(playlist))
        `when`(playlistInviteRepository.existsByPlaylistIdAndUserId(playlist.id, strangerId))
            .thenReturn(false)
        `when`(playlistInviteRepository.existsByPlaylistIdAndUserId(playlist.id, invitedId))
            .thenReturn(true)

        val forbidden = assertThrows(ApiException::class.java) {
            playlistService.addTrack(
                strangerId,
                playlist.id,
                PlaylistTrackAddRequest(trackId = track.id, version = 0),
            )
        }
        assertEquals(HttpStatus.FORBIDDEN, forbidden.status)
        assertEquals("PLAYLIST_EDIT_FORBIDDEN", forbidden.code)

        `when`(playlistTrackRepository.existsByPlaylistIdAndTrackId(playlist.id, track.id)).thenReturn(false)
        `when`(trackRepository.findById(track.id)).thenReturn(Optional.of(track))
        `when`(playlistTrackRepository.findByPlaylistIdOrdered(playlist.id)).thenReturn(emptyList())
        `when`(
            playlistTrackRepository.saveAndFlush(
                anyNonNull(
                    PlaylistTrackEntity::class.java,
                    PlaylistTrackEntity(playlist.id, track.id, BigDecimal.ZERO, invitedId),
                ),
            ),
        ).thenAnswer { it.arguments[0] }
        `when`(playlistRepository.saveAndFlush(anyNonNull(PlaylistEntity::class.java, playlist)))
            .thenAnswer {
                playlist.version += 1
                playlist
            }
        `when`(playlistInviteRepository.findByPlaylistId(playlist.id)).thenReturn(emptyList())
        `when`(trackRepository.findAllById(any())).thenReturn(listOf(track))

        val updated = playlistService.addTrack(
            invitedId,
            playlist.id,
            PlaylistTrackAddRequest(trackId = track.id, version = 0),
        )
        assertEquals(1L, updated.version)
    }

    @Test
    fun `stale version during concurrent move throws PlaylistConflictException with latest state`() {
        val ownerId = UUID.randomUUID()
        val collaboratorId = UUID.randomUUID()
        val playlist = playlist(
            ownerId = ownerId,
            visibility = PlaylistVisibility.PUBLIC,
            editLicense = PlaylistEditLicense.EVERYONE,
            version = 3L,
        )
        val track = track()
        val pt = PlaylistTrackEntity(playlist.id, track.id, BigDecimal.ONE, ownerId)

        `when`(playlistRepository.findById(playlist.id)).thenReturn(Optional.of(playlist))
        `when`(playlistTrackRepository.findByPlaylistIdOrdered(playlist.id)).thenReturn(listOf(pt))
        `when`(playlistInviteRepository.findByPlaylistId(playlist.id)).thenReturn(emptyList())
        `when`(trackRepository.findAllById(any())).thenReturn(listOf(track))

        val ex = assertThrows(PlaylistConflictException::class.java) {
            playlistService.moveTrack(
                collaboratorId,
                playlist.id,
                track.id,
                PlaylistTrackMoveRequest(version = 2L),
            )
        }

        assertEquals(3L, ex.latest.version)
        assertEquals(1, ex.latest.tracks.size)
        verify(updatePublisher).publish(
            eqNonNull(playlist.id),
            eqNonNull("playlist.conflict"),
            eqNonNull(ex.latest),
            eq(null),
            eq(null),
        )
    }

    @Test
    fun `optimistic locking failure during move throws PlaylistConflictException`() {
        val ownerId = UUID.randomUUID()
        val playlist = playlist(ownerId, version = 1L)
        val t1 = track()
        val t2 = track()
        val pt1 = PlaylistTrackEntity(playlist.id, t1.id, BigDecimal.ZERO, ownerId)
        val pt2 = PlaylistTrackEntity(playlist.id, t2.id, BigDecimal.ONE, ownerId)

        `when`(playlistRepository.findById(playlist.id)).thenReturn(Optional.of(playlist))
        `when`(playlistTrackRepository.findByPlaylistIdAndTrackId(playlist.id, t2.id)).thenReturn(pt2)
        `when`(playlistTrackRepository.findByPlaylistIdOrdered(playlist.id)).thenReturn(listOf(pt1, pt2))
        `when`(
            playlistTrackRepository.saveAndFlush(
                anyNonNull(PlaylistTrackEntity::class.java, pt2),
            ),
        ).thenThrow(ObjectOptimisticLockingFailureException(PlaylistEntity::class.java, playlist.id))
        `when`(playlistInviteRepository.findByPlaylistId(playlist.id)).thenReturn(emptyList())
        `when`(trackRepository.findAllById(any())).thenReturn(listOf(t1, t2))

        val ex = assertThrows(PlaylistConflictException::class.java) {
            playlistService.moveTrack(
                ownerId,
                playlist.id,
                t2.id,
                PlaylistTrackMoveRequest(beforeTrackId = t1.id, version = 1L),
            )
        }
        assertEquals(1L, ex.latest.version)
    }

    @Test
    fun `moveTrack computes midpoint fractional position between adjacent tracks`() {
        val ownerId = UUID.randomUUID()
        val playlist = playlist(ownerId, version = 1L)
        val t1 = track()
        val t2 = track()
        val t3 = track()
        val pt1 = PlaylistTrackEntity(playlist.id, t1.id, BigDecimal.ZERO, ownerId)
        val pt2 = PlaylistTrackEntity(playlist.id, t2.id, BigDecimal.ONE, ownerId)
        val pt3 = PlaylistTrackEntity(playlist.id, t3.id, BigDecimal.valueOf(2), ownerId)

        `when`(playlistRepository.findById(playlist.id)).thenReturn(Optional.of(playlist))
        `when`(playlistTrackRepository.findByPlaylistIdAndTrackId(playlist.id, t3.id)).thenReturn(pt3)
        `when`(playlistTrackRepository.findByPlaylistIdOrdered(playlist.id)).thenReturn(listOf(pt1, pt2, pt3))
        `when`(
            playlistTrackRepository.saveAndFlush(
                anyNonNull(PlaylistTrackEntity::class.java, pt3),
            ),
        ).thenAnswer { it.arguments[0] }
        `when`(playlistRepository.saveAndFlush(anyNonNull(PlaylistEntity::class.java, playlist)))
            .thenAnswer {
                playlist.version += 1
                playlist
            }
        `when`(playlistInviteRepository.findByPlaylistId(playlist.id)).thenReturn(emptyList())
        `when`(trackRepository.findAllById(any())).thenReturn(listOf(t1, t2, t3))

        val response = playlistService.moveTrack(
            ownerId,
            playlist.id,
            t3.id,
            PlaylistTrackMoveRequest(beforeTrackId = t1.id, afterTrackId = t2.id, version = 1L),
        )

        assertTrue(pt3.position > BigDecimal.ZERO && pt3.position < BigDecimal.ONE)
        assertEquals(2L, response.version)
    }

    private fun stubSnapshot(playlist: PlaylistEntity) {
        `when`(playlistRepository.findById(playlist.id)).thenReturn(Optional.of(playlist))
        `when`(playlistTrackRepository.findByPlaylistIdOrdered(playlist.id)).thenReturn(emptyList())
        `when`(playlistInviteRepository.findByPlaylistId(playlist.id)).thenReturn(emptyList())
        `when`(trackRepository.findAllById(emptyList())).thenReturn(emptyList())
    }

    private fun playlist(
        ownerId: UUID,
        visibility: PlaylistVisibility = PlaylistVisibility.PUBLIC,
        editLicense: PlaylistEditLicense = PlaylistEditLicense.EVERYONE,
        version: Long = 0L,
    ) = PlaylistEntity(
        ownerId = ownerId,
        title = "Party Mix",
        visibility = visibility,
        editLicense = editLicense,
        version = version,
    )

    private fun track() = TrackEntity(
        id = UUID.randomUUID(),
        title = "Test Track",
        artist = "Artist",
        mediaPath = "/media/tracks/${UUID.randomUUID()}.ogg",
        durationMs = 180_000,
        license = "PUBLIC_DOMAIN",
        sourceUrl = null,
        createdAt = Instant.now(),
    )
}
