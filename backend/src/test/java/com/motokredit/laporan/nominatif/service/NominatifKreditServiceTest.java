package com.motokredit.laporan.nominatif.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.domain.AgunanEodSnapshot;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.domain.ContractEodSnapshot;
import com.motokredit.eod.domain.InstallmentEodSnapshot;
import com.motokredit.eod.repo.AgunanEodSnapshotRepository;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.repo.ContractEodSnapshotRepository;
import com.motokredit.eod.repo.InstallmentEodSnapshotRepository;
import com.motokredit.eod.repo.SystemBusinessDateRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.nominatif.repo.NominatifKreditRepository;
import com.motokredit.laporan.nominatif.repo.NominatifSnapshotRow;
import com.motokredit.laporan.nominatif.web.dto.NominatifAgunanDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifAngsuranRiwayatDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifDetailResponse;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalBerjalanBarisDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifListItemResponse;
import com.motokredit.laporan.nominatif.web.dto.NominatifListResponse;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.repo.ProductRepository;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Nominatif backdate tanpa Mockito (JDK 27 / ByteBuddy tidak andal di lingkungan ini). Repositori
 * diganti proxy JDK.
 */
class NominatifKreditServiceTest {

  private static final LocalDate SYSTEM = LocalDate.of(2026, 11, 22);
  private static final LocalDate POSISI = LocalDate.of(2026, 11, 12);
  private static final LocalDate TUTUP = LocalDate.of(2026, 11, 11);
  private static final String MSG_FUTURE = "Tanggal posisi tidak boleh setelah tanggal sistem.";
  private static final String MSG_MISSING =
      "Posisi tanggal ini belum tersedia. Tutup buku sehari sebelumnya belum ada.";
  private static final String MSG_UNKNOWN = "Kredit tidak ditemukan.";
  private static final String MSG_ABSENT = "Rekening tidak ada pada posisi ini.";

  private LocalDate systemDate;
  private final Set<LocalDate> closedBooks = new HashSet<>();
  private final Map<Long, LoanContract> loans = new HashMap<>();
  private final Map<Long, Debitur> debiturs = new HashMap<>();
  private final List<ContractEodSnapshot> contractSnaps = new ArrayList<>();
  private final List<InstallmentEodSnapshot> installmentSnaps = new ArrayList<>();
  private final List<AgunanEodSnapshot> agunanSnaps = new ArrayList<>();
  private final List<AutoDebetAllocation> allocations = new ArrayList<>();
  private final List<NominatifSnapshotRow> listRows = new ArrayList<>();
  private final List<LocalDate> listTutupBukuCalls = new ArrayList<>();
  private final List<LocalDate> listInstallmentDates = new ArrayList<>();
  private final List<LocalDate> detailContractDates = new ArrayList<>();
  private final List<LocalDate> detailInstallmentDates = new ArrayList<>();

  private NominatifKreditService service;

