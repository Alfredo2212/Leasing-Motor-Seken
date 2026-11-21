package com.xentrix.hq.service;

import com.xentrix.hq.domain.HqUser;
import com.xentrix.hq.repo.HqUserRepository;
import com.xentrix.hq.web.dto.HqLoginRequest;
import com.xentrix.hq.web.dto.HqSessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HqAuthService {

  public static final String SESSION_USER_ID = "hqUserId";
  public static final String SESSION_USERNAME = "hqUsername";
  public static final String SESSION_FULL_NAME = "hqFullName";

  public static final String MSG_BAD_CREDENTIALS = "Username atau password salah.";
  public static final String MSG_INACTIVE = "Akun HQ tidak aktif.";

  private final HqUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public HqAuthService(HqUserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  public HqSessionResponse login(HqLoginRequest request, HttpServletRequest httpRequest) {
    String username = request.username() == null ? "" : request.username().trim();
    String password = request.password() == null ? "" : request.password();
    if (username.isEmpty() || password.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username dan password wajib diisi.");
    }

    HqUser user =
        userRepository
            .findByUsernameIgnoreCase(username)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, MSG_BAD_CREDENTIALS));

    if (!user.isAktif()) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_INACTIVE);
    }
    if (!passwordEncoder.matches(password, user.getPasswordHash())) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, MSG_BAD_CREDENTIALS);
    }

    HttpSession session = httpRequest.getSession(true);
    session.setAttribute(SESSION_USER_ID, user.getId());
    session.setAttribute(SESSION_USERNAME, user.getUsername());
    session.setAttribute(SESSION_FULL_NAME, user.getFullName());

    return new HqSessionResponse(
        true, user.getId(), user.getUsername(), user.getFullName(), "Login berhasil.");
  }

  public HqSessionResponse currentSession(HttpServletRequest httpRequest) {
    HttpSession session = httpRequest.getSession(false);
    if (session == null) {
      return HqSessionResponse.anonymous("Belum login ke HQ.");
    }
    Long userId = (Long) session.getAttribute(SESSION_USER_ID);
    if (userId == null) {
      return HqSessionResponse.anonymous("Belum login ke HQ.");
    }

    HqUser user = userRepository.findById(userId).orElse(null);
    if (user == null || !user.isAktif()) {
      session.invalidate();
      return HqSessionResponse.anonymous(user == null ? "Sesi tidak valid." : MSG_INACTIVE);
    }

    return new HqSessionResponse(
        true, user.getId(), user.getUsername(), user.getFullName(), "Sesi HQ aktif.");
  }

  public void logout(HttpServletRequest httpRequest) {
    HttpSession session = httpRequest.getSession(false);
    if (session != null) {
      session.invalidate();
    }
  }

  /** Wajib login — dipakai service lain. */
  public HqUser requireUser(HttpServletRequest httpRequest) {
    HttpSession session = httpRequest.getSession(false);
    if (session == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir.");
    }
    Long userId = (Long) session.getAttribute(SESSION_USER_ID);
    if (userId == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir.");
    }
    HqUser user =
        userRepository
            .findById(userId)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir."));
    if (!user.isAktif()) {
      session.invalidate();
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_INACTIVE);
    }
    return user;
  }
}
