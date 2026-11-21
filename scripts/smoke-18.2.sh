#!/usr/bin/env bash
# PHASE 18.2 — Audit silang coverage playbook vs blueprint (dokumen)
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
PB=PLAYBOOK-IMPLEMENTASI-XENTRIX.md

echo "== smoke-18.2 Audit coverage matriks Section 20 =="

echo "[1] Artefak audit + playbook v1.4"
test -f scripts/notes/phase-18.2-coverage-audit.md || ko "audit note hilang"
grep -q 'PHASE 18.2' scripts/notes/phase-18.2-coverage-audit.md || ko "judul audit hilang"
grep -q '^> \*\*Status:\*\* v1.4' "$PB" || ko "playbook belum v1.4"
grep -q '| 1.4 | 2026-11-21 |' "$PB" || ko "riwayat 1.4 hilang"
ok "dokumen"

echo "[2] Matriks §20 punya kolom Status"
for sec in '20.1 EDGE' '20.2 Cabang' '20.3 Persediaan' '20.4 HQ' '20.5 CORE'; do
  grep -q "### $sec" "$PB" || ko "section $sec hilang"
done
# Header tabel Status muncul di tiap subsection Must
count=$(grep -c '| Spek | Phase | Status |' "$PB" || true)
test "$count" -ge 5 || ko "kolom Status kurang (punya $count, butuh ≥5)"
ok "header Status"

echo "[3] Tidak ada baris Must tanpa Status dikenal"
# Ambil baris data matriks (pipe table) di Section 20 sampai 20.6 selesai — cek status token
python3 - <<'PY' || ko "ada baris matriks tanpa status valid"
from pathlib import Path
import re
text = Path("PLAYBOOK-IMPLEMENTASI-XENTRIX.md").read_text(encoding="utf-8")
start = text.find("## Section 20 — Matriks coverage")
end = text.find("## Section 21 —")
assert start >= 0 and end > start, "Section 20/21 marker hilang"
block = text[start:end]
# data rows only
rows = []
for line in block.splitlines():
    if not line.startswith("| "):
        continue
    if line.startswith("| Spek ") or line.startswith("| Item ") or line.startswith("| ---"):
        continue
    cols = [c.strip() for c in line.strip("|").split("|")]
    if len(cols) < 3:
        raise SystemExit(f"kolom kurang: {line}")
    status = cols[-1]
    if status not in {"[x]", "parking", "ops", "skip", "ditunda", "phase"}:
        raise SystemExit(f"status tidak dikenal: {status!r} | {line}")
    rows.append(status)
# Must-ish coded rows should include at least several [x]
if rows.count("[x]") < 30:
    raise SystemExit(f"terlalu sedikit [x]: {rows.count('[x]')}")
# No empty
print(f"rows={len(rows)} x={rows.count('[x]')} parking={rows.count('parking')}")
PY
ok "status valid"

echo "[4] Parking lot §0.6 + audit note selaras"
grep -q 'Format string token exact' "$PB" || ko "parking §0.6 hilang di playbook"
grep -q 'Multi-Edge' scripts/notes/phase-18.2-coverage-audit.md || ko "Multi-Edge tidak dicatat"
grep -q 'Cabang §10' scripts/notes/phase-18.2-coverage-audit.md || ko "Cabang §10 open tidak dicatat"
grep -q 'HQ §8' scripts/notes/phase-18.2-coverage-audit.md || ko "HQ §8 open tidak dicatat"
ok "parking lot"

echo "[5] Blueprint companion ada (cek balik)"
for f in BLUEPRINT-CORE-XENTRIX.md BLUEPRINT-EDGE-XENTRIX.md BLUEPRINT-CABANG-XENTRIX.md BLUEPRINT-HQ-XENTRIX.md BLUEPRINT-PERSEDIAAN-XENTRIX.md; do
  test -f "$f" || ko "$f hilang"
done
ok "companion MD"

echo "[6] Closeout Manual Debet tercatat [x]"
grep -q 'Manual Debet wipe / EOD 1b / PAID_OFF | 13.11; 18.1 | \[x\]' "$PB" \
  || ko "baris MD wipe belum [x]"
ok "18.1 di matriks"

echo
echo "PASS smoke-18.2"
