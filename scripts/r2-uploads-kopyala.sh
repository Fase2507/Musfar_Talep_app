#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

usage() {
    echo "Kullanım: $0 [--apply]" >&2
}

APPLY=0
if [ "$#" -gt 1 ]; then
    usage
    exit 1
fi
if [ "$#" -eq 1 ]; then
    if [ "$1" != "--apply" ]; then
        usage
        exit 1
    fi
    APPLY=1
fi

if ! command -v rclone >/dev/null 2>&1; then
    echo "Hata: rclone bulunamadı; R2 kopyalama için rclone kurulmalıdır." >&2
    exit 1
fi
if ! command -v sha256sum >/dev/null 2>&1; then
    echo "Hata: sha256sum bulunamadı." >&2
    exit 1
fi

if [ -f "$ROOT/.env" ]; then
    set -a
    . "$ROOT/.env"
    set +a
fi

for key in R2_BUCKET R2_ACCESS_KEY_ID R2_SECRET_ACCESS_KEY; do
    eval "value=\${$key:-}"
    if [ -z "$value" ]; then
        echo "Eksik env anahtarı: $key" >&2
        exit 1
    fi
done

if [ -z "${R2_ENDPOINT:-}" ]; then
    if [ -z "${R2_ACCOUNT_ID:-}" ]; then
        echo "Eksik env anahtarı: R2_ACCOUNT_ID veya R2_ENDPOINT" >&2
        exit 1
    fi
    R2_ENDPOINT="https://${R2_ACCOUNT_ID}.r2.cloudflarestorage.com"
fi

case "$R2_ENDPOINT" in
    https://*) ;;
    *) echo "R2_ENDPOINT yalnızca https:// ile başlayabilir." >&2; exit 1 ;;
esac

PREFIX="${R2_PREFIX:-uploads/}"
if [ -n "$PREFIX" ]; then
    case "$PREFIX" in
        */) ;;
        *) PREFIX="$PREFIX/" ;;
    esac
fi

UPLOADS_DIR="${UPLOADS_DIR:-uploads}"
case "$UPLOADS_DIR" in
    /*) ;;
    *) UPLOADS_DIR="$ROOT/$UPLOADS_DIR" ;;
esac

if [ ! -d "$UPLOADS_DIR" ]; then
    echo "Hata: uploads dizini bulunamadı: $UPLOADS_DIR" >&2
    exit 1
fi

UMASK_OLD="$(umask)"
umask 077
TMP_DIR="$(mktemp -d)"
RCLONE_CONFIG="$TMP_DIR/rclone.conf"
DOSYA_LISTESI="$TMP_DIR/dosyalar"
MANIFEST_TMP="$TMP_DIR/uploads-manifest.json"
DOGRULAMA="$TMP_DIR/dogrula"

cleanup() {
    rm -rf "$TMP_DIR"
    umask "$UMASK_OLD"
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

find "$UPLOADS_DIR" -maxdepth 1 -type f -regextype posix-extended \
    -regex '.*/[a-f0-9]{32}\.(jpg|png|webp|pdf)$' -print0 | sort -z > "$DOSYA_LISTESI"

json_escape() {
    printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g'
}

REMOTE="musfar-r2:$R2_BUCKET"
SAYAC=0

{
    printf '{\n'
    printf '  "prefix": "%s",\n' "$(json_escape "$PREFIX")"
    printf '  "entries": ['

    while IFS= read -r -d '' dosya; do
        ad="${dosya##*/}"
        key="${PREFIX}${ad}"
        boyut="$(wc -c < "$dosya" | tr -d ' ')"
        sha="$(sha256sum "$dosya" | awk '{print $1}')"

        if [ "$APPLY" -eq 1 ]; then
            if ! rclone --config "$RCLONE_CONFIG" copyto "$dosya" "$REMOTE/$key" >/dev/null 2>&1; then
                echo "Kopyalama başarısız: $key" >&2
                exit 1
            fi
            if ! rclone --config "$RCLONE_CONFIG" cat "$REMOTE/$key" > "$DOGRULAMA" 2>/dev/null; then
                echo "Uzak okuma başarısız: $key" >&2
                exit 1
            fi
            uzak_boyut="$(wc -c < "$DOGRULAMA" | tr -d ' ')"
            uzak_sha="$(sha256sum "$DOGRULAMA" | awk '{print $1}')"
            if [ "$uzak_boyut" != "$boyut" ] || [ "$uzak_sha" != "$sha" ]; then
                echo "Boyut veya sha256 uyuşmuyor: $key" >&2
                exit 1
            fi
        fi

        if [ "$SAYAC" -gt 0 ]; then
            printf ','
        fi
        printf '\n    {"key": "%s", "size": %s, "sha256": "%s"}' \
            "$(json_escape "$key")" "$boyut" "$sha"
        SAYAC=$((SAYAC + 1))
    done < "$DOSYA_LISTESI"

    if [ "$SAYAC" -gt 0 ]; then
        printf '\n  '
    fi
    printf ']\n}\n'
} > "$MANIFEST_TMP"

mv "$MANIFEST_TMP" "$ROOT/uploads-manifest.json"

if [ "$APPLY" -eq 1 ]; then
    echo "Kopyalama tamamlandı: $SAYAC dosya doğrulandı. Manifest: uploads-manifest.json"
else
    echo "Dry-run tamamlandı: $SAYAC dosya planlandı; R2'ye yazılmadı. Manifest: uploads-manifest.json"
fi
