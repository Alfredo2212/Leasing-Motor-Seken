package com.motokredit.laporan.persediaan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.persediaan.service.LaporanPersediaanService;
import com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListResponse;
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
  private final LaporanPersediaanService laporanPersediaanService;

  public LaporanPersediaanController(
      MenuAccessService menuAccessService, LaporanPersediaanService laporanPersediaanService) {
    this.menuAccessService = menuAccessService;
    this.laporanPersediaanService = laporanPersediaanService;
  }

  /**
   * List Persediaan untuk laporan. {@code jenis} wajib (KENDARAAN|LAINNYA). {@code status}: AKTIF
   * (default), DIPINDAHKAN_AGUNAN, atau SEMUA.
   */
  @GetMapping
  public ResponseEntity<LaporanPersediaanListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam String jenis,
      @RequestParam(required = false) String status) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_PERSEDIAAN);
    return ResponseEntity.ok(laporanPersediaanService.list(jenis, status));
  }
}
