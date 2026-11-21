#!/usr/bin/env bash
# PHASE 17.1 — HQ scaffold + auth + master perusahaan (HQ §0–§1)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-17.1 Xentrix HQ scaffold + auth + perusahaan =="

echo "[1] Folder monorepo hq/ (Spring + React)"
test -d hq/backend || ko "hq/backend hilang"
test -d hq/frontend || ko "hq/frontend hilang"
test -f hq/backend/pom.xml || ko "hq/backend/pom.xml hilang"
test -f hq/frontend/package.json || ko "hq/frontend/package.json hilang"
grep -q 'xentrix-hq-backend' hq/backend/pom.xml || ko "artifact HQ backend salah"
grep -q 'xentrix-hq-frontend' hq/frontend/package.json || ko "nama frontend HQ salah"
ok "struktur hq/"

echo "[2] DB terpisah + migrasi Flyway HQ"
test -f hq/backend/src/main/resources/db/migration/V1__hq_bootstrap.sql || ko "V1 bootstrap hilang"
test -f hq/backend/src/main/resources/db/migration/V2__hq_users.sql || ko "V2 hq_users hilang"
test -f hq/backend/src/main/resources/db/migration/V3__hq_companies.sql || ko "V3 hq_companies hilang"
grep -q 'xentrix_hq' hq/backend/src/main/resources/application.yml || ko "JDBC belum xentrix_hq"
grep -q 'XENTRIX_HQ_SESSION' hq/backend/src/main/resources/application.yml || ko "cookie session HQ hilang"
grep -q 'phase_17_1' hq/backend/src/main/resources/db/migration/V1__hq_bootstrap.sql || ko "meta phase_17_1 hilang"
grep -q 'CREATE TABLE hq_users' hq/backend/src/main/resources/db/migration/V2__hq_users.sql || ko "hq_users DDL hilang"
grep -q 'CREATE TABLE hq_companies' hq/backend/src/main/resources/db/migration/V3__hq_companies.sql || ko "hq_companies DDL hilang"
ok "DB/Flyway HQ"

echo "[3] Auth terpisah + seed admin"
grep -q 'HqAdminSeed' hq/backend/src/main/java/com/xentrix/hq/service/HqAdminSeed.java || ko "HqAdminSeed hilang"
grep -q 'Admin@123' hq/backend/src/main/java/com/xentrix/hq/service/HqAdminSeed.java || ko "seed password Admin@123 hilang"
grep -q 'DEFAULT_USERNAME = "admin"' hq/backend/src/main/java/com/xentrix/hq/service/HqAdminSeed.java || ko "seed username admin hilang"
grep -q 'hqUserId' hq/backend/src/main/java/com/xentrix/hq/service/HqAuthService.java || ko "session key HQ hilang"
! grep -q 'MOTOSESSION' hq/backend/src/main/resources/application.yml || ko "jangan pakai cookie CORE"
ok "auth HQ"

echo "[4] CRUD perusahaan API + UI"
grep -q 'HqCompanyService' hq/backend/src/main/java/com/xentrix/hq/service/HqCompanyService.java || ko "HqCompanyService hilang"
grep -q '@RequestMapping("/api/companies")' hq/backend/src/main/java/com/xentrix/hq/web/CompanyController.java || ko "CompanyController mapping hilang"
grep -q 'Master perusahaan' hq/frontend/src/App.tsx || ko "UI master perusahaan hilang"
grep -q '/api/companies' hq/frontend/src/App.tsx || ko "UI belum panggil API companies"
grep -q 'Xentrix' hq/frontend/index.html || ko "judul HQ hilang"
ok "CRUD perusahaan"

echo "[5] Unit test + compile"
(cd hq/backend && mvn -q -DskipTests=false test) || ko "mvn test HQ gagal"
ok "mvn test HQ"

echo "[6] Out of scope 17.1 (V1–V3 tanpa lisensi/package)"
! grep -q 'hq_license_issues' hq/backend/src/main/resources/db/migration/V1__hq_bootstrap.sql \
  hq/backend/src/main/resources/db/migration/V2__hq_users.sql \
  hq/backend/src/main/resources/db/migration/V3__hq_companies.sql \
  || ko "license table jangan di V1–V3"
! grep -q 'hq_package_requests' hq/backend/src/main/resources/db/migration/V1__hq_bootstrap.sql \
  hq/backend/src/main/resources/db/migration/V2__hq_users.sql \
  hq/backend/src/main/resources/db/migration/V3__hq_companies.sql \
  || ko "package table jangan di V1–V3"
ok "out of scope terjaga"

echo
echo "PASS smoke-17.1"
