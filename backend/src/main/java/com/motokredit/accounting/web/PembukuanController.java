package com.motokredit.accounting.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.accounting.service.BukuBesarQueryService;
import com.motokredit.accounting.service.JurnalQueryService;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.accounting.web.dto.BukuBesarResponse;
import com.motokredit.accounting.web.dto.GlRowResponse;
import com.motokredit.accounting.web.dto.JournalEntryResponse;
import com.motokredit.accounting.web.dto.NeracaCheckResponse;
import com.motokredit.accounting.web.dto.TanggalSistemResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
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
  private final LaporanScopeService laporanScopeService;
  private final JurnalQueryService jurnalQueryService;
  private final NeracaService neracaService;
  private final BukuBesarQueryService bukuBesarQueryService;
  private final SystemDateService systemDateService;

  public PembukuanController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      JurnalQueryService jurnalQueryService,
      NeracaService neracaService,
      BukuBesarQueryService bukuBesarQueryService,
      SystemDateService systemDateService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.jurnalQueryService = jurnalQueryService;
    this.neracaService = neracaService;
    this.bukuBesarQueryService = bukuBesarQueryService;
    this.systemDateService = systemDateService;
  }

  /**
   * Tanggal bisnis untuk default filter laporan. Tidak memakai {@code /api/eod/status} agar user
   * yang hanya punya menu Pelaporan (tanpa EOD) tetap bisa load.
   */
  @GetMapping("/tanggal-sistem")
  public ResponseEntity<TanggalSistemResponse> tanggalSistem(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.LAPORAN_JURNAL,
        MenuCodes.LAPORAN_BUKU_BESAR,
        MenuCodes.LAPORAN_ANGSURAN,
        MenuCodes.LAPORAN_NOMINATIF_KREDIT,
        MenuCodes.LAPORAN_NASABAH,
        MenuCodes.LAPORAN_AGUNAN,
        MenuCodes.LAPORAN_TRANSAKSI,
        MenuCodes.LAPORAN_NERACA,
        MenuCodes.LAPORAN_LABA_RUGI,
        MenuCodes.EOD);
    return ResponseEntity.ok(
        new TanggalSistemResponse(
            systemDateService.current(), systemDateService.dayStatus()));
  }

  @GetMapping("/jurnal")
  public ResponseEntity<List<JournalEntryResponse>> listJurnal(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_JURNAL);
    List<String> scope = laporanScopeService.resolveScope(user);
    if (scope.isEmpty()) {
      return ResponseEntity.ok(List.of());
    }
    String filter = resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(jurnalQueryService.list(from, to, filter, scope));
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

  @GetMapping("/gl")
  public ResponseEntity<List<GlRowResponse>> listGl(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_BUKU_BESAR);
    return ResponseEntity.ok(neracaService.listGlLeaves());
  }

  /**
   * Mutasi Buku Besar per leaf COA: Saldo Awal + journal_lines dalam rentang + Saldo Akhir
   * (footer).
   */
  @GetMapping("/buku-besar")
  public ResponseEntity<BukuBesarResponse> bukuBesar(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam Long coaId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_BUKU_BESAR);
    List<String> scope = laporanScopeService.resolveScope(user);
    if (scope.isEmpty()) {
      return ResponseEntity.ok(bukuBesarQueryService.empty(coaId, from, to));
    }
    String filter = resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(bukuBesarQueryService.query(coaId, from, to, filter, scope));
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
