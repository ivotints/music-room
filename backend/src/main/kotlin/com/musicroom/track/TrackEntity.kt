package com.musicroom.track

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "tracks")
class TrackEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(name = "title", nullable = false, length = 255)
    var title: String,

    @Column(name = "artist", nullable = false, length = 255)
    var artist: String,

    @Column(name = "media_path", nullable = false, unique = true, length = 500)
    var mediaPath: String,

    @Column(name = "duration_ms")
    var durationMs: Long? = null,

    @Column(name = "license", nullable = false, length = 32)
    var license: String,

    @Column(name = "source_url", length = 500)
    var sourceUrl: String? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is TrackEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}
