-- Phase 4: physical rename teller_* / master_teller_* → transaksi_* / master_transaksi_*
-- mapping_code KAS_TELLER and COA smoke "Kas Teller" intentionally unchanged.

-- =====================================================================
-- 1) Tables
-- =====================================================================
ALTER TABLE master_teller_coa_maps RENAME TO master_transaksi_coa_maps;
ALTER TABLE master_teller_globals RENAME TO master_transaksi_globals;

ALTER TABLE teller_deposits RENAME TO transaksi_deposits;
ALTER TABLE teller_deposit_reversals RENAME TO transaksi_deposit_reversals;
ALTER TABLE teller_early_payoffs RENAME TO transaksi_early_payoffs;
ALTER TABLE teller_withdrawals RENAME TO transaksi_withdrawals;
ALTER TABLE teller_transfers RENAME TO transaksi_transfers;
ALTER TABLE teller_incomes RENAME TO transaksi_incomes;
ALTER TABLE teller_expenses RENAME TO transaksi_expenses;
ALTER TABLE teller_kas_kasanah RENAME TO transaksi_kas_kasanah;
ALTER TABLE teller_ledger_lokal RENAME TO transaksi_ledger_lokal;
ALTER TABLE teller_reversals RENAME TO transaksi_reversals;

-- =====================================================================
-- 2) Columns user_teller_id → user_transaksi_id
-- =====================================================================
ALTER TABLE transaksi_deposits RENAME COLUMN user_teller_id TO user_transaksi_id;
ALTER TABLE transaksi_withdrawals RENAME COLUMN user_teller_id TO user_transaksi_id;
ALTER TABLE transaksi_transfers RENAME COLUMN user_teller_id TO user_transaksi_id;
ALTER TABLE transaksi_incomes RENAME COLUMN user_teller_id TO user_transaksi_id;
ALTER TABLE transaksi_expenses RENAME COLUMN user_teller_id TO user_transaksi_id;
ALTER TABLE transaksi_kas_kasanah RENAME COLUMN user_teller_id TO user_transaksi_id;
ALTER TABLE transaksi_ledger_lokal RENAME COLUMN user_teller_id TO user_transaksi_id;

-- =====================================================================
-- 3) Sequences (SERIAL / BIGSERIAL)
-- =====================================================================
ALTER SEQUENCE IF EXISTS master_teller_coa_maps_id_seq RENAME TO master_transaksi_coa_maps_id_seq;
ALTER SEQUENCE IF EXISTS master_teller_globals_id_seq RENAME TO master_transaksi_globals_id_seq;
ALTER SEQUENCE IF EXISTS teller_deposits_id_seq RENAME TO transaksi_deposits_id_seq;
ALTER SEQUENCE IF EXISTS teller_deposit_reversals_id_seq RENAME TO transaksi_deposit_reversals_id_seq;
ALTER SEQUENCE IF EXISTS teller_early_payoffs_id_seq RENAME TO transaksi_early_payoffs_id_seq;
ALTER SEQUENCE IF EXISTS teller_withdrawals_id_seq RENAME TO transaksi_withdrawals_id_seq;
ALTER SEQUENCE IF EXISTS teller_transfers_id_seq RENAME TO transaksi_transfers_id_seq;
ALTER SEQUENCE IF EXISTS teller_incomes_id_seq RENAME TO transaksi_incomes_id_seq;
ALTER SEQUENCE IF EXISTS teller_expenses_id_seq RENAME TO transaksi_expenses_id_seq;
ALTER SEQUENCE IF EXISTS teller_kas_kasanah_id_seq RENAME TO transaksi_kas_kasanah_id_seq;
ALTER SEQUENCE IF EXISTS teller_ledger_lokal_id_seq RENAME TO transaksi_ledger_lokal_id_seq;
ALTER SEQUENCE IF EXISTS teller_reversals_id_seq RENAME TO transaksi_reversals_id_seq;

