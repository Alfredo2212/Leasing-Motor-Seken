-- Phase 3 rename: menu/hak/otorisasi/journal codes Teller → Transaksi
-- Idempotent for DBs that already ran older seeds with TELLER_* / OTOR_TELLER.
-- Physical tables teller_* / master_teller_* and mapping KAS_TELLER remain unchanged.
-- Fresh installs (rewritten V3/V4/V15) already use TRANSAKSI_*; UPDATEs below no-op then.

-- 1) Hak otorisasi CHECK: allow both old+new during swap, then tighten
ALTER TABLE user_hak_otorisasi DROP CONSTRAINT IF EXISTS ck_user_hak_jenis;
ALTER TABLE user_hak_otorisasi
    ADD CONSTRAINT ck_user_hak_jenis CHECK (
        jenis_otorisasi IN (
            'DROPPING_KREDIT',
            'OTOR_TELLER',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT'
        )
    );

UPDATE user_hak_otorisasi
SET jenis_otorisasi = 'OTOR_TRANSAKSI'
WHERE jenis_otorisasi = 'OTOR_TELLER';

ALTER TABLE user_hak_otorisasi DROP CONSTRAINT IF EXISTS ck_user_hak_jenis;
ALTER TABLE user_hak_otorisasi
    ADD CONSTRAINT ck_user_hak_jenis CHECK (
        jenis_otorisasi IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT'
        )
    );

-- 2) Otorisasi requests CHECK
ALTER TABLE otorisasi_requests DROP CONSTRAINT IF EXISTS ck_otor_req_jenis;
ALTER TABLE otorisasi_requests
    ADD CONSTRAINT ck_otor_req_jenis CHECK (
        jenis IN (
            'DROPPING_KREDIT',
            'OTOR_TELLER',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT'
        )
    );

UPDATE otorisasi_requests
SET jenis = 'OTOR_TRANSAKSI'
WHERE jenis = 'OTOR_TELLER';

ALTER TABLE otorisasi_requests DROP CONSTRAINT IF EXISTS ck_otor_req_jenis;
ALTER TABLE otorisasi_requests
    ADD CONSTRAINT ck_otor_req_jenis CHECK (
        jenis IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT'
        )
    );

-- 3) Menu codes
UPDATE user_menus SET menu_code = 'MASTER_TRANSAKSI' WHERE menu_code = 'MASTER_TELLER';
UPDATE user_menus SET menu_code = 'TRANSAKSI_SETORAN' WHERE menu_code = 'TELLER_SETORAN';
UPDATE user_menus SET menu_code = 'TRANSAKSI_PENARIKAN' WHERE menu_code = 'TELLER_PENARIKAN';
UPDATE user_menus SET menu_code = 'TRANSAKSI_PEMINDAHBUKUAN' WHERE menu_code = 'TELLER_PEMINDAHBUKUAN';
UPDATE user_menus SET menu_code = 'TRANSAKSI_PENDAPATAN' WHERE menu_code = 'TELLER_PENDAPATAN';
UPDATE user_menus SET menu_code = 'TRANSAKSI_BIAYA' WHERE menu_code = 'TELLER_BIAYA';
UPDATE user_menus SET menu_code = 'TRANSAKSI_KAS_KASANAH' WHERE menu_code = 'TELLER_KAS_KASANAH';
UPDATE user_menus SET menu_code = 'TRANSAKSI_LEDGER_LOKAL' WHERE menu_code = 'TELLER_LEDGER_LOKAL';
UPDATE user_menus SET menu_code = 'TRANSAKSI_REVERSAL' WHERE menu_code = 'TELLER_REVERSAL';
UPDATE user_menus SET menu_code = 'TRANSAKSI_PELUNASAN_DIPERCEPAT' WHERE menu_code = 'TELLER_PELUNASAN_DIPERCEPAT';

-- 4) Journal event_type / source_type (module rename; KAS_TELLER mapping untouched)
UPDATE journal_entries SET event_type = 'TRANSAKSI_DEPOSIT' WHERE event_type = 'TELLER_DEPOSIT';
UPDATE journal_entries SET event_type = 'TRANSAKSI_DEPOSIT_REVERSED' WHERE event_type = 'TELLER_DEPOSIT_REVERSED';
UPDATE journal_entries SET event_type = 'TRANSAKSI_WITHDRAWAL' WHERE event_type = 'TELLER_WITHDRAWAL';
UPDATE journal_entries SET event_type = 'TRANSAKSI_TRANSFER' WHERE event_type = 'TELLER_TRANSFER';
UPDATE journal_entries SET event_type = 'TRANSAKSI_INCOME' WHERE event_type = 'TELLER_INCOME';
UPDATE journal_entries SET event_type = 'TRANSAKSI_EXPENSE' WHERE event_type = 'TELLER_EXPENSE';
UPDATE journal_entries SET event_type = 'TRANSAKSI_KAS_KASANAH' WHERE event_type = 'TELLER_KAS_KASANAH';
UPDATE journal_entries SET event_type = 'TRANSAKSI_LEDGER_LOKAL' WHERE event_type = 'TELLER_LEDGER_LOKAL';
UPDATE journal_entries SET event_type = 'TRANSAKSI_REVERSAL' WHERE event_type = 'TELLER_REVERSAL';

UPDATE journal_entries SET source_type = 'TRANSAKSI_DEPOSIT' WHERE source_type = 'TELLER_DEPOSIT';
UPDATE journal_entries SET source_type = 'TRANSAKSI_WITHDRAWAL' WHERE source_type = 'TELLER_WITHDRAWAL';
UPDATE journal_entries SET source_type = 'TRANSAKSI_TRANSFER' WHERE source_type = 'TELLER_TRANSFER';
UPDATE journal_entries SET source_type = 'TRANSAKSI_INCOME' WHERE source_type = 'TELLER_INCOME';
UPDATE journal_entries SET source_type = 'TRANSAKSI_EXPENSE' WHERE source_type = 'TELLER_EXPENSE';
UPDATE journal_entries SET source_type = 'TRANSAKSI_KAS_KASANAH' WHERE source_type = 'TELLER_KAS_KASANAH';
UPDATE journal_entries SET source_type = 'TRANSAKSI_LEDGER_LOKAL' WHERE source_type = 'TELLER_LEDGER_LOKAL';
UPDATE journal_entries SET source_type = 'TRANSAKSI_REVERSAL' WHERE source_type = 'TELLER_REVERSAL';

-- 5) Unified reversal: source_table stores logical codes (not physical table names)
UPDATE teller_reversals SET source_table = 'TRANSAKSI_DEPOSIT' WHERE source_table = 'TELLER_DEPOSIT';
UPDATE teller_reversals SET source_table = 'TRANSAKSI_WITHDRAWAL' WHERE source_table = 'TELLER_WITHDRAWAL';
UPDATE teller_reversals SET source_table = 'TRANSAKSI_TRANSFER' WHERE source_table = 'TELLER_TRANSFER';
UPDATE teller_reversals SET source_table = 'TRANSAKSI_INCOME' WHERE source_table = 'TELLER_INCOME';
UPDATE teller_reversals SET source_table = 'TRANSAKSI_EXPENSE' WHERE source_table = 'TELLER_EXPENSE';
UPDATE teller_reversals SET source_table = 'TRANSAKSI_KAS_KASANAH' WHERE source_table = 'TELLER_KAS_KASANAH';
UPDATE teller_reversals SET source_table = 'TRANSAKSI_LEDGER_LOKAL' WHERE source_table = 'TELLER_LEDGER_LOKAL';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_rename_teller_to_transaksi_codes', '3')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
