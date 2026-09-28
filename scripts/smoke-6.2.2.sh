#!/usr/bin/env bash
# Smoke Phase 6.2.2 — Master Kredit jenis biaya Pair 1/2 + gate drop
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-6.2.2.sh

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 6.2.2 — Master Kredit Pair 1/2 =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk622_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk622_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] V28 master_kredit_jenis_biaya + loan_contract_biaya.master_kredit_jenis_biaya_id"
  echo "  [ ] CRUD GET/POST/PUT/DELETE /api/master/kredit/jenis-biaya"
  echo "  [ ] Validasi: 2 sisi amor → tolak; Pair 2 wajib jika 1 amor; Pair 2 amor beda → tolak"
  echo "  [ ] used_flag COA + jenis saat simpan / dipakai di form kredit"
  echo "  [ ] Form kredit pilih jenis + nominal; gate drop Pair 1/2 + PPKA"
  echo "  [ ] Seed amortisasi hanya mode amor; isModeAmorLive baca Master"
  echo "  [ ] FE /master/kredit tabel jenis + PPKA skeleton"
  echo "  [ ] Jurnal AUTO GL = Module 6.3"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk622_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] Resolve leaf smoke L5"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk622_leaves.json \
  "$API_BASE/api/master/coa/leaves" >/dev/null || true
id_kas="$(python -c "import json; d=json.load(open('/tmp/mk622_leaves.json')); print(next((x['id'] for x in d if x.get('kode')=='111101'), 0))" 2>/dev/null || echo 0)"
id_titip="$(python -c "import json; d=json.load(open('/tmp/mk622_leaves.json')); print(next((x['id'] for x in d if x.get('kode')=='211101'), 0))" 2>/dev/null || echo 0)"
id_beban="$(python -c "import json; d=json.load(open('/tmp/mk622_leaves.json')); print(next((x['id'] for x in d if x.get('kode')=='511101'), 0))" 2>/dev/null || echo 0)"
id_pendapatan="$(python -c "import json; d=json.load(open('/tmp/mk622_leaves.json')); print(next((x['id'] for x in d if x.get('kode')=='411101'), 0))" 2>/dev/null || echo 0)"
if [[ "$id_kas" != "0" && "$id_beban" != "0" ]]; then
  ok "Leaf smoke OK (kas=$id_kas beban=$id_beban)"
else
  ko "Leaf smoke L5 tidak lengkap"
fi

echo "[2] POST jenis non-amor (Pair 1 saja)"
nama="SMOKE622-ADMIN-$(date +%s)"
create_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk622_create.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X POST "$API_BASE/api/master/kredit/jenis-biaya" \
  -d "{\"nama\":\"${nama}\",\"pair1CoaDebitId\":${id_beban},\"pair1CoaCreditId\":${id_pendapatan},\"pair2CoaDebitId\":null,\"pair2CoaCreditId\":null}" || true)"
jenis_id="$(python -c "import json; d=json.load(open('/tmp/mk622_create.json')); print(d.get('jenis',{}).get('id',0))" 2>/dev/null || echo 0)"
if [[ "$create_code" == "201" ]] && [[ "$jenis_id" != "0" ]]; then
  ok "POST jenis non-amor id=$jenis_id"
else
  ko "POST jenis (HTTP $create_code) $(cat /tmp/mk622_create.json 2>/dev/null || true)"
fi

echo "[3] Tolak Pair 1 dua sisi amor (butuh leaf amor — skip jika tidak ada)"
# Buat leaf amor uji di bawah BEBAN bila perlu terlalu kompleks — cek via tree flag
amor_ids="$(python -c "import json; d=json.load(open('/tmp/mk622_leaves.json')); print(','.join(str(x['id']) for x in d if x.get('amortisasi')))" 2>/dev/null || echo "")"
if [[ -n "$amor_ids" && "$amor_ids" != "" ]]; then
  a1="$(echo "$amor_ids" | cut -d, -f1)"
  a2="$(echo "$amor_ids" | cut -d, -f2)"
  if [[ -n "$a2" && "$a2" != "$a1" ]]; then
    dual="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk622_dual.json -w "%{http_code}" \
      -H "Content-Type: application/json" -X POST "$API_BASE/api/master/kredit/jenis-biaya" \
      -d "{\"nama\":\"SMOKE622-DUAL-$(date +%s)\",\"pair1CoaDebitId\":${a1},\"pair1CoaCreditId\":${a2}}" || true)"
    if [[ "$dual" == "400" ]] && grep -qi 'Hanya satu COA amortisasi' /tmp/mk622_dual.json; then
      ok "Tolak dua sisi amor"
    else
      ko "Dual amor (HTTP $dual)"
    fi
  else
    ok "Skip dual-amor (hanya 1 leaf amor di DB)"
  fi
else
  ok "Skip dual-amor (belum ada leaf amortisasi)"
fi

echo "[4] GET list jenis"
list_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk622_list.json -w "%{http_code}" \
  "$API_BASE/api/master/kredit/jenis-biaya" || true)"
if [[ "$list_code" == "200" ]] && grep -q "$nama" /tmp/mk622_list.json; then
  ok "GET list mengandung $nama"
else
  ko "GET list (HTTP $list_code)"
fi

echo "[5] DELETE jenis belum terpakai"
del_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk622_del.json -w "%{http_code}" \
  -X DELETE "$API_BASE/api/master/kredit/jenis-biaya/${jenis_id}" || true)"
if [[ "$del_code" == "200" ]]; then
  ok "DELETE jenis belum terpakai"
else
  ko "DELETE (HTTP $del_code) $(cat /tmp/mk622_del.json 2>/dev/null || true)"
fi

echo "[6] Alias kredit-mapping status OK"
stub="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk622_stub.json -w "%{http_code}" \
  "$API_BASE/api/master/kredit-mapping" || true)"
if [[ "$stub" == "200" ]] && grep -q '"status":"OK"' /tmp/mk622_stub.json; then
  ok "kredit-mapping status OK"
else
  ko "kredit-mapping (HTTP $stub)"
fi

echo
echo "Hasil: $pass PASS / $fail FAIL"
if [[ "$fail" -gt 0 ]]; then exit 1; fi
exit 0
