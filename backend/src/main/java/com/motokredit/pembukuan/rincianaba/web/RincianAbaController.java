package com.motokredit.pembukuan.rincianaba.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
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

  public RincianAbaController(
      RincianAbaService rincianAbaService, MenuAccessService menuAccessService) {
    this.rincianAbaService = rincianAbaService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/tabungan")
  public ResponseEntity<RincianAbaTabunganTreeResponse> listTabungan(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    return ResponseEntity.ok(rincianAbaService.listTabunganTree());
  }

  /**
   * Tree Giro — shape sama dengan Tabungan (demand-deposit shared by Tabungan & Giro).
   * Response type reused: {@link RincianAbaTabunganTreeResponse}.
   */
  @GetMapping("/giro")
  public ResponseEntity<RincianAbaTabunganTreeResponse> listGiro(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    return ResponseEntity.ok(rincianAbaService.listGiroTree());
  }

  @GetMapping("/deposito")
  public ResponseEntity<RincianAbaDepositoTreeResponse> listDeposito(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_RINCIAN_ABA);
    return ResponseEntity.ok(rincianAbaService.listDepositoTree());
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
}
