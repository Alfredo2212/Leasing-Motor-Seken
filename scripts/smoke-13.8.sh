#!/usr/bin/env bash
# PHASE 13.8 — Dropping Setuju tag cabang kontrak (tanpa RAK)
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
echo "== smoke-13.8 Dropping aktivasi =="
cd "$(dirname "$0")/../backend"
DROP=src/main/java/com/motokredit/loan/service/DroppingAktivasiService.java
test -f "$DROP" || ko "DroppingAktivasiService hilang"

grep -q 'loan.setKodeCabang(kodeCabangKontrak)' "$DROP" \
  || ko "Belum setKodeCabang pada kontrak"
ok "loan_contracts.kode_cabang di-set saat Setuju"

grep -q 'masterCabangService.assertAktifUntukJurnal(kodeCabangKontrak)' "$DROP" \
  || ko "Belum assertAktifUntukJurnal sebelum jurnal aktivasi"
ok "Gate cabang aktif sebelum post"

grep -q 'kodeCabangKontrak);' "$DROP" \
  || ko "postPair belum mem-pass kodeCabangKontrak"
if grep -q 'CabangTrxJurnalService' "$DROP"; then
  ko "Dropping tidak boleh memakai CabangTrxJurnalService (tanpa RAK — postPair langsung)"
fi
# Minimal tiga jurnal aktivasi: cair, PPKA, Pair1
count="$(grep -c 'kodeCabangKontrak);' "$DROP" || true)"
[[ "$count" -ge 3 ]] || ko "Harapan ≥3 postPair(..., kodeCabangKontrak); ditemukan $count"
ok "Jurnal aktivasi (cair/PPKA/Pair1) → postPair(..., kodeCabang)"

echo "== smoke-13.8 PASS =="