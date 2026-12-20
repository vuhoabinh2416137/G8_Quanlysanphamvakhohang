#!/usr/bin/env bash
# Daily PostgreSQL 16 backup script for G8 Internal WMS (scheduled 02:00 AM via cron)
# Example cron entry: 0 2 * * * /path/to/infra/scripts/backup-db.sh >> /var/log/wms-backup.log 2>&1

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKUP_DIR="${BACKUP_DIR:-${SCRIPT_DIR}/../backups}"
CONTAINER_NAME="${CONTAINER_NAME:-g8-wms-postgres}"
DB_NAME="${DB_NAME:-warehouse_db}"
DB_USER="${DB_USER:-wms_admin}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"

mkdir -p "${BACKUP_DIR}"
DUMP_FILE="${BACKUP_DIR}/${DB_NAME}_${TIMESTAMP}.dump"
SQL_GZ_FILE="${BACKUP_DIR}/${DB_NAME}_${TIMESTAMP}.sql.gz"

if command -v docker >/dev/null 2>&1 && docker ps --format '{{.Names}}' | grep -q "^${CONTAINER_NAME}$"; then
    echo "[$(date)] Running pg_dump inside container ${CONTAINER_NAME}..."
    docker exec "${CONTAINER_NAME}" pg_dump -U "${DB_USER}" -d "${DB_NAME}" -Fc > "${DUMP_FILE}"
    docker exec "${CONTAINER_NAME}" pg_dump -U "${DB_USER}" -d "${DB_NAME}" | gzip > "${SQL_GZ_FILE}"
else
    echo "[$(date)] Running local pg_dump..."
    pg_dump -h "${DB_HOST:-localhost}" -p "${DB_PORT:-5432}" -U "${DB_USER}" -d "${DB_NAME}" -Fc -f "${DUMP_FILE}"
    pg_dump -h "${DB_HOST:-localhost}" -p "${DB_PORT:-5432}" -U "${DB_USER}" -d "${DB_NAME}" | gzip > "${SQL_GZ_FILE}"
fi

echo "[$(date)] Backup created: ${DUMP_FILE} and ${SQL_GZ_FILE}"
find "${BACKUP_DIR}" -type f \( -name "*.dump" -o -name "*.sql.gz" \) -mtime +"${RETENTION_DAYS}" -delete
echo "[$(date)] Pruned backups older than ${RETENTION_DAYS} days."
