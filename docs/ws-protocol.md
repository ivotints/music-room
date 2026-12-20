# WebSocket Protocol (Draft Contract)

Plain JSON over WebSocket (no STOMP) at `/ws`, so both **OkHttp WebSocket** (Android) and native browser **WebSocket** (Web) stay simple and easy to debug.

## 1. Authentication (No JWT in URL!)
To avoid leaking access tokens into Nginx/server access logs:
1. Client calls `POST /api/v1/ws-ticket` with `Authorization: Bearer <access_token>`.
2. Backend stores a single-use random ticket in Redis (`ws:ticket:<ticket>` → `userId`, `deviceId`) with TTL **30s**.
3. Client connects to `ws://<host>/ws?ticket=<ticket>`.
4. Backend consumes (deletes) the ticket atomically on handshake and closes the socket if invalid/expired.

## 2. Message Envelope
Every frame (client → server and server → client) uses:
```json
{
  "type": "event.updated",
  "eventId": "optional-uuid",
  "playlistId": "optional-uuid",
  "deviceId": "optional-uuid",
  "version": 12,
  "timestamp": "2026-12-20T20:00:00Z",
  "payload": {}
}
```

## 3. Planned Events

### Subscriptions (client → server)
- `subscribe.event` (`{ "eventId": "..." }`)
- `subscribe.playlist` (`{ "playlistId": "..." }`)
- `subscribe.device` (`{ "deviceId": "..." }`)
- `ping` → server responds `pong`

### Music Track Vote (server → client)
- `event.queue.updated` — updated ordered track queue & vote counts
- `event.track.changed` — currently playing track changed
- `event.license.updated` — visibility or vote license updated

### Music Playlist Editor (server → client)
- `playlist.track.added`
- `playlist.track.removed`
- `playlist.track.moved` — includes authoritative `position` (LexoRank / fractional index) and `version`
- `playlist.conflict` — sent/returned on `409 Conflict` with latest snapshot

### Music Control Delegation (bidirectional via server)
- Client → server: `device.command` (`{ "targetDeviceId": "...", "action": "PLAY|PAUSE|SEEK|NEXT|PREV|SET_TRACK", "positionMs": 0, "trackId": null }`)
- Backend checks delegation license for `(userId, targetDeviceId)` before forwarding.
- Server → target & delegated viewers: `device.state.updated` (`{ "deviceId": "...", "trackId": "...", "isPlaying": true, "positionMs": 42000, "updatedAt": "..." }`)

## 4. Client Reconnection
- Exponential backoff (`1s → 2s → 4s → max 30s`).
- After reconnect, re-fetch current state via REST to avoid missed updates.
