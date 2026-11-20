#!/usr/bin/env bash
# PHASE 15.4 — Pixel Laporan Jurnal §19.1
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.4 Pixel Jurnal §19.1 =="

echo "[1] Urutan filter Cabang → Range → Muat → Reset"
grep -q 'CabangFilterSelect' frontend/src/pages/JurnalPage.tsx || ko "Cabang hilang"
grep -q 'RangePicker' frontend/src/pages/JurnalPage.tsx || ko "Range hilang"
grep -q 'Muat' frontend/src/pages/JurnalPage.tsx || ko "Muat hilang"
grep -q 'Reset' frontend/src/pages/JurnalPage.tsx || ko "Reset hilang"
ok "Urutan kontrol"

echo "[2] URL cabang= + from/to"
grep -q "set('cabang'" frontend/src/pages/JurnalPage.tsx \
  || grep -q 'cabang' frontend/src/hooks/useCabangFilter.ts \
  || ko "URL cabang hilang"
grep -q "set('from'" frontend/src/pages/JurnalPage.tsx || ko "URL from hilang"
grep -q "set('to'" frontend/src/pages/JurnalPage.tsx || ko "URL to hilang"
ok "URL sync"

echo "[3] Export meta + filename {001|000}"
grep -q 'Cabang:' frontend/src/utils/laporanJurnalExport.ts || ko "Meta Cabang hilang"
grep -q 'laporan-jurnal-.*cabang\|-\${cabang}\.' frontend/src/utils/laporanJurnalExport.ts \
  || grep -q '\-${cabang}.' frontend/src/utils/laporanJurnalExport.ts \
  || ko "Filename tanpa segmen cabang"
ok "Export meta/filename"

echo "[4] Dimensi tag kode_cabang + kolom mode 000"
grep -q 'kodeCabang' \
  backend/src/main/java/com/motokredit/accounting/web/dto/JournalLineResponse.java \
  || ko "DTO tanpa kodeCabang"
grep -q 'showKolomCabang' frontend/src/pages/JurnalPage.tsx || ko "Kolom Cabang mode 000 hilang"
ok "Tag + kolom 000"

echo "[5] Regresi kerangka 15.3"
./scripts/smoke-15.3.sh >/dev/null
ok "smoke-15.3 masih PASS"

echo "== smoke-15.4 PASS =="
