#!/usr/bin/env bash
# Download offline raw sources for master wilayah (Option A).
# Runtime app never calls these URLs — download once for transform only.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
RAW_DIR="${ROOT}/data/wilayah/raw"
mkdir -p "${RAW_DIR}"

WILAYAH_URL="${WILAYAH_URL:-https://raw.githubusercontent.com/cahyadsn/wilayah/master/db/wilayah.sql}"
KODEPOS_URL="${KODEPOS_URL:-https://raw.githubusercontent.com/cahyadsn/wilayah_kodepos/main/db/wilayah_kodepos.sql}"

echo "==> Downloading hierarchy → ${RAW_DIR}/wilayah.sql"
curl -fsSL -o "${RAW_DIR}/wilayah.sql" "${WILAYAH_URL}"

echo "==> Downloading kode pos → ${RAW_DIR}/wilayah_kodepos.sql"
curl -fsSL -o "${RAW_DIR}/wilayah_kodepos.sql" "${KODEPOS_URL}"

# Record provenance for reproducibility
{
  echo "downloaded_at=$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  echo "wilayah_url=${WILAYAH_URL}"
  echo "kodepos_url=${KODEPOS_URL}"
  if command -v shasum >/dev/null 2>&1; then
    echo "wilayah_sha256=$(shasum -a 256 "${RAW_DIR}/wilayah.sql" | awk '{print $1}')"
    echo "kodepos_sha256=$(shasum -a 256 "${RAW_DIR}/wilayah_kodepos.sql" | awk '{print $1}')"
  elif command -v sha256sum >/dev/null 2>&1; then
    echo "wilayah_sha256=$(sha256sum "${RAW_DIR}/wilayah.sql" | awk '{print $1}')"
    echo "kodepos_sha256=$(sha256sum "${RAW_DIR}/wilayah_kodepos.sql" | awk '{print $1}')"
  fi
  echo "wilayah_bytes=$(wc -c < "${RAW_DIR}/wilayah.sql" | tr -d ' ')"
  echo "kodepos_bytes=$(wc -c < "${RAW_DIR}/wilayah_kodepos.sql" | tr -d ' ')"
} > "${RAW_DIR}/SOURCE_MANIFEST.txt"

ls -lh "${RAW_DIR}/wilayah.sql" "${RAW_DIR}/wilayah_kodepos.sql"
echo "==> Done. Manifest: ${RAW_DIR}/SOURCE_MANIFEST.txt"
echo "Next: python3 scripts/wilayah/transform_wilayah.py"
