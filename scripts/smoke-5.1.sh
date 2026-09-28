#!/usr/bin/env bash
# Alias Section 5.1 → smoke-5.1.1.sh (fase aktif)
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec "$SCRIPT_DIR/smoke-5.1.1.sh" "$@"
