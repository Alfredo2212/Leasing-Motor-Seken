package com.motokredit.auth.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.service.MeNotificationsService;
import com.motokredit.auth.web.dto.MeNotificationsResponse;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

class MeNotificationsControllerTest {

  @Test
  void notifications_readsPasswordAgeFromDatabaseNotLoginSnapshot() {
    UserAccount sessionUser = user(1L, Instant.now().minus(40, ChronoUnit.DAYS));
    UserAccount storedUser = user(1L, Instant.now());

    CapturingNotifications service = new CapturingNotifications();
    MeNotificationsController controller =
        new MeNotificationsController(service, repositoryReturning(storedUser));

    ResponseEntity<?> response = controller.notifications(new AppUserDetails(sessionUser));

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertSame(storedUser, service.seen);
    assertTrue(((MeNotificationsResponse) response.getBody()).items().isEmpty());
  }

  private static UserAccount user(long id, Instant passwordChangedAt) {
    UserAccount user = new UserAccount();
    ReflectionTestUtils.setField(user, "id", id);
    user.setUsername("admin");
    user.setSa(true);
    user.setMustChangePassword(false);
    user.setPasswordChangedAt(passwordChangedAt);
    return user;
  }

  private static UserAccountRepository repositoryReturning(UserAccount stored) {
    return (UserAccountRepository)
        Proxy.newProxyInstance(
            UserAccountRepository.class.getClassLoader(),
            new Class<?>[] {UserAccountRepository.class},
            (proxy, method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.of(stored);
              }
              if (method.getDeclaringClass() == Object.class) {
                return null;
              }
              throw new UnsupportedOperationException(method.getName());
            });
  }

  private static final class CapturingNotifications extends MeNotificationsService {
    private UserAccount seen;

    CapturingNotifications() {
      super(null, null, null, null, null, null);
    }

    @Override
    public MeNotificationsResponse listForUser(UserAccount user) {
      this.seen = user;
      return new MeNotificationsResponse(List.of());
    }
  }
}
