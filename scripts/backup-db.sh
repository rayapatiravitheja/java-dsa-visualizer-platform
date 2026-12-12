#!/usr/bin/env bash
set -euo pipefail

# AlgoViz Java — PostgreSQL & Redis Automated Backup Script
# Usage: ./scripts/backup-db.sh

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
ENV_FILE="${ENV_FILE:-${REPO_ROOT}/.env.prod}"
COMPOSE_FILE="${REPO_ROOT}/docker-compose.prod.yml"

if [[ -f "${ENV_FILE}" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "${ENV_FILE}"
  set +a
fi

POSTGRES_DB="${POSTGRES_DB:-algoviz}"
POSTGRES_USER="${POSTGRES_USER:-algoviz_user}"
BACKUP_DIR="${BACKUP_DIR:-${REPO_ROOT}/backups}"
RETENTION_DAYS="${BACKUP_RETENTION_DAYS:-14}"
TIMESTAMP="$(date -u +%Y%m%d_%H%M%SZ)"
PG_BACKUP_FILE="${BACKUP_DIR}/algoviz_pg_${TIMESTAMP}.sql.gz"
REDIS_BACKUP_FILE="${BACKUP_DIR}/algoviz_redis_${TIMESTAMP}.rdb"

mkdir -p "${BACKUP_DIR}"
chmod 700 "${BACKUP_DIR}"

echo "Creating compressed PostgreSQL backup at ${PG_BACKUP_FILE}..."
docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" exec -T postgres \
  pg_dump -U "${POSTGRES_USER}" -d "${POSTGRES_DB}" --clean --if-exists --no-owner \
  | gzip -9 > "${PG_BACKUP_FILE}"

if command -v sha256sum >/dev/null 2>&1; then
  sha256sum "${PG_BACKUP_FILE}" > "${PG_BACKUP_FILE}.sha256"
fi

if docker ps --format '{{.Names}}' | grep -q '^algoviz-redis$'; then
  echo "Triggering Redis background snapshot..."
  docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" exec -T redis \
    sh -c 'REDISCLI_AUTH="$REDIS_PASSWORD" redis-cli BGSAVE' >/dev/null || true
  sleep 2
  docker cp algoviz-redis:/data/dump.rdb "${REDIS_BACKUP_FILE}" 2>/dev/null || true
fi

echo "Pruning backups older than ${RETENTION_DAYS} days in ${BACKUP_DIR}..."
find "${BACKUP_DIR}" -type f \( -name 'algoviz_pg_*.sql.gz*' -o -name 'algoviz_redis_*.rdb' \) \
  -mtime +"${RETENTION_DAYS}" -delete

echo "Backup complete: ${PG_BACKUP_FILE}"
ls -lh "${PG_BACKUP_FILE}"
