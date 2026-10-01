package com.motokredit.laporan.nasabah.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.nasabah.service.LaporanNasabahService;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahDetailResponse;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahListResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan/nasabah")
public class LaporanNasabahController {

  private final MenuAccessService menuAccessService;
  private final LaporanNasabahService laporanNasabahService;

  public LaporanNasabahController(
      MenuAccessService menuAccessService, LaporanNasabahService laporanNasabahService) {
    this.menuAccessService = menuAccessService;
    this.laporanNasabahService = laporanNasabahService;
  }

  /**
   * Layer 1 console per CIF. Hanya debitur COMPLETE; aktif=false tetap muncul.
   *
   * <p>Query: {@code q} (CIF/NIK/nama/HP), {@code aktif}, {@code hasRekening}.
   */
  @GetMapping
  public ResponseEntity<LaporanNasabahListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) Boolean aktif,
      @RequestParam(required = false) Boolean hasRekening) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NASABAH);
    return ResponseEntity.ok(laporanNasabahService.list(q, aktif, hasRekening));
  }

  /**
   * Layer 2 detail per debitur COMPLETE. Identitas + daftar norek kredit ringan.
   * Mutasi belum ada di phase ini.
   */
  @GetMapping("/{debiturId}")
  public ResponseEntity<LaporanNasabahDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long debiturId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NASABAH);
    return ResponseEntity.ok(laporanNasabahService.detail(debiturId));
  }
}
