#!/usr/bin/env bash
set -euo pipefail

# AlgoViz Java — Production VPS Deployment Script
# Usage: ./scripts/deploy-vps.sh [--env-file .env.prod] [--skip-smoke]

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
ENV_FILE="${REPO_ROOT}/.env.prod"
COMPOSE_FILE="${REPO_ROOT}/docker-compose.prod.yml"
SKIP_SMOKE=false

while [[ $# -gt 0 ]]; do
  case "$1" in
    --env-file)
      ENV_FILE="$2"
      shift 2
      ;;
    --skip-smoke)
      SKIP_SMOKE=true
      shift
      ;;
    *)
      echo "Unknown argument: $1" >&2
      exit 1
      ;;
  esac
done

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "ERROR: Production env file not found at ${ENV_FILE}" >&2
  echo "Copy .env.prod.example to .env.prod, fill in strong secrets, and re-run." >&2
  exit 1
fi

if grep -qE "REPLACE_WITH_|change_me_" "${ENV_FILE}"; then
  echo "ERROR: Unreplaced placeholder secrets detected in ${ENV_FILE}" >&2
  exit 1
fi

set -a
# shellcheck disable=SC1090
source "${ENV_FILE}"
set +a

echo "[1/5] Validating production Docker Compose manifest..."
docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" config -q

echo "[2/5] Building hardened sandbox runtime image (${SANDBOX_RUNTIME_IMAGE:-algoviz-java-runtime:21})..."
docker build \
  -f "${REPO_ROOT}/sandbox-worker/docker/runtime.Dockerfile" \
  -t "${SANDBOX_RUNTIME_IMAGE:-algoviz-java-runtime:21}" \
  "${REPO_ROOT}/sandbox-worker/docker"

if docker ps --format '{{.Names}}' | grep -q '^algoviz-postgres$'; then
  echo "[3/5] Running pre-deployment PostgreSQL & Redis backup..."
  ENV_FILE="${ENV_FILE}" "${SCRIPT_DIR}/backup-db.sh"
else
  echo "[3/5] Skipping pre-deployment backup (algoviz-postgres not yet running)."
fi

echo "[4/5] Building and starting production stack..."
docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" up -d --build --remove-orphans

echo "[5/5] Waiting for backend health readiness..."
for attempt in $(seq 1 30); do
  if docker exec algoviz-backend wget -q -O- http://localhost:8080/actuator/health 2>/dev/null | grep -q '"UP"'; then
    echo "Backend healthy after attempt ${attempt}."
    break
  fi
  if [[ "${attempt}" -eq 30 ]]; then
    echo "ERROR: Backend failed to become healthy within timeout." >&2
    docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" logs --tail=60 backend >&2
    exit 1
  fi
  sleep 3
done

if [[ "${SKIP_SMOKE}" == "false" ]]; then
  TARGET_URL="https://${DOMAIN_NAME}"
  if [[ "${DOMAIN_NAME}" == :* || "${DOMAIN_NAME}" == http://* || "${DOMAIN_NAME}" == localhost* ]]; then
    TARGET_URL="http://localhost"
  fi
  echo "Running automated smoke tests against ${TARGET_URL}..."
  "${SCRIPT_DIR}/smoke-test.sh" "${TARGET_URL}"
fi

echo "Deployment complete."
