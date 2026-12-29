# Load Testing (Subject V.7 — Ramp-up)

`loadtest/ramp-up.js` tests REST endpoints and WebSocket subscriptions across all 3 mandatory services:
- **Music Track Vote** (`/api/v1/events/{id}/queue`, `/api/v1/events/{id}/vote/{trackId}`)
- **Music Playlist Editor** (`/api/v1/playlists/{id}`)
- **Music Control Delegation** (`/api/v1/devices/{id}/playback`, `/api/v1/devices/{id}/playback/command`)
- **WebSocket** (`/api/v1/ws-tickets`, `/ws?ticket=...`, `subscribe.event`, `subscribe.playlist`, `subscribe.device`, `ping`/`pong`)

## Running k6

1. Start the full stack (`postgres`, `redis`, `mailpit`, `backend`, `nginx`):
   ```bash
   make up
   ```
2. Run the ramp-up load test via Makefile / Docker Compose:
   ```bash
   make loadtest
   ```
   Or inside the Dev Container (`make dev-shell`):
   ```bash
   BASE_URL=http://nginx MAILPIT_URL=http://mailpit:8025 k6 run loadtest/ramp-up.js
   ```
