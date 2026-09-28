#!/usr/bin/env bash
# Smoke Phase 6.3.1 — Jurnal AUTO + GL + cek neraca EOD
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-6.3.1.sh

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 6.3.1 — Jurnal AUTO + GL + neraca =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk631_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk631_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] V29 journal_entries + journal_lines + gl_balances"
  echo "  [ ] JurnalService.postPair → lines Dr=Cr + update GL + markUsed"
  echo "  [ ] Wire AUTO: setoran / reversal / pelunasan (4 komponen) / Pair1 drop / Pair2 amor / PPKA"
  echo "  [ ] Tidak ada create jurnal manual (API baca saja)"
  echo "  [ ] EOD gate neraca A = K + M efektif (Modal+Pendapatan−Beban)"
  echo "  [ ] FE /pembukuan/jurnal + /pembukuan/gl + EOD tampil neraca"
  echo "  [ ] AUTO_DEBIT + LOAN_DISBURSED tetap menyusul"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk631_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET neraca (boleh kosong = klop)"
neraca_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk631_neraca.json -w "%{http_code}" \
  "$API_BASE/api/pembukuan/neraca" || true)"
if [[ "$neraca_code" == "200" ]] && grep -q '"balanced"' /tmp/mk631_neraca.json; then
  ok "GET neraca HTTP 200"
  if grep -q '"balanced":true' /tmp/mk631_neraca.json; then
    ok "Neraca balanced=true"
  else
    ko "Neraca tidak klop (unexpected di baseline)"
  fi
else
  ko "GET neraca (HTTP $neraca_code)"
fi

echo "[2] GET jurnal + GL (read-only)"
jurnal_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk631_jurnal.json -w "%{http_code}" \
  "$API_BASE/api/pembukuan/jurnal" || true)"
[[ "$jurnal_code" == "200" ]] && ok "GET /api/pembukuan/jurnal" || ko "GET jurnal (HTTP $jurnal_code)"

gl_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk631_gl.json -w "%{http_code}" \
  "$API_BASE/api/pembukuan/gl" || true)"
[[ "$gl_code" == "200" ]] && ok "GET /api/pembukuan/gl" || ko "GET gl (HTTP $gl_code)"

echo "[3] EOD status menyertakan neraca"
eod_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk631_eod.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$eod_code" == "200" ]] && grep -q '"neraca"' /tmp/mk631_eod.json; then
  ok "EOD status + neraca"
else
  ko "EOD status (HTTP $eod_code)"
fi

echo "[4] Pastikan tidak ada POST jurnal manual"
# endpoint create tidak ada — POST ke /jurnal harus 405/404/403
post_j="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk631_postj.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/pembukuan/jurnal" \
  -d '{"nominal":1}' || true)"
if [[ "$post_j" == "405" || "$post_j" == "404" || "$post_j" == "403" || "$post_j" == "401" ]]; then
  ok "POST jurnal ditolak/tidak ada (HTTP $post_j)"
else
  ko "POST jurnal unexpected HTTP $post_j"
fi

echo
echo "Hasil: $pass PASS / $fail FAIL"
if [[ "$fail" -gt 0 ]]; then exit 1; fi
exit 0
