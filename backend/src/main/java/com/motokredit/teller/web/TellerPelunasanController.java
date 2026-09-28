package com.motokredit.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.teller.service.TellerPelunasanService;
import com.motokredit.teller.web.dto.CreateTellerPelunasanRequest;
import com.motokredit.teller.web.dto.TellerPelunasanMutationResponse;
import com.motokredit.teller.web.dto.TellerPelunasanPreviewResponse;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teller/pelunasan")
public class TellerPelunasanController {

  private final MenuAccessService menuAccessService;
  private final TellerPelunasanService pelunasanService;

  public TellerPelunasanController(
      MenuAccessService menuAccessService, TellerPelunasanService pelunasanService) {
    this.menuAccessService = menuAccessService;
    this.pelunasanService = pelunasanService;
  }

  @GetMapping("/preview")
  public ResponseEntity<TellerPelunasanPreviewResponse> preview(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam String norek,
      @RequestParam(required = false) BigDecimal penaltyPct) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PELUNASAN_DIPERCEPAT);
    return ResponseEntity.ok(pelunasanService.preview(norek, penaltyPct));
  }

  @PostMapping
  public ResponseEntity<TellerPelunasanMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTellerPelunasanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PELUNASAN_DIPERCEPAT);
    return ResponseEntity.ok(pelunasanService.create(principal.getUser(), request));
  }
}
