package com.motokredit.loan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.loan.service.LoanContractService;
import com.motokredit.loan.web.dto.CreateLoanContractRequest;
import com.motokredit.loan.web.dto.LoanContractListItemResponse;
import com.motokredit.loan.web.dto.LoanContractMutationResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import com.motokredit.loan.web.dto.UpdateLoanContractRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kredit")
public class LoanContractController {

  private final LoanContractService loanContractService;
  private final MenuAccessService menuAccessService;

  public LoanContractController(
      LoanContractService loanContractService, MenuAccessService menuAccessService) {
    this.loanContractService = loanContractService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping
  public ResponseEntity<List<LoanContractListItemResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.KREDIT);
    return ResponseEntity.ok(loanContractService.list());
  }

  @GetMapping("/{id}")
  public ResponseEntity<LoanContractResponse> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.KREDIT);
    return ResponseEntity.ok(loanContractService.get(id));
  }

  @PostMapping
  public ResponseEntity<LoanContractMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody CreateLoanContractRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.KREDIT);
    LoanContractResponse created = loanContractService.create(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new LoanContractMutationResponse(
            "Draft kredit berhasil disimpan. No. Ref: " + created.noReferensiInternal(),
            created));
  }

  @PutMapping("/{id}")
  public ResponseEntity<LoanContractMutationResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody UpdateLoanContractRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.KREDIT);
    LoanContractResponse updated = loanContractService.update(id, request);
    return ResponseEntity.ok(
        new LoanContractMutationResponse("Draft kredit berhasil diubah.", updated));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Map<String, String>> delete(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.KREDIT);
    loanContractService.delete(id);
    return ResponseEntity.ok(Map.of("message", "Draft kredit berhasil dihapus."));
  }
}
