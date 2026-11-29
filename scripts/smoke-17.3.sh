#!/usr/bin/env bash
# PHASE 17.3 — HQ package zip Delta/Full dari arsip (HQ §6)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-17.3 HQ package Delta/Full dari arsip =="

echo "[1] Migrasi hq_package_requests"
test -f hq/backend/src/main/resources/db/migration/V5__hq_package_requests.sql || ko "V5 hilang"
grep -q 'CREATE TABLE hq_package_requests' \
  hq/backend/src/main/resources/db/migration/V5__hq_package_requests.sql || ko "DDL hilang"
grep -q "kind IN ('DELTA', 'FULL')" \
  hq/backend/src/main/resources/db/migration/V5__hq_package_requests.sql || ko "kind check hilang"
grep -q 'phase_17_3' hq/backend/src/main/resources/db/migration/V5__hq_package_requests.sql \
  || ko "meta phase_17_3 hilang"
ok "migrasi V5"

echo "[2] Katalog arsip (bukan git-diff live)"
grep -q 'HqPackageArchiveCatalog' \
  hq/backend/src/main/java/com/xentrix/hq/service/HqPackageArchiveCatalog.java || ko "catalog hilang"
grep -q 'Xentrix-update-' \
  hq/backend/src/main/java/com/xentrix/hq/service/HqPackageArchiveCatalog.java || ko "delta zip pattern hilang"
grep -q 'Xentrix-full-' \
  hq/backend/src/main/java/com/xentrix/hq/service/HqPackageArchiveCatalog.java || ko "full zip pattern hilang"
! grep -rEq 'ProcessBuilder|Runtime\.getRuntime' \
  hq/backend/src/main/java/com/xentrix/hq/service/HqPackage*.java \
  hq/backend/src/main/java/com/xentrix/hq/service/HqZipSupport.java \
  || ko "jangan spawn git/process per request"
ok "katalog arsip"

echo "[3] Zip skip .env + instruksi Full + unduhan Xentrix.zip"
grep -q '\.env' hq/backend/src/main/java/com/xentrix/hq/service/HqZipSupport.java \
  || ko "skip .env hilang"
grep -q 'Xentrix-init.bat' hq/backend/src/main/java/com/xentrix/hq/service/HqPackageService.java \
  || ko "instruksi init hilang"
grep -q 'Xentrix.zip' hq/backend/src/main/java/com/xentrix/hq/service/HqPackageService.java \
  || ko "unduh Full harus Xentrix.zip"
grep -q "filename = \"Xentrix.zip\"" \
  hq/backend/src/main/java/com/xentrix/hq/service/HqPackageService.java \
  || ko "assignment filename Full hilang"
grep -q 'Xentrix-update.bat' hq/backend/src/main/java/com/xentrix/hq/service/HqPackageService.java \
  || ko "arahkan update rutin ke Delta hilang"
ok "full instruction + .env + Xentrix.zip"

echo "[4] API + UI wajib perusahaan"
grep -q '/catalog' hq/backend/src/main/java/com/xentrix/hq/web/PackageController.java || ko "catalog API hilang"
grep -q '/download' hq/backend/src/main/java/com/xentrix/hq/web/PackageController.java || ko "download API hilang"
grep -q 'Perusahaan wajib dipilih' \
  hq/backend/src/main/java/com/xentrix/hq/service/HqPackageService.java || ko "wajib perusahaan hilang"
grep -q "pkgKind" hq/frontend/src/App.tsx || ko "UI package hilang"
grep -q 'DELTA' hq/frontend/src/App.tsx || ko "UI Delta hilang"
grep -q 'FULL' hq/frontend/src/App.tsx || ko "UI Full hilang"
ok "API+UI"

echo "[5] Unit tests"
(cd hq/backend && mvn -q test) || ko "mvn test gagal"
ok "mvn test"

echo "[6] Referensi NOTES / README patches"
test -f releases/patches/NOTES-FOR-CURSOR.md || ko "NOTES hilang"
test -f releases/patches/README.md || ko "README patches hilang"
ok "docs patches"

echo
echo "PASS smoke-17.3"
