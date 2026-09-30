#!/usr/bin/env bash
# Shared helpers for smoke Phase 4C (teller txn 01–14).
# Sourced by scripts/smoke-4C.*.sh — jangan dijalankan langsung.

: "${API_BASE:=http://localhost:8080}"
: "${SMOKE_USER:=admin}"
: "${SMOKE_PASS:=Admin@123}"
: "${NOMINAL:=1000}"
: "${OVERLIMIT_NOMINAL:=999999999}"

# Prefix unik untuk file temp (set oleh caller, default mk4c)
: "${MK_TMP:=mk4c}"

pass=0
fail=0
SKIPPED_RUNTIME=0

COOKIE_JAR="$(mktemp)"
_MK4C_LIMITS_BACKUP=""
_MK4C_USER_ID=""

ok() { echo "  PASS — $1"; pass=$((pass + 1)); }
ko() { echo "  FAIL — $1"; fail=$((fail + 1)); }
skip() { echo "  SKIP — $1"; }

mk4c_py() {
  if command -v python3 >/dev/null 2>&1; then
    python3 "$@"
  else
    python "$@"
  fi
}

mk4c_cleanup() {
  if [[ -n "${_MK4C_LIMITS_BACKUP:-}" && -n "${_MK4C_USER_ID:-}" && -f "$COOKIE_JAR" ]]; then
    curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
      -H "Content-Type: application/json" \
      -X PUT "$API_BASE/api/users/${_MK4C_USER_ID}/limits" \
      -d "$_MK4C_LIMITS_BACKUP" >/dev/null 2>&1 || true
  fi
  rm -f "$COOKIE_JAR"
}
trap mk4c_cleanup EXIT

mk4c_health_or_skip() {
  local title="$1"
  shift
  echo "== $title =="
  echo "API_BASE=$API_BASE"
  echo
  echo "[0] Health + login"
  local health
  health="$(curl -sS -o "/tmp/${MK_TMP}_health.json" -w "%{http_code}" "$API_BASE/actuator/health" || true)"
  if [[ "$health" != "200" ]] || ! grep -q '"status":"UP"' "/tmp/${MK_TMP}_health.json"; then
    ko "Health (HTTP $health) — skip runtime jika no Docker/backend"
    SKIPPED_RUNTIME=1
    echo
    echo "Checklist manual (runtime skip):"
    for line in "$@"; do
      echo "  [ ] $line"
    done
    echo
    echo "Hasil: $pass PASS / $fail FAIL (runtime skip)"
    exit 0
  fi
  ok "Health UP"

  local login_code
  login_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_login.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/auth/login" \
    -d "{\"username\":\"$SMOKE_USER\",\"password\":\"$SMOKE_PASS\"}" || true)"
  if [[ "$login_code" == "200" ]]; then
    ok "Login $SMOKE_USER"
  else
    ko "Login (HTTP $login_code)"
  fi

  _MK4C_USER_ID="$(mk4c_py -c "import json; d=json.load(open('/tmp/${MK_TMP}_login.json')); print((d.get('user') or {}).get('id') or '')" 2>/dev/null || true)"
  if [[ -z "${_MK4C_USER_ID:-}" ]]; then
    _MK4C_USER_ID="$(grep -o '"id":[0-9]*' "/tmp/${MK_TMP}_login.json" | head -1 | cut -d: -f2 || true)"
  fi
  [[ -n "${_MK4C_USER_ID:-}" ]] && ok "User id=$_MK4C_USER_ID" || ko "User id kosong"
}

