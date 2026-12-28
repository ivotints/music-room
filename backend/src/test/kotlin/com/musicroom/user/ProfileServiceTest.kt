package com.musicroom.user

import com.musicroom.friend.FriendshipEntity
import com.musicroom.friend.FriendshipRepository
import com.musicroom.friend.FriendshipStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.Optional
import java.util.UUID

class ProfileServiceTest {
    private lateinit var userRepository: UserRepository
    private lateinit var friendshipRepository: FriendshipRepository
    private lateinit var profileService: ProfileService

    @BeforeEach
    fun setUp() {
        userRepository = mock(UserRepository::class.java)
        friendshipRepository = mock(FriendshipRepository::class.java)
        profileService = ProfileService(userRepository, friendshipRepository)
    }

    @Test
    fun `public profile hides friends-only and private info`() {
        val viewerId = UUID.randomUUID()
        val target = profileUser()
        `when`(userRepository.findById(target.id)).thenReturn(Optional.of(target))
        `when`(friendshipRepository.findByUserPair(viewerId, target.id)).thenReturn(null)

        val response = profileService.getPublicProfile(viewerId, target.id)

        assertEquals(target.publicBio, response.publicBio)
        assertNull(response.friendsInfo)
        assertNull(response.privateInfo)
        assertNull(response.email)
    }

    @Test
    fun `friend profile includes friends-only info but hides private info`() {
        val viewerId = UUID.randomUUID()
        val target = profileUser()
        `when`(userRepository.findById(target.id)).thenReturn(Optional.of(target))
        `when`(friendshipRepository.findByUserPair(viewerId, target.id)).thenReturn(
            FriendshipEntity(
                requesterId = viewerId,
                addresseeId = target.id,
                status = FriendshipStatus.ACCEPTED,
            ),
        )

        val response = profileService.getPublicProfile(viewerId, target.id)

        assertEquals(target.friendsInfo, response.friendsInfo)
        assertNull(response.privateInfo)
    }

    private fun profileUser(): UserEntity =
        UserEntity(
            email = "profile@example.com",
            emailVerified = true,
            displayName = "Profile",
            publicBio = "Public",
            friendsInfo = "Friends",
            privateInfo = "Private",
        )
}
