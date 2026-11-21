#!/usr/bin/env bash
# PHASE 19.2 — VPS + Cloudflare arah dokumen (EDGE §6.5–§6.7)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-19.2 VPS + Cloudflare arah =="

DOC=docs/lab-edge/02-vps-cloudflare-arah.md
NOTE=scripts/notes/phase-19.2-checklist.md
IDX=docs/lab-edge/README.md

echo "[1] Artefak"
test -f "$DOC" || ko "02-vps-cloudflare-arah hilang"
test -f "$NOTE" || ko "phase-19.2-checklist hilang"
grep -q '02-vps-cloudflare-arah' "$IDX" || ko "README belum indeks 02"
ok "artefak"

echo "[2] Align §6.5 — Edge only, CF front door, Core outbound"
grep -qi 'EDGE saja\|Edge only\|EDGE saja' "$DOC" || ko "Edge-only hilang"
grep -qi 'Cloudflare' "$DOC" || ko "Cloudflare hilang"
grep -qi 'tidak.*expose\|inbound publik ditutup\|tanpa port publik' "$DOC" \
  || ko "larangan expose Core hilang"
grep -qi 'API key' "$DOC" || ko "API key hilang"
grep -qi 'DigitalOcean' "$DOC" || ko "rekomendasi DO hilang"
ok "§6.5"

echo "[3] Lab 2 PC topologi (keputusan manusia)"
grep -q 'PC-B' "$DOC" || ko "PC-B (Edge) hilang"
grep -q 'PC-A' "$DOC" || ko "PC-A (CORE) hilang"
ok "topologi lab"

echo "[4] §6.7 tetap open — tidak mengunci vendor/domain"
grep -q '§6.7' "$DOC" || ko "pointer §6.7 hilang"
grep -qiE 'Open|open' "$DOC" || ko "status open hilang"
# pastikan tidak mengklaim domain/vendor final terkunci
! grep -qiE 'vendor terkunci|domain terkunci|DigitalOcean wajib' "$DOC" \
  || ko "dokumen mengunci vendor/domain"
ok "open infra"

echo "[5] Prasyarat 19.1 disebut"
grep -q '19.1' "$DOC" || ko "prasyarat 19.1 hilang"
ok "prasyarat"

echo
echo "PASS smoke-19.2"
