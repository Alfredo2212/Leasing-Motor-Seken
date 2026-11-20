#!/usr/bin/env bash
# PHASE 15.11 — Pixel §19.8 Nominatif / Angsuran / Agunan / Transaksi
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-15.11 Pixel batch §19.8 =="

echo "[1] Nominatif — Cabang, URL, export, detail"
grep -q 'useCabangFilter' frontend/src/pages/pelaporan/NominatifKreditPage.tsx || ko "Nominatif hook"
grep -q 'CabangFilterSelect' frontend/src/pages/pelaporan/NominatifKreditPage.tsx || ko "Nominatif Cabang UI"
grep -q 'showKolomCabang' frontend/src/pages/pelaporan/NominatifKreditPage.tsx || ko "Nominatif kolom 000"
grep -q 'cabang' frontend/src/api/nominatifKredit.ts || ko "Nominatif API cabang"
grep -q 'Cabang:' frontend/src/utils/nominatifExport.ts || ko "Nominatif export meta"
grep -q 'laporan-nominatif-\${p}-\${c}' frontend/src/utils/nominatifExport.ts || ko "Nominatif filename"
grep -q 'cabang' frontend/src/pages/pelaporan/NominatifKreditDetailPage.tsx || ko "Nominatif detail back"
ok "Nominatif"

echo "[2] Angsuran — cabang + tab URL + tabs + collection API"
grep -q 'useCabangFilter' frontend/src/pages/pelaporan/LaporanAngsuranPage.tsx || ko "Angsuran hook"
grep -q "p.set('tab'" frontend/src/pages/pelaporan/LaporanAngsuranPage.tsx || ko "Angsuran tab URL"
grep -q 'cabang' frontend/src/api/collection.ts || ko "Collection API cabang"
grep -q 'kodeCabang' frontend/src/api/collection.ts || ko "Collection item kodeCabang"
grep -q 'showKolomCabang' frontend/src/pages/CollectionJtoPage.tsx || ko "JTO kolom 000"
grep -q 'Cabang:' frontend/src/utils/laporanAngsuranExport.ts || ko "Angsuran export meta"
grep -q 'laporan-angsuran-\${meta.tab}-\${tgl}-\${cab}' frontend/src/utils/laporanAngsuranExport.ts \
  || ko "Angsuran filename tab+cabang"
ok "Angsuran"

echo "[3] Agunan — cabang + export + detail"
grep -q 'useCabangFilter' frontend/src/pages/pelaporan/LaporanAgunanPage.tsx || ko "Agunan hook"
grep -q 'cabang' frontend/src/api/laporanAgunan.ts || ko "Agunan API"
grep -q 'Cabang:' frontend/src/utils/laporanAgunanExport.ts || ko "Agunan export meta"
grep -q 'laporan-agunan-\${tgl}-\${c}' frontend/src/utils/laporanAgunanExport.ts || ko "Agunan filename"
grep -q 'cabang' frontend/src/pages/pelaporan/LaporanAgunanDetailPage.tsx || ko "Agunan detail back"
ok "Agunan"

echo "[4] Transaksi — cabang + export + detail"
grep -q 'useCabangFilter' frontend/src/pages/pelaporan/LaporanTransaksiPage.tsx || ko "Transaksi hook"
grep -q 'cabang' frontend/src/api/laporanTransaksi.ts || ko "Transaksi API"
grep -q 'Cabang:' frontend/src/utils/laporanTransaksiExport.ts || ko "Transaksi export meta"
grep -q 'laporan-transaksi-\${f}_\${t}-\${c}' frontend/src/utils/laporanTransaksiExport.ts || ko "Transaksi filename"
grep -q 'cabang' frontend/src/pages/pelaporan/LaporanTransaksiDetailPage.tsx || ko "Transaksi detail back"
ok "Transaksi"

echo "[5] BE scope ML (keempat controller + collection)"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/laporan/nominatif/web/NominatifKreditController.java \
  || ko "Nominatif BE scope"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/collection/web/CollectionJtoController.java \
  || ko "JTO BE scope"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/laporan/agunan/web/LaporanAgunanController.java \
  || ko "Agunan BE scope"
grep -q 'laporanScopeService' \
  backend/src/main/java/com/motokredit/laporan/transaksi/web/LaporanTransaksiController.java \
  || ko "Transaksi BE scope"
ok "BE laporanScopeService"

echo "[6] Regresi kerangka 15.3"
./scripts/smoke-15.3.sh >/dev/null
ok "smoke-15.3 masih PASS"

echo "== smoke-15.11 PASS =="