package com.motokredit.eod.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.eod.domain.AgunanEodSnapshot;
import com.motokredit.eod.domain.ContractEodSnapshot;
import com.motokredit.eod.domain.InstallmentEodSnapshot;
import com.motokredit.eod.repo.AgunanEodSnapshotRepository;
import com.motokredit.eod.repo.ContractEodSnapshotRepository;
import com.motokredit.eod.repo.InstallmentEodSnapshotRepository;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Snapshot EOD tanpa Mockito (JDK 27 / ByteBuddy tidak andal di lingkungan ini).
 */
class SnapshotAngsuranServiceTest {

  private static final LocalDate BUSINESS_DATE = LocalDate.of(2026, 11, 11);
  private static final long ACTIVE_ID = 10L;
  private static final long NULL_BALANCE_ID = 20L;
  private static final long MISSING_BALANCE_ID = 30L;
  private static final long PAID_OFF_ID = 40L;
  private static final long COMPLETE_AGUNAN_ID = 100L;
  private static final long DRAFT_AGUNAN_ID = 101L;
  private static final long PAID_OFF_AGUNAN_ID = 102L;

  private final List<LoanContract> loans = new ArrayList<>();
  private final Map<Long, ContractBalance> balances = new HashMap<>();
  private final Map<Long, List<InstallmentSchedule>> schedules = new HashMap<>();
  private final Map<Long, List<Agunan>> agunanByLoan = new HashMap<>();
  private final List<InstallmentEodSnapshot> savedInstallments = new ArrayList<>();
  private final List<ContractEodSnapshot> savedContracts = new ArrayList<>();
  private final List<AgunanEodSnapshot> savedAgunan = new ArrayList<>();

  private SnapshotAngsuranService service;

  @BeforeEach
  void setUp() {
    loans.clear();
    balances.clear();
    schedules.clear();
    agunanByLoan.clear();
    savedInstallments.clear();
    savedContracts.clear();
    savedAgunan.clear();

    LoanContractRepository loanRepo =
        proxy(
            LoanContractRepository.class,
            (method, args) -> {
              if ("findByStatusOrderByIdAsc".equals(method.getName())) {
                String status = (String) args[0];
                return loans.stream()
                    .filter(loan -> status.equals(loan.getStatus()))
                    .sorted(Comparator.comparing(LoanContract::getId))
                    .toList();
              }
              throw unsupported(method.getName());
            });

    ContractBalanceRepository balanceRepo =
        proxy(
            ContractBalanceRepository.class,
            (method, args) -> {
              if ("findAllById".equals(method.getName())) {
                List<ContractBalance> found = new ArrayList<>();
                for (Object id : (Iterable<?>) args[0]) {
                  ContractBalance balance = balances.get((Long) id);
                  if (balance != null) {
                    found.add(balance);
                  }
                }
                return found;
              }
              throw unsupported(method.getName());
            });

    InstallmentScheduleRepository scheduleRepo =
        proxy(
            InstallmentScheduleRepository.class,
            (method, args) -> {
              if ("findByLoanContractIdOrderByNoAngsuranAsc".equals(method.getName())) {
                return schedules.getOrDefault((Long) args[0], List.of());
              }
              throw unsupported(method.getName());
            });

    AgunanRepository agunanRepo =
        proxy(
            AgunanRepository.class,
            (method, args) -> {
              if ("findByLoanContractIdOrderByCreatedAtDesc".equals(method.getName())) {
                return agunanByLoan.getOrDefault((Long) args[0], List.of());
              }
              throw unsupported(method.getName());
            });

    InstallmentEodSnapshotRepository installmentSnapRepo =
        proxy(
            InstallmentEodSnapshotRepository.class,
            (method, args) -> {
              if ("saveAll".equals(method.getName())) {
                return capture(args[0], savedInstallments);
              }
              throw unsupported(method.getName());
            });

    ContractEodSnapshotRepository contractSnapRepo =
        proxy(
            ContractEodSnapshotRepository.class,
            (method, args) -> {
              if ("saveAll".equals(method.getName())) {
                return capture(args[0], savedContracts);
              }
              throw unsupported(method.getName());
            });

    AgunanEodSnapshotRepository agunanSnapRepo =
        proxy(
            AgunanEodSnapshotRepository.class,
            (method, args) -> {
              if ("saveAll".equals(method.getName())) {
                return capture(args[0], savedAgunan);
              }
              throw unsupported(method.getName());
            });

    service =
        new SnapshotAngsuranService(
            loanRepo,
            scheduleRepo,
            balanceRepo,
            agunanRepo,
            installmentSnapRepo,
            contractSnapRepo,
            agunanSnapRepo);
  }