-- =====================================================================
-- 4) Primary keys
-- =====================================================================
ALTER TABLE master_transaksi_coa_maps RENAME CONSTRAINT master_teller_coa_maps_pkey TO master_transaksi_coa_maps_pkey;
ALTER TABLE master_transaksi_globals RENAME CONSTRAINT master_teller_globals_pkey TO master_transaksi_globals_pkey;
ALTER TABLE transaksi_deposits RENAME CONSTRAINT teller_deposits_pkey TO transaksi_deposits_pkey;
ALTER TABLE transaksi_deposit_reversals RENAME CONSTRAINT teller_deposit_reversals_pkey TO transaksi_deposit_reversals_pkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_pkey TO transaksi_early_payoffs_pkey;
ALTER TABLE transaksi_withdrawals RENAME CONSTRAINT teller_withdrawals_pkey TO transaksi_withdrawals_pkey;
ALTER TABLE transaksi_transfers RENAME CONSTRAINT teller_transfers_pkey TO transaksi_transfers_pkey;
ALTER TABLE transaksi_incomes RENAME CONSTRAINT teller_incomes_pkey TO transaksi_incomes_pkey;
ALTER TABLE transaksi_expenses RENAME CONSTRAINT teller_expenses_pkey TO transaksi_expenses_pkey;
ALTER TABLE transaksi_kas_kasanah RENAME CONSTRAINT teller_kas_kasanah_pkey TO transaksi_kas_kasanah_pkey;
ALTER TABLE transaksi_ledger_lokal RENAME CONSTRAINT teller_ledger_lokal_pkey TO transaksi_ledger_lokal_pkey;
ALTER TABLE transaksi_reversals RENAME CONSTRAINT teller_reversals_pkey TO transaksi_reversals_pkey;

-- =====================================================================
-- 5) Check / unique named constraints
-- =====================================================================
-- master_transaksi_coa_maps
ALTER TABLE master_transaksi_coa_maps RENAME CONSTRAINT uq_master_teller_user_code TO uq_master_transaksi_user_code;
ALTER TABLE master_transaksi_coa_maps RENAME CONSTRAINT ck_master_teller_mapping_code TO ck_master_transaksi_mapping_code;

-- master_transaksi_globals
ALTER TABLE master_transaksi_globals RENAME CONSTRAINT ck_master_teller_globals_singleton TO ck_master_transaksi_globals_singleton;

-- transaksi_deposits
ALTER TABLE transaksi_deposits RENAME CONSTRAINT ck_teller_deposits_nominal TO ck_transaksi_deposits_nominal;
ALTER TABLE transaksi_deposits RENAME CONSTRAINT ck_teller_deposits_metode TO ck_transaksi_deposits_metode;
ALTER TABLE transaksi_deposits RENAME CONSTRAINT ck_teller_deposits_status TO ck_transaksi_deposits_status;

-- transaksi_deposit_reversals
ALTER TABLE transaksi_deposit_reversals RENAME CONSTRAINT ck_teller_rev_nominal TO ck_transaksi_deposit_rev_nominal;
ALTER TABLE transaksi_deposit_reversals RENAME CONSTRAINT ck_teller_rev_status TO ck_transaksi_deposit_rev_status;

-- transaksi_early_payoffs
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT ck_teller_ep_total TO ck_transaksi_ep_total;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT ck_teller_ep_penalty_pct TO ck_transaksi_ep_penalty_pct;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT ck_teller_ep_status TO ck_transaksi_ep_status;

-- transaksi_withdrawals
ALTER TABLE transaksi_withdrawals RENAME CONSTRAINT ck_teller_withdrawals_nominal TO ck_transaksi_withdrawals_nominal;
ALTER TABLE transaksi_withdrawals RENAME CONSTRAINT ck_teller_withdrawals_metode TO ck_transaksi_withdrawals_metode;
ALTER TABLE transaksi_withdrawals RENAME CONSTRAINT ck_teller_withdrawals_status TO ck_transaksi_withdrawals_status;

