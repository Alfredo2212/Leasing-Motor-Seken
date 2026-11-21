#!/usr/bin/env bash
# PHASE 18.3 — Bantuan catalog + factory wipe amankan master cabang/RAK
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-18.3 Bantuan + factory wipe cabang/RAK =="

echo "[1] FactoryWipe PRESERVE cabang/RAK"
FW=backend/src/main/java/com/motokredit/license/service/FactoryWipeService.java
test -f "$FW" || ko "FactoryWipeService hilang"
grep -q 'PRESERVE_CABANG_RAK_TABLES' "$FW" || ko "PRESERVE_CABANG_RAK_TABLES hilang"
grep -q '"master_cabang"' "$FW" || ko "master_cabang tidak di PRESERVE"
grep -q '"chart_of_accounts"' "$FW" || ko "chart_of_accounts tidak di PRESERVE"
grep -q 'master cabang hilang' "$FW" || ko "assert postcondition cabang hilang"
grep -q 'transaksi_persediaan' "$FW" || ko "CLEAR belum include transaksi_persediaan"
# pastikan tidak ada di CLEAR_TABLES literal truncate list sebagai preserve
python3 - <<'PY' || ko "master_cabang ikut CLEAR"
from pathlib import Path
import re
text = Path("backend/src/main/java/com/motokredit/license/service/FactoryWipeService.java").read_text()
# extract CLEAR_TABLES list block
m = re.search(r'CLEAR_TABLES\s*=\s*List\.of\((.*?)\);', text, re.S)
assert m, "CLEAR_TABLES tidak ditemukan"
block = m.group(1)
for forbidden in ["master_cabang", "kehadiran_points", "license_branch_redeems", "user_laporan_scope"]:
    if f'"{forbidden}"' in block:
        raise SystemExit(forbidden)
print("clear_ok")
PY
ok "preserve cabang/RAK"

echo "[2] Unit test FactoryWipeClearTablesTest (tanpa Mockito)"
(cd backend && mvn -q -Dtest=FactoryWipeClearTablesTest test) || ko "FactoryWipeClearTablesTest gagal"
ok "FactoryWipeClearTablesTest"

echo "[3] Guide bantuan muncul di katalog"
for f in \
  frontend/src/bantuan/catalog/lisensi.ts \
  frontend/src/bantuan/catalog/persediaan.ts \
  frontend/src/bantuan/catalog/laporan-persediaan.ts; do
  test -f "$f" || ko "$f hilang"
done
grep -q 'LISENSI_GUIDE' frontend/src/bantuan/catalog/index.ts || ko "LISENSI_GUIDE tidak di index"
grep -q 'PERSEDIAAN_GUIDE' frontend/src/bantuan/catalog/index.ts || ko "PERSEDIAAN_GUIDE tidak di index"
grep -q 'LAPORAN_PERSEDIAAN_GUIDE' frontend/src/bantuan/catalog/index.ts || ko "LAPORAN_PERSEDIAAN_GUIDE tidak di index"
grep -q 'tab-cabang' frontend/src/bantuan/catalog/master-operasional.ts || ko "guide Cabang hilang"
grep -q 'tab-kehadiran' frontend/src/bantuan/catalog/master-operasional.ts || ko "guide Kehadiran hilang"
grep -q 'coa-rak' frontend/src/bantuan/catalog/master-pembukuan.ts || ko "guide RAK hilang"
grep -q 'tab-persediaan' frontend/src/bantuan/catalog/master-pembukuan.ts || ko "guide Persediaan master hilang"
grep -q 'KODE_CABANG' frontend/src/bantuan/catalog/penomoran.ts || ko "guide penomoran cabang hilang"
grep -q 'Factory wipe unlock CORE' frontend/src/bantuan/catalog/eod.ts \
  || grep -q 'Factory wipe' frontend/src/bantuan/catalog/eod.ts \
  || ko "note factory wipe di EOD hilang"
ok "bantuan catalog"

echo "[4] Matriks §9.10 [x]"
grep -q '§9.10 Bantuan + factory wipe cabang | 18.3 | \[x\]' PLAYBOOK-IMPLEMENTASI-XENTRIX.md \
  || ko "matriks 18.3 belum [x]"
ok "matriks"

echo
echo "PASS smoke-18.3"
