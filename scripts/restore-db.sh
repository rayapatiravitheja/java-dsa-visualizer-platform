#!/usr/bin/env bash
set -euo pipefail

# AlgoViz Java — PostgreSQL Disaster Recovery Restore Script
# Usage: ./scripts/restore-db.sh <path/to/algoviz_pg_YYYYMMDD_HHMMSSZ.sql.gz> [--yes]

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <backup.sql.gz> [--yes]" >&2
  exit 1
fi

BACKUP_FILE="$1"
AUTO_CONFIRM="${2:-}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
ENV_FILE="${ENV_FILE:-${REPO_ROOT}/.env.prod}"
COMPOSE_FILE="${REPO_ROOT}/docker-compose.prod.yml"

if [[ ! -f "${BACKUP_FILE}" ]]; then
  echo "ERROR: Backup file not found: ${BACKUP_FILE}" >&2
  exit 1
fi

if [[ -f "${BACKUP_FILE}.sha256" ]] && command -v sha256sum >/dev/null 2>&1; then
  echo "Verifying backup SHA-256 checksum..."
  (cd "$(dirname "${BACKUP_FILE}")" && sha256sum -c "$(basename "${BACKUP_FILE}.sha256")")
fi

if [[ -f "${ENV_FILE}" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "${ENV_FILE}"
  set +a
fi

POSTGRES_DB="${POSTGRES_DB:-algoviz}"
POSTGRES_USER="${POSTGRES_USER:-algoviz_user}"

if [[ "${AUTO_CONFIRM}" != "--yes" ]]; then
  read -r -p "WARNING: This will overwrite database '${POSTGRES_DB}'. Continue? [yes/N] " REPLY
  if [[ "${REPLY}" != "yes" ]]; then
    echo "Restore aborted."
    exit 1
  fi
fi

echo "Stopping application writers (backend, sandbox-worker)..."
docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" stop backend sandbox-worker

echo "Restoring ${BACKUP_FILE} into PostgreSQL '${POSTGRES_DB}'..."
gzip -dc "${BACKUP_FILE}" | docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" exec -T postgres \
  psql -v ON_ERROR_STOP=1 -U "${POSTGRES_USER}" -d "${POSTGRES_DB}"

echo "Restarting backend and sandbox-worker..."
docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" up -d backend sandbox-worker

echo "Restore complete. Verify readiness with ./scripts/smoke-test.sh."
