package com.motokredit.master.pembukuan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.pembukuan.service.MasterPembukuanService;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanBddMutationResponse;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanBddResponse;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanInventarisMutationResponse;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanInventarisResponse;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanPersediaanMutationResponse;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanPersediaanResponse;
import com.motokredit.master.pembukuan.web.dto.UpdateMasterPembukuanBddRequest;
import com.motokredit.master.pembukuan.web.dto.UpdateMasterPembukuanInventarisRequest;
import com.motokredit.master.pembukuan.web.dto.UpdateMasterPembukuanPersediaanRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/pembukuan")
public class MasterPembukuanController {

  private final MasterPembukuanService masterPembukuanService;
  private final MenuAccessService menuAccessService;

  public MasterPembukuanController(
      MasterPembukuanService masterPembukuanService, MenuAccessService menuAccessService) {
    this.masterPembukuanService = masterPembukuanService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/inventaris")
  public ResponseEntity<MasterPembukuanInventarisResponse> getInventaris(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    return ResponseEntity.ok(masterPembukuanService.getInventaris());
  }

  @PutMapping("/inventaris")
  public ResponseEntity<MasterPembukuanInventarisMutationResponse> updateInventaris(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateMasterPembukuanInventarisRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    MasterPembukuanInventarisResponse updated =
        masterPembukuanService.updateInventaris(principal.getUser().getId(), request);
    return ResponseEntity.ok(
        new MasterPembukuanInventarisMutationResponse(
            "COA Inventaris (Berwujud / Tidak Berwujud) berhasil disimpan.", updated));
  }

  @GetMapping("/bdd")
  public ResponseEntity<MasterPembukuanBddResponse> getBdd(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    return ResponseEntity.ok(masterPembukuanService.getBdd());
  }

  @PutMapping("/bdd")
  public ResponseEntity<MasterPembukuanBddMutationResponse> updateBdd(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateMasterPembukuanBddRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    MasterPembukuanBddResponse updated =
        masterPembukuanService.updateBdd(principal.getUser().getId(), request);
    return ResponseEntity.ok(
        new MasterPembukuanBddMutationResponse("COA BDD berhasil disimpan.", updated));
  }

  @GetMapping("/persediaan")
  public ResponseEntity<MasterPembukuanPersediaanResponse> getPersediaan(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    return ResponseEntity.ok(masterPembukuanService.getPersediaan());
  }

  @PutMapping("/persediaan")
  public ResponseEntity<MasterPembukuanPersediaanMutationResponse> updatePersediaan(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateMasterPembukuanPersediaanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    MasterPembukuanPersediaanResponse updated =
        masterPembukuanService.updatePersediaan(principal.getUser().getId(), request);
    return ResponseEntity.ok(
        new MasterPembukuanPersediaanMutationResponse(
            "COA Persediaan (Kendaraan / Lainnya) berhasil disimpan.", updated));
  }
}
