package com.motokredit.laporan.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.transaksi.service.LaporanTransaksiTellerService;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerDetailResponse;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListResponse;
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
@RequestMapping("/api/laporan/transaksi-teller")
public class LaporanTransaksiTellerController {

  private final MenuAccessService menuAccessService;
  private final LaporanTransaksiTellerService laporanTransaksiTellerService;

  public LaporanTransaksiTellerController(
      MenuAccessService menuAccessService,
      LaporanTransaksiTellerService laporanTransaksiTellerService) {
    this.menuAccessService = menuAccessService;
    this.laporanTransaksiTellerService = laporanTransaksiTellerService;
  }

  /**
   * Layer 1 console: 1 baris = 1 bukti transaksi teller (XX 01–15). Status POSTED + REVERSED.
   *
   * <p>Query: {@code from}, {@code to} (default tanggal sistem), {@code userId}, {@code txnCode}
   * (XX), {@code q} (kodeTransaksi / keterangan / CIF / nama / norek).
   */
  @GetMapping
  public ResponseEntity<LaporanTransaksiTellerListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long userId,
      @RequestParam(required = false) String txnCode,
      @RequestParam(required = false) String q) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_TRANSAKSI_TELLER);
    return ResponseEntity.ok(laporanTransaksiTellerService.list(from, to, userId, txnCode, q));
  }

  /**
   * Layer 2: detail bukti + posting COA (journal lines). 404 jika tidak ada / di luar cakupan
   * teller (XX 01–15, status POSTED|REVERSED).
   */
  @GetMapping("/{kodeTransaksi}")
  public ResponseEntity<LaporanTransaksiTellerDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable String kodeTransaksi) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_TRANSAKSI_TELLER);
    return ResponseEntity.ok(laporanTransaksiTellerService.detail(kodeTransaksi));
  }
}
