package com.motokredit.eod.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.eod.domain.LoanFeeAmortStep;
import com.motokredit.eod.repo.LoanFeeAmortStepRepository;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractBiaya;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.domain.LoanFeeAmortState;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.repo.LoanFeeAmortStateRepository;
import com.motokredit.master.kredit.domain.MasterKreditJenisBiaya;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Section 4B.3 — Langkah AMORTISASI BIAYA di dalam EOD (§5.12 / §13.7).
 *
 * <p>Trigger = tanggal JTO baris jadwal (bukan lunas bayar). Seed state saat aktivasi hanya
 * untuk biaya mode amor (Pair 1 menyentuh 1 leaf {@code is_amortisasi}) — live Master Kredit
 * 6.2.2. Phase 6.3.1 — jurnal AUTO Pair 2 per step.
 */
@Service
public class AmortisasiBiayaService {

  private final LoanContractRepository loanContractRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final LoanFeeAmortStateRepository stateRepository;
  private final LoanFeeAmortStepRepository stepRepository;
  private final MasterKreditJenisBiayaService jenisBiayaService;
  private final JurnalService jurnalService;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final CabangTrxJurnalService cabangTrxJurnalService;

  public AmortisasiBiayaService(
      LoanContractRepository loanContractRepository,
      InstallmentScheduleRepository scheduleRepository,
      LoanFeeAmortStateRepository stateRepository,
      LoanFeeAmortStepRepository stepRepository,
      MasterKreditJenisBiayaService jenisBiayaService,
      JurnalService jurnalService,
      JurnalPreviewHelper jurnalPreviewHelper,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      CabangTrxJurnalService cabangTrxJurnalService) {
    this.loanContractRepository = loanContractRepository;
    this.scheduleRepository = scheduleRepository;
    this.stateRepository = stateRepository;
    this.stepRepository = stepRepository;
    this.jenisBiayaService = jenisBiayaService;
    this.jurnalService = jurnalService;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
  }

  public record Result(
      int contractsTouched,
      int jtoSteps,
      int penutupStopAmor,
      BigDecimal totalNominal,
      List<LoanFeeAmortStep> pendingSteps) {

    public String stepsToken() {
      return "AMORTISASI=OK contracts="
          + contractsTouched
          + " jto="
          + jtoSteps
          + " stopAmor="
          + penutupStopAmor
          + " total="
          + totalNominal.toPlainString();
    }
  }

