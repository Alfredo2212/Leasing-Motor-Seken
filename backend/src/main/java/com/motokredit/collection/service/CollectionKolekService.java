package com.motokredit.collection.service;

import com.motokredit.collection.repo.CollectionKolekRepository;
import com.motokredit.laporan.common.LaporanCabangSlice;
import com.motokredit.collection.web.dto.JtoAsOfMode;
import com.motokredit.collection.web.dto.KolekListItemResponse;
import com.motokredit.collection.web.dto.KolekListResponse;
import com.motokredit.collection.web.dto.KolekNplSummaryResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.repo.ContractEodSnapshotRepository;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectionKolekService {

  private static final String MSG_SNAPSHOT_MISSING =
      "Belum ada laporan angsuran tersedia di tanggal tersebut";

  private static final int NPL_RATIO_SCALE = 6;

  private final CollectionKolekRepository collectionKolekRepository;
  private final InstallmentEodSnapshotRepository installmentSnapshotRepository;
  private final ContractEodSnapshotRepository contractSnapshotRepository;
  private final LoanContractRepository loanContractRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final SystemDateService systemDateService;
  private final TunggakDendaKolService tunggakDendaKolService;
  private final ParameterService parameterService;

  public CollectionKolekService(
      CollectionKolekRepository collectionKolekRepository,
      InstallmentEodSnapshotRepository installmentSnapshotRepository,
      ContractEodSnapshotRepository contractSnapshotRepository,
      LoanContractRepository loanContractRepository,
      InstallmentScheduleRepository scheduleRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      SystemDateService systemDateService,
      TunggakDendaKolService tunggakDendaKolService,
      ParameterService parameterService) {
    this.collectionKolekRepository = collectionKolekRepository;
    this.installmentSnapshotRepository = installmentSnapshotRepository;
    this.contractSnapshotRepository = contractSnapshotRepository;
    this.loanContractRepository = loanContractRepository;
    this.scheduleRepository = scheduleRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.systemDateService = systemDateService;
    this.tunggakDendaKolService = tunggakDendaKolService;
    this.parameterService = parameterService;
  }

  @Transactional(readOnly = true)
  public KolekListResponse list(
      LocalDate asOfParam,
      Short kol,
      Short kolCif,
      Integer minHariTunggak,
      String cabangFilter,
      List<String> mlScope) {
    validateFilters(minHariTunggak, kol, kolCif);

    LocalDate tanggalSistem = systemDateService.current();
    LocalDate asOf = asOfParam != null ? asOfParam : tanggalSistem;

    if (mlScope == null || mlScope.isEmpty()) {
      return new KolekListResponse(
          tanggalSistem, asOf, JtoAsOfMode.LIVE, List.of(), emptyNpl());
    }

    if (asOf.equals(tanggalSistem)) {
      return listLive(tanggalSistem, asOf, kol, kolCif, minHariTunggak, cabangFilter, mlScope);
    }
    if (asOf.isBefore(tanggalSistem)) {
      return listSnapshot(tanggalSistem, asOf, kol, kolCif, minHariTunggak, cabangFilter, mlScope);
    }
    return listProjection(tanggalSistem, asOf, kol, kolCif, minHariTunggak, cabangFilter, mlScope);
  }

  private KolekListResponse listLive(
      LocalDate tanggalSistem,
      LocalDate asOf,
      Short kol,
      Short kolCif,
      Integer minHariTunggak,
      String cabangFilter,
      List<String> mlScope) {
    CabangSlice slice = cabangSlice(cabangFilter, mlScope);
    var items =
        collectionKolekRepository.findKolekList(
            LoanContractStatus.ACTIVE,
            InstallmentStatus.PAID,
            kol,
            kolCif,
            minHariTunggak,
            slice.cabangBlank(),
            slice.cabangs());
    KolekNplSummaryResponse npl =
        toNplSummary(collectionKolekRepository.aggregateNplLive(LoanContractStatus.ACTIVE));
    return new KolekListResponse(tanggalSistem, asOf, JtoAsOfMode.LIVE, items, npl);
  }

  private KolekListResponse listSnapshot(
      LocalDate tanggalSistem,
      LocalDate asOf,
      Short kol,
      Short kolCif,
      Integer minHariTunggak,
      String cabangFilter,
      List<String> mlScope) {
    // Kolek/NPL backdate butuh keduanya; legacy tanpa contract snapshot → block.
    if (!installmentSnapshotRepository.existsByBusinessDate(asOf)
        || !contractSnapshotRepository.existsByBusinessDate(asOf)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_SNAPSHOT_MISSING);
    }
    CabangSlice slice = cabangSlice(cabangFilter, mlScope);
    var items =
        collectionKolekRepository.findKolekSnapshotList(
            asOf,
            InstallmentStatus.PAID,
            kol,
            kolCif,
            minHariTunggak,
            slice.cabangBlank(),
            slice.cabangs());
    KolekNplSummaryResponse npl =
        toNplSummary(collectionKolekRepository.aggregateNplSnapshot(asOf));
    return new KolekListResponse(tanggalSistem, asOf, JtoAsOfMode.SNAPSHOT, items, npl);
  }

  /**
   * Proyeksi read-only: state live + simulasi aturan EOD untuk hari S..T, asumsi tidak ada
   * pembayaran. Baki tetap {@code saldo_berjalan} saat ini (tanpa amortisasi — asumsi no-payment
   * tidak mengubah pokok OS). KOL rekening diproyeksi dulu, lalu KOL CIF = MAX per debtor di
   * memori sebelum filter/NPL.
   */
  private KolekListResponse listProjection(
      LocalDate tanggalSistem,
      LocalDate asOf,
      Short kol,
      Short kolCif,
      Integer minHariTunggak,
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

    // Pass 1: project KOL rekening per kontrak.
    List<ProjectedContract> projected = new ArrayList<>();
    Map<Long, Short> maxKolByDebtor = new HashMap<>();

    for (LoanContract loan : active) {
      ContractBalance balance = balances.get(loan.getId());
      if (balance == null) {
        continue;
      }

      BigDecimal baki = TunggakDendaKolEngine.nz(balance.getSaldoBerjalan());

      List<InstallmentSchedule> schedules =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());

      BigDecimal thresh = TunggakDendaKolEngine.nz(balance.getThreshDendaPct());
      String modeDenda =
          balance.getModeDenda() != null
              ? balance.getModeDenda()
              : TunggakDendaKolEngine.DENDA_SISA_PB;

      List<RowState> states = new ArrayList<>(schedules.size());
      for (InstallmentSchedule s : schedules) {
        states.add(TunggakDendaKolService.toState(s));
      }

      for (LocalDate day = tanggalSistem; !day.isAfter(asOf); day = day.plusDays(1)) {
        boolean dIsLibur = Boolean.TRUE.equals(liburByDay.get(day));
        for (RowState state : states) {
          TunggakDendaKolEngine.processRow(state, day, modeJto, dIsLibur, thresh, modeDenda);
          TunggakDendaKolEngine.refreshStatusWaktu(state, day);
        }
      }

      short projectedKol = TunggakDendaKolEngine.resolveKol(states, bands);

      int maxHari = 0;
      BigDecimal sisaPokok = BigDecimal.ZERO;
      BigDecimal sisaBunga = BigDecimal.ZERO;
      BigDecimal denda = BigDecimal.ZERO;
      for (RowState state : states) {
        if (state.getHariTunggak() > maxHari) {
          maxHari = state.getHariTunggak();
        }
        if (InstallmentStatus.PAID.equals(state.getStatus())) {
          continue;
        }
        sisaPokok = sisaPokok.add(TunggakDendaKolEngine.nz(state.getSisaPokok()));
        sisaBunga = sisaBunga.add(TunggakDendaKolEngine.nz(state.getSisaBunga()));
        denda = denda.add(TunggakDendaKolEngine.nz(state.getDenda()));
      }

      projected.add(
          new ProjectedContract(
              loan, projectedKol, maxHari, sisaPokok, sisaBunga, denda, baki));

      Long debtorId = loan.getDebtorId();
      if (debtorId != null) {
        maxKolByDebtor.merge(debtorId, projectedKol, (a, b) -> (short) Math.max(a, b));
      }
    }

    // Pass 2: assign KOL CIF, filter, accumulate NPL by KOL CIF.
    List<KolekListItemResponse> items = new ArrayList<>();
    Map<Short, BigDecimal> nplBaki = new HashMap<>();
    Map<Short, Integer> nplCount = new HashMap<>();

    for (ProjectedContract pc : projected) {
      if (!LaporanCabangSlice.matchesBranch(pc.loan.getKodeCabang(), cabangFilter, mlScope)) {
        continue;
      }
      short projectedKolCif =
          pc.loan.getDebtorId() != null
              ? maxKolByDebtor.getOrDefault(pc.loan.getDebtorId(), pc.projectedKol)
              : pc.projectedKol;

      accumulateNpl(nplBaki, nplCount, projectedKolCif, pc.baki);

      if (kol != null && pc.projectedKol != kol.shortValue()) {
        continue;
      }
      if (kolCif != null && projectedKolCif != kolCif.shortValue()) {
        continue;
      }
      if (minHariTunggak != null && pc.maxHari < minHariTunggak) {
        continue;
      }

      Debitur debtor = debiturs.get(pc.loan.getDebtorId());
      String debtorNama = debtor != null ? debtor.getNamaLengkap() : "";

      items.add(
          new KolekListItemResponse(
              pc.loan.getId(),
              pc.loan.getNomorRekeningKredit(),
              pc.loan.getNomorKontrak(),
              debtorNama,
              pc.projectedKol,
              projectedKolCif,
              pc.maxHari,
              pc.sisaPokok,
              pc.sisaBunga,
              pc.denda,
              pc.baki,
              pc.loan.getKodeCabang()));
    }

    items.sort(
        Comparator.comparing(
                (KolekListItemResponse i) -> Objects.requireNonNullElse(i.kolCif(), (short) 0))
            .reversed()
            .thenComparing(
                Comparator.comparing(
                        (KolekListItemResponse i) ->
                            Objects.requireNonNullElse(i.kolSaatIni(), (short) 0))
                    .reversed())
            .thenComparing(
                Comparator.comparingInt(
                        (KolekListItemResponse i) ->
                            Objects.requireNonNullElse(i.maxHariTunggak(), 0))
                    .reversed())
            .thenComparing(i -> Objects.requireNonNullElse(i.nomorRekeningKredit(), "")));

    return new KolekListResponse(
        tanggalSistem, asOf, JtoAsOfMode.PROJECTION, items, buildNpl(nplBaki, nplCount));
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

  private static void validateFilters(Integer minHariTunggak, Short kol, Short kolCif) {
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

  private static KolekNplSummaryResponse toNplSummary(List<Object[]> rows) {
    Map<Short, BigDecimal> baki = new HashMap<>();
    Map<Short, Integer> count = new HashMap<>();
    if (rows != null) {
      for (Object[] row : rows) {
        Short kolBucket = row[0] != null ? ((Number) row[0]).shortValue() : null;
        int cnt = row[1] != null ? ((Number) row[1]).intValue() : 0;
        BigDecimal sum =
            row[2] != null ? new BigDecimal(row[2].toString()) : BigDecimal.ZERO;
        accumulateNpl(baki, count, kolBucket, sum, cnt);
      }
    }
    return buildNpl(baki, count);
  }

  private static void accumulateNpl(
      Map<Short, BigDecimal> bakiByKol,
      Map<Short, Integer> countByKol,
      Short kol,
      BigDecimal baki) {
    if (baki == null || baki.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    accumulateNpl(bakiByKol, countByKol, kol, baki, 1);
  }

  private static void accumulateNpl(
      Map<Short, BigDecimal> bakiByKol,
      Map<Short, Integer> countByKol,
      Short kol,
      BigDecimal baki,
      int count) {
    if (baki == null || baki.compareTo(BigDecimal.ZERO) <= 0 || count <= 0) {
      return;
    }
    short bucket =
        (kol == null || kol < 1 || kol > 5) ? TunggakDendaKolEngine.KOL_DEFAULT : kol;
    bakiByKol.merge(bucket, baki, BigDecimal::add);
    countByKol.merge(bucket, count, Integer::sum);
  }

  private static KolekNplSummaryResponse buildNpl(
      Map<Short, BigDecimal> bakiByKol, Map<Short, Integer> countByKol) {
    Map<Integer, BigDecimal> bakiPerKol = new LinkedHashMap<>();
    Map<Integer, Integer> countPerKol = new LinkedHashMap<>();
    BigDecimal totalBaki = BigDecimal.ZERO;
    BigDecimal bakiNpl = BigDecimal.ZERO;

    for (int k = 1; k <= 5; k++) {
      BigDecimal b = bakiByKol.getOrDefault((short) k, BigDecimal.ZERO);
      int c = countByKol.getOrDefault((short) k, 0);
      bakiPerKol.put(k, b);
      countPerKol.put(k, c);
      totalBaki = totalBaki.add(b);
      if (k >= 3) {
        bakiNpl = bakiNpl.add(b);
      }
    }

    BigDecimal nplRatio =
        totalBaki.compareTo(BigDecimal.ZERO) == 0
            ? BigDecimal.ZERO
            : bakiNpl.divide(totalBaki, NPL_RATIO_SCALE, RoundingMode.HALF_UP);

    return new KolekNplSummaryResponse(bakiPerKol, totalBaki, bakiNpl, nplRatio, countPerKol);
  }

  private static KolekNplSummaryResponse emptyNpl() {
    return buildNpl(new HashMap<>(), new HashMap<>());
  }

  private static CabangSlice cabangSlice(String cabangFilter, List<String> mlScope) {
    List<String> cabangs = LaporanCabangSlice.concreteBranches(cabangFilter, mlScope);
    boolean cabangBlank = cabangs.isEmpty();
    Collection<String> param = cabangBlank ? List.of("") : cabangs;
    return new CabangSlice(cabangBlank, param);
  }

  private record CabangSlice(boolean cabangBlank, Collection<String> cabangs) {}

  private record ProjectedContract(
      LoanContract loan,
      short projectedKol,
      int maxHari,
      BigDecimal sisaPokok,
      BigDecimal sisaBunga,
      BigDecimal denda,
      BigDecimal baki) {}
}
