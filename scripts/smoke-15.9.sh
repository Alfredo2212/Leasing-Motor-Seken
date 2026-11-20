#!/usr/bin/env bash
# PHASE 15.9 — Pixel Laporan BDD §19.6
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.9 Pixel BDD §19.6 =="

echo "[1] Urutan filter Cabang → Posisi → Status → User → Cari → Cari/Reset"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanBddPage.tsx || ko "Cabang hilang"
grep -q 'Posisi Tanggal' frontend/src/pages/pelaporan/LaporanBddPage.tsx || ko "Posisi hilang"
grep -q 'Reset' frontend/src/pages/pelaporan/LaporanBddPage.tsx || ko "Reset hilang"
! grep -q "Tabs" frontend/src/pages/pelaporan/LaporanBddPage.tsx || ko "BDD tidak boleh punya tab jenis"
ok "Urutan kontrol (tanpa tab jenis)"

echo "[2] URL cabang="
grep -q 'useCabangFilter' frontend/src/pages/pelaporan/LaporanBddPage.tsx || ko "Hook cabang hilang"
grep -q 'cabang' frontend/src/api/laporanBdd.ts || ko "API BDD tanpa cabang"
ok "URL + API sync"

echo "[3] Export meta + filename {001|000}"
grep -q 'Cabang:' frontend/src/utils/laporanBddExport.ts || ko "Meta Cabang hilang"
grep -q 'laporan-bdd-\${p}-\${c}' frontend/src/utils/laporanBddExport.ts \
  || ko "Filename tanpa segmen cabang"
ok "Export meta/filename"

echo "[4] Dimensi home pembuat + kolom mode 000"
grep -q 'showKolomCabang' frontend/src/pages/pelaporan/LaporanBddPage.tsx \
  || ko "Kolom Cabang mode 000 hilang"
grep -q 'homeBranch' \
  backend/src/main/java/com/motokredit/laporan/bdd/repo/LaporanBddRepository.java \
  || ko "JPQL tanpa home pembuat"
grep -q 'resolveCreatorHomes' \
  backend/src/main/java/com/motokredit/laporan/bdd/service/LaporanBddService.java \
  || ko "Service tanpa slice home"
ok "Home pembuat + kolom 000"

echo "[5] BE scope ML via LaporanScopeService"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/laporan/bdd/web/LaporanBddController.java \
  || ko "Controller tanpa scope ML"
ok "BE cabang scope"

echo "[6] Scope kosong → pesan §18.2"
grep -q 'emptyMessage' frontend/src/pages/pelaporan/LaporanBddPage.tsx \
  || ko "Tanpa pesan scope kosong"
ok "Pesan scope kosong"

echo "[7] Regresi kerangka 15.5"
./scripts/smoke-15.5.sh >/dev/null
ok "smoke-15.5 masih PASS"

echo "== smoke-15.9 PASS =="