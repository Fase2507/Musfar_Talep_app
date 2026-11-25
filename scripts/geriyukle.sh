#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BACKUP_ROOT="$ROOT/backups"
BACKEND_STOPPED=0

usage() {
    echo "Kullanım: $0 <backup-dir> [--apply]" >&2
}

if [ "$#" -lt 1 ] || [ "$#" -gt 2 ]; then
    usage
    exit 1
fi

APPLY=0
if [ "$#" -eq 2 ]; then
    if [ "$2" != "--apply" ]; then
        usage
        exit 1
    fi
    APPLY=1
fi

BACKUP_DIR="$1"
case "$BACKUP_DIR" in
    /*) ;;
    *) BACKUP_DIR="$ROOT/$BACKUP_DIR" ;;
esac

if [ ! -d "$BACKUP_DIR" ]; then
    echo "Red: yedek dizini bulunamadı: $BACKUP_DIR" >&2
    exit 1
fi

if [ ! -f "$BACKUP_DIR/.OK" ]; then
    echo "Red: .OK dosyası yok, yedek doğrulanmamış: $BACKUP_DIR" >&2
    exit 1
fi

for file in musfar.sql uploads.tar.gz logs.tar.gz SHA256SUMS; do
    if [ ! -f "$BACKUP_DIR/$file" ]; then
        echo "Red: eksik dosya: $file" >&2
        exit 1
    fi
done

if ! (cd "$BACKUP_DIR" && sha256sum -c SHA256SUMS); then
    echo "Red: SHA256SUMS doğrulanamadı: $BACKUP_DIR" >&2
    exit 1
fi

if [ ! -f "$ROOT/.env" ]; then
    echo "Eksik dosya: .env" >&2
    exit 1
fi

set -a
. "$ROOT/.env"
set +a

for key in MYSQL_DATABASE MYSQL_ROOT_PASSWORD; do
    eval "value=\${$key:-}"
    if [ -z "$value" ]; then
        echo "Eksik env anahtarı: $key" >&2
        exit 1
    fi
done

host_path() {
    if command -v wslpath >/dev/null 2>&1; then
        wslpath -w "$1"
    else
        printf '%s' "$1"
    fi
}

restore_backend() {
    if [ "$BACKEND_STOPPED" -eq 1 ]; then
        docker compose start backend >/dev/null 2>&1 || true
    fi
}

TIMESTAMP="$(date +%Y%m%d_%H%M%S)"

if [ "$APPLY" -eq 0 ]; then
    TEST_DB="musfar_restore_test_$TIMESTAMP"
    case "$TEST_DB" in
        *[!A-Za-z0-9_]*)
            echo "Red: geçersiz test DB adı" >&2
            exit 1
            ;;
    esac

    drop_test_db() {
        docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -e "DROP DATABASE IF EXISTS \`$1\`"' sh "$TEST_DB" >/dev/null 2>&1 || true
    }
    trap drop_test_db EXIT

    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -e "CREATE DATABASE IF NOT EXISTS \`$1\` CHARACTER SET utf8mb4 COLLATE utf8mb4_turkish_ci"' sh "$TEST_DB"

    TEST_DUMP_PATH="/tmp/restore-test-$TIMESTAMP.sql"
    docker compose cp "$(host_path "$BACKUP_DIR/musfar.sql")" "mysql:$TEST_DUMP_PATH"
    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root "$1" < "$2"' sh "$TEST_DB" "$TEST_DUMP_PATH"
    docker compose exec -T mysql rm -f "$TEST_DUMP_PATH"

    echo "Test DB: $TEST_DB"
    printf 'Tablo sayisi: '
    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -N -B -u root -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=\"$1\""' sh "$TEST_DB"
    printf 'flyway_schema_history satir sayisi: '
    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -N -B -u root -D "$1" -e "SELECT COUNT(*) FROM flyway_schema_history"' sh "$TEST_DB"
    printf 'talepler satir sayisi: '
    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -N -B -u root -D "$1" -e "SELECT COUNT(*) FROM talepler"' sh "$TEST_DB"
    printf 'kullanicilar satir sayisi: '
    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -N -B -u root -D "$1" -e "SELECT COUNT(*) FROM kullanicilar"' sh "$TEST_DB"

    RESTORE_ROOT="$BACKUP_ROOT/.restore-$TIMESTAMP"
    mkdir -p "$RESTORE_ROOT/uploads" "$RESTORE_ROOT/logs"
    tar -xzf "$BACKUP_DIR/uploads.tar.gz" -C "$RESTORE_ROOT/uploads"
    tar -xzf "$BACKUP_DIR/logs.tar.gz" -C "$RESTORE_ROOT/logs"
    UPLOAD_COUNT="$(find "$RESTORE_ROOT/uploads" -type f | wc -l | tr -d ' ')"
    LOG_COUNT="$(find "$RESTORE_ROOT/logs" -type f | wc -l | tr -d ' ')"
    echo "Dosya acma raporu: $RESTORE_ROOT"
    echo "uploads dosya sayisi: $UPLOAD_COUNT"
    echo "logs dosya sayisi: $LOG_COUNT"
    echo "Canli musfar veritabanina dokunulmadi."
    drop_test_db
    trap - EXIT
    exit 0
fi

ONAY="${RESTORE_ONAY:-}"
if [ "$ONAY" != "1" ]; then
    if [ -t 0 ]; then
        printf 'Canliya geri yukleme icin RESTORE yazin: '
        read -r ONAY
        if [ "$ONAY" != "RESTORE" ]; then
            echo "Red: onay alinmadi" >&2
            exit 1
        fi
    else
        echo "Red: onay gerekli (RESTORE_ONAY=1 veya etkilesimli RESTORE)" >&2
        exit 1
    fi
fi

trap restore_backend EXIT

PRE_DIR="$BACKUP_ROOT/.pre-restore-$TIMESTAMP"
mkdir -p "$PRE_DIR"

PRE_DUMP_PATH="/tmp/pre-restore-$TIMESTAMP.sql"
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -u root --single-transaction --routines --triggers --default-character-set=utf8mb4 --result-file="$1" "$2"' sh "$PRE_DUMP_PATH" "$MYSQL_DATABASE"
docker compose cp "mysql:$PRE_DUMP_PATH" "$(host_path "$PRE_DIR/musfar.sql")"
docker compose exec -T mysql rm -f "$PRE_DUMP_PATH"

PRE_UPLOADS_PATH="/tmp/pre-restore-uploads-$TIMESTAMP.tar.gz"
docker compose exec -T backend sh -c 'tar -czf "$1" -C /app uploads' sh "$PRE_UPLOADS_PATH"
docker compose cp "backend:$PRE_UPLOADS_PATH" "$(host_path "$PRE_DIR/uploads.tar.gz")"
docker compose exec -T backend rm -f "$PRE_UPLOADS_PATH"
echo "On yedek: $PRE_DIR"

docker compose stop backend
BACKEND_STOPPED=1

LIVE_DUMP_PATH="/tmp/live-restore-$TIMESTAMP.sql"
docker compose cp "$(host_path "$BACKUP_DIR/musfar.sql")" "mysql:$LIVE_DUMP_PATH"
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root -e "DROP DATABASE IF EXISTS \`$1\`; CREATE DATABASE \`$1\` CHARACTER SET utf8mb4 COLLATE utf8mb4_turkish_ci"' sh "$MYSQL_DATABASE"
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -u root "$1" < "$2"' sh "$MYSQL_DATABASE" "$LIVE_DUMP_PATH"
docker compose exec -T mysql rm -f "$LIVE_DUMP_PATH"

LIVE_UPLOADS_PATH="/tmp/live-restore-uploads-$TIMESTAMP.tar.gz"
docker compose cp "$(host_path "$BACKUP_DIR/uploads.tar.gz")" "backend:$LIVE_UPLOADS_PATH"
docker compose exec -T backend sh -c 'tar -xzf "$1" -C /app' sh "$LIVE_UPLOADS_PATH"
docker compose exec -T backend rm -f "$LIVE_UPLOADS_PATH"

docker compose start backend
BACKEND_STOPPED=0
trap - EXIT

docker compose exec -T backend curl -fsS http://localhost:8080/actuator/health/readiness
echo "Geri yukleme tamamlandi: $BACKUP_DIR"
