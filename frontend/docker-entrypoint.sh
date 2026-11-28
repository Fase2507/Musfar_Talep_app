#!/bin/sh
set -eu

export BACKEND_INTERNAL_HOST="${BACKEND_INTERNAL_HOST:-backend:8080}"
case "$BACKEND_INTERNAL_HOST" in
    *[!A-Za-z0-9._:-]*|*:*:*)
        echo "BACKEND_INTERNAL_HOST yalnızca host:port biçiminde olmalıdır" >&2
        exit 1
        ;;
esac

envsubst '${BACKEND_INTERNAL_HOST}' < /etc/nginx/nginx.conf.template > /etc/nginx/conf.d/default.conf
exec nginx -g 'daemon off;'
