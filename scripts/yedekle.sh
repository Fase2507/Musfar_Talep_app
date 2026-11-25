#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BACKUP_ROOT="$ROOT/backups"
LOCK_FILE="$BACKUP_ROOT/.yedekle.lock"
mkdir -p "$BACKUP_ROOT"

exec 9>"$LOCK_FILE"
if ! flock -n 9; then
    echo "Başka bir yedek çalışıyor; çıkılıyor." >&2
    exit 1
fi

if [ ! -f "$ROOT/.env" ]; then
    echo "Eksik dosya: .env" >&2
    exit 1
fi

set -a
. "$ROOT/.env"
set +a

for key in MYSQL_DATABASE MYSQL_USER MYSQL_PASSWORD MYSQL_ROOT_PASSWORD DB_HOST DB_PORT DB_NAME DB_USER DB_PASSWORD; do
    eval "value=\${$key:-}"
    if [ -z "$value" ]; then
        echo "Eksik env anahtarı: $key" >&2
        exit 1
    fi
done

TIMESTAMP="$(date +%Y-%m-%d_%H%M%S)"
TMP_DIR="$BACKUP_ROOT/.tmp-$TIMESTAMP"
FINAL_DIR="$BACKUP_ROOT/$TIMESTAMP"
RETENTION_LIST=""

if [ -e "$FINAL_DIR" ]; then
    echo "Hedef dizin zaten var: $TIMESTAMP" >&2
    exit 1
fi

cleanup() {
    if [ -d "$TMP_DIR" ] && [ ! -d "$FINAL_DIR" ]; then
        rm -rf "$TMP_DIR"
    fi
    if [ -n "$RETENTION_LIST" ] && [ -f "$RETENTION_LIST" ]; then
        rm -f "$RETENTION_LIST"
    fi
}
trap cleanup EXIT

host_path() {
    if command -v wslpath >/dev/null 2>&1; then
        wslpath -w "$1"
    else
        printf '%s' "$1"
    fi
}

mkdir -p "$TMP_DIR"

DUMP_CONTAINER_PATH="/tmp/musfar-$TIMESTAMP.sql"
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -u root --single-transaction --routines --triggers --default-character-set=utf8mb4 --result-file="$1" "$2"' sh "$DUMP_CONTAINER_PATH" "$MYSQL_DATABASE"
docker compose cp "mysql:$DUMP_CONTAINER_PATH" "$(host_path "$TMP_DIR/musfar.sql")"
docker compose exec -T mysql rm -f "$DUMP_CONTAINER_PATH"

UPLOADS_CONTAINER_PATH="/tmp/uploads-$TIMESTAMP.tar.gz"
docker compose exec -T backend sh -c 'tar -czf "$1" -C /app uploads' sh "$UPLOADS_CONTAINER_PATH"
docker compose cp "backend:$UPLOADS_CONTAINER_PATH" "$(host_path "$TMP_DIR/uploads.tar.gz")"
docker compose exec -T backend rm -f "$UPLOADS_CONTAINER_PATH"

LOG_COUNT="$(find "$ROOT/logs" -maxdepth 1 -type f \( -name 'talep.log' -o -name 'talep-*.log.gz' \) -print | wc -l | tr -d ' ')"
if [ "$LOG_COUNT" -eq 0 ]; then
    echo "Arşivlenecek log bulunamadı: talep.log veya talep-*.log.gz" >&2
    exit 1
fi

(cd "$ROOT/logs" && find . -maxdepth 1 -type f \( -name 'talep.log' -o -name 'talep-*.log.gz' \) -print0 | tar --null -T - -czf "$TMP_DIR/logs.tar.gz")

cd "$TMP_DIR"
sha256sum musfar.sql uploads.tar.gz logs.tar.gz > SHA256SUMS
{
    echo "timestamp=$TIMESTAMP"
    echo "musfar.sql=$(wc -c < musfar.sql | tr -d ' ') bytes"
    echo "uploads.tar.gz=$(wc -c < uploads.tar.gz | tr -d ' ') bytes"
    echo "logs.tar.gz=$(wc -c < logs.tar.gz | tr -d ' ') bytes"
} > .OK
cd "$ROOT"

mv "$TMP_DIR" "$FINAL_DIR"
trap - EXIT

RETENTION_LIST="$(mktemp)"
for entry in "$BACKUP_ROOT"/*; do
    [ -d "$entry" ] || continue
    name="${entry##*/}"
    case "$name" in .*) continue ;; esac
    [ -f "$entry/.OK" ] || continue
    printf '%s\n' "$name"
done | sort > "$RETENTION_LIST"

TOTAL="$(wc -l < "$RETENTION_LIST" | tr -d ' ')"
if [ "$TOTAL" -gt 7 ]; then
    REMOVE_COUNT=$((TOTAL - 7))
    head -n "$REMOVE_COUNT" "$RETENTION_LIST" | while IFS= read -r name; do
        rm -rf "$BACKUP_ROOT/$name"
    done
fi
rm -f "$RETENTION_LIST"
RETENTION_LIST=""

echo "Yedek tamamlandı: $FINAL_DIR"
