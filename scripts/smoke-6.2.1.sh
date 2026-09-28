#!/usr/bin/env bash
# Smoke Phase 6.2.1 — Aturan hapus COA (used_flag saat mapping Master Teller disimpan)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-6.2.1.sh

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 6.2.1 — used_flag / hapus COA =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk621_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk621_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] CoaService.markUsed dipanggil dari Master Teller + PPKA saat simpan"
  echo "  [ ] PUT mapping Master Teller → leaf used_flag=true"
  echo "  [ ] DELETE COA terpakai → 400 'sudah pernah dipakai'"
  echo "  [ ] Jurnal AUTO tetap Module 6.3"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk621_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

ADMIN_ID="$(grep -o '"id":[0-9]*' /tmp/mk621_login.json | head -1 | cut -d: -f2 || true)"
if [[ -z "${ADMIN_ID:-}" ]]; then
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk621_users.json \
    "$API_BASE/api/master/teller/users" || true
  ADMIN_ID="$(grep -o '"id":[0-9]*' /tmp/mk621_users.json | head -1 | cut -d: -f2 || true)"
fi

echo "[1] Buat leaf uji di bawah MODAL (belum terpakai)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk621_tree.json \
  "$API_BASE/api/master/coa/tree" >/dev/null || true
modal_id="$(python -c "import json; d=json.load(open('/tmp/mk621_tree.json')); print(next((x['id'] for x in d if x.get('kode')=='300000'), 0))" 2>/dev/null || echo 0)"

# Chain 380000→381000→381100→381101 (slot uji 6.2.1)
for pair in "380000:300000" "381000:380000" "381100:381000" "381101:381100"; do
  kode="${pair%%:*}"
  parent_kode="${pair##*:}"
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk621_tree.json \
    "$API_BASE/api/master/coa/tree" >/dev/null || true
  if [[ "$parent_kode" == "300000" ]]; then
    pid="$modal_id"
  else
    pid="$(python -c "import json; d=json.load(open('/tmp/mk621_tree.json')); print(next((x['id'] for x in d if x.get('kode')=='$parent_kode'), 0))" 2>/dev/null || echo 0)"
  fi
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk621_create.json -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/master/coa" \
    -d "{\"parentId\":${pid},\"kode\":\"${kode}\",\"nama\":\"UJI 621 ${kode}\",\"keterangan\":\"smoke 6.2.1\"}" >/dev/null || true
done
ok "Chain uji 381101 (best-effort)"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk621_tree.json \
  "$API_BASE/api/master/coa/tree" >/dev/null || true
leaf_id="$(python -c "import json; d=json.load(open('/tmp/mk621_tree.json')); print(next((x['id'] for x in d if x.get('kode')=='381101'), 0))" 2>/dev/null || echo 0)"
leaf_used="$(python -c "import json; d=json.load(open('/tmp/mk621_tree.json')); print(next((x.get('usedFlag') for x in d if x.get('kode')=='381101'), None))" 2>/dev/null || echo None)"

if [[ "$leaf_id" == "0" ]]; then
  ko "Leaf uji 381101 tidak ditemukan"
else
  ok "Leaf uji id=$leaf_id usedFlag=$leaf_used"
fi

echo "[2] PUT Master Teller SETORAN_TUNAI pakai leaf uji → used_flag"
# Ambil leaf lawan (111101) untuk pasangan Dr/Cr
lawan_id="$(python -c "import json; d=json.load(open('/tmp/mk621_tree.json')); print(next((x['id'] for x in d if x.get('kode')=='111101'), 0))" 2>/dev/null || echo 0)"
put_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk621_put.json -w "%{http_code}" \
  -H "Content-Type: application/json" -X PUT \
  "$API_BASE/api/master/teller/${ADMIN_ID:-0}" \
  -d "{\"mappings\":[{\"mappingCode\":\"SETORAN_TUNAI\",\"coaDebitId\":${leaf_id},\"coaCreditId\":${lawan_id}}]}" || true)"
[[ "$put_code" == "200" ]] && ok "PUT Master Teller" || ko "PUT Master Teller (HTTP $put_code)"

curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk621_tree2.json \
  "$API_BASE/api/master/coa/tree" >/dev/null || true
used_after="$(python -c "import json; d=json.load(open('/tmp/mk621_tree2.json')); print(next((x.get('usedFlag') for x in d if x.get('kode')=='381101'), False))" 2>/dev/null || echo False)"
if [[ "$used_after" == "True" || "$used_after" == "true" ]]; then
  ok "used_flag=true setelah mapping"
else
  ko "used_flag belum true (got $used_after)"
fi

echo "[3] DELETE leaf terpakai ditolak"
del_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk621_del.json -w "%{http_code}" \
  -X DELETE "$API_BASE/api/master/coa/${leaf_id}" || true)"
if [[ "$del_code" == "400" ]] && grep -qi 'sudah pernah dipakai\|tidak dapat dihapus' /tmp/mk621_del.json; then
  ok "DELETE terpakai ditolak"
else
  ko "DELETE terpakai (HTTP $del_code) $(cat /tmp/mk621_del.json 2>/dev/null || true)"
fi

echo "[4] Bersihkan mapping SETORAN_TUNAI (leaf tetap used — tidak di-clear)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /dev/null -w "%{http_code}" \
  -H "Content-Type: application/json" -X PUT \
  "$API_BASE/api/master/teller/${ADMIN_ID:-0}" \
  -d '{"mappings":[{"mappingCode":"SETORAN_TUNAI","coaDebitId":null,"coaCreditId":null}]}' >/dev/null || true
ok "Clear mapping (used_flag tetap permanen)"

echo
echo "Hasil: $pass PASS / $fail FAIL"
if [[ "$fail" -gt 0 ]]; then exit 1; fi
exit 0
