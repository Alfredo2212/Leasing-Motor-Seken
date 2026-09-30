package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.transaksi.service.TransaksiReversalService;
import com.motokredit.transaksi.web.dto.CreateTransaksiReversalRequest;
import com.motokredit.transaksi.web.dto.TransaksiReversalLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalMutationResponse;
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
@RequestMapping("/api/transaksi/reversal")
public class TransaksiReversalController {

  private final TransaksiReversalService tellerReversalService;
  private final MenuAccessService menuAccessService;

  public TransaksiReversalController(
      TransaksiReversalService tellerReversalService, MenuAccessService menuAccessService) {
    this.tellerReversalService = tellerReversalService;
    this.menuAccessService = menuAccessService;
  }

  /** Lookup detail transaksi sumber by kode penuh (16 digit). */
  @GetMapping("/lookup")
  public ResponseEntity<TransaksiReversalLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal, @RequestParam("kode") String kode) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_REVERSAL);
    return ResponseEntity.ok(tellerReversalService.lookup(principal.getUser(), kode));
  }

  /**
   * Reverse by kode + alasan. Dalam limit → POSTED; overlimit → REMOTE/MEJA. Bukti di
   * transaksi_reversals (txn_code=14).
   */
  @PostMapping
  public ResponseEntity<TransaksiReversalMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody CreateTransaksiReversalRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_REVERSAL);
    TransaksiReversalMutationResponse body =
        tellerReversalService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
