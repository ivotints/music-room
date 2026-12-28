package com.musicroom.playlist

import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Component
class PlaylistConflictResolver(
    private val snapshotLoader: PlaylistSnapshotLoader,
) {
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    fun latest(playlistId: UUID): PlaylistResponse =
        snapshotLoader.load(playlistId)
}
