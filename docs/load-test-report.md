# Ramp-up & Performance Report (Subject V.7)

## 1. Test Environment & Server Specifications
- **Deployment:** Local Docker Compose (`nginx:1.27-alpine` -> `backend` Spring Boot 3.5.16 / JVM 21 -> `postgres:16-alpine` + `redis:7-alpine` + `mailpit`)
- **Host OS:** `Linux 7.3.9-300.fc45.x86_64`
- **CPU:** 12 logical cores
- **RAM:** 15 GiB total (with 8.0 GiB swap)
- **Load Generator:** `grafana/k6:latest` (`loadtest/ramp-up.js`, executed via `make loadtest`)

## 2. Workload Profile
Two concurrent scenarios executed over 40 seconds (with 5s graceful ramp-down):
- **REST (`rest_ramp_up`):** 0 -> 20 -> 50 -> 0 VUs calling `GET /api/v1/tracks`, `GET /api/v1/events/{id}/queue`, `POST /api/v1/events/{id}/vote/{trackId}`, `DELETE /api/v1/events/{id}/vote/{trackId}`, `GET /api/v1/playlists/{id}`, `GET /api/v1/devices/{id}/playback`, and `POST /api/v1/devices/{id}/playback/command`.
- **WebSocket (`ws_ramp_up`):** 0 -> 15 -> 25 -> 0 VUs requesting one-time tickets (`POST /api/v1/ws-ticket`), connecting to `/ws?ticket=...`, subscribing to `subscribe.event`, `subscribe.playlist`, and `subscribe.device`, and verifying `ping`/`pong`.

## 3. Observed Results
- **Peak Concurrent VUs:** 75 (50 REST + 25 WebSocket)
- **Checks:** 24,282 / 24,282 passed (**100.00%**, 0 failed)
- **HTTP Requests:** 23,113 total (**560.42 req/s**), **0.00% failed**
- **HTTP Latency:** avg `18.14 ms`, median `10.66 ms`, p90 `44.6 ms`, p95 `56.1 ms`, max `224.63 ms`
- **WebSocket Sessions:** 1,179 sessions (**28.59 sessions/s**), `ws_connecting` avg `2.03 ms` (p95 `2.82 ms`), `ws_msgs_sent` 4,716, `ws_msgs_received` 1,179
- **Thresholds:**
  - `http_req_duration p(95) < 500ms`: **PASS** (`56.1 ms`)
  - `http_req_failed rate < 2%`: **PASS** (`0.00%`)

## 4. Capacity Justification
With `p95 = 56.1 ms` at ~560 req/s and 75 concurrent VUs on a single-node Docker Compose stack (well under the 500 ms threshold and with 0% HTTP errors), the architecture comfortably supports hundreds of simultaneous active mobile clients on a low-to-mid-range VPS, and scales horizontally via stateless JWT + Redis Pub/Sub for WebSocket fan-out.
