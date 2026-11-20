package com.xentrix.edge.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.domain.EdgeUser;
import com.xentrix.edge.repo.EdgeFaceEmbeddingRepository;
import com.xentrix.edge.repo.EdgeUserRepository;
import com.xentrix.edge.web.dto.EdgeLoginRequest;
import com.xentrix.edge.web.dto.EdgeSessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EdgeAuthService {

  public static final String SESSION_CORE_USER_ID = "edgeCoreUserId";
  public static final String SESSION_USERNAME = "edgeUsername";
  public static final String SESSION_FULL_NAME = "edgeFullName";
  public static final String SESSION_MENUS = "edgeMenuCodes";

  public static final String MSG_KILL_SWITCH =
      "Akses Edge dinonaktifkan. Hubungi administrator CORE.";
  public static final String MSG_INACTIVE = "Akun tidak aktif. Hubungi administrator CORE.";
  public static final String MSG_BAD_CREDENTIALS = "Username atau password salah.";
  public static final String MSG_NOT_PUSHED =
      "Akun belum tersedia di Edge. Tunggu sinkronisasi dari CORE.";

  private final EdgeUserRepository userRepository;
  private final EdgeFaceEmbeddingRepository faceRepository;
  private final PasswordEncoder passwordEncoder;
  private final ObjectMapper objectMapper;
  private final EdgeSessionInvalidator sessionInvalidator;

  public EdgeAuthService(
      EdgeUserRepository userRepository,
      EdgeFaceEmbeddingRepository faceRepository,
      PasswordEncoder passwordEncoder,
      ObjectMapper objectMapper,
      EdgeSessionInvalidator sessionInvalidator) {
    this.userRepository = userRepository;
    this.faceRepository = faceRepository;
    this.passwordEncoder = passwordEncoder;
    this.objectMapper = objectMapper;
    this.sessionInvalidator = sessionInvalidator;
  }

  public EdgeSessionResponse login(EdgeLoginRequest request, HttpServletRequest httpRequest) {
    String username = request.username() == null ? "" : request.username().trim();
    String password = request.password() == null ? "" : request.password();
    if (username.isEmpty() || password.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username dan password wajib diisi.");
    }

    EdgeUser user =
        userRepository
            .findByUsernameIgnoreCase(username)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, MSG_NOT_PUSHED));

    if (!user.isEdgeAccess()) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_KILL_SWITCH);
    }
    if (!user.isAccountActive()) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_INACTIVE);
    }
    if (!passwordEncoder.matches(password, user.getPasswordHash())) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, MSG_BAD_CREDENTIALS);
    }

    sessionInvalidator.clearRevocation(user.getCoreUserId());
    List<String> menus = parseMenus(user.getEdgeMenuCodes());

    HttpSession session = httpRequest.getSession(true);
    session.setAttribute(SESSION_CORE_USER_ID, user.getCoreUserId());
    session.setAttribute(SESSION_USERNAME, user.getUsername());
    session.setAttribute(SESSION_FULL_NAME, user.getFullName());
    session.setAttribute(SESSION_MENUS, menus);
    // Login baru: wajib face gate lagi di sesi buka app ini
    session.removeAttribute(EdgeFaceService.SESSION_FACE_OK_DATE);

    return toResponse(user, menus, httpRequest, "Login berhasil.");
  }

  public EdgeSessionResponse currentSession(HttpServletRequest httpRequest) {
    HttpSession session = httpRequest.getSession(false);
    if (session == null) {
      return EdgeSessionResponse.anonymous("Belum login ke Edge.");
    }
    Long coreUserId = (Long) session.getAttribute(SESSION_CORE_USER_ID);
    if (coreUserId == null) {
      return EdgeSessionResponse.anonymous("Belum login ke Edge.");
    }
    if (sessionInvalidator.isRevoked(coreUserId)) {
      session.invalidate();
      return EdgeSessionResponse.anonymous(MSG_KILL_SWITCH);
    }

    EdgeUser user = userRepository.findById(coreUserId).orElse(null);
    if (user == null || !user.isEdgeAccess() || !user.isAccountActive()) {
      session.invalidate();
      String msg =
          user != null && !user.isEdgeAccess()
              ? MSG_KILL_SWITCH
              : (user != null ? MSG_INACTIVE : "Sesi tidak valid.");
      return EdgeSessionResponse.anonymous(msg);
    }

    @SuppressWarnings("unchecked")
    List<String> menus = (List<String>) session.getAttribute(SESSION_MENUS);
    if (menus == null) {
      menus = parseMenus(user.getEdgeMenuCodes());
      session.setAttribute(SESSION_MENUS, menus);
    }
    // Midnight WIB: hapus face OK
    Object faceDate = session.getAttribute(EdgeFaceService.SESSION_FACE_OK_DATE);
    if (faceDate != null
        && !EdgeFaceService.todayWib().toString().equals(String.valueOf(faceDate))) {
      session.removeAttribute(EdgeFaceService.SESSION_FACE_OK_DATE);
    }

    return toResponse(user, menus, httpRequest, "Sesi Edge aktif.");
  }

  public void logout(HttpServletRequest httpRequest) {
    HttpSession session = httpRequest.getSession(false);
    if (session != null) {
      session.invalidate();
    }
  }

  private EdgeSessionResponse toResponse(
      EdgeUser user, List<String> menus, HttpServletRequest request, String message) {
    boolean enrolled =
        faceRepository
            .findById(user.getCoreUserId())
            .filter(row -> row.getFaceResetToken() >= user.getFaceResetToken())
            .isPresent();
    HttpSession session = request.getSession(false);
    boolean verified =
        session != null
            && EdgeFaceService.todayWib()
                .toString()
                .equals(String.valueOf(session.getAttribute(EdgeFaceService.SESSION_FACE_OK_DATE)));
    return new EdgeSessionResponse(
        true,
        user.getCoreUserId(),
        user.getUsername(),
        user.getFullName(),
        menus,
        enrolled,
        verified,
        message);
  }

  private List<String> parseMenus(String json) {
    try {
      return objectMapper.readValue(json, new TypeReference<List<String>>() {});
    } catch (Exception ex) {
      return List.of();
    }
  }
}
