package com.musicroom.event

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import java.util.UUID
import jakarta.persistence.LockModeType

interface EventRepository : JpaRepository<EventEntity, UUID> {
    fun findAllByOrderByCreatedAtDesc(): List<EventEntity>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EventEntity e WHERE e.id = :id")
    fun findByIdForVote(id: UUID): EventEntity?
}

interface EventTrackRepository : JpaRepository<EventTrackEntity, EventTrackId> {
    fun findByEventIdOrderByPosition(eventId: UUID): List<EventTrackEntity>
}

interface EventVoteRepository : JpaRepository<EventVoteEntity, EventVoteId> {
    fun countByEventIdAndTrackId(eventId: UUID, trackId: UUID): Long
    fun existsByEventIdAndTrackIdAndUserId(eventId: UUID, trackId: UUID, userId: UUID): Boolean
}

interface EventInviteRepository : JpaRepository<EventInviteEntity, EventInviteId> {
    fun existsByEventIdAndUserId(eventId: UUID, userId: UUID): Boolean
}
