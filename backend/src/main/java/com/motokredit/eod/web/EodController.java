package com.motokredit.eod.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.eod.service.EodService;
import com.motokredit.eod.web.dto.EodMutationResponse;
import com.motokredit.eod.web.dto.EodStatusResponse;
import com.motokredit.eod.web.dto.RunEodRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/eod")
public class EodController {

  private final MenuAccessService menuAccessService;
  private final EodService eodService;

  public EodController(MenuAccessService menuAccessService, EodService eodService) {
    this.menuAccessService = menuAccessService;
    this.eodService = eodService;
  }

  @GetMapping("/status")
  public ResponseEntity<EodStatusResponse> status(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_EOD);
    return ResponseEntity.ok(eodService.status());
  }

  @PostMapping("/run")
  public ResponseEntity<EodMutationResponse> run(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody(required = false) RunEodRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_EOD);
    boolean simulateFailure = request != null && Boolean.TRUE.equals(request.simulateFailure());
    return ResponseEntity.ok(eodService.run(principal.getUser(), simulateFailure));
  }
}
