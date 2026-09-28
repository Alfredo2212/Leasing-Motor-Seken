-- Section 4A.3 — Reversal setoran + bukti histori (sukses / tolak / revisi / menunggu)
-- Efek Setuju/langsung: deposit → REVERSED; saldo titipan turun (boleh negatif);
-- COA = mirror (Dr↔Cr) dari setoran asal.

CREATE TABLE teller_deposit_reversals (
    id                      BIGSERIAL PRIMARY KEY,
    deposit_id              BIGINT         NOT NULL REFERENCES teller_deposits (id),
    loan_contract_id        BIGINT         NOT NULL REFERENCES loan_contracts (id),
    user_pengaju_id         BIGINT         NOT NULL REFERENCES users (id),
    nominal                 NUMERIC(18, 2) NOT NULL,
    alasan                  VARCHAR(1000)  NOT NULL,
    status                  VARCHAR(16)    NOT NULL,
    coa_debit_id            BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_id           BIGINT         NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id    BIGINT         NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_rev_nominal CHECK (nominal > 0),
    CONSTRAINT ck_teller_rev_status CHECK (
        status IN ('MENUNGGU_OTOR', 'POSTED', 'DITOLAK', 'REVISI', 'DIBATALKAN')
    )
);

CREATE INDEX idx_teller_rev_deposit ON teller_deposit_reversals (deposit_id);
CREATE INDEX idx_teller_rev_pengaju ON teller_deposit_reversals (user_pengaju_id);
CREATE INDEX idx_teller_rev_loan ON teller_deposit_reversals (loan_contract_id);
CREATE INDEX idx_teller_rev_status ON teller_deposit_reversals (status);
CREATE INDEX idx_teller_rev_otor ON teller_deposit_reversals (otorisasi_request_id);

-- Satu reverse sukses per setoran
CREATE UNIQUE INDEX uq_teller_rev_posted_deposit
    ON teller_deposit_reversals (deposit_id)
    WHERE status = 'POSTED';

-- Satu reverse MENUNGGU aktif per setoran
CREATE UNIQUE INDEX uq_teller_rev_menunggu_deposit
    ON teller_deposit_reversals (deposit_id)
    WHERE status = 'MENUNGGU_OTOR';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_reversal', '4A.3')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
