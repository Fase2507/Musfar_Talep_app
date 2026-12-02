#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BACKUP_ROOT="$ROOT/backups"
LOCK_DIR="$BACKUP_ROOT/.yedekle-railway.lock"
WORK_DIR=""
PAYLOAD_DIR=""
RETENTION_LIST=""
UMASK_OLD=""

usage() {
    echo "Kullanım: $0" >&2
}

if [ "$#" -ne 0 ]; then
    usage
    exit 1
fi

require_commands() {
    local eksik=0 arac
    for arac in "$@"; do
        if ! command -v "$arac" >/dev/null 2>&1; then
            echo "Hata: gerekli araç bulunamadı: $arac" >&2
            eksik=1
        fi
    done
    if [ "$eksik" -ne 0 ]; then
        exit 1
    fi
}

resolve_env() {
    local ad deger
    for ad in "$@"; do
        deger="${!ad:-}"
        if [ -n "$deger" ]; then
            printf '%s' "$deger"
            return 0
        fi
    done
    echo "Eksik env anahtarı: $*" >&2
    return 1
}

validate_absolute_path() {
    case "$1" in
        /[A-Za-z0-9_./-]*)
            case "$1" in
                *..*) echo "Red: güvenli olmayan yol." >&2; exit 1 ;;
            esac
            ;;
        *)
            echo "Red: yol mutlak ve güvenli karakterlerden oluşmalıdır." >&2
            exit 1
            ;;
    esac
}

if [ -f "$ROOT/.env" ]; then
    set -a
    . "$ROOT/.env"
    set +a
fi

BACKUP_RUNNER="${BACKUP_RUNNER:-local}"
case "$BACKUP_RUNNER" in
    local) require_commands mysql mysqldump rclone sha256sum tar railway ;;
    cron) require_commands mysql mysqldump rclone sha256sum tar ;;
    *) echo "Red: BACKUP_RUNNER yalnızca local veya cron olabilir." >&2; exit 1 ;;
esac

BACKUP_MODE="${BACKUP_MODE:-railway}"
if [ "$BACKUP_MODE" != "railway" ]; then
    echo "Red: Bu script yalnızca BACKUP_MODE=railway ile çalışır." >&2
    exit 1
fi

DB_HOST="$(resolve_env DB_HOST MYSQLHOST)"
DB_PORT="$(resolve_env DB_PORT MYSQLPORT)"
DB_NAME="$(resolve_env DB_NAME MYSQLDATABASE MYSQL_DATABASE)"
DB_USER="$(resolve_env DB_USER MYSQLUSER MYSQL_USER)"
DB_PASSWORD="$(resolve_env DB_PASSWORD MYSQLPASSWORD MYSQL_PASSWORD)"

case "$BACKUP_RUNNER" in
    local)
        if [ "$DB_HOST" != "127.0.0.1" ]; then
            echo "Red: Yerel mod yalnızca 127.0.0.1 private TCP proxy host'unu kabul eder." >&2
            exit 1
        fi
        ;;
    cron)
        case "$DB_HOST" in
            127.0.0.1|*.railway.internal) ;;
            *) echo "Red: Cron modu yalnızca 127.0.0.1 veya *.railway.internal host'unu kabul eder." >&2; exit 1 ;;
        esac
        ;;
esac
case "$DB_PORT" in
    *[!0-9]*|'') echo "Red: DB_PORT sayısal bir proxy portu olmalıdır." >&2; exit 1 ;;
esac

STORAGE_BACKEND="${STORAGE_BACKEND:-local}"
case "$STORAGE_BACKEND" in
    local|r2) ;;
    *) echo "Red: STORAGE_BACKEND yalnızca local veya r2 olabilir." >&2; exit 1 ;;
esac

if [ "$BACKUP_RUNNER" = "cron" ] && [ "$STORAGE_BACKEND" != "r2" ]; then
    echo "Red: Cron modu STORAGE_BACKEND=r2 gerektirir; railway ssh kullanılmaz." >&2
    exit 1
