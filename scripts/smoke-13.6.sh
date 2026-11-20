#!/usr/bin/env bash
# PHASE 13.6 — Ledger Lokal × cabang + RAK net-per-cabang
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
echo "== smoke-13.6 Ledger Lokal =="
cd "$(dirname "$0")/../backend"
mvn -q -Dtest=CabangTrxJurnalServiceTest#ledgerLokalSameCabangTanpaRakAuto,CabangTrxJurnalServiceTest#ledgerLokalDuaCabangNetRak test
ok "Unit Ledger Lokal RAK net-per-cabang PASS"
grep -q 'augmentWithNetRakPerCabang' src/main/java/com/motokredit/accounting/service/CabangTrxJurnalService.java \
  || ko "CabangTrxJurnalService belum augmentWithNetRakPerCabang"
grep -q 'postLedgerLokal' src/main/java/com/motokredit/transaksi/service/TransaksiLedgerLokalService.java \
  || ko "Ledger Lokal belum postLedgerLokal"
grep -q 'Leaf RAK tidak boleh dipilih manual' src/main/java/com/motokredit/transaksi/service/TransaksiLedgerLokalService.java \
  || ko "Gate leaf RAK manual belum ada"
grep -q 'kodeCabang' src/main/java/com/motokredit/transaksi/web/dto/LedgerLokalLineRequest.java \
  || ko "LedgerLokalLineRequest belum kodeCabang"
if grep -q 'jurnalService.postMulti' src/main/java/com/motokredit/transaksi/service/TransaksiLedgerLokalService.java; then
  ko "Ledger Lokal masih postMulti langsung"
fi
ok "TransaksiLedgerLokalService → postLedgerLokal + tag cabang"
echo "== smoke-13.6 PASS =="