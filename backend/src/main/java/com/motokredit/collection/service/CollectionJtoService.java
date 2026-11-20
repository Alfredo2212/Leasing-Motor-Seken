package com.motokredit.collection.service;

import com.motokredit.collection.repo.CollectionJtoRepository;
import com.motokredit.laporan.common.LaporanCabangSlice;
import com.motokredit.collection.web.dto.JtoAsOfMode;
import com.motokredit.collection.web.dto.JtoListItemResponse;
import com.motokredit.collection.web.dto.JtoListResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.repo.InstallmentEodSnapshotRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.eod.service.TunggakDendaKolEngine;
import com.motokredit.eod.service.TunggakDendaKolEngine.RowState;
import com.motokredit.eod.service.TunggakDendaKolService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.service.ParameterService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectionJtoService {

  private static final String MSG_SNAPSHOT_MISSING =
      "Belum ada laporan angsuran tersedia di tanggal tersebut";

  private final CollectionJtoRepository collectionJtoRepository;
  private final InstallmentEodSnapshotRepository snapshotRepository;
  private final LoanContractRepository loanContractRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final SystemDateService systemDateService;
  private final TunggakDendaKolService tunggakDendaKolService;
  private final ParameterService parameterService;

  public CollectionJtoService(
      CollectionJtoRepository collectionJtoRepository,
      InstallmentEodSnapshotRepository snapshotRepository,
      LoanContractRepository loanContractRepository,
      InstallmentScheduleRepository scheduleRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      SystemDateService systemDateService,
      TunggakDendaKolService tunggakDendaKolService,
      ParameterService parameterService) {
    this.collectionJtoRepository = collectionJtoRepository;
    this.snapshotRepository = snapshotRepository;
    this.loanContractRepository = loanContractRepository;
    this.scheduleRepository = scheduleRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.systemDateService = systemDateService;
    this.tunggakDendaKolService = tunggakDendaKolService;
    this.parameterService = parameterService;
  }

  @Transactional(readOnly = true)
  public JtoListResponse list(
      LocalDate asOfParam,
      LocalDate tglFrom,
      LocalDate tglTo,
      Integer minHariTunggak,
      Short kol,
      Short kolCif,
      String cabangFilter,
      List<String> mlScope) {
    validateFilters(tglFrom, tglTo, minHariTunggak, kol, kolCif);

    LocalDate tanggalSistem = systemDateService.current();
    LocalDate asOf = asOfParam != null ? asOfParam : tanggalSistem;

    if (mlScope == null || mlScope.isEmpty()) {
      return new JtoListResponse(tanggalSistem, asOf, JtoAsOfMode.LIVE, List.of());
    }

    if (asOf.equals(tanggalSistem)) {
      return listLive(
          tanggalSistem, asOf, tglFrom, tglTo, minHariTunggak, kol, kolCif, cabangFilter, mlScope);
    }
    if (asOf.isBefore(tanggalSistem)) {
      return listSnapshot(
          tanggalSistem, asOf, tglFrom, tglTo, minHariTunggak, kol, kolCif, cabangFilter, mlScope);
    }
    return listProjection(
        tanggalSistem, asOf, tglFrom, tglTo, minHariTunggak, kol, kolCif, cabangFilter, mlScope);
  }

  private JtoListResponse listLive(
      LocalDate tanggalSistem,
      LocalDate asOf,
      LocalDate tglFrom,
      LocalDate tglTo,
      Integer minHariTunggak,
      Short kol,
      Short kolCif,
      String cabangFilter,
      List<String> mlScope) {
    CabangSlice slice = cabangSlice(cabangFilter, mlScope);
    var items =
        collectionJtoRepository.findJtoList(
            LoanContractStatus.ACTIVE,
            InstallmentStatus.PAID,
            asOf,
            tglFrom,
            tglTo,
            minHariTunggak,
            kol,
            kolCif,
            slice.cabangBlank(),
            slice.cabangs());
    return new JtoListResponse(tanggalSistem, asOf, JtoAsOfMode.LIVE, items);
  }

  private JtoListResponse listSnapshot(
      LocalDate tanggalSistem,
      LocalDate asOf,
      LocalDate tglFrom,
      LocalDate tglTo,
      Integer minHariTunggak,
      Short kol,
      Short kolCif,
      String cabangFilter,
      List<String> mlScope) {
    if (!snapshotRepository.existsByBusinessDate(asOf)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_SNAPSHOT_MISSING);
    }
    CabangSlice slice = cabangSlice(cabangFilter, mlScope);
    var items =
        collectionJtoRepository.findJtoSnapshotList(
            asOf,
            InstallmentStatus.PAID,
            InstallmentStatus.BEFOREDUE,
            tglFrom,
            tglTo,
            minHariTunggak,
            kol,
            kolCif,
            slice.cabangBlank(),
            slice.cabangs());
    return new JtoListResponse(tanggalSistem, asOf, JtoAsOfMode.SNAPSHOT, items);
  }

  /**
   * Proyeksi read-only: state live (pasca EOD S-1) + simulasi aturan EOD untuk hari S..T, asumsi
   * tidak ada pembayaran. KOL rekening diproyeksi dulu, lalu KOL CIF = MAX per debtor di memori
   * sebelum filter.
   */
  private JtoListResponse listProjection(
      LocalDate tanggalSistem,
      LocalDate asOf,
      LocalDate tglFrom,
      LocalDate tglTo,
      Integer minHariTunggak,
      Short kol,
      Short kolCif,
      String cabangFilter,
      List<String> mlScope) {
    String modeJto = tunggakDendaKolService.requireModeJto();
    List<Kolektibilitas> bands = tunggakDendaKolService.requireKolekBands();

    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);
    Map<Long, ContractBalance> balances = loadBalances(active);
    Map<Long, Debitur> debiturs = loadDebiturs(active);

    Map<LocalDate, Boolean> liburByDay = new HashMap<>();
    for (LocalDate d = tanggalSistem; !d.isAfter(asOf); d = d.plusDays(1)) {
      liburByDay.put(d, parameterService.isLibur(d));
    }

    // Pass 1: project KOL rekening per kontrak + rows.
    List<ProjectedLoan> projectedLoans = new ArrayList<>();
    Map<Long, Short> maxKolByDebtor = new HashMap<>();

    for (LoanContract loan : active) {
      ContractBalance balance = balances.get(loan.getId());
      if (balance == null) {
        continue;
      }
      List<InstallmentSchedule> schedules =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
      if (schedules.isEmpty()) {
        continue;
      }

      BigDecimal thresh = TunggakDendaKolEngine.nz(balance.getThreshDendaPct());
      String modeDenda =
          balance.getModeDenda() != null
              ? balance.getModeDenda()
              : TunggakDendaKolEngine.DENDA_SISA_PB;

      List<ProjectedRow> rows = new ArrayList<>(schedules.size());
      for (InstallmentSchedule s : schedules) {
        rows.add(new ProjectedRow(s.getId(), s.getNoAngsuran(), TunggakDendaKolService.toState(s)));
      }

      for (LocalDate day = tanggalSistem; !day.isAfter(asOf); day = day.plusDays(1)) {
        boolean dIsLibur = Boolean.TRUE.equals(liburByDay.get(day));
        for (ProjectedRow pr : rows) {
          TunggakDendaKolEngine.processRow(
              pr.state, day, modeJto, dIsLibur, thresh, modeDenda);
          TunggakDendaKolEngine.refreshStatusWaktu(pr.state, day);
        }
      }

      List<RowState> states = rows.stream().map(pr -> pr.state).toList();
      short projectedKol = TunggakDendaKolEngine.resolveKol(states, bands);
      projectedLoans.add(new ProjectedLoan(loan, projectedKol, rows));

      Long debtorId = loan.getDebtorId();
      if (debtorId != null) {
        maxKolByDebtor.merge(debtorId, projectedKol, (a, b) -> (short) Math.max(a, b));
      }
    }

    // Pass 2: assign KOL CIF + filter.
    List<JtoListItemResponse> items = new ArrayList<>();

    for (ProjectedLoan pl : projectedLoans) {
      if (!LaporanCabangSlice.matchesBranch(pl.loan.getKodeCabang(), cabangFilter, mlScope)) {
        continue;
      }
      short projectedKolCif =
          pl.loan.getDebtorId() != null
              ? maxKolByDebtor.getOrDefault(pl.loan.getDebtorId(), pl.projectedKol)
              : pl.projectedKol;

      if (kol != null && pl.projectedKol != kol.shortValue()) {
        continue;
      }
      if (kolCif != null && projectedKolCif != kolCif.shortValue()) {
        continue;
      }

      Debitur debtor = debiturs.get(pl.loan.getDebtorId());
      String debtorNama = debtor != null ? debtor.getNamaLengkap() : "";

      for (ProjectedRow pr : pl.rows) {
        if (!TunggakDendaKolEngine.hasOpenObligation(pr.state)) {
          continue;
        }
        if (tglFrom != null && pr.state.getTglJatuhTempo().isBefore(tglFrom)) {
          continue;
        }
        if (tglTo != null && pr.state.getTglJatuhTempo().isAfter(tglTo)) {
          continue;
        }
        if (minHariTunggak != null && pr.state.getHariTunggak() < minHariTunggak) {
          continue;
        }
        items.add(
            new JtoListItemResponse(
                pr.scheduleId,
                pl.loan.getId(),
                pl.loan.getNomorRekeningKredit(),
                pl.loan.getNomorKontrak(),
                debtorNama,
                pr.noAngsuran,
                pr.state.getTglJatuhTempo(),
                pr.state.getHariTunggak(),
                pr.state.getSisaPokok(),
                pr.state.getSisaBunga(),
                pr.state.getDenda(),
                pl.projectedKol,
                projectedKolCif,
                pr.state.getStatus(),
                pl.loan.getKodeCabang()));
      }
    }

    items.sort(
        Comparator.comparing(JtoListItemResponse::tglJatuhTempo)
            .thenComparing(Comparator.comparingInt(JtoListItemResponse::hariTunggak).reversed())
            .thenComparing(i -> Objects.requireNonNullElse(i.nomorRekeningKredit(), ""))
            .thenComparingInt(JtoListItemResponse::noAngsuran));

    return new JtoListResponse(tanggalSistem, asOf, JtoAsOfMode.PROJECTION, items);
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

  private static CabangSlice cabangSlice(String cabangFilter, List<String> mlScope) {
    List<String> cabangs = LaporanCabangSlice.concreteBranches(cabangFilter, mlScope);
    boolean cabangBlank = cabangs.isEmpty();
    Collection<String> param = cabangBlank ? List.of("") : cabangs;
    return new CabangSlice(cabangBlank, param);
  }

  private record CabangSlice(boolean cabangBlank, Collection<String> cabangs) {}

  private record ProjectedRow(Long scheduleId, int noAngsuran, RowState state) {}

  private record ProjectedLoan(LoanContract loan, short projectedKol, List<ProjectedRow> rows) {}
}
