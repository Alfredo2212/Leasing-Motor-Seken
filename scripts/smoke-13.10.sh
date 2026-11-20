#!/usr/bin/env bash
# PHASE 13.10 — Kas Kasanah same-home tag (tanpa RAK)
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
echo "== smoke-13.10 Kas Kasanah =="
cd "$(dirname "$0")/../backend"
KS=src/main/java/com/motokredit/transaksi/service/TransaksiKasKasanahService.java
test -f "$KS" || ko "TransaksiKasKasanahService hilang"

grep -q 'cabangTrxJurnalService.resolveHomePoster' "$KS" \
  || ko "Belum resolve home teller"
grep -q 'homeCabang' "$KS" \
  || ko "Belum tag homeCabang pada jurnal"
grep -q 'jurnalService.postPair' "$KS" \
  || ko "Belum postPair"
grep -q 'homeCabang);' "$KS" \
  || ko "postPair belum overload kodeCabang (homeCabang)"
if grep -qE 'buildSetoranLines|buildPenarikanLines|postMulti' "$KS"; then
  ko "Kas Kasanah tidak boleh RAK/postMulti"
fi
grep -q 'requireSaldoKasKasanahCukup\|requireSaldoKasTellerCukup' "$KS" \
  || ko "Saldo gate global leaf harus tetap ada"
ok "Kas Kasanah → postPair same-home tanpa RAK"

echo "== smoke-13.10 PASS =="