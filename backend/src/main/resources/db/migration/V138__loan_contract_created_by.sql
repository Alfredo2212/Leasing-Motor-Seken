-- PHASE 15.12 — Draft kredit = home pembuat (Cabang §19.9 / §17.5).

ALTER TABLE loan_contracts
    ADD COLUMN IF NOT EXISTS created_by_user_id BIGINT NULL REFERENCES users (id);

UPDATE loan_contracts lc
SET created_by_user_id = sub.user_pengaju_id
FROM (
    SELECT DISTINCT ON (r.loan_contract_id)
        r.loan_contract_id,
        r.user_pengaju_id
    FROM otorisasi_requests r
    WHERE r.loan_contract_id IS NOT NULL
      AND r.jenis = 'DROPPING_KREDIT'
    ORDER BY r.loan_contract_id, r.created_at DESC
) sub
WHERE lc.id = sub.loan_contract_id
  AND lc.created_by_user_id IS NULL;

CREATE INDEX IF NOT EXISTS idx_loan_contracts_created_by
    ON loan_contracts (created_by_user_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_15_12_loan_created_by', 'V138')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();