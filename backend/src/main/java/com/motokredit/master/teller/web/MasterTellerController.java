package com.motokredit.master.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.teller.service.MasterTellerService;
import com.motokredit.master.teller.web.dto.MasterTellerMappingResponse;
import com.motokredit.master.teller.web.dto.MasterTellerMutationResponse;
import com.motokredit.master.teller.web.dto.MasterTellerUserOptionResponse;
import com.motokredit.master.teller.web.dto.UpdateMasterTellerMappingRequest;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Section 4A.1.2 — Master Teller pull-forward (per user, 6 baris fix).
 * Jurnal AUTO penuh = Module 6.
 */
@RestController
@RequestMapping("/api/master/teller")
public class MasterTellerController {

  private final MasterTellerService masterTellerService;
  private final MenuAccessService menuAccessService;

  public MasterTellerController(
      MasterTellerService masterTellerService, MenuAccessService menuAccessService) {
    this.masterTellerService = masterTellerService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/users")
  public ResponseEntity<List<MasterTellerUserOptionResponse>> listUsers(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TELLER);
    return ResponseEntity.ok(masterTellerService.listUsers());
  }

  @GetMapping("/{userId}")
  public ResponseEntity<MasterTellerMappingResponse> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long userId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TELLER);
    return ResponseEntity.ok(masterTellerService.getForUser(userId));
  }

  @PutMapping("/{userId}")
  public ResponseEntity<MasterTellerMutationResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long userId,
      @RequestBody UpdateMasterTellerMappingRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TELLER);
    MasterTellerMappingResponse updated =
        masterTellerService.update(userId, principal.getUser().getId(), request);
    return ResponseEntity.ok(
        new MasterTellerMutationResponse("Mapping Master Teller berhasil disimpan.", updated));
  }
}
