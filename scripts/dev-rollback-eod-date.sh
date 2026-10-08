#!/usr/bin/env bash
# =============================================================================
# DEV ONLY — Rollback satu EOD SUCCESS → kembalikan tanggal sistem ke hari itu OPEN
#
# Use case Phase 1 (year-end): undo EOD 31 Desember agar bisa ulang EOD setelah
# Phase 2 (SOD pour Laba/Rugi). Tidak menghapus skrip ini setelah dipakai.
#
# Asumsi state ops (sebelum Phase 1):
#   - system_business_date = EOD_DATE + 1 hari, day_status = CLOSED
#   - Belum ada SOD/transaksi/jurnal pada EOD_DATE+1
#   - Tepat satu eod_runs SUCCESS untuk EOD_DATE
#   - Snapshot EOD D-1 ada (untuk restore tunggak/denda/KOL + KOL CIF)
#
# Usage:
#   ./scripts/dev-rollback-eod-date.sh 2025-12-31           # dry-run / preflight
#   ./scripts/dev-rollback-eod-date.sh 2026-12-31 --execute # apply
#
# Env (default dari .env / docker local):
#   PGHOST PGPORT PGUSER PGPASSWORD PGDATABASE
# =============================================================================

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SQL_FILE="$ROOT_DIR/scripts/dev-rollback-eod-date.sql"

# Load .env jika ada (POSTGRES_* → PG*)
if [[ -f "$ROOT_DIR/.env" ]]; then
  while IFS= read -r line || [[ -n "$line" ]]; do
    [[ "$line" =~ ^[[:space:]]*# ]] && continue
    [[ -z "${line//[[:space:]]/}" ]] && continue
    case "$line" in
      POSTGRES_*=*|PGHOST=*|PGPORT=*|PGUSER=*|PGPASSWORD=*|PGDATABASE=*)
        # shellcheck disable=SC2163
        export "$line"
        ;;
    esac
  done < "$ROOT_DIR/.env"
fi

PGHOST="${PGHOST:-localhost}"
PGPORT="${PGPORT:-${POSTGRES_HOST_PORT:-8888}}"
PGUSER="${PGUSER:-${POSTGRES_USER:-motokredit}}"
PGDATABASE="${PGDATABASE:-${POSTGRES_DB:-motokredit}}"
export PGPASSWORD="${PGPASSWORD:-${POSTGRES_PASSWORD:-motokredit}}"

EOD_DATE=""
DO_EXECUTE=0

usage() {
  cat <<'EOF'
Usage:
  ./scripts/dev-rollback-eod-date.sh YYYY-MM-DD [--execute]

Tanpa --execute: preflight + dry-run (ROLLBACK).
Dengan --execute: rollback penuh dalam satu transaksi (COMMIT).

Contoh:
  ./scripts/dev-rollback-eod-date.sh 2025-12-31
  ./scripts/dev-rollback-eod-date.sh 2026-12-31 --execute
EOF
}

for arg in "$@"; do
  case "$arg" in
    -h|--help)
      usage
      exit 0
      ;;
    --execute)
      DO_EXECUTE=1
      ;;
    *)
      if [[ -z "$EOD_DATE" ]]; then
        EOD_DATE="$arg"
      else
        echo "Argumen tidak dikenal: $arg" >&2
        usage >&2
        exit 2
      fi
      ;;
  esac
done

if [[ -z "$EOD_DATE" ]]; then
  echo "ERROR: tanggal EOD wajib (YYYY-MM-DD)." >&2
  usage >&2
  exit 2
fi

if [[ ! "$EOD_DATE" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]]; then
  echo "ERROR: format tanggal tidak valid: $EOD_DATE (harus YYYY-MM-DD)" >&2
  exit 2
fi

if [[ ! -f "$SQL_FILE" ]]; then
  echo "ERROR: SQL tidak ditemukan: $SQL_FILE" >&2
  exit 1
fi

case "$PGHOST" in
  localhost|127.0.0.1|::1) ;;
  *)
    echo "ERROR: host DB '$PGHOST' bukan localhost — skrip ini DEV ONLY." >&2
    exit 1
    ;;
esac

if [[ "$PGPORT" != "8888" && "${ALLOW_NONDEFAULT_PGPORT:-}" != "1" ]]; then
  echo "PERINGATAN: PGPORT=$PGPORT (bukan 8888). Set ALLOW_NONDEFAULT_PGPORT=1 untuk lanjut." >&2
  exit 1
fi

if ! command -v psql >/dev/null 2>&1; then
  echo "ERROR: psql tidak ada di PATH." >&2
  exit 1
fi

echo "== DEV rollback EOD =="
echo "DB=${PGUSER}@${PGHOST}:${PGPORT}/${PGDATABASE}"
echo "EOD_DATE=$EOD_DATE"
if [[ "$DO_EXECUTE" -eq 1 ]]; then
  echo "MODE=EXECUTE (akan COMMIT)"
else
  echo "MODE=DRY-RUN (preflight saja, ROLLBACK)"
fi
echo

TMP_WRAPPER="$(mktemp)"
trap 'rm -f "$TMP_WRAPPER"' EXIT

{
  echo '\set ON_ERROR_STOP on'
  echo 'BEGIN;'
  echo "SELECT set_config('motokredit.rollback_eod_date', '${EOD_DATE}', true);"
  echo "SELECT set_config('motokredit.rollback_execute', '${DO_EXECUTE}', true);"
  # SQL file punya BEGIN sendiri — lewati agar tidak nested
  awk '
    BEGIN { skip_begin=1 }
    /^BEGIN;/ && skip_begin { skip_begin=0; next }
    { print }
  ' "$SQL_FILE"
  echo
  if [[ "$DO_EXECUTE" -eq 1 ]]; then
    echo 'COMMIT;'
    echo '\echo COMMIT — rollback EOD diterapkan.'
  else
    echo 'ROLLBACK;'
    echo '\echo ROLLBACK — dry-run selesai, DB tidak berubah.'
  fi
} > "$TMP_WRAPPER"

psql -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" \
  -v ON_ERROR_STOP=1 \
  -f "$TMP_WRAPPER"

echo
if [[ "$DO_EXECUTE" -eq 1 ]]; then
  echo "Selesai. Verifikasi cepat:"
  psql -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" -c \
    "SELECT business_date, day_status FROM system_business_date WHERE id=1;
     SELECT COUNT(*) AS success_eod_on_date FROM eod_runs WHERE business_date='${EOD_DATE}' AND status='SUCCESS';"
else
  echo "Dry-run OK. Untuk menerapkan: $0 $EOD_DATE --execute"
fi
