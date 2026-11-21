#!/usr/bin/env bash
# PHASE 16.1 — Sync Kehadiran multi-cabang (EDGE §2.14; Cabang §7)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-16.1 Kehadiran multi-titik + Absensi any-office =="

echo "[1] Migrasi V139 seed + sync nonaktif"
test -f backend/src/main/resources/db/migration/V139__kehadiran_multi_cabang.sql \
  || ko "V139__kehadiran_multi_cabang.sql hilang"
grep -q 'phase_16_1_kehadiran_multi_cabang' \
  backend/src/main/resources/db/migration/V139__kehadiran_multi_cabang.sql \
  || ko "V139 tanpa app_meta phase_16_1"
grep -q 'master_cabang' backend/src/main/resources/db/migration/V139__kehadiran_multi_cabang.sql \
  || ko "V139 tanpa seed dari master_cabang"
grep -q 'aktif = FALSE' backend/src/main/resources/db/migration/V139__kehadiran_multi_cabang.sql \
  || ko "V139 tanpa sync nonaktif"
ok "V139 migrasi"

echo "[2] CORE API multi-cabang (bukan hanya /default)"
grep -q 'PathVariable String kodeCabang' \
  backend/src/main/java/com/motokredit/kehadiran/web/KehadiranPointController.java \
  || ko "Controller tanpa GET/PUT per kode"
grep -q 'kodeCabang:\[0-9\]' \
  backend/src/main/java/com/motokredit/kehadiran/web/KehadiranPointController.java \
  || ko "Controller tanpa path pattern 3 digit"
grep -q 'listPushable' \
  backend/src/main/java/com/motokredit/kehadiran/service/KehadiranPointService.java \
  || ko "listPushable hilang"
grep -q 'masterCabangService.listAll' \
  backend/src/main/java/com/motokredit/kehadiran/service/KehadiranPointService.java \
  || ko "listPushable belum join master_cabang"
grep -q 'onBranchSlotCreated' \
  backend/src/main/java/com/motokredit/kehadiran/service/KehadiranPointService.java \
  || ko "onBranchSlotCreated kehadiran hilang"
grep -q 'onCabangAktifChanged' \
  backend/src/main/java/com/motokredit/kehadiran/service/KehadiranPointService.java \
  || ko "onCabangAktifChanged hilang"
ok "CORE service + API"

echo "[3] Hook Master Cabang → Kehadiran"
grep -q 'notifyKehadiranSlotCreated\|onBranchSlotCreated' \
  backend/src/main/java/com/motokredit/cabang/service/MasterCabangService.java \
  || ko "createInactiveSlot belum seed kehadiran"
grep -q 'notifyKehadiranAktifChanged\|onCabangAktifChanged' \
  backend/src/main/java/com/motokredit/cabang/service/MasterCabangService.java \
  || ko "applyAktif belum sync kehadiran"
ok "Hook cabang"

echo "[4] FE dropdown hanya cabang aktif"
grep -q 'listMasterCabang' frontend/src/pages/master/KehadiranPage.tsx \
  || ko "KehadiranPage tanpa listMasterCabang"
grep -q 'c.aktif' frontend/src/pages/master/KehadiranPage.tsx \
  || ko "KehadiranPage belum filter cabang aktif"
grep -q 'getKehadiranPoint\|updateKehadiranPoint' frontend/src/api/kehadiran.ts \
  || ko "API FE belum per-kode"
! grep -q 'MVP satu titik' frontend/src/pages/master/KehadiranPage.tsx \
  || ko "Copy MVP satu titik masih ada"
ok "FE multi-cabang"

echo "[5] Edge any-office match + home_branch meta-only"
grep -q 'matchPoint' edge/backend/src/main/java/com/xentrix/edge/service/EdgeAbsensiService.java \
  || ko "EdgeAbsensiService.matchPoint hilang"
grep -q 'compareTo' edge/backend/src/main/java/com/xentrix/edge/service/EdgeAbsensiService.java \
  || ko "Tie-break kode kecil hilang"
! grep -q 'homeBranch\|home_branch\|getHomeBranch' \
  edge/backend/src/main/java/com/xentrix/edge/service/EdgeAbsensiService.java \
  || ko "Absensi tidak boleh membatasi lewat home_branch"
ok "Edge match + home meta-only"

echo "[6] Unit test CORE + Edge"
cd "$ROOT/backend"
mvn -q -Dtest=KehadiranPointServiceTest,KehadiranComplianceTest test
ok "CORE unit PASS"
cd "$ROOT/edge/backend"
mvn -q -Dtest=EdgeAbsensiMatchTest test
ok "Edge match unit PASS"

echo "== smoke-16.1 PASS =="
