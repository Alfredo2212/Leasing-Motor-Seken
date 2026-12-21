package com.motokredit.master.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.transaksi.web.dto.CreateKasKasanahDenominasiRequest;
import com.motokredit.master.transaksi.web.dto.MasterDenominasiCabangOptionResponse;
import com.motokredit.master.transaksi.web.dto.MasterKasKasanahDenominasiStateResponse;
import com.motokredit.master.transaksi.web.dto.SetKasKasanahDenominasiItemRequest;
import com.motokredit.master.transaksi.web.dto.SetKasKasanahDenominasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.KasKasanahDenominasiStok;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.KasKasanahDenominasiStokRepository;
import com.motokredit.transaksi.service.KasKasanahDenominasiStokService;
import com.motokredit.transaksi.web.dto.KasKasanahDenominasiQtyResponse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class MasterKasKasanahDenominasiServiceTest {

  private static final Long KHASANAH_ID = 15L;
  private static final Long USER_001 = 1L;
  private static final Long USER_002 = 2L;

  private final Map<String, MasterCabang> cabang = new HashMap<>();
  private final Map<Long, KasKasanahDenominasi> pecahan = new HashMap<>();
  private final List<KasKasanahDenominasiStok> stok = new ArrayList<>();
  private final Map<String, BigDecimal[]> sliceByCabang = new HashMap<>();
  private final Map<Long, UserAccount> users = new HashMap<>();
  private final List<OtorisasiRequest> otor = new ArrayList<>();
  private final AtomicLong denomIds = new AtomicLong(1);
  private final AtomicLong stokIds = new AtomicLong(1);

  private MasterKasKasanahDenominasiService service;

  @BeforeEach
  void setUp() {
    cabang.clear();
    pecahan.clear();
    stok.clear();
    sliceByCabang.clear();
    users.clear();
    otor.clear();
    denomIds.set(1);
    stokIds.set(1);

    cabang.put("001", new MasterCabang("001", "Pusat", true));
    cabang.put("002", new MasterCabang("002", "Cabang Dua", true));
    cabang.put("003", new MasterCabang("003", null, false));
    sliceByCabang.put("001", dk("0", "0"));
    sliceByCabang.put("002", dk("0", "0"));

    users.put(USER_001, user(USER_001, "teller001", "001"));
    users.put(USER_002, user(USER_002, "teller002", "002"));

    MasterCabangRepository cabangRepo =
        proxy(
            MasterCabangRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.ofNullable(cabang.get((String) args[0]));
              }
              if ("existsById".equals(name)) {
                return cabang.containsKey((String) args[0]);
              }
              if ("findAllByOrderByKodeCabangAsc".equals(name)) {
                return cabang.values().stream()
                    .sorted((a, b) -> a.getKodeCabang().compareTo(b.getKodeCabang()))
                    .toList();
              }
              throw new UnsupportedOperationException(name);
            });

    KasKasanahDenominasiRepository denomRepo =
        proxy(
            KasKasanahDenominasiRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findAllByOrderByNilaiDesc".equals(name)) {
                return pecahan.values().stream()
                    .sorted((a, b) -> Integer.compare(b.getNilai(), a.getNilai()))
                    .toList();
              }
              if ("findById".equals(name)) {
                return Optional.ofNullable(pecahan.get((Long) args[0]));
              }
              if ("findByNilai".equals(name)) {
                int nilai = (Integer) args[0];
                return pecahan.values().stream().filter(r -> r.getNilai() == nilai).findFirst();
              }
              if ("existsByNilai".equals(name)) {
                int nilai = (Integer) args[0];
                return pecahan.values().stream().anyMatch(r -> r.getNilai() == nilai);
              }
              if ("save".equals(name)) {
                KasKasanahDenominasi row = (KasKasanahDenominasi) args[0];
                if (row.getId() == null) {
                  setId(row, denomIds.getAndIncrement());
                }
                pecahan.put(row.getId(), row);
                return row;
              }
              if ("delete".equals(name)) {
                KasKasanahDenominasi row = (KasKasanahDenominasi) args[0];
                pecahan.remove(row.getId());
                return null;
              }
              throw new UnsupportedOperationException(name);
            });

    KasKasanahDenominasiStokRepository stokRepo =
        proxy(
            KasKasanahDenominasiStokRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findByKodeCabang".equals(name)) {
                String kode = (String) args[0];
                return stok.stream().filter(r -> kode.equals(r.getKodeCabang())).toList();
              }
              if ("findByKodeCabangAndDenominasiId".equals(name)) {
                String kode = (String) args[0];
                Long denomId = (Long) args[1];
                return stok.stream()
                    .filter(
                        r ->
                            kode.equals(r.getKodeCabang())
                                && denomId.equals(r.getDenominasiId()))
                    .findFirst();
              }
              if ("findByDenominasiId".equals(name)) {
                Long denomId = (Long) args[0];
                return stok.stream().filter(r -> denomId.equals(r.getDenominasiId())).toList();
              }
              if ("existsByDenominasiIdAndQtyGreaterThan".equals(name)) {
                Long denomId = (Long) args[0];
                int qty = (Integer) args[1];
                return stok.stream()
                    .anyMatch(r -> denomId.equals(r.getDenominasiId()) && r.getQty() > qty);
              }
              if ("deleteByDenominasiId".equals(name)) {
                Long denomId = (Long) args[0];
                stok.removeIf(r -> denomId.equals(r.getDenominasiId()));
                return null;
              }
              if ("save".equals(name)) {
                KasKasanahDenominasiStok row = (KasKasanahDenominasiStok) args[0];
                if (row.getId() == null) {
                  setId(row, stokIds.getAndIncrement());
                }
                stok.removeIf(
                    r ->
                        r.getKodeCabang().equals(row.getKodeCabang())
                            && r.getDenominasiId().equals(row.getDenominasiId()));
                stok.add(row);
                return row;
              }
              throw new UnsupportedOperationException(name);
            });

    ChartOfAccount khasanah = new ChartOfAccount();
    setId(khasanah, KHASANAH_ID);
    khasanah.setKode("111101");
    khasanah.setNama("KAS KHASANAH");
    khasanah.setLevel((short) 5);
    khasanah.setKhasanah(true);

    ChartOfAccountRepository coaRepo =
        proxy(
            ChartOfAccountRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findFirstByKhasanahTrue".equals(name)) {
                return Optional.of(khasanah);
              }
              if ("findById".equals(name)) {
                return Optional.of(khasanah);
              }
              throw new UnsupportedOperationException(name);
            });

    JournalLineRepository journalRepo =
        proxy(
            JournalLineRepository.class,
            (method, args) -> {
              if ("sumDebetKreditCurrentForCabang".equals(method.getName())) {
                String kode = (String) args[1];
                BigDecimal[] dk = sliceByCabang.getOrDefault(kode, dk("0", "0"));
                List<Object[]> rows = new ArrayList<>();
                rows.add(new Object[] {dk[0], dk[1]});
                return rows;
              }
              throw new UnsupportedOperationException(method.getName());
            });

    UserAccountRepository userRepo =
        proxy(
            UserAccountRepository.class,
            (method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.ofNullable(users.get((Long) args[0]));
              }
              throw new UnsupportedOperationException(method.getName());
            });

    OtorisasiRequestRepository otorRepo =
        proxy(
            OtorisasiRequestRepository.class,
            (method, args) -> {
              if ("findByJenisAndStatus".equals(method.getName())) {
                String jenis = (String) args[0];
                String status = (String) args[1];
                return otor.stream()
                    .filter(r -> jenis.equals(r.getJenis()) && status.equals(r.getStatus()))
                    .toList();
              }
              throw new UnsupportedOperationException(method.getName());
            });

    MasterCabangService cabangService =
        new MasterCabangService(cabangRepo, new com.motokredit.cabang.service.CabangJurnalTagProbe());
    CoaService coaService = new CoaService(coaRepo);
    KasKasanahDenominasiStokService stokService =
        new KasKasanahDenominasiStokService(
            denomRepo, stokRepo, cabangService, coaService, journalRepo);
    service =
        new MasterKasKasanahDenominasiService(
            denomRepo,
            stokRepo,
            stokService,
            cabangService,
            otorRepo,
            userRepo,
            new ObjectMapper());
  }

  @Test
  void pickerHanyaCabangAktifBernamaTanpa000() {
    List<MasterDenominasiCabangOptionResponse> options = service.listCabangPicker();
    assertEquals(2, options.size());
    assertEquals("001", options.get(0).kodeCabang());
    assertEquals("002", options.get(1).kodeCabang());
    assertTrue(options.stream().noneMatch(o -> "000".equals(o.kodeCabang())));
    assertTrue(options.stream().noneMatch(o -> "003".equals(o.kodeCabang())));
  }

  @Test
  void tambahPecahan100000Cabang001QtyDefaultNol() {
    KasKasanahDenominasiQtyResponse added =
        service.tambahPecahan(new CreateKasKasanahDenominasiRequest(100000));
    assertEquals(100000, added.nilai());
    assertEquals(0, added.qty());
    MasterKasKasanahDenominasiStateResponse state = service.getState("001");
    assertEquals(1, state.pecahan().size());
    assertEquals(100000, state.pecahan().get(0).nilai());
    assertEquals(0, state.pecahan().get(0).qty());
  }

  @Test
  void setDenominasiKlopBerhasilDanTidakKlopDitolak() {
    KasKasanahDenominasiQtyResponse added =
        service.tambahPecahan(new CreateKasKasanahDenominasiRequest(100000));
    sliceByCabang.put("001", dk("200000", "0"));

    MasterKasKasanahDenominasiStateResponse saved =
        service.setDenominasi(
            new SetKasKasanahDenominasiRequest(
                "001", List.of(new SetKasKasanahDenominasiItemRequest(added.denominasiId(), 2))));
    assertEquals(2, saved.pecahan().get(0).qty());

    ApiException rejected =
        assertThrows(
            ApiException.class,
            () ->
                service.setDenominasi(
                    new SetKasKasanahDenominasiRequest(
                        "001",
                        List.of(new SetKasKasanahDenominasiItemRequest(added.denominasiId(), 1)))));
    assertEquals(HttpStatus.BAD_REQUEST, rejected.getStatus());
    assertEquals(KasKasanahDenominasiStokService.MSG_STOK_TIDAK_KLOP, rejected.getMessage());
    assertEquals(2, service.getState("001").pecahan().get(0).qty());
  }

  @Test
  void hapusPecahanDitolakJikaAdaCabangQtyLebihDariNol() {
    KasKasanahDenominasiQtyResponse added =
        service.tambahPecahan(new CreateKasKasanahDenominasiRequest(100000));
    sliceByCabang.put("001", dk("200000", "0"));
    service.setDenominasi(
        new SetKasKasanahDenominasiRequest(
            "001", List.of(new SetKasKasanahDenominasiItemRequest(added.denominasiId(), 2))));

    ApiException ex =
        assertThrows(ApiException.class, () -> service.hapusPecahan(added.denominasiId()));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals(MasterKasKasanahDenominasiService.MSG_HAPUS_QTY_ADA, ex.getMessage());
  }

  @Test
  void hapusPecahanBolehJikaSemuaCabangQtyNol() {
    KasKasanahDenominasiQtyResponse added =
        service.tambahPecahan(new CreateKasKasanahDenominasiRequest(100000));
    service.hapusPecahan(added.denominasiId());
    assertTrue(service.getState("001").pecahan().isEmpty());
  }

  @Test
  void pendingKasKasanahCabang001BlokSet001TidakBlok002() {
    KasKasanahDenominasiQtyResponse added =
        service.tambahPecahan(new CreateKasKasanahDenominasiRequest(100000));
    pendingKasKasanah(USER_001);

    assertTrue(service.getState("001").pendingOtorKasKasanah());
    assertFalse(service.getState("002").pendingOtorKasKasanah());

    ApiException blocked =
        assertThrows(
            ApiException.class,
            () ->
                service.setDenominasi(
                    new SetKasKasanahDenominasiRequest(
                        "001",
                        List.of(new SetKasKasanahDenominasiItemRequest(added.denominasiId(), 0)))));
    assertEquals(HttpStatus.CONFLICT, blocked.getStatus());
    assertEquals(MasterKasKasanahDenominasiService.MSG_PENDING_OTOR, blocked.getMessage());

    MasterKasKasanahDenominasiStateResponse saved002 =
        service.setDenominasi(
            new SetKasKasanahDenominasiRequest(
                "002", List.of(new SetKasKasanahDenominasiItemRequest(added.denominasiId(), 0))));
    assertEquals(0, saved002.pecahan().get(0).qty());
  }

  @Test
  void saldoNolQtyNolSah() {
    service.tambahPecahan(new CreateKasKasanahDenominasiRequest(100000));
    MasterKasKasanahDenominasiStateResponse saved =
        service.setDenominasi(
            new SetKasKasanahDenominasiRequest(
                "001",
                List.of(
                    new SetKasKasanahDenominasiItemRequest(
                        service.getState("001").pecahan().get(0).denominasiId(), 0))));
    assertEquals(0, saved.pecahan().get(0).qty());
    assertEquals(0, BigDecimal.ZERO.compareTo(saved.saldoKasKasanah()));
  }

  @Test
  void cabang000Ditolak() {
    ApiException ex = assertThrows(ApiException.class, () -> service.getState("000"));
    assertEquals(MasterKasKasanahDenominasiService.MSG_CABANG_000, ex.getMessage());
  }

  private void pendingKasKasanah(Long pengajuId) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(OtorisasiRequestStatus.MENUNGGU);
    req.setUserPengajuId(pengajuId);
    req.setSnapshotRingkas("{\"limitJenis\":\"KAS_KASANAH\"}");
    otor.add(req);
  }

  private static UserAccount user(Long id, String username, String home) {
    UserAccount u = new UserAccount();
    setId(u, id);
    u.setUsername(username);
    u.setFullName(username);
    u.setHomeBranch(home);
    return u;
  }

  private static BigDecimal[] dk(String debet, String kredit) {
    return new BigDecimal[] {new BigDecimal(debet), new BigDecimal(kredit)};
  }

  private static void setId(Object target, Long id) {
    try {
      Field f = target.getClass().getDeclaredField("id");
      f.setAccessible(true);
      f.set(target, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, Handler handler) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (proxy, method, args) -> handler.invoke(method, args));
  }

  @FunctionalInterface
  private interface Handler {
    Object invoke(Method method, Object[] args) throws Throwable;
  }
}
