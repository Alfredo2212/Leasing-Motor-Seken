--
-- PostgreSQL database dump
--

\restrict pRB7aboWdktisc5XZpJ5yapBoZTzSHzHpfGn6UYOOsz7b6CX8SxFRrDbjmt6dvy

-- Dumped from database version 16.15 (Debian 16.15-1.pgdg13+2)
-- Dumped by pg_dump version 16.15 (Debian 16.15-1.pgdg13+2)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY public.wilayah DROP CONSTRAINT IF EXISTS wilayah_parent_id_fkey;
ALTER TABLE IF EXISTS ONLY public.user_sticky_notes DROP CONSTRAINT IF EXISTS user_sticky_notes_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.user_calendar_notes DROP CONSTRAINT IF EXISTS user_calendar_notes_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_withdrawals DROP CONSTRAINT IF EXISTS transaksi_withdrawals_user_transaksi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_withdrawals DROP CONSTRAINT IF EXISTS transaksi_withdrawals_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_withdrawals DROP CONSTRAINT IF EXISTS transaksi_withdrawals_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_withdrawals DROP CONSTRAINT IF EXISTS transaksi_withdrawals_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_transfers DROP CONSTRAINT IF EXISTS transaksi_transfers_user_transaksi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_transfers DROP CONSTRAINT IF EXISTS transaksi_transfers_loan_contract_id_tujuan_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_transfers DROP CONSTRAINT IF EXISTS transaksi_transfers_loan_contract_id_sumber_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_transfers DROP CONSTRAINT IF EXISTS transaksi_transfers_coa_titipan_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_reversals DROP CONSTRAINT IF EXISTS transaksi_reversals_user_pengaju_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_reversals DROP CONSTRAINT IF EXISTS transaksi_reversals_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_reversals DROP CONSTRAINT IF EXISTS transaksi_reversals_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_ledger_lokal DROP CONSTRAINT IF EXISTS transaksi_ledger_lokal_user_transaksi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_ledger_lokal DROP CONSTRAINT IF EXISTS transaksi_ledger_lokal_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_ledger_lokal DROP CONSTRAINT IF EXISTS transaksi_ledger_lokal_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_kas_kasanah DROP CONSTRAINT IF EXISTS transaksi_kas_kasanah_user_transaksi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_kas_kasanah DROP CONSTRAINT IF EXISTS transaksi_kas_kasanah_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_kas_kasanah DROP CONSTRAINT IF EXISTS transaksi_kas_kasanah_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_incomes DROP CONSTRAINT IF EXISTS transaksi_incomes_user_transaksi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_incomes DROP CONSTRAINT IF EXISTS transaksi_incomes_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_incomes DROP CONSTRAINT IF EXISTS transaksi_incomes_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_incomes DROP CONSTRAINT IF EXISTS transaksi_incomes_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_expenses DROP CONSTRAINT IF EXISTS transaksi_expenses_user_transaksi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_expenses DROP CONSTRAINT IF EXISTS transaksi_expenses_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_expenses DROP CONSTRAINT IF EXISTS transaksi_expenses_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_expenses DROP CONSTRAINT IF EXISTS transaksi_expenses_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_user_pengaju_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_coa_debit_pokok_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_coa_debit_penalty_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_coa_debit_denda_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_coa_debit_bunga_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_coa_credit_pokok_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_coa_credit_penalty_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_coa_credit_denda_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_coa_credit_bunga_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposits DROP CONSTRAINT IF EXISTS transaksi_deposits_user_transaksi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposits DROP CONSTRAINT IF EXISTS transaksi_deposits_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposits DROP CONSTRAINT IF EXISTS transaksi_deposits_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposits DROP CONSTRAINT IF EXISTS transaksi_deposits_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposit_reversals DROP CONSTRAINT IF EXISTS transaksi_deposit_reversals_user_pengaju_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposit_reversals DROP CONSTRAINT IF EXISTS transaksi_deposit_reversals_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposit_reversals DROP CONSTRAINT IF EXISTS transaksi_deposit_reversals_deposit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposit_reversals DROP CONSTRAINT IF EXISTS transaksi_deposit_reversals_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposit_reversals DROP CONSTRAINT IF EXISTS transaksi_deposit_reversals_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_pokok_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_pokok_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_penalty_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_penalty_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_denda_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_denda_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_bunga_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_bunga_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.product_jenis_biaya DROP CONSTRAINT IF EXISTS product_jenis_biaya_product_id_fkey;
ALTER TABLE IF EXISTS ONLY public.product_jenis_biaya DROP CONSTRAINT IF EXISTS product_jenis_biaya_jenis_biaya_id_fkey;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_globals DROP CONSTRAINT IF EXISTS master_transaksi_globals_updated_by_fkey;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_globals DROP CONSTRAINT IF EXISTS master_transaksi_globals_titipan_nasabah_coa_id_fkey;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_coa_maps DROP CONSTRAINT IF EXISTS master_transaksi_coa_maps_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_coa_maps DROP CONSTRAINT IF EXISTS master_transaksi_coa_maps_updated_by_fkey;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_coa_maps DROP CONSTRAINT IF EXISTS master_transaksi_coa_maps_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_coa_maps DROP CONSTRAINT IF EXISTS master_transaksi_coa_maps_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.master_kredit_jenis_biaya DROP CONSTRAINT IF EXISTS master_kredit_jenis_biaya_pair2_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.master_kredit_jenis_biaya DROP CONSTRAINT IF EXISTS master_kredit_jenis_biaya_pair2_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.master_kredit_jenis_biaya DROP CONSTRAINT IF EXISTS master_kredit_jenis_biaya_pair1_coa_debit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.master_kredit_jenis_biaya DROP CONSTRAINT IF EXISTS master_kredit_jenis_biaya_pair1_coa_credit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_steps DROP CONSTRAINT IF EXISTS loan_fee_amort_steps_loan_fee_amort_state_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_steps DROP CONSTRAINT IF EXISTS loan_fee_amort_steps_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_steps DROP CONSTRAINT IF EXISTS loan_fee_amort_steps_loan_contract_biaya_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_steps DROP CONSTRAINT IF EXISTS loan_fee_amort_steps_eod_run_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_states DROP CONSTRAINT IF EXISTS loan_fee_amort_states_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_states DROP CONSTRAINT IF EXISTS loan_fee_amort_states_loan_contract_biaya_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_contracts DROP CONSTRAINT IF EXISTS loan_contracts_product_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_contracts DROP CONSTRAINT IF EXISTS loan_contracts_debtor_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_contract_biaya DROP CONSTRAINT IF EXISTS loan_contract_biaya_master_kredit_jenis_biaya_id_fkey;
ALTER TABLE IF EXISTS ONLY public.loan_contract_biaya DROP CONSTRAINT IF EXISTS loan_contract_biaya_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.journal_lines DROP CONSTRAINT IF EXISTS journal_lines_journal_entry_id_fkey;
ALTER TABLE IF EXISTS ONLY public.journal_lines DROP CONSTRAINT IF EXISTS journal_lines_coa_id_fkey;
ALTER TABLE IF EXISTS ONLY public.journal_entries DROP CONSTRAINT IF EXISTS journal_entries_created_by_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.installment_schedules DROP CONSTRAINT IF EXISTS installment_schedules_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.installment_eod_snapshots DROP CONSTRAINT IF EXISTS installment_eod_snapshots_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.installment_eod_snapshots DROP CONSTRAINT IF EXISTS installment_eod_snapshots_installment_schedule_id_fkey;
ALTER TABLE IF EXISTS ONLY public.installment_eod_snapshots DROP CONSTRAINT IF EXISTS installment_eod_snapshots_eod_run_id_fkey;
ALTER TABLE IF EXISTS ONLY public.gl_balances DROP CONSTRAINT IF EXISTS gl_balances_coa_id_fkey;
ALTER TABLE IF EXISTS ONLY public.user_menus DROP CONSTRAINT IF EXISTS fk_user_menus_user;
ALTER TABLE IF EXISTS ONLY public.user_limits DROP CONSTRAINT IF EXISTS fk_user_limits_user;
ALTER TABLE IF EXISTS ONLY public.user_hak_otorisasi DROP CONSTRAINT IF EXISTS fk_user_hak_user;
ALTER TABLE IF EXISTS ONLY public.otorisasi_snapshots DROP CONSTRAINT IF EXISTS fk_otor_snap_request;
ALTER TABLE IF EXISTS ONLY public.otorisasi_snapshots DROP CONSTRAINT IF EXISTS fk_otor_snap_pengaju;
ALTER TABLE IF EXISTS ONLY public.otorisasi_snapshots DROP CONSTRAINT IF EXISTS fk_otor_snap_otor;
ALTER TABLE IF EXISTS ONLY public.otorisasi_requests DROP CONSTRAINT IF EXISTS fk_otor_req_pengaju;
ALTER TABLE IF EXISTS ONLY public.otorisasi_requests DROP CONSTRAINT IF EXISTS fk_otor_req_loan;
ALTER TABLE IF EXISTS ONLY public.otorisasi_requests DROP CONSTRAINT IF EXISTS fk_otor_req_assignee;
ALTER TABLE IF EXISTS ONLY public.kolektibilitas_ppka_coa DROP CONSTRAINT IF EXISTS fk_kolektibilitas_ppka_coa_pendapatan;
ALTER TABLE IF EXISTS ONLY public.kolektibilitas_ppka_coa DROP CONSTRAINT IF EXISTS fk_kolektibilitas_ppka_coa_beban;
ALTER TABLE IF EXISTS ONLY public.kolektibilitas_ppka_coa DROP CONSTRAINT IF EXISTS fk_kolektibilitas_ppka_coa_aset;
ALTER TABLE IF EXISTS ONLY public.chart_of_accounts DROP CONSTRAINT IF EXISTS fk_coa_parent;
ALTER TABLE IF EXISTS ONLY public.eod_runs DROP CONSTRAINT IF EXISTS eod_runs_triggered_by_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.eod_ppka_stub_journals DROP CONSTRAINT IF EXISTS eod_ppka_stub_journals_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.eod_ppka_stub_journals DROP CONSTRAINT IF EXISTS eod_ppka_stub_journals_eod_run_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_ktp_provinsi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_ktp_kelurahan_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_ktp_kecamatan_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_ktp_kabkota_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur_kontak_darurat DROP CONSTRAINT IF EXISTS debitur_kontak_darurat_debitur_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_dom_provinsi_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_dom_kelurahan_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_dom_kecamatan_id_fkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_dom_kabkota_id_fkey;
ALTER TABLE IF EXISTS ONLY public.dashboard_chat_messages DROP CONSTRAINT IF EXISTS dashboard_chat_messages_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.contract_balances DROP CONSTRAINT IF EXISTS contract_balances_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.auto_debet_allocations DROP CONSTRAINT IF EXISTS auto_debet_allocations_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.auto_debet_allocations DROP CONSTRAINT IF EXISTS auto_debet_allocations_installment_schedule_id_fkey;
ALTER TABLE IF EXISTS ONLY public.auto_debet_allocations DROP CONSTRAINT IF EXISTS auto_debet_allocations_eod_run_id_fkey;
ALTER TABLE IF EXISTS ONLY public.agunan DROP CONSTRAINT IF EXISTS agunan_loan_contract_id_fkey;
ALTER TABLE IF EXISTS ONLY public.agunan_foto DROP CONSTRAINT IF EXISTS agunan_foto_agunan_id_fkey;
ALTER TABLE IF EXISTS ONLY public.activation_stub_journals DROP CONSTRAINT IF EXISTS activation_stub_journals_loan_contract_id_fkey;
DROP INDEX IF EXISTS public.uq_users_nik;
DROP INDEX IF EXISTS public.uq_transaksi_withdrawals_kode;
DROP INDEX IF EXISTS public.uq_transaksi_transfers_kode;
DROP INDEX IF EXISTS public.uq_transaksi_rev_posted_source;
DROP INDEX IF EXISTS public.uq_transaksi_rev_menunggu_source;
DROP INDEX IF EXISTS public.uq_transaksi_ledger_lokal_kode;
DROP INDEX IF EXISTS public.uq_transaksi_kas_kasanah_kode;
DROP INDEX IF EXISTS public.uq_transaksi_incomes_kode;
DROP INDEX IF EXISTS public.uq_transaksi_expenses_kode;
DROP INDEX IF EXISTS public.uq_transaksi_ep_posted_loan;
DROP INDEX IF EXISTS public.uq_transaksi_ep_menunggu_loan;
DROP INDEX IF EXISTS public.uq_transaksi_deposits_kode;
DROP INDEX IF EXISTS public.uq_transaksi_deposit_rev_posted;
DROP INDEX IF EXISTS public.uq_transaksi_deposit_rev_menunggu;
DROP INDEX IF EXISTS public.uq_otor_req_menunggu_loan_dropping;
DROP INDEX IF EXISTS public.uq_master_kredit_jenis_nama_ci;
DROP INDEX IF EXISTS public.uq_eod_runs_success_date;
DROP INDEX IF EXISTS public.uq_coa_laba_rugi_singleton;
DROP INDEX IF EXISTS public.idx_wilayah_parent;
DROP INDEX IF EXISTS public.idx_wilayah_level;
DROP INDEX IF EXISTS public.idx_users_username;
DROP INDEX IF EXISTS public.idx_users_role_label;
DROP INDEX IF EXISTS public.idx_users_account_status;
DROP INDEX IF EXISTS public.idx_user_menus_user_id;
DROP INDEX IF EXISTS public.idx_user_menus_menu_code;
DROP INDEX IF EXISTS public.idx_user_hak_user_id;
DROP INDEX IF EXISTS public.idx_user_calendar_notes_user_range;
DROP INDEX IF EXISTS public.idx_transaksi_withdrawals_user_tgl;
DROP INDEX IF EXISTS public.idx_transaksi_withdrawals_status;
DROP INDEX IF EXISTS public.idx_transaksi_withdrawals_norek;
DROP INDEX IF EXISTS public.idx_transaksi_withdrawals_loan;
DROP INDEX IF EXISTS public.idx_transaksi_transfers_user_tgl;
DROP INDEX IF EXISTS public.idx_transaksi_transfers_tujuan;
DROP INDEX IF EXISTS public.idx_transaksi_transfers_sumber;
DROP INDEX IF EXISTS public.idx_transaksi_transfers_status;
DROP INDEX IF EXISTS public.idx_transaksi_reversals_status;
DROP INDEX IF EXISTS public.idx_transaksi_reversals_source_kode;
DROP INDEX IF EXISTS public.idx_transaksi_reversals_source;
DROP INDEX IF EXISTS public.idx_transaksi_reversals_pengaju;
DROP INDEX IF EXISTS public.idx_transaksi_reversals_otor;
DROP INDEX IF EXISTS public.idx_transaksi_ledger_lokal_user_tgl;
DROP INDEX IF EXISTS public.idx_transaksi_ledger_lokal_status;
DROP INDEX IF EXISTS public.idx_transaksi_kas_kasanah_user_tgl;
DROP INDEX IF EXISTS public.idx_transaksi_kas_kasanah_status;
DROP INDEX IF EXISTS public.idx_transaksi_incomes_user_tgl;
DROP INDEX IF EXISTS public.idx_transaksi_incomes_status;
DROP INDEX IF EXISTS public.idx_transaksi_incomes_loan;
DROP INDEX IF EXISTS public.idx_transaksi_expenses_user_tgl;
DROP INDEX IF EXISTS public.idx_transaksi_expenses_status;
DROP INDEX IF EXISTS public.idx_transaksi_expenses_loan;
DROP INDEX IF EXISTS public.idx_transaksi_ep_status;
DROP INDEX IF EXISTS public.idx_transaksi_ep_pengaju;
DROP INDEX IF EXISTS public.idx_transaksi_ep_otor;
DROP INDEX IF EXISTS public.idx_transaksi_ep_norek;
DROP INDEX IF EXISTS public.idx_transaksi_ep_loan;
DROP INDEX IF EXISTS public.idx_transaksi_deposits_user_tgl;
DROP INDEX IF EXISTS public.idx_transaksi_deposits_status;
DROP INDEX IF EXISTS public.idx_transaksi_deposits_norek;
DROP INDEX IF EXISTS public.idx_transaksi_deposits_loan;
DROP INDEX IF EXISTS public.idx_transaksi_deposit_rev_status;
DROP INDEX IF EXISTS public.idx_transaksi_deposit_rev_pengaju;
DROP INDEX IF EXISTS public.idx_transaksi_deposit_rev_otor;
DROP INDEX IF EXISTS public.idx_transaksi_deposit_rev_loan;
DROP INDEX IF EXISTS public.idx_transaksi_deposit_rev_deposit;
DROP INDEX IF EXISTS public.idx_security_audit_events_user_id;
DROP INDEX IF EXISTS public.idx_security_audit_events_event_type;
DROP INDEX IF EXISTS public.idx_security_audit_events_created_at;
DROP INDEX IF EXISTS public.idx_products_aktif;
DROP INDEX IF EXISTS public.idx_product_jenis_biaya_product;
DROP INDEX IF EXISTS public.idx_otor_snap_request;
DROP INDEX IF EXISTS public.idx_otor_req_pengaju;
DROP INDEX IF EXISTS public.idx_otor_req_loan;
DROP INDEX IF EXISTS public.idx_otor_req_jenis_status;
DROP INDEX IF EXISTS public.idx_otor_req_assignee_status;
DROP INDEX IF EXISTS public.idx_master_transaksi_user;
DROP INDEX IF EXISTS public.idx_master_kredit_jenis_biaya_aktif;
DROP INDEX IF EXISTS public.idx_loan_fee_amort_steps_loan;
DROP INDEX IF EXISTS public.idx_loan_fee_amort_steps_eod;
DROP INDEX IF EXISTS public.idx_loan_fee_amort_steps_date;
DROP INDEX IF EXISTS public.idx_loan_fee_amort_sisa;
DROP INDEX IF EXISTS public.idx_loan_fee_amort_loan;
DROP INDEX IF EXISTS public.idx_loan_contracts_status;
DROP INDEX IF EXISTS public.idx_loan_contracts_product;
DROP INDEX IF EXISTS public.idx_loan_contracts_debtor;
DROP INDEX IF EXISTS public.idx_loan_contracts_created;
DROP INDEX IF EXISTS public.idx_loan_contract_biaya_loan;
DROP INDEX IF EXISTS public.idx_loan_contract_biaya_jenis;
DROP INDEX IF EXISTS public.idx_journal_lines_entry;
DROP INDEX IF EXISTS public.idx_journal_lines_coa;
DROP INDEX IF EXISTS public.idx_journal_entries_source;
DROP INDEX IF EXISTS public.idx_journal_entries_loan;
DROP INDEX IF EXISTS public.idx_journal_entries_event_type;
DROP INDEX IF EXISTS public.idx_journal_entries_created_by;
DROP INDEX IF EXISTS public.idx_journal_entries_business_date;
DROP INDEX IF EXISTS public.idx_installment_loan;
DROP INDEX IF EXISTS public.idx_installment_jt;
DROP INDEX IF EXISTS public.idx_installment_eod_snap_loan;
DROP INDEX IF EXISTS public.idx_installment_eod_snap_eod;
DROP INDEX IF EXISTS public.idx_installment_eod_snap_date;
DROP INDEX IF EXISTS public.idx_eod_runs_started;
DROP INDEX IF EXISTS public.idx_eod_runs_business_date;
DROP INDEX IF EXISTS public.idx_eod_ppka_stub_loan;
DROP INDEX IF EXISTS public.idx_eod_ppka_stub_eod;
DROP INDEX IF EXISTS public.idx_eod_ppka_stub_date;
DROP INDEX IF EXISTS public.idx_debitur_nama;
DROP INDEX IF EXISTS public.idx_debitur_kontak_debitur;
DROP INDEX IF EXISTS public.idx_debitur_created;
DROP INDEX IF EXISTS public.idx_debitur_aktif;
DROP INDEX IF EXISTS public.idx_dashboard_chat_messages_user;
DROP INDEX IF EXISTS public.idx_dashboard_chat_messages_created;
DROP INDEX IF EXISTS public.idx_coa_parent_id;
DROP INDEX IF EXISTS public.idx_coa_level;
DROP INDEX IF EXISTS public.idx_coa_is_aktif;
DROP INDEX IF EXISTS public.idx_auto_debet_alloc_loan;
DROP INDEX IF EXISTS public.idx_auto_debet_alloc_eod;
DROP INDEX IF EXISTS public.idx_auto_debet_alloc_date;
DROP INDEX IF EXISTS public.idx_agunan_loan_contract;
DROP INDEX IF EXISTS public.idx_agunan_foto_agunan;
DROP INDEX IF EXISTS public.idx_activation_stub_loan;
DROP INDEX IF EXISTS public.flyway_schema_history_s_idx;
ALTER TABLE IF EXISTS ONLY public.wilayah DROP CONSTRAINT IF EXISTS wilayah_pkey;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_pkey;
ALTER TABLE IF EXISTS ONLY public.user_sticky_notes DROP CONSTRAINT IF EXISTS user_sticky_notes_pkey;
ALTER TABLE IF EXISTS ONLY public.user_menus DROP CONSTRAINT IF EXISTS user_menus_pkey;
ALTER TABLE IF EXISTS ONLY public.user_limits DROP CONSTRAINT IF EXISTS user_limits_pkey;
ALTER TABLE IF EXISTS ONLY public.user_hak_otorisasi DROP CONSTRAINT IF EXISTS user_hak_otorisasi_pkey;
ALTER TABLE IF EXISTS ONLY public.user_calendar_notes DROP CONSTRAINT IF EXISTS user_calendar_notes_pkey;
ALTER TABLE IF EXISTS ONLY public.wilayah DROP CONSTRAINT IF EXISTS uq_wilayah_kode;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS uq_users_username;
ALTER TABLE IF EXISTS ONLY public.user_menus DROP CONSTRAINT IF EXISTS uq_user_menus_user_menu;
ALTER TABLE IF EXISTS ONLY public.user_hak_otorisasi DROP CONSTRAINT IF EXISTS uq_user_hak_user_jenis;
ALTER TABLE IF EXISTS ONLY public.user_calendar_notes DROP CONSTRAINT IF EXISTS uq_user_calendar_notes_user_date;
ALTER TABLE IF EXISTS ONLY public.transaksi_reversals DROP CONSTRAINT IF EXISTS uq_transaksi_reversals_kode;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS uq_products_kode;
ALTER TABLE IF EXISTS ONLY public.product_jenis_biaya DROP CONSTRAINT IF EXISTS uq_product_jenis_biaya;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_coa_maps DROP CONSTRAINT IF EXISTS uq_master_transaksi_user_code;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_states DROP CONSTRAINT IF EXISTS uq_loan_fee_amort_biaya;
ALTER TABLE IF EXISTS ONLY public.loan_contracts DROP CONSTRAINT IF EXISTS uq_loan_contracts_norek;
ALTER TABLE IF EXISTS ONLY public.loan_contracts DROP CONSTRAINT IF EXISTS uq_loan_contracts_nomor_kontrak;
ALTER TABLE IF EXISTS ONLY public.loan_contracts DROP CONSTRAINT IF EXISTS uq_loan_contracts_no_ref;
ALTER TABLE IF EXISTS ONLY public.journal_lines DROP CONSTRAINT IF EXISTS uq_journal_line_entry_no;
ALTER TABLE IF EXISTS ONLY public.installment_schedules DROP CONSTRAINT IF EXISTS uq_installment_loan_no;
ALTER TABLE IF EXISTS ONLY public.installment_eod_snapshots DROP CONSTRAINT IF EXISTS uq_installment_eod_snap;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS uq_debitur_nik;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS uq_debitur_cif;
ALTER TABLE IF EXISTS ONLY public.chart_of_accounts DROP CONSTRAINT IF EXISTS uq_coa_kode;
ALTER TABLE IF EXISTS ONLY public.transaksi_withdrawals DROP CONSTRAINT IF EXISTS transaksi_withdrawals_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_transfers DROP CONSTRAINT IF EXISTS transaksi_transfers_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_reversals DROP CONSTRAINT IF EXISTS transaksi_reversals_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_ledger_lokal DROP CONSTRAINT IF EXISTS transaksi_ledger_lokal_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_kas_kasanah DROP CONSTRAINT IF EXISTS transaksi_kas_kasanah_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_incomes DROP CONSTRAINT IF EXISTS transaksi_incomes_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_expenses DROP CONSTRAINT IF EXISTS transaksi_expenses_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_early_payoffs DROP CONSTRAINT IF EXISTS transaksi_early_payoffs_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposits DROP CONSTRAINT IF EXISTS transaksi_deposits_pkey;
ALTER TABLE IF EXISTS ONLY public.transaksi_deposit_reversals DROP CONSTRAINT IF EXISTS transaksi_deposit_reversals_pkey;
ALTER TABLE IF EXISTS ONLY public.system_business_date DROP CONSTRAINT IF EXISTS system_business_date_pkey;
ALTER TABLE IF EXISTS ONLY public.security_settings DROP CONSTRAINT IF EXISTS security_settings_pkey;
ALTER TABLE IF EXISTS ONLY public.security_audit_events DROP CONSTRAINT IF EXISTS security_audit_events_pkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_pkey;
ALTER TABLE IF EXISTS ONLY public.product_jenis_biaya DROP CONSTRAINT IF EXISTS product_jenis_biaya_pkey;
ALTER TABLE IF EXISTS ONLY public.coa_warna_settings DROP CONSTRAINT IF EXISTS pk_coa_warna_settings;
ALTER TABLE IF EXISTS ONLY public.penomoran_settings DROP CONSTRAINT IF EXISTS penomoran_settings_pkey;
ALTER TABLE IF EXISTS ONLY public.penomoran_rekening_seq DROP CONSTRAINT IF EXISTS penomoran_rekening_seq_pkey;
ALTER TABLE IF EXISTS ONLY public.penomoran_kontrak_seq DROP CONSTRAINT IF EXISTS penomoran_kontrak_seq_pkey;
ALTER TABLE IF EXISTS ONLY public.pelunasan_dipercepat_settings DROP CONSTRAINT IF EXISTS pelunasan_dipercepat_settings_pkey;
ALTER TABLE IF EXISTS ONLY public.otorisasi_snapshots DROP CONSTRAINT IF EXISTS otorisasi_snapshots_pkey;
ALTER TABLE IF EXISTS ONLY public.otorisasi_requests DROP CONSTRAINT IF EXISTS otorisasi_requests_pkey;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_globals DROP CONSTRAINT IF EXISTS master_transaksi_globals_pkey;
ALTER TABLE IF EXISTS ONLY public.master_transaksi_coa_maps DROP CONSTRAINT IF EXISTS master_transaksi_coa_maps_pkey;
ALTER TABLE IF EXISTS ONLY public.kolektibilitas_ppka_coa DROP CONSTRAINT IF EXISTS master_kredit_ppka_coa_pkey;
ALTER TABLE IF EXISTS ONLY public.master_kredit_jenis_biaya DROP CONSTRAINT IF EXISTS master_kredit_jenis_biaya_pkey;
ALTER TABLE IF EXISTS ONLY public.loan_ref_seq DROP CONSTRAINT IF EXISTS loan_ref_seq_pkey;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_steps DROP CONSTRAINT IF EXISTS loan_fee_amort_steps_pkey;
ALTER TABLE IF EXISTS ONLY public.loan_fee_amort_states DROP CONSTRAINT IF EXISTS loan_fee_amort_states_pkey;
ALTER TABLE IF EXISTS ONLY public.loan_contracts DROP CONSTRAINT IF EXISTS loan_contracts_pkey;
ALTER TABLE IF EXISTS ONLY public.loan_contract_biaya DROP CONSTRAINT IF EXISTS loan_contract_biaya_pkey;
ALTER TABLE IF EXISTS ONLY public.libur_tambahan DROP CONSTRAINT IF EXISTS libur_tambahan_pkey;
ALTER TABLE IF EXISTS ONLY public.libur_fix DROP CONSTRAINT IF EXISTS libur_fix_pkey;
ALTER TABLE IF EXISTS ONLY public.kolektibilitas DROP CONSTRAINT IF EXISTS kolektibilitas_pkey;
ALTER TABLE IF EXISTS ONLY public.jto_settings DROP CONSTRAINT IF EXISTS jto_settings_pkey;
ALTER TABLE IF EXISTS ONLY public.journal_lines DROP CONSTRAINT IF EXISTS journal_lines_pkey;
ALTER TABLE IF EXISTS ONLY public.journal_entries DROP CONSTRAINT IF EXISTS journal_entries_pkey;
ALTER TABLE IF EXISTS ONLY public.installment_schedules DROP CONSTRAINT IF EXISTS installment_schedules_pkey;
ALTER TABLE IF EXISTS ONLY public.installment_eod_snapshots DROP CONSTRAINT IF EXISTS installment_eod_snapshots_pkey;
ALTER TABLE IF EXISTS ONLY public.hari_masuk_override DROP CONSTRAINT IF EXISTS hari_masuk_override_pkey;
ALTER TABLE IF EXISTS ONLY public.gl_balances DROP CONSTRAINT IF EXISTS gl_balances_pkey;
ALTER TABLE IF EXISTS ONLY public.flyway_schema_history DROP CONSTRAINT IF EXISTS flyway_schema_history_pk;
ALTER TABLE IF EXISTS ONLY public.eod_runs DROP CONSTRAINT IF EXISTS eod_runs_pkey;
ALTER TABLE IF EXISTS ONLY public.eod_ppka_stub_journals DROP CONSTRAINT IF EXISTS eod_ppka_stub_journals_pkey;
ALTER TABLE IF EXISTS ONLY public.debitur DROP CONSTRAINT IF EXISTS debitur_pkey;
ALTER TABLE IF EXISTS ONLY public.debitur_kontak_darurat DROP CONSTRAINT IF EXISTS debitur_kontak_darurat_pkey;
ALTER TABLE IF EXISTS ONLY public.debitur_cif_seq DROP CONSTRAINT IF EXISTS debitur_cif_seq_pkey;
ALTER TABLE IF EXISTS ONLY public.dashboard_chat_messages DROP CONSTRAINT IF EXISTS dashboard_chat_messages_pkey;
ALTER TABLE IF EXISTS ONLY public.contract_balances DROP CONSTRAINT IF EXISTS contract_balances_pkey;
ALTER TABLE IF EXISTS ONLY public.chart_of_accounts DROP CONSTRAINT IF EXISTS chart_of_accounts_pkey;
ALTER TABLE IF EXISTS ONLY public.auto_debet_settings DROP CONSTRAINT IF EXISTS auto_debet_settings_pkey;
ALTER TABLE IF EXISTS ONLY public.auto_debet_allocations DROP CONSTRAINT IF EXISTS auto_debet_allocations_pkey;
ALTER TABLE IF EXISTS ONLY public.app_meta DROP CONSTRAINT IF EXISTS app_meta_pkey;
ALTER TABLE IF EXISTS ONLY public.agunan DROP CONSTRAINT IF EXISTS agunan_pkey;
ALTER TABLE IF EXISTS ONLY public.agunan_foto DROP CONSTRAINT IF EXISTS agunan_foto_pkey;
ALTER TABLE IF EXISTS ONLY public.activation_stub_journals DROP CONSTRAINT IF EXISTS activation_stub_journals_pkey;
ALTER TABLE IF EXISTS public.wilayah ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.users ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.user_menus ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.user_hak_otorisasi ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.user_calendar_notes ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_withdrawals ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_transfers ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_reversals ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_ledger_lokal ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_kas_kasanah ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_incomes ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_expenses ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_early_payoffs ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_deposits ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.transaksi_deposit_reversals ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.security_audit_events ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.products ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.product_jenis_biaya ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.otorisasi_snapshots ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.otorisasi_requests ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.master_transaksi_coa_maps ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.master_kredit_jenis_biaya ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.loan_fee_amort_steps ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.loan_fee_amort_states ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.loan_contracts ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.loan_contract_biaya ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.journal_lines ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.journal_entries ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.installment_schedules ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.installment_eod_snapshots ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.eod_runs ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.eod_ppka_stub_journals ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.debitur_kontak_darurat ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.debitur ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.dashboard_chat_messages ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.chart_of_accounts ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.auto_debet_allocations ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.agunan_foto ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.agunan ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.activation_stub_journals ALTER COLUMN id DROP DEFAULT;
DROP SEQUENCE IF EXISTS public.wilayah_id_seq;
DROP TABLE IF EXISTS public.wilayah;
DROP SEQUENCE IF EXISTS public.users_id_seq;
DROP TABLE IF EXISTS public.users;
DROP TABLE IF EXISTS public.user_sticky_notes;
DROP SEQUENCE IF EXISTS public.user_menus_id_seq;
DROP TABLE IF EXISTS public.user_menus;
DROP TABLE IF EXISTS public.user_limits;
DROP SEQUENCE IF EXISTS public.user_hak_otorisasi_id_seq;
DROP TABLE IF EXISTS public.user_hak_otorisasi;
DROP SEQUENCE IF EXISTS public.user_calendar_notes_id_seq;
DROP TABLE IF EXISTS public.user_calendar_notes;
DROP SEQUENCE IF EXISTS public.transaksi_withdrawals_id_seq;
DROP TABLE IF EXISTS public.transaksi_withdrawals;
DROP SEQUENCE IF EXISTS public.transaksi_transfers_id_seq;
DROP TABLE IF EXISTS public.transaksi_transfers;
DROP SEQUENCE IF EXISTS public.transaksi_reversals_id_seq;
DROP TABLE IF EXISTS public.transaksi_reversals;
DROP SEQUENCE IF EXISTS public.transaksi_ledger_lokal_id_seq;
DROP TABLE IF EXISTS public.transaksi_ledger_lokal;
DROP SEQUENCE IF EXISTS public.transaksi_kas_kasanah_id_seq;
DROP TABLE IF EXISTS public.transaksi_kas_kasanah;
DROP SEQUENCE IF EXISTS public.transaksi_incomes_id_seq;
DROP TABLE IF EXISTS public.transaksi_incomes;
DROP SEQUENCE IF EXISTS public.transaksi_expenses_id_seq;
DROP TABLE IF EXISTS public.transaksi_expenses;
DROP SEQUENCE IF EXISTS public.transaksi_early_payoffs_id_seq;
DROP TABLE IF EXISTS public.transaksi_early_payoffs;
DROP SEQUENCE IF EXISTS public.transaksi_deposits_id_seq;
DROP TABLE IF EXISTS public.transaksi_deposits;
DROP SEQUENCE IF EXISTS public.transaksi_deposit_reversals_id_seq;
DROP TABLE IF EXISTS public.transaksi_deposit_reversals;
DROP TABLE IF EXISTS public.system_business_date;
DROP TABLE IF EXISTS public.security_settings;
DROP SEQUENCE IF EXISTS public.security_audit_events_id_seq;
DROP TABLE IF EXISTS public.security_audit_events;
DROP SEQUENCE IF EXISTS public.products_id_seq;
DROP TABLE IF EXISTS public.products;
DROP SEQUENCE IF EXISTS public.product_jenis_biaya_id_seq;
DROP TABLE IF EXISTS public.product_jenis_biaya;
DROP TABLE IF EXISTS public.penomoran_settings;
DROP TABLE IF EXISTS public.penomoran_rekening_seq;
DROP TABLE IF EXISTS public.penomoran_kontrak_seq;
DROP TABLE IF EXISTS public.pelunasan_dipercepat_settings;
DROP SEQUENCE IF EXISTS public.otorisasi_snapshots_id_seq;
DROP TABLE IF EXISTS public.otorisasi_snapshots;
DROP SEQUENCE IF EXISTS public.otorisasi_requests_id_seq;
DROP TABLE IF EXISTS public.otorisasi_requests;
DROP TABLE IF EXISTS public.master_transaksi_globals;
DROP SEQUENCE IF EXISTS public.master_transaksi_coa_maps_id_seq;
DROP TABLE IF EXISTS public.master_transaksi_coa_maps;
DROP SEQUENCE IF EXISTS public.master_kredit_jenis_biaya_id_seq;
DROP TABLE IF EXISTS public.master_kredit_jenis_biaya;
DROP TABLE IF EXISTS public.loan_ref_seq;
DROP SEQUENCE IF EXISTS public.loan_fee_amort_steps_id_seq;
DROP TABLE IF EXISTS public.loan_fee_amort_steps;
DROP SEQUENCE IF EXISTS public.loan_fee_amort_states_id_seq;
DROP TABLE IF EXISTS public.loan_fee_amort_states;
DROP SEQUENCE IF EXISTS public.loan_contracts_id_seq;
DROP TABLE IF EXISTS public.loan_contracts;
DROP SEQUENCE IF EXISTS public.loan_contract_biaya_id_seq;
DROP TABLE IF EXISTS public.loan_contract_biaya;
DROP TABLE IF EXISTS public.libur_tambahan;
DROP TABLE IF EXISTS public.libur_fix;
DROP TABLE IF EXISTS public.kolektibilitas_ppka_coa;
DROP TABLE IF EXISTS public.kolektibilitas;
DROP TABLE IF EXISTS public.jto_settings;
DROP SEQUENCE IF EXISTS public.journal_lines_id_seq;
DROP TABLE IF EXISTS public.journal_lines;
DROP SEQUENCE IF EXISTS public.journal_entries_id_seq;
DROP TABLE IF EXISTS public.journal_entries;
DROP SEQUENCE IF EXISTS public.installment_schedules_id_seq;
DROP TABLE IF EXISTS public.installment_schedules;
DROP SEQUENCE IF EXISTS public.installment_eod_snapshots_id_seq;
DROP TABLE IF EXISTS public.installment_eod_snapshots;
DROP TABLE IF EXISTS public.hari_masuk_override;
DROP TABLE IF EXISTS public.gl_balances;
DROP TABLE IF EXISTS public.flyway_schema_history;
DROP SEQUENCE IF EXISTS public.eod_runs_id_seq;
DROP TABLE IF EXISTS public.eod_runs;
DROP SEQUENCE IF EXISTS public.eod_ppka_stub_journals_id_seq;
DROP TABLE IF EXISTS public.eod_ppka_stub_journals;
DROP SEQUENCE IF EXISTS public.debitur_kontak_darurat_id_seq;
DROP TABLE IF EXISTS public.debitur_kontak_darurat;
DROP SEQUENCE IF EXISTS public.debitur_id_seq;
DROP TABLE IF EXISTS public.debitur_cif_seq;
DROP TABLE IF EXISTS public.debitur;
DROP SEQUENCE IF EXISTS public.dashboard_chat_messages_id_seq;
DROP TABLE IF EXISTS public.dashboard_chat_messages;
DROP TABLE IF EXISTS public.contract_balances;
DROP TABLE IF EXISTS public.coa_warna_settings;
DROP SEQUENCE IF EXISTS public.chart_of_accounts_id_seq;
DROP TABLE IF EXISTS public.chart_of_accounts;
DROP TABLE IF EXISTS public.auto_debet_settings;
DROP SEQUENCE IF EXISTS public.auto_debet_allocations_id_seq;
DROP TABLE IF EXISTS public.auto_debet_allocations;
DROP TABLE IF EXISTS public.app_meta;
DROP SEQUENCE IF EXISTS public.agunan_id_seq;
DROP SEQUENCE IF EXISTS public.agunan_foto_id_seq;
DROP TABLE IF EXISTS public.agunan_foto;
DROP TABLE IF EXISTS public.agunan;
DROP SEQUENCE IF EXISTS public.activation_stub_journals_id_seq;
DROP TABLE IF EXISTS public.activation_stub_journals;
SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: activation_stub_journals; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.activation_stub_journals (
    id bigint NOT NULL,
    loan_contract_id bigint NOT NULL,
    otorisasi_request_id bigint,
    jenis character varying(32) NOT NULL,
    keterangan character varying(255),
    nominal numeric(18,2) NOT NULL,
    coa_debet_id bigint,
    coa_kredit_id bigint,
    meta_json text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_activation_stub_jenis CHECK (((jenis)::text = ANY (ARRAY[('PPKA_AWAL'::character varying)::text, ('PAIR1_BIAYA'::character varying)::text, ('LOAN_DISBURSED'::character varying)::text]))),
    CONSTRAINT ck_activation_stub_nominal CHECK ((nominal >= (0)::numeric))
);


