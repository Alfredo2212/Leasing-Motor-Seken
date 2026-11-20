package com.motokredit.eod.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.KolektibilitasPpkaCoa;
import com.motokredit.master.parameter.repo.KolektibilitasPpkaCoaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * EOD langkah (1b) — closeout lunas alami (Cabang §13.11 / CORE §0 no.43a).
 *
 * <p>Setelah auto debet: kontrak ACTIVE dengan seluruh jadwal {@code PAID} → {@code PAID_OFF},
 * {@code saldo_berjalan=0}, muntah PPKA + Pair 2 sisa amor. Saldo titipan tidak diubah.
 */
@Service
public class EodCloseoutService {

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final KolektibilitasPpkaCoaRepository ppkaCoaRepository;
  private final JurnalService jurnalService;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final AmortisasiBiayaService amortisasiBiayaService;
  private final TunggakDendaKolService tunggakDendaKolService;
  private final CabangTrxJurnalService cabangTrxJurnalService;

  public EodCloseoutService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      InstallmentScheduleRepository scheduleRepository,
      KolektibilitasPpkaCoaRepository ppkaCoaRepository,
      JurnalService jurnalService,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      AmortisasiBiayaService amortisasiBiayaService,
      TunggakDendaKolService tunggakDendaKolService,
      CabangTrxJurnalService cabangTrxJurnalService) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.scheduleRepository = scheduleRepository;
    this.ppkaCoaRepository = ppkaCoaRepository;
    this.jurnalService = jurnalService;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.amortisasiBiayaService = amortisasiBiayaService;
    this.tunggakDendaKolService = tunggakDendaKolService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
  }

  public record Result(int contractsClosed, int ppkaJournals, int pair2Steps) {

    public String stepsToken() {
      return "CLOSEOUT=OK closed="
          + contractsClosed
          + " ppka="
          + ppkaJournals
          + " pair2="
          + pair2Steps;
    }
  }

  public Result run(LocalDate businessDate) {
    KolektibilitasPpkaCoa mapping =
        ppkaCoaRepository
            .findById(KolektibilitasPpkaCoa.SINGLETON_ID)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Mapping PPKA belum diinisialisasi."));

    int closed = 0;
    int ppkaJ = 0;
    int pair2 = 0;

    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);

    for (LoanContract loan : active) {
      List<InstallmentSchedule> rows =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
      if (!allSchedulesPaid(rows)) {
        continue;
      }

      ContractBalance balance =
          balanceRepository
              .findById(loan.getId())
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.CONFLICT,
                          "Saldo kontrak "
                              + loan.getNomorRekeningKredit()
                              + " belum tersedia untuk closeout EOD."));

      String kodeCabangKontrak = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
      cabangTrxJurnalService.assertCabangSiapUntukTag(kodeCabangKontrak);

      balance.setSaldoBerjalan(BigDecimal.ZERO);
      balance.touchUpdatedAt();
      balanceRepository.save(balance);

      loan.setStatus(LoanContractStatus.PAID_OFF);

      BigDecimal ppkaSebelum =
          loan.getSaldoPpkaTercatat() == null ? BigDecimal.ZERO : loan.getSaldoPpkaTercatat();
      if (ppkaSebelum.compareTo(BigDecimal.ZERO) > 0) {
        jurnalService.postPair(
            businessDate,
            JournalEventTypes.PPKA_ADJUST,
            "PPKA muntah closeout EOD " + jurnalKeteranganHelper.kreditAnDebitur(loan),
            null,
            mapping.getCoaAsetPencadanganId(),
            mapping.getCoaPendapatanPemulihanId(),
            ppkaSebelum,
            JournalEventTypes.SRC_EOD_CLOSEOUT,
            loan.getId(),
            loan.getId(),
            null,
            null,
            null,
            false,
            kodeCabangKontrak);
        ppkaJ++;
      }
      loan.setSaldoPpkaTercatat(BigDecimal.ZERO);

      int pair2N =
          amortisasiBiayaService.acknowledgeRemainingOnEodCloseout(
              loan.getId(), businessDate, kodeCabangKontrak);
      pair2 += pair2N;

      loan.touchUpdatedAt();
      loanContractRepository.save(loan);
      tunggakDendaKolService.refreshKolCifAfterLeftActive(loan);
      closed++;
    }

    return new Result(closed, ppkaJ, pair2);
  }

  private static boolean allSchedulesPaid(List<InstallmentSchedule> rows) {
    if (rows == null || rows.isEmpty()) {
      return false;
    }
    for (InstallmentSchedule row : rows) {
      if (!InstallmentStatus.PAID.equals(row.getStatus())) {
        return false;
      }
    }
    return true;
  }
}