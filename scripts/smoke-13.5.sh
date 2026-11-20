#!/usr/bin/env bash
# PHASE 13.5 — Jurnal Biaya × cabang
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
echo "== smoke-13.5 Biaya =="
cd "$(dirname "$0")/../backend"
mvn -q -Dtest=CabangTrxJurnalServiceTest#biayaLintasMirrorPendapatan test
ok "Unit biaya lintas PASS"
grep -q 'postBiaya' src/main/java/com/motokredit/transaksi/service/TransaksiBiayaService.java \
  || ko "Biaya belum postBiaya"
if grep -q 'jurnalService.postPair' src/main/java/com/motokredit/transaksi/service/TransaksiBiayaService.java; then
  ko "Biaya masih postPair"
fi
ok "TransaksiBiayaService → postBiaya"
echo "== smoke-13.5 PASS =="
