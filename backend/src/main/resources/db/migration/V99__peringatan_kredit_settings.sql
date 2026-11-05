-- Peringatan Kredit (singleton, company-wide). Kedua sakelar default nyala.
-- Mati = klien melewati dialog konfirmasi; simpan agunan dan dropping tidak ditolak di sini.

CREATE TABLE peringatan_kredit_settings (
    id                       SMALLINT     PRIMARY KEY DEFAULT 1,
    peringatan_agunan_ganda  BOOLEAN      NOT NULL DEFAULT TRUE,
    peringatan_kol_grup      BOOLEAN      NOT NULL DEFAULT TRUE,
    updated_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_peringatan_kredit_singleton CHECK (id = 1)
);

INSERT INTO peringatan_kredit_settings (id, peringatan_agunan_ganda, peringatan_kol_grup)
VALUES (1, TRUE, TRUE)
ON CONFLICT (id) DO NOTHING;
