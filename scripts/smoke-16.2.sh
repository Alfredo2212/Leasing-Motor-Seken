#!/usr/bin/env bash
# PHASE 16.2 — Denah Origin = Kehadiran terdekat (EDGE §3.5; Cabang §8)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-16.2 Denah Origin nearest =="

echo "[1] nearestOrigin + haversine di DenahLokasiService"
grep -q 'nearestOrigin' \
  backend/src/main/java/com/motokredit/denah/service/DenahLokasiService.java \
  || ko "nearestOrigin hilang"
grep -q 'haversineMeters' \
  backend/src/main/java/com/motokredit/denah/service/DenahLokasiService.java \
  || ko "haversineMeters hilang"
grep -q 'requireOriginCandidates\|listPushable' \
  backend/src/main/java/com/motokredit/denah/service/DenahLokasiService.java \
  || ko "kandidat Origin belum dari listPushable"
! grep -q 'DEFAULT_KODE_CABANG' \
  backend/src/main/java/com/motokredit/denah/service/DenahLokasiService.java \
  || ko "Origin masih hardcoded DEFAULT_KODE_CABANG"
ok "Denah nearest Origin"

echo "[2] Generate memakai Origin per destination"
grep -q 'nearestOrigin(origins' \
  backend/src/main/java/com/motokredit/denah/service/DenahLokasiService.java \
  || ko "generate belum nearest per titik"
grep -q 'MSG_ORIGIN' \
  backend/src/main/java/com/motokredit/denah/service/DenahLokasiService.java \
  || ko "MSG_ORIGIN hilang"
ok "Generate loop"

echo "[3] Unit test nearest + tie-break + kosong"
cd "$ROOT/backend"
mvn -q -Dtest=DenahOriginNearestTest test
ok "DenahOriginNearestTest PASS"

echo "[4] Regresi 16.1 masih hijau"
cd "$ROOT"
./scripts/smoke-16.1.sh >/dev/null
ok "smoke-16.1 regresi"

echo "== smoke-16.2 PASS =="
