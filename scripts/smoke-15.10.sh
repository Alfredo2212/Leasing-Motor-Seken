#!/usr/bin/env bash
# PHASE 15.10 — Pixel Rincian ABA §19.7
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.10 Pixel Rincian ABA §19.7 =="

echo "[1] Urutan filter Cabang → Status → … → Reset"
grep -q 'CabangFilterSelect' frontend/src/pages/pembukuan/RincianAbaPage.tsx || ko "Cabang hilang"
grep -q 'Status: Semua' frontend/src/pages/pembukuan/RincianAbaPage.tsx || ko "Status hilang"
grep -q 'Muat ulang' frontend/src/pages/pembukuan/RincianAbaPage.tsx || ko "Muat ulang hilang"
grep -q 'Reset' frontend/src/pages/pembukuan/RincianAbaPage.tsx || ko "Reset hilang"
grep -q 'useCabangFilter' frontend/src/pages/pembukuan/RincianAbaPage.tsx || ko "Hook cabang hilang"
ok "Urutan kontrol"

echo "[2] URL cabang= + tab= (cabang via useCabangFilter)"
grep -q "cabang" frontend/src/hooks/useCabangFilter.ts || ko "URL cabang hilang"
grep -q "nextParams.set('tab'" frontend/src/pages/pembukuan/RincianAbaPage.tsx \
  || grep -q "set('tab'" frontend/src/pages/pembukuan/RincianAbaPage.tsx \
  || ko "URL tab hilang"
grep -q 'cabang' frontend/src/api/rincianAba.ts || ko "API tanpa cabang"
ok "URL sync"

echo "[3] Export meta + filename rincian-aba-…-{001|000}"
grep -q 'Cabang:' frontend/src/utils/rincianAbaExport.ts || ko "Meta Cabang hilang"
grep -q 'rincian-aba-\${jenis}-\${cab}' frontend/src/utils/rincianAbaExport.ts \
  || grep -q 'rincian-aba-' frontend/src/utils/rincianAbaExport.ts \
  || ko "Filename pola hilang"
ok "Export meta/filename"

echo "[4] Non-home view-only + kolom Cabang selalu + aksi home-only"
grep -q 'canMutateRow' frontend/src/pages/pembukuan/RincianAbaPage.tsx || ko "canMutateRow hilang"
grep -q 'showKolomCabang' frontend/src/pages/pembukuan/RincianAbaPage.tsx || ko "showKolomCabang hilang"
grep -q 'const showKolomCabang = true' frontend/src/pages/pembukuan/RincianAbaPage.tsx \
  || ko "Kolom Cabang belum selalu tampil"
grep -q 'homeBranch' frontend/src/api/laporanScope.ts || ko "homeBranch UI hilang"
ok "View-only / kolom Cabang / home-only aksi"

echo "[5] BE scope ML + kode_cabang kartu (cap Debet) + gate mutasi"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/pembukuan/rincianaba/web/RincianAbaController.java \
  || ko "Controller tanpa scope ML"
grep -q 'kode_cabang' backend/src/main/resources/db/migration/V137__rincian_aba_kode_cabang.sql \
  || ko "Migrasi kode_cabang hilang"
grep -q 'sliceCabang' \
  backend/src/main/java/com/motokredit/pembukuan/rincianaba/service/RincianAbaService.java \
  || ko "Service tanpa slice cabang"
grep -q 'requireKodeCabangCapFromLine' \
  backend/src/main/java/com/motokredit/pembukuan/rincianaba/service/RincianAbaService.java \
  || ko "Cap dari baris Debet hilang"
grep -q 'assertMutasiHome' \
  backend/src/main/java/com/motokredit/pembukuan/rincianaba/service/RincianAbaService.java \
  || ko "Gate mutasi non-home hilang"
grep -q 'kodeCabang' \
  backend/src/main/java/com/motokredit/pembukuan/rincianaba/web/dto/RincianAbaRowResponse.java \
  || ko "DTO tanpa kodeCabang"
ok "BE cabang + cap Debet"

echo "[6] Scope kosong → pesan §18.2"
grep -q 'emptyMessage' frontend/src/pages/pembukuan/RincianAbaPage.tsx || ko "Pesan scope kosong hilang"
ok "Pesan scope kosong"

echo "[7] Regresi kerangka 15.3"
./scripts/smoke-15.3.sh >/dev/null
ok "smoke-15.3 masih PASS"

echo "== smoke-15.10 PASS =="