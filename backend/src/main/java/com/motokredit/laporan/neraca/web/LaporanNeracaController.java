package com.motokredit.laporan.neraca.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.laporan.neraca.service.LaporanNeracaService;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaLayer1Response;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaLayer2Response;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan/neraca")
public class LaporanNeracaController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final LaporanNeracaService laporanNeracaService;

  public LaporanNeracaController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LaporanNeracaService laporanNeracaService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.laporanNeracaService = laporanNeracaService;
  }

  /**
   * Layer 1 — ringkasan neraca (L2 per seksi + laba tahun berjalan + totals).
   *
   * <p>{@code periode} / {@code pembanding} = YYYY-MM-DD, opsional; default periode = tanggal
   * sistem. Tidak boleh setelah tanggal sistem.
   */
  @GetMapping
  public ResponseEntity<LaporanNeracaLayer1Response> layer1(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate periode,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate pembanding,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_NERACA);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(laporanNeracaService.layer1(periode, pembanding, filter, scope));
  }

  /**
   * Layer 2 — pohon COA aktif di bawah root seksi. {@code section} ∈ {@code aset|kewajiban|modal}
   * (selain itu 400).
   */
  @GetMapping("/{section}")
  public ResponseEntity<LaporanNeracaLayer2Response> layer2(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable String section,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate periode,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate pembanding,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_NERACA);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(
        laporanNeracaService.layer2(section, periode, pembanding, filter, scope));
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
