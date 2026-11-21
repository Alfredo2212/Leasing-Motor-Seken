#!/usr/bin/env bash
# PHASE 16.3 — Smoke terpadu EDGE × Cabang (EDGE §0.0 F; Cabang §11; §19.10; §19.12)
#
# Checklist ditandatangani: scripts/notes/phase-16.3-checklist.md
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-16.3 E2E EDGE × Cabang =="

echo "[0] Checklist notes ada"
test -f scripts/notes/phase-16.3-checklist.md || ko "notes checklist 16.3 hilang"
grep -q 'PHASE 16.3' scripts/notes/phase-16.3-checklist.md || ko "notes tanpa judul 16.3"
ok "notes checklist"

echo "[1] Push user + kehadiran + denah + pool"
grep -q 'enqueuePushUser\|PUSH_USER' \
  backend/src/main/java/com/motokredit/edge/sync/EdgeSyncWorker.java \
  || ko "Push user worker hilang"
grep -q 'enqueuePushKehadiran\|PUSH_KEHADIRAN' \
  backend/src/main/java/com/motokredit/edge/sync/EdgeSyncWorker.java \
  || ko "Push kehadiran worker hilang"
grep -q 'EdgeSyncJobType.DENAH\|DENAH' \
  backend/src/main/java/com/motokredit/edge/sync/EdgeSyncWorker.java \
  || ko "Push denah worker hilang"
grep -q 'enqueueCollectorPool\|COLLECTOR_POOL' \
  backend/src/main/java/com/motokredit/edge/sync/EdgeSyncWorker.java \
  || ko "Push collector pool worker hilang"
grep -q 'getHomeBranch\|home_branch' \
  backend/src/main/java/com/motokredit/edge/sync/EdgePushUserService.java \
  || ko "Push user tanpa home_branch meta"
ok "Push quartet + home_branch"

echo "[2] Absen lintas kantor → laporan filter cabang"
./scripts/smoke-16.1.sh >/dev/null || ko "smoke-16.1 gagal"
./scripts/smoke-15.13.sh >/dev/null || ko "smoke-15.13 (Kehadiran §19.10 + Collector §19.12) gagal"
ok "Absen multi-titik + pixel laporan"

echo "[3] Denah Origin nearest"
./scripts/smoke-16.2.sh >/dev/null || ko "smoke-16.2 gagal"
ok "Denah nearest"

echo "[4] Collector Edge company-wide (bukan filter ML di pool)"
! grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/collector/service/CollectorPoolQuery.java \
  || ko "Collector pool tidak boleh filter ML"
grep -q 'LaporanCollectorCabangSupport\|listCabang' \
  backend/src/main/java/com/motokredit/collector/service/LaporanCollectorService.java \
  || ko "Laporan Collector CORE tanpa dimensi cabang kontrak"
ok "Collector Edge wide / CORE filtered"

echo "[5] Otorisasi Web Edge tetap ada"
test -f edge/backend/src/main/java/com/xentrix/edge/web/OtorisasiController.java \
  || ko "OtorisasiController Edge hilang"
grep -q '/api/otorisasi' edge/backend/src/main/java/com/xentrix/edge/web/OtorisasiController.java \
  || ko "Route otorisasi Edge hilang"
grep -q 'CoreOtorisasiPushController\|/api/core/otorisasi' \
  edge/backend/src/main/java/com/xentrix/edge/web/CoreOtorisasiPushController.java \
  || ko "Core→Edge otor push hilang"
ok "Otor Edge"

echo "[6] Cabang §11 urutan 6–7 + §19.10/§19.12 tercakup"
grep -q 'listPushable' \
  backend/src/main/java/com/motokredit/kehadiran/service/KehadiranPointService.java \
  || ko "§11.6 push all points hilang"
grep -q 'nearestOrigin' \
  backend/src/main/java/com/motokredit/denah/service/DenahLokasiService.java \
  || ko "§11.7 Denah nearest hilang"
grep -q 'matchesTitikAbsen' \
  backend/src/main/java/com/motokredit/laporan/common/LaporanKehadiranCabangSupport.java \
  || ko "§19.10 titik absen hilang"
ok "Cabang §11.6–7 + pixel"

echo "[7] Tandai checklist signed"
grep -q '\[x\]' scripts/notes/phase-16.3-checklist.md || ko "checklist belum ditandatangani"
ok "checklist signed"

echo "== smoke-16.3 PASS (checklist EDGE×Cabang ditandatangani) =="
