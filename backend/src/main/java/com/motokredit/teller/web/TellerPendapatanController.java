package com.motokredit.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.teller.service.TellerPendapatanService;
import com.motokredit.teller.web.dto.CreateTellerPendapatanRequest;
import com.motokredit.teller.web.dto.TellerIncomeResponse;
import com.motokredit.teller.web.dto.TellerPendapatanMutationResponse;
import com.motokredit.teller.web.dto.TellerRekeningLookupResponse;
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
@RequestMapping("/api/teller/pendapatan")
public class TellerPendapatanController {

  private final TellerPendapatanService tellerPendapatanService;
  private final MenuAccessService menuAccessService;

  public TellerPendapatanController(
      TellerPendapatanService tellerPendapatanService, MenuAccessService menuAccessService) {
    this.tellerPendapatanService = tellerPendapatanService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/lookup")
  public ResponseEntity<TellerRekeningLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("norek") String norek) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENDAPATAN);
    return ResponseEntity.ok(tellerPendapatanService.lookupByNorek(norek));
  }

  @GetMapping("/bank-options")
  public ResponseEntity<List<com.motokredit.master.coa.web.dto.CoaNodeResponse>> bankOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENDAPATAN);
    return ResponseEntity.ok(
        tellerPendapatanService.listBankOptions(principal.getUser().getId()));
  }

  @GetMapping("/penempatan-options")
  public ResponseEntity<List<com.motokredit.master.coa.web.dto.CoaNodeResponse>> penempatanOptions(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "norek", required = false) String norek,
      @RequestParam(value = "coaBankLeafId", required = false) Long coaBankLeafId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENDAPATAN);
    return ResponseEntity.ok(
        tellerPendapatanService.listPenempatanOptions(
            principal.getUser().getId(), norek, coaBankLeafId));
  }

  @GetMapping
  public ResponseEntity<List<TellerIncomeResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "loanContractId", required = false) Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENDAPATAN);
    return ResponseEntity.ok(
        tellerPendapatanService.listHistori(principal.getUser().getId(), loanContractId));
  }

  @PostMapping
  public ResponseEntity<TellerPendapatanMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTellerPendapatanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PENDAPATAN);
    TellerPendapatanMutationResponse body =
        tellerPendapatanService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
