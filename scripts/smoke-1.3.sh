#!/usr/bin/env bash
# Smoke Section 1.3 — jalankan semua Phase 1.3.x
# Usage: chmod +x scripts/smoke-1.3.sh && ./scripts/smoke-1.3.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "== Smoke Section 1.3 — Akses (Menu / HAK / Limit) =="
echo

bash "$ROOT_DIR/scripts/smoke-1.3.1.sh"
echo
bash "$ROOT_DIR/scripts/smoke-1.3.2.sh"
echo
bash "$ROOT_DIR/scripts/smoke-1.3.3.sh"

echo
echo "== Section 1.3 SEMUA PHASE PASS =="
