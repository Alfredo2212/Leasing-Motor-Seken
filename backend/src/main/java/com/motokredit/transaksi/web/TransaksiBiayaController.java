package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.transaksi.service.TransaksiBiayaService;
import com.motokredit.transaksi.web.dto.CreateTransaksiBiayaRequest;
import com.motokredit.transaksi.web.dto.TransaksiBiayaMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiExpenseResponse;
import com.motokredit.transaksi.web.dto.TransaksiRekeningLookupResponse;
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
@RequestMapping("/api/transaksi/biaya")
public class TransaksiBiayaController {

  private final TransaksiBiayaService tellerBiayaService;
  private final MenuAccessService menuAccessService;

  public TransaksiBiayaController(
      TransaksiBiayaService tellerBiayaService, MenuAccessService menuAccessService) {
    this.tellerBiayaService = tellerBiayaService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/lookup")
  public ResponseEntity<TransaksiRekeningLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("norek") String norek) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_BIAYA);
    return ResponseEntity.ok(tellerBiayaService.lookupByNorek(norek));
  }

  @GetMapping("/bank-options")
  public ResponseEntity<List<com.motokredit.master.coa.web.dto.CoaNodeResponse>> bankOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_BIAYA);
    return ResponseEntity.ok(tellerBiayaService.listBankOptions(principal.getUser().getId()));
  }

  @GetMapping("/sumber-options")
  public ResponseEntity<List<com.motokredit.master.coa.web.dto.CoaNodeResponse>> sumberOptions(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "norek", required = false) String norek,
      @RequestParam(value = "coaBankLeafId", required = false) Long coaBankLeafId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_BIAYA);
    return ResponseEntity.ok(
        tellerBiayaService.listSumberOptions(
            principal.getUser().getId(), norek, coaBankLeafId));
  }

  @GetMapping
  public ResponseEntity<List<TransaksiExpenseResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "loanContractId", required = false) Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_BIAYA);
    return ResponseEntity.ok(
        tellerBiayaService.listHistori(principal.getUser().getId(), loanContractId));
  }

  @PostMapping
  public ResponseEntity<TransaksiBiayaMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTransaksiBiayaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_BIAYA);
    TransaksiBiayaMutationResponse body =
        tellerBiayaService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