  @BeforeEach
  void setUp() {
    systemDate = SYSTEM;
    closedBooks.clear();
    loans.clear();
    debiturs.clear();
    contractSnaps.clear();
    installmentSnaps.clear();
    agunanSnaps.clear();
    allocations.clear();
    listRows.clear();
    listTutupBukuCalls.clear();
    listInstallmentDates.clear();
    detailContractDates.clear();
    detailInstallmentDates.clear();

    SystemDateService dates =
        new SystemDateService(proxy(SystemBusinessDateRepository.class, (method, args) -> {
          throw unsupported(method.getName());
        })) {
          @Override
          public LocalDate current() {
            return systemDate;
          }
        };

    service =
        new NominatifKreditService(
            proxy(
                NominatifKreditRepository.class,
                (method, args) -> {
                  if ("findNominatifSnapshotRows".equals(method.getName())) {
                    listTutupBukuCalls.add((LocalDate) args[0]);
                    return List.copyOf(listRows);
                  }
                  throw unsupported(method.getName());
                }),
            proxy(
                LoanContractRepository.class,
                (method, args) -> {
                  if ("findById".equals(method.getName())) {
                    return Optional.ofNullable(loans.get(args[0]));
                  }
                  throw unsupported(method.getName());
                }),
            proxy(
                InstallmentEodSnapshotRepository.class,
                (method, args) -> {
                  if ("findByBusinessDateAndLoanContractIdIn".equals(method.getName())) {
                    LocalDate date = (LocalDate) args[0];
                    listInstallmentDates.add(date);
                    Collection<?> ids = (Collection<?>) args[1];
                    return installmentSnaps.stream()
                        .filter(
                            row ->
                                date.equals(row.getBusinessDate())
                                    && ids.contains(row.getLoanContractId()))
                        .toList();
                  }
                  if ("findByLoanContractIdAndBusinessDateOrderByNoAngsuranAsc"
                      .equals(method.getName())) {
                    Long loanId = (Long) args[0];
                    LocalDate date = (LocalDate) args[1];
                    detailInstallmentDates.add(date);
                    return installmentSnaps.stream()
                        .filter(
                            row ->
                                loanId.equals(row.getLoanContractId())
                                    && date.equals(row.getBusinessDate()))
                        .sorted(Comparator.comparingInt(InstallmentEodSnapshot::getNoAngsuran))
                        .toList();
                  }
                  throw unsupported(method.getName());
                }),
            proxy(
                ContractEodSnapshotRepository.class,
                (method, args) -> {
                  if ("existsByBusinessDate".equals(method.getName())) {
                    return closedBooks.contains(args[0]);
                  }
                  if ("findByLoanContractIdAndBusinessDate".equals(method.getName())) {
                    Long loanId = (Long) args[0];
                    LocalDate date = (LocalDate) args[1];
                    detailContractDates.add(date);
                    return contractSnaps.stream()
                        .filter(
                            row ->
                                loanId.equals(row.getLoanContractId())
                                    && date.equals(row.getBusinessDate()))
                        .findFirst();
                  }
                  throw unsupported(method.getName());
                }),
            proxy(
                AgunanEodSnapshotRepository.class,
                (method, args) -> {
                  if ("findByLoanContractIdAndBusinessDateOrderByAgunanIdAsc"
                      .equals(method.getName())) {
                    Long loanId = (Long) args[0];
                    LocalDate date = (LocalDate) args[1];
                    return agunanSnaps.stream()
                        .filter(
                            row ->
                                loanId.equals(row.getLoanContractId())
                                    && date.equals(row.getBusinessDate()))
                        .sorted(
                            Comparator.comparing(
                                AgunanEodSnapshot::getAgunanId,
                                Comparator.nullsLast(Long::compareTo)))
                        .toList();
                  }
                  throw unsupported(method.getName());
                }),
            proxy(
                AutoDebetAllocationRepository.class,
                (method, args) -> {
                  if ("findByLoanContractIdOrderByBusinessDateAscIdAsc".equals(method.getName())) {
                    Long loanId = (Long) args[0];
                    return allocations.stream()
                        .filter(row -> loanId.equals(row.getLoanContractId()))
                        .toList();
                  }
                  throw unsupported(method.getName());
                }),
            proxy(
                DebiturRepository.class,
                (method, args) -> {
                  if ("findById".equals(method.getName())) {
                    return Optional.ofNullable(debiturs.get(args[0]));
                  }
                  throw unsupported(method.getName());
                }),
            proxy(ProductRepository.class, (method, args) -> {
              throw unsupported(method.getName());
            }),
            dates);
  }

  @Test
  void posisi12Nov_readsBusinessDate11Nov() {
    loan(1L, LoanContractStatus.ACTIVE);
    contractSnap(1L, TUTUP, true);
    listRow(1L, LoanContractStatus.ACTIVE, new BigDecimal("150.00"));

    NominatifListResponse list = list(POSISI);
    NominatifDetailResponse detail = service.detail(1L, POSISI);

    assertEquals(SYSTEM, list.tanggalSistem());
    assertEquals(POSISI, list.posisi());
    assertEquals(TUTUP, list.tanggalTutupBuku());
    assertEquals(List.of(TUTUP), listTutupBukuCalls);
    assertEquals(List.of(TUTUP), listInstallmentDates);
    assertEquals(POSISI, detail.posisi());
    assertEquals(TUTUP, detail.tanggalTutupBuku());
    assertEquals(SYSTEM, detail.tanggalSistem());
    assertEquals(List.of(TUTUP), detailContractDates);
    assertEquals(List.of(TUTUP), detailInstallmentDates);
  }

