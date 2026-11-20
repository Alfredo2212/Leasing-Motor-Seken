package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.access.service.UserAdminService;
import com.motokredit.access.service.UserAvatarStorageService;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.LoginIpThrottle;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.password.PasswordCredentialService;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.security.LicenseLockFilter;
import com.motokredit.auth.security.SecuritySettingService;
import com.motokredit.auth.session.UserSessionTracker;
import com.motokredit.auth.web.AuthController;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.license.service.LicenseService;
import com.motokredit.license.web.PublicLicenseController;
import com.motokredit.license.web.dto.LicenseLockedResponse;
import com.motokredit.license.web.dto.LicenseStatusResponse;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class LicenseLockMvcTest {

  private static final String LOCKED_MESSAGE = LicenseLockedResponse.MESSAGE;
  private static final String REQUEST_CODE = "AAAAA-BBBBB-CCCCC-DDDDD-EEEEE";

  @Mock private AuthenticationManager authenticationManager;
  @Mock private SecurityContextRepository securityContextRepository;
  @Mock private MenuAccessService menuAccessService;
  @Mock private HakLimitService hakLimitService;
  @Mock private UserAdminService userAdminService;
  @Mock private UserAvatarStorageService avatarStorageService;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private PasswordCredentialService passwordCredentialService;
  @Mock private PasswordAuthGuard passwordAuthGuard;
  @Mock private SecurityAuditService securityAuditService;
  @Mock private LoginIpThrottle loginIpThrottle;
  @Mock private UserSessionTracker userSessionTracker;
  @Mock private SecuritySettingService securitySettingService;
  @Mock private LicenseService licenseService;

  private final AtomicReference<LicensePhase> phase = new AtomicReference<>(LicensePhase.LOCKED);
  private Authentication authentication;
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    phase.set(LicensePhase.LOCKED);
    UserAccount user = new UserAccount();
    ReflectionTestUtils.setField(user, "id", 1L);
    user.setUsername("admin");
    user.setPasswordHash("hash");
    user.setFullName("Admin");
    user.setAccountStatus(AccountStatus.ACTIVE);
    user.setHomeBranch("001");
    AppUserDetails principal = new AppUserDetails(user);
    authentication =
        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

    lenient()
        .when(licenseService.status())
        .thenAnswer(invocation -> LicenseStatusResponse.of(phase.get(), REQUEST_CODE, false));
    lenient()
        .when(licenseService.unlock(anyString()))
        .thenAnswer(
            invocation -> {
              phase.set(LicensePhase.UNLOCKED);
              return LicenseStatusResponse.of(LicensePhase.UNLOCKED, REQUEST_CODE, false);
            });
    lenient().when(userAccountRepository.findById(1L)).thenReturn(Optional.of(user));
    lenient().when(authenticationManager.authenticate(any())).thenReturn(authentication);

    MasterCabangService masterCabangService =
        new MasterCabangService(null) {
          @Override
          public void assertHomeBranchAllowsLogin(String homeBranch) {
            // no-op untuk tes gate lisensi
          }
        };
    AuthController authController =
        new AuthController(
            authenticationManager,
            securityContextRepository,
            menuAccessService,
            hakLimitService,
            userAdminService,
            avatarStorageService,
            userAccountRepository,
            passwordCredentialService,
            passwordAuthGuard,
            securityAuditService,
            loginIpThrottle,
            userSessionTracker,
            securitySettingService,
            licenseService,
            masterCabangService);
    LicenseLockFilter filter = new LicenseLockFilter(licenseService, new ObjectMapper());
    mockMvc =
        MockMvcBuilders.standaloneSetup(authController, new PublicLicenseController(licenseService))
            .addFilters(filter)
            .build();
  }

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void loginIsForbiddenWhenLockedAndDoesNotTouchPassword() throws Exception {
    mockMvc
        .perform(loginRequest())
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value(LicenseLockedResponse.CODE))
        .andExpect(jsonPath("$.message").value(LOCKED_MESSAGE));

    verifyNoInteractions(
        authenticationManager, passwordAuthGuard, securityAuditService, loginIpThrottle);
    verify(licenseService, never()).stampFirstLogin();
  }

  @Test
  void loginSucceedsDuringTrial() throws Exception {
    phase.set(LicensePhase.TRIAL);

    mockMvc
        .perform(loginRequest())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Login berhasil"));

    verify(authenticationManager).authenticate(any());
    verify(licenseService).stampFirstLogin();
  }

  @Test
  void loginSucceedsWhenUnlocked() throws Exception {
    phase.set(LicensePhase.UNLOCKED);

    mockMvc
        .perform(loginRequest())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Login berhasil"));

    verify(authenticationManager).authenticate(any());
    verify(licenseService).stampFirstLogin();
  }

  @Test
  void unlockThenLoginSucceeds() throws Exception {
    mockMvc.perform(loginRequest()).andExpect(status().isForbidden());
    verify(authenticationManager, never()).authenticate(any());

    mockMvc
        .perform(unlockRequest())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.state").value("UNLOCKED"))
        .andExpect(jsonPath("$.loginBlocked").value(false))
        .andExpect(jsonPath("$.trialDisplay").value(false));

    mockMvc
        .perform(loginRequest())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Login berhasil"));
    verify(authenticationManager).authenticate(any());
    verify(licenseService).stampFirstLogin();
  }

  @Test
  void authenticatedRequestWhileLockedClearsSession() throws Exception {
    MockHttpSession session = new MockHttpSession();
    session.setAttribute("marker", "alive");

    mockMvc
        .perform(get("/api/me").session(session).with(signedIn()))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("LICENSE_LOCKED"))
        .andExpect(jsonPath("$.message").value(LOCKED_MESSAGE));

    assertTrue(session.isInvalid());
    assertNull(SecurityContextHolder.getContext().getAuthentication());
  }

  @Test
  void publicLicenseAndLogoutStayOpenWhileLocked() throws Exception {
    MockHttpSession session = new MockHttpSession();

    mockMvc
        .perform(get("/api/public/license/status").session(session).with(signedIn()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.state").value("LOCKED"))
        .andExpect(jsonPath("$.loginBlocked").value(true))
        .andExpect(jsonPath("$.requestCode").value(REQUEST_CODE));
    assertFalse(session.isInvalid());

    mockMvc
        .perform(unlockRequest().session(session).with(signedIn()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.state").value("UNLOCKED"));
    assertFalse(session.isInvalid());

    phase.set(LicensePhase.LOCKED);
    mockMvc
        .perform(get("/actuator/health").session(session).with(signedIn()))
        .andExpect(status().isNotFound());
    assertFalse(session.isInvalid());

    mockMvc
        .perform(post("/api/auth/logout").session(session).with(signedIn()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Logout berhasil"));
  }

  private RequestPostProcessor signedIn() {
    return request -> {
      SecurityContext context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(authentication);
      SecurityContextHolder.setContext(context);
      return request;
    };
  }

  private static MockHttpServletRequestBuilder loginRequest() {
    return post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"username\":\"admin\",\"password\":\"secret\"}");
  }

  private static MockHttpServletRequestBuilder unlockRequest() {
    return post("/api/public/license/unlock")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"token\":\"license-token-for-test\"}");
  }
}
