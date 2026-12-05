package com.motokredit.access.service;

import com.motokredit.access.web.dto.CreateUserRequest;
import com.motokredit.access.web.dto.UpdateUserRequest;
import com.motokredit.access.web.dto.UserDetailResponse;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.auth.audit.SecurityAuditEventTypes;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordCredentialService;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.session.UserSessionTracker;
import com.motokredit.auth.web.dto.UpdateOwnProfileRequest;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.sync.EdgeUserPushNotifier;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserAdminService {

  private final UserAccountRepository userAccountRepository;
  private final MenuAccessService menuAccessService;
  private final HakLimitService hakLimitService;
  private final LaporanScopeService laporanScopeService;
  private final PasswordCredentialService passwordCredentialService;
  private final SecurityAuditService securityAuditService;
  private final UserAvatarStorageService avatarStorageService;
  private final UserSessionTracker userSessionTracker;
  private final EdgeUserPushNotifier edgeUserPushTrigger;
  private final MasterCabangService masterCabangService;

  public UserAdminService(
      UserAccountRepository userAccountRepository,
      MenuAccessService menuAccessService,
      HakLimitService hakLimitService,
      LaporanScopeService laporanScopeService,
      PasswordCredentialService passwordCredentialService,
      SecurityAuditService securityAuditService,
      UserAvatarStorageService avatarStorageService,
      UserSessionTracker userSessionTracker,
      EdgeUserPushNotifier edgeUserPushTrigger,
      MasterCabangService masterCabangService) {
    this.userAccountRepository = userAccountRepository;
    this.menuAccessService = menuAccessService;
    this.hakLimitService = hakLimitService;
    this.laporanScopeService = laporanScopeService;
    this.passwordCredentialService = passwordCredentialService;
    this.securityAuditService = securityAuditService;
    this.avatarStorageService = avatarStorageService;
    this.userSessionTracker = userSessionTracker;
    this.edgeUserPushTrigger = edgeUserPushTrigger;
    this.masterCabangService = masterCabangService;
  }

  @Transactional(readOnly = true)
  public List<UserDetailResponse> listUsers(String q, String roleLabel, String accountStatus) {
    String query = normalize(q);
    String role = normalize(roleLabel);
    String status = normalize(accountStatus);

    return userAccountRepository.findAll().stream()
        .filter(user -> matchesQuery(user, query))
        .filter(user -> role == null || role.equalsIgnoreCase(nullSafe(user.getRoleLabel())))
        .filter(user -> status == null || status.equalsIgnoreCase(user.getAccountStatus().name()))
        .sorted(Comparator.comparing(UserAccount::getFullName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(UserAccount::getUsername, String.CASE_INSENSITIVE_ORDER))
        .map(this::toDetail)
        .toList();
  }

  @Transactional(readOnly = true)
  public UserDetailResponse getUser(Long id) {
    return toDetail(findUser(id));
  }

  @Transactional(readOnly = true)
  public String getAvatarPath(Long id) {
    UserAccount user = findUser(id);
    return user.getAvatarPath();
  }

  @Transactional
  public UserDetailResponse createUser(CreateUserRequest request, UserAccount actor) {
    String username = request.username().trim();
    if (userAccountRepository.findByUsername(username).isPresent()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Username sudah dipakai");
    }

    String nik = blankToNull(request.nik());
    if (nik != null) {
      ensureNikUnique(nik, null);
    }

    UserAccount user = new UserAccount();
    user.setUsername(username);
    user.setFullName(request.fullName().trim());
    user.setSa(false);
    user.setAksesEdge(request.aksesEdge() == null || request.aksesEdge());
    user.setHomeBranch(resolveHomeBranchForCreate(request.homeBranch()));
    // Password kustom diabaikan — selalu password sementara = username.
    passwordCredentialService.applyTemporaryUsernamePassword(user);
    applyProfileFields(user, request.nik(), request.email(), request.phone(), request.jabatan(),
        request.departemen(), request.roleLabel(), request.accountStatus(), request.accessStartAt(),
        request.accessEndAt(), request.notes());

    UserAccount saved = userAccountRepository.save(user);
    if (request.menuCodes() != null && !request.menuCodes().isEmpty()) {
      menuAccessService.replaceMenus(saved.getId(), request.menuCodes());
    }
    hakLimitService.upsertLimits(
        saved.getId(),
        new UserLimitsDto(null, null, null, null, null, null, null, null, null, null, null));
    laporanScopeService.onUserCreated(saved);
    securityAuditService.record(
        SecurityAuditEventTypes.USER_CREATED_TEMP_PASSWORD,
        saved,
        actor,
        "Pengguna dibuat dengan password sementara (= username)");
    edgeUserPushTrigger.requestPushSoon();
    return toDetail(saved);
  }

  @Transactional
  public UserDetailResponse updateUser(Long id, UpdateUserRequest request, UserAccount actor) {
    UserAccount user = findUser(id);
    AccountStatus nextStatus = resolveStatus(request.accountStatus(), user);

    if (user.isSa() && nextStatus != AccountStatus.ACTIVE) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "User Security Administrator tidak boleh dinonaktifkan atau dikunci");
    }

    String username = request.username().trim();
    userAccountRepository.findByUsername(username).ifPresent(existing -> {
      if (!existing.getId().equals(id)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Username sudah dipakai");
      }
    });

    String nik = blankToNull(request.nik());
    if (nik != null) {
      ensureNikUnique(nik, id);
    }

    boolean aksesChanged = false;
    if (request.aksesEdge() != null && request.aksesEdge() != user.isAksesEdge()) {
      user.setAksesEdge(request.aksesEdge());
      aksesChanged = true;
    }

    boolean homeChanged = applyHomeBranchOnUpdate(user, request.homeBranch(), actor);

    AccountStatus previousStatus = user.getAccountStatus();
    user.setUsername(username);
    user.setFullName(request.fullName().trim());
    // Password kustom lewat update diabaikan — gunakan Reset Password / Buka Kunci.
    applyProfileFields(user, request.nik(), request.email(), request.phone(), request.jabatan(),
        request.departemen(), request.roleLabel(), request.accountStatus(), request.accessStartAt(),
        request.accessEndAt(), request.notes());
    user.touchUpdatedAt();

    UserAccount saved = userAccountRepository.save(user);
    boolean statusChanged = previousStatus != saved.getAccountStatus();
    if (aksesChanged || statusChanged || homeChanged) {
      edgeUserPushTrigger.requestPushSoon();
    }
    return toDetail(saved);
  }

  @Transactional
  public UserDetailResponse resetPassword(Long id, UserAccount actor) {
    UserAccount user = findUser(id);
    UserDetailResponse detail =
        toDetail(passwordCredentialService.resetToTemporaryPassword(user, actor));
    edgeUserPushTrigger.requestPushSoon();
    return detail;
  }

  @Transactional
  public UserDetailResponse unlockAccount(Long id, UserAccount actor) {
    UserAccount user = findUser(id);
    if (user.getAccountStatus() != AccountStatus.LOCKED) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Akun tidak dalam status terkunci");
    }
    UserDetailResponse detail =
        toDetail(passwordCredentialService.unlockWithTemporaryPassword(user, actor));
    edgeUserPushTrigger.requestPushSoon();
    return detail;
  }

  @Transactional
  public UserDetailResponse updateStatus(Long id, String accountStatus) {
    UserAccount user = findUser(id);
    AccountStatus next = AccountStatus.fromString(accountStatus);

    if (user.isSa() && next != AccountStatus.ACTIVE) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "User Security Administrator tidak boleh dinonaktifkan atau dikunci");
    }
    if (user.getAccountStatus() == AccountStatus.LOCKED && next == AccountStatus.ACTIVE) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "Gunakan aksi Buka Kunci untuk membuka akun terkunci");
    }

    user.setAccountStatus(next);
    user.touchUpdatedAt();
    UserAccount saved = userAccountRepository.save(user);
    if (next == AccountStatus.LOCKED) {
      // Manual lock from admin UI — kick sessions (fail-closed); password package only on auto-lock.
      userSessionTracker.invalidateAllForUser(saved.getId());
    }
    edgeUserPushTrigger.requestPushSoon();
    return toDetail(saved);
  }

  @Transactional
  public UserDetailResponse uploadAvatar(Long id, MultipartFile file) {
    UserAccount user = findUser(id);
    String oldPath = user.getAvatarPath();
    String newPath = avatarStorageService.storeAvatar(user.getId(), file);
    user.setAvatarPath(newPath);
    user.touchUpdatedAt();
    UserAccount saved = userAccountRepository.save(user);
    if (oldPath != null && !oldPath.equals(newPath)) {
      avatarStorageService.deleteAvatarFile(oldPath);
    }
    return toDetail(saved);
  }

  /**
   * Self-service profile update. Does not allow username, SA, menus, hak, limits,
   * accountStatus, roleLabel, or access window changes.
   */
  @Transactional
  public UserAccount updateOwnProfile(Long userId, UpdateOwnProfileRequest request) {
    UserAccount user = findUser(userId);
    String nik = blankToNull(request.nik());
    if (nik != null) {
      ensureNikUnique(nik, userId);
    }
    user.setFullName(request.fullName().trim());
    user.setNik(nik);
    user.setEmail(blankToNull(request.email()));
    user.setPhone(blankToNull(request.phone()));
    user.setJabatan(blankToNull(request.jabatan()));
    user.setDepartemen(blankToNull(request.departemen()));
    user.touchUpdatedAt();
    return userAccountRepository.save(user);
  }

  @Transactional
  public void recordLastLogin(Long userId) {
    userAccountRepository.findById(userId).ifPresent(user -> {
      user.setLastLoginAt(java.time.Instant.now());
      userAccountRepository.save(user);
    });
  }

  @Transactional
  public UserDetailResponse replaceMenus(Long id, List<String> menuCodes) {
    UserAccount user = findUser(id);
    if (user.isSa() && (menuCodes == null || menuCodes.isEmpty())) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "Menu Security Administrator tidak boleh dikosongkan");
    }
    menuAccessService.replaceMenus(user.getId(), menuCodes);
    return toDetail(user);
  }

  @Transactional
  public UserDetailResponse replaceEdgeMenus(Long id, List<String> menuCodes) {
    UserAccount user = findUser(id);
    menuAccessService.replaceEdgeMenus(user.getId(), menuCodes);
    edgeUserPushTrigger.requestPushSoon();
    return toDetail(user);
  }

  /** SA: reset wajah Edge — naikkan token + push segera (enroll ulang di Edge). */
  @Transactional
  public UserDetailResponse resetFace(Long id, UserAccount actor) {
    UserAccount user = findUser(id);
    if (!actor.isSa()) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Hanya Security Administrator yang boleh reset wajah.");
    }
    user.setFaceResetToken(user.getFaceResetToken() + 1L);
    user.touchUpdatedAt();
    UserAccount saved = userAccountRepository.save(user);
    edgeUserPushTrigger.requestPushSoon();
    return toDetail(saved);
  }

  @Transactional
  public UserDetailResponse replaceHak(Long id, java.util.Map<String, List<String>> hakByJenis) {
    UserAccount user = findUser(id);
    if (user.isSa()) {
      boolean any =
          hakByJenis != null
              && hakByJenis.values().stream()
                  .anyMatch(list -> list != null && !list.isEmpty());
      if (!any) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "HAK OTORISASI Security Administrator tidak boleh dikosongkan");
      }
    }
    hakLimitService.replaceHakByCabang(user.getId(), hakByJenis);
    return toDetail(user);
  }

  @Transactional
  public UserDetailResponse updateLimits(
      Long id, java.util.Map<String, UserLimitsDto> limitsByCabang) {
    UserAccount user = findUser(id);
    hakLimitService.upsertLimitsByCabang(user.getId(), limitsByCabang);
    return toDetail(user);
  }

  public UserDetailResponse toDetail(UserAccount user) {
    return new UserDetailResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        user.isSa(),
        user.isActive(),
        user.getAccountStatus().name(),
        user.getNik(),
        user.getEmail(),
        user.getPhone(),
        user.getJabatan(),
        user.getDepartemen(),
        user.getRoleLabel(),
        user.getAccessStartAt(),
        user.getAccessEndAt(),
        user.getLastLoginAt(),
        user.getNotes(),
        user.getAvatarPath() != null && !user.getAvatarPath().isBlank(),
        user.isAksesEdge(),
        user.getHomeBranch(),
        menuAccessService.resolveMenus(user),
        menuAccessService.resolveEdgeMenus(user),
        hakLimitService.resolveHak(user),
        hakLimitService.resolveLimits(user.getId()),
        hakLimitService.resolveHakByCabang(user),
        hakLimitService.resolveLimitsByCabang(user.getId()));
  }

  private String resolveHomeBranchForCreate(String raw) {
    String kode =
        raw == null || raw.isBlank() ? MasterCabangService.KODE_PUSAT : raw.trim();
    return masterCabangService.requireAktifBerNama(kode).getKodeCabang();
  }

  private boolean applyHomeBranchOnUpdate(UserAccount user, String raw, UserAccount actor) {
    if (raw == null || raw.isBlank()) {
      return false;
    }
    String next = raw.trim();
    String current = user.getHomeBranch();
    if (next.equals(current)) {
      return false;
    }
    if (actor == null || !actor.isSa()) {
      throw new ApiException(
          HttpStatus.FORBIDDEN,
          "Hanya Security Administrator yang boleh memindahkan home cabang pengguna.");
    }
    user.setHomeBranch(masterCabangService.requireAktifBerNama(next).getKodeCabang());
    return true;
  }

  private void applyProfileFields(
      UserAccount user,
      String nik,
      String email,
      String phone,
      String jabatan,
      String departemen,
      String roleLabel,
      String accountStatus,
      LocalDate accessStartAt,
      LocalDate accessEndAt,
      String notes) {
    user.setNik(blankToNull(nik));
    user.setEmail(blankToNull(email));
    user.setPhone(blankToNull(phone));
    user.setJabatan(blankToNull(jabatan));
    user.setDepartemen(blankToNull(departemen));
    user.setRoleLabel(blankToNull(roleLabel));
    user.setAccountStatus(resolveStatus(accountStatus, user));
    user.setAccessStartAt(accessStartAt);
    user.setAccessEndAt(accessEndAt);
    user.setNotes(blankToNull(notes));
  }

  private AccountStatus resolveStatus(String accountStatus, UserAccount user) {
    if (user.isSa()) {
      return AccountStatus.ACTIVE;
    }
    if (accountStatus == null || accountStatus.isBlank()) {
      return user.getAccountStatus() == null ? AccountStatus.ACTIVE : user.getAccountStatus();
    }
    return AccountStatus.fromString(accountStatus);
  }

  private void ensureNikUnique(String nik, Long excludeId) {
    userAccountRepository.findByNik(nik).ifPresent(existing -> {
      if (excludeId == null || !existing.getId().equals(excludeId)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "NIK sudah terdaftar");
      }
    });
  }

  private boolean matchesQuery(UserAccount user, String query) {
    if (query == null) {
      return true;
    }
    String q = query.toLowerCase(Locale.ROOT);
    return contains(user.getFullName(), q)
        || contains(user.getUsername(), q)
        || contains(user.getEmail(), q)
        || contains(user.getNik(), q)
        || contains(user.getPhone(), q)
        || contains(user.getRoleLabel(), q);
  }

  private static boolean contains(String value, String q) {
    return value != null && value.toLowerCase(Locale.ROOT).contains(q);
  }

  private static String blankToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private static String normalize(String value) {
    String trimmed = blankToNull(value);
    if (trimmed == null) {
      return null;
    }
    if ("ALL".equalsIgnoreCase(trimmed) || "SEMUA".equalsIgnoreCase(trimmed)) {
      return null;
    }
    return trimmed;
  }

  private static String nullSafe(String value) {
    return value == null ? "" : value;
  }

  private UserAccount findUser(Long id) {
    return userAccountRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan"));
  }
}
