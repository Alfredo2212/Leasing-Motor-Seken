package com.motokredit.eod.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.domain.TransaksiBddAmorLine;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddAmorLineRepository;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Focused EOD Pair 2 tests without Mockito (JDK 27 / ByteBuddy incompatible in this env).
 */
class AmortisasiInventarisBddServiceTest {

  private static final LocalDate MONTH_END = LocalDate.of(2026, 1, 31);
  private static final LocalDate MID_MONTH = LocalDate.of(2026, 1, 15);

  private FakeInvAmorStore invAmorStore;
  private FakeBddAmorStore bddAmorStore;
  private Map<Long, TransaksiInventaris> inventarisById;
  private Map<Long, TransaksiBdd> bddById;
  private RecordingJurnal jurnal;
  private AmortisasiInventarisBddService service;

  @BeforeEach
  void setUp() {
    invAmorStore = new FakeInvAmorStore();
    bddAmorStore = new FakeBddAmorStore();
    inventarisById = new HashMap<>();
    bddById = new HashMap<>();
    jurnal = new RecordingJurnal();

    TransaksiInventarisAmorLineRepository invAmorRepo =
        proxy(
            TransaksiInventarisAmorLineRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findByTglJatuhTempoAndStatusOrderByIdAsc".equals(name)) {
                return invAmorStore.findPending((LocalDate) args[0], (String) args[1]);
              }
              if ("save".equals(name)) {
                return invAmorStore.save((TransaksiInventarisAmorLine) args[0]);
              }
              if ("saveAll".equals(name)) {
                @SuppressWarnings("unchecked")
                Iterable<TransaksiInventarisAmorLine> it =
                    (Iterable<TransaksiInventarisAmorLine>) args[0];
                return invAmorStore.saveAll(it);
              }
              throw unsupported(method.getName());
            });

    TransaksiBddAmorLineRepository bddAmorRepo =
        proxy(
            TransaksiBddAmorLineRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findByTglJatuhTempoAndStatusOrderByIdAsc".equals(name)) {
                return bddAmorStore.findPending((LocalDate) args[0], (String) args[1]);
              }
              if ("existsByTransaksiBddIdAndStatus".equals(name)) {
                return bddAmorStore.existsByHeaderAndStatus((Long) args[0], (String) args[1]);
              }
              if ("save".equals(name)) {
                return bddAmorStore.save((TransaksiBddAmorLine) args[0]);
              }
              if ("saveAll".equals(name)) {
                @SuppressWarnings("unchecked")
                Iterable<TransaksiBddAmorLine> it = (Iterable<TransaksiBddAmorLine>) args[0];
                return bddAmorStore.saveAll(it);
              }
              throw unsupported(method.getName());
            });

    TransaksiInventarisRepository inventarisRepo =
        proxy(
            TransaksiInventarisRepository.class,
            (method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.ofNullable(inventarisById.get((Long) args[0]));
              }
              throw unsupported(method.getName());
            });

    TransaksiBddRepository bddRepo =
        proxy(
            TransaksiBddRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.ofNullable(bddById.get((Long) args[0]));
              }
              if ("save".equals(name)) {
                TransaksiBdd h = (TransaksiBdd) args[0];
                bddById.put(h.getId(), h);
                return h;
              }
              throw unsupported(name);
            });

    UserAccountRepository users =
        proxy(
            UserAccountRepository.class,
            (method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.empty();
              }
              throw unsupported(method.getName());
            });

  StubCabangTrx cabangTrx = new StubCabangTrx();

    service =
        new AmortisasiInventarisBddService(
            invAmorRepo, inventarisRepo, bddAmorRepo, bddRepo, jurnal, users, cabangTrx);
  }

  @Test
  void monthEnd_postsPendingInventarisAndBdd_pair2_marksPosted() {
    TransaksiInventarisAmorLine invLine = inventarisLine(11L, 101L, 1, MONTH_END, "33333");
    TransaksiBddAmorLine bddLine = bddLine(21L, 201L, 1, MONTH_END, "50000");
    invAmorStore.add(invLine);
    bddAmorStore.add(bddLine);
    inventarisById.put(101L, inventarisHeader(101L, "INV00001", 10L, 11L));
    bddById.put(201L, bddHeader(201L, 20L, 21L));

    AmortisasiInventarisBddService.Result result = service.run(MONTH_END);

    assertEquals(1, result.inventarisPosted());
    assertEquals(1, result.bddPosted());
    assertEquals(0, result.totalNominal().compareTo(new BigDecimal("83333")));
    assertEquals(AmorLineStatuses.POSTED, invLine.getStatus());
    assertEquals(AmorLineStatuses.POSTED, bddLine.getStatus());
    assertNull(invLine.getEodRunId());
    assertEquals(2, jurnal.posts.size());
    assertEquals(JournalEventTypes.INVENTARIS_AMORT, jurnal.posts.get(0).eventType());
    assertEquals(JournalEventTypes.SRC_INVENTARIS_AMOR_LINE, jurnal.posts.get(0).sourceType());
    assertEquals(11L, jurnal.posts.get(0).sourceId());
    assertEquals(0, jurnal.posts.get(0).nominal().compareTo(new BigDecimal("33333")));
    assertEquals(JournalEventTypes.BDD_AMORT, jurnal.posts.get(1).eventType());
    assertTrue(result.stepsToken().contains("inv=1"));
    assertTrue(result.stepsToken().contains("bdd=1"));

    service.persistPosted(77L, result);
    assertEquals(77L, invLine.getEodRunId());
    assertEquals(77L, bddLine.getEodRunId());
  }

  @Test
  void nonMonthEnd_noPendingLines_postsNothing() {
    AmortisasiInventarisBddService.Result result = service.run(MID_MONTH);

    assertEquals(0, result.inventarisPosted());
    assertEquals(0, result.bddPosted());
    assertEquals(0, result.totalNominal().compareTo(BigDecimal.ZERO));
    assertTrue(jurnal.posts.isEmpty());
  }

  @Test
  void alreadyPosted_notInPendingQuery_noDoublePost() {
    TransaksiInventarisAmorLine posted = inventarisLine(11L, 101L, 1, MONTH_END, "33333");
    posted.setStatus(AmorLineStatuses.POSTED);
    invAmorStore.add(posted); // findPending filters by status

    AmortisasiInventarisBddService.Result result = service.run(MONTH_END);

    assertEquals(0, result.inventarisPosted());
    assertTrue(jurnal.posts.isEmpty());
  }

  @Test
  void skipsNonAktifHeader() {
    TransaksiInventarisAmorLine invLine = inventarisLine(11L, 101L, 1, MONTH_END, "10000");
    invAmorStore.add(invLine);
    TransaksiInventaris header = inventarisHeader(101L, null, 10L, 11L);
    header.setStatus(TransaksiAmorStatuses.MENUNGGU_OTOR);
    inventarisById.put(101L, header);

    AmortisasiInventarisBddService.Result result = service.run(MONTH_END);

    assertEquals(0, result.inventarisPosted());
    assertEquals(AmorLineStatuses.PENDING, invLine.getStatus());
    assertTrue(jurnal.posts.isEmpty());
  }

  @Test
  void skipsSelesaiHeader_evenIfPendingLineRemains() {
    TransaksiInventarisAmorLine invLine = inventarisLine(12L, 102L, 2, MONTH_END, "10000");
    invAmorStore.add(invLine);
    TransaksiInventaris header = inventarisHeader(102L, "INV00099", 10L, 11L);
    header.setStatus(TransaksiAmorStatuses.SELESAI);
    inventarisById.put(102L, header);

    AmortisasiInventarisBddService.Result result = service.run(MONTH_END);

    assertEquals(0, result.inventarisPosted());
    assertEquals(AmorLineStatuses.PENDING, invLine.getStatus());
    assertTrue(jurnal.posts.isEmpty());
  }

  @Test
  void cancelledLines_notSelectedByPendingQuery() {
    TransaksiInventarisAmorLine cancelled = inventarisLine(14L, 101L, 1, MONTH_END, "10000");
    cancelled.setStatus(AmorLineStatuses.CANCELLED);
    invAmorStore.add(cancelled);
    inventarisById.put(101L, inventarisHeader(101L, "INV00003", 10L, 11L));

    AmortisasiInventarisBddService.Result result = service.run(MONTH_END);

    assertEquals(0, result.inventarisPosted());
    assertTrue(jurnal.posts.isEmpty());
  }

  @Test
  void postsResidualLastMonthAmountAsStored() {
    TransaksiInventarisAmorLine invLine = inventarisLine(13L, 101L, 3, MONTH_END, "33334");
    invAmorStore.add(invLine);
    inventarisById.put(101L, inventarisHeader(101L, "INV00002", 10L, 11L));

    service.run(MONTH_END);

    assertEquals(1, jurnal.posts.size());
    assertEquals(0, jurnal.posts.get(0).nominal().compareTo(new BigDecimal("33334")));
    assertEquals(13L, jurnal.posts.get(0).sourceId());
  }

  @Test
  void bddMidSchedulePost_staysAktif_tanggalSelesaiNull() {
    LocalDate nextJt = LocalDate.of(2026, 2, 28);
    TransaksiBddAmorLine first = bddLine(21L, 201L, 1, MONTH_END, "50000");
    TransaksiBddAmorLine second = bddLine(22L, 201L, 2, nextJt, "50000");
    bddAmorStore.add(first);
    bddAmorStore.add(second);
    TransaksiBdd header = bddHeader(201L, 20L, 21L);
    bddById.put(201L, header);

    AmortisasiInventarisBddService.Result result = service.run(MONTH_END);

    assertEquals(1, result.bddPosted());
    assertEquals(AmorLineStatuses.POSTED, first.getStatus());
    assertEquals(AmorLineStatuses.PENDING, second.getStatus());
    assertEquals(TransaksiAmorStatuses.AKTIF, header.getStatus());
    assertNull(header.getTanggalSelesai());
  }

  @Test
  void bddLastLinePost_setsSelesaiAndTanggalSelesai() {
    TransaksiBddAmorLine earlier = bddLine(21L, 201L, 1, LocalDate.of(2025, 12, 31), "50000");
    earlier.setStatus(AmorLineStatuses.POSTED);
    TransaksiBddAmorLine last = bddLine(22L, 201L, 2, MONTH_END, "50000");
    bddAmorStore.add(earlier);
    bddAmorStore.add(last);
    TransaksiBdd header = bddHeader(201L, 20L, 21L);
    bddById.put(201L, header);

    AmortisasiInventarisBddService.Result result = service.run(MONTH_END);

    assertEquals(1, result.bddPosted());
    assertEquals(AmorLineStatuses.POSTED, last.getStatus());
    assertEquals(TransaksiAmorStatuses.SELESAI, header.getStatus());
    assertEquals(MONTH_END, header.getTanggalSelesai());
  }

  @Test
  void inventarisLastLinePost_doesNotFlipHeaderToSelesai() {
    TransaksiInventarisAmorLine earlier =
        inventarisLine(11L, 101L, 1, LocalDate.of(2025, 12, 31), "33333");
    earlier.setStatus(AmorLineStatuses.POSTED);
    TransaksiInventarisAmorLine last = inventarisLine(12L, 101L, 2, MONTH_END, "33334");
    invAmorStore.add(earlier);
    invAmorStore.add(last);
    TransaksiInventaris header = inventarisHeader(101L, "INV00010", 10L, 11L);
    inventarisById.put(101L, header);

    AmortisasiInventarisBddService.Result result = service.run(MONTH_END);

    assertEquals(1, result.inventarisPosted());
    assertEquals(AmorLineStatuses.POSTED, last.getStatus());
    assertEquals(TransaksiAmorStatuses.AKTIF, header.getStatus());
  }

  private static TransaksiInventarisAmorLine inventarisLine(
      Long id, Long headerId, int noBulan, LocalDate jt, String nominal) {
    TransaksiInventarisAmorLine line = new TransaksiInventarisAmorLine();
    ReflectionTestUtils.setField(line, "id", id);
    line.setTransaksiInventarisId(headerId);
    line.setNoBulan(noBulan);
    line.setTglJatuhTempo(jt);
    line.setNominal(new BigDecimal(nominal));
    line.setStatus(AmorLineStatuses.PENDING);
    return line;
  }

  private static TransaksiBddAmorLine bddLine(
      Long id, Long headerId, int noBulan, LocalDate jt, String nominal) {
    TransaksiBddAmorLine line = new TransaksiBddAmorLine();
    ReflectionTestUtils.setField(line, "id", id);
    line.setTransaksiBddId(headerId);
    line.setNoBulan(noBulan);
    line.setTglJatuhTempo(jt);
    line.setNominal(new BigDecimal(nominal));
    line.setStatus(AmorLineStatuses.PENDING);
    return line;
  }

  private static TransaksiInventaris inventarisHeader(
      Long id, String nomor, Long pair2Dr, Long pair2Cr) {
    TransaksiInventaris h = new TransaksiInventaris();
    ReflectionTestUtils.setField(h, "id", id);
    h.setNomorInventaris(nomor);
    h.setStatus(TransaksiAmorStatuses.AKTIF);
    h.setCoaPair2DebetId(pair2Dr);
    h.setCoaPair2KreditId(pair2Cr);
    return h;
  }

  private static TransaksiBdd bddHeader(Long id, Long pair2Dr, Long pair2Cr) {
    TransaksiBdd h = new TransaksiBdd();
    ReflectionTestUtils.setField(h, "id", id);
    h.setStatus(TransaksiAmorStatuses.AKTIF);
    h.setCoaPair2DebetId(pair2Dr);
    h.setCoaPair2KreditId(pair2Cr);
    return h;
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

  private static final class FakeInvAmorStore {
    private final List<TransaksiInventarisAmorLine> lines = new ArrayList<>();

    void add(TransaksiInventarisAmorLine line) {
      lines.add(line);
    }

    List<TransaksiInventarisAmorLine> findPending(LocalDate jt, String status) {
      return lines.stream()
          .filter(l -> jt.equals(l.getTglJatuhTempo()) && status.equals(l.getStatus()))
          .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
          .toList();
    }

    TransaksiInventarisAmorLine save(TransaksiInventarisAmorLine line) {
      return line;
    }

    List<TransaksiInventarisAmorLine> saveAll(Iterable<TransaksiInventarisAmorLine> it) {
      List<TransaksiInventarisAmorLine> out = new ArrayList<>();
      it.forEach(out::add);
      return out;
    }
  }

  private static final class FakeBddAmorStore {
    private final List<TransaksiBddAmorLine> lines = new ArrayList<>();

    void add(TransaksiBddAmorLine line) {
      lines.add(line);
    }

    List<TransaksiBddAmorLine> findPending(LocalDate jt, String status) {
      return lines.stream()
          .filter(l -> jt.equals(l.getTglJatuhTempo()) && status.equals(l.getStatus()))
          .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
          .toList();
    }

    boolean existsByHeaderAndStatus(Long headerId, String status) {
      return lines.stream()
          .anyMatch(l -> headerId.equals(l.getTransaksiBddId()) && status.equals(l.getStatus()));
    }

    TransaksiBddAmorLine save(TransaksiBddAmorLine line) {
      return line;
    }

    List<TransaksiBddAmorLine> saveAll(Iterable<TransaksiBddAmorLine> it) {
      List<TransaksiBddAmorLine> out = new ArrayList<>();
      it.forEach(out::add);
      return out;
    }
  }

  /** Subclass stub — avoids Mockito/ByteBuddy on JDK 27. */
  private static final class RecordingJurnal extends JurnalService {
    private final AtomicLong seq = new AtomicLong(1000);
    final List<PostCall> posts = new ArrayList<>();

    RecordingJurnal() {
      super(null, null, null, null, null);
    }

    @Override
    public JournalEntry postPair(
        LocalDate businessDate,
        String eventType,
        String keterangan,
        Long coaDebetId,
        Long coaKreditId,
        BigDecimal nominal,
        String sourceType,
        Long sourceId,
        Long loanContractId,
        Long eodRunId) {
      return recordPost(eventType, sourceType, sourceId, coaDebetId, coaKreditId, nominal, null);
    }

    @Override
    public JournalEntry postPair(
        LocalDate businessDate,
        String eventType,
        String keteranganSistem,
        String keteranganUser,
        Long coaDebetId,
        Long coaKreditId,
        BigDecimal nominal,
        String sourceType,
        Long sourceId,
        Long loanContractId,
        Long eodRunId,
        Long createdByUserId,
        Long authorizedByUserId,
        boolean allowSameCoa,
        String kodeCabang) {
      return recordPost(
          eventType, sourceType, sourceId, coaDebetId, coaKreditId, nominal, kodeCabang);
    }

    private JournalEntry recordPost(
        String eventType,
        String sourceType,
        Long sourceId,
        Long coaDebetId,
        Long coaKreditId,
        BigDecimal nominal,
        String kodeCabang) {
      posts.add(
          new PostCall(eventType, sourceType, sourceId, coaDebetId, coaKreditId, nominal, kodeCabang));
      JournalEntry entry = new JournalEntry();
      ReflectionTestUtils.setField(entry, "id", seq.incrementAndGet());
      return entry;
    }
  }

  private static final class StubCabangTrx extends CabangTrxJurnalService {
    StubCabangTrx() {
      super(null, null, null);
    }

    @Override
    public String resolveHomePoster(UserAccount poster) {
      return "001";
    }

    @Override
    public void assertCabangSiapUntukTag(String... kodeCabang) {
      // no-op unit test
    }
  }

  private record PostCall(
      String eventType,
      String sourceType,
      Long sourceId,
      Long coaDebetId,
      Long coaKreditId,
      BigDecimal nominal,
      String kodeCabang) {}
}
