#!/usr/bin/env bash
# PHASE 15.5 — Pixel Laporan Neraca §19.2
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.5 Pixel Neraca §19.2 =="

echo "[1] Urutan filter Cabang → Periode → Pembanding → Tampilkan → Reset (console)"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanNeracaPage.tsx \
  || ko "Cabang hilang di console"
grep -q 'Periode' frontend/src/pages/pelaporan/LaporanNeracaPage.tsx || ko "Periode hilang"
grep -q 'Pembanding' frontend/src/pages/pelaporan/LaporanNeracaPage.tsx || ko "Pembanding hilang"
grep -q 'Tampilkan' frontend/src/pages/pelaporan/LaporanNeracaPage.tsx || ko "Tampilkan hilang"
grep -q 'Reset' frontend/src/pages/pelaporan/LaporanNeracaPage.tsx || ko "Reset hilang"
ok "Urutan kontrol console"

echo "[2] Detail page: filter + navigasi bawa cabang"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanNeracaDetailPage.tsx \
  || ko "Cabang hilang di detail"
grep -q "qs.set('cabang'" frontend/src/pages/pelaporan/LaporanNeracaPage.tsx \
  || ko "Navigasi detail tanpa cabang"
grep -q "qs.set('cabang'" frontend/src/pages/pelaporan/LaporanNeracaDetailPage.tsx \
  || ko "Kembali tanpa cabang"
ok "Console + detail cabang"

echo "[3] URL cabang= + periode/pembanding"
grep -q "set('cabang'" frontend/src/pages/pelaporan/LaporanNeracaPage.tsx \
  || ko "URL cabang console hilang"
grep -q 'cabang' frontend/src/api/laporanNeraca.ts || ko "API neraca tanpa cabang"
ok "URL + API sync"

echo "[4] Export meta Cabang + filename {001|000}"
grep -q 'Cabang:' frontend/src/utils/laporanNeracaExport.ts || ko "Meta Cabang hilang"
grep -q 'laporan-neraca-.*cabang\|laporan-neraca-\${per}-\${cab}-' \
  frontend/src/utils/laporanNeracaExport.ts \
  || grep -q '\${per}-\${cab}-\${tgl}' frontend/src/utils/laporanNeracaExport.ts \
  || ko "Filename tanpa segmen cabang"
ok "Export meta/filename"

echo "[5] BE slice tag + RakNeracaDisplayHelper (000 eliminasi / 00X hide-own)"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/laporan/neraca/web/LaporanNeracaController.java \
  || ko "Controller tanpa scope ML"
grep -q 'RakNeracaDisplayHelper' \
  backend/src/main/java/com/motokredit/laporan/neraca/service/LaporanNeracaService.java \
  || ko "Service tanpa RAK helper"
grep -q 'sumDebetKreditByCoaAndCabang' \
  backend/src/main/java/com/motokredit/laporan/neraca/service/LaporanNeracaService.java \
  || ko "Slice tag jurnal hilang"
ok "BE cabang + RAK"

echo "[6] Scope kosong → pesan §18.2"
grep -q 'emptyMessage' frontend/src/pages/pelaporan/LaporanNeracaPage.tsx \
  || ko "Console tanpa pesan scope kosong"
grep -q 'emptyMessage' frontend/src/pages/pelaporan/LaporanNeracaDetailPage.tsx \
  || ko "Detail tanpa pesan scope kosong"
ok "Pesan scope kosong"

echo "[7] Regresi kerangka 15.4"
./scripts/smoke-15.4.sh >/dev/null
ok "smoke-15.4 masih PASS"

echo "== smoke-15.5 PASS =="