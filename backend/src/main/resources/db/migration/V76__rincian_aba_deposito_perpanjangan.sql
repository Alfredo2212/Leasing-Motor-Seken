-- Riwayat perpanjangan Deposito (append-only). JTO baris utama di-update; bunga baris utama tidak.

CREATE TABLE rincian_aba_deposito_perpanjangan (
    id                  BIGSERIAL PRIMARY KEY,
    rincian_aba_id      BIGINT         NOT NULL REFERENCES rincian_aba (id) ON DELETE CASCADE,
    urutan              INT            NOT NULL,
    tanggal_jto_awal    DATE           NOT NULL,
    tanggal_jto_baru    DATE           NOT NULL,
    bunga_pa            NUMERIC(8, 4)  NOT NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          BIGINT         NULL REFERENCES users (id),
    CONSTRAINT ck_rincian_aba_dep_perp_urutan CHECK (urutan >= 1),
    CONSTRAINT ck_rincian_aba_dep_perp_bunga CHECK (bunga_pa >= 0),
    CONSTRAINT ck_rincian_aba_dep_perp_jto CHECK (tanggal_jto_baru > tanggal_jto_awal),
    CONSTRAINT uq_rincian_aba_dep_perp_urutan UNIQUE (rincian_aba_id, urutan)
);

CREATE INDEX idx_rincian_aba_dep_perp_parent
    ON rincian_aba_deposito_perpanjangan (rincian_aba_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_rincian_aba_deposito_perpanjangan', 'V76')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
