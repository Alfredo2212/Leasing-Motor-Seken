-- Phase 6.3.1 — Jurnal AUTO + GL + cek neraca EOD
-- Event → journal_entries / journal_lines → gl_balances; tanpa jurnal manual

CREATE TABLE journal_entries (
    id                  BIGSERIAL PRIMARY KEY,
    business_date       DATE           NOT NULL,
    event_type          VARCHAR(48)    NOT NULL,
    keterangan          VARCHAR(255)   NULL,
    source_type         VARCHAR(48)    NULL,
    source_id           BIGINT         NULL,
    loan_contract_id    BIGINT         NULL,
    eod_run_id          BIGINT         NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_journal_event_type CHECK (char_length(trim(event_type)) > 0)
);

CREATE INDEX idx_journal_entries_business_date ON journal_entries (business_date);
CREATE INDEX idx_journal_entries_event_type ON journal_entries (event_type);
CREATE INDEX idx_journal_entries_loan ON journal_entries (loan_contract_id);
CREATE INDEX idx_journal_entries_source ON journal_entries (source_type, source_id);

CREATE TABLE journal_lines (
    id                  BIGSERIAL PRIMARY KEY,
    journal_entry_id    BIGINT         NOT NULL
        REFERENCES journal_entries (id) ON DELETE CASCADE,
    line_no             SMALLINT       NOT NULL,
    coa_id              BIGINT         NOT NULL
        REFERENCES chart_of_accounts (id),
    side                CHAR(1)        NOT NULL,
    nominal             NUMERIC(18, 2) NOT NULL,
    CONSTRAINT ck_journal_line_side CHECK (side IN ('D', 'C')),
    CONSTRAINT ck_journal_line_nominal CHECK (nominal > 0),
    CONSTRAINT uq_journal_line_entry_no UNIQUE (journal_entry_id, line_no)
);

CREATE INDEX idx_journal_lines_coa ON journal_lines (coa_id);
CREATE INDEX idx_journal_lines_entry ON journal_lines (journal_entry_id);

CREATE TABLE gl_balances (
    coa_id              BIGINT PRIMARY KEY
        REFERENCES chart_of_accounts (id),
    saldo_debet         NUMERIC(18, 2) NOT NULL DEFAULT 0,
    saldo_kredit        NUMERIC(18, 2) NOT NULL DEFAULT 0,
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_gl_saldo_debet CHECK (saldo_debet >= 0),
    CONSTRAINT ck_gl_saldo_kredit CHECK (saldo_kredit >= 0)
);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_journal_gl', '6.3.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
