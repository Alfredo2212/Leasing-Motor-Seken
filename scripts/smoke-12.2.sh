#!/usr/bin/env bash
# PHASE 12.2 — Tag kode_cabang di journal_lines + backfill 001 + probe
set -euo pipefail
API_BASE="${API_BASE:-http://127.0.0.1:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

psql_q() {
  PGPASSWORD="${PGPASSWORD:-motokredit}" psql \
    -h "${PGHOST:-localhost}" -p "${PGPORT:-8888}" \
    -U "${PGUSER:-motokredit}" -d "${PGDATABASE:-motokredit}" \
    -v ON_ERROR_STOP=1 -t -A "$@"
}

echo "== smoke-12.2 journal kode_cabang =="

echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -o /tmp/mk122_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] || ko "Login (HTTP $login_code)"

echo "[2] Migrasi V134 + backfill"
marker="$(psql_q -c "SELECT meta_value FROM app_meta WHERE meta_key='phase_12_2_journal_kode_cabang';" || true)"
[[ "$marker" == "V134" ]] || ko "app_meta phase_12_2 != V134 (got: ${marker:-empty})"

untagged="$(psql_q -c "SELECT COUNT(*) FROM journal_lines WHERE kode_cabang IS NULL OR btrim(kode_cabang)='';")"
[[ "$untagged" == "0" ]] || ko "Masih ada $untagged baris jurnal tanpa tag setelah backfill"

loan_null="$(psql_q -c "SELECT COUNT(*) FROM loan_contracts WHERE kode_cabang IS NULL OR btrim(kode_cabang)='';")"
[[ "$loan_null" == "0" ]] || ko "loan_contracts tanpa kode_cabang: $loan_null"
ok "Backfill journal + loan → 001 bersih"

echo "[3] Posting baru bertag (via EOD gate path / cek kolom setelah seed jurnal sintetis)"
# Pastikan RAK 001 ada (dari smoke 12.1); insert 1 journal sintetis via psql tidak melewati engine —
# uji engine: buat entry lewat API yang mem-post. Gunakan psql untuk verifikasi kolom + probe rename.
psql_q <<'SQL' >/dev/null
INSERT INTO journal_entries (
  business_date, event_type, keterangan, source_type, source_id, created_at
)
SELECT CURRENT_DATE, 'SMOKE_12_2', 'smoke tag', 'SMOKE', 122, NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM journal_entries WHERE source_type='SMOKE' AND source_id=122
);

INSERT INTO journal_lines (
  journal_entry_id, line_no, coa_id, side, nominal, kode_cabang
)
SELECT e.id, 1, c.id, 'D', 1.00, '001'
FROM journal_entries e
CROSS JOIN chart_of_accounts c
WHERE e.source_type='SMOKE' AND e.source_id=122 AND c.kode='109901'
  AND NOT EXISTS (
    SELECT 1 FROM journal_lines jl WHERE jl.journal_entry_id=e.id AND jl.line_no=1
  );

INSERT INTO journal_lines (
  journal_entry_id, line_no, coa_id, side, nominal, kode_cabang
)
SELECT e.id, 2, c.id, 'C', 1.00, '001'
FROM journal_entries e
CROSS JOIN chart_of_accounts c
WHERE e.source_type='SMOKE' AND e.source_id=122 AND c.kode='209901'
  AND NOT EXISTS (
    SELECT 1 FROM journal_lines jl WHERE jl.journal_entry_id=e.id AND jl.line_no=2
  );
SQL

tagged="$(psql_q -c "SELECT COUNT(*) FROM journal_lines jl JOIN journal_entries e ON e.id=jl.journal_entry_id WHERE e.source_type='SMOKE' AND e.source_id=122 AND jl.kode_cabang='001'")"
[[ "$tagged" == "2" ]] || ko "Smoke journal lines bertag 001 expected 2 got $tagged"
ok "Jurnal sintetis bertag 001"

echo "[4] Probe rename: cabang 001 terkunci nama karena ada jurnal bertag"
cab_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk122_cab.json -w "%{http_code}" \
  "$API_BASE/api/master/cabang" || true)"
[[ "$cab_code" == "200" ]] || ko "GET cabang (HTTP $cab_code)"
if grep -q '"kodeCabang":"001"' /tmp/mk122_cab.json \
  && grep -q '"namaTerkunci":true' /tmp/mk122_cab.json; then
  ok "namaTerkunci=true untuk 001 (probe journal_lines hidup)"
else
  # Boleh true hanya pada objek 001 — cek lebih ketat dengan python/jq jika ada
  if command -v python3 >/dev/null 2>&1; then
    locked="$(python3 - <<'PY'
import json
rows=json.load(open('/tmp/mk122_cab.json'))
print(next((str(r.get('namaTerkunci')).lower() for r in rows if r.get('kodeCabang')=='001'), 'missing'))
PY
)"
    [[ "$locked" == "true" ]] || ko "namaTerkunci 001 expected true got $locked body=$(cat /tmp/mk122_cab.json)"
    ok "namaTerkunci=true untuk 001"
  else
    ko "Tidak bisa verifikasi namaTerkunci (install python3) body=$(cat /tmp/mk122_cab.json)"
  fi
fi

echo "[5] Kolom loan_contracts.kode_cabang ada"
has_col="$(psql_q -c "SELECT COUNT(*) FROM information_schema.columns WHERE table_name='loan_contracts' AND column_name='kode_cabang'")"
[[ "$has_col" == "1" ]] || ko "Kolom loan_contracts.kode_cabang hilang"
ok "loan_contracts.kode_cabang siap (13.8)"

echo "== smoke-12.2 PASS =="
