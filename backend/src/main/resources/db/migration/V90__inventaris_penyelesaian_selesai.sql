-- Inventaris penyelesaian: status SELESAI, cancel baris amor PENDING, metadata settle.

ALTER TABLE transaksi_inventaris
    DROP CONSTRAINT IF EXISTS ck_transaksi_inventaris_status;

ALTER TABLE transaksi_inventaris
    ADD CONSTRAINT ck_transaksi_inventaris_status CHECK (
        status IN ('MENUNGGU_OTOR', 'AKTIF', 'DITOLAK', 'SELESAI')
    );

ALTER TABLE transaksi_inventaris_amor_lines
    DROP CONSTRAINT IF EXISTS ck_trx_inv_amor_status;

ALTER TABLE transaksi_inventaris_amor_lines
    ADD CONSTRAINT ck_trx_inv_amor_status CHECK (
        status IN ('PENDING', 'POSTED', 'CANCELLED')
    );

ALTER TABLE transaksi_inventaris
    ADD COLUMN IF NOT EXISTS keterangan_penyelesaian VARCHAR(1000) NULL,
    ADD COLUMN IF NOT EXISTS tanggal_penyelesaian DATE NULL,
    ADD COLUMN IF NOT EXISTS settle_pair2_journal_entry_id BIGINT NULL,
    ADD COLUMN IF NOT EXISTS settle_special_journal_entry_id BIGINT NULL;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_inventaris_penyelesaian', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
