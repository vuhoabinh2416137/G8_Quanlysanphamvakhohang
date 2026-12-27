#!/bin/sh
# Daily PostgreSQL 16 backup script for G8 Internal WMS (scheduled 02:00 AM via cron)
# Compatible with both POSIX /bin/sh (Alpine BusyBox ash in db-backup container) and bash.
# Example cron entry: 0 2 * * * /bin/sh /usr/local/bin/backup-db.sh >> /var/log/wms-backup.log 2>&1

set -eu

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
BACKUP_DIR="${BACKUP_DIR:-${SCRIPT_DIR}/../backups}"
CONTAINER_NAME="${CONTAINER_NAME:-g8-wms-postgres}"
DB_NAME="${DB_NAME:-warehouse_db}"
DB_USER="${DB_USER:-wms_admin}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"

mkdir -p "${BACKUP_DIR}"
DUMP_FILE="${BACKUP_DIR}/${DB_NAME}_${TIMESTAMP}.dump"
SQL_FILE="${BACKUP_DIR}/${DB_NAME}_${TIMESTAMP}.sql"
SQL_GZ_FILE="${SQL_FILE}.gz"
TMP_DUMP="${DUMP_FILE}.tmp"
TMP_SQL="${SQL_FILE}.tmp"

cleanup() {
    rm -f "${TMP_DUMP}" "${TMP_SQL}"
}
trap cleanup EXIT INT TERM

if command -v docker >/dev/null 2>&1 && docker ps --format '{{.Names}}' 2>/dev/null | grep -q "^${CONTAINER_NAME}$"; then
    echo "[$(date)] Running pg_dump inside container ${CONTAINER_NAME}..."
    docker exec "${CONTAINER_NAME}" pg_dump -U "${DB_USER}" -d "${DB_NAME}" -Fc > "${TMP_DUMP}"
    mv "${TMP_DUMP}" "${DUMP_FILE}"
    docker exec "${CONTAINER_NAME}" pg_dump -U "${DB_USER}" -d "${DB_NAME}" > "${TMP_SQL}"
    gzip -f "${TMP_SQL}"
    mv "${TMP_SQL}.gz" "${SQL_GZ_FILE}"
else
    echo "[$(date)] Running pg_dump against ${DB_HOST:-localhost}:${DB_PORT:-5432}..."
    pg_dump -h "${DB_HOST:-localhost}" -p "${DB_PORT:-5432}" -U "${DB_USER}" -d "${DB_NAME}" -Fc -f "${TMP_DUMP}"
    mv "${TMP_DUMP}" "${DUMP_FILE}"
    pg_dump -h "${DB_HOST:-localhost}" -p "${DB_PORT:-5432}" -U "${DB_USER}" -d "${DB_NAME}" -f "${TMP_SQL}"
    gzip -f "${TMP_SQL}"
    mv "${TMP_SQL}.gz" "${SQL_GZ_FILE}"
fi

echo "[$(date)] Backup created: ${DUMP_FILE} and ${SQL_GZ_FILE}"
find "${BACKUP_DIR}" -type f \( -name "*.dump" -o -name "*.sql.gz" \) -mtime +"${RETENTION_DAYS}" -delete
echo "[$(date)] Pruned backups older than ${RETENTION_DAYS} days."
