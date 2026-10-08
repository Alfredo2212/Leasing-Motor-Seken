-- KOL CIF (denormalisasi): MAX(kol_saat_ini) antar kontrak ACTIVE per debtor_id.
-- KOL rekening (kol_saat_ini) tetap; KOL CIF dipakai keputusan operasional / laporan.
-- Snapshot EOD menyimpan keduanya (rekening + CIF) mulai phase runtime berikutnya.
--
-- Non-ACTIVE: kol_cif dibiarkan NULL (bukan mirror kol_saat_ini).
-- Alasan: KOL CIF hanya meaningful untuk unit agregasi ACTIVE per CIF;
-- kontrak non-ACTIVE tidak ikut MAX backfill / update EOD runtime.

ALTER TABLE loan_contracts
    ADD COLUMN IF NOT EXISTS kol_cif SMALLINT NULL;

ALTER TABLE loan_contracts
    DROP CONSTRAINT IF EXISTS ck_loan_contracts_kol_cif;

ALTER TABLE loan_contracts
    ADD CONSTRAINT ck_loan_contracts_kol_cif CHECK (
        kol_cif IS NULL OR (kol_cif BETWEEN 1 AND 5)
    );

ALTER TABLE contract_eod_snapshots
    ADD COLUMN IF NOT EXISTS kol_cif_saat_itu SMALLINT NULL;

ALTER TABLE installment_eod_snapshots
    ADD COLUMN IF NOT EXISTS kol_cif_saat_itu SMALLINT NULL;

-- Backfill: hanya kontrak ACTIVE; non-ACTIVE tetap NULL.
UPDATE loan_contracts lc
SET kol_cif = sub.max_kol
FROM (
    SELECT debtor_id, MAX(kol_saat_ini) AS max_kol
    FROM loan_contracts
    WHERE status = 'ACTIVE'
      AND kol_saat_ini IS NOT NULL
    GROUP BY debtor_id
) sub
WHERE lc.debtor_id = sub.debtor_id
  AND lc.status = 'ACTIVE';
