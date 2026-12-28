package com.musicroom.track

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface TrackRepository : JpaRepository<TrackEntity, UUID> {
    @Query(
        """
        SELECT t FROM TrackEntity t
        WHERE LOWER(t.title) LIKE LOWER(CONCAT('%', :query, '%'))
           OR LOWER(t.artist) LIKE LOWER(CONCAT('%', :query, '%'))
        ORDER BY t.title
        """,
    )
    fun search(query: String): List<TrackEntity>

    fun findAllByOrderByTitleAsc(): List<TrackEntity>
}
