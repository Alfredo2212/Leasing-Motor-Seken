-- Pengkinian Data: widen hak/request jenis, nullable debitur/agunan FKs,
-- and one MENUNGGU row per debitur or agunan. No hak seed. Dropping unique index unchanged.

ALTER TABLE user_hak_otorisasi DROP CONSTRAINT IF EXISTS ck_user_hak_jenis;
ALTER TABLE user_hak_otorisasi
    ADD CONSTRAINT ck_user_hak_jenis CHECK (
        jenis_otorisasi IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT',
            'PENGKINIAN_DATA'
        )
    );

ALTER TABLE otorisasi_requests DROP CONSTRAINT IF EXISTS ck_otor_req_jenis;
ALTER TABLE otorisasi_requests
    ADD CONSTRAINT ck_otor_req_jenis CHECK (
        jenis IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT',
            'PENGKINIAN_DATA'
        )
    );

ALTER TABLE otorisasi_requests
    ADD COLUMN debitur_id BIGINT NULL,
    ADD COLUMN agunan_id BIGINT NULL;

ALTER TABLE otorisasi_requests
    ADD CONSTRAINT fk_otor_req_debitur
        FOREIGN KEY (debitur_id) REFERENCES debitur (id) ON DELETE RESTRICT;

ALTER TABLE otorisasi_requests
    ADD CONSTRAINT fk_otor_req_agunan
        FOREIGN KEY (agunan_id) REFERENCES agunan (id) ON DELETE RESTRICT;

CREATE UNIQUE INDEX uq_otor_req_menunggu_pengkinian_debitur
    ON otorisasi_requests (debitur_id)
    WHERE status = 'MENUNGGU'
      AND jenis = 'PENGKINIAN_DATA'
      AND debitur_id IS NOT NULL;

CREATE UNIQUE INDEX uq_otor_req_menunggu_pengkinian_agunan
    ON otorisasi_requests (agunan_id)
    WHERE status = 'MENUNGGU'
      AND jenis = 'PENGKINIAN_DATA'
      AND agunan_id IS NOT NULL;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_pengkinian_data_otorisasi', 'V98')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