  /**
   * Seed state amor saat Setuju drop — hanya jenis biaya mode amor (Pair 1 persis 1 sisi leaf
   * amortisasi). Non-amor diakui penuh Pair 1 tanpa state amortisasi.
   */
  public void seedOnActivation(LoanContract loan, List<LoanContractBiaya> biayaList) {
    if (loan == null || loan.getId() == null || biayaList == null) {
      return;
    }
    Integer tenor = loan.getTenorBulan();
    if (tenor == null || tenor < 1) {
      return;
    }
    for (LoanContractBiaya b : biayaList) {
      if (b.getId() == null) {
        continue;
      }
      if (b.getNominal() == null || b.getNominal().compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      if (!jenisBiayaService.isModeAmorLive(b.getMasterKreditJenisBiayaId())) {
        continue;
      }
      if (stateRepository.existsByLoanContractBiayaId(b.getId())) {
        continue;
      }
      LoanFeeAmortState s = new LoanFeeAmortState();
      s.setLoanContractId(loan.getId());
      s.setLoanContractBiayaId(b.getId());
      s.setNamaBiaya(b.getNama() != null ? b.getNama() : "");
      s.setNominalAwal(b.getNominal());
      s.setTenor(tenor);
      s.setJumlahStepSudah(0);
      s.setSisaBelumDiamor(b.getNominal());
      s.setBarisJtoTerakhirAmor(0);
      stateRepository.save(s);
    }
  }

  /**
   * Jalankan amortisasi untuk tanggal bisnis D. Steps disimpan + jurnal Pair 2; caller set
   * eod_run_id di {@link #persistSteps}.
   */
  public Result run(LocalDate businessDate) {
    List<LoanFeeAmortStep> pending = new ArrayList<>();
    BigDecimal total = BigDecimal.ZERO;
    int jtoCount = 0;
    int stopCount = 0;
    int contractsTouched = 0;

    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);

    for (LoanContract loan : active) {
      List<LoanFeeAmortState> states =
          stateRepository.findByLoanContractIdAndSisaBelumDiamorGreaterThanOrderByIdAsc(
              loan.getId(), BigDecimal.ZERO);
      if (states.isEmpty()) {
        continue;
      }

      boolean touched = false;

      // (a) Stop amor live Master → penutup sisa
      for (LoanFeeAmortState state : states) {
        if (nz(state.getSisaBelumDiamor()).compareTo(BigDecimal.ZERO) <= 0) {
          continue;
        }
        if (isModeAmorLive(state)) {
          continue;
        }
        LoanFeeAmortStep step =
            applyPenutup(
                state, businessDate, null, LoanFeeAmortStep.JENIS_PENUTUP_STOP_AMOR);
        pending.add(step);
        total = total.add(step.getStepNominal());
        stopCount++;
        touched = true;
      }

      // refresh sisa setelah penutup
      states =
          stateRepository.findByLoanContractIdAndSisaBelumDiamorGreaterThanOrderByIdAsc(
              loan.getId(), BigDecimal.ZERO);
      if (states.isEmpty()) {
        if (touched) {
          contractsTouched++;
        }
        continue;
      }

      // (b) JTO step: D == tgl_jto baris k
      List<InstallmentSchedule> onJto =
          scheduleRepository.findByLoanContractIdAndTglJatuhTempo(loan.getId(), businessDate);
      for (InstallmentSchedule row : onJto) {
        int k = row.getNoAngsuran();
        for (LoanFeeAmortState state : states) {
          if (nz(state.getSisaBelumDiamor()).compareTo(BigDecimal.ZERO) <= 0) {
            continue;
          }
          if (state.getBarisJtoTerakhirAmor() >= k) {
            continue; // anti dobel
          }
          if (!isModeAmorLive(state)) {
            continue;
          }
          BigDecimal stepNom = computeStepNominal(state, k);
          if (stepNom.compareTo(BigDecimal.ZERO) <= 0) {
            continue;
          }
          LoanFeeAmortStep step = applyJtoStep(state, businessDate, k, stepNom);
          pending.add(step);
          total = total.add(step.getStepNominal());
          jtoCount++;
          touched = true;
        }
      }

      if (touched) {
        contractsTouched++;
      }
    }

    if (!pending.isEmpty()) {
      stepRepository.saveAll(pending);
      for (LoanFeeAmortStep step : pending) {
        String kode = resolveKodeCabangKontrak(step.getLoanContractId());
        cabangTrxJurnalService.assertCabangSiapUntukTag(kode);
        postPair2(step, null, null, kode);
      }
    }

    return new Result(contractsTouched, jtoCount, stopCount, total, pending);
  }

  public void persistSteps(Long eodRunId, Result result) {
    if (result == null || result.pendingSteps() == null || result.pendingSteps().isEmpty()) {
      return;
    }
    for (LoanFeeAmortStep s : result.pendingSteps()) {
      s.setEodRunId(eodRunId);
    }
    stepRepository.saveAll(result.pendingSteps());
  }

