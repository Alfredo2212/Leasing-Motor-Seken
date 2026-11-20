package com.motokredit.cabang;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.RakGateService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class RakGateServiceTest {

  private final Map<String, MasterCabang> cabang = new HashMap<>();
  private final Map<String, ChartOfAccount> rakAktiva = new HashMap<>();
  private final Map<String, ChartOfAccount> rakPassiva = new HashMap<>();
  private RakGateService service;

  @BeforeEach
  void setUp() {
    cabang.clear();
    rakAktiva.clear();
    rakPassiva.clear();
    cabang.put("001", new MasterCabang("001", "Pusat", true));

    MasterCabangRepository cabangRepo =
        proxy(
            MasterCabangRepository.class,
            (proxy, method, args) -> {
              if ("findAllByOrderByKodeCabangAsc".equals(method.getName())) {
                return cabang.values().stream()
                    .sorted((a, b) -> a.getKodeCabang().compareTo(b.getKodeCabang()))
                    .toList();
              }
              return defaultValue(method);
            });

    ChartOfAccountRepository coaRepo =
        proxy(
            ChartOfAccountRepository.class,
            (proxy, method, args) -> {
              if ("findFirstByRakTrueAndRakKodeCabangAndAktifTrueAndKodeStartingWith"
                  .equals(method.getName())) {
                String kode = (String) args[0];
                String sisi = (String) args[1];
                ChartOfAccount hit =
                    "1".equals(sisi) ? rakAktiva.get(kode) : rakPassiva.get(kode);
                return Optional.ofNullable(hit);
              }
              return defaultValue(method);
            });

    service = new RakGateService(cabangRepo, coaRepo);
  }

  @Test
  void blokJikaCabangAktifTanpaPasanganRak() {
    cabang.put("002", new MasterCabang("002", "Cabang Satu", true));
    ChartOfAccount leaf = new ChartOfAccount();
    rakAktiva.put("001", leaf);
    rakPassiva.put("001", leaf);

    ApiException ex =
        assertThrows(ApiException.class, () -> service.requireSemuaUnitAktifLengkap());
    assertTrue(ex.getStatus() == HttpStatus.BAD_REQUEST);
    assertTrue(ex.getMessage().contains("RAK belum lengkap"));
    assertTrue(ex.getMessage().contains("002"));
  }

  @Test
  void lolosJikaSemuaUnitAktifPunyaPasangan() {
    ChartOfAccount leaf = new ChartOfAccount();
    rakAktiva.put("001", leaf);
    rakPassiva.put("001", leaf);
    assertDoesNotThrow(() -> service.requireSemuaUnitAktifLengkap());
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
