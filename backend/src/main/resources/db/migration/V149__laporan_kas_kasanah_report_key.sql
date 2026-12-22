-- Follow-up Phase 6 — Kunci reportKey KAS_KASANAH untuk preferensi kolom Laporan Kas Kasanah.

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
            'PERSEDIAAN',
            'KAS_KASANAH'
        )
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_laporan_kas_kasanah_report_key', 'V149')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