fi

R2_BUCKET="$(resolve_env R2_BUCKET)"
R2_ACCESS_KEY_ID="$(resolve_env R2_ACCESS_KEY_ID)"
R2_SECRET_ACCESS_KEY="$(resolve_env R2_SECRET_ACCESS_KEY)"
R2_ENDPOINT="${R2_ENDPOINT:-}"
if [ -z "$R2_ENDPOINT" ]; then
    R2_ACCOUNT_ID="$(resolve_env R2_ACCOUNT_ID)"
    R2_ENDPOINT="https://${R2_ACCOUNT_ID}.r2.cloudflarestorage.com"
fi
case "$R2_ENDPOINT" in
    https://*) ;;
    *) echo "Red: R2_ENDPOINT yalnızca https:// ile başlayabilir." >&2; exit 1 ;;
esac

R2_PREFIX="${R2_PREFIX:-uploads/}"
case "$R2_PREFIX" in
    */) ;;
    *) R2_PREFIX="$R2_PREFIX/" ;;
esac

BACKUP_PREFIX="${R2_BACKUP_PREFIX:-backups/}"
BACKUP_PREFIX="${BACKUP_PREFIX%/}"
if [ -z "$BACKUP_PREFIX" ]; then
    echo "Red: R2_BACKUP_PREFIX boş olamaz." >&2
    exit 1
fi

UPLOADS_DIR="${UPLOADS_DIR:-/app/data/uploads}"
LOG_DIR="${TALEP_LOG_DIR:-/app/data/logs}"
validate_absolute_path "$UPLOADS_DIR"
validate_absolute_path "$LOG_DIR"

mkdir -p "$BACKUP_ROOT"
if ! mkdir "$LOCK_DIR" 2>/dev/null; then
    echo "Başka bir Railway yedeği çalışıyor; çıkılıyor." >&2
    exit 1
fi

UMASK_OLD="$(umask)"
umask 077
WORK_DIR="$(mktemp -d)"
PAYLOAD_DIR="$WORK_DIR/payload"
mkdir -p "$PAYLOAD_DIR"
RCLONE_CONFIG="$WORK_DIR/rclone.conf"
KEY_LIST="$WORK_DIR/r2-keys"
SAYAC=0
LOG_VAR=0
TIMESTAMP="$(date +%Y-%m-%d_%H%M%S)"
FINAL_DIR="$BACKUP_ROOT/$TIMESTAMP"

if [ -e "$FINAL_DIR" ]; then
    echo "Hedef dizin zaten var: $TIMESTAMP" >&2
    exit 1
fi

cleanup() {
    if [ -n "$WORK_DIR" ] && [ -d "$WORK_DIR" ]; then
        rm -rf "$WORK_DIR"
    fi
    if [ -n "$RETENTION_LIST" ] && [ -f "$RETENTION_LIST" ]; then
        rm -f "$RETENTION_LIST"
    fi
    rmdir "$LOCK_DIR" 2>/dev/null || true
    if [ -n "$UMASK_OLD" ]; then
        umask "$UMASK_OLD" 2>/dev/null || true
    fi
}
trap cleanup EXIT

cat > "$RCLONE_CONFIG" <<EOF
[musfar-r2]
type = s3
provider = Other
env_auth = false
access_key_id = $R2_ACCESS_KEY_ID
secret_access_key = $R2_SECRET_ACCESS_KEY
endpoint = $R2_ENDPOINT
acl = private
EOF
chmod 600 "$RCLONE_CONFIG"

railway_ssh() {
    if [ "$BACKUP_RUNNER" != "local" ]; then
        echo "Red: railway ssh yalnızca local modda kullanılır." >&2
        return 1
    fi
    if [ -n "${RAILWAY_BACKEND_SERVICE:-}" ]; then
        railway ssh -s "$RAILWAY_BACKEND_SERVICE" -- sh -c "$1"
    else
        railway ssh -- sh -c "$1"
    fi
}

