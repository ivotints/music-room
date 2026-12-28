package com.musicroom.friend

import com.musicroom.user.UserEntity
import com.musicroom.user.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.Optional
import java.util.UUID

class FriendServiceTest {
    private lateinit var friendshipRepository: FriendshipRepository
    private lateinit var userRepository: UserRepository
    private lateinit var friendService: FriendService

    @BeforeEach
    fun setUp() {
        friendshipRepository = mock(FriendshipRepository::class.java)
        userRepository = mock(UserRepository::class.java)
        friendService = FriendService(friendshipRepository, userRepository)
    }

    @Test
    fun `send request creates pending friendship`() {
        val requesterId = UUID.randomUUID()
        val addresseeId = UUID.randomUUID()
        val requester = user(requesterId, "Requester")
        val addressee = user(addresseeId, "Addressee")
        `when`(userRepository.findById(addresseeId)).thenReturn(Optional.of(addressee))
        `when`(friendshipRepository.findByUserPair(requesterId, addresseeId)).thenReturn(null)
        `when`(friendshipRepository.save(any(FriendshipEntity::class.java))).thenAnswer { it.arguments[0] }
        `when`(userRepository.findById(requesterId)).thenReturn(Optional.of(requester))

        val response = friendService.sendRequest(requesterId, addresseeId)

        assertEquals(FriendshipStatus.PENDING, response.status)
        assertEquals(requesterId, response.requester.id)
        assertEquals(addresseeId, response.addressee.id)
    }

    private fun user(id: UUID, displayName: String): UserEntity =
        UserEntity(
            id = id,
            email = "$displayName@example.com",
            emailVerified = true,
            displayName = displayName,
        )
}
