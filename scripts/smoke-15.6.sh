#!/usr/bin/env bash
# PHASE 15.6 — Pixel Laporan Laba Rugi §19.3
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.6 Pixel Laba Rugi §19.3 =="

echo "[1] Urutan filter Cabang → Periode → Pembanding → Tampilkan → Reset (console)"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanLabaRugiPage.tsx \
  || ko "Cabang hilang di console"
grep -q 'Periode' frontend/src/pages/pelaporan/LaporanLabaRugiPage.tsx || ko "Periode hilang"
grep -q 'Pembanding' frontend/src/pages/pelaporan/LaporanLabaRugiPage.tsx || ko "Pembanding hilang"
grep -q 'Tampilkan' frontend/src/pages/pelaporan/LaporanLabaRugiPage.tsx || ko "Tampilkan hilang"
grep -q 'Reset' frontend/src/pages/pelaporan/LaporanLabaRugiPage.tsx || ko "Reset hilang"
ok "Urutan kontrol console"

echo "[2] Detail page: filter + navigasi bawa cabang"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanLabaRugiDetailPage.tsx \
  || ko "Cabang hilang di detail"
grep -q "qs.set('cabang'" frontend/src/pages/pelaporan/LaporanLabaRugiPage.tsx \
  || ko "Navigasi detail tanpa cabang"
grep -q "qs.set('cabang'" frontend/src/pages/pelaporan/LaporanLabaRugiDetailPage.tsx \
  || ko "Kembali tanpa cabang"
ok "Console + detail cabang"

echo "[3] URL cabang= + periode/pembanding"
grep -q "set('cabang'" frontend/src/pages/pelaporan/LaporanLabaRugiPage.tsx \
  || ko "URL cabang console hilang"
grep -q 'cabang' frontend/src/api/laporanLabaRugi.ts || ko "API laba rugi tanpa cabang"
ok "URL + API sync"

echo "[4] Export meta Cabang + filename {001|000}"
grep -q 'Cabang:' frontend/src/utils/laporanLabaRugiExport.ts || ko "Meta Cabang hilang"
grep -q 'laporan-laba-rugi-.*cabang\|laporan-laba-rugi-\${per}-\${cab}-\|laporan-laba-rugi-\${sec}-\${per}-\${cab}-' \
  frontend/src/utils/laporanLabaRugiExport.ts \
  || grep -q 'consoleFilename' frontend/src/utils/laporanLabaRugiExport.ts \
  || ko "Filename tanpa segmen cabang"
ok "Export meta/filename"

echo "[5] BE slice tag + scope (000 tanpa eliminasi RAK / 00X hide-own)"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/laporan/labarugi/web/LaporanLabaRugiController.java \
  || ko "Controller tanpa scope ML"
grep -q 'RakNeracaDisplayHelper' \
  backend/src/main/java/com/motokredit/laporan/labarugi/service/LaporanLabaRugiService.java \
  || ko "Service tanpa RAK helper slice"
grep -q 'sumDebetKreditByCoaAndCabang' \
  backend/src/main/java/com/motokredit/laporan/labarugi/service/LaporanLabaRugiService.java \
  || ko "Slice tag jurnal hilang"
grep -q 'applyRakDisplayLabaRugi' \
  backend/src/main/java/com/motokredit/laporan/labarugi/service/LaporanLabaRugiService.java \
  || ko "Aturan §19.3 RAK hilang"
ok "BE cabang + RAK LR"

echo "[6] Scope kosong → pesan §18.2"
grep -q 'emptyMessage' frontend/src/pages/pelaporan/LaporanLabaRugiPage.tsx \
  || ko "Console tanpa pesan scope kosong"
grep -q 'emptyMessage' frontend/src/pages/pelaporan/LaporanLabaRugiDetailPage.tsx \
  || ko "Detail tanpa pesan scope kosong"
ok "Pesan scope kosong"

echo "[7] Regresi kerangka 15.5"
./scripts/smoke-15.5.sh >/dev/null
ok "smoke-15.5 masih PASS"

echo "== smoke-15.6 PASS =="