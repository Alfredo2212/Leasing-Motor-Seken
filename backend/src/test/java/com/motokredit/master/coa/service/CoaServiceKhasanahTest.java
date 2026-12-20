package com.motokredit.master.coa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.coa.web.dto.UpdateCoaRequest;
import com.motokredit.master.transaksi.domain.MasterTransaksiCoaMap;
import com.motokredit.master.transaksi.domain.MasterTransaksiMappingCodes;
import com.motokredit.master.transaksi.repo.MasterTransaksiCoaMapRepository;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class CoaServiceKhasanahTest {

  private final Map<Long, ChartOfAccount> coas = new HashMap<>();
  private final Set<Long> journaledCoaIds = new HashSet<>();
  private final List<MasterTransaksiCoaMap> kasTellerMaps = new ArrayList<>();
  private CoaService service;

  @BeforeEach
  void setUp() {
    coas.clear();
    journaledCoaIds.clear();
    kasTellerMaps.clear();
    put(leaf(15L, "111101", "KAS KHASANAH"));
    put(leaf(38L, "112101", "KAS TELLER A"));
    put(leaf(43L, "112102", "KAS TELLER B"));
    ChartOfAccount parent = new ChartOfAccount();
    setId(parent, 14L);
    parent.setKode("111100");
    parent.setNama("KAS KHASANAH");
    parent.setLevel((short) 4);
    parent.setAktif(true);
    put(parent);

    ChartOfAccountRepository coaRepo =
        proxy(
            ChartOfAccountRepository.class,
            (p, method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.ofNullable(coas.get((Long) args[0]));
              }
              if ("findByLevelOrderByKodeAsc".equals(name)) {
                short level = ((Number) args[0]).shortValue();
                return coas.values().stream()
                    .filter(c -> c.getLevel() == level)
                    .sorted((a, b) -> a.getKode().compareTo(b.getKode()))
                    .toList();
              }
              if ("save".equals(name) || "saveAndFlush".equals(name)) {
                ChartOfAccount c = (ChartOfAccount) args[0];
                coas.put(c.getId(), c);
                return c;
              }
              if ("findFirstByKhasanahTrue".equals(name)) {
                return coas.values().stream().filter(ChartOfAccount::isKhasanah).findFirst();
              }
              if ("existsByKhasanahTrue".equals(name)) {
                return coas.values().stream().anyMatch(ChartOfAccount::isKhasanah);
              }
              if ("existsByKhasanahTrueAndIdNot".equals(name)) {
                Long id = (Long) args[0];
                return coas.values().stream()
                    .anyMatch(c -> c.isKhasanah() && !id.equals(c.getId()));
              }
              if ("existsByCoaLabaRugiTrueAndIdNot".equals(name)
                  || "existsByCoaLabaRugiTahunLaluTrueAndIdNot".equals(name)
                  || "existsByRakTrueAndRakKodeCabangAndKodeStartingWithAndIdNot".equals(name)) {
                return false;
              }
              return defaultValue(method);
            });

    JournalLineRepository journalRepo =
        proxy(
            JournalLineRepository.class,
            (p, method, args) -> {
              if ("existsByCoaId".equals(method.getName())) {
                return journaledCoaIds.contains((Long) args[0]);
              }
              return defaultValue(method);
            });

    MasterTransaksiCoaMapRepository mapRepo =
        proxy(
            MasterTransaksiCoaMapRepository.class,
            (p, method, args) -> {
              if ("findByMappingCode".equals(method.getName())
                  && MasterTransaksiMappingCodes.KAS_TELLER.equals(args[0])) {
                return List.copyOf(kasTellerMaps);
              }
              return defaultValue(method);
            });

    service = new CoaService(coaRepo, journalRepo, mapRepo);
  }

  @Test
  void responseMengirimFlagKhasanah() {
    coas.get(15L).setKhasanah(true);
    CoaNodeResponse res = service.update(15L, req("KAS KHASANAH", null));
    assertTrue(res.khasanah());
    assertFalse(res.khasanahLocked());
    assertTrue(service.isKhasanahLeaf(15L));
    assertEquals(15L, service.requireKhasanahLeaf().getId());
  }

  @Test
  void responseMengirimKhasanahLockedJikaSudahDijurnal() {
    coas.get(15L).setKhasanah(true);
    journaledCoaIds.add(15L);
    CoaNodeResponse res = service.update(15L, req("KAS KHASANAH", null));
    assertTrue(res.khasanah());
    assertTrue(res.khasanahLocked());
  }

  @Test
  void checkboxHanyaLeafLevel5() {
    ApiException ex =
        assertThrows(ApiException.class, () -> service.update(14L, req("KAS KHASANAH", true)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("leaf"));
  }

  @Test
  void pindahCentangOtomatisMelepasLeafLamaJikaBelumAdaJurnal() {
    coas.get(15L).setKhasanah(true);
    CoaNodeResponse res = service.update(38L, req("KAS TELLER A", true));
    assertTrue(res.khasanah());
    assertFalse(coas.get(15L).isKhasanah());
    assertTrue(coas.get(38L).isKhasanah());
    assertEquals(1, coas.values().stream().filter(ChartOfAccount::isKhasanah).count());
  }

  @Test
  void tidakBisaCentangBersamaanRak() {
    coas.get(38L).setRak(true);
    coas.get(38L).setRakKodeCabang("001");
    ApiException ex =
        assertThrows(ApiException.class, () -> service.update(38L, req("KAS TELLER A", true)));
    assertTrue(ex.getMessage().contains("RAK"));
    assertFalse(coas.get(38L).isKhasanah());
  }

  @Test
  void tidakBisaCentangBersamaanLabaRugiBerjalan() {
    coas.get(38L).setCoaLabaRugi(true);
    ApiException ex =
        assertThrows(ApiException.class, () -> service.update(38L, req("KAS TELLER A", true)));
    assertTrue(ex.getMessage().contains("Laba / Rugi Tahun Berjalan"));
  }

  @Test
  void tidakBisaCentangBersamaanLabaRugiTahunLalu() {
    coas.get(38L).setCoaLabaRugiTahunLalu(true);
    ApiException ex =
        assertThrows(ApiException.class, () -> service.update(38L, req("KAS TELLER A", true)));
    assertTrue(ex.getMessage().contains("Laba / Rugi Tahun Lalu"));
  }

  @Test
  void tidakBisaCentangLeafKasTeller() {
    MasterTransaksiCoaMap map = new MasterTransaksiCoaMap();
    map.setUserId(1L);
    map.setMappingCode(MasterTransaksiMappingCodes.KAS_TELLER);
    map.setCoaDebitId(43L);
    kasTellerMaps.add(map);
    ApiException ex =
        assertThrows(ApiException.class, () -> service.update(43L, req("KAS TELLER B", true)));
    assertTrue(ex.getMessage().contains("Kas Teller"));
  }

  @Test
  void setelahAdaJurnalUbahCentangDitolak() {
    coas.get(15L).setKhasanah(true);
    journaledCoaIds.add(15L);

    ApiException uncheck =
        assertThrows(ApiException.class, () -> service.update(15L, req("KAS KHASANAH", false)));
    assertEquals(CoaService.MSG_KHASANAH_TERKUNCI_JURNAL, uncheck.getMessage());
    assertTrue(coas.get(15L).isKhasanah());

    ApiException move =
        assertThrows(ApiException.class, () -> service.update(38L, req("KAS TELLER A", true)));
    assertEquals(CoaService.MSG_KHASANAH_TERKUNCI_JURNAL, move.getMessage());
    assertTrue(coas.get(15L).isKhasanah());
    assertFalse(coas.get(38L).isKhasanah());
  }

  @Test
  void requireKhasanahLeafJikaBelumDiatur() {
    ApiException ex = assertThrows(ApiException.class, () -> service.requireKhasanahLeaf());
    assertEquals(CoaService.MSG_COA_KHASANAH_BELUM_DIATUR, ex.getMessage());
  }

  @Test
  void pickerTransaksiMenyembunyikanLeafKhasanah() {
    coas.get(15L).setKhasanah(true);
    List<CoaNodeResponse> picker = service.listLeavesForTransaksi();
    assertTrue(picker.stream().noneMatch(n -> n.id().equals(15L)));
    assertTrue(picker.stream().anyMatch(n -> n.id().equals(38L)));
    assertTrue(service.listLeaves().stream().anyMatch(n -> n.id().equals(15L)));
  }

  @Test
  void requireLeafForTransaksiDanMappingMenolakKhasanah() {
    coas.get(15L).setKhasanah(true);
    ApiException trx =
        assertThrows(ApiException.class, () -> service.requireLeafForTransaksi(15L, "COA"));
    assertEquals(CoaService.MSG_KHASANAH_HANYA_KAS_KASANAH, trx.getMessage());
    ApiException mapping =
        assertThrows(ApiException.class, () -> service.requireLeafForMapping(15L, "COA"));
    assertEquals(CoaService.MSG_KHASANAH_HANYA_KAS_KASANAH, mapping.getMessage());
    assertEquals(15L, service.requireLeaf(15L, "COA").getId());
    assertEquals(15L, service.requireKhasanahLeaf().getId());
  }

  @Test
  void leafKhasanahTidakBisaDicentangRak() {
    coas.get(15L).setKhasanah(true);
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.update(
                    15L,
                    new UpdateCoaRequest(
                        "KAS KHASANAH",
                        null,
                        null,
                        null,
                        null,
                        null,
                        true,
                        "001",
                        null,
                        null)));
    assertTrue(ex.getMessage().contains("Khasanah"));
    assertFalse(coas.get(15L).isRak());
  }

  private void put(ChartOfAccount c) {
    coas.put(c.getId(), c);
  }

  private static ChartOfAccount leaf(Long id, String kode, String nama) {
    ChartOfAccount c = new ChartOfAccount();
    setId(c, id);
    c.setKode(kode);
    c.setNama(nama);
    c.setLevel((short) 5);
    c.setAktif(true);
    return c;
  }

  private static UpdateCoaRequest req(String nama, Boolean khasanah) {
    return new UpdateCoaRequest(nama, null, null, null, null, null, null, null, khasanah, null);
  }

  private static void setId(ChartOfAccount c, Long id) {
    try {
      Field f = ChartOfAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(c, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }

  private static Object defaultValue(Method method) {
    Class<?> rt = method.getReturnType();
    if (rt == boolean.class) {
      return false;
    }
    if (rt == Optional.class) {
      return Optional.empty();
    }
    if (rt == List.class) {
      return List.of();
    }
    return null;
  }
}
