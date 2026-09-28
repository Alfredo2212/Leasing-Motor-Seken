#!/usr/bin/env bash
# Smoke Phase 4A.4 — Pelunasan dipercepat + OTOR_PELUNASAN_DIPERCEPAT + bukti teller_early_payoffs
# Prasyarat: docker compose up -d + backend mvn spring-boot:run (+ mapping Master Teller pelunasan 4 pair)
# Usage: ./scripts/smoke-4A.4.sh  (atau smoke-4A.4.1.sh)

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4A.4 — Pelunasan dipercepat =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk44_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk44_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] GET /api/teller/pelunasan/preview?norek= — ACTIVE + jadwal + hitung mode Master + penalty default"
  echo "  [ ] Override penaltyPct → total & penalty berubah (half-up Rupiah)"
  echo "  [ ] Mode 3: n=max(0,tgl−jto−1), N=jto_berikut−jto; contoh 15→26 = n=10"
  echo "  [ ] saldo_titipan < total → POST ditolak SEBELUM otor (pesan Saldo titipan tidak mencukupi...)"
  echo "  [ ] Tanpa assignee → 400 'Pelunasan dipercepat selalu wajib otor...'"
  echo "  [ ] Gate COA: tanpa 4 pair PELUNASAN_* → 'COA Belum diatur'"
  echo "  [ ] REMOTE → teller_early_payoffs MENUNGGU_OTOR + OTOR_PELUNASAN_DIPERCEPAT; saldo BELUM potong"
  echo "  [ ] Inbox Setuju → potong titipan + saldo_berjalan=0 + semua baris PAID + kontrak PAID_OFF + saldo_ppka_tercatat=0"
  echo "  [ ] Setoran/reversal setelah PAID_OFF → 'Kredit sudah lunas'"
  echo "  [ ] Tolak → bukti DITOLAK; Revisi → REVISI (boleh ajukan ulang)"
  echo "  [ ] FE /teller/pelunasan lookup + breakdown + Lunaskan + window otor"
  echo "  [ ] Keputusan: sisa amor SKIP sampai 4B/6; jurnal AUTO pelunasan/PPKA = Module 6"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk44_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] Preview tanpa norek → 400/404"
prev_bad="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk44_prev_bad.json -w "%{http_code}" \
  "$API_BASE/api/teller/pelunasan/preview?norek=" || true)"
if [[ "$prev_bad" == "400" ]] || [[ "$prev_bad" == "404" ]]; then
  ok "Preview norek kosong ditolak (HTTP $prev_bad)"
else
  ko "Preview kosong (HTTP $prev_bad)"
fi

echo "[2] Preview norek invalid → 404"
prev_miss="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk44_prev_miss.json -w "%{http_code}" \
  "$API_BASE/api/teller/pelunasan/preview?norek=999999NOPE" || true)"
if [[ "$prev_miss" == "404" ]] || [[ "$prev_miss" == "400" ]]; then
  ok "Preview norek invalid ditolak (HTTP $prev_miss)"
else
  ko "Preview invalid (HTTP $prev_miss)"
fi

echo "[3] POST tanpa assignee → 400"
post_bad="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk44_post_bad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/teller/pelunasan" \
  -d '{"nomorRekeningKredit":"0100001","penaltyPct":1}' || true)"
if [[ "$post_bad" == "400" ]]; then
  ok "POST tanpa assignee ditolak (HTTP 400)"
else
  ko "POST tanpa assignee (HTTP $post_bad)"
fi

echo "[4] Kandidat OTOR_PELUNASAN_DIPERCEPAT → 200"
kp_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk44_kp.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=OTOR_PELUNASAN_DIPERCEPAT" || true)"
[[ "$kp_code" == "200" ]] && ok "Kandidat OTOR_PELUNASAN_DIPERCEPAT" || ko "Kandidat (HTTP $kp_code)"

echo
echo "Catatan happy-path: kredit ACTIVE + setoran cukup + mapping PELUNASAN_* lengkap,"
echo "  lalu preview angka mode 1/2/3, REMOTE+Inbox Setuju (PAID_OFF + PPKA=0) / Tolak."
echo "Hasil: $pass PASS / $fail FAIL"
[[ "$fail" -eq 0 ]]
