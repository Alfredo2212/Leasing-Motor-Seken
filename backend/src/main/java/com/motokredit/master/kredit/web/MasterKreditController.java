package com.motokredit.master.kredit.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.kredit.service.MasterKreditPpkaService;
import com.motokredit.master.kredit.web.dto.MasterKreditPpkaMutationResponse;
import com.motokredit.master.kredit.web.dto.MasterKreditPpkaResponse;
import com.motokredit.master.kredit.web.dto.UpdateMasterKreditPpkaRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/kredit")
public class MasterKreditController {

  private final MasterKreditPpkaService ppkaService;
  private final MenuAccessService menuAccessService;

  public MasterKreditController(
      MasterKreditPpkaService ppkaService, MenuAccessService menuAccessService) {
    this.ppkaService = ppkaService;
    this.menuAccessService = menuAccessService;
  }

  /** Mapping PPKA 3 leaf — skeleton Section 3.2; jenis biaya Pair 1/2 = Module 6. */
  @GetMapping("/ppka")
  public ResponseEntity<MasterKreditPpkaResponse> getPpka(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(ppkaService.get());
  }

  @PutMapping("/ppka")
  public ResponseEntity<MasterKreditPpkaMutationResponse> updatePpka(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateMasterKreditPpkaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    MasterKreditPpkaResponse updated = ppkaService.update(request);
    return ResponseEntity.ok(
        new MasterKreditPpkaMutationResponse("Mapping PPKA berhasil disimpan.", updated));
  }
}
