# Playlist Editor API

All endpoints require `Authorization: Bearer <access_token>`.

## REST

- `POST /api/v1/playlists` — create `{ "title": "..." }`
- `GET /api/v1/playlists` — list owned playlists
- `GET /api/v1/playlists/{id}` — get a playlist snapshot
- `PATCH /api/v1/playlists/{id}` — rename `{ "title": "...", "version": 0 }`
- `DELETE /api/v1/playlists/{id}?version=0` — delete
- `POST /api/v1/playlists/{id}/tracks` — add
  `{ "trackId": "...", "beforeTrackId": null, "afterTrackId": null, "version": 0 }`
- `DELETE /api/v1/playlists/{id}/tracks/{trackId}?version=0` — remove
- `PUT /api/v1/playlists/{id}/tracks/{trackId}/position` — move
  `{ "beforeTrackId": null, "afterTrackId": null, "version": 0 }`

`beforeTrackId` and `afterTrackId` identify adjacent neighbors. When both are
null, the track is appended. The server calculates the authoritative fractional
`position`.

Every mutation response contains the latest playlist snapshot and its
optimistic-lock `version`.

## Conflict

A stale `version` or concurrent write returns `409 Conflict`:

```json
{
  "code": "PLAYLIST_CONFLICT",
  "message": "Playlist was modified concurrently, please retry with fresh state",
  "playlist": {
    "id": "...",
    "ownerId": "...",
    "title": "...",
    "version": 4,
    "tracks": [],
    "createdAt": "...",
    "updatedAt": "..."
  },
  "timestamp": "..."
}
```

## WebSocket

After obtaining a WS ticket, connect to `/ws?ticket=<ticket>` and send:

```json
{
  "type": "subscribe.playlist",
  "payload": { "playlistId": "..." }
}
```

Server updates use `playlist.updated`, `playlist.track.added`,
`playlist.track.removed`, `playlist.track.moved`, `playlist.deleted`, and
`playlist.conflict`. Moved updates include the authoritative `position` and
`version`.