  /**
   * Dry-run Pair 2 untuk sisa amortisasi yang akan diakui saat pelunasan — tanpa tulis step/GL.
   */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewRemainingOnPayoff(Long loanContractId) {
    List<LoanFeeAmortState> states =
        stateRepository.findByLoanContractIdAndSisaBelumDiamorGreaterThanOrderByIdAsc(
            loanContractId, BigDecimal.ZERO);
    List<JurnalPreviewHelper.PreviewLine> lines = new ArrayList<>();
    String kodeCabang = resolveKodeCabangKontrak(loanContractId);
    int n = 0;
    for (LoanFeeAmortState state : states) {
      BigDecimal sisa = nz(state.getSisaBelumDiamor());
      if (sisa.compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      n++;
      MasterKreditJenisBiaya jenis =
          jenisBiayaService.requirePair2ForBiayaId(state.getLoanContractBiayaId());
      lines.addAll(
          jurnalPreviewHelper.fromPair(
              jenis.getPair2CoaDebitId(),
              jenis.getPair2CoaCreditId(),
              sisa,
              amortisasiPair2Keterangan(
                  LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN,
                  state.getLoanContractBiayaId(),
                  null,
                  loanContractId),
              null,
              JournalEventTypes.LOAN_FEE_AMORT,
              "AMORT_PELUNASAN#" + n,
              false,
              kodeCabang));
    }
    return lines;
  }

  /**
   * Pelunasan dipercepat Setuju: akui sisa sekaligus + jurnal Pair 2.
   * Tanpa user → {@code created_by_user_id} null (tampil SISTEM).
   */
  public int acknowledgeRemainingOnPayoff(Long loanContractId, LocalDate businessDate) {
    return acknowledgeRemainingOnPayoff(loanContractId, businessDate, null);
  }

  /**
   * Sama {@link #acknowledgeRemainingOnPayoff(Long, LocalDate)} dengan atribut User jurnal Pair 2
   * (otor tetap null — penutup amortisasi ikut actor pelunasan/manual debet).
   */
  public int acknowledgeRemainingOnPayoff(
      Long loanContractId, LocalDate businessDate, Long createdByUserId) {
    return acknowledgeRemainingOnPayoff(loanContractId, businessDate, createdByUserId, null);
  }

  /**
   * Sama seperti {@link #acknowledgeRemainingOnPayoff(Long, LocalDate, Long)} dan menautkan step
   * Pair 2 ke bukti pelunasan agar reverse bisa membedakannya dari jurnal EOD.
   */
  public int acknowledgeRemainingOnPayoff(
      Long loanContractId, LocalDate businessDate, Long createdByUserId, Long earlyPayoffId) {
    List<LoanFeeAmortState> states =
        stateRepository.findByLoanContractIdAndSisaBelumDiamorGreaterThanOrderByIdAsc(
            loanContractId, BigDecimal.ZERO);
    int n = 0;
    List<LoanFeeAmortStep> steps = new ArrayList<>();
    for (LoanFeeAmortState state : states) {
      LoanFeeAmortStep step =
          applyPenutup(
              state, businessDate, null, LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN);
      step.setEarlyPayoffId(earlyPayoffId);
      steps.add(step);
      n++;
    }
    if (!steps.isEmpty()) {
      stepRepository.saveAll(steps);
      String kode = resolveKodeCabangKontrak(loanContractId);
      cabangTrxJurnalService.assertCabangSiapUntukTag(kode);
      for (LoanFeeAmortStep step : steps) {
        postPair2(step, null, createdByUserId, kode);
      }
    }
    return n;
  }

  /**
   * EOD closeout lunas alami (1b): akui sisa Pair 2 + tag cabang kontrak (Cabang §13.11).
   */
  public int acknowledgeRemainingOnEodCloseout(
      Long loanContractId, LocalDate businessDate, String kodeCabang) {
    List<LoanFeeAmortState> states =
        stateRepository.findByLoanContractIdAndSisaBelumDiamorGreaterThanOrderByIdAsc(
            loanContractId, BigDecimal.ZERO);
    int n = 0;
    List<LoanFeeAmortStep> steps = new ArrayList<>();
    for (LoanFeeAmortState state : states) {
      LoanFeeAmortStep step =
          applyPenutup(
              state, businessDate, null, LoanFeeAmortStep.JENIS_PENUTUP_EOD_CLOSEOUT);
      steps.add(step);
      n++;
    }
    if (!steps.isEmpty()) {
      stepRepository.saveAll(steps);
      for (LoanFeeAmortStep step : steps) {
        postPair2(step, null, null, kodeCabang);
      }
    }
    return n;
  }

  private void postPair2(LoanFeeAmortStep step, Long eodRunId) {
    postPair2(step, eodRunId, null);
  }

  private void postPair2(LoanFeeAmortStep step, Long eodRunId, Long createdByUserId) {
    postPair2(step, eodRunId, createdByUserId, null);
  }

  /** PHASE 15.15 — Pair 2 Master Kredit: selalu tag cabang kontrak bila dipost. */
  private String resolveKodeCabangKontrak(Long loanContractId) {
    if (loanContractId == null) {
      return MasterCabangService.KODE_PUSAT;
    }
    return loanContractRepository
        .findById(loanContractId)
        .map(cabangTrxJurnalService::resolveKodeCabangNorek)
        .orElse(MasterCabangService.KODE_PUSAT);
  }

  private void postPair2(
      LoanFeeAmortStep step, Long eodRunId, Long createdByUserId, String kodeCabang) {
    MasterKreditJenisBiaya jenis =
        jenisBiayaService.requirePair2ForBiayaId(step.getLoanContractBiayaId());
    String sourceType =
        LoanFeeAmortStep.JENIS_PENUTUP_EOD_CLOSEOUT.equals(step.getJenis())
            ? JournalEventTypes.SRC_EOD_CLOSEOUT
            : JournalEventTypes.SRC_LOAN_FEE_AMORT_STEP;
    if (kodeCabang == null || kodeCabang.isBlank()) {
      kodeCabang = resolveKodeCabangKontrak(step.getLoanContractId());
    }
    if (kodeCabang != null && !kodeCabang.isBlank()) {
      jurnalService.postPair(
          step.getBusinessDate(),
          JournalEventTypes.LOAN_FEE_AMORT,
          amortisasiPair2Keterangan(
              step.getJenis(),
              step.getLoanContractBiayaId(),
              step.getNoAngsuran(),
              step.getLoanContractId()),
          null,
          jenis.getPair2CoaDebitId(),
          jenis.getPair2CoaCreditId(),
          step.getStepNominal(),
          sourceType,
          step.getId(),
          step.getLoanContractId(),
          eodRunId,
          createdByUserId,
          null,
          false,
          kodeCabang.trim());
      return;
    }
    jurnalService.postPair(
        step.getBusinessDate(),
        JournalEventTypes.LOAN_FEE_AMORT,
        amortisasiPair2Keterangan(
            step.getJenis(),
            step.getLoanContractBiayaId(),
            step.getNoAngsuran(),
            step.getLoanContractId()),
        null,
        jenis.getPair2CoaDebitId(),
        jenis.getPair2CoaCreditId(),
        step.getStepNominal(),
        sourceType,
        step.getId(),
        step.getLoanContractId(),
        eodRunId,
        createdByUserId,
        null,
        false);
  }

  private String amortisasiPair2Keterangan(
      String jenis, Long loanContractBiayaId, Integer noAngsuran, Long loanContractId) {
    String base =
        "Amortisasi "
            + jenis
            + " biaya#"
            + loanContractBiayaId
            + (noAngsuran != null ? " angs#" + noAngsuran : "");
    if (loanContractId == null) {
      return base;
    }
    return loanContractRepository
        .findById(loanContractId)
        .map(loan -> base + " " + jurnalKeteranganHelper.kreditAnDebitur(loan))
        .orElse(base);
  }

  /** Live Master Kredit: Pair 1 masih mode amor? */
  boolean isModeAmorLive(LoanFeeAmortState state) {
    return jenisBiayaService.isModeAmorLiveByBiayaId(state.getLoanContractBiayaId());
  }

  /** §13.7: k &lt; n → half-up(F/n); k = n → sisa. */
  static BigDecimal computeStepNominal(LoanFeeAmortState state, int k) {
    BigDecimal sisa = nz(state.getSisaBelumDiamor());
    if (sisa.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    int n = state.getTenor();
    if (k >= n) {
      return sisa;
    }
    BigDecimal regular =
        nz(state.getNominalAwal()).divide(BigDecimal.valueOf(n), 0, RoundingMode.HALF_UP);
    if (regular.compareTo(sisa) > 0) {
      return sisa;
    }
    return regular;
  }

  private LoanFeeAmortStep applyJtoStep(
      LoanFeeAmortState state, LocalDate businessDate, int k, BigDecimal stepNom) {
    BigDecimal sebelum = nz(state.getSisaBelumDiamor());
    BigDecimal sesudah = sebelum.subtract(stepNom);
    if (sesudah.compareTo(BigDecimal.ZERO) < 0) {
      sesudah = BigDecimal.ZERO;
      stepNom = sebelum;
    }
    state.setSisaBelumDiamor(sesudah);
    state.setJumlahStepSudah(state.getJumlahStepSudah() + 1);
    state.setBarisJtoTerakhirAmor(k);
    state.touchUpdatedAt();
    stateRepository.save(state);

    LoanFeeAmortStep step = new LoanFeeAmortStep();
    step.setBusinessDate(businessDate);
    step.setLoanContractId(state.getLoanContractId());
    step.setLoanFeeAmortStateId(state.getId());
    step.setLoanContractBiayaId(state.getLoanContractBiayaId());
    step.setNoAngsuran(k);
    step.setStepNominal(stepNom);
    step.setSisaSebelum(sebelum);
    step.setSisaSesudah(sesudah);
    step.setJenis(LoanFeeAmortStep.JENIS_JTO_STEP);
    return step;
  }

  private LoanFeeAmortStep applyPenutup(
      LoanFeeAmortState state, LocalDate businessDate, Integer noAngsuran, String jenis) {
    BigDecimal sebelum = nz(state.getSisaBelumDiamor());
    BigDecimal stepNom = sebelum;
    state.setSisaBelumDiamor(BigDecimal.ZERO);
    state.setJumlahStepSudah(state.getJumlahStepSudah() + 1);
    if (noAngsuran != null) {
      state.setBarisJtoTerakhirAmor(noAngsuran);
    }
    state.touchUpdatedAt();
    stateRepository.save(state);

    LoanFeeAmortStep step = new LoanFeeAmortStep();
    step.setBusinessDate(businessDate);
    step.setLoanContractId(state.getLoanContractId());
    step.setLoanFeeAmortStateId(state.getId());
    step.setLoanContractBiayaId(state.getLoanContractBiayaId());
    step.setNoAngsuran(noAngsuran);
    step.setStepNominal(stepNom);
    step.setSisaSebelum(sebelum);
    step.setSisaSesudah(BigDecimal.ZERO);
    step.setJenis(jenis);
    return step;
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
