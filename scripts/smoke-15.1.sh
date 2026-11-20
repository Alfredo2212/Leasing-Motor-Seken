#!/usr/bin/env bash
# PHASE 15.1 — CIF/Nasabah company-wide §16 (BEBAS; tanpa filter Cabang)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT/backend"

echo "== smoke-15.1 CIF company-wide §16 =="

echo "[1] Master debitur tanpa kode_cabang"
! grep -qi 'kode_cabang\|kodeCabang' src/main/java/com/motokredit/debitur/domain/Debitur.java \
  || ko "Debitur punya field cabang (dilarang §16)"
! grep -qi 'kode_cabang' src/main/resources/db/migration/V9__debitur_nasabah.sql \
  || ko "V9 debitur punya kode_cabang"
grep -q 'uq_debitur_nik\|UNIQUE.*(nik)' src/main/resources/db/migration/V9__debitur_nasabah.sql \
  || ko "V9 tanpa UNIQUE NIK company-wide"
ok "Schema CIF company-wide + NIK unik"

echo "[2] List/lookup debitur tanpa filter cabang"
! grep -qi 'kodeCabang\|kode_cabang\|homeBranch\|home_branch' \
  src/main/java/com/motokredit/debitur/service/DebiturService.java \
  || ko "DebiturService memotong by cabang"
! grep -qi 'kodeCabang\|cabang' \
  src/main/java/com/motokredit/debitur/web/DebiturController.java \
  || ko "DebiturController expose filter cabang"
grep -q 'findAllByOrderByCreatedAtDesc\|list(' \
  src/main/java/com/motokredit/debitur/service/DebiturService.java \
  || ko "DebiturService.list hilang"
ok "API list/lookup company-wide"

echo "[3] Laporan Nasabah BEBAS (tanpa Cabang)"
CTRL="src/main/java/com/motokredit/laporan/nasabah/web/LaporanNasabahController.java"
test -f "$CTRL" || ko "LaporanNasabahController hilang"
! grep -qi 'cabang\|kodeCabang\|kode_cabang' "$CTRL" \
  || ko "LaporanNasabahController punya param cabang"
PAGE="../frontend/src/pages/pelaporan/LaporanNasabahPage.tsx"
test -f "$PAGE" || ko "LaporanNasabahPage hilang"
! grep -qi 'cabang\|Cabang\|kode_cabang' "$PAGE" \
  || ko "LaporanNasabahPage punya kontrol Cabang"
! grep -qi 'cabang\|Cabang' ../frontend/src/api/laporanNasabah.ts \
  || ko "laporanNasabah.ts punya cabang"
! grep -qi 'cabang\|Cabang' ../frontend/src/pages/NasabahPage.tsx \
  || ko "NasabahPage punya filter Cabang"
ok "List + Laporan Nasabah tanpa dropdown Cabang"

echo "[4] Kredit/norek cabang kontrak = home pengaju (Setuju)"
grep -q 'resolveCabangKontrak' \
  src/main/java/com/motokredit/loan/service/DroppingAktivasiService.java \
  || ko "resolveCabangKontrak hilang"
grep -q 'getHomeBranch\|homeBranch' \
  src/main/java/com/motokredit/loan/service/DroppingAktivasiService.java \
  || ko "cabang kontrak tidak pakai home pengaju"
ok "Mutasi kredit/norek = home pengaju"

echo "[5] KOL CIF company-wide (agregat, tanpa ubah rumus cabang)"
test -f src/main/resources/db/migration/V91__kol_cif.sql || ko "V91__kol_cif.sql hilang"
! grep -qi 'kode_cabang' src/main/resources/db/migration/V91__kol_cif.sql \
  || ko "V91 memotong KOL by cabang"
ok "KOL CIF company-wide"

echo "== smoke-15.1 PASS =="
