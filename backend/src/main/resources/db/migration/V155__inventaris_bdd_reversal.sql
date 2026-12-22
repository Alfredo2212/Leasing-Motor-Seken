-- Phase R7 — reverse pengadaan Inventaris/BDD dan penyelesaian Inventaris.
-- Status header REVERSED; jejak penyelesaian menyimpan user + baris yang dibatalkan.
-- Jangan edit V83 / V90 / V93 / V154.

ALTER TABLE transaksi_inventaris
    DROP CONSTRAINT IF EXISTS ck_transaksi_inventaris_status;

ALTER TABLE transaksi_inventaris
    ADD CONSTRAINT ck_transaksi_inventaris_status CHECK (
        status IN ('MENUNGGU_OTOR', 'AKTIF', 'DITOLAK', 'SELESAI', 'REVERSED')
    );

ALTER TABLE transaksi_inventaris
    ADD COLUMN IF NOT EXISTS user_penyelesaian_id BIGINT NULL REFERENCES users (id);

ALTER TABLE transaksi_bdd
    DROP CONSTRAINT IF EXISTS ck_transaksi_bdd_status;

ALTER TABLE transaksi_bdd
    ADD CONSTRAINT ck_transaksi_bdd_status CHECK (
        status IN ('MENUNGGU_OTOR', 'AKTIF', 'DITOLAK', 'SELESAI', 'REVERSED')
    );

ALTER TABLE transaksi_bdd_amor_lines
    DROP CONSTRAINT IF EXISTS ck_trx_bdd_amor_status;

ALTER TABLE transaksi_bdd_amor_lines
    ADD CONSTRAINT ck_trx_bdd_amor_status CHECK (
        status IN ('PENDING', 'POSTED', 'CANCELLED')
    );

CREATE TABLE inventaris_penyelesaian_jejak (
    id                          BIGSERIAL PRIMARY KEY,
    transaksi_inventaris_id     BIGINT         NOT NULL REFERENCES transaksi_inventaris (id),
    user_id                     BIGINT         NOT NULL REFERENCES users (id),
    tanggal                     DATE           NOT NULL,
    cancelled_line_ids          TEXT           NULL,
    settle_pair2_journal_entry_id BIGINT       NULL REFERENCES journal_entries (id),
    settle_special_journal_entry_id BIGINT     NOT NULL REFERENCES journal_entries (id),
    reversed                    BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_inventaris_penyelesaian_jejak_header
    ON inventaris_penyelesaian_jejak (transaksi_inventaris_id, id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_inventaris_bdd_reversal', 'V155')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
