#!/usr/bin/env bash
# PHASE 18.1 — Wipe Manual Debet + pastikan EOD 1b (CORE §0 no.42h/43a; Cabang §13.12)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-18.1 Wipe Manual Debet + EOD closeout 1b =="

echo "[1] Migrasi V140 wipe menu + backfill tag"
test -f backend/src/main/resources/db/migration/V140__wipe_manual_debet_menu_and_tag_backfill.sql \
  || ko "V140 hilang"
grep -q "DELETE FROM user_menus" \
  backend/src/main/resources/db/migration/V140__wipe_manual_debet_menu_and_tag_backfill.sql \
  || ko "hapus grant menu hilang"
grep -q "MANUAL_DEBET_ANGSURAN" \
  backend/src/main/resources/db/migration/V140__wipe_manual_debet_menu_and_tag_backfill.sql \
  || ko "menu_code wipe hilang"
grep -q "kode_cabang = '001'" \
  backend/src/main/resources/db/migration/V140__wipe_manual_debet_menu_and_tag_backfill.sql \
  || ko "backfill tag hilang"
grep -q 'phase_18_1_wipe_manual_debet' \
  backend/src/main/resources/db/migration/V140__wipe_manual_debet_menu_and_tag_backfill.sql \
  || ko "meta phase_18_1 hilang"
ok "V140"

echo "[2] API/UI produksi Manual Debet hilang"
! test -f backend/src/main/java/com/motokredit/transaksi/web/ManualDebetController.java \
  || ko "ManualDebetController masih ada"
! test -f backend/src/main/java/com/motokredit/transaksi/service/ManualDebetService.java \
  || ko "ManualDebetService masih ada"
! test -f frontend/src/pages/proses/ManualDebetPage.tsx \
  || ko "ManualDebetPage masih ada"
! test -f frontend/src/api/manualDebet.ts \
  || ko "api/manualDebet.ts masih ada"
! grep -q 'manual-debet' frontend/src/App.tsx \
  || ko "route /proses/manual-debet masih di App"
! grep -q 'MANUAL_DEBET_ANGSURAN' frontend/src/layout/AppShell.tsx \
  || ko "menu AppShell masih ada"
! grep -q 'MANUAL_DEBET_ANGSURAN' frontend/src/pages/proses/ProsesPinjamHubPage.tsx \
  || ko "hub Admin Kredit masih ada MD"
! grep -q "'MANUAL_DEBET_ANGSURAN'" frontend/src/access/menuCatalog.ts \
  || ko "menuCatalog masih assignable MD"
! grep -q 'MANUAL_DEBET_ANGSURAN,' backend/src/main/java/com/motokredit/access/MenuCodes.java \
  || ko "MenuCodes.ASSIGNABLE masih berisi MD"
ok "produksi wipe"

echo "[3] Histori MANUAL_DEBET tetap dilabel"
grep -q 'SUMBER_MANUAL_DEBET' \
  backend/src/main/java/com/motokredit/eod/domain/AutoDebetAllocation.java \
  || ko "konstanta SUMBER_MANUAL_DEBET hilang"
grep -q 'SUMBER_MANUAL_DEBET' \
  backend/src/main/java/com/motokredit/laporan/nominatif/service/NominatifKreditService.java \
  || ko "Nominatif belum label MANUAL_DEBET"
grep -q "case 'MANUAL_DEBET'" frontend/src/pages/pelaporan/NominatifKreditDetailPage.tsx \
  || ko "UI Nominatif belum label Manual Debet"
grep -q "case 'MANUAL_DEBET'" frontend/src/utils/nominatifExport.ts \
  || ko "export Nominatif belum label Manual Debet"
ok "label histori"

echo "[4] EOD 1b closeout masih hidup (prasyarat 13.11)"
test -f backend/src/main/java/com/motokredit/eod/service/EodCloseoutService.java \
  || ko "EodCloseoutService hilang"
grep -q 'eodCloseoutService.run' \
  backend/src/main/java/com/motokredit/eod/service/EodService.java \
  || ko "pipeline EOD belum panggil closeout 1b"
grep -q 'SRC_EOD_CLOSEOUT' \
  backend/src/main/java/com/motokredit/accounting/domain/JournalEventTypes.java \
  || ko "SRC_EOD_CLOSEOUT hilang"
ok "EOD 1b"

echo "[5] Bantuan guide MD tidak di katalog"
! test -f frontend/src/bantuan/catalog/manual-debet.ts \
  || ko "guide manual-debet.ts masih ada"
! grep -q 'MANUAL_DEBET_GUIDE' frontend/src/bantuan/catalog/index.ts \
  || ko "HELP_CATALOG masih import MD guide"
ok "bantuan wipe"

echo "[6] Compile backend + NominatifKreditServiceTest"
(cd backend && mvn -q -Dtest=NominatifKreditServiceTest test) || ko "mvn test gagal"
ok "NominatifKreditServiceTest"

echo
echo "PASS smoke-18.1"