--
-- Name: activation_stub_journals_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.activation_stub_journals_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: activation_stub_journals_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.activation_stub_journals_id_seq OWNED BY public.activation_stub_journals.id;


--
-- Name: agunan; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.agunan (
    id bigint NOT NULL,
    loan_contract_id bigint,
    jenis_kendaraan character varying(64),
    merk character varying(64),
    tipe character varying(64),
    tahun_pembuatan integer,
    nomor_polisi character varying(32),
    nomor_mesin character varying(64),
    nomor_rangka character varying(64),
    warna character varying(64),
    stnk_nomor character varying(64),
    stnk_berlaku_mulai date,
    stnk_berlaku_sampai date,
    bpkb_atas_nama character varying(255),
    bpkb_nomor character varying(64),
    bpkb_tanggal_dikeluarkan date,
    bpkb_pemilik character varying(255),
    nilai_taksasi numeric(18,2),
    keterangan text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    status character varying(16) DEFAULT 'COMPLETE'::character varying NOT NULL,
    CONSTRAINT chk_agunan_status CHECK (((status)::text = ANY (ARRAY[('DRAFT'::character varying)::text, ('COMPLETE'::character varying)::text])))
);


--
-- Name: COLUMN agunan.status; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.agunan.status IS 'DRAFT = simpan sementara; COMPLETE = final (wajib loan_contract_id)';