-- transaksi_transfers
ALTER TABLE transaksi_transfers RENAME CONSTRAINT ck_teller_transfers_nominal TO ck_transaksi_transfers_nominal;
ALTER TABLE transaksi_transfers RENAME CONSTRAINT ck_teller_transfers_status TO ck_transaksi_transfers_status;
ALTER TABLE transaksi_transfers RENAME CONSTRAINT ck_teller_transfers_beda_rekening TO ck_transaksi_transfers_beda_rekening;

-- transaksi_incomes
ALTER TABLE transaksi_incomes RENAME CONSTRAINT ck_teller_incomes_nominal TO ck_transaksi_incomes_nominal;
ALTER TABLE transaksi_incomes RENAME CONSTRAINT ck_teller_incomes_channel TO ck_transaksi_incomes_channel;
ALTER TABLE transaksi_incomes RENAME CONSTRAINT ck_teller_incomes_status TO ck_transaksi_incomes_status;
ALTER TABLE transaksi_incomes RENAME CONSTRAINT ck_teller_incomes_titipan_norek TO ck_transaksi_incomes_titipan_norek;

-- transaksi_expenses
ALTER TABLE transaksi_expenses RENAME CONSTRAINT ck_teller_expenses_nominal TO ck_transaksi_expenses_nominal;
ALTER TABLE transaksi_expenses RENAME CONSTRAINT ck_teller_expenses_channel TO ck_transaksi_expenses_channel;
ALTER TABLE transaksi_expenses RENAME CONSTRAINT ck_teller_expenses_status TO ck_transaksi_expenses_status;
ALTER TABLE transaksi_expenses RENAME CONSTRAINT ck_teller_expenses_titipan_norek TO ck_transaksi_expenses_titipan_norek;

-- transaksi_kas_kasanah
ALTER TABLE transaksi_kas_kasanah RENAME CONSTRAINT ck_teller_kas_kasanah_nominal TO ck_transaksi_kas_kasanah_nominal;
ALTER TABLE transaksi_kas_kasanah RENAME CONSTRAINT ck_teller_kas_kasanah_jenis TO ck_transaksi_kas_kasanah_jenis;
ALTER TABLE transaksi_kas_kasanah RENAME CONSTRAINT ck_teller_kas_kasanah_txn TO ck_transaksi_kas_kasanah_txn;
ALTER TABLE transaksi_kas_kasanah RENAME CONSTRAINT ck_teller_kas_kasanah_status TO ck_transaksi_kas_kasanah_status;

-- transaksi_ledger_lokal
ALTER TABLE transaksi_ledger_lokal RENAME CONSTRAINT ck_teller_ledger_lokal_nominal TO ck_transaksi_ledger_lokal_nominal;
ALTER TABLE transaksi_ledger_lokal RENAME CONSTRAINT ck_teller_ledger_lokal_txn TO ck_transaksi_ledger_lokal_txn;
ALTER TABLE transaksi_ledger_lokal RENAME CONSTRAINT ck_teller_ledger_lokal_status TO ck_transaksi_ledger_lokal_status;

-- transaksi_reversals
ALTER TABLE transaksi_reversals RENAME CONSTRAINT ck_teller_reversals_nominal TO ck_transaksi_reversals_nominal;
ALTER TABLE transaksi_reversals RENAME CONSTRAINT ck_teller_reversals_txn TO ck_transaksi_reversals_txn;
ALTER TABLE transaksi_reversals RENAME CONSTRAINT ck_teller_reversals_status TO ck_transaksi_reversals_status;
ALTER TABLE transaksi_reversals RENAME CONSTRAINT uq_teller_reversals_kode TO uq_transaksi_reversals_kode;

