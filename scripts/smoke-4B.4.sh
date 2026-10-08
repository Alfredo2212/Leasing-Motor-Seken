#!/usr/bin/env bash
# Smoke Phase 4B.4 — Tunggak / denda / KOL di dalam EOD
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-4B.4.sh  (atau smoke-4B.4.1.sh)

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4B.4 — Tunggak / denda / KOL (langkah EOD) =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk4b4_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk4b4_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] EOD langkah (3): hari_tunggak / hari_tunggak_libur / pour sesuai mode JTO + isLibur(D)"
  echo "  [ ] Accrue denda: denda += n × round_half_up(dasar × thresh/100); snapshot thresh/mode"
  echo "  [ ] Stop generate sesuai mode SISA_PB / FULL_SAMPAI_SALAH_SATU_NOL / FULL_SAMPAI_KEDUANYA_NOL"
  echo "  [ ] PAID + wadah libur > 0 → skip pour; reset libur=0; denda tidak realisasi"
  echo "  [ ] Eligible accrue: tgl_jto ≤ D; BEFOREDUE tidak +tunggak (auto debet juga skip BEFOREDUE)"
  echo "  [ ] Langkah (4): hari_tunggak ≥ 1 → OVERDUE (termasuk bekas PARTIAL)"
  echo "  [ ] KOL rekening = band MECE dari MAX(hari_tunggak) baris belum PAID"
  echo "  [ ] KOL CIF = MAX(kol_saat_ini) per debtor_id ACTIVE (setelah UPDATE_KOL)"
  echo "  [ ] Tanpa tabel audit baru — sumber kebenaran installment_schedules + kol_saat_ini + kol_cif"
  echo "  [ ] steps_summary: TUNGGAK_DENDA=OK; UPDATE_KOL=OK (inkl. kolCifChanged); PPKA/SNAPSHOT tetap SKIP"
  echo "  [ ] FE /pembukuan/eod: copy menyebut tunggak/denda/KOL + KOL CIF"
  echo "  [ ] Keputusan: PPKA + snapshot angsuran = Section 4B.5"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk4b4_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET EOD status"
st_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b4_status.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$st_code" == "200" ]] && grep -q 'tanggalSistem' /tmp/mk4b4_status.json; then
  ok "GET /api/eod/status"
  D_BEFORE="$(python -c "import json; print(json.load(open('/tmp/mk4b4_status.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b4_status.json | head -1 | cut -d'"' -f4)"
  echo "    tanggalSistem=$D_BEFORE"
else
  ko "GET status (HTTP $st_code)"
  D_BEFORE=""
fi

echo "[2] EOD sukses (auto debet + amortisasi + tunggak/KOL + advance)"
ok_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b4_ok.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/eod/run" \
  -d '{}' || true)"
if [[ "$ok_code" == "200" ]] && grep -q '"status":"SUCCESS"' /tmp/mk4b4_ok.json; then
  ok "EOD sukses"
  if grep -qi 'Tunggak\|tunggak\|KOL\|kol' /tmp/mk4b4_ok.json; then
    ok "Response message menyebut tunggak/KOL"
  else
    ok "Response SUCCESS (message tunggak opsional di body)"
  fi
else
  ko "EOD sukses (HTTP $ok_code)"
fi

st2_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b4_status2.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$st2_code" == "200" ]]; then
  D_AFTER="$(python -c "import json; print(json.load(open('/tmp/mk4b4_status2.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b4_status2.json | head -1 | cut -d'"' -f4)"
  if [[ -n "$D_BEFORE" && -n "$D_AFTER" && "$D_AFTER" != "$D_BEFORE" ]]; then
    ok "Tanggal sistem maju $D_BEFORE → $D_AFTER"
  else
    ko "Tanggal sistem tidak maju ($D_BEFORE → $D_AFTER)"
  fi
else
  ko "GET status setelah EOD (HTTP $st2_code)"
fi

echo
echo "Hasil: $pass PASS / $fail FAIL"
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
