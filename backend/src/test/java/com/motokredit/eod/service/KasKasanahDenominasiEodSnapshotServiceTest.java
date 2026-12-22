package com.motokredit.eod.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.eod.domain.KasKasanahDenominasiEodSnapshot;
import com.motokredit.eod.repo.KasKasanahDenominasiEodSnapshotRepository;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.KasKasanahDenominasiStok;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.KasKasanahDenominasiStokRepository;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * PHASE 5 — snapshot EOD denominasi Kas Kasanah. Tanpa Mockito (JDK 27 / ByteBuddy tidak andal di
 * lingkungan ini).
 */
class KasKasanahDenominasiEodSnapshotServiceTest {

  private static final LocalDate BUSINESS_DATE = LocalDate.of(2026, 12, 22);

  private final List<MasterCabang> cabangs = new ArrayList<>();
  private final List<KasKasanahDenominasi> pecahan = new ArrayList<>();
  private final List<KasKasanahDenominasiStok> stok = new ArrayList<>();
  private final List<KasKasanahDenominasiEodSnapshot> saved = new ArrayList<>();

  private KasKasanahDenominasiEodSnapshotService service;
  private int saveAllCalls;

  @BeforeEach
  void setUp() {
    cabangs.clear();
    pecahan.clear();
    stok.clear();
    saved.clear();
    saveAllCalls = 0;

    MasterCabangRepository cabangRepo =
        proxy(
            MasterCabangRepository.class,
            (method, args) -> {
              if ("findAllByOrderByKodeCabangAsc".equals(method.getName())) {
                return cabangs.stream()
                    .sorted(Comparator.comparing(MasterCabang::getKodeCabang))
                    .toList();
              }
              throw unsupported(method.getName());
            });

    KasKasanahDenominasiRepository denominasiRepo =
        proxy(
            KasKasanahDenominasiRepository.class,
            (method, args) -> {
              if ("findAllByOrderByNilaiDesc".equals(method.getName())) {
                return pecahan.stream()
                    .sorted(Comparator.comparingInt(KasKasanahDenominasi::getNilai).reversed())
                    .toList();
              }
              throw unsupported(method.getName());
            });

    KasKasanahDenominasiStokRepository stokRepo =
        proxy(
            KasKasanahDenominasiStokRepository.class,
            (method, args) -> {
              if ("findAll".equals(method.getName())) {
                return List.copyOf(stok);
              }
              throw unsupported(method.getName());
            });

    KasKasanahDenominasiEodSnapshotRepository snapshotRepo =
        proxy(
            KasKasanahDenominasiEodSnapshotRepository.class,
            (method, args) -> {
              if ("saveAll".equals(method.getName())) {
                saveAllCalls++;
                Iterable<?> iterable = (Iterable<?>) args[0];
                for (Object row : iterable) {
                  saved.add((KasKasanahDenominasiEodSnapshot) row);
                }
                return saved;
              }
              throw unsupported(method.getName());
            });

    service =
        new KasKasanahDenominasiEodSnapshotService(
            cabangRepo, denominasiRepo, stokRepo, snapshotRepo);
  }

  @Test
  void run_buildsFullMatrix_qtyFromStokOrZero_excludes000() {
    cabangs.add(new MasterCabang("000", "Semua", true));
    cabangs.add(new MasterCabang("002", "Cabang 002", true));
    cabangs.add(new MasterCabang("001", "Cabang 001", true));

    KasKasanahDenominasi p100 = pecahan(1L, 100_000);
    KasKasanahDenominasi p50 = pecahan(2L, 50_000);
    pecahan.add(p100);
    pecahan.add(p50);

    stok.add(stokRow("001", 1L, 3));
    // 001 / 50rb tanpa baris → qty 0; 002 tanpa baris sama sekali → qty 0

    KasKasanahDenominasiEodSnapshotService.Result result = service.run(BUSINESS_DATE);

    assertEquals(2, result.cabang());
    assertEquals(2, result.pecahan());
    assertEquals(4, result.rows());
    assertEquals(0, saveAllCalls);

    assertEquals(
        List.of(
            snap(BUSINESS_DATE, "001", 100_000, 3),
            snap(BUSINESS_DATE, "001", 50_000, 0),
            snap(BUSINESS_DATE, "002", 100_000, 0),
            snap(BUSINESS_DATE, "002", 50_000, 0)),
        result.pending().stream().map(this::view).toList());
  }

