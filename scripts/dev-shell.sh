#!/usr/bin/env bash
set -euo pipefail

IMAGE_NAME="${DEV_IMAGE_NAME:-musicroom-dev:latest}"
COMPOSE_NETWORK="${COMPOSE_NETWORK:-musicroom_default}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

REBUILD=false
CMD_TO_RUN=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --rebuild)
            REBUILD=true
            shift
            ;;
        --cmd)
            if [[ $# -lt 2 ]]; then
                echo "Error: --cmd requires an argument" >&2
                exit 1
            fi
            CMD_TO_RUN="$2"
            shift 2
            ;;
        -h|--help)
            echo "Usage: $0 [--rebuild] [--cmd \"command\"]"
            exit 0
            ;;
        *)
            echo "Unknown option: $1" >&2
            exit 1
            ;;
    esac
done

# Auto-detect container runtime (override with DOCKER_BIN=podman or DOCKER_BIN=docker)
if [[ -n "${DOCKER_BIN:-}" ]]; then
    RUNTIME="$DOCKER_BIN"
elif command -v docker >/dev/null 2>&1; then
    RUNTIME="docker"
elif command -v podman >/dev/null 2>&1; then
    RUNTIME="podman"
else
    echo "Error: neither docker nor podman was found in PATH." >&2
    exit 1
fi

RUNTIME_BASENAME="$(basename "$RUNTIME")"

# Build dev image if missing or when --rebuild is requested
if [[ "$REBUILD" == "true" ]] || ! "$RUNTIME" image inspect "$IMAGE_NAME" >/dev/null 2>&1; then
    echo "Building dev container image '${IMAGE_NAME}' with ${RUNTIME}..."
    "$RUNTIME" build -t "$IMAGE_NAME" -f "${REPO_ROOT}/.devcontainer/Dockerfile" "$REPO_ROOT"
fi

RUN_ARGS=(
    --rm
    -v "${REPO_ROOT}:/workspace:z"
    -v "musicroom-gradle-cache:/home/dev/.gradle"
    -v "musicroom-npm-cache:/home/dev/.npm"
    -w /workspace
    --add-host=host.docker.internal:host-gateway
)

# Keep host UID/GID mapping under rootless Podman
if [[ "$RUNTIME_BASENAME" == "podman" ]]; then
    RUN_ARGS+=(--userns=keep-id)
fi

# Join Compose network if stack is already running (allows reaching postgres, redis, mailpit, nginx)
if "$RUNTIME" network inspect "$COMPOSE_NETWORK" >/dev/null 2>&1; then
    RUN_ARGS+=(--network "$COMPOSE_NETWORK")
    echo "Attached to network '${COMPOSE_NETWORK}' (postgres, redis, mailpit, nginx are reachable by hostname)."
fi

if [[ -n "$CMD_TO_RUN" ]]; then
    exec "$RUNTIME" run "${RUN_ARGS[@]}" "$IMAGE_NAME" bash -lc "$CMD_TO_RUN"
else
    if [[ -t 0 && -t 1 ]]; then
        RUN_ARGS+=(-it)
    else
        RUN_ARGS+=(-i)
    fi
    exec "$RUNTIME" run "${RUN_ARGS[@]}" "$IMAGE_NAME" /bin/bash
fi
