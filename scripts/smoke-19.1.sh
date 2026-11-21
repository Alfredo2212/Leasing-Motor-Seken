#!/usr/bin/env bash
# PHASE 19.1 — Lab Fase 1–2 checklist dokumen (EDGE §6.1–§6.4)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-19.1 Lab 2-PC checklist =="

DOC=docs/lab-edge/01-lab-2pc-checklist.md
IDX=docs/lab-edge/README.md
NOTE=scripts/notes/phase-19.1-checklist.md

echo "[1] Artefak dokumen ada"
test -f "$IDX" || ko "README lab-edge hilang"
test -f "$DOC" || ko "01-lab-2pc-checklist hilang"
test -f "$NOTE" || ko "phase-19.1-checklist hilang"
ok "artefak"

echo "[2] Align EDGE §6.4 / Fase 1–2"
grep -q 'Fase 1' "$DOC" || ko "Fase 1 hilang"
grep -q 'Fase 2' "$DOC" || ko "Fase 2 hilang"
grep -q 'IP-EDGE' "$DOC" || grep -q 'IP-Windows' "$DOC" || ko "URL IP Edge hilang"
grep -q 'localhost' "$DOC" || ko "peringatan localhost hilang"
grep -q 'WIB' "$DOC" || ko "NTP/WIB hilang"
grep -q 'Push User' "$DOC" || ko "Push User hilang"
grep -q 'Tarik sekarang' "$DOC" || ko "Tarik sekarang hilang"
grep -q 'insecure origin\|HTTP' "$DOC" || ko "peringatan HTTP HP hilang"
grep -q '10 dtk\|~10' "$DOC" || ko "otor poll ~10 dtk hilang"
ok "isi §6.4"

echo "[3] Port default monorepo disebut"
grep -q '8090' "$DOC" || ko "port EDGE API 8090 hilang di checklist"
grep -q '5174' "$DOC" || ko "port EDGE UI 5174 hilang"
grep -q '8090' "$IDX" || ko "port 8090 hilang di README"
ok "port"

echo "[4] Out of scope 19.2 tidak di-claim selesai di 19.1"
! grep -qiE 'DigitalOcean|Cloudflare proxy|MikroTik tunnel' "$DOC" \
  || ko "checklist 19.1 memuat detail 19.2/19.3"
ok "batas phase"

echo "[5] Cek balik pointer playbook Sources"
grep -q 'EDGE §6.1–§6.4\|EDGE §6.3–§6.4' PLAYBOOK-IMPLEMENTASI-XENTRIX.md \
  || ko "playbook 19.1 Sources tidak sejalan"
ok "playbook pointer"

echo
echo "PASS smoke-19.1"
