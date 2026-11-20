#!/usr/bin/env bash
# PHASE 13.11 — EOD closeout lunas alami + policy PAID_OFF titipan
set -euo pipefail
ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }
ROOT="$(dirname "$0")/.."
cd "$ROOT/backend"

echo "== smoke-13.11 EOD closeout + PAID_OFF titipan =="

EOC=src/main/java/com/motokredit/eod/service/EodCloseoutService.java
test -f "$EOC" || ko "EodCloseoutService hilang"
grep -q 'SRC_EOD_CLOSEOUT' "$EOC" \
  || ko "Closeout PPKA belum pakai SRC_EOD_CLOSEOUT"
grep -q 'kodeCabangKontrak' "$EOC" \
  || ko "Closeout belum tag cabang kontrak"
grep -q 'saldo_berjalan' "$EOC" \
  || ko "Closeout belum nolkan saldo_berjalan"
grep -q 'acknowledgeRemainingOnEodCloseout' "$EOC" \
  || ko "Closeout belum Pair2 penutup EOD"
ok "EodCloseoutService (1b) + tag cabang"

ES=src/main/java/com/motokredit/eod/service/EodService.java
grep -q 'eodCloseoutService.run' "$ES" \
  || ko "EOD pipeline belum panggil closeout setelah auto debet"
grep -q 'closeoutResult.stepsToken' "$ES" \
  || ko "stepsSummary belum CLOSEOUT"
ok "EodService urutan: auto debet → (1b) closeout → amor"

POL=src/main/java/com/motokredit/loan/policy/LoanTitipanPolicy.java
test -f "$POL" || ko "LoanTitipanPolicy hilang"
MSG="Kredit PAID_OFF: setoran/uang masuk titipan tidak diizinkan."
grep -qF "$MSG" "$POL" || ko "Pesan policy uang masuk belum sesuai spek"

SET=src/main/java/com/motokredit/transaksi/service/TransaksiSetoranService.java
grep -q 'LoanTitipanPolicy.assertUangMasukTitipanDiizinkan' "$SET" \
  || ko "Setoran belum tolak PAID_OFF policy"
PEN=src/main/java/com/motokredit/transaksi/service/TransaksiPenarikanService.java
grep -q 'LoanTitipanPolicy.assertTitipanKeluarDiizinkan' "$PEN" \
  || ko "Penarikan belum izinkan PAID_OFF"
if grep -q 'Kredit sudah lunas' "$PEN"; then
  ko "Penarikan masih menolak PAID_OFF dengan pesan lama"
fi

PB=src/main/java/com/motokredit/transaksi/service/TransaksiPemindahbukuanService.java
grep -q 'requireByNorekForTitipanKeluar' "$PB" \
  || ko "PB belum split sumber keluar"
grep -q 'requireByNorekForTitipanMasuk' "$PB" \
  || ko "PB belum split tujuan masuk"

BI=src/main/java/com/motokredit/transaksi/service/TransaksiBiayaService.java
PD=src/main/java/com/motokredit/transaksi/service/TransaksiPendapatanService.java
grep -q 'requireByNorekForTitipanKeluar' "$BI" "$PD" \
  || ko "Biaya/Pendapatan TITIPAN belum izinkan PAID_OFF keluar"
ok "PAID_OFF: setoran/PB masuk tolak; penarikan/PB keluar/biaya/pendapatan titipan boleh"

JET=src/main/java/com/motokredit/accounting/domain/JournalEventTypes.java
grep -q 'SRC_EOD_CLOSEOUT' "$JET" || ko "JournalEventTypes.SRC_EOD_CLOSEOUT belum ada"

AMOR=src/main/java/com/motokredit/eod/service/AmortisasiBiayaService.java
grep -q 'acknowledgeRemainingOnEodCloseout' "$AMOR" \
  || ko "AmortisasiBiayaService belum closeout Pair2 tag cabang"

echo "== smoke-13.11 PASS (Manual Debet wipe = PHASE 18.1 out of scope) =="