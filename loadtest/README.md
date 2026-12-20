# Load Testing (Subject V.7 — Ramp-up)

Place `k6` scripts here covering REST and WebSocket across all 3 services:
- Music Track Vote
- Music Playlist Editor
- Music Control Delegation

## Running k6
Inside the Dev Container (`make dev-shell`):
```bash
k6 run loadtest/<script>.js
```

Or via Docker Compose profile:
```bash
docker compose --profile loadtest run --rm k6 run /scripts/<script>.js
```

Record server hardware specs (CPU, RAM, OS/cloud/local) alongside concurrent users, RPS, error rate, and p95/p99 latency for the defense report.