--
-- Name: agunan_foto; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.agunan_foto (
    id bigint NOT NULL,
    agunan_id bigint NOT NULL,
    file_path character varying(512) NOT NULL,
    original_filename character varying(255),
    urutan integer DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: agunan_foto_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.agunan_foto_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: agunan_foto_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.agunan_foto_id_seq OWNED BY public.agunan_foto.id;


--
-- Name: agunan_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.agunan_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: agunan_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.agunan_id_seq OWNED BY public.agunan.id;


--
-- Name: app_meta; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.app_meta (
    meta_key character varying(64) NOT NULL,
    meta_value character varying(255) NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: auto_debet_allocations; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.auto_debet_allocations (
    id bigint NOT NULL,
    eod_run_id bigint NOT NULL,
    business_date date NOT NULL,
    loan_contract_id bigint NOT NULL,
    installment_schedule_id bigint NOT NULL,
    no_angsuran integer NOT NULL,
    kol_saat_itu smallint NOT NULL,
    urutan_pemotongan character varying(16) NOT NULL,
    potong_pokok numeric(18,2) DEFAULT 0 NOT NULL,
    potong_bunga numeric(18,2) DEFAULT 0 NOT NULL,
    potong_denda numeric(18,2) DEFAULT 0 NOT NULL,
    total_potong numeric(18,2) NOT NULL,
    saldo_titipan_sebelum numeric(18,2) NOT NULL,
    saldo_titipan_sesudah numeric(18,2) NOT NULL,
    status_baris_sebelum character varying(16) NOT NULL,
    status_baris_sesudah character varying(16) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_auto_debet_alloc_potong CHECK (((potong_pokok >= (0)::numeric) AND (potong_bunga >= (0)::numeric) AND (potong_denda >= (0)::numeric) AND (total_potong >= (0)::numeric))),
    CONSTRAINT ck_auto_debet_alloc_urutan CHECK (((urutan_pemotongan)::text = ANY (ARRAY[('P-B-D'::character varying)::text, ('P-D-B'::character varying)::text, ('B-P-D'::character varying)::text, ('B-D-P'::character varying)::text, ('D-P-B'::character varying)::text, ('D-B-P'::character varying)::text])))
);


--
-- Name: auto_debet_allocations_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.auto_debet_allocations_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: auto_debet_allocations_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.auto_debet_allocations_id_seq OWNED BY public.auto_debet_allocations.id;


--
-- Name: auto_debet_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.auto_debet_settings (
    id smallint DEFAULT 1 NOT NULL,
    thresh_denda_pct numeric(8,4) NOT NULL,
    mode_denda character varying(64) NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_auto_debet_mode CHECK (((mode_denda)::text = ANY (ARRAY[('SISA_PB'::character varying)::text, ('FULL_SAMPAI_SALAH_SATU_NOL'::character varying)::text, ('FULL_SAMPAI_KEDUANYA_NOL'::character varying)::text]))),
    CONSTRAINT ck_auto_debet_singleton CHECK ((id = 1))
);


--
-- Name: chart_of_accounts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chart_of_accounts (
    id bigint NOT NULL,
    kode character varying(6) NOT NULL,
    nama character varying(128) NOT NULL,
    keterangan character varying(255),
    level smallint NOT NULL,
    parent_id bigint,
    is_root_locked boolean DEFAULT false NOT NULL,
    is_amortisasi boolean DEFAULT false NOT NULL,
    used_flag boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    is_aktif boolean DEFAULT true NOT NULL,
    is_coa_laba_rugi boolean DEFAULT false NOT NULL,
    CONSTRAINT ck_coa_kode_digit CHECK (((kode)::text ~ '^[0-9]{6}$'::text)),
    CONSTRAINT ck_coa_level CHECK (((level >= 1) AND (level <= 5)))
);


--
-- Name: chart_of_accounts_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.chart_of_accounts_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: chart_of_accounts_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.chart_of_accounts_id_seq OWNED BY public.chart_of_accounts.id;


--
-- Name: coa_warna_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.coa_warna_settings (
    root_kode character varying(6) NOT NULL,
    level smallint NOT NULL,
    color_hex character varying(7) NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_coa_warna_hex CHECK (((color_hex)::text ~ '^#[0-9A-Fa-f]{6}$'::text)),
    CONSTRAINT ck_coa_warna_level CHECK (((level >= 1) AND (level <= 5))),
    CONSTRAINT ck_coa_warna_root CHECK (((root_kode)::text = ANY ((ARRAY['100000'::character varying, '200000'::character varying, '300000'::character varying, '400000'::character varying, '500000'::character varying])::text[])))
);


--
-- Name: contract_balances; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.contract_balances (
    loan_contract_id bigint NOT NULL,
    saldo_titipan numeric(18,2) DEFAULT 0 NOT NULL,
    saldo_berjalan numeric(18,2) DEFAULT 0 NOT NULL,
    thresh_denda_pct numeric(8,4) NOT NULL,
    mode_denda character varying(64) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_contract_balances_mode CHECK (((mode_denda)::text = ANY (ARRAY[('SISA_PB'::character varying)::text, ('FULL_SAMPAI_SALAH_SATU_NOL'::character varying)::text, ('FULL_SAMPAI_KEDUANYA_NOL'::character varying)::text])))
);


--
-- Name: dashboard_chat_messages; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.dashboard_chat_messages (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    body text NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    deleted_at timestamp with time zone
);


--
-- Name: dashboard_chat_messages_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.dashboard_chat_messages_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: dashboard_chat_messages_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.dashboard_chat_messages_id_seq OWNED BY public.dashboard_chat_messages.id;


--
-- Name: debitur; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.debitur (
    id bigint NOT NULL,
    cif character varying(5) NOT NULL,
    jenis_nasabah character varying(16) DEFAULT 'PERORANGAN'::character varying NOT NULL,
    nik character varying(16) NOT NULL,
    nomor_kk character varying(16),
    nama_lengkap character varying(255) NOT NULL,
    nama_panggilan character varying(128),
    tempat_lahir character varying(128),
    tanggal_lahir date,
    jenis_kelamin character varying(16),
    status_perkawinan character varying(32),
    kewarganegaraan character varying(8),
    nama_gadis_ibu_kandung character varying(255),
    agama character varying(32),
    pendidikan_terakhir character varying(64),
    npwp_pribadi character varying(20),
    email character varying(255),
    nomor_handphone character varying(32),
    ktp_provinsi_id bigint,
    ktp_kabkota_id bigint,
    ktp_kecamatan_id bigint,
    ktp_kelurahan_id bigint,
    ktp_kode_pos character varying(10),
    ktp_rt character varying(4),
    ktp_rw character varying(4),
    ktp_alamat_lengkap text,
    domisili_berbeda_ktp boolean DEFAULT false NOT NULL,
    dom_provinsi_id bigint,
    dom_kabkota_id bigint,
    dom_kecamatan_id bigint,
    dom_kelurahan_id bigint,
    dom_kode_pos character varying(10),
    dom_rt character varying(4),
    dom_rw character varying(4),
    dom_alamat_lengkap text,
    status_kepemilikan_rumah character varying(64),
    lama_tinggal_tahun integer,
    lama_tinggal_bulan integer,
    telepon_rumah character varying(32),
    status_pekerjaan character varying(64),
    nama_perusahaan character varying(255),
    bidang_usaha character varying(128),
    jabatan character varying(64),
    tanggal_masuk_kerja date,
    status_kepegawaian character varying(32),
    telepon_kantor character varying(32),
    npwp_perusahaan character varying(20),
    alamat_kantor text,
    penghasilan_pokok numeric(18,2),
    tunjangan_tetap numeric(18,2),
    tunjangan_tidak_tetap numeric(18,2),
    penghasilan_lainnya numeric(18,2),
    biaya_rumah_tangga numeric(18,2),
    cicilan_kredit_lain numeric(18,2),
    biaya_pendidikan numeric(18,2),
    biaya_lainnya numeric(18,2),
    foto_nasabah_path character varying(512),
    foto_ktp_path character varying(512),
    foto_npwp_path character varying(512),
    aktif boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    status character varying(16) DEFAULT 'COMPLETE'::character varying NOT NULL,
    CONSTRAINT chk_debitur_status CHECK (((status)::text = ANY (ARRAY[('DRAFT'::character varying)::text, ('COMPLETE'::character varying)::text]))),
    CONSTRAINT ck_debitur_jenis CHECK (((jenis_nasabah)::text = 'PERORANGAN'::text))
);


--
-- Name: COLUMN debitur.status; Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON COLUMN public.debitur.status IS 'DRAFT = simpan sementara wizard; COMPLETE = siap dipakai proses pinjam';


--
-- Name: debitur_cif_seq; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.debitur_cif_seq (
    id smallint DEFAULT 1 NOT NULL,
    next_value bigint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_debitur_cif_seq_singleton CHECK ((id = 1))
);


--
-- Name: debitur_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.debitur_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: debitur_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.debitur_id_seq OWNED BY public.debitur.id;


--
-- Name: debitur_kontak_darurat; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.debitur_kontak_darurat (
    id bigint NOT NULL,
    debitur_id bigint NOT NULL,
    nama character varying(255) NOT NULL,
    hubungan character varying(64),
    nomor_hp character varying(32),
    urutan smallint DEFAULT 1 NOT NULL
);


--
-- Name: debitur_kontak_darurat_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.debitur_kontak_darurat_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: debitur_kontak_darurat_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.debitur_kontak_darurat_id_seq OWNED BY public.debitur_kontak_darurat.id;


--
-- Name: eod_ppka_stub_journals; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.eod_ppka_stub_journals (
    id bigint NOT NULL,
    eod_run_id bigint,
    business_date date NOT NULL,
    loan_contract_id bigint NOT NULL,
    kol_saat_itu smallint NOT NULL,
    baki_debet numeric(18,2) NOT NULL,
    ppka_pct numeric(8,4) NOT NULL,
    sigma_taksasi numeric(18,2),
    target_ppka numeric(18,2) NOT NULL,
    saldo_sebelum numeric(18,2) NOT NULL,
    delta numeric(18,2) NOT NULL,
    jenis character varying(32) NOT NULL,
    coa_debet_id bigint,
    coa_kredit_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_eod_ppka_delta CHECK ((delta <> (0)::numeric)),
    CONSTRAINT ck_eod_ppka_jenis CHECK (((jenis)::text = ANY (ARRAY[('PPKA_FORM'::character varying)::text, ('PPKA_ADJUST'::character varying)::text])))
);


--
-- Name: eod_ppka_stub_journals_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.eod_ppka_stub_journals_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: eod_ppka_stub_journals_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.eod_ppka_stub_journals_id_seq OWNED BY public.eod_ppka_stub_journals.id;


--
-- Name: eod_runs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.eod_runs (
    id bigint NOT NULL,
    business_date date NOT NULL,
    status character varying(16) NOT NULL,
    started_at timestamp with time zone DEFAULT now() NOT NULL,
    finished_at timestamp with time zone,
    triggered_by_user_id bigint,
    error_message character varying(512),
    steps_summary text,
    CONSTRAINT ck_eod_runs_status CHECK (((status)::text = ANY (ARRAY[('SUCCESS'::character varying)::text, ('FAILED'::character varying)::text])))
);


--
-- Name: eod_runs_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.eod_runs_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: eod_runs_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.eod_runs_id_seq OWNED BY public.eod_runs.id;


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


--
-- Name: gl_balances; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.gl_balances (
    coa_id bigint NOT NULL,
    saldo_debet numeric(18,2) DEFAULT 0 NOT NULL,
    saldo_kredit numeric(18,2) DEFAULT 0 NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_gl_saldo_debet CHECK ((saldo_debet >= (0)::numeric)),
    CONSTRAINT ck_gl_saldo_kredit CHECK ((saldo_kredit >= (0)::numeric))
);


--
-- Name: hari_masuk_override; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.hari_masuk_override (
    tanggal date NOT NULL
);


--
-- Name: installment_eod_snapshots; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.installment_eod_snapshots (
    id bigint NOT NULL,
    eod_run_id bigint NOT NULL,
    business_date date NOT NULL,
    loan_contract_id bigint NOT NULL,
    installment_schedule_id bigint NOT NULL,
    no_angsuran integer NOT NULL,
    tgl_jatuh_tempo date NOT NULL,
    pokok numeric(18,2) NOT NULL,
    bunga numeric(18,2) NOT NULL,
    total numeric(18,2) NOT NULL,
    sisa_pokok numeric(18,2) NOT NULL,
    sisa_bunga numeric(18,2) NOT NULL,
    denda numeric(18,2) NOT NULL,
    hari_tunggak integer NOT NULL,
    hari_tunggak_libur integer NOT NULL,
    status character varying(16) NOT NULL,
    kol_saat_itu smallint,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: installment_eod_snapshots_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.installment_eod_snapshots_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: installment_eod_snapshots_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.installment_eod_snapshots_id_seq OWNED BY public.installment_eod_snapshots.id;


--
-- Name: installment_schedules; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.installment_schedules (
    id bigint NOT NULL,
    loan_contract_id bigint NOT NULL,
    no_angsuran integer NOT NULL,
    tgl_jatuh_tempo date NOT NULL,
    pokok numeric(18,2) NOT NULL,
    bunga numeric(18,2) NOT NULL,
    total numeric(18,2) NOT NULL,
    denda numeric(18,2) DEFAULT 0 NOT NULL,
    hari_tunggak integer DEFAULT 0 NOT NULL,
    hari_tunggak_libur integer DEFAULT 0 NOT NULL,
    status character varying(16) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    sisa_pokok numeric(18,2) NOT NULL,
    sisa_bunga numeric(18,2) NOT NULL,
    CONSTRAINT ck_installment_no CHECK ((no_angsuran >= 1)),
    CONSTRAINT ck_installment_sisa_nonneg CHECK (((sisa_pokok >= (0)::numeric) AND (sisa_bunga >= (0)::numeric))),
    CONSTRAINT ck_installment_status CHECK (((status)::text = ANY (ARRAY[('BEFOREDUE'::character varying)::text, ('DUE'::character varying)::text, ('OVERDUE'::character varying)::text, ('PARTIAL'::character varying)::text, ('PAID'::character varying)::text]))),
    CONSTRAINT ck_installment_tunggak CHECK (((hari_tunggak >= 0) AND (hari_tunggak_libur >= 0)))
);


--
-- Name: installment_schedules_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.installment_schedules_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: installment_schedules_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.installment_schedules_id_seq OWNED BY public.installment_schedules.id;


--
-- Name: journal_entries; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.journal_entries (
    id bigint NOT NULL,
    business_date date NOT NULL,
    event_type character varying(48) NOT NULL,
    keterangan character varying(255),
    source_type character varying(48),
    source_id bigint,
    loan_contract_id bigint,
    eod_run_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    keterangan_teller character varying(1000),
    created_by_user_id bigint,
    CONSTRAINT ck_journal_event_type CHECK ((char_length(TRIM(BOTH FROM event_type)) > 0))
);


--
-- Name: journal_entries_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.journal_entries_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: journal_entries_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.journal_entries_id_seq OWNED BY public.journal_entries.id;


--
-- Name: journal_lines; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.journal_lines (
    id bigint NOT NULL,
    journal_entry_id bigint NOT NULL,
    line_no smallint NOT NULL,
    coa_id bigint NOT NULL,
    side character(1) NOT NULL,
    nominal numeric(18,2) NOT NULL,
    CONSTRAINT ck_journal_line_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_journal_line_side CHECK ((side = ANY (ARRAY['D'::bpchar, 'C'::bpchar])))
);


--
-- Name: journal_lines_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.journal_lines_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: journal_lines_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.journal_lines_id_seq OWNED BY public.journal_lines.id;


--
-- Name: jto_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.jto_settings (
    id smallint DEFAULT 1 NOT NULL,
    mode_jto character varying(64) NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_jto_mode CHECK (((mode_jto)::text = ANY (ARRAY[('HITUNG_LIBUR_NORMAL'::character varying)::text, ('WADAH_TUNGGAK_LIBUR'::character varying)::text]))),
    CONSTRAINT ck_jto_singleton CHECK ((id = 1))
);


--
-- Name: kolektibilitas; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.kolektibilitas (
    kol smallint NOT NULL,
    hari_min integer NOT NULL,
    hari_max integer,
    ppka_pct numeric(8,4),
    urutan_pemotongan character varying(16) NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_kolek_hari CHECK (((hari_min >= 0) AND ((hari_max IS NULL) OR (hari_max >= hari_min)))),
    CONSTRAINT ck_kolek_kol CHECK (((kol >= 1) AND (kol <= 5))),
    CONSTRAINT ck_kolek_urutan CHECK (((urutan_pemotongan)::text = ANY (ARRAY[('P-B-D'::character varying)::text, ('P-D-B'::character varying)::text, ('B-P-D'::character varying)::text, ('B-D-P'::character varying)::text, ('D-P-B'::character varying)::text, ('D-B-P'::character varying)::text])))
);


--
-- Name: kolektibilitas_ppka_coa; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.kolektibilitas_ppka_coa (
    id smallint DEFAULT 1 NOT NULL,
    coa_aset_pencadangan_id bigint,
    coa_beban_pencadangan_id bigint,
    coa_pendapatan_pemulihan_id bigint,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_kolektibilitas_ppka_singleton CHECK ((id = 1))
);


--
-- Name: libur_fix; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.libur_fix (
    day_of_week smallint NOT NULL,
    CONSTRAINT ck_libur_fix_dow CHECK (((day_of_week >= 1) AND (day_of_week <= 7)))
);


--
-- Name: libur_tambahan; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.libur_tambahan (
    tanggal date NOT NULL
);


--
-- Name: loan_contract_biaya; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.loan_contract_biaya (
    id bigint NOT NULL,
    loan_contract_id bigint NOT NULL,
    nama character varying(128) NOT NULL,
    nominal numeric(18,2) DEFAULT 0 NOT NULL,
    urutan integer DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    master_kredit_jenis_biaya_id bigint,
    CONSTRAINT ck_loan_contract_biaya_nama CHECK ((char_length(TRIM(BOTH FROM nama)) > 0))
);


--
-- Name: loan_contract_biaya_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.loan_contract_biaya_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: loan_contract_biaya_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.loan_contract_biaya_id_seq OWNED BY public.loan_contract_biaya.id;


--
-- Name: loan_contracts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.loan_contracts (
    id bigint NOT NULL,
    no_referensi_internal character varying(32) NOT NULL,
    debtor_id bigint NOT NULL,
    product_id bigint,
    status character varying(40) DEFAULT 'DRAFT_INPUT'::character varying NOT NULL,
    metode_bunga character varying(16) DEFAULT 'FLAT'::character varying NOT NULL,
    tujuan_penggunaan character varying(255),
    harga_kendaraan numeric(18,2),
    uang_muka numeric(18,2),
    plafon numeric(18,2),
    tenor_bulan integer,
    suku_bunga_flat numeric(8,4),
    tanggal_pengajuan date,
    target_pencairan date,
    tanggal_mulai date,
    keterangan character varying(500),
    nomor_kontrak character varying(32),
    nomor_rekening_kredit character varying(32),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    last_otor_keterangan character varying(1000),
    kol_saat_ini smallint,
    saldo_ppka_tercatat numeric(18,2),
    CONSTRAINT ck_loan_contracts_kol CHECK (((kol_saat_ini IS NULL) OR ((kol_saat_ini >= 1) AND (kol_saat_ini <= 5)))),
    CONSTRAINT ck_loan_contracts_metode_bunga CHECK (((metode_bunga)::text = 'FLAT'::text)),
    CONSTRAINT ck_loan_contracts_status CHECK (((status)::text = ANY (ARRAY[('DRAFT_INPUT'::character varying)::text, ('MENUNGGU_OTORISASI_DROPPING'::character varying)::text, ('ACTIVE'::character varying)::text, ('DITOLAK'::character varying)::text, ('PAID_OFF'::character varying)::text]))),
    CONSTRAINT ck_loan_contracts_tenor CHECK (((tenor_bulan IS NULL) OR (tenor_bulan > 0)))
);


--
-- Name: loan_contracts_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.loan_contracts_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: loan_contracts_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.loan_contracts_id_seq OWNED BY public.loan_contracts.id;


--
-- Name: loan_fee_amort_states; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.loan_fee_amort_states (
    id bigint NOT NULL,
    loan_contract_id bigint NOT NULL,
    loan_contract_biaya_id bigint NOT NULL,
    nama_biaya character varying(128) NOT NULL,
    nominal_awal numeric(18,2) NOT NULL,
    tenor integer NOT NULL,
    jumlah_step_sudah integer DEFAULT 0 NOT NULL,
    sisa_belum_diamor numeric(18,2) NOT NULL,
    baris_jto_terakhir_amor integer DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_loan_fee_amort_baris CHECK ((baris_jto_terakhir_amor >= 0)),
    CONSTRAINT ck_loan_fee_amort_nominal CHECK ((nominal_awal >= (0)::numeric)),
    CONSTRAINT ck_loan_fee_amort_sisa CHECK ((sisa_belum_diamor >= (0)::numeric)),
    CONSTRAINT ck_loan_fee_amort_step CHECK ((jumlah_step_sudah >= 0)),
    CONSTRAINT ck_loan_fee_amort_tenor CHECK ((tenor >= 1))
);


--
-- Name: loan_fee_amort_states_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.loan_fee_amort_states_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: loan_fee_amort_states_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.loan_fee_amort_states_id_seq OWNED BY public.loan_fee_amort_states.id;


--
-- Name: loan_fee_amort_steps; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.loan_fee_amort_steps (
    id bigint NOT NULL,
    eod_run_id bigint,
    business_date date NOT NULL,
    loan_contract_id bigint NOT NULL,
    loan_fee_amort_state_id bigint NOT NULL,
    loan_contract_biaya_id bigint NOT NULL,
    no_angsuran integer,
    step_nominal numeric(18,2) NOT NULL,
    sisa_sebelum numeric(18,2) NOT NULL,
    sisa_sesudah numeric(18,2) NOT NULL,
    jenis character varying(32) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_loan_fee_amort_step_jenis CHECK (((jenis)::text = ANY (ARRAY[('JTO_STEP'::character varying)::text, ('PENUTUP_STOP_AMOR'::character varying)::text, ('PENUTUP_PELUNASAN'::character varying)::text]))),
    CONSTRAINT ck_loan_fee_amort_step_nom CHECK (((step_nominal >= (0)::numeric) AND (sisa_sebelum >= (0)::numeric) AND (sisa_sesudah >= (0)::numeric)))
);


--
-- Name: loan_fee_amort_steps_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.loan_fee_amort_steps_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: loan_fee_amort_steps_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.loan_fee_amort_steps_id_seq OWNED BY public.loan_fee_amort_steps.id;


--
-- Name: loan_ref_seq; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.loan_ref_seq (
    id smallint DEFAULT 1 NOT NULL,
    next_value bigint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_loan_ref_seq_singleton CHECK ((id = 1))
);


--
-- Name: master_kredit_jenis_biaya; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.master_kredit_jenis_biaya (
    id bigint NOT NULL,
    nama character varying(128) NOT NULL,
    pair1_coa_debit_id bigint,
    pair1_coa_credit_id bigint,
    pair2_coa_debit_id bigint,
    pair2_coa_credit_id bigint,
    used_flag boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    is_aktif boolean DEFAULT true NOT NULL,
    CONSTRAINT ck_master_kredit_jenis_nama CHECK ((char_length(TRIM(BOTH FROM nama)) > 0))
);


--
-- Name: master_kredit_jenis_biaya_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.master_kredit_jenis_biaya_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: master_kredit_jenis_biaya_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.master_kredit_jenis_biaya_id_seq OWNED BY public.master_kredit_jenis_biaya.id;


--
-- Name: master_transaksi_coa_maps; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.master_transaksi_coa_maps (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    mapping_code character varying(40) NOT NULL,
    coa_debit_id bigint,
    coa_credit_id bigint,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_by bigint,
    CONSTRAINT ck_master_transaksi_mapping_code CHECK (((mapping_code)::text = ANY (ARRAY[('NON_TUNAI'::character varying)::text, ('KAS_KASANAH'::character varying)::text, ('KAS_TELLER'::character varying)::text])))
);


--
-- Name: master_transaksi_coa_maps_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.master_transaksi_coa_maps_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: master_transaksi_coa_maps_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.master_transaksi_coa_maps_id_seq OWNED BY public.master_transaksi_coa_maps.id;


--
-- Name: master_transaksi_globals; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.master_transaksi_globals (
    id smallint DEFAULT 1 NOT NULL,
    titipan_nasabah_coa_id bigint,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_by bigint,
    CONSTRAINT ck_master_transaksi_globals_singleton CHECK ((id = 1))
);


--
-- Name: otorisasi_requests; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.otorisasi_requests (
    id bigint NOT NULL,
    jenis character varying(64) NOT NULL,
    status character varying(32) NOT NULL,
    jalur character varying(16) NOT NULL,
    loan_contract_id bigint,
    user_pengaju_id bigint NOT NULL,
    assignee_user_id bigint NOT NULL,
    keterangan character varying(1000),
    snapshot_ringkas text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    decided_at timestamp with time zone,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_otor_req_jalur CHECK (((jalur)::text = ANY (ARRAY[('REMOTE'::character varying)::text, ('MEJA'::character varying)::text]))),
    CONSTRAINT ck_otor_req_jenis CHECK (((jenis)::text = ANY (ARRAY[('DROPPING_KREDIT'::character varying)::text, ('OTOR_TRANSAKSI'::character varying)::text, ('OTOR_REVERSAL'::character varying)::text, ('OTOR_PELUNASAN_DIPERCEPAT'::character varying)::text]))),
    CONSTRAINT ck_otor_req_status CHECK (((status)::text = ANY (ARRAY[('MENUNGGU'::character varying)::text, ('DISETUJUI'::character varying)::text, ('DITOLAK'::character varying)::text, ('REVISI'::character varying)::text, ('DIBATALKAN'::character varying)::text])))
);


--
-- Name: otorisasi_requests_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.otorisasi_requests_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: otorisasi_requests_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.otorisasi_requests_id_seq OWNED BY public.otorisasi_requests.id;


--
-- Name: otorisasi_snapshots; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.otorisasi_snapshots (
    id bigint NOT NULL,
    otorisasi_request_id bigint NOT NULL,
    keputusan character varying(16) NOT NULL,
    user_pengaju_id bigint NOT NULL,
    user_otor_id bigint NOT NULL,
    catatan character varying(1000),
    payload_json text NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_otor_snap_keputusan CHECK (((keputusan)::text = ANY (ARRAY[('SETUJU'::character varying)::text, ('TOLAK'::character varying)::text, ('REVISI'::character varying)::text])))
);


--
-- Name: otorisasi_snapshots_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.otorisasi_snapshots_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: otorisasi_snapshots_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.otorisasi_snapshots_id_seq OWNED BY public.otorisasi_snapshots.id;


--
-- Name: pelunasan_dipercepat_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pelunasan_dipercepat_settings (
    id smallint DEFAULT 1 NOT NULL,
    mode_bunga character varying(64) NOT NULL,
    penalty_pct_default numeric(8,4) NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_pelunasan_mode_bunga CHECK (((mode_bunga)::text = ANY (ARRAY[('BUNGA_SAMPAI_JTO_LEWAT'::character varying)::text, ('BUNGA_SAMPAI_AKHIR_KONTRAK'::character varying)::text, ('BUNGA_PROPORSIONAL'::character varying)::text]))),
    CONSTRAINT ck_pelunasan_penalty CHECK ((penalty_pct_default >= (0)::numeric)),
    CONSTRAINT ck_pelunasan_singleton CHECK ((id = 1))
);


--
-- Name: penomoran_kontrak_seq; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.penomoran_kontrak_seq (
    tahun integer NOT NULL,
    next_value bigint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_penomoran_kontrak_seq_next CHECK ((next_value >= 1))
);


--
-- Name: penomoran_rekening_seq; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.penomoran_rekening_seq (
    id smallint DEFAULT 1 NOT NULL,
    next_value bigint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_penomoran_rekening_seq_next CHECK ((next_value >= 1)),
    CONSTRAINT ck_penomoran_rekening_seq_singleton CHECK ((id = 1))
);


--
-- Name: penomoran_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.penomoran_settings (
    id smallint DEFAULT 1 NOT NULL,
    kode_tengah_kontrak character varying(32) NOT NULL,
    prefix_rekening character varying(32) NOT NULL,
    kontrak_pernah_terbit boolean DEFAULT false NOT NULL,
    rekening_pernah_terbit boolean DEFAULT false NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_penomoran_prefix_digit CHECK (((prefix_rekening)::text ~ '^[0-9]+$'::text)),
    CONSTRAINT ck_penomoran_singleton CHECK ((id = 1))
);


--
-- Name: product_jenis_biaya; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_jenis_biaya (
    id bigint NOT NULL,
    product_id bigint NOT NULL,
    jenis_biaya_id bigint NOT NULL,
    nominal_default numeric(18,2) DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_product_jenis_biaya_nominal CHECK ((nominal_default >= (0)::numeric))
);


--
-- Name: product_jenis_biaya_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.product_jenis_biaya_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: product_jenis_biaya_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.product_jenis_biaya_id_seq OWNED BY public.product_jenis_biaya.id;


--
-- Name: products; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.products (
    id bigint NOT NULL,
    kode character varying(32) NOT NULL,
    nama character varying(128) NOT NULL,
    aktif boolean DEFAULT true NOT NULL,
    keterangan character varying(255),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    pokok_coa_debit_id bigint,
    pokok_coa_credit_id bigint,
    bunga_coa_debit_id bigint,
    bunga_coa_credit_id bigint,
    denda_coa_debit_id bigint,
    denda_coa_credit_id bigint,
    mode_bunga_pelunasan character varying(64),
    penalty_pct_default numeric(8,4),
    penalty_coa_debit_id bigint,
    penalty_coa_credit_id bigint,
    suku_bunga_flat_default numeric(8,4),
    CONSTRAINT ck_products_mode_bunga_pelunasan CHECK (((mode_bunga_pelunasan IS NULL) OR ((mode_bunga_pelunasan)::text = ANY (ARRAY[('BUNGA_SAMPAI_JTO_LEWAT'::character varying)::text, ('BUNGA_SAMPAI_AKHIR_KONTRAK'::character varying)::text, ('BUNGA_PROPORSIONAL'::character varying)::text]))))
);


--
-- Name: products_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.products_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: products_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.products_id_seq OWNED BY public.products.id;


--
-- Name: security_audit_events; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.security_audit_events (
    id bigint NOT NULL,
    event_type character varying(64) NOT NULL,
    user_id bigint,
    username character varying(64),
    actor_user_id bigint,
    actor_username character varying(64),
    ip_address character varying(64),
    detail character varying(512),
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: security_audit_events_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.security_audit_events_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: security_audit_events_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.security_audit_events_id_seq OWNED BY public.security_audit_events.id;


--
-- Name: security_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.security_settings (
    setting_key character varying(64) NOT NULL,
    setting_value character varying(255) NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: system_business_date; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.system_business_date (
    id smallint DEFAULT 1 NOT NULL,
    business_date date NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    day_status character varying(16) DEFAULT 'OPEN'::character varying NOT NULL,
    CONSTRAINT ck_system_business_date_day_status CHECK (((day_status)::text = ANY (ARRAY[('OPEN'::character varying)::text, ('CLOSED'::character varying)::text]))),
    CONSTRAINT ck_system_business_date_singleton CHECK ((id = 1))
);


--
-- Name: transaksi_deposit_reversals; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_deposit_reversals (
    id bigint NOT NULL,
    deposit_id bigint NOT NULL,
    loan_contract_id bigint NOT NULL,
    user_pengaju_id bigint NOT NULL,
    nominal numeric(18,2) NOT NULL,
    alasan character varying(1000) NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_id bigint,
    coa_credit_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_transaksi_deposit_rev_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_deposit_rev_status CHECK (((status)::text = ANY (ARRAY[('MENUNGGU_OTOR'::character varying)::text, ('POSTED'::character varying)::text, ('DITOLAK'::character varying)::text, ('REVISI'::character varying)::text, ('DIBATALKAN'::character varying)::text])))
);


--
-- Name: transaksi_deposit_reversals_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_deposit_reversals_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_deposit_reversals_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_deposit_reversals_id_seq OWNED BY public.transaksi_deposit_reversals.id;


--
-- Name: transaksi_deposits; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_deposits (
    id bigint NOT NULL,
    loan_contract_id bigint NOT NULL,
    user_transaksi_id bigint NOT NULL,
    nomor_rekening_kredit character varying(32) NOT NULL,
    nominal numeric(18,2) NOT NULL,
    metode character varying(16) NOT NULL,
    keterangan character varying(1000) NOT NULL,
    tanggal_setor date NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_id bigint,
    coa_credit_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    txn_code character varying(2),
    kode_transaksi character varying(16),
    CONSTRAINT ck_transaksi_deposits_metode CHECK (((metode)::text = ANY (ARRAY[('TUNAI'::character varying)::text, ('TRANSFER'::character varying)::text, ('NON_TUNAI'::character varying)::text]))),
    CONSTRAINT ck_transaksi_deposits_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_deposits_status CHECK (((status)::text = ANY (ARRAY[('POSTED'::character varying)::text, ('REVERSED'::character varying)::text])))
);


--
-- Name: transaksi_deposits_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_deposits_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_deposits_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_deposits_id_seq OWNED BY public.transaksi_deposits.id;


--
-- Name: transaksi_early_payoffs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_early_payoffs (
    id bigint NOT NULL,
    loan_contract_id bigint NOT NULL,
    nomor_rekening_kredit character varying(32) NOT NULL,
    user_pengaju_id bigint NOT NULL,
    mode_bunga character varying(64) NOT NULL,
    penalty_pct numeric(8,4) NOT NULL,
    pokok_component numeric(18,2) NOT NULL,
    bunga_component numeric(18,2) NOT NULL,
    dasar_penalty numeric(18,2) NOT NULL,
    penalty_amount numeric(18,2) NOT NULL,
    denda_component numeric(18,2) NOT NULL,
    total numeric(18,2) NOT NULL,
    saldo_titipan_saat_aju numeric(18,2) NOT NULL,
    tanggal_sistem date NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_pokok_id bigint,
    coa_credit_pokok_id bigint,
    coa_debit_bunga_id bigint,
    coa_credit_bunga_id bigint,
    coa_debit_penalty_id bigint,
    coa_credit_penalty_id bigint,
    coa_debit_denda_id bigint,
    coa_credit_denda_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_transaksi_ep_penalty_pct CHECK ((penalty_pct >= (0)::numeric)),
    CONSTRAINT ck_transaksi_ep_status CHECK (((status)::text = ANY (ARRAY[('MENUNGGU_OTOR'::character varying)::text, ('POSTED'::character varying)::text, ('DITOLAK'::character varying)::text, ('REVISI'::character varying)::text, ('DIBATALKAN'::character varying)::text]))),
    CONSTRAINT ck_transaksi_ep_total CHECK ((total > (0)::numeric))
);


--
-- Name: transaksi_early_payoffs_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_early_payoffs_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_early_payoffs_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_early_payoffs_id_seq OWNED BY public.transaksi_early_payoffs.id;


--
-- Name: transaksi_expenses; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_expenses (
    id bigint NOT NULL,
    loan_contract_id bigint,
    user_transaksi_id bigint NOT NULL,
    nomor_rekening_kredit character varying(32),
    nominal numeric(18,2) NOT NULL,
    channel character varying(16) NOT NULL,
    keterangan character varying(1000) NOT NULL,
    tanggal_transaksi date NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_id bigint,
    coa_credit_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    txn_code character varying(2),
    kode_transaksi character varying(16),
    CONSTRAINT ck_transaksi_expenses_channel CHECK (((channel)::text = ANY (ARRAY[('TITIPAN'::character varying)::text, ('TUNAI'::character varying)::text, ('NON_TUNAI'::character varying)::text]))),
    CONSTRAINT ck_transaksi_expenses_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_expenses_status CHECK (((status)::text = ANY (ARRAY[('POSTED'::character varying)::text, ('REVERSED'::character varying)::text]))),
    CONSTRAINT ck_transaksi_expenses_titipan_norek CHECK (((((channel)::text = 'TITIPAN'::text) AND (loan_contract_id IS NOT NULL) AND (nomor_rekening_kredit IS NOT NULL)) OR ((channel)::text <> 'TITIPAN'::text)))
);


--
-- Name: transaksi_expenses_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_expenses_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_expenses_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_expenses_id_seq OWNED BY public.transaksi_expenses.id;


--
-- Name: transaksi_incomes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_incomes (
    id bigint NOT NULL,
    loan_contract_id bigint,
    user_transaksi_id bigint NOT NULL,
    nomor_rekening_kredit character varying(32),
    nominal numeric(18,2) NOT NULL,
    channel character varying(16) NOT NULL,
    keterangan character varying(1000) NOT NULL,
    tanggal_transaksi date NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_id bigint,
    coa_credit_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    txn_code character varying(2),
    kode_transaksi character varying(16),
    CONSTRAINT ck_transaksi_incomes_channel CHECK (((channel)::text = ANY (ARRAY[('TITIPAN'::character varying)::text, ('TUNAI'::character varying)::text, ('NON_TUNAI'::character varying)::text]))),
    CONSTRAINT ck_transaksi_incomes_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_incomes_status CHECK (((status)::text = ANY (ARRAY[('POSTED'::character varying)::text, ('REVERSED'::character varying)::text]))),
    CONSTRAINT ck_transaksi_incomes_titipan_norek CHECK (((((channel)::text = 'TITIPAN'::text) AND (loan_contract_id IS NOT NULL) AND (nomor_rekening_kredit IS NOT NULL)) OR ((channel)::text <> 'TITIPAN'::text)))
);


--
-- Name: transaksi_incomes_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_incomes_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_incomes_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_incomes_id_seq OWNED BY public.transaksi_incomes.id;


--
-- Name: transaksi_kas_kasanah; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_kas_kasanah (
    id bigint NOT NULL,
    user_transaksi_id bigint NOT NULL,
    jenis character varying(16) NOT NULL,
    txn_code character varying(2) NOT NULL,
    nominal numeric(18,2) NOT NULL,
    keterangan character varying(1000) NOT NULL,
    tanggal_transaksi date NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_id bigint,
    coa_credit_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    kode_transaksi character varying(16),
    CONSTRAINT ck_transaksi_kas_kasanah_jenis CHECK (((jenis)::text = ANY (ARRAY[('PENERIMAAN'::character varying)::text, ('PENGEMBALIAN'::character varying)::text]))),
    CONSTRAINT ck_transaksi_kas_kasanah_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_kas_kasanah_status CHECK (((status)::text = ANY (ARRAY[('POSTED'::character varying)::text, ('REVERSED'::character varying)::text]))),
    CONSTRAINT ck_transaksi_kas_kasanah_txn CHECK (((txn_code)::text = ANY (ARRAY[('12'::character varying)::text, ('13'::character varying)::text])))
);


--
-- Name: transaksi_kas_kasanah_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_kas_kasanah_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_kas_kasanah_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_kas_kasanah_id_seq OWNED BY public.transaksi_kas_kasanah.id;


--
-- Name: transaksi_ledger_lokal; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_ledger_lokal (
    id bigint NOT NULL,
    user_transaksi_id bigint NOT NULL,
    txn_code character varying(2) NOT NULL,
    kode_transaksi character varying(16),
    nominal numeric(18,2) NOT NULL,
    keterangan character varying(1000) NOT NULL,
    tanggal_transaksi date NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_id bigint NOT NULL,
    coa_credit_id bigint NOT NULL,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_transaksi_ledger_lokal_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_ledger_lokal_status CHECK (((status)::text = ANY (ARRAY[('POSTED'::character varying)::text, ('REVERSED'::character varying)::text]))),
    CONSTRAINT ck_transaksi_ledger_lokal_txn CHECK (((txn_code)::text = '15'::text))
);


--
-- Name: transaksi_ledger_lokal_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_ledger_lokal_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_ledger_lokal_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_ledger_lokal_id_seq OWNED BY public.transaksi_ledger_lokal.id;


--
-- Name: transaksi_reversals; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_reversals (
    id bigint NOT NULL,
    txn_code character varying(2) DEFAULT '14'::character varying NOT NULL,
    kode_transaksi character varying(16),
    source_txn_code character varying(2) NOT NULL,
    source_table character varying(32) NOT NULL,
    source_id bigint NOT NULL,
    source_kode_transaksi character varying(16) NOT NULL,
    user_pengaju_id bigint NOT NULL,
    loan_contract_id bigint,
    nominal numeric(18,2) NOT NULL,
    alasan character varying(1000) NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_id bigint,
    coa_credit_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_transaksi_reversals_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_reversals_status CHECK (((status)::text = ANY (ARRAY[('MENUNGGU_OTOR'::character varying)::text, ('POSTED'::character varying)::text, ('DITOLAK'::character varying)::text, ('REVISI'::character varying)::text, ('DIBATALKAN'::character varying)::text]))),
    CONSTRAINT ck_transaksi_reversals_txn CHECK (((txn_code)::text = '14'::text))
);


--
-- Name: transaksi_reversals_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_reversals_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_reversals_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_reversals_id_seq OWNED BY public.transaksi_reversals.id;


--
-- Name: transaksi_transfers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_transfers (
    id bigint NOT NULL,
    loan_contract_id_sumber bigint NOT NULL,
    loan_contract_id_tujuan bigint NOT NULL,
    user_transaksi_id bigint NOT NULL,
    nomor_rekening_sumber character varying(32) NOT NULL,
    nomor_rekening_tujuan character varying(32) NOT NULL,
    nominal numeric(18,2) NOT NULL,
    keterangan character varying(1000) NOT NULL,
    tanggal_transfer date NOT NULL,
    status character varying(16) NOT NULL,
    coa_titipan_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    txn_code character varying(2),
    kode_transaksi character varying(16),
    CONSTRAINT ck_transaksi_transfers_beda_rekening CHECK ((loan_contract_id_sumber <> loan_contract_id_tujuan)),
    CONSTRAINT ck_transaksi_transfers_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_transfers_status CHECK (((status)::text = ANY (ARRAY[('POSTED'::character varying)::text, ('REVERSED'::character varying)::text])))
);


--
-- Name: transaksi_transfers_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_transfers_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_transfers_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_transfers_id_seq OWNED BY public.transaksi_transfers.id;


--
-- Name: transaksi_withdrawals; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaksi_withdrawals (
    id bigint NOT NULL,
    loan_contract_id bigint NOT NULL,
    user_transaksi_id bigint NOT NULL,
    nomor_rekening_kredit character varying(32) NOT NULL,
    nominal numeric(18,2) NOT NULL,
    metode character varying(16) NOT NULL,
    keterangan character varying(1000) NOT NULL,
    tanggal_tarik date NOT NULL,
    status character varying(16) NOT NULL,
    coa_debit_id bigint,
    coa_credit_id bigint,
    otorisasi_request_id bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    txn_code character varying(2),
    kode_transaksi character varying(16),
    CONSTRAINT ck_transaksi_withdrawals_metode CHECK (((metode)::text = ANY (ARRAY[('TUNAI'::character varying)::text, ('NON_TUNAI'::character varying)::text]))),
    CONSTRAINT ck_transaksi_withdrawals_nominal CHECK ((nominal > (0)::numeric)),
    CONSTRAINT ck_transaksi_withdrawals_status CHECK (((status)::text = ANY (ARRAY[('POSTED'::character varying)::text, ('REVERSED'::character varying)::text])))
);


--
-- Name: transaksi_withdrawals_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.transaksi_withdrawals_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: transaksi_withdrawals_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.transaksi_withdrawals_id_seq OWNED BY public.transaksi_withdrawals.id;


--
-- Name: user_calendar_notes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_calendar_notes (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    note_date date NOT NULL,
    content text DEFAULT ''::text NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: user_calendar_notes_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.user_calendar_notes_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: user_calendar_notes_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.user_calendar_notes_id_seq OWNED BY public.user_calendar_notes.id;


--
-- Name: user_hak_otorisasi; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_hak_otorisasi (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    jenis_otorisasi character varying(64) NOT NULL,
    CONSTRAINT ck_user_hak_jenis CHECK (((jenis_otorisasi)::text = ANY (ARRAY[('DROPPING_KREDIT'::character varying)::text, ('OTOR_TRANSAKSI'::character varying)::text, ('OTOR_REVERSAL'::character varying)::text, ('OTOR_PELUNASAN_DIPERCEPAT'::character varying)::text])))
);


--
-- Name: user_hak_otorisasi_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.user_hak_otorisasi_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: user_hak_otorisasi_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.user_hak_otorisasi_id_seq OWNED BY public.user_hak_otorisasi.id;


--
-- Name: user_limits; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_limits (
    user_id bigint NOT NULL,
    limit_reversal numeric(18,2),
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    limit_setoran numeric(18,2),
    limit_penarikan numeric(18,2),
    limit_pemindahbukuan numeric(18,2),
    limit_pendapatan numeric(18,2),
    limit_biaya numeric(18,2),
    limit_kas_kasanah numeric(18,2),
    limit_ledger numeric(18,2)
);


--
-- Name: user_menus; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_menus (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    menu_code character varying(64) NOT NULL
);


--
-- Name: user_menus_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.user_menus_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: user_menus_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.user_menus_id_seq OWNED BY public.user_menus.id;


--
-- Name: user_sticky_notes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_sticky_notes (
    user_id bigint NOT NULL,
    content text DEFAULT ''::text NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id bigint NOT NULL,
    username character varying(64) NOT NULL,
    password_hash character varying(100) NOT NULL,
    full_name character varying(128) NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    is_sa boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    nik character varying(32),
    email character varying(128),
    phone character varying(32),
    jabatan character varying(128),
    departemen character varying(128),
    role_label character varying(128),
    account_status character varying(16) DEFAULT 'ACTIVE'::character varying NOT NULL,
    access_start_at date,
    access_end_at date,
    last_login_at timestamp with time zone,
    notes text,
    avatar_path character varying(512),
    failed_password_count integer DEFAULT 0 NOT NULL,
    must_change_password boolean DEFAULT false NOT NULL,
    password_changed_at timestamp with time zone
);


--
-- Name: users_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.users_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: users_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.users_id_seq OWNED BY public.users.id;


--
-- Name: wilayah; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.wilayah (
    id bigint NOT NULL,
    kode character varying(16) NOT NULL,
    nama character varying(128) NOT NULL,
    level smallint NOT NULL,
    parent_id bigint,
    kode_pos character varying(10),
    aktif boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT ck_wilayah_level CHECK (((level >= 1) AND (level <= 4))),
    CONSTRAINT ck_wilayah_root_parent CHECK ((((level = 1) AND (parent_id IS NULL)) OR ((level > 1) AND (parent_id IS NOT NULL))))
);


--
-- Name: wilayah_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.wilayah_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: wilayah_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.wilayah_id_seq OWNED BY public.wilayah.id;


--
-- Name: activation_stub_journals id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.activation_stub_journals ALTER COLUMN id SET DEFAULT nextval('public.activation_stub_journals_id_seq'::regclass);


--
-- Name: agunan id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.agunan ALTER COLUMN id SET DEFAULT nextval('public.agunan_id_seq'::regclass);


--
-- Name: agunan_foto id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.agunan_foto ALTER COLUMN id SET DEFAULT nextval('public.agunan_foto_id_seq'::regclass);


--
-- Name: auto_debet_allocations id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auto_debet_allocations ALTER COLUMN id SET DEFAULT nextval('public.auto_debet_allocations_id_seq'::regclass);


--
-- Name: chart_of_accounts id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chart_of_accounts ALTER COLUMN id SET DEFAULT nextval('public.chart_of_accounts_id_seq'::regclass);


--
-- Name: dashboard_chat_messages id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.dashboard_chat_messages ALTER COLUMN id SET DEFAULT nextval('public.dashboard_chat_messages_id_seq'::regclass);


--
-- Name: debitur id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur ALTER COLUMN id SET DEFAULT nextval('public.debitur_id_seq'::regclass);


--
-- Name: debitur_kontak_darurat id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur_kontak_darurat ALTER COLUMN id SET DEFAULT nextval('public.debitur_kontak_darurat_id_seq'::regclass);


--
-- Name: eod_ppka_stub_journals id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eod_ppka_stub_journals ALTER COLUMN id SET DEFAULT nextval('public.eod_ppka_stub_journals_id_seq'::regclass);


--
-- Name: eod_runs id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eod_runs ALTER COLUMN id SET DEFAULT nextval('public.eod_runs_id_seq'::regclass);


--
-- Name: installment_eod_snapshots id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_eod_snapshots ALTER COLUMN id SET DEFAULT nextval('public.installment_eod_snapshots_id_seq'::regclass);


--
-- Name: installment_schedules id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_schedules ALTER COLUMN id SET DEFAULT nextval('public.installment_schedules_id_seq'::regclass);


--
-- Name: journal_entries id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.journal_entries ALTER COLUMN id SET DEFAULT nextval('public.journal_entries_id_seq'::regclass);


--
-- Name: journal_lines id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.journal_lines ALTER COLUMN id SET DEFAULT nextval('public.journal_lines_id_seq'::regclass);


--
-- Name: loan_contract_biaya id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contract_biaya ALTER COLUMN id SET DEFAULT nextval('public.loan_contract_biaya_id_seq'::regclass);


--
-- Name: loan_contracts id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contracts ALTER COLUMN id SET DEFAULT nextval('public.loan_contracts_id_seq'::regclass);


--
-- Name: loan_fee_amort_states id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_states ALTER COLUMN id SET DEFAULT nextval('public.loan_fee_amort_states_id_seq'::regclass);


--
-- Name: loan_fee_amort_steps id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_steps ALTER COLUMN id SET DEFAULT nextval('public.loan_fee_amort_steps_id_seq'::regclass);


--
-- Name: master_kredit_jenis_biaya id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_kredit_jenis_biaya ALTER COLUMN id SET DEFAULT nextval('public.master_kredit_jenis_biaya_id_seq'::regclass);


--
-- Name: master_transaksi_coa_maps id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_coa_maps ALTER COLUMN id SET DEFAULT nextval('public.master_transaksi_coa_maps_id_seq'::regclass);


--
-- Name: otorisasi_requests id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_requests ALTER COLUMN id SET DEFAULT nextval('public.otorisasi_requests_id_seq'::regclass);


--
-- Name: otorisasi_snapshots id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_snapshots ALTER COLUMN id SET DEFAULT nextval('public.otorisasi_snapshots_id_seq'::regclass);


--
-- Name: product_jenis_biaya id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_jenis_biaya ALTER COLUMN id SET DEFAULT nextval('public.product_jenis_biaya_id_seq'::regclass);


--
-- Name: products id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products ALTER COLUMN id SET DEFAULT nextval('public.products_id_seq'::regclass);


--
-- Name: security_audit_events id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.security_audit_events ALTER COLUMN id SET DEFAULT nextval('public.security_audit_events_id_seq'::regclass);


--
-- Name: transaksi_deposit_reversals id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposit_reversals ALTER COLUMN id SET DEFAULT nextval('public.transaksi_deposit_reversals_id_seq'::regclass);


--
-- Name: transaksi_deposits id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposits ALTER COLUMN id SET DEFAULT nextval('public.transaksi_deposits_id_seq'::regclass);


--
-- Name: transaksi_early_payoffs id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs ALTER COLUMN id SET DEFAULT nextval('public.transaksi_early_payoffs_id_seq'::regclass);


--
-- Name: transaksi_expenses id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_expenses ALTER COLUMN id SET DEFAULT nextval('public.transaksi_expenses_id_seq'::regclass);


--
-- Name: transaksi_incomes id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_incomes ALTER COLUMN id SET DEFAULT nextval('public.transaksi_incomes_id_seq'::regclass);


--
-- Name: transaksi_kas_kasanah id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_kas_kasanah ALTER COLUMN id SET DEFAULT nextval('public.transaksi_kas_kasanah_id_seq'::regclass);


--
-- Name: transaksi_ledger_lokal id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_ledger_lokal ALTER COLUMN id SET DEFAULT nextval('public.transaksi_ledger_lokal_id_seq'::regclass);


--
-- Name: transaksi_reversals id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_reversals ALTER COLUMN id SET DEFAULT nextval('public.transaksi_reversals_id_seq'::regclass);


--
-- Name: transaksi_transfers id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_transfers ALTER COLUMN id SET DEFAULT nextval('public.transaksi_transfers_id_seq'::regclass);


--
-- Name: transaksi_withdrawals id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_withdrawals ALTER COLUMN id SET DEFAULT nextval('public.transaksi_withdrawals_id_seq'::regclass);


--
-- Name: user_calendar_notes id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_calendar_notes ALTER COLUMN id SET DEFAULT nextval('public.user_calendar_notes_id_seq'::regclass);


--
-- Name: user_hak_otorisasi id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_hak_otorisasi ALTER COLUMN id SET DEFAULT nextval('public.user_hak_otorisasi_id_seq'::regclass);


--
-- Name: user_menus id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_menus ALTER COLUMN id SET DEFAULT nextval('public.user_menus_id_seq'::regclass);


--
-- Name: users id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users ALTER COLUMN id SET DEFAULT nextval('public.users_id_seq'::regclass);


--
-- Name: wilayah id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.wilayah ALTER COLUMN id SET DEFAULT nextval('public.wilayah_id_seq'::regclass);


--
-- Data for Name: activation_stub_journals; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.activation_stub_journals (id, loan_contract_id, otorisasi_request_id, jenis, keterangan, nominal, coa_debet_id, coa_kredit_id, meta_json, created_at) FROM stdin;
1	1	1	LOAN_DISBURSED	Pencairan dropping plafon	120000000.00	42	27	{"plafon":120000000.00,"norek":"000001"}	2026-10-02 06:35:48.412302+00
2	1	1	PPKA_AWAL	PPKA awal KOL=1	1200000.00	35	23	{"kol":1,"target":1200000}	2026-10-02 06:35:48.434118+00
\.


--
-- Data for Name: agunan; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.agunan (id, loan_contract_id, jenis_kendaraan, merk, tipe, tahun_pembuatan, nomor_polisi, nomor_mesin, nomor_rangka, warna, stnk_nomor, stnk_berlaku_mulai, stnk_berlaku_sampai, bpkb_atas_nama, bpkb_nomor, bpkb_tanggal_dikeluarkan, bpkb_pemilik, nilai_taksasi, keterangan, created_at, updated_at, status) FROM stdin;
\.


--
-- Data for Name: agunan_foto; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.agunan_foto (id, agunan_id, file_path, original_filename, urutan, created_at) FROM stdin;
\.


--
-- Data for Name: app_meta; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.app_meta (meta_key, meta_value, updated_at) FROM stdin;
schema_baseline	1.1.3	2026-09-30 11:38:43.242683+00
schema_access_menu	1.3.1	2026-09-30 11:38:43.310035+00
schema_access_hak_limit	1.3.2	2026-09-30 11:38:43.347926+00
schema_penomoran	1.4.1	2026-09-30 11:38:43.384138+00
schema_master_basic	1.4.2	2026-09-30 11:38:43.408657+00
schema_master_parameter	1.4.3	2026-09-30 11:38:43.465848+00
schema_debitur	2.1.1	2026-09-30 11:38:43.563901+00
schema_wilayah_sample	2.1.3	2026-09-30 11:38:43.641429+00
seed_produk_smoke	3.1-prep	2026-09-30 11:38:43.665544+00
schema_loan_contracts	3.1.1	2026-09-30 11:38:43.686489+00
schema_loan_biaya_stub	3.1.2	2026-09-30 11:38:43.741283+00
schema_master_kredit_ppka	3.2.1	2026-09-30 11:38:43.772544+00
schema_otorisasi_requests	3.2.2	2026-09-30 11:38:43.805181+00
schema_loan_last_otor_keterangan	3.2.3	2026-09-30 11:38:43.867936+00
schema_dropping_aktivasi	3.3	2026-09-30 11:38:43.896222+00
schema_teller_setoran	4A.1	2026-09-30 11:38:44.011806+00
schema_teller_reversal	4A.3	2026-09-30 11:38:44.070045+00
schema_teller_early_payoff	4A.4	2026-09-30 11:38:44.128217+00
schema_eod_4b1	4B.1.1	2026-09-30 11:38:44.176363+00
schema_eod_4b2	4B.2.1	2026-09-30 11:38:44.217693+00
schema_eod_4b3	4B.3.1	2026-09-30 11:38:44.259434+00
schema_eod_4b5	4B.5.1	2026-09-30 11:38:44.307661+00
schema_coa	6.1.1	2026-09-30 11:38:44.375777+00
schema_master_kredit_jenis_biaya	6.2.2	2026-09-30 11:38:44.434087+00
schema_journal_gl	6.3.1	2026-09-30 11:38:44.463056+00
schema_master_menu_split	1	2026-09-30 11:38:44.533474+00
schema_auth	1.4.0	2026-09-30 11:38:44.55616+00
schema_coa_aktif	1	2026-09-30 11:38:44.597622+00
schema_master_menu_regroup	1	2026-09-30 11:38:44.618278+00
schema_product_coa_teller_remap	V35	2026-09-30 11:38:44.63813+00
schema_master_kredit_jenis_aktif	1	2026-09-30 11:38:44.67893+00
schema_kolektibilitas_ppka	V37	2026-09-30 11:38:44.700155+00
schema_master_teller_biaya	V38	2026-09-30 11:38:44.718319+00
schema_master_teller_restructure	V39	2026-09-30 11:55:59.749373+00
schema_user_limits_split	V40	2026-09-30 11:55:59.817703+00
schema_master_teller_kas_teller	V41	2026-09-30 11:55:59.841994+00
schema_teller_setoran_metode_non_tunai	V42	2026-09-30 11:55:59.864897+00
schema_teller_penarikan	V43	2026-09-30 11:55:59.886573+00
schema_teller_pemindahbukuan	V44	2026-09-30 11:55:59.92793+00
schema_teller_pendapatan	V45	2026-09-30 11:55:59.969428+00
schema_teller_biaya	V46	2026-09-30 11:56:00.015073+00
schema_teller_kas_kasanah	V47	2026-09-30 11:56:00.052899+00
schema_teller_unified_reversal	V48	2026-09-30 11:56:00.093298+00
schema_teller_ledger_lokal	V52	2026-09-30 11:56:00.266965+00
schema_rename_teller_to_transaksi_codes	3	2026-09-30 11:56:00.315435+00
schema_rename_teller_tables_to_transaksi	4	2026-09-30 11:56:00.380693+00
schema_pelaporan_eod_menus	1	2026-10-01 05:53:08.058566+00
schema_master_transaksi_shared_non_tunai	V56	2026-10-01 05:53:08.112426+00
schema_rename_laporan_transaksi_menu	1	2026-10-02 00:53:43.314316+00
schema_sod_eod	4B.SOD.1	2026-10-02 00:53:43.352292+00
schema_activation_stub_loan_disbursed	3.3.1	2026-10-02 00:53:43.380081+00
schema_coa_laba_rugi	1	2026-10-02 01:28:13.987438+00
schema_auth_password_security	1	2026-10-02 05:04:47.389994+00
schema_audit_log_menus	1	2026-10-02 05:04:47.46443+00
schema_dashboard_notes	1	2026-10-02 17:08:11.676533+00
schema_dashboard_chat	1	2026-10-02 17:08:11.711185+00
\.


--
-- Data for Name: auto_debet_allocations; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.auto_debet_allocations (id, eod_run_id, business_date, loan_contract_id, installment_schedule_id, no_angsuran, kol_saat_itu, urutan_pemotongan, potong_pokok, potong_bunga, potong_denda, total_potong, saldo_titipan_sebelum, saldo_titipan_sesudah, status_baris_sebelum, status_baris_sesudah, created_at) FROM stdin;
\.


--
-- Data for Name: auto_debet_settings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.auto_debet_settings (id, thresh_denda_pct, mode_denda, updated_at) FROM stdin;
1	0.5000	SISA_PB	2026-10-02 17:49:50.520583+00
\.


--
-- Data for Name: chart_of_accounts; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.chart_of_accounts (id, kode, nama, keterangan, level, parent_id, is_root_locked, is_amortisasi, used_flag, created_at, updated_at, is_aktif, is_coa_laba_rugi) FROM stdin;
1	100000	ASET	Harta perusahaan (kas, bank, piutang, …)	1	\N	t	f	f	2026-09-30 11:38:43.523664+00	2026-09-30 11:38:43.523664+00	t	f
2	200000	KEWAJIBAN	Kewajiban / titipan / hutang	1	\N	t	f	f	2026-09-30 11:38:43.523664+00	2026-09-30 11:38:43.523664+00	t	f
4	400000	PENDAPATAN	Pendapatan bunga, denda, penalty, …	1	\N	t	f	f	2026-09-30 11:38:43.523664+00	2026-09-30 11:38:43.523664+00	t	f
5	500000	BEBAN	Beban operasional & terkait	1	\N	t	f	f	2026-09-30 11:38:43.523664+00	2026-09-30 11:38:43.523664+00	t	f
36	112000	KAS TELLER	\N	3	12	f	f	f	2026-09-30 14:00:00.303077+00	2026-10-02 05:33:18.992362+00	t	f
19	121101	GIRO BCA	Leaf L5 — pengganti 110201	5	18	f	f	t	2026-09-30 11:38:44.375777+00	2026-10-02 06:44:24.71653+00	t	f
12	110000	KAS	Header L2 uji Module 6.1	2	1	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 05:30:28.06235+00	t	f
37	112100	KAS TELLER	\N	4	36	f	f	f	2026-09-30 14:00:04.170172+00	2026-10-02 05:33:43.575965+00	t	f
14	111100	KAS KHASANAH	Header L4 uji Module 6.1	4	13	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 05:31:09.984013+00	t	f
15	111101	KAS KHASANAH	Leaf L5 — pengganti 110101	5	14	f	f	t	2026-09-30 11:38:44.375777+00	2026-10-02 05:31:32.501527+00	t	f
38	112101	KAS TELLER A	\N	5	37	f	f	t	2026-09-30 14:00:07.161193+00	2026-10-02 05:34:01.296056+00	t	f
13	111000	KAS	Header L3 uji Module 6.1	3	12	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 05:32:54.428793+00	t	f
43	112102	KAS TELLER B	\N	5	37	f	f	f	2026-10-02 05:34:16.52419+00	2026-10-02 05:34:16.52419+00	t	f
16	120000	PENEMPATAN PADA BANK LAIN	Header L2 uji Module 6.1	2	1	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 05:34:40.710212+00	t	f
17	121000	PENEMPATAN PADA BANK LAIN	Header L3 uji Module 6.1	3	16	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 05:35:10.198282+00	t	f
18	121100	GIRO	Header L4 uji Module 6.1	4	17	f	f	t	2026-09-30 11:38:44.375777+00	2026-10-02 05:35:23.715807+00	t	f
44	121102	GIRO BNI	\N	5	18	f	f	f	2026-10-02 05:35:56.87135+00	2026-10-02 05:35:56.87135+00	t	f
45	121103	GIRO MANDIRI	\N	5	18	f	f	f	2026-10-02 05:36:05.284909+00	2026-10-02 05:36:05.284909+00	t	f
46	121200	TABUNGAN	\N	4	17	f	f	f	2026-10-02 05:36:18.939474+00	2026-10-02 05:36:18.939474+00	t	f
47	121201	TABUNGAN CIMB	\N	5	46	f	f	f	2026-10-02 05:36:31.734357+00	2026-10-02 05:36:31.734357+00	t	f
48	121300	DEPOSITO	\N	4	17	f	f	f	2026-10-02 05:36:41.469903+00	2026-10-02 05:36:41.469903+00	t	f
49	121301	DEPOSITO BRI	\N	5	48	f	f	f	2026-10-02 05:37:02.791793+00	2026-10-02 05:37:02.791793+00	t	f
39	130000	KREDIT YANG DIBERIKAN	\N	2	1	f	f	f	2026-09-30 14:05:27.936625+00	2026-10-02 05:38:53.43978+00	t	f
40	131000	KREDIT YANG DIBERIKAN	\N	3	39	f	f	f	2026-09-30 14:05:32.534521+00	2026-10-02 05:38:58.204369+00	t	f
41	131100	BAKI DEBET	\N	4	40	f	f	f	2026-09-30 14:05:36.989006+00	2026-10-02 05:40:35.783475+00	t	f
42	131101	KREDIT MOTOR	\N	5	41	f	f	t	2026-09-30 14:05:40.19784+00	2026-10-02 06:12:32.726377+00	t	f
55	140000	PPKA	\N	2	1	f	f	f	2026-10-02 16:11:55.283759+00	2026-10-02 16:11:55.283759+00	t	f
57	141100	PPKA	\N	4	56	f	f	f	2026-10-02 16:12:33.717245+00	2026-10-02 16:12:33.717245+00	t	f
3	300000	EKUITAS	Ekuitas pemilik	1	\N	t	f	f	2026-09-30 11:38:43.523664+00	2026-09-30 11:38:43.523664+00	t	f
56	141000	PPKA	\N	3	55	f	f	f	2026-10-02 16:12:24.150847+00	2026-10-02 16:13:09.846805+00	t	f
60	150000	ASET TETAP DAN INVENTARIS	\N	2	1	f	f	f	2026-10-02 16:13:35.843134+00	2026-10-02 16:13:35.843135+00	t	f
61	151000	ASET TETAP DAN INVENTARIS	\N	3	60	f	f	f	2026-10-02 16:13:57.523982+00	2026-10-02 16:13:57.523982+00	t	f
62	151100	TANAH DAN BANGUNAN	\N	4	61	f	f	f	2026-10-02 16:14:30.83271+00	2026-10-02 16:14:30.83271+00	t	f
63	151101	TANAH DAN BANGUNAN	\N	5	62	f	f	f	2026-10-02 16:14:45.086231+00	2026-10-02 16:14:45.086231+00	t	f
64	151102	AKUM TANAH DAN BANGUNAN (-)	\N	5	62	f	f	f	2026-10-02 16:15:19.801875+00	2026-10-02 16:15:19.801875+00	t	f
58	141101	PPKA ABA (-)	\N	5	57	f	f	f	2026-10-02 16:12:42.243351+00	2026-10-02 16:15:54.393961+00	t	f
65	151200	KENDARAAN	\N	4	61	f	f	f	2026-10-02 16:17:10.064836+00	2026-10-02 16:17:10.064836+00	t	f
66	151300	INVENTARIS	\N	4	61	f	f	f	2026-10-02 16:17:26.001683+00	2026-10-02 16:17:26.001683+00	t	f
67	151201	KENDARAAN MOBIL	\N	5	65	f	f	f	2026-10-02 16:17:38.844118+00	2026-10-02 16:17:38.844118+00	t	f
69	151203	KENDARAAN MOTOR	\N	5	65	f	f	f	2026-10-02 16:18:25.021632+00	2026-10-02 16:18:25.021632+00	t	f
70	151204	AKUM KENDARAAN MOTOR (-)	\N	5	65	f	f	f	2026-10-02 16:18:44.245669+00	2026-10-02 16:18:44.245669+00	t	f
68	151202	AKUM KENDARAAN MOBIL (-)	\N	5	65	f	f	f	2026-10-02 16:18:05.065494+00	2026-10-02 16:18:51.327194+00	t	f
71	151301	INVENTARIS	\N	5	66	f	f	f	2026-10-02 16:19:03.622386+00	2026-10-02 16:19:03.622386+00	t	f
72	151302	AKUM INVENTARIS (-)	\N	5	66	f	f	f	2026-10-02 16:19:24.989393+00	2026-10-02 16:19:24.989393+00	t	f
73	152000	INVENTARIS TIDAK BERWUJUD	\N	3	60	f	f	f	2026-10-02 16:20:06.212011+00	2026-10-02 16:20:06.212011+00	t	f
74	152100	INVENTARIS TIDAK BERWUJUD	\N	4	73	f	f	f	2026-10-02 16:20:16.658945+00	2026-10-02 16:20:16.658945+00	t	f
21	191000	BIAYA DIBAYAR DIMUKA	Header L3 uji Module 6.1	3	20	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:22:22.948827+00	t	f
22	191100	BIAYA DIBAYAR DIMUKA	Header L4 uji Module 6.1	4	21	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:22:38.790163+00	t	f
23	191101	BDD ASURANSI GEDUNG	Leaf L5 — pengganti 110901	5	22	f	f	t	2026-09-30 11:38:44.375777+00	2026-10-02 16:22:52.054922+00	t	f
77	191102	BDD ASURANSI KENDARAAN	\N	5	22	f	f	f	2026-10-02 16:23:06.644521+00	2026-10-02 16:23:06.644521+00	t	f
25	211000	TITIPAN NASABAH	Header L3 uji Module 6.1	3	24	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:25:10.268786+00	t	f
26	211100	TITIPAN NASABAH HDR	Header L4 uji Module 6.1	4	25	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:25:14.610922+00	t	f
27	211101	TITIPAN NASABAH	Leaf L5 — pengganti 210101	5	26	f	f	t	2026-09-30 11:38:44.375777+00	2026-10-02 16:25:29.353981+00	t	f
87	221102	PAJAK PASAL 23	\N	5	85	f	f	f	2026-10-02 16:26:46.155072+00	2026-10-02 16:26:46.155072+00	t	f
28	410000	PENDAPATAN OPERASIONAL	Header L2 uji Module 6.1	2	4	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:40:32.912736+00	t	f
59	141102	PPKA KREDIT (-)	\N	5	57	f	f	t	2026-10-02 16:12:52.797657+00	2026-10-02 17:43:51.50808+00	t	f
29	411000	PENDAPATAN BUNGA	Header L3 uji Module 6.1	3	28	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:40:44.378394+00	t	f
35	511101	BEBAN GAJI POKOK	Leaf L5 — pengganti 510901	5	34	f	f	t	2026-09-30 11:38:44.375777+00	2026-10-02 16:56:52.678516+00	t	f
30	411100	PENDAPATAN BUNGA KREDIT	Header L4 uji Module 6.1	4	29	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:41:42.577634+00	t	f
31	411101	PENDAPATAN BUNGA KREDIT MOTOR	Leaf L5 — pengganti 410901	5	30	f	f	t	2026-09-30 11:38:44.375777+00	2026-10-02 16:43:30.334822+00	t	f
33	511000	BEBAN GAJI	Header L3 uji Module 6.1	3	32	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:55:22.088866+00	t	f
34	511100	BEBAN GAJI	Header L4 uji Module 6.1	4	33	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:55:32.813414+00	t	f
32	510000	BEBAN OPERASIONAL	Header L2 uji Module 6.1	2	5	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:55:41.500839+00	t	f
53	131301	BIAYA TRANSAKSI AMOR	\N	5	52	f	t	t	2026-10-02 16:09:59.937609+00	2026-10-02 17:39:50.980882+00	t	f
75	152101	INVENTARIS TIDAK BERWUJUD	\N	5	74	f	f	f	2026-10-02 16:20:25.477771+00	2026-10-02 16:20:25.477771+00	t	f
20	190000	ASET LAIN LAIN	Header L2 uji Module 6.1	2	1	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:21:26.767551+00	t	f
79	192100	PERSEDIAAN	\N	4	78	f	f	f	2026-10-02 16:23:41.119666+00	2026-10-02 16:23:41.119666+00	t	f
81	192102	HELM	\N	5	79	f	f	f	2026-10-02 16:24:03.85663+00	2026-10-02 16:24:03.85663+00	t	f
89	222000	TITIPAN ASURANSI	\N	3	83	f	f	f	2026-10-02 16:27:40.554292+00	2026-10-02 16:27:40.554293+00	t	f
90	222100	TITIPAN ASURANSI	\N	4	89	f	f	f	2026-10-02 16:27:49.412465+00	2026-10-02 16:27:49.412465+00	t	f
93	230000	TITIPAN LAINNYA	\N	2	2	f	f	f	2026-10-02 16:29:23.001639+00	2026-10-02 16:29:23.001639+00	t	f
94	231000	TITIPAN LAINNYA	\N	3	93	f	f	f	2026-10-02 16:29:55.613343+00	2026-10-02 16:29:55.613343+00	t	f
96	231101	UTANG PAJAK	\N	5	95	f	f	f	2026-10-02 16:30:09.01713+00	2026-10-02 16:30:09.01713+00	t	f
99	311000	MODAL	\N	3	98	f	f	f	2026-10-02 16:30:53.396567+00	2026-10-02 16:31:46.225249+00	t	f
102	311102	MODAL TUAN B	\N	5	100	f	f	f	2026-10-02 16:32:17.476919+00	2026-10-02 16:32:17.476919+00	t	f
104	311201	MODAL YG BLM DISETOR TUAN A (-)	\N	5	103	f	f	f	2026-10-02 16:32:48.179833+00	2026-10-02 16:32:48.179833+00	t	f
97	231102	TDP	\N	5	95	f	f	t	2026-10-02 16:30:16.79323+00	2026-10-02 17:39:50.981724+00	t	f
92	222102	TITIPAN ASURANSI UMUM	\N	5	90	f	f	t	2026-10-02 16:28:19.305029+00	2026-10-02 17:42:10.825224+00	t	f
76	152102	AKUM INVENTARIS TIDAK BERWUJUD (-)	\N	5	74	f	f	f	2026-10-02 16:20:34.676621+00	2026-10-02 16:20:44.979263+00	t	f
78	192000	PERSEDIAAN	\N	3	20	f	f	f	2026-10-02 16:23:31.487256+00	2026-10-02 16:23:31.487256+00	t	f
82	192103	JAKET	\N	5	79	f	f	f	2026-10-02 16:24:12.906857+00	2026-10-02 16:24:12.906857+00	t	f
24	210000	TITIPAN NASABAH	Header L2 uji Module 6.1	2	2	f	f	f	2026-09-30 11:38:44.375777+00	2026-10-02 16:25:03.811333+00	t	f
84	221000	TITPAN PAJAK	\N	3	83	f	f	f	2026-10-02 16:26:11.993031+00	2026-10-02 16:26:11.993031+00	t	f
88	221103	PAJAK PASAL 25	\N	5	85	f	f	f	2026-10-02 16:26:58.395495+00	2026-10-02 16:26:58.395495+00	t	f
101	311101	MODAL TUAN A	\N	5	100	f	f	f	2026-10-02 16:32:03.118312+00	2026-10-02 16:32:03.118312+00	t	f
103	311200	MODAL YG BLM DISETOR	\N	4	99	f	f	f	2026-10-02 16:32:32.693583+00	2026-10-02 16:32:32.693583+00	t	f
83	220000	TITIPAN SEGERA	\N	2	2	f	f	f	2026-10-02 16:25:56.80593+00	2026-10-02 16:25:56.80593+00	t	f
85	221100	TITIPAN PAJAK	\N	4	84	f	f	f	2026-10-02 16:26:20.240432+00	2026-10-02 16:26:20.240432+00	t	f
86	221101	PAJAK PASAL 21	\N	5	85	f	f	f	2026-10-02 16:26:29.161802+00	2026-10-02 16:26:29.161802+00	t	f
105	311202	MODAL YG BLM DISETOR TUAN B (-)	\N	5	103	f	f	f	2026-10-02 16:33:02.288599+00	2026-10-02 16:33:02.28861+00	t	f
91	222101	TITIPAN ASURANSI JIWA	\N	5	90	f	f	t	2026-10-02 16:28:04.762132+00	2026-10-02 17:41:48.121631+00	t	f
80	192101	MATERAI	\N	5	79	f	f	t	2026-10-02 16:23:48.538965+00	2026-10-02 17:42:32.075745+00	t	f
95	231100	TITIPAN LAINNYA	\N	4	94	f	f	f	2026-10-02 16:30:01.856377+00	2026-10-02 16:30:01.856377+00	t	f
100	311100	MODAL DASAR	\N	4	99	f	f	f	2026-10-02 16:31:01.140793+00	2026-10-02 16:31:01.140793+00	t	f
98	310000	MODAL	\N	2	3	f	f	f	2026-10-02 16:30:41.583874+00	2026-10-02 16:31:27.604497+00	t	f
50	131200	PROVIS (AMOR)	\N	4	40	f	t	f	2026-10-02 05:40:18.853215+00	2026-10-02 16:35:05.293715+00	t	f
52	131300	BIAYA TRANSAKSI AMOR	\N	4	40	f	t	f	2026-10-02 16:09:44.133442+00	2026-10-02 16:35:10.79956+00	t	f
155	515101	BEBAN LISTRIK	\N	5	154	f	f	f	2026-10-02 17:04:54.212324+00	2026-10-02 17:04:54.212324+00	t	f
109	320000	LABA RUGI	\N	2	3	f	f	f	2026-10-02 16:38:31.113676+00	2026-10-02 16:38:31.113676+00	t	f
110	321000	LABA RUGI	\N	3	109	f	f	f	2026-10-02 16:38:36.425765+00	2026-10-02 16:38:36.425765+00	t	f
111	321100	LABA RUGI TAHUN LALU	\N	4	110	f	f	f	2026-10-02 16:38:57.510439+00	2026-10-02 16:38:57.510439+00	t	f
112	321101	LABA RUGI TAHUN LALU	\N	5	111	f	f	f	2026-10-02 16:39:08.727581+00	2026-10-02 16:39:08.727581+00	t	f
113	321200	LABA RUGI TAHUN BERJALAN	\N	4	110	f	f	f	2026-10-02 16:39:21.466393+00	2026-10-02 16:39:21.466393+00	t	f
114	321201	LABA RUGI TAHUN BERJALAN	\N	5	113	f	f	f	2026-10-02 16:39:35.135643+00	2026-10-02 16:39:48.567967+00	t	t
115	411200	PENDAPATAN BUNGA ABA	\N	4	29	f	f	f	2026-10-02 16:41:58.657557+00	2026-10-02 16:41:58.657557+00	t	f
116	411201	PENDAPATAN BUNGA GIRO	\N	5	115	f	f	f	2026-10-02 16:42:22.900337+00	2026-10-02 16:42:53.33511+00	t	f
117	411202	PENDAPATAN BUNGA TABUNGAN	\N	5	115	f	f	f	2026-10-02 16:43:10.947849+00	2026-10-02 16:43:10.947849+00	t	f
118	411203	PENDAPATAN BUNGA DEPOSITO	\N	5	115	f	f	f	2026-10-02 16:43:48.706325+00	2026-10-02 16:43:48.706325+00	t	f
119	411300	PENDAPATAN PROVISI	\N	4	29	f	f	f	2026-10-02 16:44:25.581183+00	2026-10-02 16:44:25.581183+00	t	f
122	411400	PENDAPATAN BIAYA TRANSAKSI	\N	4	29	f	f	f	2026-10-02 16:45:33.93116+00	2026-10-02 16:45:33.93116+00	t	f
124	412000	PENDAPATAN LAINNYA	\N	3	28	f	f	f	2026-10-02 16:46:15.765686+00	2026-10-02 16:46:15.765686+00	t	f
125	412100	PENDAPATAN LAINNYA	\N	4	124	f	f	f	2026-10-02 16:46:30.938785+00	2026-10-02 16:46:30.938785+00	t	f
128	412103	PENDAPATAN ADMINISTRASI	\N	5	125	f	f	f	2026-10-02 16:47:28.974544+00	2026-10-02 16:47:28.974544+00	t	f
131	420000	PENDAPATAN NON OPERASIONAL	\N	2	4	f	f	f	2026-10-02 16:48:38.368837+00	2026-10-02 16:48:38.368837+00	t	f
132	421000	PENDAPATAN NON OPERASIONAL	\N	3	131	f	f	f	2026-10-02 16:48:57.362568+00	2026-10-02 16:48:57.362568+00	t	f
133	421100	PENDAPATAN NON OPERASIONAL	\N	4	132	f	f	f	2026-10-02 16:49:02.373987+00	2026-10-02 16:49:02.373988+00	t	f
136	412105	PENDAPATAN LAINNYA	\N	5	125	f	f	f	2026-10-02 16:52:07.345238+00	2026-10-02 16:52:07.345238+00	t	f
137	421101	PENDAPATAN NON OPERASIONAL LAINNYA	\N	5	133	f	f	f	2026-10-02 16:54:49.945394+00	2026-10-02 16:54:49.945394+00	t	f
138	520000	BEBAN NON OPERASIONAL	\N	2	5	f	f	f	2026-10-02 16:56:02.335261+00	2026-10-02 16:56:02.335261+00	t	f
139	511102	BEBAN TUNJANGAN	\N	5	34	f	f	f	2026-10-02 16:57:06.803513+00	2026-10-02 16:57:06.803514+00	t	f
140	512000	BEBAN PENYUSUTAN	\N	3	32	f	f	f	2026-10-02 16:57:35.50365+00	2026-10-02 16:57:35.50365+00	t	f
141	512100	BEBAN PENYUSUTANASET TETAP DAN INVENTARIS	\N	4	140	f	f	f	2026-10-02 16:58:02.373671+00	2026-10-02 16:58:24.640925+00	t	f
142	512101	BEBAN PENYUSUTAN GEDUNG	\N	5	141	f	f	f	2026-10-02 16:58:45.48687+00	2026-10-02 16:58:45.48687+00	t	f
143	512102	BEBAN PENYUSUTAN KENDARAAN	\N	5	141	f	f	f	2026-10-02 16:59:17.523865+00	2026-10-02 16:59:17.523865+00	t	f
144	512103	BEBAN PENYUSUTAN INVENTARIS	\N	5	141	f	f	f	2026-10-02 16:59:28.758264+00	2026-10-02 16:59:28.758264+00	t	f
145	512200	BEBAN PENYUSUTAN INVENTARIS TIDAK BERWUJUD	\N	4	140	f	f	f	2026-10-02 17:00:03.319839+00	2026-10-02 17:00:03.319839+00	t	f
146	512201	BEBAN PENYUSUTAN INVENTARIS TIDAK BERWUJUD	\N	5	145	f	f	f	2026-10-02 17:00:14.450126+00	2026-10-02 17:00:14.450126+00	t	f
147	513000	BEBAN PPKA	\N	3	32	f	f	f	2026-10-02 17:00:42.421313+00	2026-10-02 17:00:42.421313+00	t	f
148	513100	BEBAN PPKA	\N	4	147	f	f	f	2026-10-02 17:00:49.866681+00	2026-10-02 17:00:49.866681+00	t	f
150	514000	BEBAN DIBAYAR DIMUKA	\N	3	32	f	f	f	2026-10-02 17:01:36.645118+00	2026-10-02 17:01:36.645118+00	t	f
151	514100	BEBAN DIBAYAR DIMUKA ASURANSI	\N	4	150	f	f	f	2026-10-02 17:03:04.515221+00	2026-10-02 17:03:04.515221+00	t	f
152	514101	BEBAN DIBAYAR DIMUKA ASURANSI	\N	5	151	f	f	f	2026-10-02 17:03:14.285182+00	2026-10-02 17:03:14.285182+00	t	f
153	515000	BEBAN BARANG DAN JASA	\N	3	32	f	f	f	2026-10-02 17:04:28.973715+00	2026-10-02 17:04:28.973715+00	t	f
154	515100	BEBAN BARANG DAN JASA	\N	4	153	f	f	f	2026-10-02 17:04:43.61425+00	2026-10-02 17:04:43.61425+00	t	f
156	515102	BEBAN PDAM	\N	5	154	f	f	f	2026-10-02 17:05:04.990008+00	2026-10-02 17:05:04.990009+00	t	f
157	515103	BEBAN ADMIN BANK	\N	5	154	f	f	f	2026-10-02 17:05:19.594358+00	2026-10-02 17:05:19.594358+00	t	f
159	515105	BEBAN LAINNYA	\N	5	154	f	f	f	2026-10-02 17:06:00.737565+00	2026-10-02 17:06:00.737566+00	t	f
160	521000	BEBAN NON OPERASIONAL	\N	3	138	f	f	f	2026-10-02 17:06:09.993093+00	2026-10-02 17:06:09.993093+00	t	f
161	521100	BEBAN NON OPERASIONAL	\N	4	160	f	f	f	2026-10-02 17:06:15.007872+00	2026-10-02 17:06:15.007873+00	t	f
162	521101	BEBAN NON OPERASIONAL SUMBANGAN	\N	5	161	f	f	f	2026-10-02 17:06:33.630413+00	2026-10-02 17:06:33.630414+00	t	f
163	521102	BEBAN NON OPERASIONAL LAINNYA	\N	5	161	f	f	f	2026-10-02 17:06:41.191916+00	2026-10-02 17:06:41.191916+00	t	f
164	516000	TAKSIRAN PAJAK PENGHASILAN	\N	3	32	f	f	f	2026-10-02 17:07:15.636426+00	2026-10-02 17:07:15.636427+00	t	f
165	516100	TAKSIRAN PAJAK PENGHASILAN	\N	4	164	f	f	f	2026-10-02 17:07:24.023242+00	2026-10-02 17:07:24.023242+00	t	f
166	516101	TAKSIRAN PAJAK PENGHASILAN	\N	5	165	f	f	f	2026-10-02 17:07:28.998814+00	2026-10-02 17:07:28.998814+00	t	f
126	412101	PENDAPATAN DENDA	\N	5	125	f	f	t	2026-10-02 16:46:40.362606+00	2026-10-02 17:13:05.724598+00	t	f
51	131201	PROVISI AMOR	\N	5	50	f	t	t	2026-10-02 05:41:34.63014+00	2026-10-02 17:14:50.920832+00	t	f
120	411301	PENDAPATAN PROVISI AMOR	\N	5	119	f	f	t	2026-10-02 16:44:38.601322+00	2026-10-02 17:14:50.921488+00	t	f
123	411401	PENDAPATAN BIAYA TRANSAKSI AMOR	\N	5	122	f	f	t	2026-10-02 16:45:42.589717+00	2026-10-02 17:15:54.632006+00	t	f
121	411302	PENDAPATAN PROVISI NON AMOR	\N	5	119	f	f	t	2026-10-02 16:44:54.023716+00	2026-10-02 17:36:45.314772+00	t	f
167	231103	TITIPAN LAINNYA	\N	5	95	f	f	f	2026-10-02 17:37:53.774586+00	2026-10-02 17:37:53.774586+00	t	f
158	515104	BEBAN KOMISI	\N	5	154	f	f	t	2026-10-02 17:05:41.232469+00	2026-10-02 17:39:50.981801+00	t	f
127	412102	PENDAPATAN PENALTY	\N	5	125	f	f	t	2026-10-02 16:46:56.900853+00	2026-10-02 17:43:15.714209+00	t	f
149	513101	BEBAN PPKA	\N	5	148	f	f	t	2026-10-02 17:00:54.69168+00	2026-10-02 17:43:51.509407+00	t	f
129	412104	PEMULIHAN PPKA	\N	5	125	f	f	t	2026-10-02 16:47:53.450135+00	2026-10-02 17:43:51.509568+00	t	f
\.


--
-- Data for Name: coa_warna_settings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.coa_warna_settings (root_kode, level, color_hex, updated_at) FROM stdin;
100000	1	#0B3D91	2026-10-02 17:59:39.477051+00
100000	2	#1A56B0	2026-10-02 17:59:39.477051+00
100000	3	#2B6CB0	2026-10-02 17:59:39.477051+00
100000	4	#3B82C4	2026-10-02 17:59:39.477051+00
100000	5	#60A5D8	2026-10-02 17:59:39.477051+00
200000	1	#9A3412	2026-10-02 17:59:39.477051+00
200000	2	#C2410C	2026-10-02 17:59:39.477051+00
200000	3	#EA580C	2026-10-02 17:59:39.477051+00
200000	4	#F97316	2026-10-02 17:59:39.477051+00
200000	5	#FB923C	2026-10-02 17:59:39.477051+00
300000	1	#14532D	2026-10-02 17:59:39.477051+00
300000	2	#166534	2026-10-02 17:59:39.477051+00
300000	3	#15803D	2026-10-02 17:59:39.477051+00
300000	4	#16A34A	2026-10-02 17:59:39.477051+00
300000	5	#4ADE80	2026-10-02 17:59:39.477051+00
400000	1	#0E7490	2026-10-02 17:59:39.477051+00
400000	2	#0891B2	2026-10-02 17:59:39.477051+00
400000	3	#06B6D4	2026-10-02 17:59:39.477051+00
400000	4	#22D3EE	2026-10-02 17:59:39.477051+00
400000	5	#67E8F9	2026-10-02 17:59:39.477051+00
500000	1	#9F1239	2026-10-02 17:59:39.477051+00
500000	2	#BE123C	2026-10-02 17:59:39.477051+00
500000	3	#E11D48	2026-10-02 17:59:39.477051+00
500000	4	#F43F5E	2026-10-02 17:59:39.477051+00
500000	5	#FB7185	2026-10-02 17:59:39.477051+00
\.


--
-- Data for Name: contract_balances; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.contract_balances (loan_contract_id, saldo_titipan, saldo_berjalan, thresh_denda_pct, mode_denda, created_at, updated_at) FROM stdin;
1	169500000.00	120000000.00	0.5000	SISA_PB	2026-10-02 06:35:48.411249+00	2026-10-02 06:42:44.788835+00
\.


--
-- Data for Name: dashboard_chat_messages; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.dashboard_chat_messages (id, user_id, body, created_at, deleted_at) FROM stdin;
1	5	hi	2026-10-02 17:10:51.666114+00	\N
2	1	ini alfredo	2026-10-02 17:11:11.047014+00	\N
3	5	mau pelunasan	2026-10-02 17:11:21.160772+00	\N
\.


--
-- Data for Name: debitur; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.debitur (id, cif, jenis_nasabah, nik, nomor_kk, nama_lengkap, nama_panggilan, tempat_lahir, tanggal_lahir, jenis_kelamin, status_perkawinan, kewarganegaraan, nama_gadis_ibu_kandung, agama, pendidikan_terakhir, npwp_pribadi, email, nomor_handphone, ktp_provinsi_id, ktp_kabkota_id, ktp_kecamatan_id, ktp_kelurahan_id, ktp_kode_pos, ktp_rt, ktp_rw, ktp_alamat_lengkap, domisili_berbeda_ktp, dom_provinsi_id, dom_kabkota_id, dom_kecamatan_id, dom_kelurahan_id, dom_kode_pos, dom_rt, dom_rw, dom_alamat_lengkap, status_kepemilikan_rumah, lama_tinggal_tahun, lama_tinggal_bulan, telepon_rumah, status_pekerjaan, nama_perusahaan, bidang_usaha, jabatan, tanggal_masuk_kerja, status_kepegawaian, telepon_kantor, npwp_perusahaan, alamat_kantor, penghasilan_pokok, tunjangan_tetap, tunjangan_tidak_tetap, penghasilan_lainnya, biaya_rumah_tangga, cicilan_kredit_lain, biaya_pendidikan, biaya_lainnya, foto_nasabah_path, foto_ktp_path, foto_npwp_path, aktif, created_at, updated_at, status) FROM stdin;
1	00001	PERORANGAN	2209170000000000	\N	dermanto	\N	\N	\N	\N	\N	WNI	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	f	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	\N	t	2026-10-02 06:13:07.981552+00	2026-10-02 06:13:13.070966+00	COMPLETE
\.


--
-- Data for Name: debitur_cif_seq; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.debitur_cif_seq (id, next_value) FROM stdin;
1	2
\.


--
-- Data for Name: debitur_kontak_darurat; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.debitur_kontak_darurat (id, debitur_id, nama, hubungan, nomor_hp, urutan) FROM stdin;
\.


--
-- Data for Name: eod_ppka_stub_journals; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.eod_ppka_stub_journals (id, eod_run_id, business_date, loan_contract_id, kol_saat_itu, baki_debet, ppka_pct, sigma_taksasi, target_ppka, saldo_sebelum, delta, jenis, coa_debet_id, coa_kredit_id, created_at) FROM stdin;
\.


--
-- Data for Name: eod_runs; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.eod_runs (id, business_date, status, started_at, finished_at, triggered_by_user_id, error_message, steps_summary) FROM stdin;
\.


--
-- Data for Name: flyway_schema_history; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) FROM stdin;
1	1	baseline app meta	SQL	V1__baseline_app_meta.sql	355286497	motokredit	2026-09-30 18:38:43.231304	12	t
2	2	users and seed sa	SQL	V2__users_and_seed_sa.sql	849554588	motokredit	2026-09-30 18:38:43.267794	17	t
3	3	user menus	SQL	V3__user_menus.sql	-1780933015	motokredit	2026-09-30 18:38:43.303829	22	t
4	4	user hak and limits	SQL	V4__user_hak_and_limits.sql	-260462244	motokredit	2026-09-30 18:38:43.34175	22	t
5	5	penomoran	SQL	V5__penomoran.sql	-1348486926	motokredit	2026-09-30 18:38:43.379577	9	t
6	6	master pusat produk bank kas	SQL	V6__master_pusat_produk_bank_kas.sql	-494190771	motokredit	2026-09-30 18:38:43.402162	42	t
7	7	master parameter	SQL	V7__master_parameter.sql	-906163777	motokredit	2026-09-30 18:38:43.459409	41	t
8	8	chart of accounts	SQL	V8__chart_of_accounts.sql	608478277	motokredit	2026-09-30 18:38:43.518136	22	t
9	9	debitur nasabah	SQL	V9__debitur_nasabah.sql	496694931	motokredit	2026-09-30 18:38:43.556967	61	t
10	10	wilayah sample seed	SQL	V10__wilayah_sample_seed.sql	472014404	motokredit	2026-09-30 18:38:43.635746	9	t
11	11	seed dummy produk	SQL	V11__seed_dummy_produk.sql	-1672276950	motokredit	2026-09-30 18:38:43.660237	6	t
12	12	loan contracts	SQL	V12__loan_contracts.sql	-373243505	motokredit	2026-09-30 18:38:43.680372	40	t
13	13	loan contract biaya stub	SQL	V13__loan_contract_biaya_stub.sql	1751446527	motokredit	2026-09-30 18:38:43.736222	14	t
14	14	master kredit ppka and dropping gate	SQL	V14__master_kredit_ppka_and_dropping_gate.sql	-1761752470	motokredit	2026-09-30 18:38:43.765164	15	t
15	15	otorisasi requests	SQL	V15__otorisasi_requests.sql	-972887077	motokredit	2026-09-30 18:38:43.797493	45	t
16	16	loan last otor keterangan	SQL	V16__loan_last_otor_keterangan.sql	1876912912	motokredit	2026-09-30 18:38:43.859758	8	t
17	17	dropping aktivasi setuju	SQL	V17__dropping_aktivasi_setuju.sql	-1872374797	motokredit	2026-09-30 18:38:43.887221	62	t
18	18	agunan	SQL	V18__agunan.sql	-1779971548	motokredit	2026-09-30 18:38:43.967111	25	t
19	19	teller setoran and master teller	SQL	V19__teller_setoran_and_master_teller.sql	1256795067	motokredit	2026-09-30 18:38:44.006191	44	t
20	20	teller deposit reversals	SQL	V20__teller_deposit_reversals.sql	-2106411642	motokredit	2026-09-30 18:38:44.064934	41	t
21	21	teller early payoffs	SQL	V21__teller_early_payoffs.sql	218066563	motokredit	2026-09-30 18:38:44.123138	35	t
22	22	system business date and eod	SQL	V22__system_business_date_and_eod.sql	-1267347414	motokredit	2026-09-30 18:38:44.171642	28	t
23	23	auto debet sisa and allocations	SQL	V23__auto_debet_sisa_and_allocations.sql	-1907137106	motokredit	2026-09-30 18:38:44.212734	27	t
24	24	loan fee amort states	SQL	V24__loan_fee_amort_states.sql	188121448	motokredit	2026-09-30 18:38:44.254005	36	t
25	25	eod ppka and installment snapshots	SQL	V25__eod_ppka_and_installment_snapshots.sql	-1341257847	motokredit	2026-09-30 18:38:44.30332	35	t
26	26	drop collection ptp menu	SQL	V26__drop_collection_ptp_menu.sql	-1967739281	motokredit	2026-09-30 18:38:44.350951	3	t
27	27	coa smoke to level5	SQL	V27__coa_smoke_to_level5.sql	1912168172	motokredit	2026-09-30 18:38:44.367231	47	t
28	28	master kredit jenis biaya	SQL	V28__master_kredit_jenis_biaya.sql	-61886384	motokredit	2026-09-30 18:38:44.429913	17	t
29	29	journal and gl	SQL	V29__journal_and_gl.sql	-1903392151	motokredit	2026-09-30 18:38:44.45793	40	t
30	30	setting hak menu	SQL	V30__setting_hak_menu.sql	-441031831	motokredit	2026-09-30 18:38:44.511242	3	t
31	31	master menu split drop pusat bank kas	SQL	V31__master_menu_split_drop_pusat_bank_kas.sql	-1722326132	motokredit	2026-09-30 18:38:44.528249	9	t
32	32	user profile fields	SQL	V32__user_profile_fields.sql	711348626	motokredit	2026-09-30 18:38:44.552139	28	t
33	33	coa is aktif	SQL	V33__coa_is_aktif.sql	-713260641	motokredit	2026-09-30 18:38:44.592123	9	t
34	34	master menu regroup	SQL	V34__master_menu_regroup.sql	-906449191	motokredit	2026-09-30 18:38:44.614451	6	t
35	35	product coa and teller remap	SQL	V35__product_coa_and_teller_remap.sql	853668172	motokredit	2026-09-30 18:38:44.63327	27	t
36	36	master kredit jenis biaya aktif	SQL	V36__master_kredit_jenis_biaya_aktif.sql	1674959147	motokredit	2026-09-30 18:38:44.674975	9	t
37	37	ppka coa to kolektibilitas	SQL	V37__ppka_coa_to_kolektibilitas.sql	924883244	motokredit	2026-09-30 18:38:44.696168	6	t
38	38	master teller biaya mappings	SQL	V38__master_teller_biaya_mappings.sql	-702399370	motokredit	2026-09-30 18:38:44.714605	5	t
39	39	master teller restructure	SQL	V39__master_teller_restructure.sql	408684448	motokredit	2026-09-30 18:55:59.722255	47	t
40	40	user limits split	SQL	V40__user_limits_split.sql	-1540766541	motokredit	2026-09-30 18:55:59.810636	8	t
41	41	master teller kas teller	SQL	V41__master_teller_kas_teller.sql	-888648645	motokredit	2026-09-30 18:55:59.83492	9	t
42	42	teller setoran metode non tunai	SQL	V42__teller_setoran_metode_non_tunai.sql	-591987030	motokredit	2026-09-30 18:55:59.859748	7	t
43	43	teller withdrawals	SQL	V43__teller_withdrawals.sql	1249578227	motokredit	2026-09-30 18:55:59.880721	26	t
44	44	teller transfers	SQL	V44__teller_transfers.sql	629092577	motokredit	2026-09-30 18:55:59.922198	28	t
45	45	teller incomes	SQL	V45__teller_incomes.sql	1635971692	motokredit	2026-09-30 18:55:59.963996	23	t
46	46	teller expenses	SQL	V46__teller_expenses.sql	985320001	motokredit	2026-09-30 18:56:00.001845	24	t
47	47	teller kas kasanah	SQL	V47__teller_kas_kasanah.sql	1260345901	motokredit	2026-09-30 18:56:00.04649	24	t
48	48	teller txn kode and unified reversal	SQL	V48__teller_txn_kode_and_unified_reversal.sql	1199567699	motokredit	2026-09-30 18:56:00.086397	94	t
49	49	debitur status draft	SQL	V49__debitur_status_draft.sql	1098344503	motokredit	2026-09-30 18:56:00.195554	12	t
50	50	otorisasi menu split	SQL	V50__otorisasi_menu_split.sql	-1175251640	motokredit	2026-09-30 18:56:00.220953	7	t
51	51	agunan status draft	SQL	V51__agunan_status_draft.sql	-33227784	motokredit	2026-09-30 18:56:00.241368	7	t
52	52	teller ledger lokal	SQL	V52__teller_ledger_lokal.sql	-1256706181	motokredit	2026-09-30 18:56:00.260718	34	t
53	53	rename teller codes to transaksi	SQL	V53__rename_teller_codes_to_transaksi.sql	-1657752886	motokredit	2026-09-30 18:56:00.309037	37	t
54	54	rename teller tables to transaksi	SQL	V54__rename_teller_tables_to_transaksi.sql	-1917745167	motokredit	2026-09-30 18:56:00.362474	142	t
55	55	pelaporan and eod menus	SQL	V55__pelaporan_and_eod_menus.sql	-1183631575	motokredit	2026-10-01 12:53:08.041689	35	t
56	56	master transaksi shared non tunai	SQL	V56__master_transaksi_shared_non_tunai.sql	-25427576	motokredit	2026-10-01 12:53:08.106165	16	t
57	57	rename laporan transaksi teller menu	SQL	V57__rename_laporan_transaksi_teller_menu.sql	824235513	motokredit	2026-10-02 07:53:43.300295	19	t
58	58	system day status sod	SQL	V58__system_day_status_sod.sql	-2005956920	motokredit	2026-10-02 07:53:43.34689	14	t
59	59	activation stub jenis loan disbursed	SQL	V59__activation_stub_jenis_loan_disbursed.sql	2090072810	motokredit	2026-10-02 07:53:43.374232	9	t
60	60	coa is coa laba rugi	SQL	V60__coa_is_coa_laba_rugi.sql	-1339857113	motokredit	2026-10-02 08:28:13.974311	22	t
61	61	auth password security foundation	SQL	V61__auth_password_security_foundation.sql	956566851	motokredit	2026-10-02 12:04:47.375524	51	t
62	62	audit log menus	SQL	V62__audit_log_menus.sql	1021967524	motokredit	2026-10-02 12:04:47.457191	13	t
63	63	user dashboard notes	SQL	V63__user_dashboard_notes.sql	1597461219	motokredit	2026-10-03 00:08:11.667247	24	t
64	64	dashboard chat messages	SQL	V64__dashboard_chat_messages.sql	2107869129	motokredit	2026-10-03 00:08:11.707925	8	t
65	65	rename root 300000 modal to ekuitas	SQL	V65__rename_root_300000_modal_to_ekuitas.sql	-1739453270	motokredit	2026-10-03 00:59:39.43476	16	t
66	66	coa warna settings	SQL	V66__coa_warna_settings.sql	70481029	motokredit	2026-10-03 00:59:39.472211	20	t
\.


--
-- Data for Name: gl_balances; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.gl_balances (coa_id, saldo_debet, saldo_kredit, updated_at) FROM stdin;
42	120000000.00	0.00	2026-10-02 06:35:48.430478+00
35	1200000.00	0.00	2026-10-02 06:35:48.443552+00
23	0.00	1200000.00	2026-10-02 06:35:48.445104+00
27	500000.00	170000000.00	2026-10-02 06:42:44.810372+00
19	10000000.00	0.00	2026-10-02 06:44:24.713652+00
38	50000000.00	10500000.00	2026-10-02 06:44:24.716016+00
\.


--
-- Data for Name: hari_masuk_override; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.hari_masuk_override (tanggal) FROM stdin;
\.


--
-- Data for Name: installment_eod_snapshots; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.installment_eod_snapshots (id, eod_run_id, business_date, loan_contract_id, installment_schedule_id, no_angsuran, tgl_jatuh_tempo, pokok, bunga, total, sisa_pokok, sisa_bunga, denda, hari_tunggak, hari_tunggak_libur, status, kol_saat_itu, created_at) FROM stdin;
\.


--
-- Data for Name: installment_schedules; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.installment_schedules (id, loan_contract_id, no_angsuran, tgl_jatuh_tempo, pokok, bunga, total, denda, hari_tunggak, hari_tunggak_libur, status, created_at, sisa_pokok, sisa_bunga) FROM stdin;
1	1	1	2026-11-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
2	1	2	2026-12-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
3	1	3	2027-01-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
4	1	4	2027-02-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
5	1	5	2027-03-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
6	1	6	2027-04-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
7	1	7	2027-05-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
8	1	8	2027-06-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
9	1	9	2027-07-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
10	1	10	2027-08-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
11	1	11	2027-09-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
12	1	12	2027-10-02	10000000.00	1000000.00	11000000.00	0.00	0	0	BEFOREDUE	2026-10-02 06:35:48.389133+00	10000000.00	1000000.00
\.


--
-- Data for Name: journal_entries; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.journal_entries (id, business_date, event_type, keterangan, source_type, source_id, loan_contract_id, eod_run_id, created_at, keterangan_teller, created_by_user_id) FROM stdin;
2	2026-09-30	LOAN_DISBURSED	Pencairan dropping plafon loan#1	LOAN_ACTIVATION	1	1	\N	2026-10-02 06:35:48.419252+00	\N	\N
3	2026-09-30	PPKA_FORM	PPKA awal KOL=1 loan#1	LOAN_ACTIVATION	2	1	\N	2026-10-02 06:35:48.439922+00	\N	\N
4	2026-09-30	TRANSAKSI_DEPOSIT	Setoran Tunai	TRANSAKSI_DEPOSIT	1	1	\N	2026-10-02 06:40:55.215105+00	tunai	5
5	2026-09-30	TRANSAKSI_WITHDRAWAL	Penarikan Tunai	TRANSAKSI_WITHDRAWAL	1	1	\N	2026-10-02 06:42:44.804103+00	tunai	5
6	2026-09-30	TRANSAKSI_INCOME	Pendapatan Non Tunai	TRANSAKSI_INCOME	1	\N	\N	2026-10-02 06:44:24.705084+00	pb	5
\.


--
-- Data for Name: journal_lines; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.journal_lines (id, journal_entry_id, line_no, coa_id, side, nominal) FROM stdin;
1	2	1	42	D	120000000.00
2	2	2	27	C	120000000.00
3	3	1	35	D	1200000.00
4	3	2	23	C	1200000.00
5	4	1	38	D	50000000.00
6	4	2	27	C	50000000.00
7	5	1	27	D	500000.00
8	5	2	38	C	500000.00
9	6	1	19	D	10000000.00
10	6	2	38	C	10000000.00
\.


--
-- Data for Name: jto_settings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.jto_settings (id, mode_jto, updated_at) FROM stdin;
1	WADAH_TUNGGAK_LIBUR	2026-10-02 17:48:21.005352+00
\.


--
-- Data for Name: kolektibilitas; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.kolektibilitas (kol, hari_min, hari_max, ppka_pct, urutan_pemotongan, updated_at) FROM stdin;
1	0	30	1.0000	P-B-D	2026-09-30 11:38:43.896222+00
2	31	90	5.0000	P-B-D	2026-09-30 11:38:43.896222+00
3	91	180	15.0000	P-B-D	2026-09-30 11:38:43.896222+00
4	181	360	50.0000	P-B-D	2026-09-30 11:38:43.896222+00
5	361	\N	100.0000	P-B-D	2026-09-30 11:38:43.896222+00
\.


--
-- Data for Name: kolektibilitas_ppka_coa; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.kolektibilitas_ppka_coa (id, coa_aset_pencadangan_id, coa_beban_pencadangan_id, coa_pendapatan_pemulihan_id, updated_at) FROM stdin;
1	59	149	129	2026-10-02 17:43:51.507732+00
\.


--
-- Data for Name: libur_fix; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.libur_fix (day_of_week) FROM stdin;
6
7
\.


--
-- Data for Name: libur_tambahan; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.libur_tambahan (tanggal) FROM stdin;
\.


--
-- Data for Name: loan_contract_biaya; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.loan_contract_biaya (id, loan_contract_id, nama, nominal, urutan, created_at, master_kredit_jenis_biaya_id) FROM stdin;
\.


--
-- Data for Name: loan_contracts; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.loan_contracts (id, no_referensi_internal, debtor_id, product_id, status, metode_bunga, tujuan_penggunaan, harga_kendaraan, uang_muka, plafon, tenor_bulan, suku_bunga_flat, tanggal_pengajuan, target_pencairan, tanggal_mulai, keterangan, nomor_kontrak, nomor_rekening_kredit, created_at, updated_at, last_otor_keterangan, kol_saat_ini, saldo_ppka_tercatat) FROM stdin;
1	REF/2026/00001	1	1	ACTIVE	FLAT	Refinancing	140000000.00	20000000.00	120000000.00	12	10.0000	2026-10-02	2026-10-02	2026-11-02	\N	0001/BAS/KRD/2026	000001	2026-10-02 06:15:34.741589+00	2026-10-02 06:35:48.452687+00	\N	1	1200000.00
\.


--
-- Data for Name: loan_fee_amort_states; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.loan_fee_amort_states (id, loan_contract_id, loan_contract_biaya_id, nama_biaya, nominal_awal, tenor, jumlah_step_sudah, sisa_belum_diamor, baris_jto_terakhir_amor, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: loan_fee_amort_steps; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.loan_fee_amort_steps (id, eod_run_id, business_date, loan_contract_id, loan_fee_amort_state_id, loan_contract_biaya_id, no_angsuran, step_nominal, sisa_sebelum, sisa_sesudah, jenis, created_at) FROM stdin;
\.


--
-- Data for Name: loan_ref_seq; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.loan_ref_seq (id, next_value) FROM stdin;
1	2
\.


--
-- Data for Name: master_kredit_jenis_biaya; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.master_kredit_jenis_biaya (id, nama, pair1_coa_debit_id, pair1_coa_credit_id, pair2_coa_debit_id, pair2_coa_credit_id, used_flag, created_at, updated_at, is_aktif) FROM stdin;
1	PROVISI AMOR	27	51	51	120	f	2026-10-02 17:14:50.886962+00	2026-10-02 17:35:12.37022+00	t
2	PROVISI NON AMOR	27	121	\N	\N	f	2026-10-02 17:36:45.302+00	2026-10-02 17:36:45.302+00	t
3	BIAYA TRANSAKSI AMOR	53	97	158	53	f	2026-10-02 17:39:50.964888+00	2026-10-02 17:40:13.735676+00	t
4	BIAYA TRANSAKSI NON AMOR	158	97	\N	\N	f	2026-10-02 17:41:20.386576+00	2026-10-02 17:41:20.386576+00	t
5	ASURANSI JIWA	27	91	\N	\N	f	2026-10-02 17:41:48.109637+00	2026-10-02 17:41:48.109638+00	t
6	ASURANSI UMUM	27	92	\N	\N	f	2026-10-02 17:42:10.81248+00	2026-10-02 17:42:10.812481+00	t
7	MATERAI	27	80	\N	\N	f	2026-10-02 17:42:32.065013+00	2026-10-02 17:42:32.065013+00	t
\.


--
-- Data for Name: master_transaksi_coa_maps; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.master_transaksi_coa_maps (id, user_id, mapping_code, coa_debit_id, coa_credit_id, updated_at, updated_by) FROM stdin;
1	1	KAS_KASANAH	\N	\N	2026-09-30 12:00:12.859437+00	\N
2	1	KAS_TELLER	\N	\N	2026-09-30 12:00:12.884346+00	\N
7	3	KAS_KASANAH	\N	\N	2026-09-30 12:52:08.835471+00	\N
8	3	KAS_TELLER	\N	\N	2026-09-30 12:52:08.841843+00	\N
13	2	KAS_KASANAH	38	\N	2026-09-30 14:00:15.932196+00	4
14	2	KAS_TELLER	15	\N	2026-09-30 14:00:15.933244+00	4
19	2	NON_TUNAI	18	\N	2026-10-01 05:53:08.112426+00	4
20	1	NON_TUNAI	\N	\N	2026-10-01 05:53:08.112426+00	\N
21	3	NON_TUNAI	\N	\N	2026-10-01 05:53:08.112426+00	\N
22	4	KAS_KASANAH	\N	\N	2026-10-02 06:04:08.731066+00	\N
23	4	KAS_TELLER	\N	\N	2026-10-02 06:04:08.740358+00	\N
24	4	NON_TUNAI	\N	\N	2026-10-02 06:04:08.745301+00	\N
25	5	KAS_KASANAH	15	\N	2026-10-02 06:40:13.870272+00	5
26	5	KAS_TELLER	38	\N	2026-10-02 06:40:13.87079+00	5
27	5	NON_TUNAI	18	\N	2026-10-02 17:11:49.264749+00	5
\.


--
-- Data for Name: master_transaksi_globals; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.master_transaksi_globals (id, titipan_nasabah_coa_id, updated_at, updated_by) FROM stdin;
1	27	2026-10-02 17:09:28.782224+00	5
\.


--
-- Data for Name: otorisasi_requests; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.otorisasi_requests (id, jenis, status, jalur, loan_contract_id, user_pengaju_id, assignee_user_id, keterangan, snapshot_ringkas, created_at, decided_at, updated_at) FROM stdin;
1	DROPPING_KREDIT	DISETUJUI	REMOTE	1	1	5	\N	{"loanId":1,"noReferensiInternal":"REF/2026/00001","debtorId":1,"plafon":120000000.00,"tenorBulan":12,"sukuBungaFlat":10.0000,"statusSaatAjukan":"DRAFT_INPUT","pengajuId":1,"pengajuUsername":"admin","pengajuNama":"Security Administrator","assigneeId":5,"assigneeUsername":"dermanto","assigneeNama":"dermanto"}	2026-10-02 06:34:44.937346+00	2026-10-02 06:35:48.358958+00	2026-10-02 06:35:48.358958+00
\.


--
-- Data for Name: otorisasi_snapshots; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.otorisasi_snapshots (id, otorisasi_request_id, keputusan, user_pengaju_id, user_otor_id, catatan, payload_json, created_at) FROM stdin;
1	1	SETUJU	1	5	\N	{"loanId":1,"noReferensiInternal":"REF/2026/00001","debtorId":1,"plafon":120000000.00,"tenorBulan":12,"sukuBungaFlat":10.0000,"statusSaatAjukan":"DRAFT_INPUT","pengajuId":1,"pengajuUsername":"admin","pengajuNama":"Security Administrator","assigneeId":5,"assigneeUsername":"dermanto","assigneeNama":"dermanto"}	2026-10-02 06:35:48.359688+00
\.


--
-- Data for Name: pelunasan_dipercepat_settings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.pelunasan_dipercepat_settings (id, mode_bunga, penalty_pct_default, updated_at) FROM stdin;
1	BUNGA_SAMPAI_JTO_LEWAT	1.0000	2026-09-30 11:38:43.465848+00
\.


--
-- Data for Name: penomoran_kontrak_seq; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.penomoran_kontrak_seq (tahun, next_value) FROM stdin;
2026	2
\.


--
-- Data for Name: penomoran_rekening_seq; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.penomoran_rekening_seq (id, next_value) FROM stdin;
1	2
\.


--
-- Data for Name: penomoran_settings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.penomoran_settings (id, kode_tengah_kontrak, prefix_rekening, kontrak_pernah_terbit, rekening_pernah_terbit, updated_at) FROM stdin;
1	BAS/KRD	0	t	t	2026-10-02 06:35:48.388068+00
\.


--
-- Data for Name: product_jenis_biaya; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product_jenis_biaya (id, product_id, jenis_biaya_id, nominal_default, created_at, updated_at) FROM stdin;
1	1	1	0.00	2026-10-02 17:50:59.289669+00	2026-10-02 17:50:59.289669+00
2	1	2	0.00	2026-10-02 17:50:59.299686+00	2026-10-02 17:50:59.299686+00
3	1	3	0.00	2026-10-02 17:50:59.302087+00	2026-10-02 17:50:59.302087+00
4	1	4	0.00	2026-10-02 17:50:59.303451+00	2026-10-02 17:50:59.303451+00
5	1	5	0.00	2026-10-02 17:50:59.304806+00	2026-10-02 17:50:59.304806+00
6	1	6	0.00	2026-10-02 17:50:59.306165+00	2026-10-02 17:50:59.306165+00
7	1	7	0.00	2026-10-02 17:50:59.307789+00	2026-10-02 17:50:59.307789+00
\.


--
-- Data for Name: products; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.products (id, kode, nama, aktif, keterangan, created_at, updated_at, pokok_coa_debit_id, pokok_coa_credit_id, bunga_coa_debit_id, bunga_coa_credit_id, denda_coa_debit_id, denda_coa_credit_id, mode_bunga_pelunasan, penalty_pct_default, penalty_coa_debit_id, penalty_coa_credit_id, suku_bunga_flat_default) FROM stdin;
1	PRD-SMOKE	Kredit Motor Seken (Smoke)	t	Seed dummy untuk smoke Section 3.1 — boleh dipakai di form kredit draft	2026-09-30 11:38:43.665544+00	2026-10-02 17:50:59.286206+00	42	27	27	31	27	126	BUNGA_SAMPAI_JTO_LEWAT	1.0000	27	127	1.0000
\.


--
-- Data for Name: security_audit_events; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.security_audit_events (id, event_type, user_id, username, actor_user_id, actor_username, ip_address, detail, created_at) FROM stdin;
1	LOGIN_SUCCESS	1	admin	1	admin	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 05:13:23.706807+00
2	USER_CREATED_TEMP_PASSWORD	5	dermanto	1	admin	0:0:0:0:0:0:0:1	Pengguna dibuat dengan password sementara (= username)	2026-10-02 05:15:17.898522+00
3	LOGIN_SUCCESS	1	admin	1	admin	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 05:50:23.202838+00
4	LOGIN_SUCCESS	5	dermanto	5	dermanto	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 06:35:03.581183+00
5	CHANGE_PASSWORD	5	dermanto	5	dermanto	0:0:0:0:0:0:0:1	Ganti password mandiri	2026-10-02 06:35:28.07997+00
6	LOGIN_FAIL	5	dermanto	\N	\N	0:0:0:0:0:0:0:1	Username atau password salah	2026-10-02 15:56:01.48148+00
7	LOGIN_FAIL	5	dermanto	\N	\N	0:0:0:0:0:0:0:1	Username atau password salah	2026-10-02 15:56:10.533845+00
8	LOGIN_SUCCESS	1	admin	1	admin	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 15:56:11.838136+00
9	LOGIN_FAIL	5	dermanto	\N	\N	0:0:0:0:0:0:0:1	Username atau password salah	2026-10-02 15:56:23.061519+00
10	LOGIN_FAIL	5	dermanto	\N	\N	0:0:0:0:0:0:0:1	Username atau password salah	2026-10-02 15:56:36.518594+00
11	LOGIN_FAIL	5	dermanto	\N	\N	0:0:0:0:0:0:0:1	Username atau password salah	2026-10-02 15:56:43.59891+00
12	LOCK	5	dermanto	\N	\N	0:0:0:0:0:0:0:1	Akun dikunci setelah 5 kali gagal password	2026-10-02 15:56:43.670467+00
13	LOGIN_FAIL	\N	dermanto	\N	\N	0:0:0:0:0:0:0:1	Akun terkunci. Hubungi SA untuk buka kunci.	2026-10-02 15:56:49.773508+00
14	LOGIN_FAIL	\N	dermanto	\N	\N	0:0:0:0:0:0:0:1	Akun terkunci. Hubungi SA untuk buka kunci.	2026-10-02 15:56:55.299838+00
15	LOGIN_FAIL	\N	dermanto	\N	\N	0:0:0:0:0:0:0:1	Akun terkunci. Hubungi SA untuk buka kunci.	2026-10-02 15:57:01.792762+00
16	LOGIN_FAIL	\N	dermanto	\N	\N	0:0:0:0:0:0:0:1	Akun terkunci. Hubungi SA untuk buka kunci.	2026-10-02 15:57:07.505752+00
17	LOGIN_FAIL	\N	dermanto	\N	\N	0:0:0:0:0:0:0:1	Akun terkunci. Hubungi SA untuk buka kunci.	2026-10-02 16:05:51.100714+00
18	LOGIN_SUCCESS	1	admin	1	admin	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 16:06:18.060801+00
19	RESET_PASSWORD	5	dermanto	1	admin	0:0:0:0:0:0:0:1	Reset password + buka kunci (status ACTIVE, password sementara = username)	2026-10-02 16:06:26.993624+00
20	LOGIN_SUCCESS	5	dermanto	5	dermanto	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 16:06:33.625719+00
21	CHANGE_PASSWORD	5	dermanto	5	dermanto	0:0:0:0:0:0:0:1	Ganti password mandiri	2026-10-02 16:07:19.860698+00
22	LOGIN_SUCCESS	1	admin	1	admin	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 16:11:33.75713+00
23	LOGIN_SUCCESS	5	dermanto	5	dermanto	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 17:08:32.094201+00
24	LOGIN_SUCCESS	1	admin	1	admin	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 17:11:06.269224+00
25	LOGIN_SUCCESS	5	dermanto	5	dermanto	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 17:25:44.730905+00
26	LOGIN_SUCCESS	5	dermanto	5	dermanto	0:0:0:0:0:0:0:1	Login berhasil	2026-10-02 17:59:53.837623+00
\.


--
-- Data for Name: security_settings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.security_settings (setting_key, setting_value, updated_at) FROM stdin;
session_idle_minutes	15	2026-10-02 05:04:47.389994+00
\.


--
-- Data for Name: system_business_date; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.system_business_date (id, business_date, updated_at, day_status) FROM stdin;
1	2026-09-30	2026-09-30 11:38:44.176363+00	OPEN
\.


--
-- Data for Name: transaksi_deposit_reversals; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_deposit_reversals (id, deposit_id, loan_contract_id, user_pengaju_id, nominal, alasan, status, coa_debit_id, coa_credit_id, otorisasi_request_id, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: transaksi_deposits; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_deposits (id, loan_contract_id, user_transaksi_id, nomor_rekening_kredit, nominal, metode, keterangan, tanggal_setor, status, coa_debit_id, coa_credit_id, otorisasi_request_id, created_at, updated_at, txn_code, kode_transaksi) FROM stdin;
1	1	5	000001	50000000.00	TUNAI	tunai	2026-09-30	POSTED	38	27	\N	2026-10-02 06:40:55.196964+00	2026-10-02 06:40:55.196964+00	01	0113405502102601
\.


--
-- Data for Name: transaksi_early_payoffs; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_early_payoffs (id, loan_contract_id, nomor_rekening_kredit, user_pengaju_id, mode_bunga, penalty_pct, pokok_component, bunga_component, dasar_penalty, penalty_amount, denda_component, total, saldo_titipan_saat_aju, tanggal_sistem, status, coa_debit_pokok_id, coa_credit_pokok_id, coa_debit_bunga_id, coa_credit_bunga_id, coa_debit_penalty_id, coa_credit_penalty_id, coa_debit_denda_id, coa_credit_denda_id, otorisasi_request_id, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: transaksi_expenses; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_expenses (id, loan_contract_id, user_transaksi_id, nomor_rekening_kredit, nominal, channel, keterangan, tanggal_transaksi, status, coa_debit_id, coa_credit_id, otorisasi_request_id, created_at, updated_at, txn_code, kode_transaksi) FROM stdin;
\.


--
-- Data for Name: transaksi_incomes; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_incomes (id, loan_contract_id, user_transaksi_id, nomor_rekening_kredit, nominal, channel, keterangan, tanggal_transaksi, status, coa_debit_id, coa_credit_id, otorisasi_request_id, created_at, updated_at, txn_code, kode_transaksi) FROM stdin;
1	\N	5	\N	10000000.00	NON_TUNAI	pb	2026-09-30	POSTED	19	38	\N	2026-10-02 06:44:24.69093+00	2026-10-02 06:44:24.69093+00	07	0713442402102601
\.


--
-- Data for Name: transaksi_kas_kasanah; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_kas_kasanah (id, user_transaksi_id, jenis, txn_code, nominal, keterangan, tanggal_transaksi, status, coa_debit_id, coa_credit_id, otorisasi_request_id, created_at, updated_at, kode_transaksi) FROM stdin;
\.


--
-- Data for Name: transaksi_ledger_lokal; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_ledger_lokal (id, user_transaksi_id, txn_code, kode_transaksi, nominal, keterangan, tanggal_transaksi, status, coa_debit_id, coa_credit_id, otorisasi_request_id, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: transaksi_reversals; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_reversals (id, txn_code, kode_transaksi, source_txn_code, source_table, source_id, source_kode_transaksi, user_pengaju_id, loan_contract_id, nominal, alasan, status, coa_debit_id, coa_credit_id, otorisasi_request_id, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: transaksi_transfers; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_transfers (id, loan_contract_id_sumber, loan_contract_id_tujuan, user_transaksi_id, nomor_rekening_sumber, nomor_rekening_tujuan, nominal, keterangan, tanggal_transfer, status, coa_titipan_id, otorisasi_request_id, created_at, updated_at, txn_code, kode_transaksi) FROM stdin;
\.


--
-- Data for Name: transaksi_withdrawals; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.transaksi_withdrawals (id, loan_contract_id, user_transaksi_id, nomor_rekening_kredit, nominal, metode, keterangan, tanggal_tarik, status, coa_debit_id, coa_credit_id, otorisasi_request_id, created_at, updated_at, txn_code, kode_transaksi) FROM stdin;
1	1	5	000001	500000.00	TUNAI	tunai	2026-09-30	POSTED	27	38	\N	2026-10-02 06:42:44.788835+00	2026-10-02 06:42:44.788835+00	03	0313424402102601
\.


--
-- Data for Name: user_calendar_notes; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.user_calendar_notes (id, user_id, note_date, content, updated_at) FROM stdin;
\.


--
-- Data for Name: user_hak_otorisasi; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.user_hak_otorisasi (id, user_id, jenis_otorisasi) FROM stdin;
1	1	DROPPING_KREDIT
2	1	OTOR_TRANSAKSI
3	1	OTOR_REVERSAL
4	1	OTOR_PELUNASAN_DIPERCEPAT
5	4	DROPPING_KREDIT
6	4	OTOR_TRANSAKSI
7	4	OTOR_REVERSAL
8	5	DROPPING_KREDIT
9	5	OTOR_TRANSAKSI
10	5	OTOR_REVERSAL
11	5	OTOR_PELUNASAN_DIPERCEPAT
\.


--
-- Data for Name: user_limits; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.user_limits (user_id, limit_reversal, updated_at, limit_setoran, limit_penarikan, limit_pemindahbukuan, limit_pendapatan, limit_biaya, limit_kas_kasanah, limit_ledger) FROM stdin;
1	\N	2026-09-30 11:38:43.347926+00	\N	\N	\N	\N	\N	\N	\N
3	\N	2026-09-30 12:35:06.13373+00	\N	\N	\N	\N	\N	\N	\N
4	1000000.00	2026-09-30 12:38:08.471404+00	1000000.00	1000000.00	1000000.00	1000000.00	1000000.00	1000000.00	1000000.00
2	50000.00	2026-09-30 12:38:24.423028+00	50000.00	50000.00	50000.00	50000.00	50000.00	50000.00	50000.00
5	100000000.00	2026-10-02 05:21:37.808605+00	100000000.00	100000000.00	100000000.00	100000000.00	100000000.00	100000000.00	100000000.00
\.


--
-- Data for Name: user_menus; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.user_menus (id, user_id, menu_code) FROM stdin;
1	1	SETTING_USER
2	1	SETTING_MENU
3	1	SETTING_LIMIT_USER
4	1	SETTING_PENOMORAN
10	1	MASTER_TRANSAKSI
11	1	MASTER_KREDIT
12	1	TRANSAKSI_SETORAN
13	1	TRANSAKSI_REVERSAL
14	1	TRANSAKSI_PELUNASAN_DIPERCEPAT
15	1	NASABAH
16	1	KREDIT
17	1	DROPPING
19	1	AGUNAN
20	1	JADWAL
28	1	NOTIFIKASI
29	1	BANTUAN
32	1	SETTING_HAK
38	1	MASTER_OPERASIONAL
39	1	MASTER_PEMBUKUAN
40	1	OTORISASI_PENDING
41	1	OTORISASI_INBOX
42	1	OTORISASI_OUTBOX
51	2	TRANSAKSI_SETORAN
52	2	TRANSAKSI_PENARIKAN
53	2	TRANSAKSI_PEMINDAHBUKUAN
54	2	TRANSAKSI_PENDAPATAN
55	2	TRANSAKSI_BIAYA
56	2	TRANSAKSI_KAS_KASANAH
57	2	TRANSAKSI_REVERSAL
58	2	OTORISASI_OUTBOX
59	2	OTORISASI_PENDING
60	3	NASABAH
61	3	KREDIT
62	3	DROPPING
63	3	OTORISASI_OUTBOX
64	3	AGUNAN
65	3	JADWAL
66	3	OTORISASI_PENDING
67	4	MASTER_OPERASIONAL
68	4	MASTER_PEMBUKUAN
69	4	MASTER_TRANSAKSI
70	4	MASTER_KREDIT
71	4	TRANSAKSI_LEDGER_LOKAL
72	4	OTORISASI_INBOX
73	4	OTORISASI_PENDING
75	1	EOD
76	1	LAPORAN_JURNAL
77	1	LAPORAN_BUKU_BESAR
78	1	LAPORAN_ANGSURAN
82	1	LAPORAN_NOMINATIF_KREDIT
83	1	LAPORAN_NASABAH
84	1	LAPORAN_AGUNAN
86	1	LAPORAN_NERACA
87	1	LAPORAN_LABA_RUGI
89	1	LAPORAN_TRANSAKSI
90	1	AUDIT_LOG_INTERFACE
91	1	AUDIT_LOG_DATABASE
92	1	AUDIT_LOG_BACKEND
96	5	SETTING_USER
97	5	SETTING_MENU
98	5	SETTING_HAK
99	5	SETTING_LIMIT_USER
100	5	SETTING_PENOMORAN
101	5	MASTER_OPERASIONAL
102	5	MASTER_PEMBUKUAN
103	5	MASTER_TRANSAKSI
104	5	MASTER_KREDIT
105	5	TRANSAKSI_SETORAN
106	5	TRANSAKSI_PENARIKAN
107	5	TRANSAKSI_PEMINDAHBUKUAN
108	5	TRANSAKSI_PENDAPATAN
109	5	TRANSAKSI_BIAYA
110	5	TRANSAKSI_KAS_KASANAH
111	5	TRANSAKSI_LEDGER_LOKAL
112	5	TRANSAKSI_REVERSAL
113	5	TRANSAKSI_PELUNASAN_DIPERCEPAT
114	5	NASABAH
115	5	KREDIT
116	5	DROPPING
117	5	OTORISASI_INBOX
118	5	OTORISASI_OUTBOX
119	5	AGUNAN
120	5	JADWAL
121	5	LAPORAN_JURNAL
122	5	LAPORAN_BUKU_BESAR
123	5	LAPORAN_ANGSURAN
124	5	LAPORAN_NOMINATIF_KREDIT
125	5	LAPORAN_NASABAH
126	5	LAPORAN_AGUNAN
127	5	LAPORAN_TRANSAKSI
128	5	LAPORAN_NERACA
129	5	LAPORAN_LABA_RUGI
130	5	EOD
131	5	AUDIT_LOG_INTERFACE
132	5	AUDIT_LOG_DATABASE
133	5	AUDIT_LOG_BACKEND
134	5	NOTIFIKASI
135	5	BANTUAN
136	5	OTORISASI_PENDING
\.


--
-- Data for Name: user_sticky_notes; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.user_sticky_notes (user_id, content, updated_at) FROM stdin;
\.


--
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.users (id, username, password_hash, full_name, is_active, is_sa, created_at, updated_at, nik, email, phone, jabatan, departemen, role_label, account_status, access_start_at, access_end_at, last_login_at, notes, avatar_path, failed_password_count, must_change_password, password_changed_at) FROM stdin;
2	Teller	$2a$10$tkJKrzk1XAPYQLpoUpHrNeMRaLSZ2A8t93c4E4mxicPSg8XPgC7pe	Teller	t	f	2026-09-30 12:34:26.828563+00	2026-09-30 12:34:37.117098+00	12312341232	12341234123	123412414	Teller	Teller	Teller	ACTIVE	2026-09-30	2026-10-11	2026-09-30 14:01:45.170952+00	tester	\N	0	f	2026-09-30 12:34:37.117098+00
3	Adminkredit	$2a$10$.npTGNp9crKbZDa.oY/FGeAksFJXuZl1BEz4McN2TpQUPh9g6W7jy	Admin Kredit	t	f	2026-09-30 12:35:06.049169+00	2026-09-30 12:35:06.049169+00	1234	1234	1234	qwdf	qwfewqf	wfqw	ACTIVE	2026-09-30	2026-10-11	2026-09-30 14:03:07.033787+00	asdfasfsd	\N	0	f	2026-09-30 12:35:06.049169+00
4	Pembukuan	$2a$10$lFfYgnmQ/HM5KzY1X80ZwenxvD6WBj597BX8t7UGzq16jTaOaTep.	Pembukuan	t	f	2026-09-30 12:35:29.376706+00	2026-09-30 12:35:29.376706+00	1234314	3123441234	1234123	adf	qfwqwf	wqqwe	ACTIVE	2026-09-30	2026-10-11	2026-09-30 14:04:19.149829+00	asfasfsadf	\N	0	f	2026-09-30 12:35:29.376706+00
1	admin	$2a$10$ePKwY.VRHurcxezvdmgHb.xYOtkxSoFFiKdbHgZNYQxNRDjLUhoK2	Security Administrator	t	t	2026-09-30 11:38:43.277543+00	2026-09-30 11:38:43.277543+00	\N	\N	\N	\N	\N	\N	ACTIVE	\N	\N	2026-10-02 17:11:06.258859+00	\N	\N	0	f	2026-09-30 11:38:43.277543+00
5	dermanto	$2a$10$/MvEJid0Vm6w89Z93qiuLuS5uBcLaLQdCgHn0NBbqknlwwGLbd42i	dermanto	t	f	2026-10-02 05:15:17.801466+00	2026-10-02 17:08:44.769144+00	220917	dermanto_mx@yahoo.com	081276023995	pembukuan	operasional	pembukuan	ACTIVE	2026-10-02	2027-10-02	2026-10-02 17:59:53.817384+00	pembukuan	\N	0	f	2026-10-02 16:07:19.860281+00
\.


--
-- Data for Name: wilayah; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.wilayah (id, kode, nama, level, parent_id, kode_pos, aktif, created_at) FROM stdin;
1	31	DKI JAKARTA	1	\N	\N	t	2026-09-30 11:38:43.641429+00
2	3171	KOTA ADM. JAKARTA PUSAT	2	1	\N	t	2026-09-30 11:38:43.641429+00
3	317101	GAMBIR	3	2	\N	t	2026-09-30 11:38:43.641429+00
4	3171011001	GAMBIR	4	3	10110	t	2026-09-30 11:38:43.641429+00
\.


--
-- Name: activation_stub_journals_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.activation_stub_journals_id_seq', 2, true);


--
-- Name: agunan_foto_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.agunan_foto_id_seq', 1, true);


--
-- Name: agunan_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.agunan_id_seq', 6, true);


--
-- Name: auto_debet_allocations_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.auto_debet_allocations_id_seq', 1, false);


--
-- Name: chart_of_accounts_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.chart_of_accounts_id_seq', 167, true);


--
-- Name: dashboard_chat_messages_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.dashboard_chat_messages_id_seq', 3, true);


--
-- Name: debitur_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.debitur_id_seq', 1, true);


--
-- Name: debitur_kontak_darurat_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.debitur_kontak_darurat_id_seq', 1, false);


--
-- Name: eod_ppka_stub_journals_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.eod_ppka_stub_journals_id_seq', 1, false);


--
-- Name: eod_runs_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.eod_runs_id_seq', 1, false);


--
-- Name: installment_eod_snapshots_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.installment_eod_snapshots_id_seq', 1, false);


--
-- Name: installment_schedules_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.installment_schedules_id_seq', 12, true);


--
-- Name: journal_entries_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.journal_entries_id_seq', 6, true);


--
-- Name: journal_lines_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.journal_lines_id_seq', 10, true);


--
-- Name: loan_contract_biaya_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.loan_contract_biaya_id_seq', 1, false);


--
-- Name: loan_contracts_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.loan_contracts_id_seq', 1, true);


--
-- Name: loan_fee_amort_states_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.loan_fee_amort_states_id_seq', 1, false);


--
-- Name: loan_fee_amort_steps_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.loan_fee_amort_steps_id_seq', 1, false);


--
-- Name: master_kredit_jenis_biaya_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.master_kredit_jenis_biaya_id_seq', 7, true);


--
-- Name: master_transaksi_coa_maps_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.master_transaksi_coa_maps_id_seq', 27, true);


--
-- Name: otorisasi_requests_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.otorisasi_requests_id_seq', 1, true);


--
-- Name: otorisasi_snapshots_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.otorisasi_snapshots_id_seq', 1, true);


--
-- Name: product_jenis_biaya_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.product_jenis_biaya_id_seq', 7, true);


--
-- Name: products_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.products_id_seq', 1, true);


--
-- Name: security_audit_events_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.security_audit_events_id_seq', 26, true);


--
-- Name: transaksi_deposit_reversals_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_deposit_reversals_id_seq', 1, false);


--
-- Name: transaksi_deposits_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_deposits_id_seq', 1, true);


--
-- Name: transaksi_early_payoffs_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_early_payoffs_id_seq', 1, false);


--
-- Name: transaksi_expenses_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_expenses_id_seq', 1, false);


--
-- Name: transaksi_incomes_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_incomes_id_seq', 1, true);


--
-- Name: transaksi_kas_kasanah_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_kas_kasanah_id_seq', 2, true);


--
-- Name: transaksi_ledger_lokal_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_ledger_lokal_id_seq', 1, false);


--
-- Name: transaksi_reversals_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_reversals_id_seq', 2, true);


--
-- Name: transaksi_transfers_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_transfers_id_seq', 1, false);


--
-- Name: transaksi_withdrawals_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.transaksi_withdrawals_id_seq', 1, true);


--
-- Name: user_calendar_notes_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.user_calendar_notes_id_seq', 1, false);


--
-- Name: user_hak_otorisasi_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.user_hak_otorisasi_id_seq', 11, true);


--
-- Name: user_menus_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.user_menus_id_seq', 136, true);


--
-- Name: users_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.users_id_seq', 5, true);


--
-- Name: wilayah_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.wilayah_id_seq', 4, true);


--
-- Name: activation_stub_journals activation_stub_journals_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.activation_stub_journals
    ADD CONSTRAINT activation_stub_journals_pkey PRIMARY KEY (id);


--
-- Name: agunan_foto agunan_foto_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.agunan_foto
    ADD CONSTRAINT agunan_foto_pkey PRIMARY KEY (id);


--
-- Name: agunan agunan_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.agunan
    ADD CONSTRAINT agunan_pkey PRIMARY KEY (id);


--
-- Name: app_meta app_meta_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.app_meta
    ADD CONSTRAINT app_meta_pkey PRIMARY KEY (meta_key);


--
-- Name: auto_debet_allocations auto_debet_allocations_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auto_debet_allocations
    ADD CONSTRAINT auto_debet_allocations_pkey PRIMARY KEY (id);


--
-- Name: auto_debet_settings auto_debet_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auto_debet_settings
    ADD CONSTRAINT auto_debet_settings_pkey PRIMARY KEY (id);


--
-- Name: chart_of_accounts chart_of_accounts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chart_of_accounts
    ADD CONSTRAINT chart_of_accounts_pkey PRIMARY KEY (id);


--
-- Name: contract_balances contract_balances_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contract_balances
    ADD CONSTRAINT contract_balances_pkey PRIMARY KEY (loan_contract_id);


--
-- Name: dashboard_chat_messages dashboard_chat_messages_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.dashboard_chat_messages
    ADD CONSTRAINT dashboard_chat_messages_pkey PRIMARY KEY (id);


--
-- Name: debitur_cif_seq debitur_cif_seq_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur_cif_seq
    ADD CONSTRAINT debitur_cif_seq_pkey PRIMARY KEY (id);


--
-- Name: debitur_kontak_darurat debitur_kontak_darurat_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur_kontak_darurat
    ADD CONSTRAINT debitur_kontak_darurat_pkey PRIMARY KEY (id);


--
-- Name: debitur debitur_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_pkey PRIMARY KEY (id);


--
-- Name: eod_ppka_stub_journals eod_ppka_stub_journals_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eod_ppka_stub_journals
    ADD CONSTRAINT eod_ppka_stub_journals_pkey PRIMARY KEY (id);


--
-- Name: eod_runs eod_runs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eod_runs
    ADD CONSTRAINT eod_runs_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: gl_balances gl_balances_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gl_balances
    ADD CONSTRAINT gl_balances_pkey PRIMARY KEY (coa_id);


--
-- Name: hari_masuk_override hari_masuk_override_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.hari_masuk_override
    ADD CONSTRAINT hari_masuk_override_pkey PRIMARY KEY (tanggal);


--
-- Name: installment_eod_snapshots installment_eod_snapshots_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_eod_snapshots
    ADD CONSTRAINT installment_eod_snapshots_pkey PRIMARY KEY (id);


--
-- Name: installment_schedules installment_schedules_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_schedules
    ADD CONSTRAINT installment_schedules_pkey PRIMARY KEY (id);


--
-- Name: journal_entries journal_entries_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.journal_entries
    ADD CONSTRAINT journal_entries_pkey PRIMARY KEY (id);


--
-- Name: journal_lines journal_lines_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.journal_lines
    ADD CONSTRAINT journal_lines_pkey PRIMARY KEY (id);


--
-- Name: jto_settings jto_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jto_settings
    ADD CONSTRAINT jto_settings_pkey PRIMARY KEY (id);


--
-- Name: kolektibilitas kolektibilitas_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kolektibilitas
    ADD CONSTRAINT kolektibilitas_pkey PRIMARY KEY (kol);


--
-- Name: libur_fix libur_fix_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.libur_fix
    ADD CONSTRAINT libur_fix_pkey PRIMARY KEY (day_of_week);


--
-- Name: libur_tambahan libur_tambahan_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.libur_tambahan
    ADD CONSTRAINT libur_tambahan_pkey PRIMARY KEY (tanggal);


--
-- Name: loan_contract_biaya loan_contract_biaya_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contract_biaya
    ADD CONSTRAINT loan_contract_biaya_pkey PRIMARY KEY (id);


--
-- Name: loan_contracts loan_contracts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contracts
    ADD CONSTRAINT loan_contracts_pkey PRIMARY KEY (id);


--
-- Name: loan_fee_amort_states loan_fee_amort_states_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_states
    ADD CONSTRAINT loan_fee_amort_states_pkey PRIMARY KEY (id);


--
-- Name: loan_fee_amort_steps loan_fee_amort_steps_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_steps
    ADD CONSTRAINT loan_fee_amort_steps_pkey PRIMARY KEY (id);


--
-- Name: loan_ref_seq loan_ref_seq_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_ref_seq
    ADD CONSTRAINT loan_ref_seq_pkey PRIMARY KEY (id);


--
-- Name: master_kredit_jenis_biaya master_kredit_jenis_biaya_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_kredit_jenis_biaya
    ADD CONSTRAINT master_kredit_jenis_biaya_pkey PRIMARY KEY (id);


--
-- Name: kolektibilitas_ppka_coa master_kredit_ppka_coa_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kolektibilitas_ppka_coa
    ADD CONSTRAINT master_kredit_ppka_coa_pkey PRIMARY KEY (id);


--
-- Name: master_transaksi_coa_maps master_transaksi_coa_maps_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_coa_maps
    ADD CONSTRAINT master_transaksi_coa_maps_pkey PRIMARY KEY (id);


--
-- Name: master_transaksi_globals master_transaksi_globals_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_globals
    ADD CONSTRAINT master_transaksi_globals_pkey PRIMARY KEY (id);


--
-- Name: otorisasi_requests otorisasi_requests_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_requests
    ADD CONSTRAINT otorisasi_requests_pkey PRIMARY KEY (id);


--
-- Name: otorisasi_snapshots otorisasi_snapshots_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_snapshots
    ADD CONSTRAINT otorisasi_snapshots_pkey PRIMARY KEY (id);


--
-- Name: pelunasan_dipercepat_settings pelunasan_dipercepat_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pelunasan_dipercepat_settings
    ADD CONSTRAINT pelunasan_dipercepat_settings_pkey PRIMARY KEY (id);


--
-- Name: penomoran_kontrak_seq penomoran_kontrak_seq_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.penomoran_kontrak_seq
    ADD CONSTRAINT penomoran_kontrak_seq_pkey PRIMARY KEY (tahun);


--
-- Name: penomoran_rekening_seq penomoran_rekening_seq_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.penomoran_rekening_seq
    ADD CONSTRAINT penomoran_rekening_seq_pkey PRIMARY KEY (id);


--
-- Name: penomoran_settings penomoran_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.penomoran_settings
    ADD CONSTRAINT penomoran_settings_pkey PRIMARY KEY (id);


--
-- Name: coa_warna_settings pk_coa_warna_settings; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.coa_warna_settings
    ADD CONSTRAINT pk_coa_warna_settings PRIMARY KEY (root_kode, level);


--
-- Name: product_jenis_biaya product_jenis_biaya_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_jenis_biaya
    ADD CONSTRAINT product_jenis_biaya_pkey PRIMARY KEY (id);


--
-- Name: products products_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_pkey PRIMARY KEY (id);


--
-- Name: security_audit_events security_audit_events_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.security_audit_events
    ADD CONSTRAINT security_audit_events_pkey PRIMARY KEY (id);


--
-- Name: security_settings security_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.security_settings
    ADD CONSTRAINT security_settings_pkey PRIMARY KEY (setting_key);


--
-- Name: system_business_date system_business_date_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_business_date
    ADD CONSTRAINT system_business_date_pkey PRIMARY KEY (id);


--
-- Name: transaksi_deposit_reversals transaksi_deposit_reversals_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposit_reversals
    ADD CONSTRAINT transaksi_deposit_reversals_pkey PRIMARY KEY (id);


--
-- Name: transaksi_deposits transaksi_deposits_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposits
    ADD CONSTRAINT transaksi_deposits_pkey PRIMARY KEY (id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_pkey PRIMARY KEY (id);


--
-- Name: transaksi_expenses transaksi_expenses_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_expenses
    ADD CONSTRAINT transaksi_expenses_pkey PRIMARY KEY (id);


--
-- Name: transaksi_incomes transaksi_incomes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_incomes
    ADD CONSTRAINT transaksi_incomes_pkey PRIMARY KEY (id);


--
-- Name: transaksi_kas_kasanah transaksi_kas_kasanah_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_kas_kasanah
    ADD CONSTRAINT transaksi_kas_kasanah_pkey PRIMARY KEY (id);


--
-- Name: transaksi_ledger_lokal transaksi_ledger_lokal_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_ledger_lokal
    ADD CONSTRAINT transaksi_ledger_lokal_pkey PRIMARY KEY (id);


--
-- Name: transaksi_reversals transaksi_reversals_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_reversals
    ADD CONSTRAINT transaksi_reversals_pkey PRIMARY KEY (id);


--
-- Name: transaksi_transfers transaksi_transfers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_transfers
    ADD CONSTRAINT transaksi_transfers_pkey PRIMARY KEY (id);


--
-- Name: transaksi_withdrawals transaksi_withdrawals_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_withdrawals
    ADD CONSTRAINT transaksi_withdrawals_pkey PRIMARY KEY (id);


--
-- Name: chart_of_accounts uq_coa_kode; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chart_of_accounts
    ADD CONSTRAINT uq_coa_kode UNIQUE (kode);


--
-- Name: debitur uq_debitur_cif; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT uq_debitur_cif UNIQUE (cif);


--
-- Name: debitur uq_debitur_nik; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT uq_debitur_nik UNIQUE (nik);


--
-- Name: installment_eod_snapshots uq_installment_eod_snap; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_eod_snapshots
    ADD CONSTRAINT uq_installment_eod_snap UNIQUE (eod_run_id, installment_schedule_id);


--
-- Name: installment_schedules uq_installment_loan_no; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_schedules
    ADD CONSTRAINT uq_installment_loan_no UNIQUE (loan_contract_id, no_angsuran);


--
-- Name: journal_lines uq_journal_line_entry_no; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.journal_lines
    ADD CONSTRAINT uq_journal_line_entry_no UNIQUE (journal_entry_id, line_no);


--
-- Name: loan_contracts uq_loan_contracts_no_ref; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contracts
    ADD CONSTRAINT uq_loan_contracts_no_ref UNIQUE (no_referensi_internal);


--
-- Name: loan_contracts uq_loan_contracts_nomor_kontrak; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contracts
    ADD CONSTRAINT uq_loan_contracts_nomor_kontrak UNIQUE (nomor_kontrak);


--
-- Name: loan_contracts uq_loan_contracts_norek; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contracts
    ADD CONSTRAINT uq_loan_contracts_norek UNIQUE (nomor_rekening_kredit);


--
-- Name: loan_fee_amort_states uq_loan_fee_amort_biaya; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_states
    ADD CONSTRAINT uq_loan_fee_amort_biaya UNIQUE (loan_contract_biaya_id);


--
-- Name: master_transaksi_coa_maps uq_master_transaksi_user_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_coa_maps
    ADD CONSTRAINT uq_master_transaksi_user_code UNIQUE (user_id, mapping_code);


--
-- Name: product_jenis_biaya uq_product_jenis_biaya; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_jenis_biaya
    ADD CONSTRAINT uq_product_jenis_biaya UNIQUE (product_id, jenis_biaya_id);


--
-- Name: products uq_products_kode; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT uq_products_kode UNIQUE (kode);


--
-- Name: transaksi_reversals uq_transaksi_reversals_kode; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_reversals
    ADD CONSTRAINT uq_transaksi_reversals_kode UNIQUE (kode_transaksi);


--
-- Name: user_calendar_notes uq_user_calendar_notes_user_date; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_calendar_notes
    ADD CONSTRAINT uq_user_calendar_notes_user_date UNIQUE (user_id, note_date);


--
-- Name: user_hak_otorisasi uq_user_hak_user_jenis; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_hak_otorisasi
    ADD CONSTRAINT uq_user_hak_user_jenis UNIQUE (user_id, jenis_otorisasi);


--
-- Name: user_menus uq_user_menus_user_menu; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_menus
    ADD CONSTRAINT uq_user_menus_user_menu UNIQUE (user_id, menu_code);


--
-- Name: users uq_users_username; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT uq_users_username UNIQUE (username);


--
-- Name: wilayah uq_wilayah_kode; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.wilayah
    ADD CONSTRAINT uq_wilayah_kode UNIQUE (kode);


--
-- Name: user_calendar_notes user_calendar_notes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_calendar_notes
    ADD CONSTRAINT user_calendar_notes_pkey PRIMARY KEY (id);


--
-- Name: user_hak_otorisasi user_hak_otorisasi_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_hak_otorisasi
    ADD CONSTRAINT user_hak_otorisasi_pkey PRIMARY KEY (id);


--
-- Name: user_limits user_limits_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_limits
    ADD CONSTRAINT user_limits_pkey PRIMARY KEY (user_id);


--
-- Name: user_menus user_menus_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_menus
    ADD CONSTRAINT user_menus_pkey PRIMARY KEY (id);


--
-- Name: user_sticky_notes user_sticky_notes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_sticky_notes
    ADD CONSTRAINT user_sticky_notes_pkey PRIMARY KEY (user_id);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: wilayah wilayah_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.wilayah
    ADD CONSTRAINT wilayah_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_activation_stub_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_activation_stub_loan ON public.activation_stub_journals USING btree (loan_contract_id);


--
-- Name: idx_agunan_foto_agunan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_agunan_foto_agunan ON public.agunan_foto USING btree (agunan_id);


--
-- Name: idx_agunan_loan_contract; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_agunan_loan_contract ON public.agunan USING btree (loan_contract_id);


--
-- Name: idx_auto_debet_alloc_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_auto_debet_alloc_date ON public.auto_debet_allocations USING btree (business_date);


--
-- Name: idx_auto_debet_alloc_eod; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_auto_debet_alloc_eod ON public.auto_debet_allocations USING btree (eod_run_id);


--
-- Name: idx_auto_debet_alloc_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_auto_debet_alloc_loan ON public.auto_debet_allocations USING btree (loan_contract_id);


--
-- Name: idx_coa_is_aktif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_coa_is_aktif ON public.chart_of_accounts USING btree (is_aktif);


--
-- Name: idx_coa_level; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_coa_level ON public.chart_of_accounts USING btree (level);


--
-- Name: idx_coa_parent_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_coa_parent_id ON public.chart_of_accounts USING btree (parent_id);


--
-- Name: idx_dashboard_chat_messages_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_dashboard_chat_messages_created ON public.dashboard_chat_messages USING btree (created_at) WHERE (deleted_at IS NULL);


--
-- Name: idx_dashboard_chat_messages_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_dashboard_chat_messages_user ON public.dashboard_chat_messages USING btree (user_id, created_at);


--
-- Name: idx_debitur_aktif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_debitur_aktif ON public.debitur USING btree (aktif);


--
-- Name: idx_debitur_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_debitur_created ON public.debitur USING btree (created_at DESC);


--
-- Name: idx_debitur_kontak_debitur; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_debitur_kontak_debitur ON public.debitur_kontak_darurat USING btree (debitur_id);


--
-- Name: idx_debitur_nama; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_debitur_nama ON public.debitur USING btree (nama_lengkap);


--
-- Name: idx_eod_ppka_stub_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_eod_ppka_stub_date ON public.eod_ppka_stub_journals USING btree (business_date);


--
-- Name: idx_eod_ppka_stub_eod; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_eod_ppka_stub_eod ON public.eod_ppka_stub_journals USING btree (eod_run_id);


--
-- Name: idx_eod_ppka_stub_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_eod_ppka_stub_loan ON public.eod_ppka_stub_journals USING btree (loan_contract_id);


--
-- Name: idx_eod_runs_business_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_eod_runs_business_date ON public.eod_runs USING btree (business_date);


--
-- Name: idx_eod_runs_started; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_eod_runs_started ON public.eod_runs USING btree (started_at DESC);


--
-- Name: idx_installment_eod_snap_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_installment_eod_snap_date ON public.installment_eod_snapshots USING btree (business_date);


--
-- Name: idx_installment_eod_snap_eod; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_installment_eod_snap_eod ON public.installment_eod_snapshots USING btree (eod_run_id);


--
-- Name: idx_installment_eod_snap_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_installment_eod_snap_loan ON public.installment_eod_snapshots USING btree (loan_contract_id);


--
-- Name: idx_installment_jt; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_installment_jt ON public.installment_schedules USING btree (tgl_jatuh_tempo);


--
-- Name: idx_installment_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_installment_loan ON public.installment_schedules USING btree (loan_contract_id);


--
-- Name: idx_journal_entries_business_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_journal_entries_business_date ON public.journal_entries USING btree (business_date);


--
-- Name: idx_journal_entries_created_by; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_journal_entries_created_by ON public.journal_entries USING btree (created_by_user_id);


--
-- Name: idx_journal_entries_event_type; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_journal_entries_event_type ON public.journal_entries USING btree (event_type);


--
-- Name: idx_journal_entries_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_journal_entries_loan ON public.journal_entries USING btree (loan_contract_id);


--
-- Name: idx_journal_entries_source; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_journal_entries_source ON public.journal_entries USING btree (source_type, source_id);


--
-- Name: idx_journal_lines_coa; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_journal_lines_coa ON public.journal_lines USING btree (coa_id);


--
-- Name: idx_journal_lines_entry; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_journal_lines_entry ON public.journal_lines USING btree (journal_entry_id);


--
-- Name: idx_loan_contract_biaya_jenis; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_contract_biaya_jenis ON public.loan_contract_biaya USING btree (master_kredit_jenis_biaya_id);


--
-- Name: idx_loan_contract_biaya_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_contract_biaya_loan ON public.loan_contract_biaya USING btree (loan_contract_id);


--
-- Name: idx_loan_contracts_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_contracts_created ON public.loan_contracts USING btree (created_at DESC);


--
-- Name: idx_loan_contracts_debtor; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_contracts_debtor ON public.loan_contracts USING btree (debtor_id);


--
-- Name: idx_loan_contracts_product; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_contracts_product ON public.loan_contracts USING btree (product_id);


--
-- Name: idx_loan_contracts_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_contracts_status ON public.loan_contracts USING btree (status);


--
-- Name: idx_loan_fee_amort_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_fee_amort_loan ON public.loan_fee_amort_states USING btree (loan_contract_id);


--
-- Name: idx_loan_fee_amort_sisa; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_fee_amort_sisa ON public.loan_fee_amort_states USING btree (loan_contract_id) WHERE (sisa_belum_diamor > (0)::numeric);


--
-- Name: idx_loan_fee_amort_steps_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_fee_amort_steps_date ON public.loan_fee_amort_steps USING btree (business_date);


--
-- Name: idx_loan_fee_amort_steps_eod; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_fee_amort_steps_eod ON public.loan_fee_amort_steps USING btree (eod_run_id);


--
-- Name: idx_loan_fee_amort_steps_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_loan_fee_amort_steps_loan ON public.loan_fee_amort_steps USING btree (loan_contract_id);


--
-- Name: idx_master_kredit_jenis_biaya_aktif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_master_kredit_jenis_biaya_aktif ON public.master_kredit_jenis_biaya USING btree (is_aktif);


--
-- Name: idx_master_transaksi_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_master_transaksi_user ON public.master_transaksi_coa_maps USING btree (user_id);


--
-- Name: idx_otor_req_assignee_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_otor_req_assignee_status ON public.otorisasi_requests USING btree (assignee_user_id, status);


--
-- Name: idx_otor_req_jenis_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_otor_req_jenis_status ON public.otorisasi_requests USING btree (jenis, status);


--
-- Name: idx_otor_req_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_otor_req_loan ON public.otorisasi_requests USING btree (loan_contract_id);


--
-- Name: idx_otor_req_pengaju; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_otor_req_pengaju ON public.otorisasi_requests USING btree (user_pengaju_id);


--
-- Name: idx_otor_snap_request; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_otor_snap_request ON public.otorisasi_snapshots USING btree (otorisasi_request_id);


--
-- Name: idx_product_jenis_biaya_product; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_jenis_biaya_product ON public.product_jenis_biaya USING btree (product_id);


--
-- Name: idx_products_aktif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_products_aktif ON public.products USING btree (aktif);


--
-- Name: idx_security_audit_events_created_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_security_audit_events_created_at ON public.security_audit_events USING btree (created_at DESC);


--
-- Name: idx_security_audit_events_event_type; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_security_audit_events_event_type ON public.security_audit_events USING btree (event_type);


--
-- Name: idx_security_audit_events_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_security_audit_events_user_id ON public.security_audit_events USING btree (user_id);


--
-- Name: idx_transaksi_deposit_rev_deposit; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposit_rev_deposit ON public.transaksi_deposit_reversals USING btree (deposit_id);


--
-- Name: idx_transaksi_deposit_rev_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposit_rev_loan ON public.transaksi_deposit_reversals USING btree (loan_contract_id);


--
-- Name: idx_transaksi_deposit_rev_otor; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposit_rev_otor ON public.transaksi_deposit_reversals USING btree (otorisasi_request_id);


--
-- Name: idx_transaksi_deposit_rev_pengaju; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposit_rev_pengaju ON public.transaksi_deposit_reversals USING btree (user_pengaju_id);


--
-- Name: idx_transaksi_deposit_rev_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposit_rev_status ON public.transaksi_deposit_reversals USING btree (status);


--
-- Name: idx_transaksi_deposits_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposits_loan ON public.transaksi_deposits USING btree (loan_contract_id);


--
-- Name: idx_transaksi_deposits_norek; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposits_norek ON public.transaksi_deposits USING btree (nomor_rekening_kredit);


--
-- Name: idx_transaksi_deposits_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposits_status ON public.transaksi_deposits USING btree (status);


--
-- Name: idx_transaksi_deposits_user_tgl; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_deposits_user_tgl ON public.transaksi_deposits USING btree (user_transaksi_id, tanggal_setor);


--
-- Name: idx_transaksi_ep_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_ep_loan ON public.transaksi_early_payoffs USING btree (loan_contract_id);


--
-- Name: idx_transaksi_ep_norek; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_ep_norek ON public.transaksi_early_payoffs USING btree (nomor_rekening_kredit);


--
-- Name: idx_transaksi_ep_otor; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_ep_otor ON public.transaksi_early_payoffs USING btree (otorisasi_request_id);


--
-- Name: idx_transaksi_ep_pengaju; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_ep_pengaju ON public.transaksi_early_payoffs USING btree (user_pengaju_id);


--
-- Name: idx_transaksi_ep_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_ep_status ON public.transaksi_early_payoffs USING btree (status);


--
-- Name: idx_transaksi_expenses_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_expenses_loan ON public.transaksi_expenses USING btree (loan_contract_id);


--
-- Name: idx_transaksi_expenses_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_expenses_status ON public.transaksi_expenses USING btree (status);


--
-- Name: idx_transaksi_expenses_user_tgl; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_expenses_user_tgl ON public.transaksi_expenses USING btree (user_transaksi_id, tanggal_transaksi);


--
-- Name: idx_transaksi_incomes_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_incomes_loan ON public.transaksi_incomes USING btree (loan_contract_id);


--
-- Name: idx_transaksi_incomes_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_incomes_status ON public.transaksi_incomes USING btree (status);


--
-- Name: idx_transaksi_incomes_user_tgl; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_incomes_user_tgl ON public.transaksi_incomes USING btree (user_transaksi_id, tanggal_transaksi);


--
-- Name: idx_transaksi_kas_kasanah_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_kas_kasanah_status ON public.transaksi_kas_kasanah USING btree (status);


--
-- Name: idx_transaksi_kas_kasanah_user_tgl; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_kas_kasanah_user_tgl ON public.transaksi_kas_kasanah USING btree (user_transaksi_id, tanggal_transaksi);


--
-- Name: idx_transaksi_ledger_lokal_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_ledger_lokal_status ON public.transaksi_ledger_lokal USING btree (status);


--
-- Name: idx_transaksi_ledger_lokal_user_tgl; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_ledger_lokal_user_tgl ON public.transaksi_ledger_lokal USING btree (user_transaksi_id, tanggal_transaksi);


--
-- Name: idx_transaksi_reversals_otor; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_reversals_otor ON public.transaksi_reversals USING btree (otorisasi_request_id);


--
-- Name: idx_transaksi_reversals_pengaju; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_reversals_pengaju ON public.transaksi_reversals USING btree (user_pengaju_id);


--
-- Name: idx_transaksi_reversals_source; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_reversals_source ON public.transaksi_reversals USING btree (source_table, source_id);


--
-- Name: idx_transaksi_reversals_source_kode; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_reversals_source_kode ON public.transaksi_reversals USING btree (source_kode_transaksi);


--
-- Name: idx_transaksi_reversals_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_reversals_status ON public.transaksi_reversals USING btree (status);


--
-- Name: idx_transaksi_transfers_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_transfers_status ON public.transaksi_transfers USING btree (status);


--
-- Name: idx_transaksi_transfers_sumber; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_transfers_sumber ON public.transaksi_transfers USING btree (loan_contract_id_sumber);


--
-- Name: idx_transaksi_transfers_tujuan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_transfers_tujuan ON public.transaksi_transfers USING btree (loan_contract_id_tujuan);


--
-- Name: idx_transaksi_transfers_user_tgl; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_transfers_user_tgl ON public.transaksi_transfers USING btree (user_transaksi_id, tanggal_transfer);


--
-- Name: idx_transaksi_withdrawals_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_withdrawals_loan ON public.transaksi_withdrawals USING btree (loan_contract_id);


--
-- Name: idx_transaksi_withdrawals_norek; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_withdrawals_norek ON public.transaksi_withdrawals USING btree (nomor_rekening_kredit);


--
-- Name: idx_transaksi_withdrawals_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_withdrawals_status ON public.transaksi_withdrawals USING btree (status);


--
-- Name: idx_transaksi_withdrawals_user_tgl; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaksi_withdrawals_user_tgl ON public.transaksi_withdrawals USING btree (user_transaksi_id, tanggal_tarik);


--
-- Name: idx_user_calendar_notes_user_range; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_calendar_notes_user_range ON public.user_calendar_notes USING btree (user_id, note_date);


--
-- Name: idx_user_hak_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_hak_user_id ON public.user_hak_otorisasi USING btree (user_id);


--
-- Name: idx_user_menus_menu_code; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_menus_menu_code ON public.user_menus USING btree (menu_code);


--
-- Name: idx_user_menus_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_menus_user_id ON public.user_menus USING btree (user_id);


--
-- Name: idx_users_account_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_account_status ON public.users USING btree (account_status);


--
-- Name: idx_users_role_label; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_role_label ON public.users USING btree (role_label);


--
-- Name: idx_users_username; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_username ON public.users USING btree (username);


--
-- Name: idx_wilayah_level; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_wilayah_level ON public.wilayah USING btree (level);


--
-- Name: idx_wilayah_parent; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_wilayah_parent ON public.wilayah USING btree (parent_id);


--
-- Name: uq_coa_laba_rugi_singleton; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_coa_laba_rugi_singleton ON public.chart_of_accounts USING btree (is_coa_laba_rugi) WHERE (is_coa_laba_rugi = true);


--
-- Name: uq_eod_runs_success_date; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_eod_runs_success_date ON public.eod_runs USING btree (business_date) WHERE ((status)::text = 'SUCCESS'::text);


--
-- Name: uq_master_kredit_jenis_nama_ci; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_master_kredit_jenis_nama_ci ON public.master_kredit_jenis_biaya USING btree (lower(TRIM(BOTH FROM nama)));


--
-- Name: uq_otor_req_menunggu_loan_dropping; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_otor_req_menunggu_loan_dropping ON public.otorisasi_requests USING btree (loan_contract_id) WHERE (((status)::text = 'MENUNGGU'::text) AND ((jenis)::text = 'DROPPING_KREDIT'::text) AND (loan_contract_id IS NOT NULL));


--
-- Name: uq_transaksi_deposit_rev_menunggu; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_deposit_rev_menunggu ON public.transaksi_deposit_reversals USING btree (deposit_id) WHERE ((status)::text = 'MENUNGGU_OTOR'::text);


--
-- Name: uq_transaksi_deposit_rev_posted; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_deposit_rev_posted ON public.transaksi_deposit_reversals USING btree (deposit_id) WHERE ((status)::text = 'POSTED'::text);


--
-- Name: uq_transaksi_deposits_kode; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_deposits_kode ON public.transaksi_deposits USING btree (kode_transaksi) WHERE (kode_transaksi IS NOT NULL);


--
-- Name: uq_transaksi_ep_menunggu_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_ep_menunggu_loan ON public.transaksi_early_payoffs USING btree (loan_contract_id) WHERE ((status)::text = 'MENUNGGU_OTOR'::text);


--
-- Name: uq_transaksi_ep_posted_loan; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_ep_posted_loan ON public.transaksi_early_payoffs USING btree (loan_contract_id) WHERE ((status)::text = 'POSTED'::text);


--
-- Name: uq_transaksi_expenses_kode; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_expenses_kode ON public.transaksi_expenses USING btree (kode_transaksi) WHERE (kode_transaksi IS NOT NULL);


--
-- Name: uq_transaksi_incomes_kode; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_incomes_kode ON public.transaksi_incomes USING btree (kode_transaksi) WHERE (kode_transaksi IS NOT NULL);


--
-- Name: uq_transaksi_kas_kasanah_kode; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_kas_kasanah_kode ON public.transaksi_kas_kasanah USING btree (kode_transaksi) WHERE (kode_transaksi IS NOT NULL);


--
-- Name: uq_transaksi_ledger_lokal_kode; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_ledger_lokal_kode ON public.transaksi_ledger_lokal USING btree (kode_transaksi) WHERE (kode_transaksi IS NOT NULL);


--
-- Name: uq_transaksi_rev_menunggu_source; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_rev_menunggu_source ON public.transaksi_reversals USING btree (source_table, source_id) WHERE ((status)::text = 'MENUNGGU_OTOR'::text);


--
-- Name: uq_transaksi_rev_posted_source; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_rev_posted_source ON public.transaksi_reversals USING btree (source_table, source_id) WHERE ((status)::text = 'POSTED'::text);


--
-- Name: uq_transaksi_transfers_kode; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_transfers_kode ON public.transaksi_transfers USING btree (kode_transaksi) WHERE (kode_transaksi IS NOT NULL);


--
-- Name: uq_transaksi_withdrawals_kode; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_transaksi_withdrawals_kode ON public.transaksi_withdrawals USING btree (kode_transaksi) WHERE (kode_transaksi IS NOT NULL);


--
-- Name: uq_users_nik; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_users_nik ON public.users USING btree (nik) WHERE (nik IS NOT NULL);


--
-- Name: activation_stub_journals activation_stub_journals_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.activation_stub_journals
    ADD CONSTRAINT activation_stub_journals_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: agunan_foto agunan_foto_agunan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.agunan_foto
    ADD CONSTRAINT agunan_foto_agunan_id_fkey FOREIGN KEY (agunan_id) REFERENCES public.agunan(id) ON DELETE CASCADE;


--
-- Name: agunan agunan_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.agunan
    ADD CONSTRAINT agunan_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: auto_debet_allocations auto_debet_allocations_eod_run_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auto_debet_allocations
    ADD CONSTRAINT auto_debet_allocations_eod_run_id_fkey FOREIGN KEY (eod_run_id) REFERENCES public.eod_runs(id);


--
-- Name: auto_debet_allocations auto_debet_allocations_installment_schedule_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auto_debet_allocations
    ADD CONSTRAINT auto_debet_allocations_installment_schedule_id_fkey FOREIGN KEY (installment_schedule_id) REFERENCES public.installment_schedules(id);


--
-- Name: auto_debet_allocations auto_debet_allocations_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auto_debet_allocations
    ADD CONSTRAINT auto_debet_allocations_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: contract_balances contract_balances_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contract_balances
    ADD CONSTRAINT contract_balances_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: dashboard_chat_messages dashboard_chat_messages_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.dashboard_chat_messages
    ADD CONSTRAINT dashboard_chat_messages_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: debitur debitur_dom_kabkota_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_dom_kabkota_id_fkey FOREIGN KEY (dom_kabkota_id) REFERENCES public.wilayah(id);


--
-- Name: debitur debitur_dom_kecamatan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_dom_kecamatan_id_fkey FOREIGN KEY (dom_kecamatan_id) REFERENCES public.wilayah(id);


--
-- Name: debitur debitur_dom_kelurahan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_dom_kelurahan_id_fkey FOREIGN KEY (dom_kelurahan_id) REFERENCES public.wilayah(id);


--
-- Name: debitur debitur_dom_provinsi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_dom_provinsi_id_fkey FOREIGN KEY (dom_provinsi_id) REFERENCES public.wilayah(id);


--
-- Name: debitur_kontak_darurat debitur_kontak_darurat_debitur_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur_kontak_darurat
    ADD CONSTRAINT debitur_kontak_darurat_debitur_id_fkey FOREIGN KEY (debitur_id) REFERENCES public.debitur(id) ON DELETE CASCADE;


--
-- Name: debitur debitur_ktp_kabkota_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_ktp_kabkota_id_fkey FOREIGN KEY (ktp_kabkota_id) REFERENCES public.wilayah(id);


--
-- Name: debitur debitur_ktp_kecamatan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_ktp_kecamatan_id_fkey FOREIGN KEY (ktp_kecamatan_id) REFERENCES public.wilayah(id);


--
-- Name: debitur debitur_ktp_kelurahan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_ktp_kelurahan_id_fkey FOREIGN KEY (ktp_kelurahan_id) REFERENCES public.wilayah(id);


--
-- Name: debitur debitur_ktp_provinsi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.debitur
    ADD CONSTRAINT debitur_ktp_provinsi_id_fkey FOREIGN KEY (ktp_provinsi_id) REFERENCES public.wilayah(id);


--
-- Name: eod_ppka_stub_journals eod_ppka_stub_journals_eod_run_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eod_ppka_stub_journals
    ADD CONSTRAINT eod_ppka_stub_journals_eod_run_id_fkey FOREIGN KEY (eod_run_id) REFERENCES public.eod_runs(id);


--
-- Name: eod_ppka_stub_journals eod_ppka_stub_journals_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eod_ppka_stub_journals
    ADD CONSTRAINT eod_ppka_stub_journals_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: eod_runs eod_runs_triggered_by_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eod_runs
    ADD CONSTRAINT eod_runs_triggered_by_user_id_fkey FOREIGN KEY (triggered_by_user_id) REFERENCES public.users(id);


--
-- Name: chart_of_accounts fk_coa_parent; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chart_of_accounts
    ADD CONSTRAINT fk_coa_parent FOREIGN KEY (parent_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: kolektibilitas_ppka_coa fk_kolektibilitas_ppka_coa_aset; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kolektibilitas_ppka_coa
    ADD CONSTRAINT fk_kolektibilitas_ppka_coa_aset FOREIGN KEY (coa_aset_pencadangan_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: kolektibilitas_ppka_coa fk_kolektibilitas_ppka_coa_beban; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kolektibilitas_ppka_coa
    ADD CONSTRAINT fk_kolektibilitas_ppka_coa_beban FOREIGN KEY (coa_beban_pencadangan_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: kolektibilitas_ppka_coa fk_kolektibilitas_ppka_coa_pendapatan; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kolektibilitas_ppka_coa
    ADD CONSTRAINT fk_kolektibilitas_ppka_coa_pendapatan FOREIGN KEY (coa_pendapatan_pemulihan_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: otorisasi_requests fk_otor_req_assignee; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_requests
    ADD CONSTRAINT fk_otor_req_assignee FOREIGN KEY (assignee_user_id) REFERENCES public.users(id);


--
-- Name: otorisasi_requests fk_otor_req_loan; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_requests
    ADD CONSTRAINT fk_otor_req_loan FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: otorisasi_requests fk_otor_req_pengaju; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_requests
    ADD CONSTRAINT fk_otor_req_pengaju FOREIGN KEY (user_pengaju_id) REFERENCES public.users(id);


--
-- Name: otorisasi_snapshots fk_otor_snap_otor; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_snapshots
    ADD CONSTRAINT fk_otor_snap_otor FOREIGN KEY (user_otor_id) REFERENCES public.users(id);


--
-- Name: otorisasi_snapshots fk_otor_snap_pengaju; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_snapshots
    ADD CONSTRAINT fk_otor_snap_pengaju FOREIGN KEY (user_pengaju_id) REFERENCES public.users(id);


--
-- Name: otorisasi_snapshots fk_otor_snap_request; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.otorisasi_snapshots
    ADD CONSTRAINT fk_otor_snap_request FOREIGN KEY (otorisasi_request_id) REFERENCES public.otorisasi_requests(id);


--
-- Name: user_hak_otorisasi fk_user_hak_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_hak_otorisasi
    ADD CONSTRAINT fk_user_hak_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: user_limits fk_user_limits_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_limits
    ADD CONSTRAINT fk_user_limits_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: user_menus fk_user_menus_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_menus
    ADD CONSTRAINT fk_user_menus_user FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: gl_balances gl_balances_coa_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.gl_balances
    ADD CONSTRAINT gl_balances_coa_id_fkey FOREIGN KEY (coa_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: installment_eod_snapshots installment_eod_snapshots_eod_run_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_eod_snapshots
    ADD CONSTRAINT installment_eod_snapshots_eod_run_id_fkey FOREIGN KEY (eod_run_id) REFERENCES public.eod_runs(id);


--
-- Name: installment_eod_snapshots installment_eod_snapshots_installment_schedule_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_eod_snapshots
    ADD CONSTRAINT installment_eod_snapshots_installment_schedule_id_fkey FOREIGN KEY (installment_schedule_id) REFERENCES public.installment_schedules(id);


--
-- Name: installment_eod_snapshots installment_eod_snapshots_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_eod_snapshots
    ADD CONSTRAINT installment_eod_snapshots_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: installment_schedules installment_schedules_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.installment_schedules
    ADD CONSTRAINT installment_schedules_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: journal_entries journal_entries_created_by_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.journal_entries
    ADD CONSTRAINT journal_entries_created_by_user_id_fkey FOREIGN KEY (created_by_user_id) REFERENCES public.users(id);


--
-- Name: journal_lines journal_lines_coa_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.journal_lines
    ADD CONSTRAINT journal_lines_coa_id_fkey FOREIGN KEY (coa_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: journal_lines journal_lines_journal_entry_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.journal_lines
    ADD CONSTRAINT journal_lines_journal_entry_id_fkey FOREIGN KEY (journal_entry_id) REFERENCES public.journal_entries(id) ON DELETE CASCADE;


--
-- Name: loan_contract_biaya loan_contract_biaya_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contract_biaya
    ADD CONSTRAINT loan_contract_biaya_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id) ON DELETE CASCADE;


--
-- Name: loan_contract_biaya loan_contract_biaya_master_kredit_jenis_biaya_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contract_biaya
    ADD CONSTRAINT loan_contract_biaya_master_kredit_jenis_biaya_id_fkey FOREIGN KEY (master_kredit_jenis_biaya_id) REFERENCES public.master_kredit_jenis_biaya(id);


--
-- Name: loan_contracts loan_contracts_debtor_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contracts
    ADD CONSTRAINT loan_contracts_debtor_id_fkey FOREIGN KEY (debtor_id) REFERENCES public.debitur(id);


--
-- Name: loan_contracts loan_contracts_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_contracts
    ADD CONSTRAINT loan_contracts_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id);


--
-- Name: loan_fee_amort_states loan_fee_amort_states_loan_contract_biaya_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_states
    ADD CONSTRAINT loan_fee_amort_states_loan_contract_biaya_id_fkey FOREIGN KEY (loan_contract_biaya_id) REFERENCES public.loan_contract_biaya(id);


--
-- Name: loan_fee_amort_states loan_fee_amort_states_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_states
    ADD CONSTRAINT loan_fee_amort_states_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: loan_fee_amort_steps loan_fee_amort_steps_eod_run_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_steps
    ADD CONSTRAINT loan_fee_amort_steps_eod_run_id_fkey FOREIGN KEY (eod_run_id) REFERENCES public.eod_runs(id);


--
-- Name: loan_fee_amort_steps loan_fee_amort_steps_loan_contract_biaya_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_steps
    ADD CONSTRAINT loan_fee_amort_steps_loan_contract_biaya_id_fkey FOREIGN KEY (loan_contract_biaya_id) REFERENCES public.loan_contract_biaya(id);


--
-- Name: loan_fee_amort_steps loan_fee_amort_steps_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_steps
    ADD CONSTRAINT loan_fee_amort_steps_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: loan_fee_amort_steps loan_fee_amort_steps_loan_fee_amort_state_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.loan_fee_amort_steps
    ADD CONSTRAINT loan_fee_amort_steps_loan_fee_amort_state_id_fkey FOREIGN KEY (loan_fee_amort_state_id) REFERENCES public.loan_fee_amort_states(id);


--
-- Name: master_kredit_jenis_biaya master_kredit_jenis_biaya_pair1_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_kredit_jenis_biaya
    ADD CONSTRAINT master_kredit_jenis_biaya_pair1_coa_credit_id_fkey FOREIGN KEY (pair1_coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: master_kredit_jenis_biaya master_kredit_jenis_biaya_pair1_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_kredit_jenis_biaya
    ADD CONSTRAINT master_kredit_jenis_biaya_pair1_coa_debit_id_fkey FOREIGN KEY (pair1_coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: master_kredit_jenis_biaya master_kredit_jenis_biaya_pair2_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_kredit_jenis_biaya
    ADD CONSTRAINT master_kredit_jenis_biaya_pair2_coa_credit_id_fkey FOREIGN KEY (pair2_coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: master_kredit_jenis_biaya master_kredit_jenis_biaya_pair2_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_kredit_jenis_biaya
    ADD CONSTRAINT master_kredit_jenis_biaya_pair2_coa_debit_id_fkey FOREIGN KEY (pair2_coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: master_transaksi_coa_maps master_transaksi_coa_maps_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_coa_maps
    ADD CONSTRAINT master_transaksi_coa_maps_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: master_transaksi_coa_maps master_transaksi_coa_maps_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_coa_maps
    ADD CONSTRAINT master_transaksi_coa_maps_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: master_transaksi_coa_maps master_transaksi_coa_maps_updated_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_coa_maps
    ADD CONSTRAINT master_transaksi_coa_maps_updated_by_fkey FOREIGN KEY (updated_by) REFERENCES public.users(id);


--
-- Name: master_transaksi_coa_maps master_transaksi_coa_maps_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_coa_maps
    ADD CONSTRAINT master_transaksi_coa_maps_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: master_transaksi_globals master_transaksi_globals_titipan_nasabah_coa_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_globals
    ADD CONSTRAINT master_transaksi_globals_titipan_nasabah_coa_id_fkey FOREIGN KEY (titipan_nasabah_coa_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: master_transaksi_globals master_transaksi_globals_updated_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.master_transaksi_globals
    ADD CONSTRAINT master_transaksi_globals_updated_by_fkey FOREIGN KEY (updated_by) REFERENCES public.users(id);


--
-- Name: product_jenis_biaya product_jenis_biaya_jenis_biaya_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_jenis_biaya
    ADD CONSTRAINT product_jenis_biaya_jenis_biaya_id_fkey FOREIGN KEY (jenis_biaya_id) REFERENCES public.master_kredit_jenis_biaya(id);


--
-- Name: product_jenis_biaya product_jenis_biaya_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_jenis_biaya
    ADD CONSTRAINT product_jenis_biaya_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: products products_bunga_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_bunga_coa_credit_id_fkey FOREIGN KEY (bunga_coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: products products_bunga_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_bunga_coa_debit_id_fkey FOREIGN KEY (bunga_coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: products products_denda_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_denda_coa_credit_id_fkey FOREIGN KEY (denda_coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: products products_denda_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_denda_coa_debit_id_fkey FOREIGN KEY (denda_coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: products products_penalty_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_penalty_coa_credit_id_fkey FOREIGN KEY (penalty_coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: products products_penalty_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_penalty_coa_debit_id_fkey FOREIGN KEY (penalty_coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: products products_pokok_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_pokok_coa_credit_id_fkey FOREIGN KEY (pokok_coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: products products_pokok_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_pokok_coa_debit_id_fkey FOREIGN KEY (pokok_coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_deposit_reversals transaksi_deposit_reversals_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposit_reversals
    ADD CONSTRAINT transaksi_deposit_reversals_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_deposit_reversals transaksi_deposit_reversals_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposit_reversals
    ADD CONSTRAINT transaksi_deposit_reversals_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_deposit_reversals transaksi_deposit_reversals_deposit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposit_reversals
    ADD CONSTRAINT transaksi_deposit_reversals_deposit_id_fkey FOREIGN KEY (deposit_id) REFERENCES public.transaksi_deposits(id);


--
-- Name: transaksi_deposit_reversals transaksi_deposit_reversals_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposit_reversals
    ADD CONSTRAINT transaksi_deposit_reversals_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: transaksi_deposit_reversals transaksi_deposit_reversals_user_pengaju_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposit_reversals
    ADD CONSTRAINT transaksi_deposit_reversals_user_pengaju_id_fkey FOREIGN KEY (user_pengaju_id) REFERENCES public.users(id);


--
-- Name: transaksi_deposits transaksi_deposits_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposits
    ADD CONSTRAINT transaksi_deposits_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_deposits transaksi_deposits_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposits
    ADD CONSTRAINT transaksi_deposits_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_deposits transaksi_deposits_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposits
    ADD CONSTRAINT transaksi_deposits_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: transaksi_deposits transaksi_deposits_user_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_deposits
    ADD CONSTRAINT transaksi_deposits_user_transaksi_id_fkey FOREIGN KEY (user_transaksi_id) REFERENCES public.users(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_coa_credit_bunga_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_coa_credit_bunga_id_fkey FOREIGN KEY (coa_credit_bunga_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_coa_credit_denda_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_coa_credit_denda_id_fkey FOREIGN KEY (coa_credit_denda_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_coa_credit_penalty_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_coa_credit_penalty_id_fkey FOREIGN KEY (coa_credit_penalty_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_coa_credit_pokok_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_coa_credit_pokok_id_fkey FOREIGN KEY (coa_credit_pokok_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_coa_debit_bunga_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_coa_debit_bunga_id_fkey FOREIGN KEY (coa_debit_bunga_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_coa_debit_denda_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_coa_debit_denda_id_fkey FOREIGN KEY (coa_debit_denda_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_coa_debit_penalty_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_coa_debit_penalty_id_fkey FOREIGN KEY (coa_debit_penalty_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_coa_debit_pokok_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_coa_debit_pokok_id_fkey FOREIGN KEY (coa_debit_pokok_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: transaksi_early_payoffs transaksi_early_payoffs_user_pengaju_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_early_payoffs
    ADD CONSTRAINT transaksi_early_payoffs_user_pengaju_id_fkey FOREIGN KEY (user_pengaju_id) REFERENCES public.users(id);


--
-- Name: transaksi_expenses transaksi_expenses_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_expenses
    ADD CONSTRAINT transaksi_expenses_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_expenses transaksi_expenses_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_expenses
    ADD CONSTRAINT transaksi_expenses_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_expenses transaksi_expenses_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_expenses
    ADD CONSTRAINT transaksi_expenses_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: transaksi_expenses transaksi_expenses_user_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_expenses
    ADD CONSTRAINT transaksi_expenses_user_transaksi_id_fkey FOREIGN KEY (user_transaksi_id) REFERENCES public.users(id);


--
-- Name: transaksi_incomes transaksi_incomes_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_incomes
    ADD CONSTRAINT transaksi_incomes_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_incomes transaksi_incomes_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_incomes
    ADD CONSTRAINT transaksi_incomes_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_incomes transaksi_incomes_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_incomes
    ADD CONSTRAINT transaksi_incomes_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: transaksi_incomes transaksi_incomes_user_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_incomes
    ADD CONSTRAINT transaksi_incomes_user_transaksi_id_fkey FOREIGN KEY (user_transaksi_id) REFERENCES public.users(id);


--
-- Name: transaksi_kas_kasanah transaksi_kas_kasanah_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_kas_kasanah
    ADD CONSTRAINT transaksi_kas_kasanah_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_kas_kasanah transaksi_kas_kasanah_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_kas_kasanah
    ADD CONSTRAINT transaksi_kas_kasanah_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_kas_kasanah transaksi_kas_kasanah_user_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_kas_kasanah
    ADD CONSTRAINT transaksi_kas_kasanah_user_transaksi_id_fkey FOREIGN KEY (user_transaksi_id) REFERENCES public.users(id);


--
-- Name: transaksi_ledger_lokal transaksi_ledger_lokal_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_ledger_lokal
    ADD CONSTRAINT transaksi_ledger_lokal_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_ledger_lokal transaksi_ledger_lokal_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_ledger_lokal
    ADD CONSTRAINT transaksi_ledger_lokal_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_ledger_lokal transaksi_ledger_lokal_user_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_ledger_lokal
    ADD CONSTRAINT transaksi_ledger_lokal_user_transaksi_id_fkey FOREIGN KEY (user_transaksi_id) REFERENCES public.users(id);


--
-- Name: transaksi_reversals transaksi_reversals_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_reversals
    ADD CONSTRAINT transaksi_reversals_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_reversals transaksi_reversals_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_reversals
    ADD CONSTRAINT transaksi_reversals_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_reversals transaksi_reversals_user_pengaju_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_reversals
    ADD CONSTRAINT transaksi_reversals_user_pengaju_id_fkey FOREIGN KEY (user_pengaju_id) REFERENCES public.users(id);


--
-- Name: transaksi_transfers transaksi_transfers_coa_titipan_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_transfers
    ADD CONSTRAINT transaksi_transfers_coa_titipan_id_fkey FOREIGN KEY (coa_titipan_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_transfers transaksi_transfers_loan_contract_id_sumber_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_transfers
    ADD CONSTRAINT transaksi_transfers_loan_contract_id_sumber_fkey FOREIGN KEY (loan_contract_id_sumber) REFERENCES public.loan_contracts(id);


--
-- Name: transaksi_transfers transaksi_transfers_loan_contract_id_tujuan_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_transfers
    ADD CONSTRAINT transaksi_transfers_loan_contract_id_tujuan_fkey FOREIGN KEY (loan_contract_id_tujuan) REFERENCES public.loan_contracts(id);


--
-- Name: transaksi_transfers transaksi_transfers_user_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_transfers
    ADD CONSTRAINT transaksi_transfers_user_transaksi_id_fkey FOREIGN KEY (user_transaksi_id) REFERENCES public.users(id);


--
-- Name: transaksi_withdrawals transaksi_withdrawals_coa_credit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_withdrawals
    ADD CONSTRAINT transaksi_withdrawals_coa_credit_id_fkey FOREIGN KEY (coa_credit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_withdrawals transaksi_withdrawals_coa_debit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_withdrawals
    ADD CONSTRAINT transaksi_withdrawals_coa_debit_id_fkey FOREIGN KEY (coa_debit_id) REFERENCES public.chart_of_accounts(id);


--
-- Name: transaksi_withdrawals transaksi_withdrawals_loan_contract_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_withdrawals
    ADD CONSTRAINT transaksi_withdrawals_loan_contract_id_fkey FOREIGN KEY (loan_contract_id) REFERENCES public.loan_contracts(id);


--
-- Name: transaksi_withdrawals transaksi_withdrawals_user_transaksi_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaksi_withdrawals
    ADD CONSTRAINT transaksi_withdrawals_user_transaksi_id_fkey FOREIGN KEY (user_transaksi_id) REFERENCES public.users(id);


--
-- Name: user_calendar_notes user_calendar_notes_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_calendar_notes
    ADD CONSTRAINT user_calendar_notes_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: user_sticky_notes user_sticky_notes_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_sticky_notes
    ADD CONSTRAINT user_sticky_notes_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: wilayah wilayah_parent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.wilayah
    ADD CONSTRAINT wilayah_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES public.wilayah(id);


--
-- PostgreSQL database dump complete
--

\unrestrict pRB7aboWdktisc5XZpJ5yapBoZTzSHzHpfGn6UYOOsz7b6CX8SxFRrDbjmt6dvy

