package com.motokredit.penomoran.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.penomoran.service.PenomoranService;
import com.motokredit.penomoran.web.dto.PenomoranMutationResponse;
import com.motokredit.penomoran.web.dto.PenomoranResponse;
import com.motokredit.penomoran.web.dto.UpdatePenomoranRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PenomoranController {

  private final PenomoranService penomoranService;
  private final MenuAccessService menuAccessService;

  public PenomoranController(PenomoranService penomoranService, MenuAccessService menuAccessService) {
    this.penomoranService = penomoranService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/penomoran")
  public ResponseEntity<PenomoranResponse> get(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.SETTING_PENOMORAN);
    return ResponseEntity.ok(penomoranService.get());
  }

  @PutMapping("/penomoran")
  public ResponseEntity<PenomoranMutationResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdatePenomoranRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.SETTING_PENOMORAN);
    PenomoranResponse updated = penomoranService.update(request);
    return ResponseEntity.ok(new PenomoranMutationResponse(
        "Pengaturan penomoran disimpan.",
        updated));
  }
}