-- =====================================================================
-- 6) Foreign keys
-- =====================================================================
-- master_transaksi_coa_maps
ALTER TABLE master_transaksi_coa_maps RENAME CONSTRAINT master_teller_coa_maps_user_id_fkey TO master_transaksi_coa_maps_user_id_fkey;
ALTER TABLE master_transaksi_coa_maps RENAME CONSTRAINT master_teller_coa_maps_coa_debit_id_fkey TO master_transaksi_coa_maps_coa_debit_id_fkey;
ALTER TABLE master_transaksi_coa_maps RENAME CONSTRAINT master_teller_coa_maps_coa_credit_id_fkey TO master_transaksi_coa_maps_coa_credit_id_fkey;
ALTER TABLE master_transaksi_coa_maps RENAME CONSTRAINT master_teller_coa_maps_updated_by_fkey TO master_transaksi_coa_maps_updated_by_fkey;

-- master_transaksi_globals
ALTER TABLE master_transaksi_globals RENAME CONSTRAINT master_teller_globals_titipan_nasabah_coa_id_fkey TO master_transaksi_globals_titipan_nasabah_coa_id_fkey;
ALTER TABLE master_transaksi_globals RENAME CONSTRAINT master_teller_globals_updated_by_fkey TO master_transaksi_globals_updated_by_fkey;

-- transaksi_deposits
ALTER TABLE transaksi_deposits RENAME CONSTRAINT teller_deposits_loan_contract_id_fkey TO transaksi_deposits_loan_contract_id_fkey;
ALTER TABLE transaksi_deposits RENAME CONSTRAINT teller_deposits_user_teller_id_fkey TO transaksi_deposits_user_transaksi_id_fkey;
ALTER TABLE transaksi_deposits RENAME CONSTRAINT teller_deposits_coa_debit_id_fkey TO transaksi_deposits_coa_debit_id_fkey;
ALTER TABLE transaksi_deposits RENAME CONSTRAINT teller_deposits_coa_credit_id_fkey TO transaksi_deposits_coa_credit_id_fkey;

-- transaksi_deposit_reversals
ALTER TABLE transaksi_deposit_reversals RENAME CONSTRAINT teller_deposit_reversals_deposit_id_fkey TO transaksi_deposit_reversals_deposit_id_fkey;
ALTER TABLE transaksi_deposit_reversals RENAME CONSTRAINT teller_deposit_reversals_user_pengaju_id_fkey TO transaksi_deposit_reversals_user_pengaju_id_fkey;
ALTER TABLE transaksi_deposit_reversals RENAME CONSTRAINT teller_deposit_reversals_loan_contract_id_fkey TO transaksi_deposit_reversals_loan_contract_id_fkey;
ALTER TABLE transaksi_deposit_reversals RENAME CONSTRAINT teller_deposit_reversals_coa_debit_id_fkey TO transaksi_deposit_reversals_coa_debit_id_fkey;
ALTER TABLE transaksi_deposit_reversals RENAME CONSTRAINT teller_deposit_reversals_coa_credit_id_fkey TO transaksi_deposit_reversals_coa_credit_id_fkey;

-- transaksi_early_payoffs
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_loan_contract_id_fkey TO transaksi_early_payoffs_loan_contract_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_user_pengaju_id_fkey TO transaksi_early_payoffs_user_pengaju_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_coa_debit_pokok_id_fkey TO transaksi_early_payoffs_coa_debit_pokok_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_coa_credit_pokok_id_fkey TO transaksi_early_payoffs_coa_credit_pokok_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_coa_debit_bunga_id_fkey TO transaksi_early_payoffs_coa_debit_bunga_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_coa_credit_bunga_id_fkey TO transaksi_early_payoffs_coa_credit_bunga_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_coa_debit_penalty_id_fkey TO transaksi_early_payoffs_coa_debit_penalty_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_coa_credit_penalty_id_fkey TO transaksi_early_payoffs_coa_credit_penalty_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_coa_debit_denda_id_fkey TO transaksi_early_payoffs_coa_debit_denda_id_fkey;
ALTER TABLE transaksi_early_payoffs RENAME CONSTRAINT teller_early_payoffs_coa_credit_denda_id_fkey TO transaksi_early_payoffs_coa_credit_denda_id_fkey;

