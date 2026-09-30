package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.transaksi.service.TransaksiPenarikanService;
import com.motokredit.transaksi.web.dto.CreateTransaksiPenarikanRequest;
import com.motokredit.transaksi.web.dto.TransaksiPenarikanMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiRekeningLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiWithdrawalResponse;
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
@RequestMapping("/api/transaksi/penarikan")
public class TransaksiPenarikanController {

  private final TransaksiPenarikanService tellerPenarikanService;
  private final MenuAccessService menuAccessService;

  public TransaksiPenarikanController(
      TransaksiPenarikanService tellerPenarikanService, MenuAccessService menuAccessService) {
    this.tellerPenarikanService = tellerPenarikanService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/lookup")
  public ResponseEntity<TransaksiRekeningLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("norek") String norek) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PENARIKAN);
    return ResponseEntity.ok(tellerPenarikanService.lookupByNorek(norek));
  }

  @GetMapping("/bank-options")
  public ResponseEntity<List<com.motokredit.master.coa.web.dto.CoaNodeResponse>> bankOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PENARIKAN);
    return ResponseEntity.ok(
        tellerPenarikanService.listBankOptions(principal.getUser().getId()));
  }

  @GetMapping
  public ResponseEntity<List<TransaksiWithdrawalResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("loanContractId") Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PENARIKAN);
    return ResponseEntity.ok(tellerPenarikanService.listByLoan(loanContractId));
  }

  @PostMapping
  public ResponseEntity<TransaksiPenarikanMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTransaksiPenarikanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PENARIKAN);
    TransaksiPenarikanMutationResponse body =
        tellerPenarikanService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
