#!/usr/bin/env bash
# Smoke Phase 1.4.2 — Master Pusat + Produk + Bank & Kas
# Prasyarat (Mac/Linux atau Git Bash):
#   1) docker compose up -d
#   2) backend jalan: cd backend && mvn spring-boot:run
# Usage (dari root repo):
#   chmod +x scripts/smoke-1.4.2.sh && ./scripts/smoke-1.4.2.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

pass=0
fail=0
SKIP_DOCKER=0

ok() {
  echo "  PASS — $1"
  pass=$((pass + 1))
}

ko() {
  echo "  FAIL — $1"
  fail=$((fail + 1))
}

echo "== Smoke 1.4.2 — Master Pusat + Produk + Bank & Kas =="
echo "API_BASE=$API_BASE"
echo

# --- 0) Health ---
echo "[0] Health"
health="$(curl -sS -o /tmp/mk142_health.json -w "%{http_code}" "$API_BASE/actuator/health" || true)"
if [[ "$health" == "200" ]] && grep -q '"status":"UP"' /tmp/mk142_health.json; then
  ok "GET /actuator/health → 200 UP"
else
  ko "GET /actuator/health (got HTTP $health). Pastikan backend + Postgres jalan."
fi

# --- 1) Login SA ---
echo "[1] Login SA"
login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_login.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/auth/login" \
  -d '{"username":"admin","password":"Admin@123"}' || true)"
if [[ "$login_code" == "200" ]] && grep -qi 'MOTOSESSION' "$COOKIE_JAR"; then
  ok "Login SA sukses"
else
  ko "Login SA (HTTP $login_code)"
fi

# --- 2) Seed 1 pusat ---
echo "[2] GET /api/master/pusat — seed 1 pusat"
pusat_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_pusat.json -w "%{http_code}" \
  "$API_BASE/api/master/pusat" || true)"
if [[ "$pusat_code" == "200" ]] \
  && grep -q '"kode":"PUSAT"' /tmp/mk142_pusat.json \
  && grep -q '"nama":"Pusat"' /tmp/mk142_pusat.json; then
  ok "Seed pusat PUSAT / Pusat terbaca"
else
  ko "GET pusat (HTTP $pusat_code). Body: $(cat /tmp/mk142_pusat.json 2>/dev/null || true)"
fi

# --- 3) Update pusat ---
echo "[3] PUT pusat"
put_pusat="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_put_pusat.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/pusat" \
  -d '{"nama":"Pusat Uji","aktif":true}' || true)"
if [[ "$put_pusat" == "200" ]] && grep -q 'Data pusat disimpan' /tmp/mk142_put_pusat.json; then
  ok "Update pusat OK"
else
  ko "PUT pusat (HTTP $put_pusat). Body: $(cat /tmp/mk142_put_pusat.json 2>/dev/null || true)"
fi
# restore nama
curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/pusat" \
  -d '{"nama":"Pusat","aktif":true}' >/dev/null || true

# --- 4) Create pusat ditolak ---
echo "[4] POST pusat ditolak"
post_pusat="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_post_pusat.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/master/pusat" \
  -d '{}' || true)"
if [[ "$post_pusat" == "400" ]] && grep -qi 'satu pusat' /tmp/mk142_post_pusat.json; then
  ok "Create pusat ditolak 400"
else
  ko "POST pusat (HTTP $post_pusat). Body: $(cat /tmp/mk142_post_pusat.json 2>/dev/null || true)"
fi

# --- 5) Create/edit produk ---
echo "[5] Create + edit produk"
uniq="P$(date +%s | tail -c 6)"
create_prod="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_prod.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/master/produk" \
  -d "{\"kode\":\"$uniq\",\"nama\":\"Produk Smoke\",\"aktif\":true,\"keterangan\":\"smoke\"}" || true)"
prod_id="$(grep -o '"id":[0-9]*' /tmp/mk142_prod.json | head -1 | cut -d: -f2 || true)"
if [[ "$create_prod" == "201" ]] && [[ -n "${prod_id:-}" ]]; then
  ok "Create produk OK id=$prod_id"
else
  ko "Create produk (HTTP $create_prod). Body: $(cat /tmp/mk142_prod.json 2>/dev/null || true)"
fi

edit_prod="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_prod_edit.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/produk/${prod_id:-0}" \
  -d "{\"kode\":\"$uniq\",\"nama\":\"Produk Smoke Edit\",\"aktif\":false,\"keterangan\":\"edited\"}" || true)"
if [[ "$edit_prod" == "200" ]] && grep -q 'Produk berhasil diubah' /tmp/mk142_prod_edit.json; then
  ok "Edit produk OK (nonaktif)"