-- transaksi_withdrawals
ALTER TABLE transaksi_withdrawals RENAME CONSTRAINT teller_withdrawals_loan_contract_id_fkey TO transaksi_withdrawals_loan_contract_id_fkey;
ALTER TABLE transaksi_withdrawals RENAME CONSTRAINT teller_withdrawals_user_teller_id_fkey TO transaksi_withdrawals_user_transaksi_id_fkey;
ALTER TABLE transaksi_withdrawals RENAME CONSTRAINT teller_withdrawals_coa_debit_id_fkey TO transaksi_withdrawals_coa_debit_id_fkey;
ALTER TABLE transaksi_withdrawals RENAME CONSTRAINT teller_withdrawals_coa_credit_id_fkey TO transaksi_withdrawals_coa_credit_id_fkey;

-- transaksi_transfers
ALTER TABLE transaksi_transfers RENAME CONSTRAINT teller_transfers_loan_contract_id_sumber_fkey TO transaksi_transfers_loan_contract_id_sumber_fkey;
ALTER TABLE transaksi_transfers RENAME CONSTRAINT teller_transfers_loan_contract_id_tujuan_fkey TO transaksi_transfers_loan_contract_id_tujuan_fkey;
ALTER TABLE transaksi_transfers RENAME CONSTRAINT teller_transfers_user_teller_id_fkey TO transaksi_transfers_user_transaksi_id_fkey;
ALTER TABLE transaksi_transfers RENAME CONSTRAINT teller_transfers_coa_titipan_id_fkey TO transaksi_transfers_coa_titipan_id_fkey;

-- transaksi_incomes
ALTER TABLE transaksi_incomes RENAME CONSTRAINT teller_incomes_loan_contract_id_fkey TO transaksi_incomes_loan_contract_id_fkey;
ALTER TABLE transaksi_incomes RENAME CONSTRAINT teller_incomes_user_teller_id_fkey TO transaksi_incomes_user_transaksi_id_fkey;
ALTER TABLE transaksi_incomes RENAME CONSTRAINT teller_incomes_coa_debit_id_fkey TO transaksi_incomes_coa_debit_id_fkey;
ALTER TABLE transaksi_incomes RENAME CONSTRAINT teller_incomes_coa_credit_id_fkey TO transaksi_incomes_coa_credit_id_fkey;

-- transaksi_expenses
ALTER TABLE transaksi_expenses RENAME CONSTRAINT teller_expenses_loan_contract_id_fkey TO transaksi_expenses_loan_contract_id_fkey;
ALTER TABLE transaksi_expenses RENAME CONSTRAINT teller_expenses_user_teller_id_fkey TO transaksi_expenses_user_transaksi_id_fkey;
ALTER TABLE transaksi_expenses RENAME CONSTRAINT teller_expenses_coa_debit_id_fkey TO transaksi_expenses_coa_debit_id_fkey;
ALTER TABLE transaksi_expenses RENAME CONSTRAINT teller_expenses_coa_credit_id_fkey TO transaksi_expenses_coa_credit_id_fkey;

-- transaksi_kas_kasanah
ALTER TABLE transaksi_kas_kasanah RENAME CONSTRAINT teller_kas_kasanah_user_teller_id_fkey TO transaksi_kas_kasanah_user_transaksi_id_fkey;
ALTER TABLE transaksi_kas_kasanah RENAME CONSTRAINT teller_kas_kasanah_coa_debit_id_fkey TO transaksi_kas_kasanah_coa_debit_id_fkey;
ALTER TABLE transaksi_kas_kasanah RENAME CONSTRAINT teller_kas_kasanah_coa_credit_id_fkey TO transaksi_kas_kasanah_coa_credit_id_fkey;