  @Test
  void omittedPosisi_usesSystemDate() {
    loan(1L, LoanContractStatus.ACTIVE);
    contractSnap(1L, SYSTEM.minusDays(1), true);

    NominatifListResponse list = list(null);
    NominatifDetailResponse detail = service.detail(1L, null);

    assertEquals(SYSTEM, list.tanggalSistem());
    assertEquals(SYSTEM, list.posisi());
    assertEquals(SYSTEM.minusDays(1), list.tanggalTutupBuku());
    assertEquals(List.of(SYSTEM.minusDays(1)), listTutupBukuCalls);
    assertEquals(SYSTEM, detail.posisi());
    assertEquals(SYSTEM.minusDays(1), detail.tanggalTutupBuku());
    assertEquals(List.of(SYSTEM.minusDays(1)), detailContractDates);
  }

  @Test
  void futurePosisi_isRejected_evenWhenPriorBookExists() {
    closedBooks.add(SYSTEM);
    listRow(1L, LoanContractStatus.ACTIVE, BigDecimal.ZERO);
    loan(1L, LoanContractStatus.ACTIVE);

    LocalDate future = SYSTEM.plusDays(1);
    assertApi(HttpStatus.BAD_REQUEST, MSG_FUTURE, () -> list(future));
    assertApi(HttpStatus.BAD_REQUEST, MSG_FUTURE, () -> service.detail(1L, future));
    assertTrue(listTutupBukuCalls.isEmpty());
    assertTrue(detailContractDates.isEmpty());
  }

  @Test
  void posisiWithoutPriorSnapshot_isRejected() {
    assertApi(HttpStatus.BAD_REQUEST, MSG_MISSING, () -> list(POSISI));
    assertApi(HttpStatus.BAD_REQUEST, MSG_MISSING, () -> service.detail(1L, POSISI));
    assertTrue(listTutupBukuCalls.isEmpty());
  }

  @Test
  void unknownLoan_staysNotFound_andLoanMissingFromSnapshot_isRejected() {
    closedBooks.add(TUTUP);

    assertApi(HttpStatus.NOT_FOUND, MSG_UNKNOWN, () -> service.detail(99L, POSISI));

    loan(7L, LoanContractStatus.ACTIVE);
    assertApi(HttpStatus.BAD_REQUEST, MSG_ABSENT, () -> service.detail(7L, POSISI));
  }

  @Test
  void sisaPokokEfektif_excludesInstallmentDueOnPosisi() {
    LoanContract loan = loan(1L, LoanContractStatus.ACTIVE);
    loan.setKolSaatIni((short) 1);
    loan.setSaldoPpkaTercatat(new BigDecimal("999.00"));
    ContractEodSnapshot snap = contractSnap(1L, TUTUP, true);
    snap.setKolSaatItu((short) 4);
    snap.setKolCifSaatItu((short) 5);
    snap.setSaldoTitipan(new BigDecimal("150.00"));
    snap.setSaldoPpka(new BigDecimal("80.00"));
    listRow(1L, LoanContractStatus.PAID_OFF, new BigDecimal("150.00"));

    installment(
        1L, TUTUP, 11L, 1, POSISI, InstallmentStatus.DUE, "100.00", "10.00", "1.00", 5);
    installment(
        1L,
        TUTUP,
        12L,
        2,
        POSISI.plusDays(1),
        InstallmentStatus.BEFOREDUE,
        "200.00",
        "20.00",
        "2.00",
        0);
    installment(
        1L,
        TUTUP,
        13L,
        3,
        POSISI.plusDays(8),
        InstallmentStatus.PAID,
        "999.00",
        "99.00",
        "9.00",
        40);

    NominatifListItemResponse item = list(POSISI).items().get(0);
    NominatifDetailResponse detail = service.detail(1L, POSISI);

    assertMoney("300.00", item.sisaPokok());
    assertMoney("30.00", item.sisaBunga());
    assertMoney("3.00", item.denda());
    assertMoney("200.00", item.sisaPokokEff());
    assertEquals(40, item.maxHariTunggak());
    assertEquals(Short.valueOf((short) 4), item.kolSaatIni());
    assertEquals(Short.valueOf((short) 5), item.kolCif());
    assertMoney("150.00", item.saldoTitipan());
    assertEquals(LoanContractStatus.ACTIVE, item.status());

    assertMoney("300.00", detail.sisaPokok());
    assertMoney("200.00", detail.sisaPokokEff());
    assertEquals(40, detail.maxHariTunggak());
    assertEquals(Short.valueOf((short) 4), detail.kolSaatIni());
    assertEquals(Short.valueOf((short) 5), detail.kolCif());
    assertMoney("150.00", detail.saldoTitipan());
    assertMoney("80.00", detail.saldoPpkaTercatat());
    assertEquals("Siti Lestari", detail.debtorNama());
    assertMoney("10000000.00", detail.plafon());
    assertEquals(3, detail.jadwalBerjalan().baris().size());
    NominatifJadwalBerjalanBarisDto dueOnPosisi =
        detail.jadwalBerjalan().baris().stream()
            .filter(row -> POSISI.equals(row.tglJatuhTempo()))
            .findFirst()
            .orElseThrow();
    assertMoney("100.00", dueOnPosisi.sisaPokok());
    assertEquals(1, detail.jadwalRingkas().jatuhTempo());
    assertEquals(1, detail.jadwalRingkas().lunas());
    assertEquals(1, detail.jadwalRingkas().belumJatuhTempo());
  }

