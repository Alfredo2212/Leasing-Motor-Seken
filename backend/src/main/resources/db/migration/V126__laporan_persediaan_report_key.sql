-- PHASE 9.5 — Kunci reportKey PERSEDIAAN untuk preferensi kolom (Master Laporan TERBATAS stub).

ALTER TABLE company_laporan_column_prefs
    DROP CONSTRAINT IF EXISTS ck_company_laporan_column_prefs_report_key;

ALTER TABLE company_laporan_column_prefs
    ADD CONSTRAINT ck_company_laporan_column_prefs_report_key CHECK (
        report_key IN (
            'JURNAL',
            'BUKU_BESAR',
            'ANGSURAN',
            'NOMINATIF_KREDIT',
            'NASABAH',
            'AGUNAN',
            'TRANSAKSI',
            'INVENTARIS',
            'BDD',
            'PERSEDIAAN'
        )
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_laporan_persediaan_report_key', 'V126')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
