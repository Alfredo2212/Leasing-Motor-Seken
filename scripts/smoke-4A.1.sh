#!/usr/bin/env bash
# Smoke Section 4A.1 — Setoran + Master Teller gate (gabungan)
# Usage: ./scripts/smoke-4A.1.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "== Smoke Section 4A.1 =="
bash "$ROOT_DIR/scripts/smoke-4A.1.1.sh"
bash "$ROOT_DIR/scripts/smoke-4A.1.2.sh"
echo
echo "Section 4A.1 smoke scripts selesai (runtime skip OK jika no Docker)."
