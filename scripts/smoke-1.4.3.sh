#!/usr/bin/env bash
# Smoke Phase 1.4.3 — Master Parameter (seed + validasi MECE)
# Prasyarat: docker compose up -d; backend mvn spring-boot:run
# Usage: chmod +x scripts/smoke-1.4.3.sh && ./scripts/smoke-1.4.3.sh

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

echo "== Smoke 1.4.3 — Master Parameter =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health"
health="$(curl -sS -o /tmp/mk143_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk143_health.json; then
  ok "health UP"
else
  ko "health (HTTP $health)"
fi

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk143_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]]; then ok "login SA"; else ko "login SA ($login_code)"; fi

BASE="$API_BASE/api/master/parameter"

echo "[2] Seed auto-debet / jto / kolek / pelunasan / hari-libur"
ad="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk143_ad.json -w "%{http_code}" "$BASE/auto-debet" || true)"
jto="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk143_jto.json -w "%{http_code}" "$BASE/jto" || true)"
hl="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk143_hl.json -w "%{http_code}" "$BASE/hari-libur" || true)"
kol="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk143_kol.json -w "%{http_code}" "$BASE/kolektibilitas" || true)"
pel="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk143_pel.json -w "%{http_code}" "$BASE/pelunasan-dipercepat" || true)"

if [[ "$ad" == "200" ]] && grep -q '"modeDenda":"SISA_PB"' /tmp/mk143_ad.json \
  && grep -Eq '"threshDendaPct":0\.5|"threshDendaPct":0\.50' /tmp/mk143_ad.json; then
  ok "auto-debet seed 0.5 / SISA_PB"
else
  ko "auto-debet seed (HTTP $ad) $(cat /tmp/mk143_ad.json 2>/dev/null || true)"
fi

if [[ "$jto" == "200" ]] && grep -q 'HITUNG_LIBUR_NORMAL' /tmp/mk143_jto.json; then
  ok "jto seed HITUNG_LIBUR_NORMAL"
else
  ko "jto seed (HTTP $jto)"
fi

if [[ "$hl" == "200" ]] && grep -q '6' /tmp/mk143_hl.json && grep -q '7' /tmp/mk143_hl.json; then
  ok "hari-libur seed Sabtu+Minggu (6,7)"
else
  ko "hari-libur seed (HTTP $hl) $(cat /tmp/mk143_hl.json 2>/dev/null || true)"
fi

if [[ "$kol" == "200" ]] && grep -q '"kol":1' /tmp/mk143_kol.json && grep -q '"kol":5' /tmp/mk143_kol.json \
  && grep -q 'P-B-D' /tmp/mk143_kol.json; then
  ok "kolek seed 5 baris P-B-D"
else
  ko "kolek seed (HTTP $kol)"
fi

if [[ "$pel" == "200" ]] && grep -q 'BUNGA_SAMPAI_JTO_LEWAT' /tmp/mk143_pel.json \
  && grep -Eq '"penaltyPctDefault":1(\.0+)?' /tmp/mk143_pel.json; then
  ok "pelunasan seed Mode1 + penalty 1"
else
  ko "pelunasan seed (HTTP $pel) $(cat /tmp/mk143_pel.json 2>/dev/null || true)"
fi

echo "[3] Ubah thresh / penalty / mode → tersimpan"
put_ad="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk143_put_ad.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$BASE/auto-debet" \
  -d '{"threshDendaPct":0.75,"modeDenda":"FULL_SAMPAI_SALAH_SATU_NOL"}' || true)"
if [[ "$put_ad" == "200" ]] && grep -q 'Pengaturan auto debet disimpan' /tmp/mk143_put_ad.json; then
  ok "PUT auto-debet"
else
  ko "PUT auto-debet ($put_ad)"
fi
# restore
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -H "Content-Type: application/json" \
  -X PUT "$BASE/auto-debet" \
  -d '{"threshDendaPct":0.5,"modeDenda":"SISA_PB"}' >/dev/null || true

put_pel="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk143_put_pel.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$BASE/pelunasan-dipercepat" \
  -d '{"modeBunga":"BUNGA_PROPORSIONAL","penaltyPctDefault":2}' || true)"
