package com.motokredit.laporan.nominatif.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.laporan.nominatif.service.NominatifKreditService;
import com.motokredit.laporan.nominatif.web.dto.NominatifDetailResponse;
import com.motokredit.laporan.nominatif.web.dto.NominatifListResponse;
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
@RequestMapping("/api/laporan/nominatif-kredit")
public class NominatifKreditController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final NominatifKreditService nominatifKreditService;

  public NominatifKreditController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      NominatifKreditService nominatifKreditService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.nominatifKreditService = nominatifKreditService;
  }

  @GetMapping
  public ResponseEntity<NominatifListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) List<String> status,
      @RequestParam(required = false) Long productId,
      @RequestParam(required = false) List<Short> kol,
      @RequestParam(required = false) List<Short> kolCif,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tglMulaiFrom,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tglMulaiTo,
      @RequestParam(required = false, defaultValue = "false") boolean outstandingOnly,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate posisi,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_NOMINATIF_KREDIT);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(
        nominatifKreditService.list(
            q,
            status,
            productId,
            kol,
            kolCif,
            tglMulaiFrom,
            tglMulaiTo,
            outstandingOnly,
            posisi,
            filter,
            scope));
  }

  @GetMapping("/{loanContractId}")
  public ResponseEntity<NominatifDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long loanContractId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate posisi) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NOMINATIF_KREDIT);
    return ResponseEntity.ok(nominatifKreditService.detail(loanContractId, posisi));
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