if ! MYSQL_PWD="$DB_PASSWORD" mysqldump \
    --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" \
    --single-transaction --routines --triggers --default-character-set=utf8mb4 \
    --result-file="$PAYLOAD_DIR/musfar.sql" "$DB_NAME"; then
    echo "Hata: mysqldump yedeği alınamadı." >&2
    exit 1
fi

if [ "$STORAGE_BACKEND" = "r2" ]; then
    UPLOADS_BACKUP_FILE="uploads-manifest.json"
    UPLOADS_PAYLOAD_DIR="$PAYLOAD_DIR/uploads"
    mkdir -p "$UPLOADS_PAYLOAD_DIR"
    if ! rclone --config "$RCLONE_CONFIG" lsf "musfar-r2:$R2_BUCKET/$R2_PREFIX" \
        --files-only --recursive --format p > "$KEY_LIST"; then
        echo "Hata: R2 uploads listesi alınamadı." >&2
        exit 1
    fi

    json_escape() {
        printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g'
    }

    {
        printf '{\n'
        printf '  "prefix": "%s",\n' "$(json_escape "$R2_PREFIX")"
        printf '  "backup_prefix": "%s",\n' "$(json_escape "$BACKUP_PREFIX/$TIMESTAMP")"
        printf '  "entries": ['

        while IFS= read -r goreli_ad; do
            goreli_ad="${goreli_ad%$'\r'}"
            if [ -z "$goreli_ad" ]; then
                echo "Red: boş R2 key." >&2
                exit 1
            fi
            case "$goreli_ad" in
                *..*|/*|*\\*) echo "Red: güvenli olmayan R2 key." >&2; exit 1 ;;
            esac
            key="${R2_PREFIX}${goreli_ad}"
            canli="$WORK_DIR/canli-$SAYAC"
            if ! rclone --config "$RCLONE_CONFIG" copyto "musfar-r2:$R2_BUCKET/$key" "$canli" >/dev/null 2>&1; then
                echo "Hata: R2 uploads objesi okunamadı." >&2
                exit 1
            fi
            boyut="$(wc -c < "$canli" | tr -d ' ')"
            sha="$(sha256sum "$canli" | awk '{print $1}')"
            hedef="$UPLOADS_PAYLOAD_DIR/$goreli_ad"
            mkdir -p "$(dirname "$hedef")"
            cp "$canli" "$hedef"
            hedef_boyut="$(wc -c < "$hedef" | tr -d ' ')"
            hedef_sha="$(sha256sum "$hedef" | awk '{print $1}')"
            if [ "$hedef_boyut" != "$boyut" ] || [ "$hedef_sha" != "$sha" ]; then
                echo "Red: upload kopyası canlı obje ile uyuşmuyor: $key" >&2
                exit 1
            fi
            backup_key="$BACKUP_PREFIX/$TIMESTAMP/uploads/$goreli_ad"
            if [ "$SAYAC" -gt 0 ]; then
                printf ','
            fi
            printf '\n    {"key": "%s", "backup_key": "%s", "size": %s, "sha256": "%s"}' \
                "$(json_escape "$key")" "$(json_escape "$backup_key")" "$boyut" "$sha"
            SAYAC=$((SAYAC + 1))
        done < "$KEY_LIST"

        if [ "$SAYAC" -gt 0 ]; then
            printf '\n  '
        fi
        printf ']\n}\n'
    } > "$PAYLOAD_DIR/$UPLOADS_BACKUP_FILE"
else
    UPLOADS_BACKUP_FILE="uploads.tar.gz"
    if railway_ssh "test -d '$UPLOADS_DIR' && echo var" >/dev/null 2>&1; then
        if ! railway_ssh "tar -czf - -C '$UPLOADS_DIR' ." > "$PAYLOAD_DIR/uploads.tar.gz"; then
            echo "Hata: railway ssh ile uploads yedeği alınamadı." >&2
            exit 1
        fi
    else
        tar -czf "$PAYLOAD_DIR/uploads.tar.gz" --files-from /dev/null
    fi
fi

LOG_DURUM="skipped"
if [ "$BACKUP_RUNNER" = "local" ]; then
    LOG_KONTROL="$(railway_ssh "find '$LOG_DIR' -maxdepth 1 -type f \( -name 'talep.log' -o -name 'talep-*.log.gz' \) -print -quit 2>/dev/null || true")"
    if [ -n "$LOG_KONTROL" ]; then
        if ! railway_ssh "cd '$LOG_DIR' && find . -maxdepth 1 -type f \( -name 'talep.log' -o -name 'talep-*.log.gz' \) -printf '%f\0' | tar --null -T - -czf -" > "$PAYLOAD_DIR/logs.tar.gz"; then
            echo "Hata: railway ssh ile log yedeği alınamadı." >&2
            exit 1
        fi
        LOG_VAR=1
        LOG_DURUM="logs.tar.gz"
    fi
fi

SHA_DOSYALARI=(musfar.sql "$UPLOADS_BACKUP_FILE")
if [ "$STORAGE_BACKEND" = "r2" ]; then
    while IFS= read -r -d '' upload_dosya; do
        SHA_DOSYALARI+=("${upload_dosya#./}")
    done < <(cd "$PAYLOAD_DIR" && find uploads -type f -print0)
fi
if [ "$LOG_VAR" -eq 1 ]; then
    SHA_DOSYALARI+=(logs.tar.gz)
fi

(
    cd "$PAYLOAD_DIR"
    sha256sum "${SHA_DOSYALARI[@]}" > SHA256SUMS
    if ! sha256sum -c SHA256SUMS; then
        echo "Red: yedek sha256 doğrulaması başarısız." >&2
        exit 1
    fi
    {
        echo "timestamp=$TIMESTAMP"
        echo "backup_mode=railway"
        echo "backup_runner=$BACKUP_RUNNER"
        echo "musfar.sql=$(wc -c < musfar.sql | tr -d ' ') bytes"
        echo "$UPLOADS_BACKUP_FILE=$(wc -c < "$UPLOADS_BACKUP_FILE" | tr -d ' ') bytes"
        if [ "$STORAGE_BACKEND" = "r2" ]; then
            echo "uploads_copy_count=$SAYAC files"
        fi
        if [ "$LOG_VAR" -eq 1 ]; then
            echo "logs.tar.gz=$(wc -c < logs.tar.gz | tr -d ' ') bytes"
        fi
        echo "logs=$LOG_DURUM"
        echo "r2_backup_prefix=$BACKUP_PREFIX/$TIMESTAMP"
    } > .OK
)

if ! rclone --config "$RCLONE_CONFIG" copy "$PAYLOAD_DIR" "musfar-r2:$R2_BUCKET/$BACKUP_PREFIX/$TIMESTAMP" >/dev/null; then
    echo "Hata: R2 backup prefix'ine yükleme başarısız." >&2
    exit 1
fi

mv "$PAYLOAD_DIR" "$FINAL_DIR"

if [ "$BACKUP_RUNNER" = "local" ]; then
    RETENTION_LIST="$(mktemp)"
    for entry in "$BACKUP_ROOT"/*; do
        [ -d "$entry" ] || continue
        name="${entry##*/}"
        case "$name" in .*) continue ;; esac
        [ -f "$entry/.OK" ] || continue
        [ -f "$entry/SHA256SUMS" ] || continue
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
fi

echo "Railway yedeği tamamlandı: $FINAL_DIR"
echo "R2 backup prefix: $BACKUP_PREFIX/$TIMESTAMP"
