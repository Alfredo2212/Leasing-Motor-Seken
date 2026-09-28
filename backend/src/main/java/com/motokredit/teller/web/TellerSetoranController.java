package com.motokredit.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.teller.service.TellerSetoranService;
import com.motokredit.teller.web.dto.CreateTellerSetoranRequest;
import com.motokredit.teller.web.dto.TellerDepositResponse;
import com.motokredit.teller.web.dto.TellerRekeningLookupResponse;
import com.motokredit.teller.web.dto.TellerSetoranMutationResponse;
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
@RequestMapping("/api/teller/setoran")
public class TellerSetoranController {

  private final TellerSetoranService tellerSetoranService;
  private final MenuAccessService menuAccessService;

  public TellerSetoranController(
      TellerSetoranService tellerSetoranService, MenuAccessService menuAccessService) {
    this.tellerSetoranService = tellerSetoranService;
    this.menuAccessService = menuAccessService;
  }

  /** Lookup nomor rekening kredit ACTIVE + saldo titipan. */
  @GetMapping("/lookup")
  public ResponseEntity<TellerRekeningLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("norek") String norek) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_SETORAN);
    return ResponseEntity.ok(tellerSetoranService.lookupByNorek(norek));
  }

  /** Histori setoran per kredit (ringkas). */
  @GetMapping
  public ResponseEntity<List<TellerDepositResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("loanContractId") Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_SETORAN);
    return ResponseEntity.ok(tellerSetoranService.listByLoan(loanContractId));
  }

  @PostMapping
  public ResponseEntity<TellerSetoranMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTellerSetoranRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_SETORAN);
    TellerDepositResponse deposit = tellerSetoranService.create(principal.getUser(), request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(
            new TellerSetoranMutationResponse(
                "Setoran berhasil. Saldo titipan diperbarui.", deposit));
  }
}
