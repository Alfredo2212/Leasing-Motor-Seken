package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.transaksi.service.TransaksiReversalService;
import com.motokredit.transaksi.web.dto.CreateTransaksiReversalRequest;
import com.motokredit.transaksi.web.dto.TransaksiReversalKandidatResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalMutationResponse;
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
@RequestMapping("/api/transaksi/reversal")
public class TransaksiReversalController {

  private final TransaksiReversalService tellerReversalService;
  private final MenuAccessService menuAccessService;

  public TransaksiReversalController(
      TransaksiReversalService tellerReversalService, MenuAccessService menuAccessService) {
    this.tellerReversalService = tellerReversalService;
    this.menuAccessService = menuAccessService;
  }

  /**
   * Lookup detail transaksi sumber. Kode 16 digit tetap untuk teller. Jenis non-teller:
   * {@code jenis} + {@code identifier}.
   */
  @GetMapping("/lookup")
  public ResponseEntity<TransaksiReversalLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "kode", required = false) String kode,
      @RequestParam(value = "jenis", required = false) String jenis,
      @RequestParam(value = "identifier", required = false) String identifier) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_REVERSAL);
    if (jenis != null && !jenis.isBlank()) {
      return ResponseEntity.ok(
          tellerReversalService.lookupJenis(principal.getUser(), jenis, identifier));
    }
    return ResponseEntity.ok(tellerReversalService.lookup(principal.getUser(), kode));
  }

  /**
   * Daftar posting hari ini milik user untuk jenis + identifier. Dipakai UI jika satu identifier
   * menghasilkan lebih dari satu posting.
   */
  @GetMapping("/lookup/kandidat")
  public ResponseEntity<List<TransaksiReversalKandidatResponse>> lookupKandidat(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("jenis") String jenis,
      @RequestParam("identifier") String identifier) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_REVERSAL);
    return ResponseEntity.ok(
        tellerReversalService.listKandidatJenis(principal.getUser(), jenis, identifier));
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
