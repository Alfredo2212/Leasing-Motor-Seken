package com.motokredit.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.teller.service.TellerReversalService;
import com.motokredit.teller.web.dto.CreateTellerReversalRequest;
import com.motokredit.teller.web.dto.TellerReversalLookupResponse;
import com.motokredit.teller.web.dto.TellerReversalMutationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

  /** Lookup detail transaksi sumber by kode penuh (16 digit). */
  @GetMapping("/lookup")
  public ResponseEntity<TellerReversalLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal, @RequestParam("kode") String kode) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_REVERSAL);
    return ResponseEntity.ok(tellerReversalService.lookup(principal.getUser(), kode));
  }

  /**
   * Reverse by kode + alasan. Dalam limit → POSTED; overlimit → REMOTE/MEJA. Bukti di
   * teller_reversals (txn_code=14).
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
