package com.musicroom.user

import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "users")
class UserEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(name = "email", nullable = false, unique = true, length = 255)
    var email: String,

    @Column(name = "password_hash", length = 255)
    var passwordHash: String? = null,

    @Column(name = "email_verified", nullable = false)
    var emailVerified: Boolean = false,

    @Column(name = "display_name", nullable = false, length = 100)
    var displayName: String,

    @Column(name = "public_bio", columnDefinition = "TEXT")
    var publicBio: String? = null,

    @Column(name = "avatar_url", length = 500)
    var avatarUrl: String? = null,

    @Column(name = "friends_info", columnDefinition = "TEXT")
    var friendsInfo: String? = null,

    @Column(name = "private_info", columnDefinition = "TEXT")
    var privateInfo: String? = null,

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
        name = "user_music_preferences",
        joinColumns = [JoinColumn(name = "user_id")],
    )
    @Column(name = "preference", nullable = false, length = 64)
    var musicPreferences: MutableSet<String> = mutableSetOf(),

    @Version
    @Column(name = "version", nullable = false)
    var version: Long = 0,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is UserEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}
