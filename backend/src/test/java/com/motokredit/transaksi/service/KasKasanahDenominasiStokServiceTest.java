package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.KasKasanahDenominasiStok;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.KasKasanahDenominasiStokRepository;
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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;

class KasKasanahDenominasiStokServiceTest {

  private static final Long KHASANAH_ID = 15L;

  private final Map<String, MasterCabang> cabang = new HashMap<>();
  private final Map<Long, KasKasanahDenominasi> pecahan = new HashMap<>();
  private final List<KasKasanahDenominasiStok> stok = new ArrayList<>();
  private final Map<String, BigDecimal[]> sliceByCabang = new HashMap<>();
  private final AtomicLong stokIds = new AtomicLong(1);

  private KasKasanahDenominasiStokService service;
  private MasterCabangService cabangService;

  @BeforeEach
  void setUp() {
    cabang.clear();
    pecahan.clear();
    stok.clear();
    sliceByCabang.clear();
    stokIds.set(1);

    cabang.put("001", new MasterCabang("001", "Pusat", true));
    sliceByCabang.put("001", dk("0", "0"));
    sliceByCabang.put("002", dk("0", "0"));

    MasterCabangRepository cabangRepo =
        proxy(
            MasterCabangRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.ofNullable(cabang.get((String) args[0]));
              }
              if ("save".equals(name)) {
                MasterCabang row = (MasterCabang) args[0];
                cabang.put(row.getKodeCabang(), row);
                return row;
              }
              if ("count".equals(name)) {
                return (long) cabang.size();
              }
              if ("findMaxKodeAsInt".equals(name)) {
                return cabang.keySet().stream().mapToInt(Integer::parseInt).max().orElse(1);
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
                    .filter(r -> kode.equals(r.getKodeCabang()) && denomId.equals(r.getDenominasiId()))
                    .findFirst();
              }
              if ("deleteByKodeCabang".equals(name)) {
                String kode = (String) args[0];
                stok.removeIf(r -> kode.equals(r.getKodeCabang()));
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

    CoaService coaService = new CoaService(coaRepo);
    KasKasanahDenominasiStokService[] holder = new KasKasanahDenominasiStokService[1];
    cabangService =
        new MasterCabangService(
            cabangRepo,
            new com.motokredit.cabang.service.CabangJurnalTagProbe(),
            null,
            provider(holder));
    service =
        new KasKasanahDenominasiStokService(
            denomRepo, stokRepo, cabangService, coaService, journalRepo);
    holder[0] = service;
  }

  @Test
  void stokCabang001NolJikaBelumAdaData() {
    assertTrue(service.bacaQtyCabang("001").isEmpty());
    assertEquals(0, BigDecimal.ZERO.compareTo(service.totalRupiahStokCabang("001")));
  }

  @Test
  void pecahanGlobalTanpaBarisStokQtyNol() {
    addPecahan(1L, 100000);
    addPecahan(2L, 50000);
    List<KasKasanahDenominasiQtyResponse> rows = service.bacaQtyCabang("001");
    assertEquals(2, rows.size());
    assertEquals(100000, rows.get(0).nilai());
    assertEquals(0, rows.get(0).qty());
    assertEquals(50000, rows.get(1).nilai());
    assertEquals(0, rows.get(1).qty());
    assertEquals(0, service.bacaQtyCabang("001", 1L));
    assertEquals(0, BigDecimal.ZERO.compareTo(service.totalRupiahStokCabang("001")));
  }

  @Test
  void cabangBaruTidakMenyalinQtyCabangLain() {
    addPecahan(1L, 100000);
    putStok("001", 1L, 3);
    cabangService.createInactiveSlot(2);
    List<KasKasanahDenominasiQtyResponse> rows002 = service.bacaQtyCabang("002");
    assertEquals(1, rows002.size());
    assertEquals(0, rows002.get(0).qty());
    assertEquals(0, BigDecimal.ZERO.compareTo(service.totalRupiahStokCabang("002")));
    assertEquals(3, service.bacaQtyCabang("001", 1L));
  }

  @Test
  void invariantTolakJikaStokTidakSamaSaldoGl() {
    addPecahan(1L, 100000);
    sliceByCabang.put("001", dk("200000", "0"));
    ApiException ex =
        assertThrows(ApiException.class, () -> service.requireStokKlopDenganSaldoGl("001", false));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals(KasKasanahDenominasiStokService.MSG_STOK_TIDAK_KLOP, ex.getMessage());
    service.requireStokKlopDenganSaldoGl("001", true);
  }

  @Test
  void invariantLolosJikaStokKlopAtauKeduanyaNol() {
    service.requireStokKlopDenganSaldoGl("001", false);
    addPecahan(1L, 100000);
    putStok("001", 1L, 2);
    sliceByCabang.put("001", dk("200000", "0"));
    service.requireStokKlopDenganSaldoGl("001", false);
    assertEquals(0, new BigDecimal("200000").compareTo(service.totalRupiahStokCabang("001")));
  }

  @Test
  void penerimaanKurangiQtyTolakJikaKurang() {
    addPecahan(1L, 100000);
    addPecahan(2L, 50000);
    putStok("001", 1L, 1);
    putStok("001", 2L, 1);

    Map<Long, Integer> butuh = new HashMap<>();
    butuh.put(1L, 1);
    butuh.put(2L, 2);
    ApiException ex =
        assertThrows(ApiException.class, () -> service.requireVaultCukup("001", butuh));
    assertEquals(KasKasanahDenominasiStokService.MSG_DENOMINASI_TIDAK_VALID, ex.getMessage());

    service.kurangiQty("001", 1L, 1);
    assertEquals(0, service.bacaQtyCabang("001", 1L));
    assertEquals(1, service.bacaQtyCabang("001", 2L));

    ApiException kurang =
        assertThrows(ApiException.class, () -> service.kurangiQty("001", 2L, 2));
    assertEquals(KasKasanahDenominasiStokService.MSG_DENOMINASI_TIDAK_VALID, kurang.getMessage());
  }

  @Test
  void pengembalianTambahQtyTanpaCekPecahanTeller() {
    addPecahan(1L, 100000);
    assertEquals(0, service.bacaQtyCabang("001", 1L));
    service.tambahQty("001", 1L, 2);
    assertEquals(2, service.bacaQtyCabang("001", 1L));
    service.tambahQty("001", 1L, 1);
    assertEquals(3, service.bacaQtyCabang("001", 1L));
  }

  private void addPecahan(long id, int nilai) {
    KasKasanahDenominasi row = new KasKasanahDenominasi();
    setId(row, id);
    row.setNilai(nilai);
    pecahan.put(id, row);
  }

  private void putStok(String kode, long denomId, int qty) {
    KasKasanahDenominasiStok row = new KasKasanahDenominasiStok();
    setId(row, stokIds.getAndIncrement());
    row.setKodeCabang(kode);
    row.setDenominasiId(denomId);
    row.setQty(qty);
    stok.add(row);
  }

  private static BigDecimal[] dk(String debet, String kredit) {
    return new BigDecimal[] {new BigDecimal(debet), new BigDecimal(kredit)};
  }

  private static ObjectProvider<KasKasanahDenominasiStokService> provider(
      KasKasanahDenominasiStokService[] holder) {
    return new ObjectProvider<>() {
      @Override
      public KasKasanahDenominasiStokService getObject() {
        return holder[0];
      }

      @Override
      public KasKasanahDenominasiStokService getObject(Object... args) {
        return holder[0];
      }

      @Override
      public KasKasanahDenominasiStokService getIfAvailable() {
        return holder[0];
      }

      @Override
      public KasKasanahDenominasiStokService getIfUnique() {
        return holder[0];
      }
    };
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