  @Test
  void allocationOnTutupBuku_isIncluded_andAllocationOnPosisi_isExcluded() {
    loan(50L, LoanContractStatus.ACTIVE);
    contractSnap(50L, TUTUP, true);
    installment(
        50L, TUTUP, 501L, 1, POSISI.plusDays(1), InstallmentStatus.BEFOREDUE, "10.00", "1.00", "0.00", 0);
    allocation(1L, 50L, 501L, TUTUP.minusDays(1), AutoDebetAllocation.SUMBER_AUTO_DEBET);
    allocation(2L, 50L, 501L, TUTUP, AutoDebetAllocation.SUMBER_MANUAL_DEBET);
    allocation(3L, 50L, 501L, TUTUP, AutoDebetAllocation.SUMBER_PELUNASAN_DIPERCEPAT);
    allocation(4L, 50L, 501L, POSISI, AutoDebetAllocation.SUMBER_AUTO_DEBET);
    allocation(5L, 50L, 501L, TUTUP, "LAIN");

    NominatifDetailResponse detail = service.detail(50L, POSISI);
    Set<Long> ids = new HashSet<>();
    Set<LocalDate> dates = new HashSet<>();
    for (NominatifJadwalBerjalanBarisDto baris : detail.jadwalBerjalan().baris()) {
      for (NominatifAngsuranRiwayatDto riwayat : baris.riwayat()) {
        ids.add(riwayat.id());
        dates.add(riwayat.businessDate());
      }
    }

    assertEquals(Set.of(1L, 2L, 3L), ids);
    assertTrue(dates.contains(TUTUP));
    assertTrue(dates.contains(TUTUP.minusDays(1)));
    assertFalse(dates.contains(POSISI));
    assertFalse(ids.contains(4L));
    assertFalse(ids.contains(5L));
  }

  @Test
  void preFeatureSnapshot_keepsNullBalances_andIgnoresAgunanThatWasNotCopied() {
    LoanContract loan = loan(30L, LoanContractStatus.ACTIVE);
    loan.setPlafon(new BigDecimal("1.005"));
    loan.setSaldoPpkaTercatat(new BigDecimal("999.00"));
    contractSnap(30L, TUTUP, false);
    agunan(30L, TUTUP, 99L, "LIVE", "100.00");
    listRow(30L, LoanContractStatus.ACTIVE, null);

    NominatifListItemResponse item = list(POSISI).items().get(0);
    NominatifDetailResponse detail = service.detail(30L, POSISI);

    assertNull(item.saldoTitipan());
    assertNull(detail.saldoTitipan());
    assertNull(detail.saldoPpkaTercatat());
    assertFalse(detail.agunanTersedia());
    assertTrue(detail.agunan().isEmpty());
    assertNull(detail.ltvPercent());
  }

  @Test
  void agunanDisalinTrue_withZeroRows_isAvailableAndEmpty() {
    loan(31L, LoanContractStatus.ACTIVE);
    contractSnap(31L, TUTUP, true);

    NominatifDetailResponse detail = service.detail(31L, POSISI);

    assertTrue(detail.agunanTersedia());
    assertTrue(detail.agunan().isEmpty());
    assertNull(detail.ltvPercent());
  }

