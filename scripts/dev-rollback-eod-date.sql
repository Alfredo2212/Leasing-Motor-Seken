-- =============================================================================
-- DEV ONLY — Rollback satu EOD SUCCESS (default use case: YYYY-12-31)
-- Dipanggil dari scripts/dev-rollback-eod-date.sh
--
-- Session GUCs (wajib di-set sebelum \i):
--   SET LOCAL motokredit.rollback_eod_date = 'YYYY-MM-DD';
--   SET LOCAL motokredit.rollback_execute  = '0' | '1'
--     0 = preflight + hitung dampak, lalu ROLLBACK (dry-run)
--     1 = jalankan rollback penuh + COMMIT
-- =============================================================================

\set ON_ERROR_STOP on

BEGIN;

DO $rollback$
DECLARE
  v_eod_date        date;
  v_next_date       date;
  v_prev_date       date;
  v_execute         boolean;
  v_sys_date        date;
  v_day_status      text;
  v_run_id          bigint;
  v_success_cnt     int;
  v_journal_ge      int;
  v_alloc_cnt       int;
  v_amort_cnt       int;
  v_ppka_cnt        int;
  v_snap_i_cnt      int;
  v_snap_c_cnt      int;
  v_journal_del     int;
  v_d1_snap_i       int;
  v_d1_snap_c       int;
  v_active_loans    int;
  v_missing_d1_i    int;
  v_missing_d1_c    int;
  r                 record;
  v_prev_baris      int;
