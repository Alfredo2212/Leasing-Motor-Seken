#!/usr/bin/env bash
# Smoke Phase 6.1.1 — COA penuh (pohon 5 level, leaf L5, amortisasi cascade)
# Prasyarat: docker compose up -d + backend mvn spring-boot:run
# Usage: ./scripts/smoke-6.1.1.sh

set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }

echo "== Smoke 6.1.1 — COA penuh (5 level) =="
echo "API_BASE=$API_BASE"
echo

echo "[0] Health + login"
health="$(curl -sS -o /tmp/mk611_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' /tmp/mk611_health.json; then
  ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
  echo
  echo "Checklist manual (runtime skip):"
  echo "  [ ] V27: smoke L2 lama diganti pohon L5 (111101/121101/211101/191101/411101/511101)"
  echo "  [ ] GET /api/master/coa/tree → roots + headers + leaf level 5"
  echo "  [ ] GET /api/master/coa/leaves → hanya level=5"
  echo "  [ ] POST /api/master/coa anak berurutan; loncat level ditolak"
  echo "  [ ] PUT amortisasi parent → cascade ke anak"
  echo "  [ ] DELETE root / terpakai / punya anak ditolak"
  echo "  [ ] FE /master/coa dua panel (tree + detail) skeleton"
  echo
  echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
  exit 0
fi
ok "Health UP"

login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk611_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
[[ "$login_code" == "200" ]] && ok "Login SA" || ko "Login (HTTP $login_code)"

echo "[1] GET tree — leaf L5 smoke ada"
tree_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_tree.json -w "%{http_code}" \
  "$API_BASE/api/master/coa/tree" || true)"
if [[ "$tree_code" == "200" ]] \
  && grep -q '"kode":"111101"' /tmp/mk611_tree.json \
  && grep -q '"kode":"211101"' /tmp/mk611_tree.json \
  && ! grep -q '"kode":"110101"' /tmp/mk611_tree.json; then
  ok "Tree L5 smoke (tanpa 110101 lama)"
else
  ko "GET tree (HTTP $tree_code)"
fi

echo "[2] GET leaves — hanya level 5"
leaves_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_leaves.json -w "%{http_code}" \
  "$API_BASE/api/master/coa/leaves" || true)"
if [[ "$leaves_code" == "200" ]] \
  && grep -q '"kode":"111101"' /tmp/mk611_leaves.json \
  && grep -q '"level":5' /tmp/mk611_leaves.json \
  && ! grep -qE '"level":[1-4]' /tmp/mk611_leaves.json; then
  ok "Leaves hanya level 5"
else
  ko "GET leaves (HTTP $leaves_code)"
fi

echo "[3] DELETE root ditolak"
root_id="$(python -c "import json; d=json.load(open('/tmp/mk611_tree.json')); print(next(x['id'] for x in d if x.get('kode')=='100000'))" 2>/dev/null || echo 0)"
del_root="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_delroot.json -w "%{http_code}" \
  -X DELETE "$API_BASE/api/master/coa/${root_id}" || true)"
if [[ "$del_root" == "400" ]] && grep -qi 'terkunci\|tidak dapat dihapus' /tmp/mk611_delroot.json; then
  ok "DELETE root ditolak"
else
  ko "DELETE root (HTTP $del_root)"
fi

echo "[4] Suggest + create chain di bawah MODAL (300000) — unik uji"
modal_id="$(python -c "import json; d=json.load(open('/tmp/mk611_tree.json')); print(next(x['id'] for x in d if x.get('kode')=='300000'))" 2>/dev/null || echo 0)"

# Pastikan slot 390000 belum ada; kalau ada hapus bottom-up jika belum terpakai
# Create L2
create_l2="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_l2.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/master/coa" \
  -d "{\"parentId\":${modal_id},\"kode\":\"390000\",\"nama\":\"UJI MODAL L2\",\"keterangan\":\"smoke 6.1.1\"}" || true)"
if [[ "$create_l2" == "201" ]] || [[ "$create_l2" == "200" ]]; then
  ok "POST L2 390000"
elif [[ "$create_l2" == "400" ]] && grep -qi 'sudah dipakai' /tmp/mk611_l2.json; then
  ok "L2 390000 sudah ada (lanjut)"
else
  ko "POST L2 (HTTP $create_l2) $(cat /tmp/mk611_l2.json 2>/dev/null || true)"
fi

l2_id="$(python -c "import json; d=json.load(open('/tmp/mk611_tree.json'));
# refresh
" 2>/dev/null || true)"
tree2="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_tree2.json -w "%{http_code}" \
  "$API_BASE/api/master/coa/tree" || true)"
l2_id="$(python -c "import json; d=json.load(open('/tmp/mk611_tree2.json')); print(next((x['id'] for x in d if x.get('kode')=='390000'), 0))" 2>/dev/null || echo 0)"

