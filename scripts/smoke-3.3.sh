#!/usr/bin/env bash
# Smoke Section 3.3 — Setuju → ACTIVE + nomor + rekening + jadwal + PPKA + Pair 1 stub
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-3.3.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 3.3 — Setuju → ACTIVE (nomor, rekening, jadwal, PPKA, Pair 1) =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk33_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
[[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk33_health.json && ok "Health UP" || ko "Health (HTTP $health)"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk33_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] Setup PPKA + kandidat"
leaves="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_leaves.json -w "%{http_code}" "$API_BASE/api/master/coa/leaves" || true)"
ASET_ID="$(tr '{' '\n' < /tmp/mk33_leaves.json | grep '191101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
BEBAN_ID="$(tr '{' '\n' < /tmp/mk33_leaves.json | grep '511101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
PEND_ID="$(tr '{' '\n' < /tmp/mk33_leaves.json | grep '411101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_ppka.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X PUT "$API_BASE/api/master/parameter/kolektibilitas/ppka" \
  -d "{\"coaAsetPencadanganId\":${ASET_ID:-0},\"coaBebanPencadanganId\":${BEBAN_ID:-0},\"coaPendapatanPemulihanId\":${PEND_ID:-0}}" >/dev/null || true
grep -q '"lengkap":true' /tmp/mk33_ppka.json && ok "PPKA lengkap" || ko "PPKA (leaves HTTP $leaves)"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_kand.json -w "%{http_code}" \
  "$API_BASE/api/otorisasi/kandidat?jenis=DROPPING_KREDIT" >/dev/null || true
ASSIGNEE_ID="$(grep -o '"userId":[0-9]*' /tmp/mk33_kand.json | head -1 | cut -d: -f2 || true)"
[[ -n "${ASSIGNEE_ID:-}" ]] && ok "Assignee=$ASSIGNEE_ID" || ko "Assignee kosong"

echo "[2] Buat debitur + draft kredit lengkap (JT clamp: 31 Jan)"
NIK="8$(date +%s)${RANDOM}33"
NIK="$(printf '%s' "$NIK" | cut -c1-16)"
while [[ ${#NIK} -lt 16 ]]; do NIK="${NIK}0"; done
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_deb.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK\",\"namaLengkap\":\"Aktivasi Smoke\",\"nomorHandphone\":\"081330000033\"}" >/dev/null || true
DEBTOR_ID="$(grep -o '"id":[0-9]*' /tmp/mk33_deb.json | head -1 | cut -d: -f2 || true)"

# Jenis biaya Master Kredit (Pair 1) — wajib sejak 6.2.2
ID_BEBAN_JB="$(tr '{' '\n' < /tmp/mk33_leaves.json | grep '511101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
ID_PEND_JB="$(tr '{' '\n' < /tmp/mk33_leaves.json | grep '411101' | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2 || true)"
TS="$(date +%s)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_jp.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/master/kredit/jenis-biaya" \
  -d "{\"nama\":\"SMOKE33-PROVISI-$TS\",\"pair1CoaDebitId\":${ID_BEBAN_JB:-0},\"pair1CoaCreditId\":${ID_PEND_JB:-0}}" >/dev/null || true
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_ja.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/master/kredit/jenis-biaya" \
  -d "{\"nama\":\"SMOKE33-ADMIN-$TS\",\"pair1CoaDebitId\":${ID_BEBAN_JB:-0},\"pair1CoaCreditId\":${ID_PEND_JB:-0}}" >/dev/null || true
JENIS_PROVISI="$(python3 -c "import json; d=json.load(open('/tmp/mk33_jp.json')); print(d.get('jenis',{}).get('id',0))" 2>/dev/null || echo 0)"
JENIS_ADMIN="$(python3 -c "import json; d=json.load(open('/tmp/mk33_ja.json')); print(d.get('jenis',{}).get('id',0))" 2>/dev/null || echo 0)"

# plafon 12jt, tenor 12, bunga 10% → pokok 1jt, bunga 100rb; JT pertama 2026-01-31
# biaya → Pair 1 journals via jenis Master Kredit
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_loan.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR_ID:-0},\"plafon\":12000000,\"tenorBulan\":12,\"sukuBungaFlat\":10.0,\"tanggalMulai\":\"2026-01-31\",\"biaya\":[{\"jenisBiayaId\":${JENIS_PROVISI:-0},\"nominal\":250000},{\"jenisBiayaId\":${JENIS_ADMIN:-0},\"nominal\":100000}]}" >/dev/null || true
LOAN_ID="$(python3 -c "import json; d=json.load(open('/tmp/mk33_loan.json')); print((d.get('data') or d).get('id') or '')" 2>/dev/null || true)"
[[ -n "${LOAN_ID:-}" ]] && ok "Loan draft id=$LOAN_ID" || ko "Create loan gagal: $(head -c 200 /tmp/mk33_loan.json 2>/dev/null || true)"

echo "[3] Setuju langsung → ACTIVE"
setuju="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_setuju.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN_ID:-0}/dropping/setuju-langsung" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0},\"password\":\"Admin@123\"}" || true)"
STATUS="$(grep -o '"loanStatus":"[^"]*"' /tmp/mk33_setuju.json | head -1 | cut -d'"' -f4 || true)"
NOMOR="$(grep -o '"nomorKontrak":"[^"]*"' /tmp/mk33_setuju.json | head -1 | cut -d'"' -f4 || true)"
NOREK="$(grep -o '"nomorRekeningKredit":"[^"]*"' /tmp/mk33_setuju.json | head -1 | cut -d'"' -f4 || true)"

if [[ "$setuju" == "200" && "$STATUS" == "ACTIVE" && -n "${NOMOR:-}" && -n "${NOREK:-}" ]]; then
  ok "Setuju → ACTIVE nomor=$NOMOR norek=$NOREK"
else
  ko "Setuju (HTTP $setuju status=$STATUS nomor=$NOMOR) body=$(head -c 200 /tmp/mk33_setuju.json)"
fi

# Format nomor XXXX/KRD/{KODE_CABANG}/YYYY (PHASE 11.1)
if [[ "$NOMOR" =~ ^[0-9]{4}/[A-Za-z0-9]+/[0-9]{3}/[0-9]{4}$ ]]; then
  ok "Format nomor kontrak OK ($NOMOR)"
else
  ko "Format nomor kontrak salah: $NOMOR"
fi

# Format rekening {KODE_CABANG}{PREFIX}{YYYYY} — pusat 001 + seed prefix 01
if [[ "$NOREK" =~ ^001[0-9]*[0-9]{5}$ ]]; then
  ok "Format nomor rekening OK ($NOREK)"
else
  ko "Format nomor rekening salah: $NOREK"
fi

echo "[4] Detail kredit — KOL=1 + KOL CIF=1 + saldo PPKA"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_detail.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}" >/dev/null || true
# PPKA awal = round(12000000 * 1% / 100) = 120000 (JSON boleh 120000.00)
PPKA_OK="$(python3 - <<'PY'
import json
d=json.load(open('/tmp/mk33_detail.json'))
kol=d.get('kolSaatIni')
kol_cif=d.get('kolCif')
ppka=d.get('saldoPpkaTercatat')
ok = kol==1 and kol_cif==1 and ppka is not None and abs(float(ppka)-120000)<0.001
print('1' if ok else '0')
print(f"kol={kol} kolCif={kol_cif} ppka={ppka}")
PY
)"
PPKA_FLAG="$(echo "$PPKA_OK" | head -1)"
PPKA_INFO="$(echo "$PPKA_OK" | tail -1)"
if [[ "$PPKA_FLAG" == "1" ]]; then
  ok "KOL=1 + KOL CIF=1 + PPKA awal=120000"
else
  ko "KOL/KOL CIF/PPKA ($PPKA_INFO)"
fi

echo "[5] Jadwal flat — 12 baris + JT clamp (31 Jan → 28 Feb)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_jadwal.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}/jadwal" >/dev/null || true
JADWAL_OUT="$(python3 - <<'PY'
import json
raw=json.load(open('/tmp/mk33_jadwal.json'))
rows=raw if isinstance(raw,list) else raw.get('items') or raw.get('data') or []
print(len(rows))
by={r.get('noAngsuran'): r for r in rows}
for n in (1,2,3):
  r=by.get(n) or {}
  print(r.get('tglJatuhTempo') or '')
r1=by.get(1) or {}
print(r1.get('pokok'))
print(r1.get('bunga'))
PY
)"
JCOUNT="$(echo "$JADWAL_OUT" | sed -n '1p')"
JT1="$(echo "$JADWAL_OUT" | sed -n '2p')"
JT2="$(echo "$JADWAL_OUT" | sed -n '3p')"
JT3="$(echo "$JADWAL_OUT" | sed -n '4p')"
POKOK1="$(echo "$JADWAL_OUT" | sed -n '5p')"
BUNGA1="$(echo "$JADWAL_OUT" | sed -n '6p')"

if [[ "$JCOUNT" == "12" ]]; then
  ok "Jadwal 12 baris"
else
  ko "Jumlah jadwal=$JCOUNT (harus 12)"
fi

if [[ "$JT1" == "2026-01-31" && "$JT2" == "2026-02-28" && "$JT3" == "2026-03-31" ]]; then
  ok "JT clamp: $JT1 → $JT2 → $JT3"
else
  ko "JT clamp salah: jt1=$JT1 jt2=$JT2 jt3=$JT3"
fi

# pokok 1000000, bunga 100000
if python3 -c "import sys; p=float(sys.argv[1]); b=float(sys.argv[2]); sys.exit(0 if abs(p-1000000)<0.001 and abs(b-100000)<0.001 else 1)" "$POKOK1" "$BUNGA1" 2>/dev/null; then
  ok "Flat pokok/bunga baris 1 = 1.000.000 / 100.000"
else
  ko "Flat angka (pokok=$POKOK1 bunga=$BUNGA1)"
fi

echo "[6] Stub jurnal — PPKA_AWAL + PAIR1_BIAYA"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_jurnal.json -w "%{http_code}" \
  "$API_BASE/api/kredit/${LOAN_ID:-0}/activation-journals" >/dev/null || true
# grep -c menghitung baris, bukan occurrence — JSON compact bisa 2 PAIR1 di 1 baris
JURNAL_OUT="$(python3 - <<'PY'
import json
rows=json.load(open('/tmp/mk33_jurnal.json'))
ppka=sum(1 for r in rows if r.get('jenis')=='PPKA_AWAL')
pair1=sum(1 for r in rows if r.get('jenis')=='PAIR1_BIAYA')
print(ppka)
print(pair1)
PY
)"
PPKA_J="$(echo "$JURNAL_OUT" | sed -n '1p')"
PAIR1_J="$(echo "$JURNAL_OUT" | sed -n '2p')"
if [[ "$PPKA_J" -ge 1 && "$PAIR1_J" -ge 2 ]]; then
  ok "Stub jurnal PPKA_AWAL=$PPKA_J PAIR1=$PAIR1_J"
else
  ko "Stub jurnal (ppka=$PPKA_J pair1=$PAIR1_J)"
fi

echo "[7] Nomor unik — Setuju kredit kedua"
NIK2="9$(date +%s)${RANDOM}34"
NIK2="$(printf '%s' "$NIK2" | cut -c1-16)"
while [[ ${#NIK2} -lt 16 ]]; do NIK2="${NIK2}0"; done
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_deb2.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/debitur" \
  -d "{\"nik\":\"$NIK2\",\"namaLengkap\":\"Aktivasi Smoke 2\",\"nomorHandphone\":\"081330000034\"}" >/dev/null || true
DEBTOR2="$(grep -o '"id":[0-9]*' /tmp/mk33_deb2.json | head -1 | cut -d: -f2 || true)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_loan2.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/kredit" \
  -d "{\"debtorId\":${DEBTOR2:-0},\"plafon\":6000000,\"tenorBulan\":6,\"sukuBungaFlat\":12.0,\"tanggalMulai\":\"2026-03-15\"}" >/dev/null || true
LOAN2="$(python3 -c "import json; d=json.load(open('/tmp/mk33_loan2.json')); print((d.get('data') or d).get('id') or '')" 2>/dev/null || true)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk33_setuju2.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/kredit/${LOAN2:-0}/dropping/setuju-langsung" \
  -d "{\"assigneeUserId\":${ASSIGNEE_ID:-0},\"password\":\"Admin@123\"}" >/dev/null || true
NOMOR2="$(python3 -c "import json; d=json.load(open('/tmp/mk33_setuju2.json')); print(d.get('nomorKontrak') or '')" 2>/dev/null || true)"
NOREK2="$(python3 -c "import json; d=json.load(open('/tmp/mk33_setuju2.json')); print(d.get('nomorRekeningKredit') or '')" 2>/dev/null || true)"
STATUS2="$(python3 -c "import json; d=json.load(open('/tmp/mk33_setuju2.json')); print(d.get('loanStatus') or '')" 2>/dev/null || true)"

if [[ "$STATUS2" == "ACTIVE" && -n "${NOMOR2:-}" && "$NOMOR2" != "$NOMOR" && "$NOREK2" != "$NOREK" ]]; then
  ok "Nomor unik: $NOMOR ≠ $NOMOR2 ; $NOREK ≠ $NOREK2"
else
  ko "Unik gagal (status=$STATUS2 n1=$NOMOR n2=$NOMOR2) body=$(head -c 200 /tmp/mk33_setuju2.json 2>/dev/null || true)"
fi

echo
echo "== Hasil: $pass pass, $fail fail =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
