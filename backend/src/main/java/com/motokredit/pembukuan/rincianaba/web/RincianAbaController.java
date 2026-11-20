package com.motokredit.pembukuan.rincianaba.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import com.motokredit.pembukuan.rincianaba.web.dto.PerpanjangRincianAbaDepositoRequest;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoAktifOptionResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoPerpanjanganListResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoPerpanjanganMutationResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoTreeResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaMutationResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaRowResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaTabunganTreeResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.UpdateRincianAbaBungaRequest;
import com.motokredit.pembukuan.rincianaba.web.dto.UpdateRincianAbaDepositoRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pembukuan/rincian-aba")
public class RincianAbaController {

  private final RincianAbaService rincianAbaService;
  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;

  public RincianAbaController(
      RincianAbaService rincianAbaService,
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService) {
    this.rincianAbaService = rincianAbaService;
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
  }

  @GetMapping("/tabungan")
  public ResponseEntity<RincianAbaTabunganTreeResponse> listTabungan(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    List<String> scope = laporanScopeService.resolveScope(user);
    if (scope.isEmpty()) {
      return ResponseEntity.ok(
          new RincianAbaTabunganTreeResponse(null, null, false, List.of()));
    }
    String filter = resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(rincianAbaService.listTabunganTree(filter, scope));
  }

  /**
   * Tree Giro — shape sama dengan Tabungan (demand-deposit shared by Tabungan & Giro).
   * Response type reused: {@link RincianAbaTabunganTreeResponse}.
   */
  @GetMapping("/giro")
  public ResponseEntity<RincianAbaTabunganTreeResponse> listGiro(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    List<String> scope = laporanScopeService.resolveScope(user);
    if (scope.isEmpty()) {
      return ResponseEntity.ok(
          new RincianAbaTabunganTreeResponse(null, null, false, List.of()));
    }
    String filter = resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(rincianAbaService.listGiroTree(filter, scope));
  }

  @GetMapping("/deposito")
  public ResponseEntity<RincianAbaDepositoTreeResponse> listDeposito(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    List<String> scope = laporanScopeService.resolveScope(user);
    if (scope.isEmpty()) {
      return ResponseEntity.ok(
          new RincianAbaDepositoTreeResponse(null, null, false, List.of()));
    }
    String filter = resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(rincianAbaService.listDepositoTree(filter, scope));
  }

  /** Dropdown pencairan Ledger Lokal / Rincian ABA — hanya Deposito AKTIF pada leaf. */
  @GetMapping("/deposito-aktif")
  public ResponseEntity<List<RincianAbaDepositoAktifOptionResponse>> listDepositoAktif(
      @AuthenticationPrincipal AppUserDetails principal, @RequestParam Long coaId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    return ResponseEntity.ok(rincianAbaService.listDepositoAktifOptions(coaId));
  }

  /** Edit bunga saja (AKTIF Tabungan/Giro) — field lain tidak diterima (request hanya bungaPa). */
  @PutMapping("/{id}/bunga")
  public ResponseEntity<RincianAbaMutationResponse> updateBunga(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateRincianAbaBungaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    RincianAbaRowResponse updated =
        rincianAbaService.updateBunga(id, request, principal.getUser().getId());
    return ResponseEntity.ok(
        new RincianAbaMutationResponse("Bunga Rincian ABA berhasil diperbarui.", updated));
  }

  /** Edit penempatan Deposito AKTIF — norek, bunga, jangka, tgl buka. */
  @PutMapping("/{id}/deposito")
  public ResponseEntity<RincianAbaMutationResponse> updateDeposito(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateRincianAbaDepositoRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    RincianAbaRowResponse updated =
        rincianAbaService.updateDeposito(id, request, principal.getUser().getId());
    return ResponseEntity.ok(
        new RincianAbaMutationResponse("Deposito Rincian ABA berhasil diperbarui.", updated));
  }

  /** Riwayat perpanjangan Deposito (AKTIF & NONAKTIF) + status tombol (tanggal sistem >= JTO). */
  @GetMapping("/{id}/perpanjangan")
  public ResponseEntity<RincianAbaDepositoPerpanjanganListResponse> listPerpanjangan(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    return ResponseEntity.ok(rincianAbaService.listDepositoPerpanjangan(id));
  }

  /**
   * Perpanjang Deposito: append riwayat (bunga di riwayat), update hanya JTO baris utama. JKW
   * mengikuti tenor awal.
   */
  @PostMapping("/{id}/perpanjangan")
  public ResponseEntity<RincianAbaDepositoPerpanjanganMutationResponse> perpanjangDeposito(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody PerpanjangRincianAbaDepositoRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    return ResponseEntity.ok(
        rincianAbaService.perpanjangDeposito(id, request, principal.getUser().getId()));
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