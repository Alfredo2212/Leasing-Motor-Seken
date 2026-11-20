#!/usr/bin/env bash
# PHASE 15.12 — Pixel list operasional §19.9
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.12 Pixel list Kredit/Dropping/Agunan §19.9 =="

echo "[1] FE filter Cabang + Reset + useCabangFilter"
grep -q 'CabangFilterSelect' frontend/src/pages/KreditPage.tsx || ko "Kredit tanpa Cabang"
grep -q 'useCabangFilter' frontend/src/pages/KreditPage.tsx || ko "Kredit tanpa hook"
grep -q 'Reset' frontend/src/pages/KreditPage.tsx || ko "Kredit tanpa Reset"
grep -q 'CabangFilterSelect' frontend/src/pages/DroppingPage.tsx || ko "Dropping tanpa Cabang"
grep -q 'CabangFilterSelect' frontend/src/pages/AgunanPage.tsx || ko "Agunan tanpa Cabang"
ok "Kontrol filter §19.0"

echo "[2] URL cabang= + API param"
grep -q 'cabang' frontend/src/api/kredit.ts || ko "API kredit tanpa cabang"
grep -q 'cabang' frontend/src/api/agunan.ts || ko "API agunan tanpa cabang"
grep -q "cabang" frontend/src/hooks/useCabangFilter.ts || ko "Hook URL cabang"
ok "URL sync"

echo "[3] Non-home view-only + kolom 000 + home-only aksi"
grep -q 'canMutateRow' frontend/src/pages/KreditPage.tsx || ko "Kredit tanpa canMutateRow"
grep -q 'showKolomCabang' frontend/src/pages/KreditPage.tsx || ko "Kredit tanpa kolom 000"
grep -q 'canMutateRow' frontend/src/pages/DroppingPage.tsx || ko "Dropping tanpa canMutateRow"
grep -q 'canMutateRow' frontend/src/pages/AgunanPage.tsx || ko "Agunan tanpa canMutateRow"
grep -q 'homeBranch' frontend/src/api/laporanScope.ts || ko "homeBranch API hilang"
ok "View-only / 000"

echo "[4] BE scope ML + dimensi + gate mutasi"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/loan/web/LoanContractController.java \
  || ko "Kredit controller tanpa scope ML"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/agunan/web/AgunanController.java \
  || ko "Agunan controller tanpa scope ML"
grep -q 'OperasionalListCabangSupport' \
  backend/src/main/java/com/motokredit/access/service/OperasionalListCabangSupport.java \
  || ko "Helper operasional hilang"
grep -q 'assertMutasiHome' \
  backend/src/main/java/com/motokredit/access/service/OperasionalListCabangSupport.java \
  || ko "Gate mutasi hilang"
grep -q 'created_by_user_id' \
  backend/src/main/resources/db/migration/V138__loan_contract_created_by.sql \
  || ko "Migrasi created_by hilang"
grep -q 'listCabang' \
  backend/src/main/java/com/motokredit/loan/web/dto/LoanContractListItemResponse.java \
  || ko "DTO kredit tanpa listCabang"
ok "BE cabang + home cap"

echo "[5] Collection → /pelaporan/angsuran"
grep -q 'path="/collection"' frontend/src/App.tsx || ko "Route /collection hilang"
grep -q 'pelaporan/angsuran' frontend/src/App.tsx || ko "Redirect angsuran hilang"
ok "Collection redirect"

echo "[6] Scope kosong → pesan §18.2"
grep -q 'emptyMessage' frontend/src/pages/KreditPage.tsx || ko "Kredit tanpa pesan scope kosong"
ok "Pesan scope kosong"

echo "[7] Regresi kerangka 15.3"
./scripts/smoke-15.3.sh >/dev/null
ok "smoke-15.3 masih PASS"

echo "== smoke-15.12 PASS =="