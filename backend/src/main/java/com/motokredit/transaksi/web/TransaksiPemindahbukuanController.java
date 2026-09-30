package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.transaksi.service.TransaksiPemindahbukuanService;
import com.motokredit.transaksi.web.dto.CreateTransaksiPemindahbukuanRequest;
import com.motokredit.transaksi.web.dto.TransaksiPemindahbukuanMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiRekeningLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiTransferResponse;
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
@RequestMapping("/api/transaksi/pemindahbukuan")
public class TransaksiPemindahbukuanController {

  private final TransaksiPemindahbukuanService tellerPemindahbukuanService;
  private final MenuAccessService menuAccessService;

  public TransaksiPemindahbukuanController(
      TransaksiPemindahbukuanService tellerPemindahbukuanService,
      MenuAccessService menuAccessService) {
    this.tellerPemindahbukuanService = tellerPemindahbukuanService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/lookup")
  public ResponseEntity<TransaksiRekeningLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("norek") String norek) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PEMINDAHBUKUAN);
    return ResponseEntity.ok(tellerPemindahbukuanService.lookupByNorek(norek));
  }

  @GetMapping
  public ResponseEntity<List<TransaksiTransferResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("loanContractId") Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PEMINDAHBUKUAN);
    return ResponseEntity.ok(tellerPemindahbukuanService.listByLoan(loanContractId));
  }

  @PostMapping
  public ResponseEntity<TransaksiPemindahbukuanMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTransaksiPemindahbukuanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PEMINDAHBUKUAN);
    TransaksiPemindahbukuanMutationResponse body =
        tellerPemindahbukuanService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
