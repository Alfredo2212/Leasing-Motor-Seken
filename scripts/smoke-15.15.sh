#!/usr/bin/env bash
# PHASE 15.15 — Inventaris §15 residual (Cabang §15.1–§15.3)
#
# PR checklist (grep/assert):
# [x] Must coding — tag posting Master Kredit/EOD, Inv/BDD amor EOD, Master Transaksi leaf
# [~] Later / Lemah — kolom laporan prefs, Hari Libur, Jadwal filter, Auto debet pipeline open
# [-] §15.4 deferred — tool tag kosong, migrasi nomor, Jadwal/Pelunasan pixel (15.16), multi-Edge
#
# §15.1 Pengaturan — ditick bila fase terkait sudah ada di repo (bukan kerja 15.15)
set -euo pipefail

ok() { echo "  OK  $*"; }
skip() { echo "  SKIP $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.15 Inventaris §15 residual =="

echo "[§15.1] Pengaturan — audit prior phases"
grep -q 'onBranchSlotCreated' backend/src/main/java/com/motokredit/license/service/LicenseService.java \
  || ko "Lisensi→BRANCH slot belum"
grep -q 'homeBranch' backend/src/main/java/com/motokredit/access/service/UserAdminService.java \
  || ko "Users home cabang belum"
grep -q 'resolveHakByCabang' backend/src/main/java/com/motokredit/access/service/HakLimitService.java \
  || ko "Hak/Limit otor belum"
grep -q 'generateNomorKontrak' \
  backend/src/main/java/com/motokredit/penomoran/service/PenomoranService.java \
  || ko "Penomoran seq cabang hilang"
ok "§15.1 Must (selain Kolom laporan → Later)"
skip "§15.1 Kolom laporan prefs — Later (sesi laporan)"

echo "[§15.2] Master — Cabang/Kehadiran/ML + COA"
./scripts/smoke-14.1.sh >/dev/null 2>&1 || ko "Regresi cabang (14.1)"
./scripts/smoke-15.2.sh >/dev/null || ko "Master Laporan (15.2)"
grep -q 'listLeaves' backend/src/main/java/com/motokredit/master/coa/service/CoaService.java \
  || ko "CoaService.listLeaves hilang"
grep -q 'listCoaLeaves' frontend/src/pages/MasterTransaksiPage.tsx \
  || ko "Master Transaksi tidak pakai leaf global"
grep -q 'listCoaLeaves' frontend/src/pages/MasterKreditPage.tsx \
  || ko "Master Kredit tidak pakai leaf global"
ok "Master Transaksi/Kredit → leaf pohon tunggal"

echo "[§15.2] Master Kredit / Produk — tag di posting EOD & drop"
grep -q 'kodeCabangKontrak' backend/src/main/java/com/motokredit/loan/service/DroppingAktivasiService.java \
  || ko "Drop aktivasi tanpa tag"
grep -q 'kodeCabangKontrak' backend/src/main/java/com/motokredit/eod/service/AutoDebetService.java \
  || ko "Auto debet EOD tanpa tag produk"
grep -q 'kodeCabangKontrak' backend/src/main/java/com/motokredit/eod/service/PpkaEodService.java \
  || ko "PPKA EOD tanpa tag Master Kredit"
grep -q 'resolveKodeCabangKontrak' backend/src/main/java/com/motokredit/eod/service/AmortisasiBiayaService.java \
  || ko "Amortisasi biaya Pair2 tanpa tag kontrak"
./scripts/smoke-13.8.sh >/dev/null || ko "smoke-13.8 drop"
./scripts/smoke-13.9.sh >/dev/null || ko "smoke-13.9 pelunasan"
ok "Master Kredit mapping → tag cabang kontrak saat post"

echo "[§15.2] Master Pembukuan Inv/BDD — tag trx + EOD Pair2"
./scripts/smoke-13.12.sh >/dev/null || ko "smoke-13.12 inv/bdd/persediaan trx"
grep -q 'resolveHomeCabangByUserId' \
  backend/src/main/java/com/motokredit/eod/service/AmortisasiInventarisBddService.java \
  || ko "EOD amor Inv/BDD belum tag home pengaju"
grep -q 'homeCabang' \
  backend/src/main/java/com/motokredit/eod/service/AmortisasiInventarisBddService.java \
  || ko "EOD amor Inv/BDD postPair tanpa homeCabang"
ok "Inv/BDD tag home (trx 13.12 + EOD Pair2)"

echo "[§15.3] Admin Kredit — audit prior phases"
./scripts/smoke-15.12.sh >/dev/null || ko "smoke-15.12 list operasional"
./scripts/smoke-13.11.sh >/dev/null || ko "smoke-13.11 closeout"
ok "§15.3 Must (Jadwal filter = Lemah; Manual Debet = wipe)"

skip "§15.4 Jadwal/Pelunasan pixel — deferred (PHASE 15.16)"
skip "§15.4 tool tag jurnal kosong / migrasi nomor — deferred"
skip "§15.4 multi-Edge — out of scope"

echo "== smoke-15.15 PASS =="