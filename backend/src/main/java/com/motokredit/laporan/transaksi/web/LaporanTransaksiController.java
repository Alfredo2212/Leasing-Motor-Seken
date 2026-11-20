package com.motokredit.laporan.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.laporan.transaksi.service.LaporanTransaksiService;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiDetailResponse;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiListResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan/transaksi")
public class LaporanTransaksiController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final LaporanTransaksiService laporanTransaksiService;

  public LaporanTransaksiController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LaporanTransaksiService laporanTransaksiService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.laporanTransaksiService = laporanTransaksiService;
  }

  @GetMapping
  public ResponseEntity<LaporanTransaksiListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long userId,
      @RequestParam(required = false) String txnCode,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_TRANSAKSI);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(
        laporanTransaksiService.list(from, to, userId, txnCode, q, filter, scope));
  }

  @GetMapping("/{kodeTransaksi}")
  public ResponseEntity<LaporanTransaksiDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable String kodeTransaksi) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_TRANSAKSI);
    return ResponseEntity.ok(laporanTransaksiService.detail(kodeTransaksi));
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
}