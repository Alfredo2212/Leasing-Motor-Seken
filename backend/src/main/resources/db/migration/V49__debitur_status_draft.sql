-- Status siklusur: DRAFT (simpan partial) | COMPLETE (final).
-- Lookup kredit hanya COMPLETE + aktif.

ALTER TABLE debitur
  ADD COLUMN IF NOT EXISTS status VARCHAR(16) NOT NULL DEFAULT 'COMPLETE';

ALTER TABLE debitur
  DROP CONSTRAINT IF EXISTS chk_debitur_status;

ALTER TABLE debitur
  ADD CONSTRAINT chk_debitur_status CHECK (status IN ('DRAFT', 'COMPLETE'));

COMMENT ON COLUMN debitur.status IS 'DRAFT = simpan sementara wizard; COMPLETE = siap dipakai proses pinjam';
