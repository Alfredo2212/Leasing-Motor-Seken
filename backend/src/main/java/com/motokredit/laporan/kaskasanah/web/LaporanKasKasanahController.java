package com.motokredit.laporan.kaskasanah.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.laporan.kaskasanah.service.LaporanKasKasanahService;
import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahListResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan/kas-kasanah")
public class LaporanKasKasanahController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final LaporanKasKasanahService laporanKasKasanahService;

  public LaporanKasKasanahController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LaporanKasKasanahService laporanKasKasanahService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.laporanKasKasanahService = laporanKasKasanahService;
  }

  /**
   * Laporan Kas Kasanah TERBATAS: list transaksi (POSTED+REVERSED) + posisi denominasi per tanggal
   * (LIVE untuk tanggal sistem; SNAPSHOT EOD untuk hari sebelumnya).
   */
  @GetMapping
  public ResponseEntity<LaporanKasKasanahListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_KAS_KASANAH);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(laporanKasKasanahService.list(from, to, filter, scope));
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
