package com.motokredit.access.web;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.access.service.UserAdminService;
import com.motokredit.access.web.dto.CreateUserRequest;
import com.motokredit.access.web.dto.MenuCatalogItem;
import com.motokredit.access.web.dto.ReplaceHakRequest;
import com.motokredit.access.web.dto.ReplaceMenusRequest;
import com.motokredit.access.web.dto.UpdateLimitsRequest;
import com.motokredit.access.web.dto.UpdateUserRequest;
import com.motokredit.access.web.dto.UserDetailResponse;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.access.web.dto.UserMutationResponse;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.web.dto.MessageResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class UserAdminController {

  private static final Map<String, String> MENU_LABELS = Map.ofEntries(
      Map.entry(MenuCodes.SETTING_USER, "Setting / Pengguna"),
      Map.entry(MenuCodes.SETTING_MENU, "Setting / Aktifkan Menu"),
      Map.entry(MenuCodes.SETTING_HAK, "Setting / Hak Otorisasi"),
      Map.entry(MenuCodes.SETTING_LIMIT_USER, "Setting / Limit Teller"),
      Map.entry(MenuCodes.SETTING_PENOMORAN, "Setting / Penomoran"),
      Map.entry(MenuCodes.MASTER_AUTO_DEBET, "Master / Pengaturan Auto Debet"),
      Map.entry(MenuCodes.MASTER_JADWAL_KREDIT, "Master / Pengaturan Jadwal Kredit"),
      Map.entry(MenuCodes.MASTER_HARI_LIBUR, "Master / Pengaturan Hari Libur"),
      Map.entry(MenuCodes.MASTER_KOLEKTIBILITAS, "Master / Pengaturan Kolektibilitas"),
      Map.entry(MenuCodes.MASTER_PELUNASAN, "Master / Pengaturan Pelunasan Dipercepat"),
      Map.entry(MenuCodes.MASTER_PRODUK, "Master / Produk"),
      Map.entry(MenuCodes.MASTER_COA, "Master / Chart of Account"),
      Map.entry(MenuCodes.MASTER_TELLER, "Master / COA Teller"),
      Map.entry(MenuCodes.MASTER_KREDIT, "Master / COA Biaya Kredit"),
      Map.entry(MenuCodes.TELLER_SETORAN, "Teller / Setoran"),
      Map.entry(MenuCodes.TELLER_REVERSAL, "Teller / Reversal"),
      Map.entry(MenuCodes.TELLER_PELUNASAN_DIPERCEPAT, "Teller / Pelunasan Dipercepat"),
      Map.entry(MenuCodes.NASABAH, "Proses Pinjam / Nasabah"),
      Map.entry(MenuCodes.KREDIT, "Proses Pinjam / Kredit"),
      Map.entry(MenuCodes.DROPPING, "Proses Pinjam / Dropping"),
      Map.entry(MenuCodes.OTORISASI, "Proses Pinjam / Otorisasi"),
      Map.entry(MenuCodes.AGUNAN, "Proses Pinjam / Agunan"),
      Map.entry(MenuCodes.JADWAL, "Proses Pinjam / Jadwal Angsuran"),
      Map.entry(MenuCodes.PEMBUKUAN_COA, "Pembukuan / COA"),
      Map.entry(MenuCodes.PEMBUKUAN_EOD, "Pembukuan / EOD"),
      Map.entry(MenuCodes.PEMBUKUAN_JURNAL, "Pembukuan / Jurnal"),
      Map.entry(MenuCodes.PEMBUKUAN_GL, "Pembukuan / GL"),
      Map.entry(MenuCodes.COLLECTION_JTO, "Collection / JTO"),
      Map.entry(MenuCodes.COLLECTION_KOLEK, "Collection / Kolek"),
      Map.entry(MenuCodes.LAPORAN, "Segera hadir / Laporan"),
      Map.entry(MenuCodes.NOTIFIKASI, "Segera hadir / Notifikasi"),
      Map.entry(MenuCodes.BANTUAN, "Segera hadir / Bantuan"),
      Map.entry(MenuCodes.LOG_AKTIVITAS, "Segera hadir / Log Aktivitas"));

  private final UserAdminService userAdminService;
  private final MenuAccessService menuAccessService;

  public UserAdminController(UserAdminService userAdminService, MenuAccessService menuAccessService) {
    this.userAdminService = userAdminService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/menus/catalog")
  public ResponseEntity<List<MenuCatalogItem>> catalog(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireUserAdmin(principal.getUser());
    List<MenuCatalogItem> items = MenuCodes.ASSIGNABLE.stream()
        .map(code -> new MenuCatalogItem(code, MENU_LABELS.getOrDefault(code, code)))
        .toList();
    return ResponseEntity.ok(items);
  }

  @GetMapping("/users")
  public ResponseEntity<List<UserDetailResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireUserAdmin(principal.getUser());
    return ResponseEntity.ok(userAdminService.listUsers());
  }

  @PostMapping("/users")
  public ResponseEntity<UserMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateUserRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse created = userAdminService.createUser(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new UserMutationResponse("User berhasil dibuat", created));
  }

  @GetMapping("/users/{id}")
  public ResponseEntity<UserDetailResponse> get(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id) {
    menuAccessService.requireUserAdmin(principal.getUser());
    return ResponseEntity.ok(userAdminService.getUser(id));
  }

  @PutMapping("/users/{id}")
  public ResponseEntity<UserMutationResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateUserRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.updateUser(id, request);
    return ResponseEntity.ok(new UserMutationResponse("User berhasil diperbarui", updated));
  }

  @PutMapping("/users/{id}/menus")
  public ResponseEntity<UserMutationResponse> replaceMenus(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody ReplaceMenusRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.replaceMenus(id,
        request == null ? List.of() : request.menuCodes());
    return ResponseEntity.ok(new UserMutationResponse("Menu user berhasil diperbarui", updated));
  }

  @GetMapping("/hak-otorisasi/catalog")
  public ResponseEntity<List<MenuCatalogItem>> hakCatalog(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireUserAdmin(principal.getUser());
    List<MenuCatalogItem> items = HakOtorisasiCodes.ALL.stream()
        .map(code -> new MenuCatalogItem(code, code))
        .toList();
    return ResponseEntity.ok(items);
  }

  @PutMapping("/users/{id}/hak")
  public ResponseEntity<UserMutationResponse> replaceHak(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody ReplaceHakRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.replaceHak(id,
        request == null ? List.of() : request.hakCodes());
    return ResponseEntity.ok(new UserMutationResponse("HAK OTORISASI berhasil diperbarui", updated));
  }

  @PutMapping("/users/{id}/limits")
  public ResponseEntity<UserMutationResponse> updateLimits(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody UpdateLimitsRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserLimitsDto limits = new UserLimitsDto(
        request == null ? null : request.limitTeller(),
        request == null ? null : request.limitReversal());
    UserDetailResponse updated = userAdminService.updateLimits(id, limits);
    return ResponseEntity.ok(new UserMutationResponse("Limit user berhasil diperbarui", updated));
  }

  /**
   * Gate stub API: user tanpa menu_code → 403.
   * Dipakai smoke + FE stub pages.
   */
  @GetMapping("/stubs/{menuCode}")
  public ResponseEntity<MessageResponse> stubGate(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable String menuCode) {
    menuAccessService.requireMenu(principal.getUser(), menuCode);
    return ResponseEntity.ok(new MessageResponse("Akses menu diizinkan: " + menuCode));
  }
}
