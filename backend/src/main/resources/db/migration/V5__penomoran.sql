-- Phase 1.4.1 — Pengaturan Penomoran (singleton)
-- Setting → Penomoran: kode tengah kontrak + prefix rekening (digit saja)
-- Kunci edit setelah nomor pertama terbit (flag; generate nomor = Module 3)

CREATE TABLE penomoran_settings (
    id                      SMALLINT     PRIMARY KEY DEFAULT 1,
    kode_tengah_kontrak     VARCHAR(32)  NOT NULL,
    prefix_rekening         VARCHAR(32)  NOT NULL,
    kontrak_pernah_terbit   BOOLEAN      NOT NULL DEFAULT FALSE,
    rekening_pernah_terbit  BOOLEAN      NOT NULL DEFAULT FALSE,
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_penomoran_singleton CHECK (id = 1),
    CONSTRAINT ck_penomoran_prefix_digit CHECK (prefix_rekening ~ '^[0-9]+$')
);

-- Seed idempotent: KRD + 01
INSERT INTO penomoran_settings (id, kode_tengah_kontrak, prefix_rekening)
VALUES (1, 'KRD', '01')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_penomoran', '1.4.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
