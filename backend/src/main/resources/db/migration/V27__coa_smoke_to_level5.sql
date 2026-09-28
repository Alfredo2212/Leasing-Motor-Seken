-- Phase 6.1.1 — Bentuk ulang leaf smoke L2 → pohon 5 level (blueprint §12.13)
-- Mapping lama (Master Teller / PPKA / snapshot teller) di-remap ke leaf L5 baru.

-- ========== ASET: Kas Teller (lama 110101 → 111101) ==========
INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '110000', 'KAS (smoke)', 'Header L2 uji Module 6.1', 2, r.id, FALSE, FALSE, FALSE
FROM chart_of_accounts r WHERE r.kode = '100000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '111000', 'KAS TELLER (smoke)', 'Header L3 uji Module 6.1', 3, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '110000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '111100', 'KAS TELLER HDR (smoke)', 'Header L4 uji Module 6.1', 4, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '111000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '111101', 'Kas Teller (smoke)', 'Leaf L5 — pengganti 110101', 5, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '111100'
ON CONFLICT (kode) DO NOTHING;

-- ========== ASET: Bank Transfer (lama 110201 → 121101) ==========
INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '120000', 'BANK (smoke)', 'Header L2 uji Module 6.1', 2, r.id, FALSE, FALSE, FALSE
FROM chart_of_accounts r WHERE r.kode = '100000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '121000', 'BANK TRANSFER (smoke)', 'Header L3 uji Module 6.1', 3, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '120000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '121100', 'BANK TRANSFER HDR (smoke)', 'Header L4 uji Module 6.1', 4, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '121000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '121101', 'Bank Transfer (smoke)', 'Leaf L5 — pengganti 110201', 5, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '121100'
ON CONFLICT (kode) DO NOTHING;

-- ========== ASET: PPKA pencadangan (lama 110901 → 191101) ==========
INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '190000', 'PPKA ASET (smoke)', 'Header L2 uji Module 6.1', 2, r.id, FALSE, FALSE, FALSE
FROM chart_of_accounts r WHERE r.kode = '100000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '191000', 'PENCADANGAN PPKA (smoke)', 'Header L3 uji Module 6.1', 3, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '190000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '191100', 'PENCADANGAN PPKA HDR (smoke)', 'Header L4 uji Module 6.1', 4, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '191000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '191101', 'Aset Pencadangan PPKA (smoke)', 'Leaf L5 — pengganti 110901', 5, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '191100'
ON CONFLICT (kode) DO NOTHING;

-- ========== KEWAJIBAN: Titipan (lama 210101 → 211101) ==========
INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '210000', 'TITIPAN (smoke)', 'Header L2 uji Module 6.1', 2, r.id, FALSE, FALSE, FALSE
FROM chart_of_accounts r WHERE r.kode = '200000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '211000', 'TITIPAN NASABAH (smoke)', 'Header L3 uji Module 6.1', 3, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '210000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '211100', 'TITIPAN NASABAH HDR (smoke)', 'Header L4 uji Module 6.1', 4, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '211000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '211101', 'Titipan Nasabah (smoke)', 'Leaf L5 — pengganti 210101', 5, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '211100'
ON CONFLICT (kode) DO NOTHING;

-- ========== PENDAPATAN: Pemulihan PPKA (lama 410901 → 411101) ==========
INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '410000', 'PENDAPATAN PPKA (smoke)', 'Header L2 uji Module 6.1', 2, r.id, FALSE, FALSE, FALSE
FROM chart_of_accounts r WHERE r.kode = '400000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '411000', 'PEMULIHAN PPKA (smoke)', 'Header L3 uji Module 6.1', 3, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '410000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '411100', 'PEMULIHAN PPKA HDR (smoke)', 'Header L4 uji Module 6.1', 4, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '411000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '411101', 'Pendapatan Pemulihan PPKA (smoke)', 'Leaf L5 — pengganti 410901', 5, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '411100'
ON CONFLICT (kode) DO NOTHING;

-- ========== BEBAN: Pencadangan PPKA (lama 510901 → 511101) ==========
INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '510000', 'BEBAN PPKA (smoke)', 'Header L2 uji Module 6.1', 2, r.id, FALSE, FALSE, FALSE
FROM chart_of_accounts r WHERE r.kode = '500000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '511000', 'PENCADANGAN BEBAN (smoke)', 'Header L3 uji Module 6.1', 3, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '510000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '511100', 'PENCADANGAN BEBAN HDR (smoke)', 'Header L4 uji Module 6.1', 4, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '511000'
ON CONFLICT (kode) DO NOTHING;

INSERT INTO chart_of_accounts (kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag)
SELECT '511101', 'Beban Pencadangan PPKA (smoke)', 'Leaf L5 — pengganti 510901', 5, p.id, FALSE, FALSE, FALSE
FROM chart_of_accounts p WHERE p.kode = '511100'
ON CONFLICT (kode) DO NOTHING;

