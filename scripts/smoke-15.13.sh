#!/usr/bin/env bash
# PHASE 15.13 — Pixel §19.10 Kehadiran + §19.12 Collector
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.13 Pixel Kehadiran + Collector §19.10 / §19.12 =="

echo "[1] FE Kehadiran — Cabang di depan + URL/export"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanKehadiranPage.tsx \
  || ko "Kehadiran tanpa CabangFilterSelect"
grep -q 'useCabangFilter' frontend/src/pages/pelaporan/LaporanKehadiranPage.tsx \
  || ko "Kehadiran tanpa useCabangFilter"
grep -q 'Reset' frontend/src/pages/pelaporan/LaporanKehadiranPage.tsx || ko "Kehadiran tanpa Reset"
grep -q 'cabang' frontend/src/api/laporanKehadiran.ts || ko "API kehadiran tanpa cabang"
grep -q 'Cabang:' frontend/src/utils/laporanKehadiranExport.ts || ko "Export kehadiran tanpa meta Cabang"
grep -q 'laporan-kehadiran_' frontend/src/utils/laporanKehadiranExport.ts \
  || ko "Filename kehadiran hilang"
ok "Kehadiran FE §19.10"

echo "[2] FE Collector — Cabang + kolom 000 + kembali bawa query"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/LaporanCollectorListPage.tsx \
  || ko "Collector tanpa CabangFilterSelect"
grep -q 'showKolomCabang' frontend/src/pages/pelaporan/LaporanCollectorListPage.tsx \
  || ko "Collector tanpa kolom 000"
grep -q 'cabang' frontend/src/api/laporanCollector.ts || ko "API collector tanpa cabang"
grep -q 'searchParams' frontend/src/pages/pelaporan/LaporanCollectorDetailPage.tsx \
  || ko "Detail collector tanpa return query"
ok "Collector FE §19.12"

echo "[3] BE Kehadiran — titik absen + scope ML"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/kehadiran/web/LaporanKehadiranController.java \
  || ko "Kehadiran controller tanpa scope ML"
grep -q 'LaporanKehadiranCabangSupport' \
  backend/src/main/java/com/motokredit/kehadiran/service/LaporanKehadiranService.java \
  || ko "Kehadiran service tanpa dimensi titik"
grep -q 'matchesTitikAbsen' \
  backend/src/main/java/com/motokredit/laporan/common/LaporanKehadiranCabangSupport.java \
  || ko "Helper titik absen hilang"
ok "Kehadiran BE titik absen"

echo "[4] BE Collector — cabang kontrak + export meta"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/collector/web/LaporanCollectorController.java \
  || ko "Collector controller tanpa scope ML"
grep -q 'LaporanCollectorCabangSupport' \
  backend/src/main/java/com/motokredit/collector/service/LaporanCollectorService.java \
  || ko "Collector service tanpa slice kontrak"
grep -q 'listCabang' \
  backend/src/main/java/com/motokredit/collector/web/dto/LaporanCollectorListItem.java \
  || ko "DTO collector tanpa listCabang"
grep -q 'Cabang:' backend/src/main/java/com/motokredit/collector/service/LaporanCollectorExportWriter.java \
  || ko "Export collector tanpa meta Cabang"
ok "Collector BE kontrak"

echo "[5] Edge pool tetap company-wide (tanpa laporanScope)"
! grep -q 'laporanScopeService' backend/src/main/java/com/motokredit/collector/service/CollectorPoolQuery.java \
  || ko "CollectorPoolQuery tidak boleh filter ML"
ok "Edge Collector pool company-wide"

echo "[6] Keys ML KEHADIRAN + LAPORAN_COLLECTOR"
grep -q 'KEHADIRAN' backend/src/main/java/com/motokredit/access/LaporanScopeKeys.java \
  || ko "Key KEHADIRAN hilang"
grep -q 'LAPORAN_COLLECTOR' backend/src/main/java/com/motokredit/access/LaporanScopeKeys.java \
  || ko "Key LAPORAN_COLLECTOR hilang"
ok "ML keys"

echo "[7] Unit test dimensi"
cd "$ROOT/backend"
mvn -q -Dtest=LaporanKehadiranCabangSupportTest,LaporanCollectorCabangSupportTest test
ok "Unit test cabang PASS"

echo "[8] Regresi kerangka 15.3"
cd "$ROOT"
./scripts/smoke-15.3.sh >/dev/null
ok "smoke-15.3 masih PASS"

echo "== smoke-15.13 PASS =="