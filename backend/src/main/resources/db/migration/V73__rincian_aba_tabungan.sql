-- Rincian ABA (v1 Tabungan) + menu Pembukuan / Rincian ABA.

CREATE TABLE rincian_aba (
    id                  BIGSERIAL PRIMARY KEY,
    coa_id              BIGINT         NOT NULL REFERENCES chart_of_accounts (id),
    jenis               VARCHAR(16)    NOT NULL,
    nomor_rekening      VARCHAR(64)    NOT NULL,
    nominal             NUMERIC(18, 2) NOT NULL DEFAULT 0,
    bunga_pa            NUMERIC(8, 4)  NOT NULL,
    tanggal_buka        DATE           NOT NULL,
    keterangan_sistem   TEXT           NULL,
    keterangan_user     TEXT           NULL,
    status              VARCHAR(16)    NOT NULL,
    source_txn_type     VARCHAR(64)    NULL,
    source_txn_id       BIGINT         NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          BIGINT         NULL REFERENCES users (id),
    updated_by          BIGINT         NULL REFERENCES users (id),
    CONSTRAINT ck_rincian_aba_jenis CHECK (jenis IN ('TABUNGAN', 'GIRO', 'DEPOSITO')),
    CONSTRAINT ck_rincian_aba_status CHECK (status IN ('AKTIF', 'NONAKTIF')),
    CONSTRAINT ck_rincian_aba_nominal CHECK (nominal >= 0),
    CONSTRAINT ck_rincian_aba_bunga CHECK (bunga_pa >= 0)
);

-- Maksimal satu baris AKTIF per leaf COA (riwayat NONAKTIF boleh banyak).
CREATE UNIQUE INDEX uq_rincian_aba_aktif_coa
    ON rincian_aba (coa_id)
    WHERE status = 'AKTIF';

CREATE INDEX idx_rincian_aba_coa ON rincian_aba (coa_id);
CREATE INDEX idx_rincian_aba_jenis_status ON rincian_aba (jenis, status);
CREATE INDEX idx_rincian_aba_norek ON rincian_aba (nomor_rekening);
CREATE INDEX idx_rincian_aba_source ON rincian_aba (source_txn_type, source_txn_id);

-- Seed menu ke SA admin (idempotent). SA runtime juga auto-all via flag sa.
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, 'PEMBUKUAN_RINCIAN_ABA'
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_rincian_aba_tabungan', 'V73')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
