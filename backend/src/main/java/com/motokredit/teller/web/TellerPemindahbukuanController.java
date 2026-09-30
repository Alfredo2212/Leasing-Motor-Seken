package com.motokredit.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.teller.service.TellerPemindahbukuanService;
import com.motokredit.teller.web.dto.CreateTellerPemindahbukuanRequest;
import com.motokredit.teller.web.dto.TellerPemindahbukuanMutationResponse;
import com.motokredit.teller.web.dto.TellerRekeningLookupResponse;
import com.motokredit.teller.web.dto.TellerTransferResponse;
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
@RequestMapping("/api/teller/pemindahbukuan")
public class TellerPemindahbukuanController {

  private final TellerPemindahbukuanService tellerPemindahbukuanService;
  private final MenuAccessService menuAccessService;

  public TellerPemindahbukuanController(
      TellerPemindahbukuanService tellerPemindahbukuanService,
      MenuAccessService menuAccessService) {
    this.tellerPemindahbukuanService = tellerPemindahbukuanService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/lookup")
  public ResponseEntity<TellerRekeningLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("norek") String norek) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PEMINDAHBUKUAN);
    return ResponseEntity.ok(tellerPemindahbukuanService.lookupByNorek(norek));
  }

  @GetMapping
  public ResponseEntity<List<TellerTransferResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("loanContractId") Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PEMINDAHBUKUAN);
    return ResponseEntity.ok(tellerPemindahbukuanService.listByLoan(loanContractId));
  }

  @PostMapping
  public ResponseEntity<TellerPemindahbukuanMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTellerPemindahbukuanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_PEMINDAHBUKUAN);
    TellerPemindahbukuanMutationResponse body =
        tellerPemindahbukuanService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