else
  ko "Edit produk (HTTP $edit_prod). Body: $(cat /tmp/mk142_prod_edit.json 2>/dev/null || true)"
fi

# --- 6) Create/edit bank & kas ---
echo "[6] Create + edit bank/kas"
bk="B$(date +%s | tail -c 6)"
create_bk="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_bk.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/master/bank-kas" \
  -d "{\"kode\":\"$bk\",\"nama\":\"Bank Smoke\",\"tipe\":\"BANK\",\"aktif\":true}" || true)"
bk_id="$(grep -o '"id":[0-9]*' /tmp/mk142_bk.json | head -1 | cut -d: -f2 || true)"
if [[ "$create_bk" == "201" ]] && [[ -n "${bk_id:-}" ]]; then
  ok "Create bank OK id=$bk_id"
else
  ko "Create bank (HTTP $create_bk). Body: $(cat /tmp/mk142_bk.json 2>/dev/null || true)"
fi

kas="K$(date +%s | tail -c 6)"
create_kas="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_kas.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/master/bank-kas" \
  -d "{\"kode\":\"$kas\",\"nama\":\"Kas Smoke\",\"tipe\":\"KAS\",\"aktif\":true}" || true)"
if [[ "$create_kas" == "201" ]] && grep -q '"tipe":"KAS"' /tmp/mk142_kas.json; then
  ok "Create kas OK"
else
  ko "Create kas (HTTP $create_kas). Body: $(cat /tmp/mk142_kas.json 2>/dev/null || true)"
fi

edit_bk="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_bk_edit.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X PUT "$API_BASE/api/master/bank-kas/${bk_id:-0}" \
  -d "{\"kode\":\"$bk\",\"nama\":\"Bank Smoke Edit\",\"tipe\":\"BANK\",\"aktif\":false}" || true)"
if [[ "$edit_bk" == "200" ]] && grep -q 'Bank/kas berhasil diubah' /tmp/mk142_bk_edit.json; then
  ok "Edit bank OK"
else
  ko "Edit bank (HTTP $edit_bk). Body: $(cat /tmp/mk142_bk_edit.json 2>/dev/null || true)"
fi

# --- 7) Tipe invalid ---
echo "[7] Tipe bank/kas invalid → 400"
bad_tipe="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
  -o /tmp/mk142_bad_tipe.json -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -X POST "$API_BASE/api/master/bank-kas" \
  -d '{"kode":"BADTIPE","nama":"X","tipe":"GIRO","aktif":true}' || true)"
if [[ "$bad_tipe" == "400" ]] && grep -Eqi 'BANK atau KAS|Tipe' /tmp/mk142_bad_tipe.json; then
  ok "Tipe invalid ditolak"
else
  ko "Tipe invalid (HTTP $bad_tipe). Body: $(cat /tmp/mk142_bad_tipe.json 2>/dev/null || true)"
fi

# --- 8) Flyway V6 opsional ---
echo "[8] Flyway V6 / seed DB (opsional)"
if command -v docker >/dev/null 2>&1 \
  && docker compose -f "$ROOT_DIR/docker-compose.yml" ps --status running 2>/dev/null | grep -q db; then
  fly_out="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT version FROM flyway_schema_history WHERE version='6' AND success;" 2>/dev/null || true
  )"
  pusat_cnt="$(
    docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T db \
      psql -U motokredit -d motokredit -Atc \
      "SELECT COUNT(*) FROM organization_units;" 2>/dev/null || true
  )"
  if [[ "$fly_out" == "6" ]] && [[ "${pusat_cnt:-0}" -eq 1 ]]; then
    ok "Flyway V6 + tepat 1 pusat di DB"
  else
    ko "Flyway V6 / pusat (fly='$fly_out' count='$pusat_cnt')"
  fi
else
  echo "  SKIP — docker/db tidak siap"
  SKIP_DOCKER=1
fi

echo
echo "Checklist manual UI 1.4.2:"
echo "  [ ] Master → Pusat: form nama + aktif, kode read-only"
echo "  [ ] Master → Produk: list + tambah/edit"
echo "  [ ] Master → Bank & Kas: list + tambah BANK/KAS + edit"
echo "  [ ] Sidebar aktif untuk user ber-menu (bukan stub disabled)"
echo
echo "== Ringkasan Smoke 1.4.2: PASS=$pass FAIL=$fail SKIP_DOCKER=$SKIP_DOCKER =="
if [[ "$fail" -gt 0 ]]; then
  exit 1
fi
exit 0
