package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.transaksi.service.TransaksiSetoranService;
import com.motokredit.transaksi.web.dto.CreateTransaksiSetoranRequest;
import com.motokredit.transaksi.web.dto.TransaksiDepositResponse;
import com.motokredit.transaksi.web.dto.TransaksiRekeningLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiSetoranMutationResponse;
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
@RequestMapping("/api/transaksi/setoran")
public class TransaksiSetoranController {

  private final TransaksiSetoranService tellerSetoranService;
  private final MenuAccessService menuAccessService;

  public TransaksiSetoranController(
      TransaksiSetoranService tellerSetoranService, MenuAccessService menuAccessService) {
    this.tellerSetoranService = tellerSetoranService;
    this.menuAccessService = menuAccessService;
  }

  /** Lookup nomor rekening kredit ACTIVE + saldo titipan. */
  @GetMapping("/lookup")
  public ResponseEntity<TransaksiRekeningLookupResponse> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("norek") String norek) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_SETORAN);
    return ResponseEntity.ok(tellerSetoranService.lookupByNorek(norek));
  }

  /** Dropdown bank (leaf L5 turunan induk Non Tunai) untuk setoran Non Tunai. */
  @GetMapping("/bank-options")
  public ResponseEntity<List<com.motokredit.master.coa.web.dto.CoaNodeResponse>> bankOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_SETORAN);
    return ResponseEntity.ok(
        tellerSetoranService.listBankTransferOptions(principal.getUser().getId()));
  }

  /** Histori setoran per kredit (ringkas). */
  @GetMapping
  public ResponseEntity<List<TransaksiDepositResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("loanContractId") Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_SETORAN);
    return ResponseEntity.ok(tellerSetoranService.listByLoan(loanContractId));
  }

  /**
   * Setoran: dalam limit → POSTED; overlimit → REMOTE (MENUNGGU) atau MEJA (Setuju + POSTED).
   * Body opsional overlimit: assigneeUserId, jalur, password (MEJA).
   */
  @PostMapping
  public ResponseEntity<TransaksiSetoranMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTransaksiSetoranRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_SETORAN);
    TransaksiSetoranMutationResponse body =
        tellerSetoranService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
