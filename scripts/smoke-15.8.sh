#!/usr/bin/env bash
# PHASE 15.8 — Pixel Laporan Inventaris §19.5
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.8 Pixel Inventaris §19.5 =="

echo "[1] Urutan filter Cabang → Posisi → Status → User → Cari → Cari/Reset"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanInventarisPage.tsx \
  || ko "Cabang hilang"
grep -q 'Posisi Tanggal' frontend/src/pages/pelaporan/LaporanInventarisPage.tsx || ko "Posisi hilang"
grep -q 'Cari' frontend/src/pages/pelaporan/LaporanInventarisPage.tsx || ko "Cari hilang"
grep -q 'Reset' frontend/src/pages/pelaporan/LaporanInventarisPage.tsx || ko "Reset hilang"
grep -q "TAB_TO_URL\|syncTabUrl" frontend/src/pages/pelaporan/LaporanInventarisPage.tsx \
  || ko "Tab URL sync hilang"
grep -q 'Berwujud' frontend/src/pages/pelaporan/LaporanInventarisPage.tsx || ko "Tab Berwujud hilang"
ok "Urutan kontrol + tab"

echo "[2] URL cabang= + tab="
grep -q 'useCabangFilter' frontend/src/pages/pelaporan/LaporanInventarisPage.tsx \
  || ko "Hook cabang hilang"
grep -q "p.set('tab'" frontend/src/pages/pelaporan/LaporanInventarisPage.tsx || ko "URL tab hilang"
grep -q 'cabang' frontend/src/api/laporanInventaris.ts || ko "API inventaris tanpa cabang"
ok "URL sync"

echo "[3] Export meta + filename {001|000}"
grep -q 'Cabang:' frontend/src/utils/laporanInventarisExport.ts || ko "Meta Cabang hilang"
grep -q 'laporan-inventaris-\${p}-\${j}-\${c}' \
  frontend/src/utils/laporanInventarisExport.ts \
  || ko "Filename tanpa segmen cabang"
ok "Export meta/filename"

echo "[4] Dimensi home pembuat + kolom mode 000"
grep -q 'showKolomCabang' frontend/src/pages/pelaporan/LaporanInventarisPage.tsx \
  || ko "Kolom Cabang mode 000 hilang"
grep -q 'kodeCabang' frontend/src/api/laporanInventaris.ts || ko "FE tanpa kodeCabang"
grep -q 'creatorHomeBranch\|homeBranch' \
  backend/src/main/java/com/motokredit/laporan/inventaris/repo/LaporanInventarisRepository.java \
  || ko "JPQL tanpa home pembuat"
grep -q 'resolveCreatorHomes' \
  backend/src/main/java/com/motokredit/laporan/inventaris/service/LaporanInventarisService.java \
  || ko "Service tanpa slice home"
ok "Home pembuat + kolom 000"

echo "[5] BE scope ML via LaporanScopeService"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/laporan/inventaris/web/LaporanInventarisController.java \
  || ko "Controller tanpa scope ML"
ok "BE cabang scope"

echo "[6] Scope kosong → pesan §18.2"
grep -q 'emptyMessage' frontend/src/pages/pelaporan/LaporanInventarisPage.tsx \
  || ko "Tanpa pesan scope kosong"
ok "Pesan scope kosong"

echo "[7] Regresi kerangka 15.5"
./scripts/smoke-15.5.sh >/dev/null
ok "smoke-15.5 masih PASS"

echo "== smoke-15.8 PASS =="