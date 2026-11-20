-- PHASE 11.2 — Backfill nomor existing → sisip/set 001 (Cabang §5.3 / §9.6).
-- One-shot Flyway. Restore jika gagal: restore DB backup sebelum V132.
-- Jangan edit V1–V131. Abort otomatis jika unique bentrok (constraint).

-- 1) Kontrak: sisip /001 sebelum tahun 4 digit di akhir (skip jika sudah /ddd/YYYY)
UPDATE loan_contracts
SET nomor_kontrak = regexp_replace(nomor_kontrak, '/([0-9]{4})$', '/001/\1'),
    updated_at = NOW()
WHERE nomor_kontrak IS NOT NULL
  AND nomor_kontrak !~ '/[0-9]{3}/[0-9]{4}$';

-- 2) Rekening kredit kontrak: prepend 001 jika belum diawali 001
UPDATE loan_contracts
SET nomor_rekening_kredit = '001' || nomor_rekening_kredit,
    updated_at = NOW()
WHERE nomor_rekening_kredit IS NOT NULL
  AND nomor_rekening_kredit NOT LIKE '001%';

-- 3) Denorm transaksi — samakan dari kontrak
UPDATE transaksi_deposits d
SET nomor_rekening_kredit = lc.nomor_rekening_kredit
FROM loan_contracts lc
WHERE d.loan_contract_id = lc.id
  AND lc.nomor_rekening_kredit IS NOT NULL
  AND d.nomor_rekening_kredit IS DISTINCT FROM lc.nomor_rekening_kredit;

UPDATE transaksi_withdrawals d
SET nomor_rekening_kredit = lc.nomor_rekening_kredit
FROM loan_contracts lc
WHERE d.loan_contract_id = lc.id
  AND lc.nomor_rekening_kredit IS NOT NULL
  AND d.nomor_rekening_kredit IS DISTINCT FROM lc.nomor_rekening_kredit;

UPDATE transaksi_early_payoffs d
SET nomor_rekening_kredit = lc.nomor_rekening_kredit
FROM loan_contracts lc
WHERE d.loan_contract_id = lc.id
  AND lc.nomor_rekening_kredit IS NOT NULL
  AND d.nomor_rekening_kredit IS DISTINCT FROM lc.nomor_rekening_kredit;

UPDATE transaksi_incomes d
SET nomor_rekening_kredit = lc.nomor_rekening_kredit
FROM loan_contracts lc
WHERE d.loan_contract_id = lc.id
  AND d.nomor_rekening_kredit IS NOT NULL
  AND lc.nomor_rekening_kredit IS NOT NULL
  AND d.nomor_rekening_kredit IS DISTINCT FROM lc.nomor_rekening_kredit;

UPDATE transaksi_expenses d
SET nomor_rekening_kredit = lc.nomor_rekening_kredit
FROM loan_contracts lc
WHERE d.loan_contract_id = lc.id
  AND d.nomor_rekening_kredit IS NOT NULL
  AND lc.nomor_rekening_kredit IS NOT NULL
  AND d.nomor_rekening_kredit IS DISTINCT FROM lc.nomor_rekening_kredit;

-- 4) Orphan denorm (jika ada) — prepend 001
UPDATE transaksi_deposits
SET nomor_rekening_kredit = '001' || nomor_rekening_kredit
WHERE nomor_rekening_kredit NOT LIKE '001%';

UPDATE transaksi_withdrawals
SET nomor_rekening_kredit = '001' || nomor_rekening_kredit
WHERE nomor_rekening_kredit NOT LIKE '001%';

UPDATE transaksi_early_payoffs
SET nomor_rekening_kredit = '001' || nomor_rekening_kredit
WHERE nomor_rekening_kredit NOT LIKE '001%';

UPDATE transaksi_incomes
SET nomor_rekening_kredit = '001' || nomor_rekening_kredit
WHERE nomor_rekening_kredit IS NOT NULL
  AND nomor_rekening_kredit NOT LIKE '001%';

UPDATE transaksi_expenses
SET nomor_rekening_kredit = '001' || nomor_rekening_kredit
WHERE nomor_rekening_kredit IS NOT NULL
  AND nomor_rekening_kredit NOT LIKE '001%';

-- 5) Sync sequence → max+1 agar Setuju baru tidak bentrok
UPDATE penomoran_kontrak_seq s
SET next_value = GREATEST(
  s.next_value,
  COALESCE((
    SELECT MAX(SUBSTRING(lc.nomor_kontrak FROM 1 FOR 4)::BIGINT) + 1
    FROM loan_contracts lc
    WHERE lc.nomor_kontrak IS NOT NULL
      AND SUBSTRING(lc.nomor_kontrak FROM length(lc.nomor_kontrak) - 3 FOR 4) = s.tahun::text
      AND lc.nomor_kontrak ~ '^[0-9]{4}/'
  ), s.next_value)
);

UPDATE penomoran_rekening_seq
SET next_value = GREATEST(
  next_value,
  COALESCE((
    SELECT MAX(RIGHT(nomor_rekening_kredit, 5)::BIGINT) + 1
    FROM loan_contracts
    WHERE nomor_rekening_kredit IS NOT NULL
      AND nomor_rekening_kredit ~ '[0-9]{5}$'
  ), next_value)
)
WHERE id = 1;

-- 6) Kunci edit Setting Penomoran jika sudah ada nomor
UPDATE penomoran_settings
SET kontrak_pernah_terbit = TRUE,
    updated_at = NOW()
WHERE id = 1
  AND EXISTS (SELECT 1 FROM loan_contracts WHERE nomor_kontrak IS NOT NULL);

UPDATE penomoran_settings
SET rekening_pernah_terbit = TRUE,
    updated_at = NOW()
WHERE id = 1
  AND EXISTS (SELECT 1 FROM loan_contracts WHERE nomor_rekening_kredit IS NOT NULL);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_11_2_penomoran_backfill_001', 'V132')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
