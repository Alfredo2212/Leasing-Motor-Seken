package com.motokredit.laporan.nominatif.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.nominatif.service.NominatifKreditService;
import com.motokredit.laporan.nominatif.web.dto.NominatifDetailResponse;
import com.motokredit.laporan.nominatif.web.dto.NominatifListResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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
  private final NominatifKreditService nominatifKreditService;

  public NominatifKreditController(
      MenuAccessService menuAccessService, NominatifKreditService nominatifKreditService) {
    this.menuAccessService = menuAccessService;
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
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate posisi) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NOMINATIF_KREDIT);
    return ResponseEntity.ok(
        nominatifKreditService.list(
            q, status, productId, kol, kolCif, tglMulaiFrom, tglMulaiTo, outstandingOnly, posisi));
  }

  @GetMapping("/{loanContractId}")
  public ResponseEntity<NominatifDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long loanContractId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate posisi) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NOMINATIF_KREDIT);
    return ResponseEntity.ok(nominatifKreditService.detail(loanContractId, posisi));
  }
}
