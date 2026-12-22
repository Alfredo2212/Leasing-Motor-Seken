package com.motokredit.laporan.persediaan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.laporan.persediaan.service.LaporanPersediaanService;
import com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan/persediaan")
public class LaporanPersediaanController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final LaporanPersediaanService laporanPersediaanService;

  public LaporanPersediaanController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LaporanPersediaanService laporanPersediaanService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.laporanPersediaanService = laporanPersediaanService;
  }

  /**
   * List Persediaan untuk laporan. {@code jenis} wajib (KENDARAAN|LAINNYA). {@code status}: AKTIF
   * (default), DIPINDAHKAN_AGUNAN, TERJUAL, REVERSED, atau SEMUA. {@code cabang} = 001|000 — dimensi home pembuat
   * (§17.3 / Persediaan §6).
   */
  @GetMapping
  public ResponseEntity<LaporanPersediaanListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam String jenis,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_PERSEDIAAN);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(laporanPersediaanService.list(jenis, status, filter, scope));
  }

  private String resolveCabangFilter(UserAccount user, String cabang, List<String> scope) {
    if (cabang == null || cabang.isBlank()) {
      String def = laporanScopeService.defaultFilterCabang(user);
      return def != null ? def : scope.get(0);
    }
    String kode = cabang.trim();
    if (LaporanScopeService.KODE_KONSOL.equals(kode)) {
      if (!laporanScopeService.hasKonsol000(user)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Mode 000 tidak tersedia untuk scope Anda.");
      }
      return kode;
    }
    if (!scope.contains(kode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cabang " + kode + " di luar scope laporan.");
    }
    return kode;
  }
}