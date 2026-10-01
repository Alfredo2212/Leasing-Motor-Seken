package com.motokredit.laporan.agunan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.agunan.service.LaporanAgunanService;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanListResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan/agunan")
public class LaporanAgunanController {

  private final MenuAccessService menuAccessService;
  private final LaporanAgunanService laporanAgunanService;

  public LaporanAgunanController(
      MenuAccessService menuAccessService, LaporanAgunanService laporanAgunanService) {
    this.menuAccessService = menuAccessService;
    this.laporanAgunanService = laporanAgunanService;
  }

  /**
   * Console Laporan Agunan. Hanya status COMPLETE; COMPLETE tanpa norek tetap tampil.
   *
   * <p>Query: {@code q} (nopol / norek / CIF / nama / merk / tipe / rangka / mesin).
   */
  @GetMapping
  public ResponseEntity<LaporanAgunanListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_AGUNAN);
    return ResponseEntity.ok(laporanAgunanService.list(q));
  }
}
