-- Phase R2 — jejak komplemen Ledger Lokal untuk reverse jual / ABA / deposito.
-- Pola: kolom pada baris transaksi_ledger_lokal_lines + flag header.
-- Data lama: komplemen_jejak_tersimpan = FALSE; reverse hanya jika state sebelum unik.

ALTER TABLE transaksi_ledger_lokal
    ADD COLUMN IF NOT EXISTS komplemen_jejak_tersimpan BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE transaksi_ledger_lokal_lines
    ADD COLUMN IF NOT EXISTS persediaan_id BIGINT NULL REFERENCES transaksi_persediaan (id),
    ADD COLUMN IF NOT EXISTS pembukaan_rekening BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS penutupan_rekening BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS penempatan_deposito BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS pencairan_deposito BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS nomor_rekening VARCHAR(64) NULL,
    ADD COLUMN IF NOT EXISTS rincian_aba_id BIGINT NULL REFERENCES rincian_aba (id),
    ADD COLUMN IF NOT EXISTS aba_jenis VARCHAR(16) NULL;

ALTER TABLE transaksi_ledger_lokal_lines
    DROP CONSTRAINT IF EXISTS ck_transaksi_ledger_lokal_lines_aba_jenis;

ALTER TABLE transaksi_ledger_lokal_lines
    ADD CONSTRAINT ck_transaksi_ledger_lokal_lines_aba_jenis CHECK (
        aba_jenis IS NULL OR aba_jenis IN ('TABUNGAN', 'GIRO', 'DEPOSITO')
    );

CREATE INDEX IF NOT EXISTS idx_transaksi_ledger_lokal_lines_persediaan
    ON transaksi_ledger_lokal_lines (persediaan_id);

CREATE INDEX IF NOT EXISTS idx_transaksi_ledger_lokal_lines_rincian_aba
    ON transaksi_ledger_lokal_lines (rincian_aba_id);

CREATE INDEX IF NOT EXISTS idx_transaksi_ledger_lokal_lines_coa
    ON transaksi_ledger_lokal_lines (coa_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_ledger_lokal_komplemen_jejak', 'V151')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
