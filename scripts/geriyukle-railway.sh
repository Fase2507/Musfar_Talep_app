#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BACKUP_ROOT="$ROOT/backups"
WORK_DIR=""
RESTORE_ROOT=""
RETENTION_LIST=""
UMASK_OLD=""
TEST_DB_CREATED=0
TEST_DB=""

usage() {
    echo "Kullanım: $0 <backup-dir> [--apply]" >&2
}

if [ "$#" -lt 1 ] || [ "$#" -gt 2 ]; then
    usage
    exit 1
fi

BACKUP_DIR="$1"
APPLY=0
if [ "$#" -eq 2 ]; then
    if [ "$2" != "--apply" ]; then
        usage
        exit 1
    fi
    APPLY=1
fi

case "$BACKUP_DIR" in
    /*) ;;
    *) BACKUP_DIR="$ROOT/$BACKUP_DIR" ;;
esac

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

require_commands mysql mysqldump sha256sum tar grep sed

if [ ! -d "$BACKUP_DIR" ]; then
    echo "Red: yedek dizini bulunamadı: $BACKUP_DIR" >&2
    exit 1
fi

if [ ! -f "$BACKUP_DIR/.OK" ]; then
    echo "Red: .OK dosyası yok, yedek doğrulanmamış: $BACKUP_DIR" >&2
    exit 1
fi

for file in musfar.sql SHA256SUMS; do
    if [ ! -f "$BACKUP_DIR/$file" ]; then
        echo "Red: eksik dosya: $file" >&2
        exit 1
    fi
done

if [ -f "$BACKUP_DIR/uploads.tar.gz" ]; then
    UPLOADS_BACKUP_FILE="uploads.tar.gz"
    UPLOADS_MODE="local"
elif [ -f "$BACKUP_DIR/uploads-manifest.json" ]; then
    UPLOADS_BACKUP_FILE="uploads-manifest.json"
    UPLOADS_MODE="r2"
else
    echo "Red: eksik dosya: uploads.tar.gz veya uploads-manifest.json" >&2
    exit 1
fi

if ! (cd "$BACKUP_DIR" && sha256sum -c SHA256SUMS); then
    echo "Red: SHA256SUMS doğrulanamadı: $BACKUP_DIR" >&2
    exit 1
fi

if [ -f "$ROOT/.env" ]; then
    set -a
    . "$ROOT/.env"
    set +a
fi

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

if [ "$DB_HOST" != "127.0.0.1" ]; then
    echo "Red: Railway modu yalnızca 127.0.0.1 private TCP proxy host'unu kabul eder." >&2
    exit 1
fi
case "$DB_PORT" in
    *[!0-9]*|'') echo "Red: DB_PORT sayısal bir proxy portu olmalıdır." >&2; exit 1 ;;
esac

mysql_test() {
    MYSQL_PWD="$DB_PASSWORD" mysql \
        --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" "$@"
}

if grep -Eiq '^[[:space:]]*(USE([[:space:]]|`)|CREATE[[:space:]]+DATABASE|DROP[[:space:]]+DATABASE)' "$BACKUP_DIR/musfar.sql"; then
    echo "Red: dump USE/CREATE DATABASE/DROP DATABASE ifadesi içeriyor; izole dry-run reddedildi." >&2
    exit 1
fi

if [ "$APPLY" -eq 1 ]; then
    ONAY="${RESTORE_ONAY:-}"
    if [ "$ONAY" != "1" ]; then
        if [ -t 0 ]; then
            printf 'Canlıya geri yükleme için RESTORE yazın: '
            read -r ONAY
            if [ "$ONAY" != "RESTORE" ]; then
                echo "Red: onay alınmadı." >&2
                exit 1
            fi
        else
            echo "Red: onay gerekli (RESTORE_ONAY=1 veya etkileşimli RESTORE)." >&2
            exit 1
        fi
    fi
    echo "BLOKE: Railway canlı --apply bu görevde uygulanmadı; yıkıcı işlem yapılmadı." >&2
    echo "Railway notu: deployment restart/rollback Railway UI/CLI ile değerlendirilir; bu script restart/rollback çalıştırmaz." >&2
    exit 1
fi

UMASK_OLD="$(umask)"
umask 077
WORK_DIR="$(mktemp -d)"
RCLONE_CONFIG=""
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
RESTORE_ROOT="$BACKUP_ROOT/.restore-railway-$TIMESTAMP"
mkdir -p "$RESTORE_ROOT/uploads" "$RESTORE_ROOT/logs"
TEST_DB="musfar_restore_test_$TIMESTAMP"

case "$TEST_DB" in
    *[!A-Za-z0-9_]*) echo "Red: geçersiz test DB adı." >&2; exit 1 ;;
esac

cleanup() {
    if [ "$TEST_DB_CREATED" -eq 1 ]; then
        if ! mysql_test -e "DROP DATABASE IF EXISTS \`$TEST_DB\`" >/dev/null 2>&1; then
            echo "BLOKE: test DB silinemedi (DROP DATABASE yetkisi gerekli): $TEST_DB" >&2
        fi
    fi
    if [ -n "$RESTORE_ROOT" ] && [ -d "$RESTORE_ROOT" ]; then
        rm -rf "$RESTORE_ROOT"
    fi
    if [ -n "$WORK_DIR" ] && [ -d "$WORK_DIR" ]; then
        rm -rf "$WORK_DIR"
    fi
    if [ -n "$UMASK_OLD" ]; then
        umask "$UMASK_OLD" 2>/dev/null || true
    fi
}
trap cleanup EXIT

NEED_R2=0
MANIFEST_PREFIX=""
MANIFEST_BACKUP_PREFIX=""
if [ "$UPLOADS_MODE" = "r2" ]; then
    MANIFEST_FILE="$BACKUP_DIR/uploads-manifest.json"
    MANIFEST_PREFIX="$(sed -n 's/.*"prefix"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$MANIFEST_FILE" | head -n 1)"
    if [ -z "$MANIFEST_PREFIX" ]; then
        echo "Red: manifest prefix alanı bulunamadı." >&2
        exit 1
    fi
    MANIFEST_BACKUP_PREFIX="$(sed -n 's/.*"backup_prefix"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$MANIFEST_FILE" | head -n 1)"
    grep '"key"[[:space:]]*:' "$MANIFEST_FILE" > "$WORK_DIR/manifest-entries" || true

    while IFS= read -r satir; do
        satir="${satir%$'\r'}"
        key="$(printf '%s' "$satir" | sed -n 's/.*"key"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')"
        if [ -z "$key" ]; then
            echo "Red: manifest key alanı okunamadı." >&2
            exit 1
        fi
        case "$key" in
            "$MANIFEST_PREFIX"*) ;;
            *) echo "Red: manifest key prefix dışında: $key" >&2; exit 1 ;;
        esac
        goreli_ad="${key#$MANIFEST_PREFIX}"
        case "$goreli_ad" in
            ''|*..*|/*|*\\*) echo "Red: güvenli olmayan manifest key: $key" >&2; exit 1 ;;
        esac
        if [ ! -f "$BACKUP_DIR/uploads/$goreli_ad" ]; then
            NEED_R2=1
        fi
    done < "$WORK_DIR/manifest-entries"

    if [ "$NEED_R2" -eq 1 ]; then
        require_commands rclone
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

        RCLONE_CONFIG="$WORK_DIR/rclone.conf"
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
    fi
fi

if ! mysql_test -e "CREATE DATABASE IF NOT EXISTS \`$TEST_DB\` CHARACTER SET utf8mb4 COLLATE utf8mb4_turkish_ci" >/dev/null 2>&1; then
    echo "BLOKE: CREATE DATABASE yetkisi yok veya test DB oluşturulamadı; gizli fallback yok." >&2
    exit 1
fi
TEST_DB_CREATED=1

if ! mysql_test "$TEST_DB" < "$BACKUP_DIR/musfar.sql"; then
    echo "BLOKE: dump izole test DB'ye yüklenemedi." >&2
    exit 1
fi

if ! mysql_test -N -B -e 'SELECT 1' >/dev/null; then
    echo "BLOKE: test DB bağlantısı doğrulanamadı." >&2
    exit 1
fi

count_or_zero() {
    local sonuc
    sonuc="$(mysql_test -N -B "$TEST_DB" -e "$1" 2>/dev/null || true)"
    case "$sonuc" in
        ''|*[!0-9]*) printf '0' ;;
        *) printf '%s' "$sonuc" ;;
    esac
}

TABLO_SAYISI="$(count_or_zero "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$TEST_DB'")"
FLYWAY_SAYISI="$(count_or_zero 'SELECT COUNT(*) FROM flyway_schema_history')"
TALEP_SAYISI="$(count_or_zero 'SELECT COUNT(*) FROM talepler')"
KULLANICI_SAYISI="$(count_or_zero 'SELECT COUNT(*) FROM kullanicilar')"

if [ "$UPLOADS_MODE" = "local" ]; then
    tar -xzf "$BACKUP_DIR/uploads.tar.gz" -C "$RESTORE_ROOT/uploads"
    UPLOAD_SAYISI="$(find "$RESTORE_ROOT/uploads" -type f | wc -l | tr -d ' ')"
else
    UPLOAD_SAYISI=0
    while IFS= read -r satir; do
        satir="${satir%$'\r'}"
        key="$(printf '%s' "$satir" | sed -n 's/.*"key"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')"
        boyut="$(printf '%s' "$satir" | sed -n 's/.*"size"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p')"
        sha="$(printf '%s' "$satir" | sed -n 's/.*"sha256"[[:space:]]*:[[:space:]]*"\([a-f0-9]\{64\}\)".*/\1/p')"
        if [ -z "$key" ] || [ -z "$boyut" ] || [ -z "$sha" ]; then
            echo "Red: manifest satırı okunamadı." >&2
            exit 1
        fi
        case "$key" in
            "$MANIFEST_PREFIX"*) ;;
            *) echo "Red: manifest key prefix dışında: $key" >&2; exit 1 ;;
        esac
        goreli_ad="${key#$MANIFEST_PREFIX}"
        case "$goreli_ad" in
            ''|*..*|/*|*\\*) echo "Red: güvenli olmayan manifest key: $key" >&2; exit 1 ;;
        esac
        backup_key="$(printf '%s' "$satir" | sed -n 's/.*"backup_key"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')"
        if [ -n "$backup_key" ] && [ -n "$MANIFEST_BACKUP_PREFIX" ]; then
            beklenen_backup_key="$MANIFEST_BACKUP_PREFIX/uploads/$goreli_ad"
            if [ "$backup_key" != "$beklenen_backup_key" ]; then
                echo "Red: manifest backup_key beklenen prefix ile uyuşmuyor: $key" >&2
                exit 1
            fi
        fi
        yerel_kopya="$BACKUP_DIR/uploads/$goreli_ad"
        if [ -f "$yerel_kopya" ]; then
            dosya="$yerel_kopya"
        else
            dosya="$WORK_DIR/indirilen-$UPLOAD_SAYISI"
            if [ -z "$RCLONE_CONFIG" ]; then
                echo "Red: R2 indirme yapılandırması hazır değil: $key" >&2
                exit 1
            fi
            if ! rclone --config "$RCLONE_CONFIG" copyto "musfar-r2:$R2_BUCKET/$key" "$dosya" >/dev/null 2>&1; then
                echo "Red: R2 objesi indirilemedi: $key" >&2
                exit 1
            fi
        fi
        indirilen_boyut="$(wc -c < "$dosya" | tr -d ' ')"
        indirilen_sha="$(sha256sum "$dosya" | awk '{print $1}')"
        if [ "$indirilen_boyut" != "$boyut" ] || [ "$indirilen_sha" != "$sha" ]; then
            echo "Red: boyut veya sha256 uyuşmuyor: $key" >&2
            exit 1
        fi
        UPLOAD_SAYISI=$((UPLOAD_SAYISI + 1))
    done < "$WORK_DIR/manifest-entries"
fi

LOG_SAYISI=0
if [ -f "$BACKUP_DIR/logs.tar.gz" ]; then
    tar -xzf "$BACKUP_DIR/logs.tar.gz" -C "$RESTORE_ROOT/logs"
    LOG_SAYISI="$(find "$RESTORE_ROOT/logs" -type f | wc -l | tr -d ' ')"
fi

if ! mysql_test -e "DROP DATABASE IF EXISTS \`$TEST_DB\`" >/dev/null 2>&1; then
    echo "BLOKE: test DB silinemedi (DROP DATABASE yetkisi gerekli): $TEST_DB" >&2
    exit 1
fi
TEST_DB_CREATED=0

echo "Dry-run raporu: $BACKUP_DIR"
echo "tablo sayısı: $TABLO_SAYISI"
echo "flyway_schema_history satır sayısı: $FLYWAY_SAYISI"
echo "talepler satır sayısı: $TALEP_SAYISI"
echo "kullanıcılar satır sayısı: $KULLANICI_SAYISI"
echo "uploads dosya sayısı: $UPLOAD_SAYISI"
if [ -n "$MANIFEST_BACKUP_PREFIX" ]; then
    echo "uploads backup prefix: $MANIFEST_BACKUP_PREFIX"
fi
echo "logs dosya sayısı: $LOG_SAYISI"
echo "Test DB silindi: $TEST_DB"
echo "Canlı musfar veritabanına dokunulmadı."
echo "Railway notu: deployment restart/rollback Railway UI/CLI ile değerlendirilir; bu script restart/rollback çalıştırmaz."
