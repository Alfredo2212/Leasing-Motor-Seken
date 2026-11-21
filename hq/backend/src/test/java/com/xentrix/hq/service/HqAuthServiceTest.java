package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.xentrix.hq.domain.HqUser;
import com.xentrix.hq.repo.HqUserRepository;
import com.xentrix.hq.web.dto.HqLoginRequest;
import com.xentrix.hq.web.dto.HqSessionResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class HqAuthServiceTest {

  private FakeUserRepository userRepository;
  private PasswordEncoder passwordEncoder;
  private HqAuthService authService;
  private MockHttpServletRequest httpRequest;

  @BeforeEach
  void setUp() {
    userRepository = new FakeUserRepository();
    passwordEncoder = new BCryptPasswordEncoder();
    authService = new HqAuthService(userRepository, passwordEncoder);
    httpRequest = new MockHttpServletRequest();
  }

  @Test
  void login_success() {
    HqUser user = newUser(1L, "admin", "Administrator HQ", "Admin@123", true);
    userRepository.store.put(1L, user);

    HqSessionResponse res =
        authService.login(new HqLoginRequest("admin", "Admin@123"), httpRequest);

    assertTrue(res.authenticated());
    assertEquals("admin", res.username());
    assertEquals("Login berhasil.", res.message());
    assertEquals(1L, httpRequest.getSession(false).getAttribute(HqAuthService.SESSION_USER_ID));
  }

  @Test
  void login_badPassword() {
    userRepository.store.put(1L, newUser(1L, "admin", "Admin", "Admin@123", true));

    ResponseStatusException ex =
        assertThrows(
            ResponseStatusException.class,
            () -> authService.login(new HqLoginRequest("admin", "salah"), httpRequest));
    assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    assertEquals(HqAuthService.MSG_BAD_CREDENTIALS, ex.getReason());
  }

  @Test
  void currentSession_anonymousWhenNoSession() {
    HqSessionResponse res = authService.currentSession(httpRequest);
    assertFalse(res.authenticated());
  }

  @Test
  void requireUser_rejectsUnauthenticated() {
    ResponseStatusException ex =
        assertThrows(ResponseStatusException.class, () -> authService.requireUser(httpRequest));
    assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
  }

  private HqUser newUser(
      Long id, String username, String fullName, String password, boolean aktif) {
    HqUser user = new HqUser();
    user.setId(id);
    user.setUsername(username);
    user.setFullName(fullName);
    user.setAktif(aktif);
    user.setPasswordHash(passwordEncoder.encode(password));
    return user;
  }

  static final class FakeUserRepository implements HqUserRepository {
    final Map<Long, HqUser> store = new HashMap<>();

    @Override
    public Optional<HqUser> findByUsernameIgnoreCase(String username) {
      return store.values().stream()
          .filter(u -> u.getUsername().equalsIgnoreCase(username))
          .findFirst();
    }

    @Override
    public boolean existsByUsernameIgnoreCase(String username) {
      return findByUsernameIgnoreCase(username).isPresent();
    }

    @Override
    public Optional<HqUser> findById(Long id) {
      return Optional.ofNullable(store.get(id));
    }

    @Override
    public void flush() {}

    @Override
    public <S extends HqUser> S saveAndFlush(S entity) {
      return save(entity);
    }

    @Override
    public <S extends HqUser> List<S> saveAllAndFlush(Iterable<S> entities) {
      return List.of();
    }

    @Override
    public void deleteAllInBatch(Iterable<HqUser> entities) {}

    @Override
    public void deleteAllByIdInBatch(Iterable<Long> ids) {}

    @Override
    public void deleteAllInBatch() {}

    @Override
    public HqUser getOne(Long id) {
      return findById(id).orElse(null);
    }

    @Override
    public HqUser getById(Long id) {
      return findById(id).orElse(null);
    }

    @Override
    public HqUser getReferenceById(Long id) {
      return findById(id).orElse(null);
    }

    @Override
    public <S extends HqUser> Optional<S> findOne(Example<S> example) {
      return Optional.empty();
    }

    @Override
    public <S extends HqUser> List<S> findAll(Example<S> example) {
      return List.of();
    }

    @Override
    public <S extends HqUser> List<S> findAll(Example<S> example, Sort sort) {
      return List.of();
    }

    @Override
    public <S extends HqUser> Page<S> findAll(Example<S> example, Pageable pageable) {
      return Page.empty();
    }

    @Override
    public <S extends HqUser> long count(Example<S> example) {
      return 0;
    }

    @Override
    public <S extends HqUser> boolean exists(Example<S> example) {
      return false;
    }

    @Override
    public <S extends HqUser, R> R findBy(
        Example<S> example, Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) {
      return null;
    }

    @Override
    public <S extends HqUser> S save(S entity) {
      store.put(entity.getId() == null ? 1L : entity.getId(), entity);
      return entity;
    }

    @Override
    public <S extends HqUser> List<S> saveAll(Iterable<S> entities) {
      return List.of();
    }

    @Override
    public boolean existsById(Long id) {
      return store.containsKey(id);
    }

    @Override
    public List<HqUser> findAll() {
      return new ArrayList<>(store.values());
    }

    @Override
    public List<HqUser> findAllById(Iterable<Long> ids) {
      return List.of();
    }

    @Override
    public long count() {
      return store.size();
    }

    @Override
    public void deleteById(Long id) {
      store.remove(id);
    }

    @Override
    public void delete(HqUser entity) {}

    @Override
    public void deleteAllById(Iterable<? extends Long> ids) {}

    @Override
    public void deleteAll(Iterable<? extends HqUser> entities) {}

    @Override
    public void deleteAll() {
      store.clear();
    }

    @Override
    public List<HqUser> findAll(Sort sort) {
      return findAll();
    }

    @Override
    public Page<HqUser> findAll(Pageable pageable) {
      return Page.empty();
    }
  }
}
