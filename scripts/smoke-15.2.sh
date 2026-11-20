#!/usr/bin/env bash
# PHASE 15.2 — Master Laporan scope TERBATAS/BEBAS (Cabang §17)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT/backend"

echo "== smoke-15.2 Master Laporan scope =="

echo "[1] Migrasi V136 + backfill HOME/SA"
test -f src/main/resources/db/migration/V136__user_laporan_scope.sql \
  || ko "V136__user_laporan_scope.sql hilang"
grep -q 'user_laporan_scope' src/main/resources/db/migration/V136__user_laporan_scope.sql \
  || ko "V136 tanpa tabel user_laporan_scope"
grep -q 'home_branch' src/main/resources/db/migration/V136__user_laporan_scope.sql \
  || ko "V136 tanpa backfill HOME"
grep -q 'is_sa' src/main/resources/db/migration/V136__user_laporan_scope.sql \
  || ko "V136 tanpa backfill SA"
ok "V136 migrasi + backfill"

echo "[2] Menu MASTER_LAPORAN SA-only"
grep -q 'MASTER_LAPORAN' src/main/java/com/motokredit/access/MenuCodes.java \
  || ko "MenuCodes tanpa MASTER_LAPORAN"
grep -q 'SA_ONLY' src/main/java/com/motokredit/access/MenuCodes.java \
  || ko "MenuCodes tanpa SA_ONLY"
grep -q 'isSaOnly' src/main/java/com/motokredit/access/service/MenuAccessService.java \
  || ko "MenuAccessService belum izinkan SA_ONLY"
grep -q 'Master Laporan' src/main/java/com/motokredit/access/MenuLabels.java \
  || ko "MenuLabels tanpa Master Laporan"
ok "Menu SA-only"

echo "[3] Scope service + TERBATAS/BEBAS keys"
grep -q 'resolveScope' src/main/java/com/motokredit/access/service/LaporanScopeService.java \
  || ko "LaporanScopeService.resolveScope hilang"
grep -q 'hasKonsol000' src/main/java/com/motokredit/access/service/LaporanScopeService.java \
  || ko "hasKonsol000 hilang"
grep -q 'onBranchSlotCreated' src/main/java/com/motokredit/access/service/LaporanScopeService.java \
  || ko "onBranchSlotCreated ML hilang"
grep -q 'onUserCreated' src/main/java/com/motokredit/access/service/LaporanScopeService.java \
  || ko "onUserCreated ML hilang"
grep -q 'MSG_SCOPE_KOSONG' src/main/java/com/motokredit/access/LaporanScopeKeys.java \
  || ko "pesan scope kosong hilang"
grep -q 'LAPORAN_NASABAH' src/main/java/com/motokredit/access/LaporanScopeKeys.java \
  || ko "BEBAS LAPORAN_NASABAH hilang"
grep -q 'LAPORAN_COLLECTOR' src/main/java/com/motokredit/access/LaporanScopeKeys.java \
  || ko "TERBATAS Collector hilang"
ok "Resolver + keys"

echo "[4] Wire create-user + redeem BRANCH"
grep -q 'laporanScopeService.onUserCreated' \
  src/main/java/com/motokredit/access/service/UserAdminService.java \
  || ko "createUser belum seed scope HOME"
grep -q 'laporanScopeService.onBranchSlotCreated' \
  src/main/java/com/motokredit/license/service/LicenseService.java \
  || ko "LicenseService belum wire ML redeem"
ok "Side-effect user + redeem"

echo "[5] API + FE Master Laporan"
test -f src/main/java/com/motokredit/access/web/MasterLaporanController.java \
  || ko "MasterLaporanController hilang"
grep -q 'Hanya Super Admin' \
  src/main/java/com/motokredit/access/web/MasterLaporanController.java \
  || ko "API tanpa gate SA"
test -f ../frontend/src/pages/master/MasterLaporanListPage.tsx \
  || ko "MasterLaporanListPage hilang"
test -f ../frontend/src/pages/master/MasterLaporanScopePage.tsx \
  || ko "MasterLaporanScopePage hilang"
grep -q "KODE_KONSOL\|'000'" ../frontend/src/pages/master/MasterLaporanScopePage.tsx \
  || ko "Scope UI tanpa pola 000"
grep -q "master/laporan" ../frontend/src/App.tsx || ko "Route /master/laporan hilang"
grep -q "MASTER_LAPORAN" ../frontend/src/access/menuCatalog.ts \
  || ko "menuCatalog tanpa MASTER_LAPORAN"
grep -q "Master Laporan" ../frontend/src/layout/AppShell.tsx \
  || ko "AppShell tanpa Master Laporan"
ok "API + FE"

echo "[6] Nasabah tetap BEBAS (regresi 15.1)"
! grep -qi 'cabang\|Cabang' ../frontend/src/pages/pelaporan/LaporanNasabahPage.tsx \
  || ko "LaporanNasabahPage punya Cabang (dilarang BEBAS)"
ok "Laporan Nasabah BEBAS"

echo "[7] Unit test"
mvn -q -Dtest=LaporanScopeServiceTest test
ok "LaporanScopeServiceTest PASS"

echo "== smoke-15.2 PASS =="
