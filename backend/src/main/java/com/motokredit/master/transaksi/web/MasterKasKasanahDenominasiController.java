package com.motokredit.master.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.transaksi.service.MasterKasKasanahDenominasiService;
import com.motokredit.master.transaksi.web.dto.CreateKasKasanahDenominasiRequest;
import com.motokredit.master.transaksi.web.dto.MasterDenominasiCabangOptionResponse;
import com.motokredit.master.transaksi.web.dto.MasterKasKasanahDenominasiMutationResponse;
import com.motokredit.master.transaksi.web.dto.MasterKasKasanahDenominasiPecahanMutationResponse;
import com.motokredit.master.transaksi.web.dto.MasterKasKasanahDenominasiStateResponse;
import com.motokredit.master.transaksi.web.dto.SetKasKasanahDenominasiRequest;
import com.motokredit.transaksi.web.dto.KasKasanahDenominasiQtyResponse;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/transaksi/denominasi")
public class MasterKasKasanahDenominasiController {

  private final MasterKasKasanahDenominasiService denominasiService;
  private final MenuAccessService menuAccessService;

  public MasterKasKasanahDenominasiController(
      MasterKasKasanahDenominasiService denominasiService, MenuAccessService menuAccessService) {
    this.denominasiService = denominasiService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/cabang")
  public ResponseEntity<List<MasterDenominasiCabangOptionResponse>> listCabang(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    return ResponseEntity.ok(denominasiService.listCabangPicker());
  }

  @GetMapping
  public ResponseEntity<MasterKasKasanahDenominasiStateResponse> getState(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam String kodeCabang) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    return ResponseEntity.ok(denominasiService.getState(kodeCabang));
  }

  @PostMapping("/pecahan")
  public ResponseEntity<MasterKasKasanahDenominasiPecahanMutationResponse> tambahPecahan(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody CreateKasKasanahDenominasiRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    KasKasanahDenominasiQtyResponse pecahan = denominasiService.tambahPecahan(request);
    return ResponseEntity.ok(
        new MasterKasKasanahDenominasiPecahanMutationResponse(
            "Pecahan denominasi berhasil ditambah.", pecahan));
  }

  @DeleteMapping("/pecahan/{id}")
  public ResponseEntity<Map<String, String>> hapusPecahan(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    denominasiService.hapusPecahan(id);
    return ResponseEntity.ok(Map.of("message", "Pecahan denominasi berhasil dihapus."));
  }

  @PutMapping
  public ResponseEntity<MasterKasKasanahDenominasiMutationResponse> setDenominasi(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody SetKasKasanahDenominasiRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TRANSAKSI);
    MasterKasKasanahDenominasiStateResponse state = denominasiService.setDenominasi(request);
    return ResponseEntity.ok(
        new MasterKasKasanahDenominasiMutationResponse(
            "Denominasi Kas Kasanah berhasil disimpan.", state));
  }
}
