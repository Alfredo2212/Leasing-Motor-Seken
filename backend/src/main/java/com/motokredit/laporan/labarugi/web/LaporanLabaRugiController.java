package com.motokredit.laporan.labarugi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.labarugi.service.LaporanLabaRugiService;
import com.motokredit.laporan.labarugi.web.dto.LaporanLabaRugiLayer1Response;
import com.motokredit.laporan.labarugi.web.dto.LaporanLabaRugiLayer2Response;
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
@RequestMapping("/api/laporan/laba-rugi")
public class LaporanLabaRugiController {

  private final MenuAccessService menuAccessService;
  private final LaporanLabaRugiService laporanLabaRugiService;

  public LaporanLabaRugiController(
      MenuAccessService menuAccessService, LaporanLabaRugiService laporanLabaRugiService) {
    this.menuAccessService = menuAccessService;
    this.laporanLabaRugiService = laporanLabaRugiService;
  }

  /**
   * Layer 1 — ringkasan laba rugi (L2 pendapatan/beban + totals + laba rugi tahun berjalan).
   *
   * <p>{@code periode} / {@code pembanding} = YYYY-MM-DD, opsional; default periode = tanggal
   * sistem. Tidak boleh setelah tanggal sistem.
   */
  @GetMapping
  public ResponseEntity<LaporanLabaRugiLayer1Response> layer1(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate periode,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate pembanding) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_LABA_RUGI);
    return ResponseEntity.ok(laporanLabaRugiService.layer1(periode, pembanding));
  }

  /**
   * Layer 2 — pohon COA aktif di bawah root seksi. {@code section} ∈ {@code pendapatan|beban}
   * (selain itu 400).
   */
  @GetMapping("/{section}")
  public ResponseEntity<LaporanLabaRugiLayer2Response> layer2(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable String section,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate periode,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate pembanding) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_LABA_RUGI);
    return ResponseEntity.ok(laporanLabaRugiService.layer2(section, periode, pembanding));
  }
}
