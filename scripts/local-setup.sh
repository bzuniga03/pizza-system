#!/usr/bin/env bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$PROJECT_ROOT"

echo "[local-setup] Starting dependencies (DB, LittleHorse)"
docker compose -f docker-compose-local.yml up -d db lh-standalone

echo "[local-setup] Waiting for DB to be ready"
until docker compose -f docker-compose-local.yml exec -T db pg_isready -U postgres -d pizzasystem > /dev/null 2>&1; do
  sleep 1
done

echo "[local-setup] Applying migrations (Flyway container)"
docker compose -f docker-compose-local.yml run --rm flyway

echo "[local-setup] Done. DB is up and migrations applied. Run the app with: ./gradlew bootRun"
