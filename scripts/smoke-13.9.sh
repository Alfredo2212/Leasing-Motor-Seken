#!/usr/bin/env bash
# PHASE 13.9 — Pelunasan dipercepat tag kontrak (tanpa RAK)
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
echo "== smoke-13.9 Pelunasan dipercepat =="
cd "$(dirname "$0")/../backend"
PEL=src/main/java/com/motokredit/transaksi/service/TransaksiPelunasanService.java
REV=src/main/java/com/motokredit/transaksi/service/TransaksiReversalService.java
test -f "$PEL" || ko "TransaksiPelunasanService hilang"

grep -q 'resolveKodeCabangNorek(loan)' "$PEL" \
  || ko "Belum resolve kode cabang dari kontrak"
grep -q 'assertCabangSiapUntukTag(kodeCabangKontrak)' "$PEL" \
  || ko "Belum assertAktifUntukJurnal sebelum jurnal pelunasan"
ok "Gate cabang aktif + resolve kode cabang kontrak"

grep -q 'kodeCabangKontrak);' "$PEL" \
  || ko "postPair belum mem-pass kodeCabangKontrak"
count="$(grep -c 'kodeCabangKontrak);' "$PEL" || true)"
[[ "$count" -ge 5 ]] || ko "Harapan ≥5 postPair(..., kodeCabangKontrak); ditemukan $count"
if grep -E 'jurnalService\.postPair\([^)]+\);' "$PEL" | grep -qv 'kodeCabangKontrak'; then
  ko "Masih ada postPair tanpa tag kodeCabangKontrak"
fi
ok "Semua postPair pelunasan → tag kodeCabangKontrak"

if grep -qE 'postSetoran|postPenarikan|postBiaya|postPendapatan|postLedgerLokal|postReversalMirror' "$PEL"; then
  ko "Pelunasan tidak boleh memakai RAK/post cabang lintas"
fi
ok "Tanpa RAK (postPair langsung saja)"

grep -q 'setSaldoTitipan(balance.getSaldoTitipan().subtract(pending.getTotal()))' "$PEL" \
  || ko "Titipan belum dipotong saat posted"
ok "Channel TITIPAN: saldo titipan terpotong"

grep -q 'Pelunasan dipercepat tidak dapat di-reversal' "$REV" \
  || ko "Blok pelunasan dipercepat belum ada (§13.7)"
ok "Reverse pelunasan ditolak"

echo "== smoke-13.9 PASS =="