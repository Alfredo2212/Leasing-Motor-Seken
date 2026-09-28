package com.motokredit.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.teller.service.TellerReversalService;
import com.motokredit.teller.web.dto.CreateTellerReversalRequest;
import com.motokredit.teller.web.dto.TellerReversalEligibleResponse;
import com.motokredit.teller.web.dto.TellerReversalMutationResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teller/reversal")
public class TellerReversalController {

  private final TellerReversalService tellerReversalService;
  private final MenuAccessService menuAccessService;

  public TellerReversalController(
      TellerReversalService tellerReversalService, MenuAccessService menuAccessService) {
    this.tellerReversalService = tellerReversalService;
    this.menuAccessService = menuAccessService;
  }

  /** List setoran POSTED hari ini milik login, belum REVERSED / belum MENUNGGU reverse. */
  @GetMapping("/eligible")
  public ResponseEntity<List<TellerReversalEligibleResponse>> listEligible(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_REVERSAL);
    return ResponseEntity.ok(tellerReversalService.listEligible(principal.getUser()));
  }

  /**
   * Reverse penuh + alasan. Dalam limit → POSTED; overlimit → REMOTE (MENUNGGU) atau MEJA
   * (Setuju + POSTED). Bukti selalu tercatat di teller_deposit_reversals.
   */
  @PostMapping
  public ResponseEntity<TellerReversalMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody CreateTellerReversalRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_REVERSAL);
    TellerReversalMutationResponse body =
        tellerReversalService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
