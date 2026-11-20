#!/usr/bin/env bash
# PHASE 15.14 — Pixel Laporan Persediaan × cabang (Persediaan §6–§7; Cabang §19.5 analog)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.14 Pixel Laporan Persediaan × cabang =="

echo "[1] Urutan filter Cabang → Status → Cari/Reset + tab jenis"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx \
  || ko "Cabang hilang"
grep -q 'Cari' frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx || ko "Cari hilang"
grep -q 'Reset' frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx || ko "Reset hilang"
grep -q 'TAB_TO_URL' frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx \
  || ko "Tab URL sync hilang"
grep -q 'Kendaraan' frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx || ko "Tab Kendaraan hilang"
ok "Urutan kontrol + tab"

echo "[2] URL cabang= + tab="
grep -q 'useCabangFilter' frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx \
  || ko "Hook cabang hilang"
grep -q "p.set('tab'" frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx || ko "URL tab hilang"
grep -q 'cabang' frontend/src/api/laporanPersediaan.ts || ko "API persediaan tanpa cabang"
ok "URL sync"

echo "[3] Export meta + filename {001|000}"
grep -q 'Cabang:' frontend/src/utils/laporanPersediaanExport.ts || ko "Meta Cabang hilang"
grep -q 'laporan-persediaan-\${slug}-\${statusSlug}-\${c}' \
  frontend/src/utils/laporanPersediaanExport.ts \
  || ko "Filename tanpa segmen cabang"
ok "Export meta/filename"

echo "[4] Dimensi home pembuat + kolom mode 000"
grep -q 'showKolomCabang' frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx \
  || ko "Kolom Cabang mode 000 hilang"
grep -q 'kodeCabang' frontend/src/api/laporanPersediaan.ts || ko "FE tanpa kodeCabang"
grep -q 'homeBranch' \
  backend/src/main/java/com/motokredit/laporan/persediaan/repo/LaporanPersediaanRepository.java \
  || ko "JPQL tanpa home pembuat"
grep -q 'resolveCreatorHomes' \
  backend/src/main/java/com/motokredit/laporan/persediaan/service/LaporanPersediaanService.java \
  || ko "Service tanpa slice home"
ok "Home pembuat + kolom 000"

echo "[5] BE scope ML via LaporanScopeService"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/laporan/persediaan/web/LaporanPersediaanController.java \
  || ko "Controller tanpa scope ML"
ok "BE cabang scope"

echo "[6] Scope kosong → pesan §18.2"
grep -q 'emptyMessage' frontend/src/pages/pelaporan/LaporanPersediaanPage.tsx \
  || ko "Tanpa pesan scope kosong"
ok "Pesan scope kosong"

echo "[7] Mutasi pembukuan home-only"
grep -q 'assertMutasiHomePersediaan' \
  backend/src/main/java/com/motokredit/pembukuan/persediaan/service/TransaksiPersediaanService.java \
  || ko "Gate mutasi non-home hilang"
grep -q 'canMutateRow' frontend/src/pages/pembukuan/TransaksiPersediaanPage.tsx \
  || ko "FE canMutateRow hilang"
ok "Mutasi home-only"

echo "[8] Regresi kerangka 15.5"
./scripts/smoke-15.5.sh >/dev/null
ok "smoke-15.5 masih PASS"

echo "== smoke-15.14 PASS =="