-- Section 4B.2 — Auto debet: sisa P/B di jadwal + audit alokasi per EOD
-- Jurnal GL AUTO_DEBET_* dipost di AutoDebetService (COA Master Produk; tanpa backfill).

ALTER TABLE installment_schedules
    ADD COLUMN IF NOT EXISTS sisa_pokok NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS sisa_bunga NUMERIC(18, 2);

-- Backfill kontrak lama: sisa = nilai awal
UPDATE installment_schedules
SET sisa_pokok = COALESCE(sisa_pokok, pokok),
    sisa_bunga = COALESCE(sisa_bunga, bunga);

ALTER TABLE installment_schedules
    ALTER COLUMN sisa_pokok SET NOT NULL,
    ALTER COLUMN sisa_bunga SET NOT NULL;

ALTER TABLE installment_schedules
    DROP CONSTRAINT IF EXISTS ck_installment_sisa_nonneg;

ALTER TABLE installment_schedules
    ADD CONSTRAINT ck_installment_sisa_nonneg CHECK (sisa_pokok >= 0 AND sisa_bunga >= 0);

CREATE TABLE auto_debet_allocations (
    id                        BIGSERIAL      PRIMARY KEY,
    eod_run_id                BIGINT         NOT NULL REFERENCES eod_runs (id),
    business_date             DATE           NOT NULL,
    loan_contract_id          BIGINT         NOT NULL REFERENCES loan_contracts (id),
    installment_schedule_id   BIGINT         NOT NULL REFERENCES installment_schedules (id),
    no_angsuran               INT            NOT NULL,
    kol_saat_itu              SMALLINT       NOT NULL,
    urutan_pemotongan         VARCHAR(16)    NOT NULL,
    potong_pokok              NUMERIC(18, 2) NOT NULL DEFAULT 0,
    potong_bunga              NUMERIC(18, 2) NOT NULL DEFAULT 0,
    potong_denda              NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_potong              NUMERIC(18, 2) NOT NULL,
    saldo_titipan_sebelum     NUMERIC(18, 2) NOT NULL,
    saldo_titipan_sesudah     NUMERIC(18, 2) NOT NULL,
    status_baris_sebelum      VARCHAR(16)    NOT NULL,
    status_baris_sesudah      VARCHAR(16)    NOT NULL,
    created_at                TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_auto_debet_alloc_urutan CHECK (
        urutan_pemotongan IN (
            'P-B-D', 'P-D-B', 'B-P-D', 'B-D-P', 'D-P-B', 'D-B-P'
        )
    ),
    CONSTRAINT ck_auto_debet_alloc_potong CHECK (
        potong_pokok >= 0 AND potong_bunga >= 0 AND potong_denda >= 0 AND total_potong >= 0
    )
);

CREATE INDEX idx_auto_debet_alloc_eod ON auto_debet_allocations (eod_run_id);
CREATE INDEX idx_auto_debet_alloc_loan ON auto_debet_allocations (loan_contract_id);
CREATE INDEX idx_auto_debet_alloc_date ON auto_debet_allocations (business_date);

-- Kontrak ACTIVE lama: bakidebet belum di-set saat aktivasi (masih 0)
UPDATE contract_balances cb
SET saldo_berjalan = lc.plafon,
    updated_at = NOW()
FROM loan_contracts lc
WHERE cb.loan_contract_id = lc.id
  AND lc.status = 'ACTIVE'
  AND cb.saldo_berjalan = 0
  AND lc.plafon IS NOT NULL;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_eod_4b2', '4B.2.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