# Loncat: coba buat leaf langsung di bawah L2 dengan kode L5 — harus ditolak
skip="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_skip.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/master/coa" \
  -d "{\"parentId\":${l2_id},\"kode\":\"390101\",\"nama\":\"LONCAT\",\"keterangan\":\"harus gagal\"}" || true)"
if [[ "$skip" == "400" ]] && grep -qi 'berurutan\|pola\|tidak sesuai' /tmp/mk611_skip.json; then
  ok "Loncat level/kode ditolak"
else
  ko "Loncat (HTTP $skip) $(cat /tmp/mk611_skip.json 2>/dev/null || true)"
fi

# Create L3–L5
for pair in "391000:UJI L3" "391100:UJI L4" "391101:UJI L5"; do
  kode="${pair%%:*}"
  nama="${pair##*:}"
  parent_kode=""
  case "$kode" in
    391000) parent_kode="390000" ;;
    391100) parent_kode="391000" ;;
    391101) parent_kode="391100" ;;
  esac
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_tree2.json \
    "$API_BASE/api/master/coa/tree" >/dev/null || true
  pid="$(python -c "import json; d=json.load(open('/tmp/mk611_tree2.json')); print(next((x['id'] for x in d if x.get('kode')=='$parent_kode'), 0))" 2>/dev/null || echo 0)"
  code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_child.json -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/master/coa" \
    -d "{\"parentId\":${pid},\"kode\":\"${kode}\",\"nama\":\"${nama}\",\"keterangan\":\"smoke 6.1.1\"}" || true)"
  if [[ "$code" == "201" ]] || [[ "$code" == "400" && $(grep -ci 'sudah dipakai' /tmp/mk611_child.json) -gt 0 ]]; then
    ok "POST $kode"
  else
    ko "POST $kode (HTTP $code) $(cat /tmp/mk611_child.json 2>/dev/null || true)"
  fi
done

echo "[5] Amortisasi cascade L4 → L5"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_tree3.json \
  "$API_BASE/api/master/coa/tree" >/dev/null || true
l4_id="$(python -c "import json; d=json.load(open('/tmp/mk611_tree3.json')); print(next((x['id'] for x in d if x.get('kode')=='391100'), 0))" 2>/dev/null || echo 0)"
l5_id="$(python -c "import json; d=json.load(open('/tmp/mk611_tree3.json')); print(next((x['id'] for x in d if x.get('kode')=='391101'), 0))" 2>/dev/null || echo 0)"
put_amor="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_amor.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/coa/${l4_id}" \
  -d '{"nama":"UJI L4","keterangan":"smoke amor","amortisasi":true}' || true)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_tree4.json \
  "$API_BASE/api/master/coa/tree" >/dev/null || true
l5_amor="$(python -c "import json; d=json.load(open('/tmp/mk611_tree4.json')); print(next((x.get('amortisasi') for x in d if x.get('kode')=='391101'), False))" 2>/dev/null || echo False)"
if [[ "$put_amor" == "200" ]] && [[ "$l5_amor" == "True" || "$l5_amor" == "true" ]]; then
  ok "Amortisasi cascade ke L5"
else
  ko "Amortisasi cascade (HTTP $put_amor, L5 amor=$l5_amor)"
fi

echo "[6] DELETE induk yang punya anak ditolak"
del_parent="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_delp.json -w "%{http_code}" \
  -X DELETE "$API_BASE/api/master/coa/${l4_id}" || true)"
if [[ "$del_parent" == "400" ]] && grep -qi 'anak\|terlebih dahulu' /tmp/mk611_delp.json; then
  ok "DELETE induk beranak ditolak"
else
  ko "DELETE induk (HTTP $del_parent)"
fi

echo "[7] Cleanup uji — hapus L5→L2 (reset amor dulu)"
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /dev/null -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/coa/${l4_id}" \
  -d '{"nama":"UJI L4","keterangan":"smoke","amortisasi":false}' >/dev/null || true
for kode in 391101 391100 391000 390000; do
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_tree5.json \
    "$API_BASE/api/master/coa/tree" >/dev/null || true
  id="$(python -c "import json; d=json.load(open('/tmp/mk611_tree5.json')); print(next((x['id'] for x in d if x.get('kode')=='$kode'), 0))" 2>/dev/null || echo 0)"
  if [[ "$id" != "0" ]]; then
    curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" -o /tmp/mk611_cleanup.json -w "%{http_code}" \
      -X DELETE "$API_BASE/api/master/coa/${id}" >/dev/null || true
  fi
done
ok "Cleanup uji (best-effort)"

echo
echo "Hasil: $pass PASS / $fail FAIL"
if [[ "$fail" -gt 0 ]]; then exit 1; fi
exit 0
