# Music Room

Collaborative music platform (Track Vote, Playlist Editor, Control Delegation) built with **Kotlin + Spring Boot**, **Android (Kotlin + Jetpack Compose)**, and optional **Web (React + TypeScript)** bonus.

## Quick Start (All 4 Developers)

### Option A: VS Code Dev Container (recommended)
1. Install Docker (or Podman) and the **Dev Containers** extension in VS Code.
2. Open this folder in VS Code.
3. Press `Ctrl+Shift+P` → **Dev Containers: Reopen in Container**.

Everyone gets the exact same stack inside the container: **JDK 21, Gradle 8.14, Node.js 22 LTS, k6, `psql`, `redis-cli`, `jq`, `curl`, `make`**.

### Option B: Terminal (`make dev-shell`)
```bash
make dev-shell   # builds dev container image if missing, then opens a shell inside /workspace
```

### Start the Full Stack
```bash
make env         # creates .env from .env.example
make up          # starts Postgres, Redis, Mailpit, Backend, Nginx, Adminer
```

Entry points (via Nginx gateway):
- Health check: `http://localhost:8080/api/v1/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- WebSocket: `ws://localhost:8080/ws`
- Audio files (CC0/CC-BY): `http://localhost:8080/media/tracks/<file>`
- Mailpit UI (dev emails): `http://localhost:8025`
- Adminer (DB UI): `http://localhost:8081`

## Podman Users (e.g. Fedora)
`Makefile` and `scripts/dev-shell.sh` auto-detect `docker` or `podman`. You can override explicitly:
```bash
make up COMPOSE="podman-compose"
DOCKER_BIN=podman make dev-shell
```

## Monorepo Layout
- `backend/` — Kotlin + Spring Boot 3.5.x REST & WebSocket server
- `android/` — Android app (Kotlin + Compose + Media3; develop locally in Android Studio)
- `web/` — Bonus responsive Web app (React + TypeScript + Vite)
- `nginx/` — Reverse proxy (API, WS, Swagger, media streaming with HTTP Range)
- `media/tracks/` — Local CC0/CC-BY audio tracks (ignored by git except `.gitkeep`)
- `loadtest/` — k6 scripts for REST + WebSocket load testing (subject V.7)
- `docs/` — Architecture decisions and WebSocket protocol contract
- `.devcontainer/` — Unified VS Code Dev Container
