-- Phase 1 — keterangan sistem + user per journal line (fondasi multi-line Ledger Lokal)
ALTER TABLE journal_lines
    ADD COLUMN IF NOT EXISTS keterangan_sistem VARCHAR(255) NULL;

ALTER TABLE journal_lines
    ADD COLUMN IF NOT EXISTS keterangan_user VARCHAR(1000) NULL;
