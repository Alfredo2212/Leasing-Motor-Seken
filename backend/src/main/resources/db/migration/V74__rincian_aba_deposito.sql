-- Rincian ABA Deposito: banyak AKTIF per leaf, norek unik per leaf, tenor + jatuh tempo.

ALTER TABLE rincian_aba
    ADD COLUMN IF NOT EXISTS jangka_waktu_bulan INT NULL,
    ADD COLUMN IF NOT EXISTS tanggal_jatuh_tempo DATE NULL;

ALTER TABLE rincian_aba
    DROP CONSTRAINT IF EXISTS ck_rincian_aba_jangka,
    DROP CONSTRAINT IF EXISTS ck_rincian_aba_deposito_jangka;

ALTER TABLE rincian_aba
    ADD CONSTRAINT ck_rincian_aba_jangka CHECK (
        jangka_waktu_bulan IS NULL OR jangka_waktu_bulan >= 1
    ),
    ADD CONSTRAINT ck_rincian_aba_deposito_jangka CHECK (
        jenis <> 'DEPOSITO'
        OR (jangka_waktu_bulan IS NOT NULL AND jangka_waktu_bulan >= 1)
    );

-- Tabungan: tetap maksimal satu AKTIF per leaf. Deposito: banyak AKTIF diizinkan.
DROP INDEX IF EXISTS uq_rincian_aba_aktif_coa;

CREATE UNIQUE INDEX uq_rincian_aba_aktif_coa_tabungan
    ON rincian_aba (coa_id)
    WHERE status = 'AKTIF' AND jenis = 'TABUNGAN';

-- Deposito: nomor rekening unik per leaf lintas semua status.
CREATE UNIQUE INDEX uq_rincian_aba_deposito_coa_norek
    ON rincian_aba (coa_id, nomor_rekening)
    WHERE jenis = 'DEPOSITO';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_rincian_aba_deposito', 'V74')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