  @Test
  void agunanDisalin_usesSnapshotTaksasiAndLivePlafon() {
    LoanContract loan = loan(32L, LoanContractStatus.ACTIVE);
    loan.setPlafon(new BigDecimal("250000.00"));
    contractSnap(32L, TUTUP, true);
    agunan(32L, TUTUP, 10L, "HONDA", "400000.00");
    agunan(32L, TUTUP, 20L, "YAMAHA", "600000.00");

    NominatifDetailResponse detail = service.detail(32L, POSISI);
    assertTrue(detail.agunanTersedia());
    assertEquals(2, detail.agunan().size());
    NominatifAgunanDto first = detail.agunan().get(0);
    assertEquals(10L, first.id());
    assertEquals("MOTOR", first.jenisKendaraan());
    assertEquals("HONDA", first.merk());
    assertEquals("BEAT", first.tipe());
    assertEquals(2019, first.tahunPembuatan());
    assertEquals("B 1234 XY", first.nomorPolisi());
    assertEquals("MESIN-1", first.nomorMesin());
    assertEquals("RANGKA-1", first.nomorRangka());
    assertMoney("400000.00", first.nilaiTaksasi());
    assertEquals(20L, detail.agunan().get(1).id());
    assertMoney("25.00", detail.ltvPercent());

    loan.setPlafon(null);
    assertNull(service.detail(32L, POSISI).ltvPercent());
    loan.setPlafon(BigDecimal.ZERO);
    assertNull(service.detail(32L, POSISI).ltvPercent());
    loan.setPlafon(new BigDecimal("-1"));
    assertNull(service.detail(32L, POSISI).ltvPercent());

    agunanSnaps.clear();
    agunan(32L, TUTUP, 10L, "HONDA", "0.00");
    loan.setPlafon(new BigDecimal("250000.00"));
    assertNull(service.detail(32L, POSISI).ltvPercent());
    assertEquals(1, service.detail(32L, POSISI).agunan().size());

    agunanSnaps.clear();
    agunan(32L, TUTUP, 10L, "HONDA", "100.00");
    loan.setPlafon(new BigDecimal("1.005"));
    assertMoney("1.01", service.detail(32L, POSISI).ltvPercent());
  }

  @Test
  void statusFilterWithoutActive_returnsNoRows() {
    closedBooks.add(TUTUP);
    listRow(40L, LoanContractStatus.PAID_OFF, BigDecimal.ZERO);

    NominatifListResponse response =
        service.list(
            null,
            List.of(LoanContractStatus.PAID_OFF),
            null,
            null,
            null,
            null,
            null,
            false,
            POSISI,
            "001",
            List.of("001"));

    assertTrue(response.items().isEmpty());
    assertEquals(POSISI, response.posisi());
    assertEquals(TUTUP, response.tanggalTutupBuku());
    assertTrue(listTutupBukuCalls.isEmpty());
  }

  @Test
  void paidOffLiveContract_isListedAsActiveWhenSnapshotExists() {
    LoanContract loan = loan(40L, LoanContractStatus.PAID_OFF);
    contractSnap(40L, TUTUP, true);
    listRow(40L, LoanContractStatus.PAID_OFF, new BigDecimal("10.00"));

    NominatifListItemResponse item = list(POSISI).items().get(0);
    NominatifDetailResponse detail = service.detail(40L, POSISI);

    assertEquals(LoanContractStatus.PAID_OFF, loan.getStatus());
    assertEquals(LoanContractStatus.ACTIVE, item.status());
    assertEquals(40L, item.loanContractId());
    assertEquals(LoanContractStatus.ACTIVE, detail.status());
    assertEquals(TUTUP, detail.tanggalTutupBuku());
  }

  private NominatifListResponse list(LocalDate posisi) {
    return service.list(null, null, null, null, null, null, null, false, posisi, "001", List.of("001"));
  }

  private static void assertApi(HttpStatus status, String message, Executable call) {
    ApiException ex = assertThrows(ApiException.class, call);
    assertEquals(status, ex.getStatus());
    assertEquals(message, ex.getMessage());
  }

  private static void assertMoney(String expected, BigDecimal actual) {
    assertEquals(0, new BigDecimal(expected).compareTo(actual), expected + " vs " + actual);
  }

