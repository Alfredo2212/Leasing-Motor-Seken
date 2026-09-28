-- Section 4A.4 — Pelunasan dipercepat + bukti histori (selalu otor OTOR_PELUNASAN_DIPERCEPAT)
-- Efek Setuju: potong titipan + jadwal PAID + kontrak PAID_OFF + saldo_ppka_tercatat=0
-- (sisa amor skip sampai 4B/6). Gate COA = 4 pasangan PELUNASAN_*.

CREATE TABLE teller_early_payoffs (
    id                          BIGSERIAL PRIMARY KEY,
    loan_contract_id            BIGINT         NOT NULL REFERENCES loan_contracts (id),
    nomor_rekening_kredit       VARCHAR(32)    NOT NULL,
    user_pengaju_id             BIGINT         NOT NULL REFERENCES users (id),
    mode_bunga                  VARCHAR(64)    NOT NULL,
    penalty_pct                 NUMERIC(8, 4)  NOT NULL,
    pokok_component             NUMERIC(18, 2) NOT NULL,
    bunga_component             NUMERIC(18, 2) NOT NULL,
    dasar_penalty               NUMERIC(18, 2) NOT NULL,
    penalty_amount              NUMERIC(18, 2) NOT NULL,
    denda_component             NUMERIC(18, 2) NOT NULL,
    total                       NUMERIC(18, 2) NOT NULL,
    saldo_titipan_saat_aju      NUMERIC(18, 2) NOT NULL,
    tanggal_sistem              DATE           NOT NULL,
    status                      VARCHAR(16)    NOT NULL,
    coa_debit_pokok_id          BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_pokok_id         BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_debit_bunga_id          BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_bunga_id         BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_debit_penalty_id        BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_penalty_id       BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_debit_denda_id          BIGINT         NULL REFERENCES chart_of_accounts (id),
    coa_credit_denda_id         BIGINT         NULL REFERENCES chart_of_accounts (id),
    otorisasi_request_id        BIGINT         NULL,
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_teller_ep_total CHECK (total > 0),
    CONSTRAINT ck_teller_ep_penalty_pct CHECK (penalty_pct >= 0),
    CONSTRAINT ck_teller_ep_status CHECK (
        status IN ('MENUNGGU_OTOR', 'POSTED', 'DITOLAK', 'REVISI', 'DIBATALKAN')
    )
);

CREATE INDEX idx_teller_ep_loan ON teller_early_payoffs (loan_contract_id);
CREATE INDEX idx_teller_ep_pengaju ON teller_early_payoffs (user_pengaju_id);
CREATE INDEX idx_teller_ep_norek ON teller_early_payoffs (nomor_rekening_kredit);
CREATE INDEX idx_teller_ep_status ON teller_early_payoffs (status);
CREATE INDEX idx_teller_ep_otor ON teller_early_payoffs (otorisasi_request_id);

-- Satu pelunasan sukses per kontrak
CREATE UNIQUE INDEX uq_teller_ep_posted_loan
    ON teller_early_payoffs (loan_contract_id)
    WHERE status = 'POSTED';

-- Satu pelunasan MENUNGGU aktif per kontrak
CREATE UNIQUE INDEX uq_teller_ep_menunggu_loan
    ON teller_early_payoffs (loan_contract_id)
    WHERE status = 'MENUNGGU_OTOR';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_teller_early_payoff', '4A.4')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
