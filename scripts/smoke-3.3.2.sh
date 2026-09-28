#!/usr/bin/env bash
# Smoke Phase 3.3.2 — covered by full smoke-3.3.sh
exec "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/smoke-3.3.sh"
