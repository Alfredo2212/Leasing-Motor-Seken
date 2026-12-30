package com.motokredit.access.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.MenuLabels;
import com.motokredit.access.domain.UserMenu;
import com.motokredit.access.repo.UserMenuRepository;
import com.motokredit.addon.AddonModuleCheck;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.EdgeLicenseCheck;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MenuAccessService {

  private final UserMenuRepository userMenuRepository;
  private final EdgeLicenseCheck edgeLicenseCheck;
  private final AddonModuleCheck addonModuleCheck;

  public MenuAccessService(
      UserMenuRepository userMenuRepository, EdgeLicenseCheck edgeLicenseCheck) {
    this(userMenuRepository, edgeLicenseCheck, AddonModuleCheck.NONE);
  }

  @Autowired
  public MenuAccessService(
      UserMenuRepository userMenuRepository,
      EdgeLicenseCheck edgeLicenseCheck,
      AddonModuleCheck addonModuleCheck) {
    this.userMenuRepository = userMenuRepository;
    this.edgeLicenseCheck = edgeLicenseCheck;
    this.addonModuleCheck = addonModuleCheck;
  }

  /** False hanya untuk menu add-on yang modulnya mati. */
  public boolean isAddonMenuAvailable(String menuCode) {
    String module = MenuCodes.addonModuleOf(menuCode);
    return module == null || addonModuleCheck.isActive(module);
  }

  public boolean hasMenu(UserAccount user, String menuCode) {
    if (user == null || menuCode == null) {
      return false;
    }
    if (MenuCodes.DASHBOARD.equals(menuCode)) {
      return true;
    }
    if (MenuCodes.requiresEdgeLicense(menuCode) && !edgeLicenseCheck.isEdgeLicensed()) {
      return false;
    }
    if (!isAddonMenuAvailable(menuCode)) {
      return false;
    }
    if (user.isSa()) {
      return MenuCodes.isAssignable(menuCode)
          || MenuCodes.isSaOnly(menuCode)
          || MenuCodes.DASHBOARD.equals(menuCode);
    }
    // Legacy OTORISASI → akses penuh ke tiga menu baru
    if (isOtorisasiFamily(menuCode)
        && userMenuRepository.existsByUserIdAndMenuCode(user.getId(), MenuCodes.OTORISASI)) {
      return true;
    }
    // Pending otomatis jika punya Inbox atau Outbox
    if (MenuCodes.OTORISASI_PENDING.equals(menuCode)
        && (userMenuRepository.existsByUserIdAndMenuCode(user.getId(), MenuCodes.OTORISASI_INBOX)
            || userMenuRepository.existsByUserIdAndMenuCode(
                user.getId(), MenuCodes.OTORISASI_OUTBOX))) {
      return true;
    }
    return userMenuRepository.existsByUserIdAndMenuCode(user.getId(), menuCode);
  }

  public void requireMenu(UserAccount user, String menuCode) {
    if (MenuCodes.requiresEdgeLicense(menuCode) && !edgeLicenseCheck.isEdgeLicensed()) {
      throw new ApiException(HttpStatus.FORBIDDEN, EdgeFeatureGate.MESSAGE_NOT_LICENSED);
    }
    String addonModule = MenuCodes.addonModuleOf(menuCode);
    if (addonModule != null) {
      addonModuleCheck.requireModule(addonModule);
    }
    if (!hasMenu(user, menuCode)) {
      throw new ApiException(HttpStatus.FORBIDDEN,
          "Anda tidak memiliki akses menu " + MenuLabels.labelOf(menuCode));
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
    String labels =
        Arrays.stream(menuCodes)
            .map(MenuLabels::labelOf)
            .reduce((a, b) -> a + " / " + b)
            .orElse("");
    throw new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses menu " + labels);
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
    LinkedHashSet<String> codes = new LinkedHashSet<>();
    if (user.isSa()) {
      codes.addAll(MenuCodes.ASSIGNABLE);
      codes.addAll(MenuCodes.SA_ONLY);
    } else {
      for (UserMenu row : userMenuRepository.findByUserId(user.getId())) {
        String code = row.getMenuCode();
        if (MenuCodes.isEdgeAssignable(code)) {
          continue; // Menu Edge bukan shell CORE
        }
        if (MenuCodes.OTORISASI.equals(code)) {
          codes.add(MenuCodes.OTORISASI_PENDING);
          codes.add(MenuCodes.OTORISASI_INBOX);
          codes.add(MenuCodes.OTORISASI_OUTBOX);
          continue;
        }
        codes.add(code);
      }
      // Inbox/Outbox ⇒ Pending ikut (meski belum tersimpan di DB)
      if (codes.contains(MenuCodes.OTORISASI_INBOX)
          || codes.contains(MenuCodes.OTORISASI_OUTBOX)) {
        codes.add(MenuCodes.OTORISASI_PENDING);
      }
    }
    if (!edgeLicenseCheck.isEdgeLicensed()) {
      codes.removeAll(MenuCodes.EDGE_LICENSED_MENUS_SET);
    }
    codes.removeIf(code -> !isAddonMenuAvailable(code));
    return codes.stream().sorted().toList();
  }

  /** Grant Menu Edge (EDGE_*) — default kosong / OFF. */
  @Transactional(readOnly = true)
  public List<String> resolveEdgeMenus(UserAccount user) {
    if (user == null) {
      return List.of();
    }
    return userMenuRepository.findByUserId(user.getId()).stream()
        .map(UserMenu::getMenuCode)
        .filter(MenuCodes::isEdgeAssignable)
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
        if (MenuCodes.isEdgeAssignable(normalized)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Kode Menu Edge harus lewat endpoint Menu Edge: " + normalized);
        }
        // Legacy → expand
        if (MenuCodes.OTORISASI.equals(normalized)) {
          unique.add(MenuCodes.OTORISASI_PENDING);
          unique.add(MenuCodes.OTORISASI_INBOX);
          unique.add(MenuCodes.OTORISASI_OUTBOX);
          continue;
        }
        if (!MenuCodes.isAssignable(normalized)) {
          throw new ApiException(HttpStatus.BAD_REQUEST,
              "Kode menu tidak dikenal: " + normalized);
        }
        unique.add(normalized);
      }
    }

    // Aturan: Inbox atau Outbox ⇒ Pending wajib
    if (unique.contains(MenuCodes.OTORISASI_INBOX)
        || unique.contains(MenuCodes.OTORISASI_OUTBOX)) {
      unique.add(MenuCodes.OTORISASI_PENDING);
    } else {
      // Pending tanpa Inbox/Outbox tidak berguna — buang
      unique.remove(MenuCodes.OTORISASI_PENDING);
    }

    // Menu add-on yang modulnya mati: tolak pemberian baru, pertahankan pemberian lama.
    for (String code : MenuCodes.ADDON_MENUS.keySet()) {
      if (isAddonMenuAvailable(code)) {
        continue;
      }
      if (userMenuRepository.existsByUserIdAndMenuCode(userId, code)) {
        unique.add(code);
      } else if (unique.contains(code)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Kode menu tidak dikenal: " + code);
      }
    }

    List<String> preservedEdge = resolveEdgeMenuCodesRaw(userId);
    userMenuRepository.deleteByUserId(userId);
    userMenuRepository.flush();
    List<UserMenu> rows = new ArrayList<>();
    for (String code : unique) {
      rows.add(new UserMenu(userId, code));
    }
    for (String code : preservedEdge) {
      rows.add(new UserMenu(userId, code));
    }
    userMenuRepository.saveAll(rows);
    return List.copyOf(unique);
  }

  @Transactional
  public List<String> replaceEdgeMenus(Long userId, List<String> menuCodes) {
    Set<String> unique = new LinkedHashSet<>();
    if (menuCodes != null) {
      for (String code : menuCodes) {
        if (code == null || code.isBlank()) {
          continue;
        }
        String normalized = code.trim();
        if (!MenuCodes.isEdgeAssignable(normalized)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Kode Menu Edge tidak dikenal: " + normalized);
        }
        unique.add(normalized);
      }
    }

    List<String> preservedCore = resolveCoreMenuCodesRaw(userId);
    userMenuRepository.deleteByUserId(userId);
    userMenuRepository.flush();
    List<UserMenu> rows = new ArrayList<>();
    for (String code : preservedCore) {
      rows.add(new UserMenu(userId, code));
    }
    for (String code : unique) {
      rows.add(new UserMenu(userId, code));
    }
    userMenuRepository.saveAll(rows);
    return unique.stream().sorted().toList();
  }

  private List<String> resolveEdgeMenuCodesRaw(Long userId) {
    return userMenuRepository.findByUserId(userId).stream()
        .map(UserMenu::getMenuCode)
        .filter(MenuCodes::isEdgeAssignable)
        .toList();
  }

  private List<String> resolveCoreMenuCodesRaw(Long userId) {
    return userMenuRepository.findByUserId(userId).stream()
        .map(UserMenu::getMenuCode)
        .filter(code -> !MenuCodes.isEdgeAssignable(code))
        .toList();
  }

  private static boolean isOtorisasiFamily(String menuCode) {
    return MenuCodes.OTORISASI_PENDING.equals(menuCode)
        || MenuCodes.OTORISASI_INBOX.equals(menuCode)
        || MenuCodes.OTORISASI_OUTBOX.equals(menuCode)
        || MenuCodes.OTORISASI.equals(menuCode);
  }
}
