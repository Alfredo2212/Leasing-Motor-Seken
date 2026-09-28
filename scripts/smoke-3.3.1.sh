#!/usr/bin/env bash
# Smoke Phase 3.3.1 only — nomor + rekening + jadwal (subset of smoke-3.3.sh)
exec "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/smoke-3.3.sh"
