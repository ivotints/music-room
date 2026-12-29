.PHONY: help env up up-infra down restart logs ps build test dev-build dev-shell loadtest clean check-secrets

SHELL := /bin/bash

# Auto-detect Docker / Podman Compose (override with: make up COMPOSE="podman-compose")
COMPOSE ?= $(shell \
	if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1; then \
		echo "docker compose"; \
	elif command -v podman >/dev/null 2>&1 && podman compose version >/dev/null 2>&1; then \
		echo "podman compose"; \
	elif command -v podman-compose >/dev/null 2>&1; then \
		echo "podman-compose"; \
	else \
		echo "docker compose"; \
	fi)

help: ## Show available targets
	@grep -E '^[a-zA-Z0-9_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-16s\033[0m %s\n", $$1, $$2}'

env: ## Create .env from .env.example if missing
	@if [ ! -f .env ]; then cp .env.example .env && echo "Created .env from .env.example"; else echo ".env already exists"; fi

up: env ## Build and start full stack (Postgres, Redis, Mailpit, Backend, Nginx, Adminer)
	$(COMPOSE) --profile dev up -d --build

up-infra: env ## Start only infrastructure services (Postgres, Redis, Mailpit, Adminer)
	$(COMPOSE) --profile dev up -d postgres redis mailpit adminer

down: ## Stop all containers
	$(COMPOSE) --profile dev --profile loadtest down

restart: down up ## Restart full stack

logs: ## Tail logs for all services
	$(COMPOSE) logs -f

ps: ## Show container status
	$(COMPOSE) --profile dev ps

build: ## Build backend Docker image
	$(COMPOSE) build backend

test: ## Run backend unit tests inside the dev container
	./scripts/dev-shell.sh --cmd "cd backend && gradle --no-daemon test"

dev-build: ## Build (or rebuild) the unified dev container image
	./scripts/dev-shell.sh --rebuild

dev-shell: ## Build dev container if missing and enter interactive shell
	./scripts/dev-shell.sh

loadtest: ## Run k6 REST + WebSocket ramp-up load test against running stack
	$(COMPOSE) --profile loadtest run --rm k6 run /scripts/ramp-up.js

clean: ## Stop containers and remove named volumes (deletes DB/Redis data!)
	$(COMPOSE) --profile dev --profile loadtest down -v

check-secrets: ## Verify .env is ignored and not tracked by git
	@if git ls-files --error-unmatch .env >/dev/null 2>&1; then \
		echo "ERROR: .env is tracked by git!"; exit 1; \
	else \
		echo "OK: .env is not tracked by git"; \
	fi
