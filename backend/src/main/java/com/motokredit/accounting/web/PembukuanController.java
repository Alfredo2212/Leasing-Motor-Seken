package com.motokredit.accounting.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.accounting.service.JurnalQueryService;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.accounting.web.dto.GlRowResponse;
import com.motokredit.accounting.web.dto.JournalEntryResponse;
import com.motokredit.accounting.web.dto.NeracaCheckResponse;
import com.motokredit.auth.security.AppUserDetails;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Phase 6.3.1 — API baca Jurnal / GL / neraca (tanpa create manual). */
@RestController
@RequestMapping("/api/pembukuan")
public class PembukuanController {

  private final MenuAccessService menuAccessService;
  private final JurnalQueryService jurnalQueryService;
  private final NeracaService neracaService;

  public PembukuanController(
      MenuAccessService menuAccessService,
      JurnalQueryService jurnalQueryService,
      NeracaService neracaService) {
    this.menuAccessService = menuAccessService;
    this.jurnalQueryService = jurnalQueryService;
    this.neracaService = neracaService;
  }

  @GetMapping("/jurnal")
  public ResponseEntity<List<JournalEntryResponse>> listJurnal(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_JURNAL);
    return ResponseEntity.ok(jurnalQueryService.list(from, to));
  }

  @GetMapping("/gl")
  public ResponseEntity<List<GlRowResponse>> listGl(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_BUKU_BESAR);
    return ResponseEntity.ok(neracaService.listGlLeaves());
  }

  @GetMapping("/neraca")
  public ResponseEntity<NeracaCheckResponse> neraca(
      @AuthenticationPrincipal AppUserDetails principal) {
    // EOD / Buku Besar / Jurnal / laporan neraca boleh lihat
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.EOD,
        MenuCodes.LAPORAN_BUKU_BESAR,
        MenuCodes.LAPORAN_JURNAL,
        MenuCodes.LAPORAN_NERACA);
    return ResponseEntity.ok(neracaService.check());
  }
}
