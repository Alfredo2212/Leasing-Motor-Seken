package com.motokredit.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.teller.service.TellerPenarikanService;
import com.motokredit.teller.web.dto.CreateTellerPenarikanRequest;
import com.motokredit.teller.web.dto.TellerPenarikanMutationResponse;
import com.motokredit.teller.web.dto.TellerRekeningLookupResponse;
import com.motokredit.teller.web.dto.TellerWithdrawalResponse;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/teller/penarikan")
public class TellerPenarikanController {

  private final TellerPenarikanService tellerPenarikanService;
  private final MenuAccessService menuAccessService;

  public TellerPenarikanController(
      TellerPenarikanService tellerPenarikanService, MenuAccessService menuAccessService) {
    this.tellerPenarikanService = tellerPenarikanService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/lookup")
  public ResponseEntity<TellerRekeningLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("norek") String norek) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENARIKAN);
    return ResponseEntity.ok(tellerPenarikanService.lookupByNorek(norek));
  }

  @GetMapping("/bank-options")
  public ResponseEntity<List<com.motokredit.master.coa.web.dto.CoaNodeResponse>> bankOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENARIKAN);
    return ResponseEntity.ok(
        tellerPenarikanService.listBankOptions(principal.getUser().getId()));
  }

  @GetMapping
  public ResponseEntity<List<TellerWithdrawalResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("loanContractId") Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENARIKAN);
    return ResponseEntity.ok(tellerPenarikanService.listByLoan(loanContractId));
  }

  @PostMapping
  public ResponseEntity<TellerPenarikanMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTellerPenarikanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENARIKAN);
    TellerPenarikanMutationResponse body =
        tellerPenarikanService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
