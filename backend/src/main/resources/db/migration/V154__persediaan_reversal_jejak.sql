-- Phase R6 — reverse persediaan: status REVERSED + jejak pengkinian, mutasi, convert.
-- TERJUAL sudah dipakai runtime jual kendaraan; constraint lama belum memuatnya.
-- Jangan edit V124 / V144 / V153.

ALTER TABLE transaksi_persediaan
    DROP CONSTRAINT IF EXISTS ck_persediaan_status;

ALTER TABLE transaksi_persediaan
    ADD CONSTRAINT ck_persediaan_status CHECK (
        status IN ('AKTIF', 'DIPINDAHKAN_AGUNAN', 'TERJUAL', 'REVERSED')
    );

CREATE TABLE persediaan_pengkinian_jejak (
    id                  BIGSERIAL PRIMARY KEY,
    persediaan_id       BIGINT         NOT NULL REFERENCES transaksi_persediaan (id),
    harga_lama          NUMERIC(18, 2) NULL,
    harga_baru          NUMERIC(18, 2) NULL,
    field_sebelum_json  TEXT           NULL,
    foto_berubah        BOOLEAN        NOT NULL DEFAULT FALSE,
    journal_entry_id    BIGINT         NULL REFERENCES journal_entries (id),
    user_id             BIGINT         NOT NULL REFERENCES users (id),
    tanggal             DATE           NOT NULL,
    reversed            BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_persediaan_pengkinian_jejak_unit
    ON persediaan_pengkinian_jejak (persediaan_id, id);

CREATE TABLE persediaan_mutasi_jejak (
    id                  BIGSERIAL PRIMARY KEY,
    persediaan_id       BIGINT         NOT NULL REFERENCES transaksi_persediaan (id),
    arah                VARCHAR(16)    NOT NULL,
    qty_delta           INT            NOT NULL,
    harga_total         NUMERIC(18, 2) NOT NULL,
    qty_sebelum         INT            NULL,
    harga_sebelum       NUMERIC(18, 2) NULL,
    qty_sesudah         INT            NULL,
    harga_sesudah       NUMERIC(18, 2) NULL,
    journal_entry_id    BIGINT         NULL REFERENCES journal_entries (id),
    user_id             BIGINT         NOT NULL REFERENCES users (id),
    tanggal             DATE           NOT NULL,
    reversed            BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_persediaan_mutasi_arah CHECK (arah IN ('TAMBAH', 'JUAL'))
);

CREATE INDEX idx_persediaan_mutasi_jejak_unit
    ON persediaan_mutasi_jejak (persediaan_id, id);

CREATE TABLE persediaan_convert_jejak (
    id                  BIGSERIAL PRIMARY KEY,
    persediaan_id       BIGINT         NOT NULL REFERENCES transaksi_persediaan (id),
    agunan_id           BIGINT         NULL REFERENCES agunan (id) ON DELETE SET NULL,
    jalur_titipan       BOOLEAN        NOT NULL,
    loan_contract_id    BIGINT         NOT NULL REFERENCES loan_contracts (id),
    harga               NUMERIC(18, 2) NOT NULL,
    journal_entry_id    BIGINT         NULL REFERENCES journal_entries (id),
    user_id             BIGINT         NOT NULL REFERENCES users (id),
    tanggal             DATE           NOT NULL,
    reversed            BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_persediaan_convert_jejak_unit
    ON persediaan_convert_jejak (persediaan_id, id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_persediaan_reversal_jejak', 'V154')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
