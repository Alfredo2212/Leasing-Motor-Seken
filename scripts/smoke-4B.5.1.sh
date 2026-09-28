#!/usr/bin/env bash
# Alias Phase 4B.5.1 → smoke-4B.5.sh
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec "$SCRIPT_DIR/smoke-4B.5.sh" "$@"