  @Test
  void activeContract_copiesTitipanPpkaAndCompleteAgunan_skipsDraftAndPaidOff() {
    LoanContract active = loan(ACTIVE_ID, LoanContractStatus.ACTIVE, "25000.25");
    active.setKolSaatIni((short) 2);
    active.setKolCif((short) 3);
    loans.add(active);
    balances.put(ACTIVE_ID, balance(ACTIVE_ID, "150000.50", "9000000.00"));
    schedules.put(ACTIVE_ID, List.of(installment(1000L, ACTIVE_ID)));
    agunanByLoan.put(
        ACTIVE_ID,
        List.of(
            agunan(
                COMPLETE_AGUNAN_ID,
                ACTIVE_ID,
                AgunanStatus.COMPLETE,
                "MOTOR",
                "HONDA",
                "BEAT",
                2019,
                "B 1234 XY",
                "MESIN-1",
                "RANGKA-1",
                "40000000.00"),
            agunan(
                DRAFT_AGUNAN_ID,
                ACTIVE_ID,
                AgunanStatus.DRAFT,
                "DRAFT",
                "DRAFT",
                "DRAFT",
                2020,
                "B 9999 ZZ",
                "MESIN-DRAFT",
                "RANGKA-DRAFT",
                "1.00")));

    loans.add(loan(NULL_BALANCE_ID, LoanContractStatus.ACTIVE, null));
    ContractBalance nullTitipan = balance(NULL_BALANCE_ID, null, "100.00");
    nullTitipan.setSaldoTitipan(null);
    balances.put(NULL_BALANCE_ID, nullTitipan);

    loans.add(loan(MISSING_BALANCE_ID, LoanContractStatus.ACTIVE, null));

    loans.add(loan(PAID_OFF_ID, LoanContractStatus.PAID_OFF, "999.00"));
    balances.put(PAID_OFF_ID, balance(PAID_OFF_ID, "500.00", "500.00"));
    schedules.put(PAID_OFF_ID, List.of(installment(1001L, PAID_OFF_ID)));
    agunanByLoan.put(
        PAID_OFF_ID,
        List.of(
            agunan(
                PAID_OFF_AGUNAN_ID,
                PAID_OFF_ID,
                AgunanStatus.COMPLETE,
                "MOTOR",
                "YAMAHA",
                "NMAX",
                2021,
                "B 1 PAID",
                "MESIN-PAID",
                "RANGKA-PAID",
                "1000.00")));

    SnapshotAngsuranService.Result result = service.run(BUSINESS_DATE);

    assertEquals(1, result.contracts());
    assertEquals(1, result.rows());
    assertEquals(3, result.contractSnaps());
    assertEquals(1, result.pendingAgunan().size());

    ContractEodSnapshot activeSnap = contractSnap(result, ACTIVE_ID);
    assertMoney("150000.50", activeSnap.getSaldoTitipan());
    assertMoney("25000.25", activeSnap.getSaldoPpka());
    assertMoney("9000000.00", activeSnap.getBakiDebet());
    assertEquals(Short.valueOf((short) 2), activeSnap.getKolSaatItu());
    assertEquals(Short.valueOf((short) 3), activeSnap.getKolCifSaatItu());
    assertTrue(activeSnap.isAgunanDisalin());
    assertEquals(BUSINESS_DATE, activeSnap.getBusinessDate());

    AgunanEodSnapshot agunanSnap = result.pendingAgunan().get(0);
    assertEquals(COMPLETE_AGUNAN_ID, agunanSnap.getAgunanId());
    assertEquals(ACTIVE_ID, agunanSnap.getLoanContractId());
    assertEquals(BUSINESS_DATE, agunanSnap.getBusinessDate());
    assertEquals("MOTOR", agunanSnap.getJenisKendaraan());
    assertEquals("HONDA", agunanSnap.getMerk());
    assertEquals("BEAT", agunanSnap.getTipe());
    assertEquals(2019, agunanSnap.getTahunPembuatan());
    assertEquals("B 1234 XY", agunanSnap.getNomorPolisi());
    assertEquals("MESIN-1", agunanSnap.getNomorMesin());
    assertEquals("RANGKA-1", agunanSnap.getNomorRangka());
    assertMoney("40000000.00", agunanSnap.getNilaiTaksasi());
    assertNull(agunanSnap.getEodRunId());

    assertTrue(
        result.pendingAgunan().stream().noneMatch(row -> DRAFT_AGUNAN_ID == row.getAgunanId()));
    assertTrue(
        result.pendingAgunan().stream()
            .noneMatch(row -> PAID_OFF_AGUNAN_ID == row.getAgunanId()));

    ContractEodSnapshot nullSnap = contractSnap(result, NULL_BALANCE_ID);
    assertMoney("0", nullSnap.getSaldoTitipan());
    assertMoney("0", nullSnap.getSaldoPpka());
    assertTrue(nullSnap.isAgunanDisalin());
    assertTrue(
        result.pendingAgunan().stream()
            .noneMatch(row -> NULL_BALANCE_ID == row.getLoanContractId()));

    ContractEodSnapshot missingSnap = contractSnap(result, MISSING_BALANCE_ID);
    assertMoney("0", missingSnap.getSaldoTitipan());
    assertMoney("0", missingSnap.getSaldoPpka());
    assertTrue(missingSnap.isAgunanDisalin());

    assertTrue(
        result.pendingContracts().stream()
            .noneMatch(row -> PAID_OFF_ID == row.getLoanContractId()));
    assertTrue(
        result.pending().stream().noneMatch(row -> PAID_OFF_ID == row.getLoanContractId()));
    assertEquals(ACTIVE_ID, result.pending().get(0).getLoanContractId());
    assertNull(result.pending().get(0).getEodRunId());
    assertNull(activeSnap.getEodRunId());

    service.persist(77L, result);

    assertEquals(77L, activeSnap.getEodRunId());
    assertEquals(77L, result.pending().get(0).getEodRunId());
    assertEquals(77L, agunanSnap.getEodRunId());
    assertEquals(1, savedAgunan.size());
    assertEquals(77L, savedAgunan.get(0).getEodRunId());
    assertEquals(COMPLETE_AGUNAN_ID, savedAgunan.get(0).getAgunanId());
    assertEquals(3, savedContracts.size());
    assertEquals(1, savedInstallments.size());
    assertTrue(savedContracts.stream().allMatch(row -> Long.valueOf(77L).equals(row.getEodRunId())));
    assertTrue(
        savedContracts.stream().noneMatch(row -> PAID_OFF_ID == row.getLoanContractId()));
    assertTrue(
        savedInstallments.stream().noneMatch(row -> PAID_OFF_ID == row.getLoanContractId()));
    assertTrue(savedAgunan.stream().noneMatch(row -> DRAFT_AGUNAN_ID == row.getAgunanId()));
  }

