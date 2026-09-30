#!/usr/bin/env bash
# Smoke Section 4C — Teller txn XX 01–14 (gabungan per jenis)
# Usage: ./scripts/smoke-4C.sh
# Opsional env: NOREK_A NOREK_B COA_BANK_LEAF_ID COA_PENEMPATAN_ID COA_SUMBER_ID NOMINAL API_BASE

set -uo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "== Smoke Section 4C — Teller kode transaksi 01–14 =="
echo

sec_fail=0
run_one() {
  local script="$1"
  echo
  if bash "$ROOT_DIR/scripts/$script"; then
    echo ">> $script OK"
  else
    echo ">> $script GAGAL"
    sec_fail=$((sec_fail + 1))
  fi
}

run_one "smoke-4C.1.sh"
run_one "smoke-4C.2.sh"
run_one "smoke-4C.3.sh"
run_one "smoke-4C.4.sh"
run_one "smoke-4C.5.sh"
run_one "smoke-4C.6.sh"
run_one "smoke-4C.7.sh"

echo
if [[ "$sec_fail" -eq 0 ]]; then
  echo "Section 4C selesai — semua sub-smoke OK (atau runtime skip)."
  exit 0
fi
echo "Section 4C selesai dengan $sec_fail sub-smoke gagal."
exit 1
