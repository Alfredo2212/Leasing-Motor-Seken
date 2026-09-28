#!/usr/bin/env bash
# Jalankan smoke Section 1.2 berurutan (1.2.1 lalu 1.2.2)
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo ">>> Phase 1.2.1"
bash "$ROOT_DIR/scripts/smoke-1.2.1.sh"
echo
echo ">>> Phase 1.2.2"
bash "$ROOT_DIR/scripts/smoke-1.2.2.sh"
echo
echo "Section 1.2 smoke selesai."