  private static ContractEodSnapshot contractSnap(
      SnapshotAngsuranService.Result result, long loanId) {
    return result.pendingContracts().stream()
        .filter(row -> loanId == row.getLoanContractId())
        .findFirst()
        .orElseThrow();
  }

  private static void assertMoney(String expected, BigDecimal actual) {
    assertEquals(0, new BigDecimal(expected).compareTo(actual));
  }

  private static LoanContract loan(long id, String status, String saldoPpka) {
    LoanContract loan = new LoanContract();
    ReflectionTestUtils.setField(loan, "id", id);
    loan.setStatus(status);
    if (saldoPpka != null) {
      loan.setSaldoPpkaTercatat(new BigDecimal(saldoPpka));
    }
    return loan;
  }

  private static ContractBalance balance(long loanId, String titipan, String berjalan) {
    ContractBalance balance = new ContractBalance();
    balance.setLoanContractId(loanId);
    if (titipan != null) {
      balance.setSaldoTitipan(new BigDecimal(titipan));
    }
    if (berjalan != null) {
      balance.setSaldoBerjalan(new BigDecimal(berjalan));
    }
    return balance;
  }

  private static InstallmentSchedule installment(long id, long loanId) {
    InstallmentSchedule row = new InstallmentSchedule();
    ReflectionTestUtils.setField(row, "id", id);
    row.setLoanContractId(loanId);
    row.setNoAngsuran(1);
    row.setTglJatuhTempo(LocalDate.of(2026, 12, 12));
    row.setPokok(new BigDecimal("100000.00"));
    row.setBunga(new BigDecimal("10000.00"));
    row.setTotal(new BigDecimal("110000.00"));
    row.setSisaPokok(new BigDecimal("100000.00"));
    row.setSisaBunga(new BigDecimal("10000.00"));
    row.setDenda(BigDecimal.ZERO);
    row.setHariTunggak(0);
    row.setHariTunggakLibur(0);
    row.setStatus("UNPAID");
    return row;
  }

  private static Agunan agunan(
      long id,
      long loanId,
      String status,
      String jenis,
      String merk,
      String tipe,
      int tahun,
      String nomorPolisi,
      String nomorMesin,
      String nomorRangka,
      String nilaiTaksasi) {
    Agunan agunan = new Agunan();
    ReflectionTestUtils.setField(agunan, "id", id);
    agunan.setLoanContractId(loanId);
    agunan.setStatus(status);
    agunan.setJenisKendaraan(jenis);
    agunan.setMerk(merk);
    agunan.setTipe(tipe);
    agunan.setTahunPembuatan(tahun);
    agunan.setNomorPolisi(nomorPolisi);
    agunan.setNomorMesin(nomorMesin);
    agunan.setNomorRangka(nomorRangka);
    agunan.setNilaiTaksasi(new BigDecimal(nilaiTaksasi));
    return agunan;
  }

  private static UnsupportedOperationException unsupported(String name) {
    return new UnsupportedOperationException("Unexpected repo call: " + name);
  }

  @FunctionalInterface
  private interface Invoker {
    Object invoke(java.lang.reflect.Method method, Object[] args) throws Throwable;
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, Invoker invoker) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (proxy, method, args) -> {
              if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                  case "toString" -> type.getSimpleName() + "Proxy";
                  case "hashCode" -> System.identityHashCode(proxy);
                  case "equals" -> proxy == args[0];
                  default -> throw unsupported(method.getName());
                };
              }
              return invoker.invoke(method, args == null ? new Object[0] : args);
            });
  }

  private static <T> List<T> capture(Object arg, List<T> saved) {
    List<T> incoming = new ArrayList<>();
    for (Object row : (Iterable<?>) arg) {
      @SuppressWarnings("unchecked")
      T typed = (T) row;
      incoming.add(typed);
    }
    saved.addAll(incoming);
    return incoming;
  }
}
