#!/usr/bin/env bash
# PHASE 12.4 — Engine tampilan RAK neraca (unit test + compile marker)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

echo "== smoke-12.4 RAK neraca display =="

echo "[1] Unit test no-minus / hide-own / eliminasi"
cd "$(dirname "$0")/../backend"
mvn -q -Dtest=RakNeracaDisplayHelperTest test
ok "RakNeracaDisplayHelperTest PASS"

echo "[2] Kelas helper tersedia"
test -f src/main/java/com/motokredit/accounting/service/RakNeracaDisplayHelper.java \
  || ko "RakNeracaDisplayHelper.java hilang"
ok "Helper siap untuk wiring pixel §19.2 (PHASE 15.5)"

echo "== smoke-12.4 PASS =="