-- ========== Salin used_flag lama → leaf baru ==========
UPDATE chart_of_accounts n
SET used_flag = TRUE, updated_at = NOW()
FROM chart_of_accounts o
WHERE o.kode = '110101' AND n.kode = '111101' AND o.used_flag = TRUE;

UPDATE chart_of_accounts n
SET used_flag = TRUE, updated_at = NOW()
FROM chart_of_accounts o
WHERE o.kode = '110201' AND n.kode = '121101' AND o.used_flag = TRUE;

UPDATE chart_of_accounts n
SET used_flag = TRUE, updated_at = NOW()
FROM chart_of_accounts o
WHERE o.kode = '110901' AND n.kode = '191101' AND o.used_flag = TRUE;

UPDATE chart_of_accounts n
SET used_flag = TRUE, updated_at = NOW()
FROM chart_of_accounts o
WHERE o.kode = '210101' AND n.kode = '211101' AND o.used_flag = TRUE;

UPDATE chart_of_accounts n
SET used_flag = TRUE, updated_at = NOW()
FROM chart_of_accounts o
WHERE o.kode = '410901' AND n.kode = '411101' AND o.used_flag = TRUE;

UPDATE chart_of_accounts n
SET used_flag = TRUE, updated_at = NOW()
FROM chart_of_accounts o
WHERE o.kode = '510901' AND n.kode = '511101' AND o.used_flag = TRUE;

-- ========== Remap FK (helper via join old→new) ==========
-- master_teller_coa_maps
UPDATE master_teller_coa_maps m
SET coa_debit_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE m.coa_debit_id = o.id;

UPDATE master_teller_coa_maps m
SET coa_credit_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE m.coa_credit_id = o.id;

-- master_kredit_ppka_coa
UPDATE master_kredit_ppka_coa m
SET coa_aset_pencadangan_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (o.kode = '110901' AND n.kode = '191101')
WHERE m.coa_aset_pencadangan_id = o.id;

UPDATE master_kredit_ppka_coa m
SET coa_beban_pencadangan_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (o.kode = '510901' AND n.kode = '511101')
WHERE m.coa_beban_pencadangan_id = o.id;

UPDATE master_kredit_ppka_coa m
SET coa_pendapatan_pemulihan_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (o.kode = '410901' AND n.kode = '411101')
WHERE m.coa_pendapatan_pemulihan_id = o.id;

-- teller_deposits
UPDATE teller_deposits t
SET coa_debit_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
)
WHERE t.coa_debit_id = o.id;

UPDATE teller_deposits t
SET coa_credit_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
)
WHERE t.coa_credit_id = o.id;

-- teller_deposit_reversals
UPDATE teller_deposit_reversals t
SET coa_debit_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
)
WHERE t.coa_debit_id = o.id;

UPDATE teller_deposit_reversals t
SET coa_credit_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
)
WHERE t.coa_credit_id = o.id;

-- teller_early_payoffs (8 kolom COA)
UPDATE teller_early_payoffs t
SET coa_debit_pokok_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE t.coa_debit_pokok_id = o.id;

UPDATE teller_early_payoffs t
SET coa_credit_pokok_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE t.coa_credit_pokok_id = o.id;

UPDATE teller_early_payoffs t
SET coa_debit_bunga_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE t.coa_debit_bunga_id = o.id;

UPDATE teller_early_payoffs t
SET coa_credit_bunga_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE t.coa_credit_bunga_id = o.id;

UPDATE teller_early_payoffs t
SET coa_debit_penalty_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE t.coa_debit_penalty_id = o.id;

UPDATE teller_early_payoffs t
SET coa_credit_penalty_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE t.coa_credit_penalty_id = o.id;

UPDATE teller_early_payoffs t
SET coa_debit_denda_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE t.coa_debit_denda_id = o.id;

UPDATE teller_early_payoffs t
SET coa_credit_denda_id = n.id
FROM chart_of_accounts o
JOIN chart_of_accounts n ON (
    (o.kode = '110101' AND n.kode = '111101')
 OR (o.kode = '110201' AND n.kode = '121101')
 OR (o.kode = '210101' AND n.kode = '211101')
 OR (o.kode = '110901' AND n.kode = '191101')
 OR (o.kode = '410901' AND n.kode = '411101')
 OR (o.kode = '510901' AND n.kode = '511101')
)
WHERE t.coa_credit_denda_id = o.id;

-- ========== Hapus leaf smoke L2 lama ==========
DELETE FROM chart_of_accounts
WHERE kode IN ('110101', '110201', '110901', '210101', '410901', '510901');

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_coa', '6.1.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
