#!/usr/bin/env bash
# PHASE 13.4 — Jurnal Pendapatan × cabang
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
echo "== smoke-13.4 Pendapatan =="
cd "$(dirname "$0")/../backend"
mvn -q -Dtest=CabangTrxJurnalServiceTest#pendapatanLintasUangHomeVsPendCabang test
ok "Unit pendapatan lintas PASS"
grep -q 'postPendapatan' src/main/java/com/motokredit/transaksi/service/TransaksiPendapatanService.java \
  || ko "Pendapatan belum postPendapatan"
if grep -q 'jurnalService.postPair' src/main/java/com/motokredit/transaksi/service/TransaksiPendapatanService.java; then
  ko "Pendapatan masih postPair"
fi
ok "TransaksiPendapatanService → postPendapatan"
echo "== smoke-13.4 PASS =="
