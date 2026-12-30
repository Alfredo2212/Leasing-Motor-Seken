package com.motokredit.addon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.MenuLabels;
import com.motokredit.access.domain.UserMenu;
import com.motokredit.access.repo.UserMenuRepository;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.access.web.UserAdminController;
import com.motokredit.access.web.dto.MenuCatalogItem;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.license.LicensePhase;
import com.motokredit.license.service.LicenseService;
import com.motokredit.license.web.PublicLicenseController;
import com.motokredit.license.web.dto.LicenseStatusResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class AddonMenuAccessTest {

  private static final String MENU = MenuCodes.PENGAJUAN_SURAT_PK;
  private static final AddonModuleCheck MATI = AddonModuleCheck.NONE;
  private static final AddonModuleCheck HIDUP = AddonModules.SURAT_PK::equals;

  private UserMenuRepository repo;
  private UserAccount sa;
  private UserAccount user;

  @BeforeEach
  void setUp() {
    repo = mock(UserMenuRepository.class);
    sa = akun(1L, true);
    user = akun(2L, false);
    when(repo.findByUserId(2L))
        .thenReturn(List.of(new UserMenu(2L, MENU), new UserMenu(2L, MenuCodes.KREDIT)));
    when(repo.existsByUserIdAndMenuCode(2L, MENU)).thenReturn(true);
    when(repo.existsByUserIdAndMenuCode(2L, MenuCodes.KREDIT)).thenReturn(true);
  }

  @Test
  void saklarDevDefaultMatiDanDiabaikanDiJar() {
    assertTrue(new DevAddonModuleCheck("").activeModules().isEmpty());
    assertTrue(new DevAddonModuleCheck(null).activeModules().isEmpty());
    assertEquals(
        List.of(AddonModules.SURAT_PK),
        new DevAddonModuleCheck(" surat_pk , TIDAK_ADA").activeModules());
    assertFalse(new DevAddonModuleCheck("TIDAK_ADA").isActive("TIDAK_ADA"));
    assertFalse(new DevAddonModuleCheck("SURAT_PK", false).isActive(AddonModules.SURAT_PK));
  }

  @Test
  void saatMatiMenuDitolakTermasukSuperadmin() {
    MenuAccessService akses = akses(MATI);
    for (UserAccount akun : List.of(sa, user)) {
      assertFalse(akses.hasMenu(akun, MENU));
      assertFalse(akses.resolveMenus(akun).contains(MENU));
      ApiException ex = assertThrows(ApiException.class, () -> akses.requireMenu(akun, MENU));
      assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
      assertEquals(AddonModuleCheck.MESSAGE_NOT_ACTIVE, ex.getMessage());
      assertThrows(ApiException.class, () -> akses.requireAnyMenu(akun, MENU));
    }
    assertFalse(katalog(akses).contains(MENU));
  }

  @Test
  void saatHidupMenuMengikutiHakAkses() {
    MenuAccessService akses = akses(HIDUP);
    UserAccount lain = akun(3L, false);
    when(repo.findByUserId(3L)).thenReturn(List.of());
    when(repo.existsByUserIdAndMenuCode(eq(3L), anyString())).thenReturn(false);

    akses.requireMenu(sa, MENU);
    akses.requireMenu(user, MENU);
    assertTrue(akses.resolveMenus(sa).contains(MENU));
    assertTrue(akses.resolveMenus(user).contains(MENU));
    assertFalse(akses.hasMenu(lain, MENU));
    assertFalse(akses.resolveMenus(lain).contains(MENU));
    assertThrows(ApiException.class, () -> akses.requireMenu(lain, MENU));
    assertTrue(katalog(akses).contains(MENU));
    assertEquals("Pengajuan Kredit / Surat PK", MenuLabels.labelOf(MENU));
  }

  @Test
  void menuLainTidakBerubah() {
    for (boolean edge : List.of(false, true)) {
      MenuAccessService mati = new MenuAccessService(repo, () -> edge, MATI);
      MenuAccessService hidup = new MenuAccessService(repo, () -> edge, HIDUP);
      for (UserAccount akun : List.of(sa, user)) {
        assertEquals(mati.resolveMenus(akun), tanpaSuratPk(hidup.resolveMenus(akun)));
        for (String code : tanpaSuratPk(MenuCodes.ASSIGNABLE)) {
          assertEquals(mati.hasMenu(akun, code), hidup.hasMenu(akun, code), code);
        }
      }
      assertEquals(katalog(mati), tanpaSuratPk(katalog(hidup)));
    }
  }

  @Test
  void saatMatiPemberianBaruDitolakDanPemberianLamaDipertahankan() {
    MenuAccessService akses = akses(MATI);
    assertThrows(ApiException.class, () -> akses.replaceMenus(3L, List.of(MENU)));
    verify(repo, never()).saveAll(anyList());
    assertTrue(akses.replaceMenus(2L, List.of(MenuCodes.KREDIT)).contains(MENU));
    assertFalse(akses(HIDUP).replaceMenus(2L, List.of(MenuCodes.KREDIT)).contains(MENU));
  }

  @Test
  void statusModulIkutDiStatusLisensi() {
    LicenseService license = mock(LicenseService.class);
    when(license.status())
        .thenReturn(LicenseStatusResponse.of(LicensePhase.UNLOCKED, "ABC", true));
    LicenseStatusResponse status =
        new PublicLicenseController(license, HIDUP).status().getBody();
    assertEquals(List.of(AddonModules.SURAT_PK), status.activeModules());
    assertTrue(status.edgeLicensed());
    assertEquals("ABC", status.requestCode());
  }

  private MenuAccessService akses(AddonModuleCheck check) {
    return new MenuAccessService(repo, () -> false, check);
  }

  private List<String> katalog(MenuAccessService akses) {
    AppUserDetails principal = mock(AppUserDetails.class);
    when(principal.getUser()).thenReturn(sa);
    List<MenuCatalogItem> items =
        new UserAdminController(null, akses, null, null).catalog(principal).getBody();
    return items.stream().map(MenuCatalogItem::code).toList();
  }

  private static List<String> tanpaSuratPk(List<String> codes) {
    return codes.stream().filter(c -> !MENU.equals(c)).toList();
  }

  private static UserAccount akun(long id, boolean sa) {
    UserAccount akun = new UserAccount();
    ReflectionTestUtils.setField(akun, "id", id);
    akun.setSa(sa);
    return akun;
  }
}
