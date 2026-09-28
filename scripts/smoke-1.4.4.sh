#!/usr/bin/env bash
# Smoke Phase 1.4.4 — COA 5 root + pintu Master Teller / Master Kredit (live pull-forward)
# Prasyarat: docker compose up -d; backend mvn spring-boot:run
# Usage: chmod +x scripts/smoke-1.4.4.sh && ./scripts/smoke-1.4.4.sh
# Catatan: stub "Module 6" diganti endpoint live (4A.1.2 / 6.2.x).

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0
SKIP_DOCKER=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 1.4.4 — COA + Master Teller/Kredit =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health"
health="$(curl -sS -o /tmp/mk144_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk144_health.json; then
  ok "health UP"
else
  ko "health (HTTP $health)"
fi

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk144_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then ok "login SA"; else ko "login ($login_code)"; fi

echo "[2] GET /api/master/coa — 5 root"
coa="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk144_coa.json -w "%{http_code}" \
  "$API_BASE/api/master/coa" || true)"
if [[ "$coa" == "200" ]] \
  && grep -q '"kode":"100000"' /tmp/mk144_coa.json \
  && grep -q '"kode":"200000"' /tmp/mk144_coa.json \
  && grep -q '"kode":"300000"' /tmp/mk144_coa.json \
  && grep -q '"kode":"400000"' /tmp/mk144_coa.json \
  && grep -q '"kode":"500000"' /tmp/mk144_coa.json \
  && grep -q '"nama":"ASET"' /tmp/mk144_coa.json \
  && grep -q '"nama":"BEBAN"' /tmp/mk144_coa.json; then
  ok "5 root COA terbaca"
else
  ko "GET coa (HTTP $coa) $(cat /tmp/mk144_coa.json 2>/dev/null || true)"
fi

echo "[3] DELETE root ditolak"
root_id="$(grep -o '"id":[0-9]*' /tmp/mk144_coa.json | head -1 | cut -d: -f2 || true)"
del="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk144_del.json -w "%{http_code}" \
  -X DELETE "$API_BASE/api/master/coa/${root_id:-0}" || true)"
if [[ "$del" == "400" ]] && grep -qi 'tidak dapat dihapus\|terkunci' /tmp/mk144_del.json; then
  ok "DELETE root ditolak"
else
  ko "DELETE root (HTTP $del) $(cat /tmp/mk144_del.json 2>/dev/null || true)"
fi

echo "[4] PUT ubah nama root ditolak"
put="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk144_put.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/coa/${root_id:-0}" \
  -d '{"nama":"HARTA","keterangan":"coba ubah"}' || true)"
if [[ "$put" == "400" ]] && grep -qi 'Nama root\|terkunci' /tmp/mk144_put.json; then
  ok "PUT nama root ditolak"
else
  ko "PUT nama root (HTTP $put) $(cat /tmp/mk144_put.json 2>/dev/null || true)"
fi

echo "[5] Master Teller / Master Kredit (live)"
teller="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk144_teller.json -w "%{http_code}" \
  "$API_BASE/api/master/teller/users" || true)"
jenis="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk144_jenis.json -w "%{http_code}" \
  "$API_BASE/api/master/kredit/jenis-biaya" || true)"
kredit="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk144_kredit.json -w "%{http_code}" \
  "$API_BASE/api/master/kredit-mapping" || true)"
if [[ "$teller" == "200" ]] && grep -q '"username"' /tmp/mk144_teller.json; then
  ok "GET /api/master/teller/users"
else
  ko "Master Teller users (HTTP $teller)"
fi
if [[ "$jenis" == "200" ]]; then
  ok "GET /api/master/kredit/jenis-biaya"
else
  ko "Master Kredit jenis-biaya (HTTP $jenis)"
fi
if [[ "$kredit" == "200" ]] && grep -q '"status":"OK"' /tmp/mk144_kredit.json; then
  ok "alias /api/master/kredit-mapping status OK"
else
  ko "kredit-mapping alias (HTTP $kredit)"
fi

echo "[6] Flyway V8 / seed DB (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='8' AND success;" 2>/dev/null || true
  )"
  cnt="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT COUNT(*) FROM chart_of_accounts WHERE level=1 AND is_root_locked;" 2>/dev/null || true
  )"
  codes="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT string_agg(kode, ',' ORDER BY kode) FROM chart_of_accounts WHERE level=1;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "8" ]] && [[ "${cnt:-0}" -eq 5 ]] \
    && [[ "$codes" == "100000,200000,300000,400000,500000" ]]; then
    ok "Flyway V8 + 5 root kode tepat di DB"
  else
    ko "Flyway/seed (fly='$fly_out' cnt='$cnt' codes='$codes')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
  SKIP_DOCKER=1
fi

echo
echo "Checklist manual UI 1.4.4:"
echo "  [ ] Master → Chart of Account: tabel 5 root"
echo "  [ ] Master → Master Teller: list user + mapping 6 baris"
echo "  [ ] Master → Master Kredit: jenis biaya + mapping PPKA"
echo "  [ ] Pembukuan → COA redirect ke /master/coa (opsional)"
echo
echo "== Ringkasan Smoke 1.4.4: PASS=$pass FAIL=$fail SKIP_DOCKER=$SKIP_DOCKER =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