-- transaksi_ledger_lokal
ALTER TABLE transaksi_ledger_lokal RENAME CONSTRAINT teller_ledger_lokal_user_teller_id_fkey TO transaksi_ledger_lokal_user_transaksi_id_fkey;
ALTER TABLE transaksi_ledger_lokal RENAME CONSTRAINT teller_ledger_lokal_coa_debit_id_fkey TO transaksi_ledger_lokal_coa_debit_id_fkey;
ALTER TABLE transaksi_ledger_lokal RENAME CONSTRAINT teller_ledger_lokal_coa_credit_id_fkey TO transaksi_ledger_lokal_coa_credit_id_fkey;

-- transaksi_reversals
ALTER TABLE transaksi_reversals RENAME CONSTRAINT teller_reversals_user_pengaju_id_fkey TO transaksi_reversals_user_pengaju_id_fkey;
ALTER TABLE transaksi_reversals RENAME CONSTRAINT teller_reversals_coa_debit_id_fkey TO transaksi_reversals_coa_debit_id_fkey;
ALTER TABLE transaksi_reversals RENAME CONSTRAINT teller_reversals_coa_credit_id_fkey TO transaksi_reversals_coa_credit_id_fkey;

-- =====================================================================
-- 7) Indexes (non-constraint / secondary)
-- =====================================================================
-- master
ALTER INDEX IF EXISTS idx_master_teller_user RENAME TO idx_master_transaksi_user;

-- deposits
ALTER INDEX IF EXISTS idx_teller_deposits_loan RENAME TO idx_transaksi_deposits_loan;
ALTER INDEX IF EXISTS idx_teller_deposits_teller_tgl RENAME TO idx_transaksi_deposits_user_tgl;
ALTER INDEX IF EXISTS idx_teller_deposits_norek RENAME TO idx_transaksi_deposits_norek;
ALTER INDEX IF EXISTS idx_teller_deposits_status RENAME TO idx_transaksi_deposits_status;
ALTER INDEX IF EXISTS uq_teller_deposits_kode RENAME TO uq_transaksi_deposits_kode;

-- deposit_reversals
ALTER INDEX IF EXISTS idx_teller_rev_deposit RENAME TO idx_transaksi_deposit_rev_deposit;
ALTER INDEX IF EXISTS idx_teller_rev_pengaju RENAME TO idx_transaksi_deposit_rev_pengaju;
ALTER INDEX IF EXISTS idx_teller_rev_loan RENAME TO idx_transaksi_deposit_rev_loan;
ALTER INDEX IF EXISTS idx_teller_rev_status RENAME TO idx_transaksi_deposit_rev_status;
ALTER INDEX IF EXISTS idx_teller_rev_otor RENAME TO idx_transaksi_deposit_rev_otor;
ALTER INDEX IF EXISTS uq_teller_rev_posted_deposit RENAME TO uq_transaksi_deposit_rev_posted;
ALTER INDEX IF EXISTS uq_teller_rev_menunggu_deposit RENAME TO uq_transaksi_deposit_rev_menunggu;

-- early_payoffs
ALTER INDEX IF EXISTS idx_teller_ep_loan RENAME TO idx_transaksi_ep_loan;
ALTER INDEX IF EXISTS idx_teller_ep_pengaju RENAME TO idx_transaksi_ep_pengaju;
ALTER INDEX IF EXISTS idx_teller_ep_norek RENAME TO idx_transaksi_ep_norek;
ALTER INDEX IF EXISTS idx_teller_ep_status RENAME TO idx_transaksi_ep_status;
ALTER INDEX IF EXISTS idx_teller_ep_otor RENAME TO idx_transaksi_ep_otor;
ALTER INDEX IF EXISTS uq_teller_ep_posted_loan RENAME TO uq_transaksi_ep_posted_loan;
ALTER INDEX IF EXISTS uq_teller_ep_menunggu_loan RENAME TO uq_transaksi_ep_menunggu_loan;

