-- Status agunan: DRAFT (simpan sementara) | COMPLETE (final, wajib terikat kredit).
-- Draft boleh tanpa loan_contract_id; Complete wajib punya kredit.

ALTER TABLE agunan
  ALTER COLUMN loan_contract_id DROP NOT NULL;

ALTER TABLE agunan
  ADD COLUMN IF NOT EXISTS status VARCHAR(16) NOT NULL DEFAULT 'COMPLETE';

ALTER TABLE agunan
  DROP CONSTRAINT IF EXISTS chk_agunan_status;

ALTER TABLE agunan
  ADD CONSTRAINT chk_agunan_status CHECK (status IN ('DRAFT', 'COMPLETE'));

COMMENT ON COLUMN agunan.status IS 'DRAFT = simpan sementara; COMPLETE = final (wajib loan_contract_id)';
