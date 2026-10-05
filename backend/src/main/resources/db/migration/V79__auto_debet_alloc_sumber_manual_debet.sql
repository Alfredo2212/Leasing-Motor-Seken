-- Manual Debet Angsuran: sumber alokasi di luar EOD (eod_run_id tetap null).

ALTER TABLE auto_debet_allocations
    DROP CONSTRAINT IF EXISTS ck_auto_debet_alloc_sumber;

ALTER TABLE auto_debet_allocations
    ADD CONSTRAINT ck_auto_debet_alloc_sumber CHECK (
        sumber IN ('AUTO_DEBET', 'PELUNASAN_DIPERCEPAT', 'MANUAL_DEBET')
    );