-- withdrawals
ALTER INDEX IF EXISTS idx_teller_withdrawals_loan RENAME TO idx_transaksi_withdrawals_loan;
ALTER INDEX IF EXISTS idx_teller_withdrawals_teller_tgl RENAME TO idx_transaksi_withdrawals_user_tgl;
ALTER INDEX IF EXISTS idx_teller_withdrawals_norek RENAME TO idx_transaksi_withdrawals_norek;
ALTER INDEX IF EXISTS idx_teller_withdrawals_status RENAME TO idx_transaksi_withdrawals_status;
ALTER INDEX IF EXISTS uq_teller_withdrawals_kode RENAME TO uq_transaksi_withdrawals_kode;

-- transfers
ALTER INDEX IF EXISTS idx_teller_transfers_sumber RENAME TO idx_transaksi_transfers_sumber;
ALTER INDEX IF EXISTS idx_teller_transfers_tujuan RENAME TO idx_transaksi_transfers_tujuan;
ALTER INDEX IF EXISTS idx_teller_transfers_teller_tgl RENAME TO idx_transaksi_transfers_user_tgl;
ALTER INDEX IF EXISTS idx_teller_transfers_status RENAME TO idx_transaksi_transfers_status;
ALTER INDEX IF EXISTS uq_teller_transfers_kode RENAME TO uq_transaksi_transfers_kode;

-- incomes
ALTER INDEX IF EXISTS idx_teller_incomes_loan RENAME TO idx_transaksi_incomes_loan;
ALTER INDEX IF EXISTS idx_teller_incomes_teller_tgl RENAME TO idx_transaksi_incomes_user_tgl;
ALTER INDEX IF EXISTS idx_teller_incomes_status RENAME TO idx_transaksi_incomes_status;
ALTER INDEX IF EXISTS uq_teller_incomes_kode RENAME TO uq_transaksi_incomes_kode;

-- expenses
ALTER INDEX IF EXISTS idx_teller_expenses_loan RENAME TO idx_transaksi_expenses_loan;
ALTER INDEX IF EXISTS idx_teller_expenses_teller_tgl RENAME TO idx_transaksi_expenses_user_tgl;
ALTER INDEX IF EXISTS idx_teller_expenses_status RENAME TO idx_transaksi_expenses_status;
ALTER INDEX IF EXISTS uq_teller_expenses_kode RENAME TO uq_transaksi_expenses_kode;

-- kas_kasanah
ALTER INDEX IF EXISTS idx_teller_kas_kasanah_teller_tgl RENAME TO idx_transaksi_kas_kasanah_user_tgl;
ALTER INDEX IF EXISTS idx_teller_kas_kasanah_status RENAME TO idx_transaksi_kas_kasanah_status;
ALTER INDEX IF EXISTS uq_teller_kas_kasanah_kode RENAME TO uq_transaksi_kas_kasanah_kode;

-- ledger_lokal
ALTER INDEX IF EXISTS uq_teller_ledger_lokal_kode RENAME TO uq_transaksi_ledger_lokal_kode;
ALTER INDEX IF EXISTS idx_teller_ledger_lokal_teller_tgl RENAME TO idx_transaksi_ledger_lokal_user_tgl;
ALTER INDEX IF EXISTS idx_teller_ledger_lokal_status RENAME TO idx_transaksi_ledger_lokal_status;

-- reversals
ALTER INDEX IF EXISTS idx_teller_reversals_pengaju RENAME TO idx_transaksi_reversals_pengaju;
ALTER INDEX IF EXISTS idx_teller_reversals_source RENAME TO idx_transaksi_reversals_source;
ALTER INDEX IF EXISTS idx_teller_reversals_status RENAME TO idx_transaksi_reversals_status;
ALTER INDEX IF EXISTS idx_teller_reversals_otor RENAME TO idx_transaksi_reversals_otor;
ALTER INDEX IF EXISTS idx_teller_reversals_source_kode RENAME TO idx_transaksi_reversals_source_kode;
ALTER INDEX IF EXISTS uq_teller_rev_posted_source RENAME TO uq_transaksi_rev_posted_source;
ALTER INDEX IF EXISTS uq_teller_rev_menunggu_source RENAME TO uq_transaksi_rev_menunggu_source;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_rename_teller_tables_to_transaksi', '4')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
