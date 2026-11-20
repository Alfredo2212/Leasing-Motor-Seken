#!/usr/bin/env bash
# PHASE 13.7 — Reversal mirror tag+RAK (Cabang §13.7)
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
echo "== smoke-13.7 Reversal mirror =="
cd "$(dirname "$0")/../backend"
mvn -q -Dtest=CabangTrxJurnalServiceTest#reversalMirrorFlipsSidePreservesKodeCabang test
ok "Unit reversal mirror (flip + tag) PASS"
grep -q 'buildReversalMirrorLines' src/main/java/com/motokredit/accounting/service/CabangTrxJurnalService.java \
  || ko "CabangTrxJurnalService belum buildReversalMirrorLines"
grep -q 'postReversalMirror' src/main/java/com/motokredit/accounting/service/CabangTrxJurnalService.java \
  || ko "CabangTrxJurnalService belum postReversalMirror"
grep -q 'CabangTrxJurnalService' src/main/java/com/motokredit/transaksi/service/TransaksiReversalService.java \
  || ko "TransaksiReversalService belum pakai CabangTrxJurnalService"
grep -q 'postReversalMirror' src/main/java/com/motokredit/transaksi/service/TransaksiReversalService.java \
  || ko "TransaksiReversalService belum postReversalMirror"
grep -q 'loadOriginalJournalLines' src/main/java/com/motokredit/transaksi/service/TransaksiReversalService.java \
  || ko "Reversal belum load jurnal asal (sourceType+sourceId)"
grep -q 'getKodeCabang' src/main/java/com/motokredit/transaksi/service/TransaksiReversalService.java \
  || ko "Reversal mirror belum bawa kode_cabang dari journal_lines"
grep -q 'Pelunasan dipercepat tidak dapat di-reversal' \
  src/main/java/com/motokredit/transaksi/service/TransaksiReversalService.java \
  || ko "Blok pelunasan dipercepat belum ada"
if grep -q 'jurnalService\.postPair' src/main/java/com/motokredit/transaksi/service/TransaksiReversalService.java; then
  ko "Reversal masih postPair (harus mirror multi dari jurnal asal)"
fi
ok "TransaksiReversalService → mirror jurnal asal + blok pelunasan"
echo "== smoke-13.7 PASS =="