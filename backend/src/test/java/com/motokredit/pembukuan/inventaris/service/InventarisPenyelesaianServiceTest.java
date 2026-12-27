package com.motokredit.pembukuan.inventaris.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.InventarisPenyelesaianJejakRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisMutationResponse;
import com.motokredit.pembukuan.inventaris.web.dto.SettleInventarisRequest;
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
 * Focused penyelesaian posting tests without Mockito (JDK Proxy fakes).
 */
class InventarisPenyelesaianServiceTest {

  private static final LocalDate BIZ = LocalDate.of(2026, 3, 15);
  private static final LocalDate JTO_AKHIR = LocalDate.of(2026, 6, 30);

  private Map<Long, TransaksiInventaris> inventarisById;
  private Map<String, TransaksiInventaris> inventarisByNomor;
  private List<TransaksiInventarisAmorLine> lines;
  private RecordingJurnal jurnal;
  private StubSystemDate systemDate;
  private TransaksiInventarisService service;
  private UserAccount teller;

  @BeforeEach
  void setUp() {
    inventarisById = new HashMap<>();
    inventarisByNomor = new HashMap<>();
    lines = new ArrayList<>();
    jurnal = new RecordingJurnal();
    systemDate = new StubSystemDate(BIZ);
    teller = new UserAccount();
    ReflectionTestUtils.setField(teller, "id", 7L);

    TransaksiInventarisRepository inventarisRepo =
        proxy(
            TransaksiInventarisRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findByNomorInventaris".equals(name)) {
                return Optional.ofNullable(inventarisByNomor.get((String) args[0]));
              }
              if ("save".equals(name)) {
                TransaksiInventaris h = (TransaksiInventaris) args[0];
                inventarisById.put(h.getId(), h);
                if (h.getNomorInventaris() != null) {
                  inventarisByNomor.put(h.getNomorInventaris(), h);
                }
                return h;
              }
              throw unsupported(name);
            });

    TransaksiInventarisAmorLineRepository amorRepo =
        proxy(
            TransaksiInventarisAmorLineRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findByTransaksiInventarisIdOrderByNoBulanAsc".equals(name)) {
                Long headerId = (Long) args[0];
                return lines.stream()
                    .filter(l -> headerId.equals(l.getTransaksiInventarisId()))
                    .sorted((a, b) -> Integer.compare(a.getNoBulan(), b.getNoBulan()))
                    .toList();
              }
              if ("save".equals(name)) {
                return args[0];
              }
              throw unsupported(name);
            });

    InventarisPenyelesaianJejakRepository jejakRepo =
        proxy(
            InventarisPenyelesaianJejakRepository.class,
            (method, args) -> {
              if ("save".equals(method.getName())) {
                return args[0];
              }
              throw unsupported(method.getName());
            });

    service =
        new TransaksiInventarisService(
            null,
            inventarisRepo,
            amorRepo,
            jejakRepo,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            systemDate,
            jurnal,
            null,
            new StubMasterTransaksi(),
            null,
            null,
            new StubCabangTrxJurnal(),
            null);
  }

  private static final class StubCabangTrxJurnal
      extends com.motokredit.accounting.service.CabangTrxJurnalService {
    StubCabangTrxJurnal() {
      super(null, null, null);
    }

    @Override
    public String resolveHomePoster(com.motokredit.auth.domain.UserAccount poster) {
      return "001";
    }

    @Override
    public void assertCabangSiapUntukTag(String... kodeCabang) {
      // no-op for unit test
    }
  }

  @Test
  void midLifeSettle_catchUpThenSpecial_cancelsPending_setsSelesai() {
    TransaksiInventaris header = aktifHeader(1L, "INV00001", "BERWUJUD", "100000.00");
    inventarisById.put(1L, header);
    inventarisByNomor.put("INV00001", header);

    lines.add(postedLine(10L, 1L, 1, LocalDate.of(2026, 1, 31), "33333.00"));
    lines.add(pendingLine(11L, 1L, 2, LocalDate.of(2026, 2, 28), "33333.00"));
    lines.add(pendingLine(12L, 1L, 3, JTO_AKHIR, "33333.00"));

    InventarisMutationResponse res =
        service.selesaikan(
            teller,
            new SettleInventarisRequest("INV00001", "BERWUJUD", "Dijual ke pihak ketiga"));

    assertEquals(TransaksiAmorStatuses.SELESAI, res.status());
    assertEquals(TransaksiAmorStatuses.SELESAI, header.getStatus());
    assertEquals("Dijual ke pihak ketiga", header.getKeteranganPenyelesaian());
    assertEquals(BIZ, header.getTanggalPenyelesaian());
    assertEquals(7L, header.getUserPenyelesaianId());
    assertEquals(AmorLineStatuses.CANCELLED, lines.get(1).getStatus());
    assertEquals(AmorLineStatuses.CANCELLED, lines.get(2).getStatus());
    assertEquals(AmorLineStatuses.POSTED, lines.get(0).getStatus());

    assertEquals(2, jurnal.posts.size());
    assertEquals(JournalEventTypes.INVENTARIS_SETTLE_PAIR2, jurnal.posts.get(0).eventType());
    assertEquals(0, new BigDecimal("66667.00").compareTo(jurnal.posts.get(0).nominal()));
    assertEquals("Dijual ke pihak ketiga", jurnal.posts.get(0).keteranganUser());
    assertEquals(JournalEventTypes.INVENTARIS_SETTLE, jurnal.posts.get(1).eventType());
    assertEquals(0, new BigDecimal("100000.00").compareTo(jurnal.posts.get(1).nominal()));
    assertEquals(header.getCoaPair2KreditId(), jurnal.posts.get(1).coaDebetId());
    assertEquals(header.getCoaPair1DebetId(), jurnal.posts.get(1).coaKreditId());
  }

  @Test
  void afterFinalJto_pair2OneRupiahThenSpecial() {
    systemDate.biz = JTO_AKHIR.plusDays(1);

    TransaksiInventaris header = aktifHeader(4L, "INV00004", "TIDAK_BERWUJUD", "100000.00");
    inventarisById.put(4L, header);
    inventarisByNomor.put("INV00004", header);
    lines.add(postedLine(30L, 4L, 1, LocalDate.of(2026, 4, 30), "33333.00"));
    lines.add(postedLine(31L, 4L, 2, LocalDate.of(2026, 5, 31), "33333.00"));
    lines.add(postedLine(32L, 4L, 3, JTO_AKHIR, "33333.00"));

    InventarisMutationResponse res =
        service.selesaikan(
            teller, new SettleInventarisRequest("INV00004", "TIDAK_BERWUJUD", "Rusak total"));

    assertEquals(TransaksiAmorStatuses.SELESAI, res.status());
    assertEquals(2, jurnal.posts.size());
    assertEquals(0, BigDecimal.ONE.compareTo(jurnal.posts.get(0).nominal()));
    assertEquals(0, new BigDecimal("100000.00").compareTo(jurnal.posts.get(1).nominal()));
    assertEquals("Rusak total", jurnal.posts.get(0).keteranganUser());
    assertEquals("Rusak total", jurnal.posts.get(1).keteranganUser());
    assertEquals("Create asal", header.getKeterangan());
  }

  @Test
  void alreadySelesai_rejectedClearly() {
    TransaksiInventaris header = aktifHeader(2L, "INV00002", "BERWUJUD", "50000.00");
    header.setStatus(TransaksiAmorStatuses.SELESAI);
    inventarisByNomor.put("INV00002", header);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.selesaikan(
                    teller,
                    new SettleInventarisRequest("INV00002", "BERWUJUD", "Ulang")));
    assertTrue(ex.getMessage().contains("sudah diselesaikan"));
  }

  @Test
  void wrongJenisTab_rejected() {
    TransaksiInventaris header = aktifHeader(3L, "INV00003", "BERWUJUD", "50000.00");
    inventarisByNomor.put("INV00003", header);
    lines.add(pendingLine(20L, 3L, 1, JTO_AKHIR, "49999.00"));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.selesaikan(
                    teller,
                    new SettleInventarisRequest("INV00003", "TIDAK_BERWUJUD", "Salah tab")));
    assertTrue(ex.getMessage().contains("tidak sesuai tab"));
  }

  private TransaksiInventaris aktifHeader(
      Long id, String nomor, String jenis, String nominal) {
    TransaksiInventaris h = new TransaksiInventaris();
    ReflectionTestUtils.setField(h, "id", id);
    h.setNomorInventaris(nomor);
    h.setJenis(jenis);
    h.setUserTransaksiId(7L);
    h.setKeterangan("Create asal");
    h.setNominal(new BigDecimal(nominal));
    h.setJangkaWaktuBulan(3);
    h.setAmorMulai("AKHIR_BULAN_INI");
    h.setTanggalSet(LocalDate.of(2026, 1, 1));
    h.setStatus(TransaksiAmorStatuses.AKTIF);
    h.setCoaPair1DebetId(100L);
    h.setCoaPair1KreditId(101L);
    h.setCoaPair2DebetId(200L);
    h.setCoaPair2KreditId(201L);
    h.setMasterParentCoaId(90L);
    return h;
  }

  private static TransaksiInventarisAmorLine postedLine(
      Long id, Long headerId, int no, LocalDate jt, String nom) {
    TransaksiInventarisAmorLine line = pendingLine(id, headerId, no, jt, nom);
    line.setStatus(AmorLineStatuses.POSTED);
    return line;
  }

  private static TransaksiInventarisAmorLine pendingLine(
      Long id, Long headerId, int no, LocalDate jt, String nom) {
    TransaksiInventarisAmorLine line = new TransaksiInventarisAmorLine();
    ReflectionTestUtils.setField(line, "id", id);
    line.setTransaksiInventarisId(headerId);
    line.setNoBulan(no);
    line.setTglJatuhTempo(jt);
    line.setNominal(new BigDecimal(nom));
    line.setStatus(AmorLineStatuses.PENDING);
    return line;
  }

  private static UnsupportedOperationException unsupported(String name) {
    return new UnsupportedOperationException("Unexpected call: " + name);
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

  private static final class StubSystemDate extends SystemDateService {
    LocalDate biz;

    StubSystemDate(LocalDate biz) {
      super(null);
      this.biz = biz;
    }

    @Override
    public void requireOpen() {
      // open for tests
    }

    @Override
    public LocalDate current() {
      return biz;
    }
  }

  private static final class StubMasterTransaksi extends MasterTransaksiService {
    StubMasterTransaksi() {
      super(null, null, null, null, null, null, null);
    }

    @Override
    public void requireSaldoTidakNegatifSetelahJurnal(
        Long userId, Long coaId, BigDecimal sumDebet, BigDecimal sumKredit) {
      // no-op gate for unit test
    }
  }

  private static final class RecordingJurnal extends JurnalService {
    private final AtomicLong seq = new AtomicLong(5000);
    final List<PostCall> posts = new ArrayList<>();

    RecordingJurnal() {
      super(null, null, null, null, null);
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
        boolean allowSameCoa) {
      return postPair(
          businessDate,
          eventType,
          keteranganSistem,
          keteranganUser,
          coaDebetId,
          coaKreditId,
          nominal,
          sourceType,
          sourceId,
          loanContractId,
          eodRunId,
          createdByUserId,
          authorizedByUserId,
          allowSameCoa,
          null);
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
      posts.add(
          new PostCall(
              eventType, keteranganSistem, keteranganUser, coaDebetId, coaKreditId, nominal));
      JournalEntry e = new JournalEntry();
      ReflectionTestUtils.setField(e, "id", seq.incrementAndGet());
      return e;
    }

    record PostCall(
        String eventType,
        String keteranganSistem,
        String keteranganUser,
        Long coaDebetId,
        Long coaKreditId,
        BigDecimal nominal) {}
  }
}
