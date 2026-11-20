#!/usr/bin/env bash
# PHASE 13.3 — Jurnal Pemindahbukuan (sumber×tujuan; home teller tidak di tag)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

echo "== smoke-13.3 Pemindahbukuan =="

echo "[1] Unit test PB same + lintas"
cd "$(dirname "$0")/../backend"
mvn -q -Dtest=CabangTrxJurnalServiceTest#pemindahbukuanSameOfficeDuaBarisTagSumberTujuanSaja,CabangTrxJurnalServiceTest#pemindahbukuanLintasTanpaTagHomeTeller test
ok "PB same/lintas PASS"

echo "[2] Wiring postPemindahbukuan"
grep -q 'postPemindahbukuan' \
  src/main/java/com/motokredit/transaksi/service/TransaksiPemindahbukuanService.java \
  || ko "TransaksiPemindahbukuanService belum postPemindahbukuan"
if grep -q 'jurnalService.postPair' \
  src/main/java/com/motokredit/transaksi/service/TransaksiPemindahbukuanService.java; then
  ko "PB masih postPair langsung"
fi
ok "TransaksiPemindahbukuanService → postPemindahbukuan"

echo "== smoke-13.3 PASS =="
