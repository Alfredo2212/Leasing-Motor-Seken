#!/usr/bin/env bash
# PHASE 19.x — jalankan semua smoke lab ops EDGE
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "==== smoke-19 aggregate ===="
./scripts/smoke-19.1.sh
echo
./scripts/smoke-19.2.sh
echo
./scripts/smoke-19.3.sh
echo
echo "==== PASS smoke-19 (1+2+3) ===="
