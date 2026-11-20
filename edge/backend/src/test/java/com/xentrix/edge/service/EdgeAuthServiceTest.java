package com.xentrix.edge.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.domain.EdgeUser;
import com.xentrix.edge.repo.EdgeFaceEmbeddingRepository;
import com.xentrix.edge.repo.EdgeUserRepository;
import com.xentrix.edge.web.dto.EdgeLoginRequest;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class EdgeAuthServiceTest {

  private EdgeUserRepository userRepository;
  private EdgeFaceEmbeddingRepository faceRepository;
  private EdgeAuthService authService;
  private PasswordEncoder encoder;

  @BeforeEach
  void setUp() {
    userRepository = mock(EdgeUserRepository.class);
    faceRepository = mock(EdgeFaceEmbeddingRepository.class);
    encoder = new BCryptPasswordEncoder();
    authService =
        new EdgeAuthService(
            userRepository,
            faceRepository,
            encoder,
            new ObjectMapper(),
            new EdgeSessionInvalidator());
  }

  @Test
  void killSwitchRejectsLogin() {
    EdgeUser user = new EdgeUser();
    user.setCoreUserId(1L);
    user.setUsername("petugas");
    user.setPasswordHash(encoder.encode("secret"));
    user.setFullName("Petugas");
    user.setEdgeAccess(false);
    user.setAccountActive(true);
    user.setEdgeMenuCodes("[\"EDGE_ABSENSI\"]");
    when(userRepository.findByUsernameIgnoreCase(anyString())).thenReturn(Optional.of(user));

    ResponseStatusException ex =
        assertThrows(
            ResponseStatusException.class,
            () ->
                authService.login(
                    new EdgeLoginRequest("petugas", "secret"), new MockHttpServletRequest()));
    assertEquals(EdgeAuthService.MSG_KILL_SWITCH, ex.getReason());
  }

  @Test
  void loginOkWhenAccessOn() {
    EdgeUser user = new EdgeUser();
    user.setCoreUserId(2L);
    user.setUsername("petugas");
    user.setPasswordHash(encoder.encode("secret"));
    user.setFullName("Petugas");
    user.setEdgeAccess(true);
    user.setAccountActive(true);
    user.setEdgeMenuCodes("[\"EDGE_ABSENSI\",\"EDGE_BAP\"]");
    when(userRepository.findByUsernameIgnoreCase(anyString())).thenReturn(Optional.of(user));
    when(faceRepository.findById(2L)).thenReturn(Optional.empty());

    var session =
        authService.login(new EdgeLoginRequest("petugas", "secret"), new MockHttpServletRequest());
    assertEquals(true, session.authenticated());
    assertEquals(2, session.edgeMenuCodes().size());
    assertEquals(false, session.faceVerifiedToday());
  }
}
