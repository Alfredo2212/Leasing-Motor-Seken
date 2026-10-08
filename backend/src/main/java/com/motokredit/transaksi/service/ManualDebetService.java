package com.motokredit.transaksi.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.service.AmortisasiBiayaService;
import com.motokredit.eod.service.AutoDebetService;
import com.motokredit.eod.service.AutoDebetService.DebitOutcome;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.eod.service.TunggakDendaKolService;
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
import com.motokredit.transaksi.web.dto.ManualDebetExecuteResponse;
import com.motokredit.transaksi.web.dto.ManualDebetListItemResponse;
import com.motokredit.transaksi.web.dto.ManualDebetListResponse;
import com.motokredit.transaksi.web.dto.ManualDebetLoanResultResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manual Debet Angsuran — engine ekonomi sama EOD Auto Debet, baris dipilih operator, langsung
 * (tanpa otorisasi). Snapshot EOD tidak ditulis.
 */
@Service
public class ManualDebetService {

  private final SystemDateService systemDateService;
  private final AutoDebetService autoDebetService;
  private final LoanContractRepository loanContractRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final AutoDebetAllocationRepository allocationRepository;
  private final AmortisasiBiayaService amortisasiBiayaService;
  private final KolektibilitasPpkaCoaRepository ppkaCoaRepository;
  private final JurnalService jurnalService;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final TunggakDendaKolService tunggakDendaKolService;

  public ManualDebetService(
      SystemDateService systemDateService,
      AutoDebetService autoDebetService,
      LoanContractRepository loanContractRepository,
      InstallmentScheduleRepository scheduleRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      AutoDebetAllocationRepository allocationRepository,
      AmortisasiBiayaService amortisasiBiayaService,
      KolektibilitasPpkaCoaRepository ppkaCoaRepository,
      JurnalService jurnalService,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      TunggakDendaKolService tunggakDendaKolService) {
    this.systemDateService = systemDateService;
    this.autoDebetService = autoDebetService;
    this.loanContractRepository = loanContractRepository;
    this.scheduleRepository = scheduleRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.allocationRepository = allocationRepository;
    this.amortisasiBiayaService = amortisasiBiayaService;
    this.ppkaCoaRepository = ppkaCoaRepository;
    this.jurnalService = jurnalService;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.tunggakDendaKolService = tunggakDendaKolService;
  }

  @Transactional
  public ManualDebetListResponse listEligible(
      String search,
      LocalDate tglFrom,
      LocalDate tglTo,
      Integer minHariTunggak,
      Short kol,
      Short kolCif) {
    validateFilters(tglFrom, tglTo, minHariTunggak, kol, kolCif);
    LocalDate businessDate = systemDateService.current();
    String q = normalizeSearch(search);

    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);
    Map<Long, ContractBalance> balances = loadBalances(active);
    Map<Long, Debitur> debiturs = loadDebiturs(active);

    List<InstallmentSchedule> promotedDirty = new ArrayList<>();
    List<ManualDebetListItemResponse> items = new ArrayList<>();

    for (LoanContract loan : active) {
      List<InstallmentSchedule> rows =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
      if (autoDebetService.promoteDue(rows, businessDate) > 0) {
        promotedDirty.addAll(rows);
      }

      if (kol != null
          && (loan.getKolSaatIni() == null || !kol.equals(loan.getKolSaatIni()))) {
        continue;
      }
      if (kolCif != null
          && (loan.getKolCif() == null || !kolCif.equals(loan.getKolCif()))) {
        continue;
      }

      Debitur d = debiturs.get(loan.getDebtorId());
      String nama = d != null ? nullToEmpty(d.getNamaLengkap()) : "";
      String norek = nullToEmpty(loan.getNomorRekeningKredit());
      if (q != null && !matchesSearch(q, norek, nama)) {
        continue;
      }

      ContractBalance bal = balances.get(loan.getId());
      BigDecimal titipan = bal != null ? nz(bal.getSaldoTitipan()) : BigDecimal.ZERO;
      Short kolLoan = loan.getKolSaatIni();
      Short kolCifLoan = loan.getKolCif();

      for (InstallmentSchedule row : autoDebetService.eligibleSorted(rows)) {
        if (tglFrom != null && row.getTglJatuhTempo().isBefore(tglFrom)) {
          continue;
        }
        if (tglTo != null && row.getTglJatuhTempo().isAfter(tglTo)) {
          continue;
        }
        if (minHariTunggak != null && row.getHariTunggak() < minHariTunggak) {
          continue;
        }
        items.add(
            new ManualDebetListItemResponse(
                row.getId(),
                loan.getId(),
                loan.getNomorRekeningKredit(),
                nama,
                row.getNoAngsuran(),
                row.getTglJatuhTempo(),
                row.getHariTunggak(),
                nz(row.getSisaPokok()),
                nz(row.getSisaBunga()),
                nz(row.getDenda()),
                row.getStatus(),
                titipan,
                kolLoan,
                kolCifLoan));
      }
    }

