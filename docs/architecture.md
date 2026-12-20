# Architecture Decisions (Subject IV.1, V.4, V.5, V.6)

## Backend: Kotlin + Spring Boot 3.5.x
- **One language** across Backend and Android (Kotlin) reduces context switching for a 4-person team.
- **Spring Boot ecosystem** covers REST MVC, Spring Security (stateless JWT), Spring Data JPA (`@Version`, `@Lock(PESSIMISTIC_WRITE)`), Flyway SQL migrations, WebSocket, and `springdoc-openapi`.
- **Virtual Threads** (`spring.threads.virtual.enabled=true`) provide scalable I/O concurrency on Java 21 without WebFlux complexity.
- **Single backend container** (no separate Celery/Daphne processes) using `@Async` and `@Scheduled` for background tasks.
- **Dependencies auto-download** via Gradle inside Docker (`backend/Dockerfile`); no third-party `.jar` libraries are committed to git (IV.1).

## API & Format: REST + JSON (plus plain JSON WebSocket)
- REST maps cleanly to resources (`users`, `friends`, `devices`, `tracks`, `events`, `playlists`, `licenses`).
- JSON is human-readable, universally supported on Android (`kotlinx.serialization`) and Web (TypeScript/fetch), and documented via OpenAPI 3 (`springdoc-openapi`).
- Real-time updates (votes, playlist edits, remote control delegation) use plain JSON over WebSocket backed by Redis Pub/Sub.

## Key Mandatory Safeguards
- **Configurable backend URL (V.5)**: Backend returns **relative media paths** (`/media/tracks/...`); Android resolves API, WS, and media URLs against a user-configurable base URL.
- **Audit logging (V.6)**: Clients send `X-Platform`, `X-Device`, and `X-App-Version` on every request; `ClientMetadataFilter` captures them (persisted into `audit_logs` in Stage 1).
- **Concurrency (V.2.1, V.2.3)**:
  - Track Vote: `UNIQUE` constraint + `PESSIMISTIC_WRITE` row lock inside a DB transaction.
  - Playlist Editor: fractional indexing (`position`) + optimistic lock `@Version` returning `409 Conflict` with updated state.
- **Geo/Time Licenses (V.2.1)**: Checked dynamically on each request using Haversine distance and UTC timestamps (no cron lag).
- **Secrets (V.8)**: Local `.env` is ignored by git; only `.env.example` is committed.
