package com.motokredit.eod.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.eod.service.EodService;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.eod.web.dto.EodMutationResponse;
import com.motokredit.eod.web.dto.EodStatusResponse;
import com.motokredit.eod.web.dto.RunEodRequest;
import com.motokredit.eod.web.dto.SystemDayStatusResponse;
import java.time.Instant;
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
  private final SystemDateService systemDateService;

  public EodController(
      MenuAccessService menuAccessService,
      EodService eodService,
      SystemDateService systemDateService) {
    this.menuAccessService = menuAccessService;
    this.eodService = eodService;
    this.systemDateService = systemDateService;
  }

  /**
   * Ringkas tanggal + status hari + jam server — tanpa menu EOD (banner AppShell, jam top bar,
   * gate UI transaksi).
   */
  @GetMapping("/day-status")
  public ResponseEntity<SystemDayStatusResponse> dayStatus(
      @AuthenticationPrincipal AppUserDetails principal) {
    if (principal == null) {
      return ResponseEntity.status(401).build();
    }
    SystemDateService.DaySnapshot snap = systemDateService.snapshot();
    return ResponseEntity.ok(
        new SystemDayStatusResponse(snap.tanggalSistem(), snap.dayStatus(), Instant.now()));
  }

  @GetMapping("/status")
  public ResponseEntity<EodStatusResponse> status(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.EOD);
    return ResponseEntity.ok(eodService.status());
  }

  @PostMapping("/run")
  public ResponseEntity<EodMutationResponse> run(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody(required = false) RunEodRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.EOD);
    boolean simulateFailure = request != null && Boolean.TRUE.equals(request.simulateFailure());
    return ResponseEntity.ok(eodService.run(principal.getUser(), simulateFailure));
  }

  @PostMapping("/sod")
  public ResponseEntity<EodMutationResponse> startOfDay(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.EOD);
    return ResponseEntity.ok(eodService.startOfDay(principal.getUser()));
  }
}
