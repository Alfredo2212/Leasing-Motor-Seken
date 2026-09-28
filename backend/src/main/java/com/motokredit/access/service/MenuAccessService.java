package com.motokredit.access.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.domain.UserMenu;
import com.motokredit.access.repo.UserMenuRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MenuAccessService {

  private final UserMenuRepository userMenuRepository;

  public MenuAccessService(UserMenuRepository userMenuRepository) {
    this.userMenuRepository = userMenuRepository;
  }

  public boolean hasMenu(UserAccount user, String menuCode) {
    if (user == null || menuCode == null) {
      return false;
    }
    if (MenuCodes.DASHBOARD.equals(menuCode)) {
      return true;
    }
    if (user.isSa()) {
      return MenuCodes.isAssignable(menuCode) || MenuCodes.DASHBOARD.equals(menuCode);
    }
    return userMenuRepository.existsByUserIdAndMenuCode(user.getId(), menuCode);
  }

  public void requireMenu(UserAccount user, String menuCode) {
    if (!hasMenu(user, menuCode)) {
      throw new ApiException(HttpStatus.FORBIDDEN,
          "Anda tidak memiliki akses menu " + menuCode);
    }
  }

  /** Izinkan jika user punya salah satu menu (SA tetap lolos via hasMenu). */
  public void requireAnyMenu(UserAccount user, String... menuCodes) {
    if (user == null || menuCodes == null || menuCodes.length == 0) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses menu");
    }
    for (String code : menuCodes) {
      if (hasMenu(user, code)) {
        return;
      }
    }
    throw new ApiException(HttpStatus.FORBIDDEN,
        "Anda tidak memiliki akses menu " + String.join(" / ", menuCodes));
  }

  /** Hanya SA atau pemegang SETTING_USER yang boleh kelola user/menu/HAK/limit. */
  public void requireUserAdmin(UserAccount actor) {
    if (actor == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir");
    }
    if (actor.isSa() || hasMenu(actor, MenuCodes.SETTING_USER)) {
      return;
    }
    throw new ApiException(HttpStatus.FORBIDDEN,
        "Anda tidak memiliki akses untuk mengelola user");
  }

  @Transactional(readOnly = true)
  public List<String> resolveMenus(UserAccount user) {
    if (user == null) {
      return List.of();
    }
    if (user.isSa()) {
      return List.copyOf(MenuCodes.ASSIGNABLE);
    }
    return userMenuRepository.findByUserId(user.getId()).stream()
        .map(UserMenu::getMenuCode)
        .sorted()
        .toList();
  }

  @Transactional
  public List<String> replaceMenus(Long userId, List<String> menuCodes) {
    Set<String> unique = new LinkedHashSet<>();
    if (menuCodes != null) {
      for (String code : menuCodes) {
        if (code == null || code.isBlank()) {
          continue;
        }
        String normalized = code.trim();
        if (MenuCodes.DASHBOARD.equals(normalized)) {
          continue;
        }
        if (!MenuCodes.isAssignable(normalized)) {
          throw new ApiException(HttpStatus.BAD_REQUEST,
              "Kode menu tidak dikenal: " + normalized);
        }
        unique.add(normalized);
      }
    }

    userMenuRepository.deleteByUserId(userId);
    userMenuRepository.flush();
    List<UserMenu> rows = new ArrayList<>();
    for (String code : unique) {
      rows.add(new UserMenu(userId, code));
    }
    userMenuRepository.saveAll(rows);
    return List.copyOf(unique);
  }
}
