package com.motokredit.access.web;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Filter Cabang options untuk laporan TERBATAS / list ber-scope (Cabang §18 / PHASE 15.3). */
@RestController
@RequestMapping("/api/me")
public class MeLaporanScopeController {

  private final LaporanScopeService laporanScopeService;

  public MeLaporanScopeController(LaporanScopeService laporanScopeService) {
    this.laporanScopeService = laporanScopeService;
  }

  @GetMapping("/laporan-scope")
  public ResponseEntity<FilterScopeResponse> filterScope(
      @AuthenticationPrincipal AppUserDetails principal) {
    UserAccount user = requireUser(principal);
    List<String> scope = laporanScopeService.resolveScope(user);
    boolean has000 = laporanScopeService.hasKonsol000(user);
    List<String> options = new ArrayList<>();
    if (has000) {
      options.add(LaporanScopeService.KODE_KONSOL);
    }
    options.addAll(scope);
    String def = laporanScopeService.defaultFilterCabang(user);
    boolean empty = scope.isEmpty();
    String home =
        user.getHomeBranch() == null || user.getHomeBranch().isBlank()
            ? MasterCabangService.KODE_PUSAT
            : user.getHomeBranch().trim();
    return ResponseEntity.ok(
        new FilterScopeResponse(
            scope,
            has000,
            options,
            def,
            home,
            empty,
            empty ? laporanScopeService.emptyScopeMessage() : null));
  }

  private UserAccount requireUser(AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir");
    }
    return principal.getUser();
  }

  public record FilterScopeResponse(
      List<String> scope,
      boolean hasKonsol000,
      /** Opsi dropdown: 000 (bila ada) lalu 00X scope. */
      List<String> options,
      String defaultCabang,
      /** Home user — untuk gate mutasi kartu ABA (§19.7). */
      String homeBranch,
      boolean empty,
      String emptyMessage) {}
}
