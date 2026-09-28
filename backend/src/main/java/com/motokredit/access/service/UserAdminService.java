package com.motokredit.access.service;

import com.motokredit.access.web.dto.CreateUserRequest;
import com.motokredit.access.web.dto.UpdateUserRequest;
import com.motokredit.access.web.dto.UserDetailResponse;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAdminService {

  private final UserAccountRepository userAccountRepository;
  private final MenuAccessService menuAccessService;
  private final HakLimitService hakLimitService;
  private final PasswordEncoder passwordEncoder;

  public UserAdminService(
      UserAccountRepository userAccountRepository,
      MenuAccessService menuAccessService,
      HakLimitService hakLimitService,
      PasswordEncoder passwordEncoder) {
    this.userAccountRepository = userAccountRepository;
    this.menuAccessService = menuAccessService;
    this.hakLimitService = hakLimitService;
    this.passwordEncoder = passwordEncoder;
  }

  @Transactional(readOnly = true)
  public List<UserDetailResponse> listUsers() {
    return userAccountRepository.findAll().stream()
        .map(this::toDetail)
        .toList();
  }

  @Transactional(readOnly = true)
  public UserDetailResponse getUser(Long id) {
    return toDetail(findUser(id));
  }

  @Transactional
  public UserDetailResponse createUser(CreateUserRequest request) {
    String username = request.username().trim();
    if (userAccountRepository.findByUsername(username).isPresent()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Username sudah dipakai");
    }

    UserAccount user = new UserAccount();
    user.setUsername(username);
    user.setFullName(request.fullName().trim());
    user.setPasswordHash(passwordEncoder.encode(request.password()));
    user.setActive(request.active() == null || request.active());
    user.setSa(false);

    UserAccount saved = userAccountRepository.save(user);
    if (request.menuCodes() != null && !request.menuCodes().isEmpty()) {
      menuAccessService.replaceMenus(saved.getId(), request.menuCodes());
    }
    // Pastikan row limits ada (nilai null = kosong)
    hakLimitService.upsertLimits(saved.getId(), null, null);
    return toDetail(saved);
  }

  @Transactional
  public UserDetailResponse updateUser(Long id, UpdateUserRequest request) {
    UserAccount user = findUser(id);

    // Phase 1.3.3 — SA tidak boleh dinonaktifkan
    if (user.isSa() && Boolean.FALSE.equals(request.active())) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "User Security Administrator tidak boleh dinonaktifkan");
    }

    String username = request.username().trim();
    userAccountRepository.findByUsername(username).ifPresent(existing -> {
      if (!existing.getId().equals(id)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Username sudah dipakai");
      }
    });

    user.setUsername(username);
    user.setFullName(request.fullName().trim());
    user.setActive(Boolean.TRUE.equals(request.active()));
    if (request.password() != null && !request.password().isBlank()) {
      user.setPasswordHash(passwordEncoder.encode(request.password()));
    }
    user.touchUpdatedAt();

    return toDetail(userAccountRepository.save(user));
  }

  @Transactional
  public UserDetailResponse replaceMenus(Long id, List<String> menuCodes) {
    UserAccount user = findUser(id);
    // Phase 1.3.3 — jangan cabut semua menu SA secara tidak sengaja
    if (user.isSa() && (menuCodes == null || menuCodes.isEmpty())) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "Menu Security Administrator tidak boleh dikosongkan");
    }
    menuAccessService.replaceMenus(user.getId(), menuCodes);
    return toDetail(user);
  }

  @Transactional
  public UserDetailResponse replaceHak(Long id, List<String> hakCodes) {
    UserAccount user = findUser(id);
    if (user.isSa() && (hakCodes == null || hakCodes.isEmpty())) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "HAK OTORISASI Security Administrator tidak boleh dikosongkan");
    }
    hakLimitService.replaceHak(user.getId(), hakCodes);
    return toDetail(user);
  }

  @Transactional
  public UserDetailResponse updateLimits(Long id, UserLimitsDto limits) {
    UserAccount user = findUser(id);
    hakLimitService.upsertLimits(
        user.getId(),
        limits == null ? null : limits.limitTeller(),
        limits == null ? null : limits.limitReversal());
    return toDetail(user);
  }

  public UserDetailResponse toDetail(UserAccount user) {
    return new UserDetailResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        user.isSa(),
        user.isActive(),
        menuAccessService.resolveMenus(user),
        hakLimitService.resolveHak(user),
        hakLimitService.resolveLimits(user.getId()));
  }

  private UserAccount findUser(Long id) {
    return userAccountRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan"));
  }
}