BEGIN
  v_eod_date := nullif(current_setting('motokredit.rollback_eod_date', true), '')::date;
  IF v_eod_date IS NULL THEN
    RAISE EXCEPTION 'GUC motokredit.rollback_eod_date wajib (YYYY-MM-DD)';
  END IF;
  v_execute := coalesce(nullif(current_setting('motokredit.rollback_execute', true), ''), '0') = '1';
  v_next_date := v_eod_date + 1;
  v_prev_date := v_eod_date - 1;

  RAISE NOTICE '=== DEV rollback EOD % (execute=%) ===', v_eod_date, v_execute;

  -- ---------------------------------------------------------------------------
  -- PREFLIGHT
  -- ---------------------------------------------------------------------------
  SELECT business_date, day_status
    INTO v_sys_date, v_day_status
  FROM system_business_date
  WHERE id = 1
  FOR UPDATE;

  IF v_sys_date IS NULL THEN
    RAISE EXCEPTION 'system_business_date (id=1) tidak ditemukan';
  END IF;

  IF v_sys_date <> v_next_date THEN
    RAISE EXCEPTION
      'Preflight gagal: system_business_date=% (harus EOD_DATE+1 = %). Batalkan.',
      v_sys_date, v_next_date;
  END IF;

  IF v_day_status IS DISTINCT FROM 'CLOSED' THEN
    RAISE EXCEPTION
      'Preflight gagal: day_status=% (diharapkan CLOSED setelah EOD % → tanggal %).',
      v_day_status, v_eod_date, v_next_date;
  END IF;

  SELECT COUNT(*) INTO v_journal_ge
  FROM journal_entries
  WHERE business_date >= v_next_date;

  IF v_journal_ge > 0 THEN
    RAISE EXCEPTION
      'Preflight gagal: ada % jurnal dengan business_date >= % — abort (bukan state SOD belum jalan).',
      v_journal_ge, v_next_date;
  END IF;

  SELECT COUNT(*) INTO v_success_cnt
  FROM eod_runs
  WHERE business_date = v_eod_date
    AND status = 'SUCCESS';

  IF v_success_cnt <> 1 THEN
    RAISE EXCEPTION
      'Preflight gagal: jumlah eod_runs SUCCESS untuk % = % (harus tepat 1).',
      v_eod_date, v_success_cnt;
  END IF;

  SELECT id INTO v_run_id
  FROM eod_runs
  WHERE business_date = v_eod_date
    AND status = 'SUCCESS';

  SELECT COUNT(*) INTO v_alloc_cnt FROM auto_debet_allocations WHERE eod_run_id = v_run_id;
  SELECT COUNT(*) INTO v_amort_cnt FROM loan_fee_amort_steps WHERE eod_run_id = v_run_id;
  SELECT COUNT(*) INTO v_ppka_cnt FROM eod_ppka_stub_journals WHERE eod_run_id = v_run_id;
  SELECT COUNT(*) INTO v_snap_i_cnt FROM installment_eod_snapshots WHERE eod_run_id = v_run_id;
  SELECT COUNT(*) INTO v_snap_c_cnt FROM contract_eod_snapshots WHERE eod_run_id = v_run_id;
  SELECT COUNT(*) INTO v_d1_snap_i FROM installment_eod_snapshots WHERE business_date = v_prev_date;
  SELECT COUNT(*) INTO v_d1_snap_c FROM contract_eod_snapshots WHERE business_date = v_prev_date;

  SELECT COUNT(*) INTO v_active_loans
  FROM loan_contracts
  WHERE status = 'ACTIVE';

  -- Kontrak ACTIVE yang punya baris jadwal tapi tidak ada di snapshot D-1
  SELECT COUNT(*) INTO v_missing_d1_i
  FROM loan_contracts lc
  WHERE lc.status = 'ACTIVE'
    AND EXISTS (
      SELECT 1 FROM installment_schedules s WHERE s.loan_contract_id = lc.id
    )
    AND NOT EXISTS (
      SELECT 1
      FROM installment_eod_snapshots sn
      WHERE sn.business_date = v_prev_date
        AND sn.loan_contract_id = lc.id
    );

  SELECT COUNT(*) INTO v_missing_d1_c
  FROM loan_contracts lc
  WHERE lc.status = 'ACTIVE'
    AND NOT EXISTS (
      SELECT 1
      FROM contract_eod_snapshots sn
      WHERE sn.business_date = v_prev_date
        AND sn.loan_contract_id = lc.id
    );

  RAISE NOTICE 'eod_run_id=%', v_run_id;
  RAISE NOTICE 'allocs=% amort_steps=% ppka_stubs=% snap_inst=% snap_ctr=%',
    v_alloc_cnt, v_amort_cnt, v_ppka_cnt, v_snap_i_cnt, v_snap_c_cnt;
  RAISE NOTICE 'D-1(%) snap_inst=% snap_ctr=% | ACTIVE loans=% missing_d1_inst_loan=% missing_d1_ctr=%',
    v_prev_date, v_d1_snap_i, v_d1_snap_c, v_active_loans, v_missing_d1_i, v_missing_d1_c;

  IF v_d1_snap_i = 0 AND v_active_loans > 0 THEN
    RAISE EXCEPTION
      'Preflight gagal: tidak ada installment_eod_snapshots untuk D-1 (%). '
      'Tanpa snapshot D-1, restore tunggak/denda/status/KOL+KOL CIF tidak aman. Abort.',
      v_prev_date;
  END IF;

  IF v_missing_d1_i > 0 THEN
    RAISE EXCEPTION
      'Preflight gagal: % kontrak ACTIVE punya jadwal tanpa snapshot D-1 (%). '
      'Kemungkinan kontrak baru di hari EOD / snapshot hilang. Abort.',
      v_missing_d1_i, v_prev_date;
  END IF;

  IF v_missing_d1_c > 0 THEN
    RAISE WARNING
      'Peringatan: % kontrak ACTIVE tanpa contract_eod_snapshots D-1 (%) — '
      'KOL + KOL CIF kontrak akan di-restore best-effort dari installment snap D-1 '
      '(kol_saat_itu / kol_cif_saat_itu) bila ada.',
      v_missing_d1_c, v_prev_date;
  END IF;

  -- Hitung jurnal EOD yang akan dihapus (eod_run_id NULL di pipeline saat ini)
  SELECT COUNT(*) INTO v_journal_del
  FROM journal_entries je
  WHERE je.business_date = v_eod_date
    AND (
      je.eod_run_id = v_run_id
      OR (
        je.event_type IN ('AUTO_DEBET_POKOK', 'AUTO_DEBET_BUNGA', 'AUTO_DEBET_DENDA')
        AND je.source_type = 'AUTO_DEBET'
        AND je.source_id IN (
          SELECT a.installment_schedule_id
          FROM auto_debet_allocations a
          WHERE a.eod_run_id = v_run_id
        )
      )
      OR (
        je.event_type = 'LOAN_FEE_AMORT'
        AND je.source_type = 'LOAN_FEE_AMORT_STEP'
        AND je.source_id IN (
          SELECT s.id FROM loan_fee_amort_steps s WHERE s.eod_run_id = v_run_id
        )
      )
      OR (
        je.event_type IN ('PPKA_FORM', 'PPKA_ADJUST')
        AND je.source_type = 'EOD_PPKA'
      )
    );

  RAISE NOTICE 'jurnal EOD yang akan dihapus ≈ %', v_journal_del;
  RAISE NOTICE 'Preflight OK.';

  IF NOT v_execute THEN
    RAISE NOTICE 'DRY_RUN_OK: preflight lolos; tidak ada perubahan (transaksi di-ROLLBACK oleh wrapper).';
    RAISE NOTICE 'Jalankan ulang dengan --execute untuk apply.';
    RETURN;
  END IF;

  -- ---------------------------------------------------------------------------
  -- 1) AUTO DEBET — restore sisa/status/titipan/baki dari alokasi (reverse id)
  -- ---------------------------------------------------------------------------
  FOR r IN
    SELECT *
    FROM auto_debet_allocations
    WHERE eod_run_id = v_run_id
    ORDER BY id DESC
  LOOP
    UPDATE installment_schedules s
    SET sisa_pokok = s.sisa_pokok + r.potong_pokok,
        sisa_bunga = s.sisa_bunga + r.potong_bunga,
        denda      = s.denda + r.potong_denda,
        status     = r.status_baris_sebelum
    WHERE s.id = r.installment_schedule_id;

    UPDATE contract_balances cb
    SET saldo_titipan  = r.saldo_titipan_sebelum,
        saldo_berjalan = cb.saldo_berjalan + r.potong_pokok,
        updated_at     = NOW()
    WHERE cb.loan_contract_id = r.loan_contract_id;
  END LOOP;

  RAISE NOTICE 'Auto debet di-restore (% alokasi).', v_alloc_cnt;

  -- ---------------------------------------------------------------------------
  -- 2) AMORTISASI — restore state dari steps (reverse id), lalu hapus steps
  -- ---------------------------------------------------------------------------
  FOR r IN
    SELECT *
    FROM loan_fee_amort_steps
    WHERE eod_run_id = v_run_id
    ORDER BY id DESC
  LOOP
    -- baris_jto: untuk JTO_STEP, set ke max no_angsuran step lain yang masih ada; else biarkan
    IF r.jenis = 'JTO_STEP' AND r.no_angsuran IS NOT NULL THEN
      SELECT COALESCE(MAX(s.no_angsuran), 0)
        INTO v_prev_baris
      FROM loan_fee_amort_steps s
      WHERE s.loan_fee_amort_state_id = r.loan_fee_amort_state_id
        AND s.id <> r.id
        AND s.jenis = 'JTO_STEP'
        AND s.no_angsuran IS NOT NULL;

      UPDATE loan_fee_amort_states st
      SET sisa_belum_diamor       = r.sisa_sebelum,
          jumlah_step_sudah       = GREATEST(st.jumlah_step_sudah - 1, 0),
          baris_jto_terakhir_amor = v_prev_baris,
          updated_at              = NOW()
      WHERE st.id = r.loan_fee_amort_state_id;
    ELSE
      UPDATE loan_fee_amort_states st
      SET sisa_belum_diamor = r.sisa_sebelum,
          jumlah_step_sudah = GREATEST(st.jumlah_step_sudah - 1, 0),
          updated_at        = NOW()
      WHERE st.id = r.loan_fee_amort_state_id;
    END IF;
  END LOOP;

  -- Hapus jurnal amort terikat step (sebelum hapus step — source_id = step.id)
  DELETE FROM journal_entries je
  WHERE je.event_type = 'LOAN_FEE_AMORT'
    AND je.source_type = 'LOAN_FEE_AMORT_STEP'
    AND je.source_id IN (
      SELECT s.id FROM loan_fee_amort_steps s WHERE s.eod_run_id = v_run_id
    );

  DELETE FROM loan_fee_amort_steps WHERE eod_run_id = v_run_id;
  RAISE NOTICE 'Amortisasi di-restore (% steps).', v_amort_cnt;

  -- ---------------------------------------------------------------------------
  -- 3) TUNGGAK / DENDA / KOL + KOL CIF — restore dari snapshot D-1
  --    (state post-EOD D-1 ≈ pre-EOD D; termasuk undo promoteDue tanpa alokasi)
  -- ---------------------------------------------------------------------------
  UPDATE installment_schedules s
  SET sisa_pokok         = sn.sisa_pokok,
      sisa_bunga         = sn.sisa_bunga,
      denda              = sn.denda,
      hari_tunggak       = sn.hari_tunggak,
      hari_tunggak_libur = sn.hari_tunggak_libur,
      status             = sn.status
  FROM installment_eod_snapshots sn
  WHERE sn.business_date = v_prev_date
    AND sn.installment_schedule_id = s.id;

  -- KOL rekening + KOL CIF + baki dari contract snapshot D-1
  -- COALESCE: snap legacy tanpa kol_cif_saat_itu tidak menimpa denormalisasi yang ada.
  UPDATE loan_contracts lc
  SET kol_saat_ini = COALESCE(sn.kol_saat_itu, lc.kol_saat_ini),
      kol_cif      = COALESCE(sn.kol_cif_saat_itu, lc.kol_cif),
      updated_at   = NOW()
  FROM contract_eod_snapshots sn
  WHERE sn.business_date = v_prev_date
    AND sn.loan_contract_id = lc.id
    AND (sn.kol_saat_itu IS NOT NULL OR sn.kol_cif_saat_itu IS NOT NULL);

  UPDATE contract_balances cb
  SET saldo_berjalan = sn.baki_debet,
      updated_at     = NOW()
  FROM contract_eod_snapshots sn
  WHERE sn.business_date = v_prev_date
    AND sn.loan_contract_id = cb.loan_contract_id;

  -- Best-effort KOL + KOL CIF bila contract snap D-1 hilang tapi installment snap ada
  UPDATE loan_contracts lc
  SET kol_saat_ini = COALESCE(sub.kol_saat_itu, lc.kol_saat_ini),
      kol_cif      = COALESCE(sub.kol_cif_saat_itu, lc.kol_cif),
      updated_at   = NOW()
  FROM (
    SELECT DISTINCT ON (loan_contract_id)
      loan_contract_id, kol_saat_itu, kol_cif_saat_itu
    FROM installment_eod_snapshots
    WHERE business_date = v_prev_date
      AND (kol_saat_itu IS NOT NULL OR kol_cif_saat_itu IS NOT NULL)
    ORDER BY loan_contract_id, id
  ) sub
  WHERE lc.id = sub.loan_contract_id
    AND NOT EXISTS (
      SELECT 1
      FROM contract_eod_snapshots c
      WHERE c.business_date = v_prev_date
        AND c.loan_contract_id = lc.id
    );

  RAISE NOTICE 'Tunggak/denda/KOL + KOL CIF di-restore dari snapshot %.', v_prev_date;

  -- ---------------------------------------------------------------------------
  -- 4) PPKA — restore saldo_ppka_tercatat, hapus stub + jurnal EOD_PPKA
  -- ---------------------------------------------------------------------------
  UPDATE loan_contracts lc
  SET saldo_ppka_tercatat = stub.saldo_sebelum,
      updated_at          = NOW()
  FROM eod_ppka_stub_journals stub
  WHERE stub.eod_run_id = v_run_id
    AND stub.loan_contract_id = lc.id;

  DELETE FROM journal_entries je
  WHERE je.business_date = v_eod_date
    AND je.event_type IN ('PPKA_FORM', 'PPKA_ADJUST')
    AND je.source_type = 'EOD_PPKA';

  DELETE FROM eod_ppka_stub_journals WHERE eod_run_id = v_run_id;
  RAISE NOTICE 'PPKA di-rollback (% stubs).', v_ppka_cnt;

  -- ---------------------------------------------------------------------------
  -- 5) Jurnal AUTO_DEBET milik alokasi EOD (+ sisa eod_run_id)
  -- ---------------------------------------------------------------------------
  DELETE FROM journal_entries je
  WHERE je.business_date = v_eod_date
    AND je.event_type IN ('AUTO_DEBET_POKOK', 'AUTO_DEBET_BUNGA', 'AUTO_DEBET_DENDA')
    AND je.source_type = 'AUTO_DEBET'
    AND je.source_id IN (
      SELECT a.installment_schedule_id
      FROM auto_debet_allocations a
      WHERE a.eod_run_id = v_run_id
    );

  DELETE FROM journal_entries WHERE eod_run_id = v_run_id;

  DELETE FROM auto_debet_allocations WHERE eod_run_id = v_run_id;
  RAISE NOTICE 'Alokasi auto debet + jurnal terkait dihapus.';

  -- ---------------------------------------------------------------------------
  -- 6) Snapshot EOD tanggal ini
  -- ---------------------------------------------------------------------------
  DELETE FROM installment_eod_snapshots WHERE eod_run_id = v_run_id;
  DELETE FROM contract_eod_snapshots WHERE eod_run_id = v_run_id;
  RAISE NOTICE 'Snapshot EOD % dihapus (inst=% ctr=%).', v_eod_date, v_snap_i_cnt, v_snap_c_cnt;

  -- ---------------------------------------------------------------------------
  -- 7) Rebuild gl_balances dari sisa journal_lines (konsisten)
  -- ---------------------------------------------------------------------------
  DELETE FROM gl_balances;

  INSERT INTO gl_balances (coa_id, saldo_debet, saldo_kredit, updated_at)
  SELECT
    jl.coa_id,
    COALESCE(SUM(CASE WHEN jl.side = 'D' THEN jl.nominal ELSE 0 END), 0),
    COALESCE(SUM(CASE WHEN jl.side = 'C' THEN jl.nominal ELSE 0 END), 0),
    NOW()
  FROM journal_lines jl
  GROUP BY jl.coa_id;

  -- Sinkron kasar rincian_aba demand-deposit AKTIF ke saldo COA (Tabungan/Giro)
  UPDATE rincian_aba ra
  SET nominal = CASE
        WHEN gb.saldo_kredit >= gb.saldo_debet THEN gb.saldo_kredit - gb.saldo_debet
        ELSE 0
      END,
      updated_at = NOW()
  FROM gl_balances gb
  WHERE ra.coa_id = gb.coa_id
    AND ra.status = 'AKTIF'
    AND ra.jenis IN ('TABUNGAN', 'GIRO');

  RAISE NOTICE 'gl_balances di-rebuild dari journal_lines tersisa.';

  -- ---------------------------------------------------------------------------
  -- 8) Hapus eod_runs SUCCESS + buka kembali tanggal EOD
  -- ---------------------------------------------------------------------------
  DELETE FROM eod_runs WHERE id = v_run_id;

  UPDATE system_business_date
  SET business_date = v_eod_date,
      day_status    = 'OPEN',
      updated_at    = NOW()
  WHERE id = 1;

  RAISE NOTICE 'eod_runs SUCCESS dihapus; system_business_date=% day_status=OPEN', v_eod_date;
  RAISE NOTICE '=== ROLLBACK EOD % SELESAI ===', v_eod_date;
END
$rollback$;

-- Commit/rollback dikontrol wrapper bash (lihat --execute).