# Backup + set semua limit teller tinggi (dalam-limit happy path).
mk4c_ensure_high_limits() {
  local detail_code
  detail_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_user.json" -w "%{http_code}" \
    "$API_BASE/api/users/${_MK4C_USER_ID}" || true)"
  if [[ "$detail_code" != "200" ]]; then
    ko "GET user detail untuk limits (HTTP $detail_code)"
    return 1
  fi

  _MK4C_LIMITS_BACKUP="$(mk4c_py -c "
import json
d=json.load(open('/tmp/${MK_TMP}_user.json'))
lim=d.get('limits') or {}
print(json.dumps({
  'limitSetoran': lim.get('limitSetoran'),
  'limitPenarikan': lim.get('limitPenarikan'),
  'limitPemindahbukuan': lim.get('limitPemindahbukuan'),
  'limitPendapatan': lim.get('limitPendapatan'),
  'limitBiaya': lim.get('limitBiaya'),
  'limitKasKasanah': lim.get('limitKasKasanah'),
  'limitReversal': lim.get('limitReversal'),
}))
" 2>/dev/null || echo "")"

  local put_code
  put_code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_limits.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X PUT "$API_BASE/api/users/${_MK4C_USER_ID}/limits" \
    -d '{"limitSetoran":999999999999,"limitPenarikan":999999999999,"limitPemindahbukuan":999999999999,"limitPendapatan":999999999999,"limitBiaya":999999999999,"limitKasKasanah":999999999999,"limitReversal":999999999999}' || true)"
  if [[ "$put_code" == "200" ]]; then
    ok "Limit teller diset tinggi (backup dipulihkan di exit)"
  else
    ko "PUT limits (HTTP $put_code)"
  fi
}

# Set satu field limit rendah untuk uji overlimit; field lain tetap tinggi.
# Args: limitSetoran|limitPenarikan|... value
mk4c_set_one_limit() {
  local field="$1"
  local value="$2"
  local body
  body="$(mk4c_py -c "
import json
body={
  'limitSetoran': 999999999999,
  'limitPenarikan': 999999999999,
  'limitPemindahbukuan': 999999999999,
  'limitPendapatan': 999999999999,
  'limitBiaya': 999999999999,
  'limitKasKasanah': 999999999999,
  'limitReversal': 999999999999,
}
body['$field'] = $value
print(json.dumps(body))
")"
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_lim1.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X PUT "$API_BASE/api/users/${_MK4C_USER_ID}/limits" \
    -d "$body" >/dev/null || true
}

mk4c_restore_high_limits() {
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -H "Content-Type: application/json" \
    -X PUT "$API_BASE/api/users/${_MK4C_USER_ID}/limits" \
    -d '{"limitSetoran":999999999999,"limitPenarikan":999999999999,"limitPemindahbukuan":999999999999,"limitPendapatan":999999999999,"limitBiaya":999999999999,"limitKasKasanah":999999999999,"limitReversal":999999999999}' \
    -o "/tmp/${MK_TMP}_limhi.json" >/dev/null || true
}

# Discover NOREK_A / NOREK_B dari /api/kredit ACTIVE (atau env).
mk4c_discover_noreks() {
  if [[ -n "${NOREK_A:-}" ]]; then
    ok "NOREK_A dari env=$NOREK_A"
  else
    curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
      -o "/tmp/${MK_TMP}_kredit.json" -w "%{http_code}" \
      "$API_BASE/api/kredit" >/dev/null || true
    NOREK_A="$(mk4c_py -c "
import json
d=json.load(open('/tmp/${MK_TMP}_kredit.json'))
items=d if isinstance(d,list) else []
active=[x for x in items if x.get('status')=='ACTIVE' and x.get('nomorRekeningKredit')]
print(active[0]['nomorRekeningKredit'] if active else '')
" 2>/dev/null || true)"
    if [[ -n "${NOREK_A:-}" ]]; then
      ok "NOREK_A dari lokal ACTIVE=$NOREK_A"
    else
      ko "Tidak ada kredit ACTIVE — set NOREK_A=... atau buat kredit dulu"
    fi
  fi

  export NOREK_A
  if [[ -n "${NOREK_B:-}" ]]; then
    ok "NOREK_B dari env=$NOREK_B"
  else
    if [[ ! -f "/tmp/${MK_TMP}_kredit.json" ]]; then
      curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
        -o "/tmp/${MK_TMP}_kredit.json" "$API_BASE/api/kredit" >/dev/null || true
    fi
    NOREK_B="$(NOREK_A="${NOREK_A:-}" mk4c_py -c "
import json, os
d=json.load(open('/tmp/${MK_TMP}_kredit.json'))
items=d if isinstance(d,list) else []
a=os.environ.get('NOREK_A','')
active=[x.get('nomorRekeningKredit') for x in items if x.get('status')=='ACTIVE' and x.get('nomorRekeningKredit')]
rest=[n for n in active if n and n!=a]
print(rest[0] if rest else '')
" 2>/dev/null || true)"
    if [[ -n "${NOREK_B:-}" ]]; then
      ok "NOREK_B dari lokal ACTIVE=$NOREK_B"
    else
      skip "NOREK_B tidak tersedia (pemindahbukuan butuh 2 norek)"
    fi
  fi
  export NOREK_A NOREK_B
}

