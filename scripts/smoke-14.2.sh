#!/usr/bin/env bash
# PHASE 14.2 — Runtime home pengaju + inbox tanpa filter cabang
set -euo pipefail

ok() { echo "  OK  $*"; }
ko() { echo "  FAIL $*"; exit 1; }

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT/backend"

echo "== smoke-14.2 Kandidat home + inbox tanpa filter cabang =="

echo "[1] listKandidat selalu lewat home pengaju"
grep -q 'resolveHomePengaju' \
  src/main/java/com/motokredit/otorisasi/service/OtorisasiKandidatService.java \
  || ko "resolveHomePengaju hilang"
grep -q 'findKandidatOtorisasiTanpaLimit(normalized, homePengaju)' \
  src/main/java/com/motokredit/otorisasi/service/OtorisasiKandidatService.java \
  || ko "listKandidat belum pass homePengaju"
grep -q 'resolveLimitByJenis(userId, limitJenis, kodeCabang)' \
  src/main/java/com/motokredit/otorisasi/service/OtorisasiKandidatService.java \
  || ko "limit kandidat belum di home pengaju"
ok "Kandidat + limit @ home pengaju"

echo "[2] Inbox/outbox query tanpa filter kode_cabang / homeBranch"
# Pastikan query inbox tidak memfilter cabang
if grep -E 'homeBranch|kodeCabang|kode_cabang' \
  src/main/java/com/motokredit/otorisasi/repo/OtorisasiRequestRepository.java \
  | grep -v '^\s*//' | grep -qi 'WHERE\|AND'; then
  ko "OtorisasiRequestRepository tampak filter cabang di inbox/outbox"
fi
# findInboxFiltered hanya assignee + status + filter UI
grep -q 'r.assigneeUserId = :userId' \
  src/main/java/com/motokredit/otorisasi/repo/OtorisasiRequestRepository.java \
  || ko "findInboxFiltered tanpa assigneeUserId"
ok "Inbox tanpa filter cabang wajib"

echo "[3] Unit test kandidat home"
mvn -q -Dtest=OtorisasiKandidatHomeFilterTest,HakLimitServiceTest test
ok "Unit test PASS"

echo "== smoke-14.2 PASS =="
