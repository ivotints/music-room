package com.musicroom.playlist

class PlaylistConflictException(
    val latest: PlaylistResponse,
) : RuntimeException("Playlist was modified concurrently")