# Ambil leaf bank pertama dari endpoint bank-options.
# Args: path e.g. /api/teller/setoran/bank-options → sets COA_BANK_LEAF_ID
mk4c_discover_bank_leaf() {
  local path="$1"
  if [[ -n "${COA_BANK_LEAF_ID:-}" ]]; then
    ok "COA_BANK_LEAF_ID dari env=$COA_BANK_LEAF_ID"
    return 0
  fi
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_bank.json" -w "%{http_code}" \
    "$API_BASE$path" >/dev/null || true
  COA_BANK_LEAF_ID="$(mk4c_py -c "
import json
d=json.load(open('/tmp/${MK_TMP}_bank.json'))
items=d if isinstance(d,list) else []
print(items[0]['id'] if items else '')
" 2>/dev/null || true)"
  if [[ -n "${COA_BANK_LEAF_ID:-}" ]]; then
    ok "COA_BANK_LEAF_ID dari bank-options=$COA_BANK_LEAF_ID"
  else
    ko "bank-options kosong — mapping Master Teller non-tunai belum lengkap?"
  fi
  export COA_BANK_LEAF_ID
}

# Args: path with optional query already attached
mk4c_discover_first_coa_id() {
  local path="$1"
  local out_var="$2"
  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_coaopt.json" -w "%{http_code}" \
    "$API_BASE$path" >/dev/null || true
  local val
  val="$(mk4c_py -c "
import json
d=json.load(open('/tmp/${MK_TMP}_coaopt.json'))
items=d if isinstance(d,list) else []
print(items[0]['id'] if items else '')
" 2>/dev/null || true)"
  printf -v "$out_var" '%s' "$val"
  if [[ -n "$val" ]]; then
    ok "$out_var=$val (dari $path)"
  else
    ko "$out_var kosong dari $path"
  fi
}

# Assert mutation POSTED + txnCode + kodeTransaksi.
# Args: http_code json_file entity_key expected_xx
# entity_key: deposit|withdrawal|transfer|income|expense|movement|reversal
mk4c_assert_posted_xx() {
  local http="$1"
  local file="$2"
  local entity="$3"
  local xx="$4"
  local label="$5"

  if [[ "$http" != "201" ]]; then
    ko "$label HTTP $http (harap 201) — $(head -c 160 "$file")"
    return 1
  fi

  local result
  result="$(mk4c_py -c "
import json,sys
d=json.load(open('$file'))
ent=d.get('$entity') or {}
st=d.get('status') or ''
txn=str(ent.get('txnCode') or '')
kode=str(ent.get('kodeTransaksi') or '')
sid=ent.get('id')
ok = st=='POSTED' and txn=='$xx' and len(kode)==16 and kode.startswith('$xx') and sid
print('OK' if ok else 'BAD')
print(st)
print(txn)
print(kode)
print(sid or '')
" 2>/dev/null || echo -e "BAD\n\n\n\n")"

  local flag status txn kode sid
  flag="$(echo "$result" | sed -n '1p')"
  status="$(echo "$result" | sed -n '2p')"
  txn="$(echo "$result" | sed -n '3p')"
  kode="$(echo "$result" | sed -n '4p')"
  sid="$(echo "$result" | sed -n '5p')"

  if [[ "$flag" == "OK" ]]; then
    ok "$label POSTED txn=$txn kode=$kode id=$sid"
    LAST_KODE="$kode"
    LAST_SOURCE_ID="$sid"
    return 0
  fi
  ko "$label assert gagal status=$status txn=$txn kode=$kode"
  LAST_KODE=""
  LAST_SOURCE_ID=""
  return 1
}

