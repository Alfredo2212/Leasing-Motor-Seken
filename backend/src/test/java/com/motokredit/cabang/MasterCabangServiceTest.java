package com.motokredit.cabang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.CabangJurnalTagProbe;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.cabang.web.dto.UpdateMasterCabangRequest;
import com.motokredit.common.web.ApiException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class MasterCabangServiceTest {

  private final Map<String, MasterCabang> store = new HashMap<>();
  private final Set<String> jurnalTagged = new HashSet<>();
  private MasterCabangService service;

  @BeforeEach
  void setUp() {
    store.clear();
    jurnalTagged.clear();
    store.put("001", new MasterCabang("001", "Pusat", true));
    store.put("002", new MasterCabang("002", null, false));

    MasterCabangRepository repository =
        proxy(
            MasterCabangRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.ofNullable(store.get((String) args[0]));
              }
              if ("save".equals(name)) {
                MasterCabang row = (MasterCabang) args[0];
                store.put(row.getKodeCabang(), row);
                return row;
              }
              if ("count".equals(name)) {
                return (long) store.size();
              }
              if ("findMaxKodeAsInt".equals(name)) {
                return store.keySet().stream().mapToInt(Integer::parseInt).max().orElse(1);
              }
              if ("existsById".equals(name)) {
                return store.containsKey((String) args[0]);
              }
              if ("findAllByOrderByKodeCabangAsc".equals(name)) {
                return store.values().stream()
                    .sorted((a, b) -> a.getKodeCabang().compareTo(b.getKodeCabang()))
                    .toList();
              }
              throw new UnsupportedOperationException(name);
            });

    CabangJurnalTagProbe probe =
        new CabangJurnalTagProbe() {
          @Override
          public boolean hasJurnalBertag(String kodeCabang) {
            return jurnalTagged.contains(kodeCabang);
          }
        };
    service = new MasterCabangService(repository, probe);
  }

  @Test
  void aktifTanpaNamaDitolak() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.update("002", new UpdateMasterCabangRequest(null, true)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("nama"));
    assertFalse(store.get("002").isAktif());
  }

  @Test
  void isiNamaLaluAktifkanOk() {
    service.update("002", profil("Cabang Satu", null));
    var aktif = service.update("002", new UpdateMasterCabangRequest(null, true));
    assertEquals("Cabang Satu", aktif.nama());
    assertEquals("Budi Santoso", aktif.pengurus());
    assertEquals("SK-001/2026", aktif.noSkPengurus());
    assertEquals("021-5550101", aktif.telpKantor());
    assertEquals("Jl. Merdeka No. 1", aktif.alamat());
    assertTrue(aktif.aktif());
    assertTrue(store.get("002").isAktif());
  }

  @Test
  void aktifTanpaProfilDitolak() {
    service.update("002", new UpdateMasterCabangRequest("Cabang Satu", null));
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.update("002", new UpdateMasterCabangRequest(null, true)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("pengurus"));
    assertFalse(store.get("002").isAktif());
  }

  @Test
  void pusatTidakBolehNonaktif() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.update("001", new UpdateMasterCabangRequest(null, false)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(store.get("001").isAktif());
  }

  @Test
  void renameTerkunciSetelahJurnal() {
    service.update("002", new UpdateMasterCabangRequest("Cabang Satu", null));
    jurnalTagged.add("002");
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.update("002", new UpdateMasterCabangRequest("Nama Baru", null)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("terkunci"));
    assertEquals("Cabang Satu", store.get("002").getNama());
  }

  @Test
  void profilBisaDiubahSaatNamaTerkunci() {
    service.update("002", profil("Cabang Satu", null));
    jurnalTagged.add("002");
    var saved =
        service.update(
            "002",
            new UpdateMasterCabangRequest(
                "Cabang Satu", null, "Siti Aminah", "SK-009/2026", "022-100", "Jl. Asia Afrika 9"));
    assertEquals("Cabang Satu", saved.nama());
    assertEquals("Siti Aminah", saved.pengurus());
    assertEquals("SK-009/2026", saved.noSkPengurus());
    assertEquals("022-100", saved.telpKantor());
    assertEquals("Jl. Asia Afrika 9", saved.alamat());
  }

  @Test
  void nonaktifLaluAktifkanLagiOk() {
    service.update("002", profil("Cabang Satu", true));
    service.update("002", new UpdateMasterCabangRequest(null, false));
    assertFalse(store.get("002").isAktif());
    var again = service.update("002", new UpdateMasterCabangRequest(null, true));
    assertTrue(again.aktif());
  }

  @Test
  void assertAktifUntukJurnalMenolakNonaktif() {
    service.update("002", profil("Cabang Satu", true));
    service.update("002", new UpdateMasterCabangRequest(null, false));
    ApiException ex =
        assertThrows(ApiException.class, () -> service.assertAktifUntukJurnal("002"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("nonaktif"));
  }

  @Test
  void loginDitolakJikaHomeNonaktif() {
    service.update("002", profil("Cabang Satu", true));
    service.update("002", new UpdateMasterCabangRequest(null, false));
    ApiException ex =
        assertThrows(ApiException.class, () -> service.assertHomeBranchAllowsLogin("002"));
    assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    assertTrue(ex.getMessage().contains("nonaktif"));
  }

  @Test
  void requireAktifBerNamaMenolakNonaktifAtauTanpaNama() {
    ApiException tanpaNama =
        assertThrows(ApiException.class, () -> service.requireAktifBerNama("002"));
    assertEquals(HttpStatus.BAD_REQUEST, tanpaNama.getStatus());

    service.update("002", profil("Cabang Satu", true));
    service.update("002", new UpdateMasterCabangRequest(null, false));
    ApiException nonaktif =
        assertThrows(ApiException.class, () -> service.requireAktifBerNama("002"));
    assertEquals(HttpStatus.BAD_REQUEST, nonaktif.getStatus());
  }

  private static UpdateMasterCabangRequest profil(String nama, Boolean aktif) {
    return new UpdateMasterCabangRequest(
        nama, aktif, "Budi Santoso", "SK-001/2026", "021-5550101", "Jl. Merdeka No. 1");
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
