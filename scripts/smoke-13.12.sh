#!/usr/bin/env bash
# PHASE 13.12 — Inventaris/BDD/Persediaan tag home pengaju (tanpa RAK)
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
echo "== smoke-13.12 Pembukuan home pengaju =="
cd "$(dirname "$0")/../backend"

check_service() {
  local label="$1"
  local path="$2"
  test -f "$path" || ko "$label hilang ($path)"
  grep -q 'CabangTrxJurnalService' "$path" \
    || ko "$label belum wire CabangTrxJurnalService"
  grep -q 'resolveHomePoster\|resolveHomeCabang' "$path" \
    || ko "$label belum resolve home pengaju"
  grep -q 'assertCabangSiapUntukTag' "$path" \
    || ko "$label belum assert cabang aktif sebelum post"
  if grep -qE 'DEFAULT_KODE_CABANG\s*=\s*"001"' "$path"; then
    ko "$label masih hardcode DEFAULT_KODE_CABANG=001"
  fi
  grep -q 'homeCabang);' "$path" \
    || ko "$label postPair belum overload kodeCabang (homeCabang)"
  ok "$label → postPair tag home pengaju"
}

check_service "Persediaan" \
  src/main/java/com/motokredit/pembukuan/persediaan/service/TransaksiPersediaanService.java
check_service "Inventaris" \
  src/main/java/com/motokredit/pembukuan/inventaris/service/TransaksiInventarisService.java
check_service "BDD" \
  src/main/java/com/motokredit/pembukuan/bdd/service/TransaksiBddService.java

echo "== smoke-13.12 PASS =="