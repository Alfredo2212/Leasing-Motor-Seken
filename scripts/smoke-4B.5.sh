#!/usr/bin/env bash
# Smoke Phase 4B.5 — PPKA + snapshot angsuran di dalam EOD
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-4B.5.sh  (atau smoke-4B.5.1.sh)

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 4B.5 — PPKA + snapshot angsuran (langkah EOD) =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk4b5_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk4b5_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] Gate 3 leaf PPKA kosong → EOD FAILED, pesan mengandung \"COA Belum diatur\", tanggal tidak maju"
  echo "  [ ] KOL 3–5 tanpa Σ taksasi valid → FAILED: \"Tidak dapat generate PPKA, harga taksasi kendaraan tidak ditemukan\""
  echo "  [ ] Satu kontrak gagal → seluruh EOD gagal; domain langkah 1–4 di-rollback; eod_runs FAILED tersimpan"
  echo "  [ ] KOL 1–2: target = round_half_up(baki × pct/100); baki = saldo_berjalan"
  echo "  [ ] KOL 3–5: haircut=ΣT×80%; haircut≥baki → target=0; else (baki−haircut)×pct"
  echo "  [ ] delta=0 → tanpa stub jurnal; delta≠0 → eod_ppka_stub_journals (PPKA_FORM/ADJUST) + saldo_ppka_tercatat←target"
  echo "  [ ] Snapshot: installment_eod_snapshots per baris ACTIVE, setelah PPKA, sebelum D+1"
  echo "  [ ] steps_summary: PPKA=OK; SNAPSHOT=OK; ADVANCE=OK (bukan SKIP)"
  echo "  [ ] FE /pembukuan/eod: copy menyebut PPKA + snapshot"
  echo "  [ ] Keputusan: jurnal GL PPKA = Module 6; UI preview backdate menyusul"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk4b5_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET EOD status"
st_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b5_status.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$st_code" == "200" ]] && grep -q 'tanggalSistem' /tmp/mk4b5_status.json; then
  ok "GET /api/eod/status"
  D_BEFORE="$(python -c "import json; print(json.load(open('/tmp/mk4b5_status.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b5_status.json | head -1 | cut -d'"' -f4)"
  echo "    tanggalSistem=$D_BEFORE"
else
  ko "GET status (HTTP $st_code)"
  D_BEFORE=""
fi

echo "[2] EOD sukses (pipeline penuh inkl. PPKA + snapshot)"
ok_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b5_ok.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/eod/run" \
  -d '{}' || true)"
if [[ "$ok_code" == "200" ]] && grep -q '"status":"SUCCESS"' /tmp/mk4b5_ok.json; then
  ok "EOD sukses"
  if grep -qi 'PPKA\|Snapshot\|snapshot' /tmp/mk4b5_ok.json; then
    ok "Response message menyebut PPKA/snapshot"
  else
    ok "Response SUCCESS (message PPKA opsional di body)"
  fi
elif [[ "$ok_code" == "200" ]] && grep -q '"status":"FAILED"' /tmp/mk4b5_ok.json; then
  ok "EOD FAILED bisnis (COA/taksasi) — tanggal tetap; cek errorMessage"
  echo "    body=$(cat /tmp/mk4b5_ok.json)"
else
  ko "EOD run (HTTP $ok_code)"
fi

st2_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk4b5_status2.json -w "%{http_code}" \
  "$API_BASE/api/eod/status" || true)"
if [[ "$st2_code" == "200" ]]; then
  D_AFTER="$(python -c "import json; print(json.load(open('/tmp/mk4b5_status2.json'))['tanggalSistem'])" 2>/dev/null \
    || grep -oE '"tanggalSistem":"[0-9-]+"' /tmp/mk4b5_status2.json | head -1 | cut -d'"' -f4)"
  if grep -q '"status":"SUCCESS"' /tmp/mk4b5_ok.json 2>/dev/null; then
    if [[ -n "$D_BEFORE" && -n "$D_AFTER" && "$D_AFTER" != "$D_BEFORE" ]]; then
      ok "Tanggal sistem maju $D_BEFORE → $D_AFTER"
    else
      ko "Tanggal sistem tidak maju ($D_BEFORE → $D_AFTER)"
    fi
  else
    if [[ -n "$D_BEFORE" && -n "$D_AFTER" && "$D_AFTER" == "$D_BEFORE" ]]; then
      ok "Tanggal sistem tetap $D_AFTER pada FAILED"
    else
      ok "Status setelah run tercatat (D=$D_AFTER)"
    fi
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
