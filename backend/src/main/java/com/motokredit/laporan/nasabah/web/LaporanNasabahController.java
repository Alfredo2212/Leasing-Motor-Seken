package com.motokredit.laporan.nasabah.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.nasabah.service.LaporanNasabahService;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahDetailResponse;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahListResponse;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahMutasiResponse;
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
   */
  @GetMapping("/{debiturId}")
  public ResponseEntity<LaporanNasabahDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long debiturId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NASABAH);
    return ResponseEntity.ok(laporanNasabahService.detail(debiturId));
  }

  /**
   * Mutasi saldo titipan per satu norek. Default rentang = tanggal sistem.
   *
   * <p>Query: {@code from}, {@code to}, {@code norek} atau {@code loanContractId} (opsional;
   * tanpa keduanya → norek dengan loanContractId terkecil). Saldo = running histori penuh
   * (filter tanggal hanya memotong baris tampilan).
   */
  @GetMapping("/{debiturId}/mutasi")
  public ResponseEntity<LaporanNasabahMutasiResponse> mutasi(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long debiturId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) String norek,
      @RequestParam(required = false) Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_NASABAH);
    return ResponseEntity.ok(
        laporanNasabahService.mutasi(debiturId, from, to, norek, loanContractId));
  }
}
