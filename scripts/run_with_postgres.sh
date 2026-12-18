#!/usr/bin/env bash
set -euo pipefail

# Script to start postgres (docker-compose), build the app, run it with postgres profile,
# perform a smoke test (POST + GET), and query the DB inside the postgres container.
# Usage: ./scripts/run_with_postgres.sh

ROOT_DIR=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT_DIR"

info() { echo "[INFO] $*"; }
error() { echo "[ERROR] $*" >&2; }

# Check prerequisites
if ! command -v mvn >/dev/null 2>&1; then
  error "mvn not found on PATH. Please install Maven."
  exit 1
fi
if ! command -v jq >/dev/null 2>&1; then
  error "jq not found on PATH. Please install jq (used to parse JSON responses)."
  exit 1
fi

USE_DOCKER=false
if command -v docker >/dev/null 2>&1; then
  if docker info >/dev/null 2>&1; then
    USE_DOCKER=true
    info "Docker available — will try to use docker compose to start Postgres"
  else
    info "Docker command found but daemon not running; falling back to external DB mode"
  fi
else
  info "Docker not available; falling back to external DB mode"
fi

# Default DB env values (match docker-compose)
DB_HOST=${DB_HOST:-localhost}
DB_PORT=${DB_PORT:-5432}
DB_NAME=${DB_NAME:-demo}
DB_USER=${DB_USER:-demo_user}
DB_PASSWORD=${DB_PASSWORD:-secret}

# 1) Start postgres via docker compose (if available)
if [ "$USE_DOCKER" = true ]; then
  info "Starting Postgres via docker compose..."
  docker compose up -d

  # Wait for Postgres to become ready
  info "Waiting for Postgres to accept connections (container)..."
  for i in {1..60}; do
    if docker compose exec -T postgres pg_isready -U "$DB_USER" >/dev/null 2>&1; then
      info "Postgres is ready"
      break
    fi
    printf "."
    sleep 1
  done
else
  info "Skipping docker compose start. Using external DB at ${DB_HOST}:${DB_PORT}."
  # If psql is available, try to wait for DB to be ready
  if command -v pg_isready >/dev/null 2>&1; then
    info "Waiting for external Postgres to be ready via pg_isready..."
    for i in {1..60}; do
      if pg_isready -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" >/dev/null 2>&1; then
        info "External Postgres is ready"
        break
      fi
      printf "."
      sleep 1
    done
  else
    info "pg_isready not available; will attempt connection later when app starts"
  fi
fi

# 3) Build the project with Maven
info "Building project..."
mvn -DskipTests package

# 4) Export DB env vars (match docker-compose)
export DB_HOST DB_PORT DB_NAME DB_USER DB_PASSWORD

# 5) Start the jar with postgres profile in background
info "Starting app with postgres profile..."
nohup env SPRING_PROFILES_ACTIVE=postgres DB_HOST=$DB_HOST DB_PORT=$DB_PORT DB_NAME=$DB_NAME DB_USER=$DB_USER DB_PASSWORD=$DB_PASSWORD java -jar target/demo-0.0.1-SNAPSHOT.jar > target/app.log 2>&1 &
echo $! > target/app.pid

# 6) Wait for /health to be available
info "Waiting for /health..."
for i in {1..60}; do
  if curl -sS http://localhost:8080/health >/dev/null 2>&1; then
    info "App is healthy"
    break
  fi
  sleep 1
done

# 7) Run smoke test: create a book and fetch it
info "Running smoke test (POST -> GET)"
CREATED=$(curl -sS -H "Content-Type: application/json" -d '{"title":"Smoke Test Book","author":"CI","publishedDate":"2025-01-01","isbn":"S-1"}' -X POST http://localhost:8080/api/books)
info "POST response: $CREATED"
ID=$(echo "$CREATED" | jq -r '.id')
if [ "$ID" = "null" ] || [ -z "$ID" ]; then
  error "Failed to create book via API. See target/app.log for details."
  exit 1
fi
GET=$(curl -sS http://localhost:8080/api/books/$ID)
info "GET response: $GET"

# 8) Query the DB inside the postgres container or external DB
info "Querying DB to show books table contents..."
if [ "$USE_DOCKER" = true ]; then
  docker compose exec -T postgres psql -U "$DB_USER" -d "$DB_NAME" -c "select id, title, author, isbn, published_date from books;"
else
  if command -v psql >/dev/null 2>&1; then
    PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -U "$DB_USER" -d "$DB_NAME" -c "select id, title, author, isbn, published_date from books;"
  else
    info "psql not available locally to query the DB. Please run the following command manually to inspect the table:"
    echo "PGPASSWORD=\"$DB_PASSWORD\" psql -h $DB_HOST -U $DB_USER -d $DB_NAME -c \"select id, title, author, isbn, published_date from books;\""
  fi
fi

info "Done. App logs: target/app.log. PID: $(cat target/app.pid)"
