-- Pindah mapping PPKA 3 leaf dari Master Kredit ke Kolektabilitas
-- Data singleton id=1 + mapping COA existing dipertahankan

ALTER TABLE master_kredit_ppka_coa RENAME TO kolektibilitas_ppka_coa;

ALTER TABLE kolektibilitas_ppka_coa
    RENAME CONSTRAINT ck_master_kredit_ppka_singleton TO ck_kolektibilitas_ppka_singleton;

ALTER TABLE kolektibilitas_ppka_coa
    RENAME CONSTRAINT fk_ppka_coa_aset TO fk_kolektibilitas_ppka_coa_aset;

ALTER TABLE kolektibilitas_ppka_coa
    RENAME CONSTRAINT fk_ppka_coa_beban TO fk_kolektibilitas_ppka_coa_beban;

ALTER TABLE kolektibilitas_ppka_coa
    RENAME CONSTRAINT fk_ppka_coa_pendapatan TO fk_kolektibilitas_ppka_coa_pendapatan;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_kolektibilitas_ppka', 'V37')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
