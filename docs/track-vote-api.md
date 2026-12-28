# Track Vote API

## Track Catalog

```text
GET /api/v1/tracks
GET /api/v1/tracks?q=<search>
GET /api/v1/tracks/{id}
```

Track response:

```json
{
  "id": "uuid",
  "title": "Fur Elise",
  "artist": "Ludwig van Beethoven",
  "mediaPath": "/media/tracks/Fur_Elise.ogg",
  "durationMs": null,
  "license": "PUBLIC_DOMAIN",
  "sourceUrl": null,
  "createdAt": "2026-12-28T20:00:00Z"
}
```

## Events

```text
GET  /api/v1/events
POST /api/v1/events
GET  /api/v1/events/{id}
POST /api/v1/events/{id}/invite/{userId}
GET  /api/v1/events/{id}/queue
POST /api/v1/events/{id}/vote/{trackId}
DELETE /api/v1/events/{id}/vote/{trackId}
```

Create event request:

```json
{
  "title": "Friday Vote",
  "visibility": "PUBLIC",
  "voteLicense": "EVERYONE",
  "latitude": null,
  "longitude": null,
  "radiusMeters": null,
  "startsAt": null,
  "endsAt": null,
  "trackIds": ["track-uuid"]
}
```

Enums:

- `visibility`: `PUBLIC`, `PRIVATE`
- `voteLicense`: `EVERYONE`, `INVITED`, `GEO`

For `GEO`, provide `latitude`, `longitude`, and `radiusMeters`.
For `INVITED`, invite users with:

```text
POST /api/v1/events/{id}/invite/{userId}
```

Voting request:

```json
{
  "latitude": 50.0,
  "longitude": 14.0
}
```

The request body can be empty for `EVERYONE` and `INVITED`.

Queue response:

```json
{
  "eventId": "uuid",
  "items": [
    {
      "track": {},
      "position": 0,
      "voteCount": 3,
      "votedByMe": true
    }
  ]
}
```

## WebSocket

Create a single-use ticket:

```text
POST /api/v1/ws-ticket
Authorization: Bearer <access-token>
```

Request:

```json
{
  "deviceId": "android-device-id"
}
```

Response:

```json
{
  "ticket": "uuid",
  "expiresInSeconds": 30
}
```

Connect:

```text
ws://<host>/ws?ticket=<ticket>
```

Subscribe:

```json
{
  "type": "subscribe.event",
  "payload": {
    "eventId": "uuid"
  }
}
```

The server sends `event.queue.updated` messages through Redis Pub/Sub.
