#!/usr/bin/env bash
# PHASE 15.3 — Kerangka filter UI Cabang §18
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.3 Kerangka filter Cabang §18 =="

echo "[1] API /api/me/laporan-scope"
test -f backend/src/main/java/com/motokredit/access/web/MeLaporanScopeController.java \
  || ko "MeLaporanScopeController hilang"
grep -q 'hasKonsol000\|options\|defaultCabang\|emptyMessage' \
  backend/src/main/java/com/motokredit/access/web/MeLaporanScopeController.java \
  || ko "FilterScopeResponse field kurang"
ok "API me laporan-scope"

echo "[2] Shared FE control + hook"
test -f frontend/src/components/CabangFilterSelect.tsx || ko "CabangFilterSelect hilang"
grep -q '>Cabang<' frontend/src/components/CabangFilterSelect.tsx \
  || grep -q 'Cabang' frontend/src/components/CabangFilterSelect.tsx \
  || ko "Label Cabang hilang"
! grep -qi 'Keseluruhan\|Semua Cabang' frontend/src/components/CabangFilterSelect.tsx \
  || ko "Label dilarang muncul di kontrol"
test -f frontend/src/hooks/useCabangFilter.ts || ko "useCabangFilter hilang"
grep -q "cabang" frontend/src/hooks/useCabangFilter.ts || ko "URL cabang= hilang"
grep -q 'resetCabang\|defaultCabang' frontend/src/hooks/useCabangFilter.ts \
  || ko "Reset/default home hilang"
grep -q 'emptyMessage\|Master Laporan' frontend/src/hooks/useCabangFilter.ts \
  || ko "Pesan scope kosong hilang"
ok "FE kerangka §18"

echo "[3] DoD: 1 laporan (Jurnal) memakai control"
grep -q 'CabangFilterSelect\|useCabangFilter' frontend/src/pages/JurnalPage.tsx \
  || ko "JurnalPage belum pakai kerangka Cabang"
grep -q 'cabangFilter.emptyMessage\|emptyMessage' frontend/src/pages/JurnalPage.tsx \
  || ko "Jurnal tanpa pesan scope kosong"
grep -q 'Reset' frontend/src/pages/JurnalPage.tsx || ko "Jurnal tanpa Reset"
ok "Jurnal memakai control"

echo "[4] BE filter cabang di jurnal"
grep -q 'cabang' backend/src/main/java/com/motokredit/accounting/web/PembukuanController.java \
  || ko "PembukuanController tanpa param cabang"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/accounting/web/PembukuanController.java \
  || ko "Jurnal belum resolve scope ML"
ok "BE jurnal × scope"

echo "[5] Nasabah tetap tanpa Cabang"
! grep -qi 'CabangFilter\|useCabangFilter\|cabang=' \
  frontend/src/pages/pelaporan/LaporanNasabahPage.tsx \
  || ko "LaporanNasabah tidak boleh pakai filter Cabang"
ok "BEBAS nasabah"

echo "[6] Compile/unit terkait"
cd backend && mvn -q -Dtest=LaporanScopeServiceTest test
ok "LaporanScopeServiceTest PASS"

echo "== smoke-15.3 PASS =="