# Cek jurnal AUTO by sourceType + sourceId (+ optional eventType).
mk4c_assert_jurnal() {
  local source_type="$1"
  local source_id="$2"
  local event_type="$3"
  local label="$4"

  if [[ -z "${source_id:-}" ]]; then
    ko "$label jurnal skip — sourceId kosong"
    return 1
  fi

  curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_jurnal.json" -w "%{http_code}" \
    "$API_BASE/api/pembukuan/jurnal" >/dev/null || true

  local hit
  hit="$(mk4c_py -c "
import json
d=json.load(open('/tmp/${MK_TMP}_jurnal.json'))
items=d if isinstance(d,list) else []
want_src='$source_type'
want_id=int('$source_id')
want_ev='$event_type'
for e in items:
  if e.get('sourceType')==want_src and int(e.get('sourceId') or 0)==want_id:
    if want_ev and e.get('eventType')!=want_ev:
      continue
    lines=e.get('lines') or []
    dr=sum(float(x.get('debit') or 0) for x in lines)
    cr=sum(float(x.get('credit') or 0) for x in lines)
    print('OK' if abs(dr-cr)<0.001 and dr>0 else 'UNBAL')
    print(e.get('eventType'), e.get('id'), dr, cr)
    break
else:
  print('MISS')
" 2>/dev/null || echo MISS)"

  local flag
  flag="$(echo "$hit" | sed -n '1p')"
  if [[ "$flag" == "OK" ]]; then
    ok "$label jurnal $event_type source=$source_type#$source_id — $(echo "$hit" | sed -n '2p')"
  elif [[ "$flag" == "UNBAL" ]]; then
    ko "$label jurnal tidak balance — $(echo "$hit" | sed -n '2p')"
  else
    ko "$label jurnal tidak ditemukan ($event_type / $source_type#$source_id)"
  fi
}

# Lookup + reverse by kode; assert txn 14 + jurnal.
mk4c_reverse_one() {
  local kode="$1"
  local label="$2"

  if [[ -z "${kode:-}" ]]; then
    ko "$label reverse skip — kode kosong"
    return 1
  fi

  local look
  look="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_revlook.json" -w "%{http_code}" \
    "$API_BASE/api/teller/reversal/lookup?kode=$kode" || true)"
  if [[ "$look" != "200" ]]; then
    ko "$label lookup reverse HTTP $look — $(head -c 120 "/tmp/${MK_TMP}_revlook.json")"
    return 1
  fi

  local eligible
  eligible="$(mk4c_py -c "import json; print(json.load(open('/tmp/${MK_TMP}_revlook.json')).get('eligible'))" 2>/dev/null || echo false)"
  if [[ "$eligible" != "True" && "$eligible" != "true" ]]; then
    local reason
    reason="$(mk4c_py -c "import json; print(json.load(open('/tmp/${MK_TMP}_revlook.json')).get('ineligibleReason') or '')" 2>/dev/null || true)"
    ko "$label tidak eligible: $reason"
    return 1
  fi
  ok "$label lookup eligible"

  local rev
  rev="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_rev.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE/api/teller/reversal" \
    -d "{\"kode\":\"$kode\",\"alasan\":\"smoke reverse $label\"}" || true)"

  if mk4c_assert_posted_xx "$rev" "/tmp/${MK_TMP}_rev.json" "reversal" "14" "$label reverse"; then
    mk4c_assert_jurnal "TELLER_REVERSAL" "$LAST_SOURCE_ID" "TELLER_REVERSAL" "$label reverse"
  fi
}

