package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.transaksi.service.TransaksiLedgerLokalService;
import com.motokredit.transaksi.web.dto.CreateTransaksiLedgerLokalRequest;
import com.motokredit.transaksi.web.dto.LedgerLokalDemandHintResponse;
import com.motokredit.transaksi.web.dto.LedgerLokalDepositoHintResponse;
import com.motokredit.transaksi.web.dto.LedgerLokalPersediaanHintResponse;
import com.motokredit.transaksi.web.dto.LedgerLokalTabunganHintResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transaksi/ledger-lokal")
public class TransaksiLedgerLokalController {

  private final TransaksiLedgerLokalService tellerLedgerLokalService;
  private final MenuAccessService menuAccessService;

  public TransaksiLedgerLokalController(
      TransaksiLedgerLokalService tellerLedgerLokalService, MenuAccessService menuAccessService) {
    this.tellerLedgerLokalService = tellerLedgerLokalService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping
  public ResponseEntity<List<TransaksiLedgerLokalResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    return ResponseEntity.ok(
        tellerLedgerLokalService.listHistori(principal.getUser().getId()));
  }

  /** Leaf COA picker — hide Kas Teller sibling / assign teller lain. */
  @GetMapping("/coa-leaves")
  public ResponseEntity<List<CoaNodeResponse>> coaLeaves(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    return ResponseEntity.ok(
        tellerLedgerLokalService.listCoaLeavesForPicker(principal.getUser().getId()));
  }

  /**
   * Hint UI buka/tutup demand-deposit (Tabungan | Giro) untuk satu leaf COA.
   *
   * <p>Choice: one generic {@code /demand-hint} (jenis + flags) shared by Tabungan & Giro;
   * {@code /tabungan-hint} kept as thin FE-compat wrapper over the same helper.
   */
  @GetMapping("/demand-hint/{coaId}")
  public ResponseEntity<LedgerLokalDemandHintResponse> demandHint(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long coaId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    return ResponseEntity.ok(tellerLedgerLokalService.demandHint(coaId));
  }

  /** FE-compat: hint Tabungan (wrapper {@link #demandHint}). */
  @GetMapping("/tabungan-hint/{coaId}")
  public ResponseEntity<LedgerLokalTabunganHintResponse> tabunganHint(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long coaId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    return ResponseEntity.ok(tellerLedgerLokalService.tabunganHint(coaId));
  }

  /** Hint UI penempatan/pencairan Rincian ABA Deposito untuk satu leaf COA. */
  @GetMapping("/deposito-hint/{coaId}")
  public ResponseEntity<LedgerLokalDepositoHintResponse> depositoHint(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long coaId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    return ResponseEntity.ok(tellerLedgerLokalService.depositoHint(coaId));
  }

  /** Hint UI jual tunai kendaraan untuk satu leaf COA di bawah Persediaan Kendaraan. */
  @GetMapping("/persediaan-hint/{coaId}")
  public ResponseEntity<LedgerLokalPersediaanHintResponse> persediaanHint(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long coaId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    return ResponseEntity.ok(tellerLedgerLokalService.persediaanHint(coaId));
  }

  @PostMapping
  public ResponseEntity<TransaksiLedgerLokalMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTransaksiLedgerLokalRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    TransaksiLedgerLokalMutationResponse body =
        tellerLedgerLokalService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
