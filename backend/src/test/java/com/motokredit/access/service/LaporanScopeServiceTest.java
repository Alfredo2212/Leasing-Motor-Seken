package com.motokredit.access.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.access.domain.UserLaporanScope;
import com.motokredit.access.repo.UserLaporanScopeRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.MasterCabangService;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** PHASE 15.2 — Master Laporan scope (Cabang §17). */
class LaporanScopeServiceTest {

  private final List<UserLaporanScope> rows = new ArrayList<>();
  private final Map<Long, UserAccount> users = new HashMap<>();
  private LaporanScopeService service;

  @BeforeEach
  void setUp() {
    rows.clear();
    users.clear();

    UserLaporanScopeRepository scopeRepo =
        proxy(
            UserLaporanScopeRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findByUserId".equals(name)) {
                Long uid = (Long) args[0];
                return rows.stream().filter(r -> r.getUserId().equals(uid)).toList();
              }
              if ("existsByUserIdAndKodeCabang".equals(name)) {
                Long uid = (Long) args[0];
                String kode = (String) args[1];
                return rows.stream()
                    .anyMatch(r -> r.getUserId().equals(uid) && r.getKodeCabang().equals(kode));
              }
              if ("deleteByUserId".equals(name)) {
                Long uid = (Long) args[0];
                rows.removeIf(r -> r.getUserId().equals(uid));
                return null;
              }
              if ("flush".equals(name)) {
                return null;
              }
              if ("saveAll".equals(name)) {
                @SuppressWarnings("unchecked")
                List<UserLaporanScope> batch = (List<UserLaporanScope>) args[0];
                rows.addAll(batch);
                return batch;
              }
              if ("save".equals(name)) {
                UserLaporanScope row = (UserLaporanScope) args[0];
                rows.add(row);
                return row;
              }
              throw new UnsupportedOperationException("scopeRepo: " + name);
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

    service = new LaporanScopeService(scopeRepo, userRepo, new MasterCabangService(cabangRepo));
  }

  @Test
  void userBaruHanyaHome() {
    UserAccount user = user(10L, false, "002");
    service.onUserCreated(user);
    assertEquals(List.of("002"), service.resolveScope(user));
    assertFalse(service.hasKonsol000(user));
    assertFalse(service.inScope(user, "001"));
    assertTrue(service.inScope(user, "002"));
  }

  @Test
  void saPunyaSemuaDan000() {
    UserAccount sa = user(1L, true, "001");
    service.onUserCreated(sa);
    assertEquals(List.of("001", "002"), service.resolveScope(sa));
    assertTrue(service.hasKonsol000(sa));
  }

  @Test
  void saTidakBisaDikosongkan() {
    UserAccount sa = user(1L, true, "001");
    service.onUserCreated(sa);
    // replace dengan list kosong tetap dipaksa semua karena isSa
    assertEquals(List.of("001", "002"), service.replaceScope(1L, List.of()));
  }

  @Test
  void nonSaTanpa002TidakInScope002() {
    UserAccount user = user(10L, false, "001");
    service.replaceScope(10L, List.of("001"));
    assertFalse(service.inScope(user, "002"));
    assertTrue(service.isScopeEmpty(user) == false);
  }

  @Test
  void scopeKosongPesanSiap() {
    UserAccount user = user(10L, false, "001");
    service.replaceScope(10L, List.of());
    assertTrue(service.isScopeEmpty(user));
    assertTrue(service.emptyScopeMessage().contains("Master Laporan"));
  }

  @Test
  void redeemBranchSaAutoCentang() {
    UserAccount sa = user(1L, true, "001");
    UserAccount biasa = user(10L, false, "001");
    service.replaceScope(1L, List.of("001"));
    service.replaceScope(10L, List.of("001"));
    // simulate slot 002 already in master — onBranch only adds for SA
    service.onBranchSlotCreated("002");
    assertTrue(service.resolveScope(sa).contains("002"));
    assertFalse(service.resolveScope(biasa).contains("002"));
  }

  @Test
  void tolakPersist000Langsung() {
    user(10L, false, "001");
    // 000 di payload = wantAll → OK; normalizeConcrete langsung dipanggil hanya bila bukan 000
    assertEquals(List.of("001", "002"), service.replaceScope(10L, List.of("000")));
  }

  @Test
  void defaultFilterHomeAtauTerkecil() {
    UserAccount user = user(10L, false, "002");
    service.replaceScope(10L, List.of("001", "002"));
    assertEquals("002", service.defaultFilterCabang(user));
    service.replaceScope(10L, List.of("001"));
    assertEquals("001", service.defaultFilterCabang(user));
  }

  private UserAccount user(Long id, boolean sa, String home) {
    UserAccount u = new UserAccount();
    try {
      var f = UserAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(u, id);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
    u.setSa(sa);
    u.setHomeBranch(home);
    u.setUsername("u" + id);
    u.setFullName("User " + id);
    users.put(id, u);
    return u;
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, ProxyHandler handler) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (proxy, method, args) -> {
              if (method.getDeclaringClass() == Object.class) {
                return handleObject(proxy, method, args);
              }
              return handler.invoke(method, args);
            });
  }

  private static Object handleObject(Object proxy, Method method, Object[] args) {
    return switch (method.getName()) {
      case "toString" -> "proxy";
      case "hashCode" -> System.identityHashCode(proxy);
      case "equals" -> proxy == args[0];
      default -> null;
    };
  }

  @FunctionalInterface
  private interface ProxyHandler {
    Object invoke(Method method, Object[] args) throws Throwable;
  }
}
