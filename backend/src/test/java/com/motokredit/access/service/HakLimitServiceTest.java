package com.motokredit.access.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.domain.UserHakOtorisasi;
import com.motokredit.access.domain.UserLimits;
import com.motokredit.access.repo.UserHakOtorisasiRepository;
import com.motokredit.access.repo.UserLimitsRepository;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.MasterCabangService;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** PHASE 14.1 — hak/limit per kode_cabang (Cabang §14). */
class HakLimitServiceTest {

  private final Map<String, Boolean> hakExists = new HashMap<>();
  private final List<UserHakOtorisasi> savedHak = new ArrayList<>();
  private final List<List<UserHakOtorisasi>> savedHakBatches = new ArrayList<>();
  private final Map<String, UserLimits> limitsByKey = new HashMap<>();
  private final Map<Long, UserAccount> users = new HashMap<>();
  private HakLimitService service;

  @BeforeEach
  void setUp() {
    hakExists.clear();
    savedHak.clear();
    savedHakBatches.clear();
    limitsByKey.clear();
    users.clear();

    UserHakOtorisasiRepository hakRepo =
        proxy(
            UserHakOtorisasiRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("existsByUserIdAndJenisOtorisasiAndKodeCabang".equals(name)) {
                return hakExists.getOrDefault(key(args[0], args[1], args[2]), false);
              }
              if ("findByUserId".equals(name)) {
                Long uid = (Long) args[0];
                return savedHak.stream().filter(h -> h.getUserId().equals(uid)).toList();
              }
              if ("deleteByUserId".equals(name)) {
                Long uid = (Long) args[0];
                savedHak.removeIf(h -> h.getUserId().equals(uid));
                return null;
              }
              if ("flush".equals(name)) {
                return null;
              }
              if ("saveAll".equals(name)) {
                @SuppressWarnings("unchecked")
                List<UserHakOtorisasi> batch = (List<UserHakOtorisasi>) args[0];
                savedHakBatches.add(batch);
                savedHak.addAll(batch);
                for (UserHakOtorisasi h : batch) {
                  hakExists.put(
                      key(h.getUserId(), h.getJenisOtorisasi(), h.getKodeCabang()), true);
                }
                return batch;
              }
              if ("save".equals(name)) {
                UserHakOtorisasi h = (UserHakOtorisasi) args[0];
                savedHak.add(h);
                hakExists.put(key(h.getUserId(), h.getJenisOtorisasi(), h.getKodeCabang()), true);
                return h;
              }
              throw new UnsupportedOperationException("hakRepo: " + name);
            });

    UserLimitsRepository limRepo =
        proxy(
            UserLimitsRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findByUserIdAndKodeCabang".equals(name)) {
                return Optional.ofNullable(limitsByKey.get(args[0] + "|" + args[1]));
              }
              if ("findByUserId".equals(name)) {
                Long uid = (Long) args[0];
                return limitsByKey.values().stream()
                    .filter(l -> l.getUserId().equals(uid))
                    .toList();
              }
              if ("save".equals(name)) {
                UserLimits row = (UserLimits) args[0];
                limitsByKey.put(row.getUserId() + "|" + row.getKodeCabang(), row);
                return row;
              }
              throw new UnsupportedOperationException("limRepo: " + name);
            });

    UserAccountRepository userRepo =
        proxy(
            UserAccountRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.ofNullable(users.get(args[0]));
              }
              if ("findAll".equals(name)) {
                return List.copyOf(users.values());
              }
              throw new UnsupportedOperationException("userRepo: " + name);
            });

    MasterCabangRepository cabangRepo =
        proxy(
            MasterCabangRepository.class,
            (method, args) -> {
              if ("findAllByOrderByKodeCabangAsc".equals(method.getName())) {
                return List.of(
                    new MasterCabang("001", "Pusat", true),
                    new MasterCabang("002", "Satu", true));
              }
              throw new UnsupportedOperationException("cabangRepo: " + method.getName());
            });
    MasterCabangService cabangService = new MasterCabangService(cabangRepo);

    PendingOtorisasiChecker pending = (assigneeUserId, jenisOtorisasi) -> false;

    service = new HakLimitService(hakRepo, limRepo, pending, userRepo, cabangService);
  }

  @Test
  void hasHakHanyaDiCabangYangDicentang() {
    UserAccount user = user(10L, false, "002");
    hakExists.put(key(10L, HakOtorisasiCodes.OTOR_TRANSAKSI, "001"), true);

    assertTrue(service.hasHak(user, HakOtorisasiCodes.OTOR_TRANSAKSI, "001"));
    assertFalse(service.hasHak(user, HakOtorisasiCodes.OTOR_TRANSAKSI, "002"));
  }

  @Test
  void resolveLimitsPakaiHomePengaju() {
    users.put(5L, user(5L, false, "002"));
    UserLimits row = new UserLimits(5L, "002");
    row.setLimitSetoran(new BigDecimal("1000000"));
    limitsByKey.put("5|002", row);

    UserLimitsDto dto = service.resolveLimits(5L);
    assertEquals(0, new BigDecimal("1000000").compareTo(dto.limitSetoran()));
  }

  @Test
  void replaceHakSalinDari000KeSemuaCabang() {
    Map<String, List<String>> result =
        service.replaceHakByCabang(
            7L, Map.of(HakOtorisasiCodes.OTOR_TRANSAKSI, List.of(HakLimitService.KODE_KONSOL)));

    assertEquals(List.of("001", "002"), result.get(HakOtorisasiCodes.OTOR_TRANSAKSI));
    assertEquals(1, savedHakBatches.size());
    assertEquals(2, savedHakBatches.get(0).size());
  }

  @Test
  void onBranchSlotCreatedHanyaSaDapatHakBaru() {
    users.put(1L, user(1L, true, "001"));
    users.put(2L, user(2L, false, "001"));

    service.onBranchSlotCreated("003");

    Set<Long> userIds = new HashSet<>();
    for (UserHakOtorisasi h : savedHak) {
      userIds.add(h.getUserId());
      assertEquals("003", h.getKodeCabang());
    }
    assertEquals(Set.of(1L), userIds);
    assertEquals(HakOtorisasiCodes.ALL.size(), savedHak.size());
  }

  private static String key(Object userId, Object jenis, Object kode) {
    return userId + "|" + jenis + "|" + kode;
  }

  private static UserAccount user(Long id, boolean sa, String home) {
    UserAccount u = new UserAccount();
    try {
      var f = UserAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(u, id);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
    u.setUsername("u" + id);
    u.setFullName("User " + id);
    u.setPasswordHash("$2a$10$dummy");
    u.setSa(sa);
    u.setHomeBranch(home);
    u.setActive(true);
    return u;
  }

  @FunctionalInterface
  private interface Handler {
    Object invoke(Method method, Object[] args) throws Throwable;
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, Handler handler) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (p, method, args) -> {
              if (method.getDeclaringClass() == Object.class) {
                return method.invoke(p, args);
              }
              return handler.invoke(method, args == null ? new Object[0] : args);
            });
  }
}