# Overlimit tanpa assignee → 400; kandidat jenis+nominal+limitJenis → 200.
# Args: limit_field endpoint json_body hak_jenis limit_jenis label
mk4c_overlimit_smoke() {
  local limit_field="$1"
  local endpoint="$2"
  local body="$3"
  local hak="$4"
  local limit_jenis="$5"
  local label="$6"

  echo "[OL] Overlimit $label"
  mk4c_set_one_limit "$limit_field" 1

  local code
  code="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_ol.json" -w "%{http_code}" \
    -H "Content-Type: application/json" \
    -X POST "$API_BASE$endpoint" \
    -d "$body" || true)"
  if [[ "$code" == "400" ]] && grep -qi "limit\|tukang otor\|melebihi" "/tmp/${MK_TMP}_ol.json"; then
    ok "$label overlimit tanpa assignee → 400"
  else
    ko "$label overlimit (HTTP $code) — $(head -c 140 "/tmp/${MK_TMP}_ol.json")"
  fi

  local kn_url="$API_BASE/api/otorisasi/kandidat?jenis=$hak&nominal=$OVERLIMIT_NOMINAL"
  if [[ -n "${limit_jenis:-}" ]]; then
    kn_url="${kn_url}&limitJenis=${limit_jenis}"
  fi
  local kn
  kn="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
    -o "/tmp/${MK_TMP}_olk.json" -w "%{http_code}" \
    "$kn_url" || true)"
  [[ "$kn" == "200" ]] && ok "Kandidat $hak limitJenis=$limit_jenis → 200" || ko "Kandidat $hak (HTTP $kn)"

  # Optional: REMOTE jika ada assignee ≠ self
  local assignee
  assignee="$(mk4c_py -c "
import json
d=json.load(open('/tmp/${MK_TMP}_olk.json'))
items=d if isinstance(d,list) else []
me=int('${_MK4C_USER_ID}' or 0)
for x in items:
  uid=x.get('userId') or x.get('id')
  if uid and int(uid)!=me:
    print(uid); break
" 2>/dev/null || true)"

  if [[ -n "${assignee:-}" ]]; then
    printf '%s' "$body" > "/tmp/${MK_TMP}_ol_body.json"
    mk4c_py -c "
import json
b=json.load(open('/tmp/${MK_TMP}_ol_body.json'))
b['assigneeUserId']=int('$assignee')
b['jalur']='REMOTE'
json.dump(b, open('/tmp/${MK_TMP}_ol_body2.json','w'))
" 2>/dev/null || true
    local code2
    code2="$(curl -sS -c "$COOKIE_JAR" -b "$COOKIE_JAR" \
      -o "/tmp/${MK_TMP}_ol2.json" -w "%{http_code}" \
      -H "Content-Type: application/json" \
      -X POST "$API_BASE$endpoint" \
      -d @"/tmp/${MK_TMP}_ol_body2.json" || true)"
    if [[ "$code2" == "202" ]] && grep -q 'MENUNGGU_OTOR' "/tmp/${MK_TMP}_ol2.json"; then
      ok "$label overlimit REMOTE → 202 MENUNGGU_OTOR"
    else
      ko "$label overlimit REMOTE (HTTP $code2) — $(head -c 140 "/tmp/${MK_TMP}_ol2.json")"
    fi
  else
    skip "$label REMOTE skip — tidak ada kandidat lain (limit assignee / hak)"
  fi

  mk4c_restore_high_limits
}

mk4c_finish() {
  echo
  echo "Hasil: $pass PASS / $fail FAIL"
  if [[ "$fail" -gt 0 ]]; then
    exit 1
  fi
  exit 0
}