if [[ "$put_pel" == "200" ]] && grep -q 'Pengaturan pelunasan dipercepat disimpan' /tmp/mk143_put_pel.json; then
  ok "PUT pelunasan"
else
  ko "PUT pelunasan ($put_pel)"
fi
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -H "Content-Type: application/json" \
  -X PUT "$BASE/pelunasan-dipercepat" \
  -d '{"modeBunga":"BUNGA_SAMPAI_JTO_LEWAT","penaltyPctDefault":1}' >/dev/null || true

put_jto="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk143_put_jto.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$BASE/jto" \
  -d '{"modeJto":"WADAH_TUNGGAK_LIBUR"}' || true)"
if [[ "$put_jto" == "200" ]]; then
  ok "PUT jto (stub hook OK — belum ada angsuran)"
else
  ko "PUT jto ($put_jto) $(cat /tmp/mk143_put_jto.json 2>/dev/null || true)"
fi
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -H "Content-Type: application/json" \
  -X PUT "$BASE/jto" \
  -d '{"modeJto":"HITUNG_LIBUR_NORMAL"}' >/dev/null || true

echo "[4] Kolek overlap/gap ditolak"
overlap="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk143_overlap.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$BASE/kolektibilitas" \
  -d '{"rows":[
    {"kol":1,"hariMin":0,"hariMax":30,"ppkaPct":null,"urutanPemotongan":"P-B-D"},
    {"kol":2,"hariMin":30,"hariMax":90,"ppkaPct":null,"urutanPemotongan":"P-B-D"},
    {"kol":3,"hariMin":91,"hariMax":180,"ppkaPct":null,"urutanPemotongan":"P-B-D"},
    {"kol":4,"hariMin":181,"hariMax":360,"ppkaPct":null,"urutanPemotongan":"P-B-D"},
    {"kol":5,"hariMin":361,"hariMax":null,"ppkaPct":null,"urutanPemotongan":"P-B-D"}
  ]}' || true)"
if [[ "$overlap" == "400" ]] && grep -qi 'kombinasi hari kolek' /tmp/mk143_overlap.json; then
  ok "kolek overlap → 400 pesan ID"
else
  ko "kolek overlap (HTTP $overlap) $(cat /tmp/mk143_overlap.json 2>/dev/null || true)"
fi

gap="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk143_gap.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$BASE/kolektibilitas" \
  -d '{"rows":[
    {"kol":1,"hariMin":0,"hariMax":30,"ppkaPct":null,"urutanPemotongan":"P-B-D"},
    {"kol":2,"hariMin":32,"hariMax":90,"ppkaPct":null,"urutanPemotongan":"P-B-D"},
    {"kol":3,"hariMin":91,"hariMax":180,"ppkaPct":null,"urutanPemotongan":"P-B-D"},
    {"kol":4,"hariMin":181,"hariMax":360,"ppkaPct":null,"urutanPemotongan":"P-B-D"},
    {"kol":5,"hariMin":361,"hariMax":null,"ppkaPct":null,"urutanPemotongan":"P-B-D"}
  ]}' || true)"
if [[ "$gap" == "400" ]] && grep -qi 'kombinasi hari kolek' /tmp/mk143_gap.json; then
  ok "kolek gap → 400 pesan ID"
else
  ko "kolek gap (HTTP $gap) $(cat /tmp/mk143_gap.json 2>/dev/null || true)"
fi

echo "[5] Flyway V7 (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='7' AND success;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "7" ]]; then
    ok "Flyway V7 applied"
  else
    ko "Flyway V7 (fly='$fly_out')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
  SKIP_DOCKER=1
fi

echo
echo "Checklist manual UI 1.4.3:"
echo "  [ ] Master → Parameter: tabs Auto Debet | JTO | Hari Libur | Kolektibilitas | Pelunasan"
echo "  [ ] Seed terbaca; simpan ubah → pesan sukses ID"
echo "  [ ] Kolek overlap/gap ditolak di UI"
echo
echo "== Ringkasan Smoke 1.4.3: PASS=$pass FAIL=$fail SKIP_DOCKER=$SKIP_DOCKER =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