    if (!promotedDirty.isEmpty()) {
      scheduleRepository.saveAll(promotedDirty);
    }

    items.sort(
        Comparator.comparing(ManualDebetListItemResponse::tglJatuhTempo)
            .thenComparing(
                Comparator.comparingInt(ManualDebetListItemResponse::hariTunggak).reversed())
            .thenComparing(i -> Objects.requireNonNullElse(i.nomorRekeningKredit(), ""))
            .thenComparingInt(ManualDebetListItemResponse::noAngsuran));

    return new ManualDebetListResponse(businessDate, items);
  }

  /**
   * Execute Manual Debet. Concurrent EOD vs manual: transactional reload + {@link
   * AutoDebetService#eligibleSorted}/{@code hasOutstanding} memastikan baris PAID / sisa 0 tidak
   * di-debit ulang; contiguity gagal dengan pesan ID jika pilihan sudah basi.
   */
  @Transactional
  public ManualDebetExecuteResponse execute(List<Long> scheduleIds, Long actingUserId) {
    if (scheduleIds == null || scheduleIds.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Pilih minimal satu angsuran.");
    }
    // Dedup preserve order
    List<Long> uniqueIds = scheduleIds.stream().distinct().toList();
    LocalDate businessDate = systemDateService.current();

    List<InstallmentSchedule> selectedRows = scheduleRepository.findAllById(uniqueIds);
    if (selectedRows.size() != uniqueIds.size()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Ada angsuran yang tidak ditemukan atau sudah tidak valid.");
    }

    Map<Long, InstallmentSchedule> byId =
        selectedRows.stream().collect(Collectors.toMap(InstallmentSchedule::getId, r -> r));

    Map<Long, List<Long>> selectedByLoan = new LinkedHashMap<>();
    for (Long id : uniqueIds) {
      InstallmentSchedule row = byId.get(id);
      selectedByLoan
          .computeIfAbsent(row.getLoanContractId(), k -> new ArrayList<>())
          .add(id);
    }

    BigDecimal grandTotal = BigDecimal.ZERO;
    List<ManualDebetLoanResultResponse> loanResults = new ArrayList<>();
    List<AutoDebetAllocation> allAllocs = new ArrayList<>();

    for (Map.Entry<Long, List<Long>> entry : selectedByLoan.entrySet()) {
      Long loanId = entry.getKey();
      Set<Long> selectedSet = new HashSet<>(entry.getValue());

      LoanContract loan =
          loanContractRepository
              .findById(loanId)
              .orElseThrow(
                  () -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
      // PAID_OFF / non-ACTIVE tidak masuk listEligible; tetap tolak di execute.
      if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            LoanContractStatus.PAID_OFF.equals(loan.getStatus())
                ? "Kredit "
                    + nullToEmpty(loan.getNomorRekeningKredit())
                    + " sudah lunas (PAID_OFF)."
                : "Kredit "
                    + nullToEmpty(loan.getNomorRekeningKredit())
                    + " tidak aktif.");
      }

      ContractBalance balance =
          balanceRepository
              .findById(loanId)
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.UNPROCESSABLE_ENTITY,
                          "Saldo kontrak belum tersedia untuk rekening "
                              + nullToEmpty(loan.getNomorRekeningKredit())
                              + "."));

      List<InstallmentSchedule> rows =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loanId);
      autoDebetService.promoteDue(rows, businessDate);

      List<InstallmentSchedule> eligible = autoDebetService.eligibleSorted(rows);
      List<InstallmentSchedule> selectedOrdered =
          validateContiguityAndTitipan(loan, eligible, selectedSet, balance);

      DebitOutcome outcome =
          autoDebetService.debitSelectedRows(
              businessDate,
              loan,
              balance,
              selectedOrdered,
              AutoDebetAllocation.SUMBER_MANUAL_DEBET,
              AutoDebetService.KET_PREFIX_MANUAL,
              null,
              actingUserId);

      if (outcome.allocations().size() != selectedOrdered.size()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Saldo titipan rekening "
                + nullToEmpty(loan.getNomorRekeningKredit())
                + " tidak cukup untuk pembayaran angsuran yang dipilih.");
      }

      for (AutoDebetAllocation a : outcome.allocations()) {
        a.setEodRunId(null);
      }

      balance.setSaldoTitipan(outcome.saldoTitipanSesudah());
      balance.touchUpdatedAt();
      balanceRepository.save(balance);
      scheduleRepository.saveAll(rows);

      boolean partial =
          outcome.allocations().stream()
              .anyMatch(a -> InstallmentStatus.PARTIAL.equals(a.getStatusBarisSesudah()));
      boolean paidOff = allSchedulesPaid(rows);
      if (paidOff) {
        applyPaidOffCloseout(loan, balance, businessDate, actingUserId);
      }

      allAllocs.addAll(outcome.allocations());
      grandTotal = grandTotal.add(outcome.totalPotong());
      loanResults.add(
          new ManualDebetLoanResultResponse(
              loan.getId(),
              loan.getNomorRekeningKredit(),
              outcome.totalPotong(),
              partial,
              paidOff,
              outcome.allocations().size()));
    }

    if (!allAllocs.isEmpty()) {
      allocationRepository.saveAll(allAllocs);
    }

    return new ManualDebetExecuteResponse(
        businessDate, grandTotal, loanResults.size(), loanResults);
  }

  /**
   * Contiguity: selected harus prefix dari {@link AutoDebetService#eligibleSorted}. Titipan: baris
   * 1..N-1 harus tertutup penuh; baris N boleh parsial tapi titipan harus &gt; 0.
   */
  private List<InstallmentSchedule> validateContiguityAndTitipan(
      LoanContract loan,
      List<InstallmentSchedule> eligible,
      Set<Long> selectedSet,
      ContractBalance balance) {
    String norek = nullToEmpty(loan.getNomorRekeningKredit());
    if (eligible.isEmpty()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Tidak ada angsuran eligible untuk rekening " + norek + ".");
    }

    int lastSelectedIndex = -1;
    for (int i = 0; i < eligible.size(); i++) {
      if (selectedSet.contains(eligible.get(i).getId())) {
        lastSelectedIndex = i;
      }
    }
    if (lastSelectedIndex < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Angsuran yang dipilih tidak eligible untuk rekening " + norek + ".");
    }

    for (int i = 0; i <= lastSelectedIndex; i++) {
      Long id = eligible.get(i).getId();
      if (!selectedSet.contains(id)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Pemilihan angsuran tidak berurutan untuk rekening "
                + norek
                + ". Angsuran sebelumnya harus ikut dipilih.");
      }
    }
    // selectedSet must not contain IDs beyond lastSelectedIndex or outside eligible
    if (selectedSet.size() != lastSelectedIndex + 1) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Ada angsuran yang dipilih tidak eligible untuk rekening " + norek + ".");
    }

    BigDecimal running = nz(balance.getSaldoTitipan());
    for (int i = 0; i <= lastSelectedIndex; i++) {
      InstallmentSchedule row = eligible.get(i);
      BigDecimal outstanding = autoDebetService.outstandingTotal(row);
      boolean isLast = i == lastSelectedIndex;
      if (isLast) {
        if (running.compareTo(BigDecimal.ZERO) <= 0) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Saldo titipan rekening " + norek + " 0");
        }
        // partial OK
      } else {
        if (running.compareTo(outstanding) < 0) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Saldo titipan rekening "
                  + norek
                  + " tidak cukup untuk pembayaran angsuran #"
                  + row.getNoAngsuran()
                  + ".");
        }
        running = running.subtract(outstanding);
      }
    }

    return eligible.subList(0, lastSelectedIndex + 1);
  }

  /**
   * Mirror closeout TransaksiPelunasanService.applyPosted tanpa EARLY_PAYOFF_* / penalty: PAID_OFF,
   * saldo_berjalan=0, muntah PPKA, akui sisa amortisasi Pair 2.
   */
  private void applyPaidOffCloseout(
      LoanContract loan, ContractBalance balance, LocalDate businessDate, Long actingUserId) {
    balance.setSaldoBerjalan(BigDecimal.ZERO);
    balance.touchUpdatedAt();
    balanceRepository.save(balance);

    loan.setStatus(LoanContractStatus.PAID_OFF);
    BigDecimal ppkaSebelum =
        loan.getSaldoPpkaTercatat() == null ? BigDecimal.ZERO : loan.getSaldoPpkaTercatat();
    if (ppkaSebelum.compareTo(BigDecimal.ZERO) > 0) {
      KolektibilitasPpkaCoa mapping =
          ppkaCoaRepository
              .findById(KolektibilitasPpkaCoa.SINGLETON_ID)
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.INTERNAL_SERVER_ERROR, "Mapping PPKA belum diinisialisasi."));
      // Manual Debet tanpa otorisasi → authorized_by null (tampil -)
      jurnalService.postPair(
          businessDate,
          JournalEventTypes.PPKA_ADJUST,
          "PPKA muntah Manual Debet " + jurnalKeteranganHelper.kreditAnDebitur(loan),
          null,
          mapping.getCoaAsetPencadanganId(),
          mapping.getCoaPendapatanPemulihanId(),
          ppkaSebelum,
          JournalEventTypes.SRC_AUTO_DEBET,
          loan.getId(),
          loan.getId(),
          null,
          actingUserId,
          null,
          false);
    }
    loan.setSaldoPpkaTercatat(BigDecimal.ZERO);
    amortisasiBiayaService.acknowledgeRemainingOnPayoff(
        loan.getId(), businessDate, actingUserId);
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);
    tunggakDendaKolService.refreshKolCifAfterLeftActive(loan);
  }

  private static boolean allSchedulesPaid(List<InstallmentSchedule> rows) {
    for (InstallmentSchedule row : rows) {
      if (!InstallmentStatus.PAID.equals(row.getStatus())) {
        return false;
      }
    }
    return !rows.isEmpty();
  }

  private Map<Long, ContractBalance> loadBalances(List<LoanContract> active) {
    Map<Long, ContractBalance> map = new HashMap<>();
    if (active.isEmpty()) {
      return map;
    }
    List<Long> ids = active.stream().map(LoanContract::getId).toList();
    for (ContractBalance bal : balanceRepository.findAllById(ids)) {
      map.put(bal.getLoanContractId(), bal);
    }
    return map;
  }

  private Map<Long, Debitur> loadDebiturs(List<LoanContract> active) {
    Map<Long, Debitur> map = new HashMap<>();
    if (active.isEmpty()) {
      return map;
    }
    List<Long> ids =
        active.stream().map(LoanContract::getDebtorId).filter(Objects::nonNull).distinct().toList();
    for (Debitur d : debiturRepository.findAllById(ids)) {
      map.put(d.getId(), d);
    }
    return map;
  }

  private static void validateFilters(
      LocalDate tglFrom, LocalDate tglTo, Integer minHariTunggak, Short kol, Short kolCif) {
    if (tglFrom != null && tglTo != null && tglFrom.isAfter(tglTo)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Rentang tanggal JTO tidak valid (dari > sampai).");
    }
    if (minHariTunggak != null && minHariTunggak < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Minimal hari tunggak tidak boleh negatif.");
    }
    if (kol != null && (kol < 1 || kol > 5)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "KOL harus antara 1–5.");
    }
    if (kolCif != null && (kolCif < 1 || kolCif > 5)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "KOL CIF harus antara 1–5.");
    }
  }

  private static String normalizeSearch(String search) {
    if (search == null || search.isBlank()) {
      return null;
    }
    return search.trim().toLowerCase(Locale.ROOT);
  }

  private static boolean matchesSearch(String q, String norek, String nama) {
    return norek.toLowerCase(Locale.ROOT).contains(q)
        || nama.toLowerCase(Locale.ROOT).contains(q);
  }

  private static String nullToEmpty(String s) {
    return s == null ? "" : s;
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
