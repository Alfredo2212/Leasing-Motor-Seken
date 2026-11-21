-- Master perusahaan MVP: nama + notes/kontak.

CREATE TABLE hq_companies (
    id         BIGSERIAL PRIMARY KEY,
    nama       VARCHAR(200) NOT NULL,
    notes      VARCHAR(1000),
    aktif      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_hq_companies_aktif ON hq_companies (aktif);
CREATE INDEX idx_hq_companies_nama ON hq_companies (nama);

INSERT INTO hq_meta (meta_key, meta_value)
VALUES ('phase_17_1_companies', 'hq_companies')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
