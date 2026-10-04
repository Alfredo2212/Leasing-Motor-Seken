package com.motokredit.master.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiMappingResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiMutationResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiNonTunaiMutationResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiNonTunaiResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiTitipanMutationResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiTitipanResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiUserOptionResponse;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiMappingRequest;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiNonTunaiRequest;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiTitipanRequest;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/transaksi")
public class MasterTransaksiController {

  private final MasterTransaksiService masterTransaksiService;
  private final MenuAccessService menuAccessService;

  public MasterTransaksiController(
      MasterTransaksiService masterTransaksiService, MenuAccessService menuAccessService) {
    this.masterTransaksiService = masterTransaksiService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/users")
  public ResponseEntity<List<MasterTransaksiUserOptionResponse>> listUsers(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    return ResponseEntity.ok(masterTransaksiService.listUsers());
  }

  @GetMapping("/titipan-nasabah")
  public ResponseEntity<MasterTransaksiTitipanResponse> getTitipan(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    return ResponseEntity.ok(masterTransaksiService.getTitipanNasabah());
  }

  @PutMapping("/titipan-nasabah")
  public ResponseEntity<MasterTransaksiTitipanMutationResponse> updateTitipan(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateMasterTransaksiTitipanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    MasterTransaksiTitipanResponse updated =
        masterTransaksiService.updateTitipanNasabah(principal.getUser().getId(), request);
    return ResponseEntity.ok(
        new MasterTransaksiTitipanMutationResponse(
            "COA Titipan Nasabah berhasil disimpan.", updated));
  }

  @GetMapping("/non-tunai")
  public ResponseEntity<MasterTransaksiNonTunaiResponse> getNonTunai(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    return ResponseEntity.ok(masterTransaksiService.getNonTunai());
  }

  @PutMapping("/non-tunai")
  public ResponseEntity<MasterTransaksiNonTunaiMutationResponse> updateNonTunai(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateMasterTransaksiNonTunaiRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    MasterTransaksiNonTunaiResponse updated =
        masterTransaksiService.updateNonTunai(principal.getUser().getId(), request);
    return ResponseEntity.ok(
        new MasterTransaksiNonTunaiMutationResponse(
            "COA Non Tunai (Tabungan/Giro/Deposito) berhasil disimpan.", updated));
  }

  @GetMapping("/{userId}")
  public ResponseEntity<MasterTransaksiMappingResponse> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long userId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    return ResponseEntity.ok(masterTransaksiService.getForUser(userId));
  }

  @PutMapping("/{userId}")
  public ResponseEntity<MasterTransaksiMutationResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long userId,
      @RequestBody UpdateMasterTransaksiMappingRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    MasterTransaksiMappingResponse updated =
        masterTransaksiService.update(userId, principal.getUser().getId(), request);
    return ResponseEntity.ok(
        new MasterTransaksiMutationResponse("Mapping Master Transaksi berhasil disimpan.", updated));
  }
}
