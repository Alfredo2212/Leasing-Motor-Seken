#!/usr/bin/env bash
# PHASE 13.1 — Jurnal Setoran × cabang (unit test + compile marker)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

echo "== smoke-13.1 Setoran same/lintas + gate nonaktif =="

echo "[1] Unit test CabangTrxJurnalService (same / lintas / nonaktif / mirror penarikan)"
cd "$(dirname "$0")/../backend"
mvn -q -Dtest=CabangTrxJurnalServiceTest test
ok "CabangTrxJurnalServiceTest PASS"

echo "[2] Kelas khusus cabang tersedia (tidak extend postPair)"
test -f src/main/java/com/motokredit/accounting/service/CabangTrxJurnalService.java \
  || ko "CabangTrxJurnalService.java hilang"
ok "CabangTrxJurnalService siap untuk 13.2+"

echo "[3] Setoran wiring memakai CabangTrxJurnalService"
grep -q 'CabangTrxJurnalService' \
  src/main/java/com/motokredit/transaksi/service/TransaksiSetoranService.java \
  || ko "TransaksiSetoranService belum wire CabangTrxJurnalService"
grep -q 'postSetoran' \
  src/main/java/com/motokredit/transaksi/service/TransaksiSetoranService.java \
  || ko "TransaksiSetoranService belum panggil postSetoran"
ok "TransaksiSetoranService → postSetoran"

echo "== smoke-13.1 PASS =="
