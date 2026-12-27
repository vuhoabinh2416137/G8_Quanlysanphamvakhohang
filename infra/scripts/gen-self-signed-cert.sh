#!/bin/sh
# Generate local self-signed TLS certificate for Nginx (HTTPS :443 / TLS 1.3)
# Usage: sh infra/scripts/gen-self-signed-cert.sh

set -eu

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
CERT_DIR="${SCRIPT_DIR}/../nginx/certs"

mkdir -p "${CERT_DIR}"

openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
    -keyout "${CERT_DIR}/server.key" \
    -out "${CERT_DIR}/server.crt" \
    -subj "/C=VN/ST=HaNoi/L=HaiBaTrung/O=HUST-SoICT-G8/CN=localhost" \
    -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"

chmod 600 "${CERT_DIR}/server.key"
chmod 644 "${CERT_DIR}/server.crt"

echo "Generated local TLS certificates in ${CERT_DIR}"