  @Test
  void persist_writesPending_andLiveStokChangeDoesNotMutateBuiltSnapshot() {
    cabangs.add(new MasterCabang("001", "Cabang 001", true));
    pecahan.add(pecahan(1L, 100_000));
    stok.add(stokRow("001", 1L, 5));

    KasKasanahDenominasiEodSnapshotService.Result result = service.run(BUSINESS_DATE);
    assertEquals(5, result.pending().get(0).getQty());

    // Mutasi live setelah run (hari D+1) — pending snapshot tetap.
    stok.get(0).setQty(99);
    assertEquals(5, result.pending().get(0).getQty());

    service.persist(result);
    assertEquals(1, saveAllCalls);
    assertEquals(1, saved.size());
    assertEquals(BUSINESS_DATE, saved.get(0).getBusinessDate());
    assertEquals("001", saved.get(0).getKodeCabang());
    assertEquals(100_000, saved.get(0).getPecahan());
    assertEquals(5, saved.get(0).getQty());
  }

  @Test
  void run_emptyPecahan_yieldsNoRows_persistIsNoOp() {
    cabangs.add(new MasterCabang("001", "Cabang 001", true));

    KasKasanahDenominasiEodSnapshotService.Result result = service.run(BUSINESS_DATE);
    assertEquals(1, result.cabang());
    assertEquals(0, result.pecahan());
    assertEquals(0, result.rows());
    assertTrue(result.pending().isEmpty());

    service.persist(result);
    assertEquals(0, saveAllCalls);
  }

  @Test
  void persist_nullOrEmpty_doesNotSave() {
    service.persist(null);
    service.persist(new KasKasanahDenominasiEodSnapshotService.Result(0, 0, 0, List.of()));
    assertEquals(0, saveAllCalls);
  }

  private record SnapView(LocalDate date, String cabang, int pecahan, int qty) {}

  private SnapView view(KasKasanahDenominasiEodSnapshot s) {
    return new SnapView(s.getBusinessDate(), s.getKodeCabang(), s.getPecahan(), s.getQty());
  }

  private static SnapView snap(LocalDate date, String cabang, int pecahan, int qty) {
    return new SnapView(date, cabang, pecahan, qty);
  }

  private static KasKasanahDenominasi pecahan(long id, int nilai) {
    KasKasanahDenominasi row = new KasKasanahDenominasi();
    ReflectionTestUtils.setField(row, "id", id);
    row.setNilai(nilai);
    return row;
  }

  private static KasKasanahDenominasiStok stokRow(String kodeCabang, long denominasiId, int qty) {
    KasKasanahDenominasiStok row = new KasKasanahDenominasiStok();
    row.setKodeCabang(kodeCabang);
    row.setDenominasiId(denominasiId);
    row.setQty(qty);
    return row;
  }

  @FunctionalInterface
  private interface Handler {
    Object invoke(java.lang.reflect.Method method, Object[] args) throws Throwable;
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, Handler handler) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (p, method, args) -> {
              if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                  case "toString" -> type.getSimpleName() + "Proxy";
                  case "hashCode" -> System.identityHashCode(p);
                  case "equals" -> p == args[0];
                  default -> throw unsupported(method.getName());
                };
              }
              return handler.invoke(method, args == null ? new Object[0] : args);
            });
  }

  private static UnsupportedOperationException unsupported(String name) {
    return new UnsupportedOperationException("Unexpected call: " + name);
  }
}
