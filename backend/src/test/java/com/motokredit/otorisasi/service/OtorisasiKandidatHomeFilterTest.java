package com.motokredit.otorisasi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.otorisasi.web.dto.OtorisasiKandidatItemResponse;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** PHASE 14.1/14.2 — kandidat filter home pengaju. */
class OtorisasiKandidatHomeFilterTest {

  private final AtomicReference<String> capturedKode = new AtomicReference<>();
  private final List<UserAccount> kandidat = new ArrayList<>();
  private OtorisasiKandidatService service;

  @BeforeEach
  void setUp() {
    capturedKode.set(null);
    kandidat.clear();

    UserAccountRepository userRepo =
        proxy(
            UserAccountRepository.class,
            (method, args) -> {
              if ("findKandidatOtorisasiTanpaLimit".equals(method.getName())) {
                capturedKode.set((String) args[1]);
                return List.copyOf(kandidat);
              }
              throw new UnsupportedOperationException(method.getName());
            });

    // OTOR_PERSEDIAAN path tidak memanggil limit — stub repo yang tidak terpanggil.
    HakLimitService hakLimit =
        new HakLimitService(
            proxy(com.motokredit.access.repo.UserHakOtorisasiRepository.class, unused()),
            proxy(com.motokredit.access.repo.UserLimitsRepository.class, unused()),
            (a, j) -> false,
            userRepo,
            new com.motokredit.cabang.service.MasterCabangService(
                proxy(
                    com.motokredit.cabang.repo.MasterCabangRepository.class,
                    (method, args) -> {
                      if ("findAllByOrderByKodeCabangAsc".equals(method.getName())) {
                        return List.of();
                      }
                      throw new UnsupportedOperationException(method.getName());
                    })));

    service = new OtorisasiKandidatService(userRepo, hakLimit);

    UserAccount pengaju = user(99L, "pengaju", "002");
    AppUserDetails details = new AppUserDetails(pengaju);
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void listKandidatPakaiHomePengaju002() {
    List<OtorisasiKandidatItemResponse> empty =
        service.listKandidat(HakOtorisasiCodes.OTOR_PERSEDIAAN);
    assertEquals("002", capturedKode.get());
    assertTrue(empty.isEmpty());

    kandidat.add(user(1L, "otor001", "001"));
    List<OtorisasiKandidatItemResponse> list =
        service.listKandidat(HakOtorisasiCodes.OTOR_PERSEDIAAN);
    assertEquals("002", capturedKode.get());
    assertEquals(1, list.size());
    assertEquals(1L, list.get(0).userId());
  }

  private static UserAccount user(Long id, String username, String home) {
    UserAccount u = new UserAccount();
    try {
      var f = UserAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(u, id);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
    u.setUsername(username);
    u.setFullName(username);
    u.setPasswordHash("$2a$10$dummy");
    u.setHomeBranch(home);
    u.setActive(true);
    return u;
  }

  private static Handler unused() {
    return (method, args) -> {
      throw new UnsupportedOperationException(method.getName());
    };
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
