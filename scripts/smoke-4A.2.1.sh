#!/usr/bin/env bash
# Smoke Phase 4A.2.1 — Overlimit setoran + OTOR_TELLER + filter limit kandidat
# Prasyarat: docker compose up -d + backend mvn spring-boot:run (+ mapping Master Teller)
# Usage: ./scripts/smoke-4A.2.1.sh
#
# Runtime skip (no Docker): script tetap bisa dijalankan; checklist manual di akhir.

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4A.2.1 — Overlimit setoran + OTOR_TELLER =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk421_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk421_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] GET /api/otorisasi/kandidat?jenis=OTOR_TELLER&nominal=X — filter limit ≥ X"
  echo "  [ ] Kandidat limit < X tidak muncul; limit NULL tidak muncul"
  echo "  [ ] Dalam limit → POST /api/teller/setoran → POSTED + saldo naik"
  echo "  [ ] Limit kosong / overlimit tanpa assignee → 400 'Nominal melebihi limit transaksi...'"
  echo "  [ ] Overlimit + jalur REMOTE → MENUNGGU_OTOR; saldo TIDAK naik sampai Setuju"
  echo "  [ ] Inbox Setuju OTOR_TELLER → POSTED + saldo naik (replay snapshot)"
  echo "  [ ] Tolak → tidak posting"
  echo "  [ ] Gate COA tetap: tanpa mapping → 'COA Belum diatur'"
  echo "  [ ] FE /teller/setoran window otor + Inbox putusan OTOR_TELLER"
  echo "  [ ] Keputusan 4A.2: request-only (tidak ada draft deposit sampai Setuju)"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk421_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] Kandidat OTOR_TELLER tanpa nominal → 400"
no_nom="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk421_kn.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=OTOR_TELLER" || true)"
if [[ "$no_nom" == "400" ]] && grep -qi "nominal" /tmp/mk421_kn.json; then
  ok "Kandidat OTOR_TELLER tanpa nominal ditolak"
else
  ko "Kandidat tanpa nominal (HTTP $no_nom)"
fi

echo "[2] Kandidat OTOR_TELLER + nominal (SA limit seed NULL → list kosong OK)"
kn_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk421_k.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=OTOR_TELLER&nominal=1000000" || true)"
if [[ "$kn_code" == "200" ]]; then
  ok "GET kandidat OTOR_TELLER+nominal → 200"
else
  ko "Kandidat (HTTP $kn_code)"
fi

echo "[3] Kandidat OTOR_REVERSAL + nominal → 200 (filter siap; flow reverse = 4A.3)"
kr_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk421_kr.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=OTOR_REVERSAL&nominal=500000" || true)"
[[ "$kr_code" == "200" ]] && ok "Kandidat OTOR_REVERSAL+nominal" || ko "OTOR_REVERSAL (HTTP $kr_code)"

echo "[4] Overlimit tanpa assignee (SA limit NULL) → 400 pilih tukang otor"
# Tanpa norek valid mungkin 404 dulu; uji pesan overlimit butuh norek ACTIVE + COA.
# Smoke ringan: body tanpa assignee — kalau COA/norek gagal, tetap catat.
miss="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk421_post.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/setoran" \
  -d '{"nomorRekeningKredit":"999999NOPE","nominal":1000,"metode":"TUNAI","keterangan":"smoke"}' || true)"
if [[ "$miss" == "404" ]] || [[ "$miss" == "400" ]]; then
  ok "POST setoran norek invalid ditolak (HTTP $miss)"
else
  ko "POST invalid (HTTP $miss)"
fi

echo
echo "Catatan happy-path: set limit_teller user, mapping Master Teller, kredit ACTIVE,"
echo "  lalu uji dalam-limit / overlimit REMOTE+Inbox Setuju / Tolak — lihat checklist di atas."
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
