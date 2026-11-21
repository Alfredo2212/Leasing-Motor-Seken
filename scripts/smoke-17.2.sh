#!/usr/bin/env bash
# PHASE 17.2 — HQ issue lisensi CORE/EDGE/BRANCH + audit (HQ §2–§4; §7)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-17.2 HQ license issue + riwayat + export =="

echo "[1] Migrasi hq_license_issues"
test -f hq/backend/src/main/resources/db/migration/V4__hq_license_issues.sql || ko "V4 hilang"
grep -q 'CREATE TABLE hq_license_issues' \
  hq/backend/src/main/resources/db/migration/V4__hq_license_issues.sql || ko "DDL hilang"
grep -q 'phase_17_2' hq/backend/src/main/resources/db/migration/V4__hq_license_issues.sql \
  || ko "meta phase_17_2 hilang"
grep -q "kind IN ('CORE', 'EDGE', 'BRANCH')" \
  hq/backend/src/main/resources/db/migration/V4__hq_license_issues.sql || ko "kind check hilang"
ok "migrasi V4"

echo "[2] Signer v2 + claim kind/seat + jendela 1 jam"
grep -q 'kind' hq/backend/src/main/java/com/xentrix/hq/service/HqLicenseSigner.java \
  || ko "payload kind hilang"
grep -q 'plusHours(1)' hq/backend/src/main/java/com/xentrix/hq/service/HqLicenseSigner.java \
  || ko "jendela 1 jam hilang"
grep -q 'SHA256withRSA' hq/backend/src/main/java/com/xentrix/hq/service/HqLicenseSigner.java \
  || ko "RSA sign hilang"
grep -q 'HQ_LICENSE_PRIVATE_KEY\|licensePrivateKey\|license-private-key' \
  hq/backend/src/main/resources/application.yml || ko "path private key hilang"
ok "signer"

echo "[3] BRANCH seat ketat + dropdown merah/hijau"
grep -q 'buildOptions' hq/backend/src/main/java/com/xentrix/hq/service/HqBranchSeatRules.java \
  || ko "seat rules hilang"
grep -q 'assertSeatAllowed' \
  hq/backend/src/main/java/com/xentrix/hq/service/HqLicenseIssueService.java || ko "gate seat hilang"
grep -q 'seat-chip' hq/frontend/src/App.tsx || ko "UI chip seat hilang"
grep -q 'hijau' hq/frontend/src/App.tsx || ko "warna hijau hilang"
grep -q 'merah' hq/frontend/src/App.tsx || ko "warna merah hilang"
ok "BRANCH seat UI+rules"

echo "[4] API issue + riwayat + export CSV"
grep -q '/issue' hq/backend/src/main/java/com/xentrix/hq/web/LicenseController.java || ko "issue endpoint hilang"
grep -q '/export' hq/backend/src/main/java/com/xentrix/hq/web/LicenseController.java || ko "export hilang"
grep -q '/branch-seats' hq/backend/src/main/java/com/xentrix/hq/web/LicenseController.java \
  || ko "branch-seats hilang"
grep -q 'companyId' hq/backend/src/main/java/com/xentrix/hq/web/dto/HqLicenseIssueRequest.java \
  || ko "wajib perusahaan hilang"
ok "API"

echo "[5] Tidak ada blacklist MVP"
! grep -riq 'blacklist\|revoke' hq/backend/src/main/java/com/xentrix/hq/service/HqLicense*.java \
  || ko "blacklist jangan di MVP"
ok "tanpa blacklist"

echo "[6] Unit tests"
(cd hq/backend && mvn -q test) || ko "mvn test gagal"
ok "mvn test"

echo "[7] CORE verifier kind sudah ada (prasyarat)"
grep -q 'LicenseKind' backend/src/main/java/com/motokredit/license/LicenseTokenVerifier.java \
  || ko "CORE verifier kind hilang"
grep -q 'case BRANCH' backend/src/main/java/com/motokredit/license/service/LicenseService.java \
  || ko "CORE redeem BRANCH hilang"
ok "CORE kind/seat"

echo
echo "PASS smoke-17.2"
echo "Catatan token: copy-paste = raw v2 payload.sig (kind di claim). Prefix string exact tetap parking lot HQ §8."
