#!/usr/bin/env bash
# PHASE 19.3 — VPN MikroTik arah dokumen (EDGE §6.6)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "== smoke-19.3 VPN MikroTik arah =="

DOC=docs/lab-edge/03-vpn-mikrotik-arah.md
NOTE=scripts/notes/phase-19.3-checklist.md
IDX=docs/lab-edge/README.md

echo "[1] Artefak"
test -f "$DOC" || ko "03-vpn-mikrotik-arah hilang"
test -f "$NOTE" || ko "phase-19.3-checklist hilang"
grep -q '03-vpn-mikrotik-arah' "$IDX" || ko "README belum indeks 03"
ok "artefak"

echo "[2] Align §6.6"
grep -qi 'MikroTik' "$DOC" || ko "MikroTik hilang"
grep -qi 'subnet' "$DOC" || ko "subnet hilang"
grep -qiE 'WireGuard|IPsec' "$DOC" || ko "jenis tunnel hilang"
grep -qi 'ZeroTier' "$DOC" || ko "alternatif ZeroTier hilang"
grep -qi 'tidak menggantikan Edge\|tidak.*menggantikan Edge' "$DOC" \
  || ko "pisah jalur Edge hilang"
ok "§6.6"

echo "[3] Bukan runbook klik / bukan coding"
grep -qiE 'bukan panduan klik|bukan.*klik|di luar' "$DOC" || ko "batas klik hilang"
! grep -qiE 'WinBox step-by-step|klik menu.*PPP' "$DOC" \
  || ko "terlalu detail klik vendor"
ok "batas scope"

echo "[4] Diagram dua jalur §6.1"
grep -q 'Cloudflare' "$DOC" || ko "jalur B Cloudflare hilang di diagram"
grep -qi 'tunnel VPN\|VPN' "$DOC" || ko "tunnel VPN hilang"
ok "dua jalur"

echo
echo "PASS smoke-19.3"
