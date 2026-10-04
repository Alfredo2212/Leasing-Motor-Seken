package com.motokredit.laporan.neraca.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.neraca.service.LaporanNeracaService;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaLayer1Response;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaLayer2Response;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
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
  private final LaporanNeracaService laporanNeracaService;

  public LaporanNeracaController(
      MenuAccessService menuAccessService, LaporanNeracaService laporanNeracaService) {
    this.menuAccessService = menuAccessService;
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
          LocalDate pembanding) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NERACA);
    return ResponseEntity.ok(laporanNeracaService.layer1(periode, pembanding));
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
          LocalDate pembanding) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NERACA);
    return ResponseEntity.ok(laporanNeracaService.layer2(section, periode, pembanding));
  }
}
