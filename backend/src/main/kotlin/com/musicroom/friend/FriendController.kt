package com.musicroom.friend

import com.musicroom.auth.AuthPrincipal
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/friends")
@Tag(name = "Friends", description = "Friend requests and accepted friendships")
class FriendController(
    private val friendService: FriendService,
) {
    @GetMapping
    @Operation(summary = "List accepted friends")
    fun listFriends(
        @AuthenticationPrincipal principal: AuthPrincipal,
    ): List<FriendshipResponse> =
        friendService.listFriends(principal.userId)

    @GetMapping("/requests")
    @Operation(summary = "List incoming pending friend requests")
    fun listRequests(
        @AuthenticationPrincipal principal: AuthPrincipal,
    ): List<FriendshipResponse> =
        friendService.listIncomingRequests(principal.userId)

    @PostMapping("/requests/{userId}")
    @Operation(summary = "Send a friend request")
    fun sendRequest(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable userId: UUID,
    ): FriendshipResponse =
        friendService.sendRequest(principal.userId, userId)

    @PostMapping("/requests/{friendshipId}/accept")
    @Operation(summary = "Accept an incoming friend request")
    fun acceptRequest(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable friendshipId: UUID,
    ): FriendshipResponse =
        friendService.acceptRequest(principal.userId, friendshipId)

    @PostMapping("/requests/{friendshipId}/reject")
    @Operation(summary = "Reject an incoming friend request")
    fun rejectRequest(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable friendshipId: UUID,
    ): FriendshipResponse =
        friendService.rejectRequest(principal.userId, friendshipId)

    @DeleteMapping("/{userId}")
    @Operation(summary = "Remove an accepted friend")
    fun removeFriend(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable userId: UUID,
    ) {
        friendService.removeFriend(principal.userId, userId)
    }
}
