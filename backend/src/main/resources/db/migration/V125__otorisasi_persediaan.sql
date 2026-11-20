-- PHASE 9.3 — Otorisasi pengkinian Persediaan (OTOR_PERSEDIAAN).

ALTER TABLE otorisasi_requests
    ADD COLUMN IF NOT EXISTS persediaan_id BIGINT NULL;

ALTER TABLE otorisasi_requests
    DROP CONSTRAINT IF EXISTS fk_otor_req_persediaan;

ALTER TABLE otorisasi_requests
    ADD CONSTRAINT fk_otor_req_persediaan
        FOREIGN KEY (persediaan_id) REFERENCES transaksi_persediaan (id) ON DELETE RESTRICT;

CREATE UNIQUE INDEX IF NOT EXISTS uq_otor_req_menunggu_persediaan
    ON otorisasi_requests (persediaan_id)
    WHERE status = 'MENUNGGU'
      AND jenis = 'OTOR_PERSEDIAAN'
      AND persediaan_id IS NOT NULL;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_otorisasi_persediaan', 'V125')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
