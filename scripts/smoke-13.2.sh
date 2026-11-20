#!/usr/bin/env bash
# PHASE 13.2 — Jurnal Penarikan × cabang (mirror §13.1)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

echo "== smoke-13.2 Penarikan same/lintas mirror =="

echo "[1] Unit test mirror Penarikan (dalam CabangTrxJurnalServiceTest)"
cd "$(dirname "$0")/../backend"
mvn -q -Dtest=CabangTrxJurnalServiceTest#penarikanLintasMirrorSetoran,CabangTrxJurnalServiceTest#setoranLintasEmpatBarisDenganRakKonvensi test
ok "Mirror lintas Setoran↔Penarikan PASS"

echo "[2] Penarikan wiring memakai postPenarikan"
grep -q 'CabangTrxJurnalService' \
  src/main/java/com/motokredit/transaksi/service/TransaksiPenarikanService.java \
  || ko "TransaksiPenarikanService belum wire CabangTrxJurnalService"
grep -q 'postPenarikan' \
  src/main/java/com/motokredit/transaksi/service/TransaksiPenarikanService.java \
  || ko "TransaksiPenarikanService belum panggil postPenarikan"
# Pastikan tidak masih postPair langsung
if grep -q 'jurnalService.postPair' \
  src/main/java/com/motokredit/transaksi/service/TransaksiPenarikanService.java; then
  ko "TransaksiPenarikanService masih postPair langsung"
fi
ok "TransaksiPenarikanService → postPenarikan (tanpa postPair)"

echo "== smoke-13.2 PASS =="