  private LoanContract loan(long id, String status) {
    LoanContract loan = new LoanContract();
    ReflectionTestUtils.setField(loan, "id", id);
    loan.setStatus(status);
    loan.setDebtorId(id);
    loan.setNoReferensiInternal("REF-" + id);
    loan.setNomorKontrak("K-" + id);
    loan.setNomorRekeningKredit("R-" + id);
    loan.setPlafon(new BigDecimal("10000000.00"));
    loan.setTenorBulan(12);
    loan.setTanggalMulai(LocalDate.of(2026, 1, 1));
    loan.setKolSaatIni((short) 1);
    loan.setKolCif((short) 1);
    loan.setSaldoPpkaTercatat(new BigDecimal("999.00"));
    loans.put(id, loan);

    Debitur debitur = new Debitur();
    ReflectionTestUtils.setField(debitur, "id", id);
    debitur.setCif("C" + id);
    debitur.setNik("32010000000000" + id);
    debitur.setNamaLengkap("Siti Lestari");
    debiturs.put(id, debitur);
    return loan;
  }

  private ContractEodSnapshot contractSnap(long loanId, LocalDate businessDate, boolean disalin) {
    ContractEodSnapshot snap = new ContractEodSnapshot();
    snap.setLoanContractId(loanId);
    snap.setBusinessDate(businessDate);
    snap.setKolSaatItu((short) 4);
    snap.setKolCifSaatItu((short) 5);
    snap.setAgunanDisalin(disalin);
    snap.setBakiDebet(BigDecimal.ZERO);
    contractSnaps.add(snap);
    closedBooks.add(businessDate);
    return snap;
  }

  private void listRow(long loanId, String statusLive, BigDecimal titipan) {
    listRows.add(
        new NominatifSnapshotRow(
            loanId,
            "R-" + loanId,
            "K-" + loanId,
            "REF-" + loanId,
            "C" + loanId,
            "Siti Lestari",
            9L,
            "PRD",
            "Produk",
            new BigDecimal("10000000.00"),
            12,
            LocalDate.of(2026, 1, 1),
            (short) 4,
            (short) 5,
            titipan,
            statusLive,
            "001"));
  }

  private void installment(
      long loanId,
      LocalDate businessDate,
      long scheduleId,
      int no,
      LocalDate jatuhTempo,
      String status,
      String sisaPokok,
      String sisaBunga,
      String denda,
      int hariTunggak) {
    InstallmentEodSnapshot row = new InstallmentEodSnapshot();
    row.setLoanContractId(loanId);
    row.setBusinessDate(businessDate);
    row.setInstallmentScheduleId(scheduleId);
    row.setNoAngsuran(no);
    row.setTglJatuhTempo(jatuhTempo);
    row.setPokok(new BigDecimal("100.00"));
    row.setBunga(new BigDecimal("10.00"));
    row.setTotal(new BigDecimal("110.00"));
    row.setSisaPokok(new BigDecimal(sisaPokok));
    row.setSisaBunga(new BigDecimal(sisaBunga));
    row.setDenda(new BigDecimal(denda));
    row.setHariTunggak(hariTunggak);
    row.setHariTunggakLibur(0);
    row.setStatus(status);
    installmentSnaps.add(row);
  }

  private void allocation(long id, long loanId, long scheduleId, LocalDate date, String sumber) {
    AutoDebetAllocation row = new AutoDebetAllocation();
    ReflectionTestUtils.setField(row, "id", id);
    row.setLoanContractId(loanId);
    row.setInstallmentScheduleId(scheduleId);
    row.setBusinessDate(date);
    row.setSumber(sumber);
    row.setNoAngsuran(1);
    allocations.add(row);
  }

  private void agunan(long loanId, LocalDate date, long agunanId, String merk, String nilai) {
    AgunanEodSnapshot row = new AgunanEodSnapshot();
    row.setLoanContractId(loanId);
    row.setBusinessDate(date);
    row.setAgunanId(agunanId);
    row.setJenisKendaraan("MOTOR");
    row.setMerk(merk);
    row.setTipe("BEAT");
    row.setTahunPembuatan(2019);
    row.setNomorPolisi("B 1234 XY");
    row.setNomorMesin("MESIN-1");
    row.setNomorRangka("RANGKA-1");
    row.setNilaiTaksasi(nilai == null ? null : new BigDecimal(nilai));
    agunanSnaps.add(row);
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
}
