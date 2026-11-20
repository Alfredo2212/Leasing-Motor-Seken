#!/usr/bin/env bash
# PHASE 14.1 — Hak & Limit per kode_cabang + UI 000 + redeem side-effect
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT/backend"

echo "== smoke-14.1 Hak/Limit × cabang =="

echo "[1] Migrasi V135 ada"
test -f src/main/resources/db/migration/V135__hak_limit_per_cabang.sql \
  || ko "V135__hak_limit_per_cabang.sql hilang"
grep -q 'kode_cabang' src/main/resources/db/migration/V135__hak_limit_per_cabang.sql \
  || ko "V135 tanpa kode_cabang"
grep -q 'CROSS JOIN master_cabang' src/main/resources/db/migration/V135__hak_limit_per_cabang.sql \
  || ko "V135 tanpa backfill CROSS JOIN master_cabang"
ok "V135 migrasi + backfill"

echo "[2] Entity/repo punya dimensi cabang"
grep -q 'kodeCabang' src/main/java/com/motokredit/access/domain/UserHakOtorisasi.java \
  || ko "UserHakOtorisasi tanpa kodeCabang"
grep -q 'UserLimitsId' src/main/java/com/motokredit/access/domain/UserLimits.java \
  || ko "UserLimits belum composite id"
grep -q 'findByUserIdAndKodeCabang' src/main/java/com/motokredit/access/repo/UserHakOtorisasiRepository.java \
  || ko "Hak repo tanpa findByUserIdAndKodeCabang"
ok "Entity/repo dimensi cabang"

echo "[3] HakLimitService: home + 000 + redeem hook"
grep -q 'KODE_KONSOL' src/main/java/com/motokredit/access/service/HakLimitService.java \
  || ko "HakLimitService tanpa KODE_KONSOL"
grep -q 'replaceHakByCabang' src/main/java/com/motokredit/access/service/HakLimitService.java \
  || ko "replaceHakByCabang hilang"
grep -q 'onBranchSlotCreated' src/main/java/com/motokredit/access/service/HakLimitService.java \
  || ko "onBranchSlotCreated hilang"
grep -q 'onBranchSlotCreated' src/main/java/com/motokredit/license/service/LicenseService.java \
  || ko "LicenseService belum wire onBranchSlotCreated"
ok "Service + redeem side-effect"

echo "[4] Kandidat query filter kodeCabang"
grep -q 'h.kodeCabang = :kodeCabang' \
  src/main/java/com/motokredit/auth/repo/UserAccountRepository.java \
  || ko "findKandidatOtorisasiTanpaLimit belum filter kodeCabang"
grep -q 'resolveHomePengaju' \
  src/main/java/com/motokredit/otorisasi/service/OtorisasiKandidatService.java \
  || ko "OtorisasiKandidatService belum resolveHomePengaju"
ok "Kandidat = home pengaju"

echo "[5] FE Setting payload map"
grep -q 'hakByJenis' ../frontend/src/api/users.ts || ko "users.ts tanpa hakByJenis"
grep -q 'limitsByCabang' ../frontend/src/api/users.ts || ko "users.ts tanpa limitsByCabang"
grep -q "KODE_KONSOL\|'000'" ../frontend/src/pages/setting/UserHakPage.tsx \
  || ko "UserHakPage tanpa UI 000"
grep -q "KODE_KONSOL\|'000'" ../frontend/src/pages/setting/UserLimitPage.tsx \
  || ko "UserLimitPage tanpa UI 000"
ok "FE API + UI 000"

echo "[6] Unit test"
mvn -q -Dtest=HakLimitServiceTest,OtorisasiKandidatHomeFilterTest test
ok "HakLimitServiceTest + OtorisasiKandidatHomeFilterTest PASS"

echo "== smoke-14.1 PASS =="
