-- PHASE 12.1 — Flag RAK di leaf COA + binding unit (Cabang §3 / §3.1).
-- Leaf-only (app enforced); MECE: tepat satu RAK aktiva (1xxxxx) + satu passiva (2xxxxx) per kode_cabang.

ALTER TABLE chart_of_accounts
    ADD COLUMN IF NOT EXISTS is_rak BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS rak_kode_cabang VARCHAR(3);

ALTER TABLE chart_of_accounts
    DROP CONSTRAINT IF EXISTS fk_coa_rak_cabang;

ALTER TABLE chart_of_accounts
    ADD CONSTRAINT fk_coa_rak_cabang
        FOREIGN KEY (rak_kode_cabang) REFERENCES master_cabang (kode_cabang);

ALTER TABLE chart_of_accounts
    DROP CONSTRAINT IF EXISTS ck_coa_rak_binding;

ALTER TABLE chart_of_accounts
    ADD CONSTRAINT ck_coa_rak_binding
        CHECK (
            (is_rak = FALSE AND rak_kode_cabang IS NULL)
            OR (
                is_rak = TRUE
                AND rak_kode_cabang IS NOT NULL
                AND left(kode, 1) IN ('1', '2')
            )
        );

-- MECE: satu leaf RAK per (cabang, sisi akun 1|2)
CREATE UNIQUE INDEX IF NOT EXISTS uq_coa_rak_cabang_sisi
    ON chart_of_accounts (rak_kode_cabang, left(kode, 1))
    WHERE is_rak = TRUE AND rak_kode_cabang IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_coa_rak_kode_cabang
    ON chart_of_accounts (rak_kode_cabang)
    WHERE is_rak = TRUE;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_12_1_coa_rak', 'V133')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
