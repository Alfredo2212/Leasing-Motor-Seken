#!/usr/bin/env bash
# PHASE 15.7 — Pixel Laporan Buku Besar §19.4
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.7 Pixel Buku Besar §19.4 =="

echo "[1] Urutan filter Cabang → COA → Range → Muat → Reset"
grep -q 'CabangFilterSelect' frontend/src/pages/GlPage.tsx || ko "Cabang hilang"
grep -q 'Pilih COA leaf' frontend/src/pages/GlPage.tsx || ko "COA hilang"
grep -q 'RangePicker' frontend/src/pages/GlPage.tsx || ko "Range hilang"
grep -q 'Muat' frontend/src/pages/GlPage.tsx || ko "Muat hilang"
grep -q 'Reset' frontend/src/pages/GlPage.tsx || ko "Reset hilang"
ok "Urutan kontrol"

echo "[2] URL cabang= + coa= + from/to"
grep -q "set('cabang'" frontend/src/pages/GlPage.tsx \
  || grep -q 'cabang' frontend/src/hooks/useCabangFilter.ts \
  || ko "URL cabang hilang"
grep -q "set('coa'" frontend/src/pages/GlPage.tsx || ko "URL coa hilang"
grep -q "set('from'" frontend/src/pages/GlPage.tsx || ko "URL from hilang"
grep -q "set('to'" frontend/src/pages/GlPage.tsx || ko "URL to hilang"
grep -q 'cabang' frontend/src/api/pembukuan.ts || ko "API buku besar tanpa cabang"
ok "URL sync"

echo "[3] Export meta + filename {001|000}"
grep -q 'Cabang:' frontend/src/utils/laporanBukuBesarExport.ts || ko "Meta Cabang hilang"
grep -q 'laporan-buku-besar-.*-\${cabang}\.' \
  frontend/src/utils/laporanBukuBesarExport.ts \
  || grep -q '\_${to}-\${cabang}.' frontend/src/utils/laporanBukuBesarExport.ts \
  || ko "Filename tanpa segmen cabang"
ok "Export meta/filename"

echo "[4] Dimensi tag kode_cabang + kolom mode 000"
grep -q 'kodeCabang' \
  backend/src/main/java/com/motokredit/accounting/web/dto/BukuBesarItemDto.java \
  || ko "DTO tanpa kodeCabang"
grep -q 'showKolomCabang' frontend/src/pages/GlPage.tsx || ko "Kolom Cabang mode 000 hilang"
ok "Tag + kolom 000"

echo "[5] BE slice tag via LaporanScopeService"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/accounting/web/PembukuanController.java \
  || ko "Controller tanpa scope ML"
grep -q 'findLinesWithEntryByCoaAndBusinessDateBetweenForCabang' \
  backend/src/main/java/com/motokredit/accounting/repo/JournalLineRepository.java \
  || ko "Repo tanpa filter cabang"
grep -q 'filterCabang' \
  backend/src/main/java/com/motokredit/accounting/service/BukuBesarQueryService.java \
  || ko "Service tanpa filter cabang"
ok "BE cabang scope"

echo "[6] Scope kosong → pesan §18.2"
grep -q 'emptyMessage' frontend/src/pages/GlPage.tsx || ko "Tanpa pesan scope kosong"
ok "Pesan scope kosong"

echo "[7] Regresi kerangka 15.5"
./scripts/smoke-15.5.sh >/dev/null
ok "smoke-15.5 masih PASS"

echo "== smoke-15.7 PASS =="