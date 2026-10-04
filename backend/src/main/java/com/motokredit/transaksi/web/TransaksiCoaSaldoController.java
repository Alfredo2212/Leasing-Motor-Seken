package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.master.transaksi.web.dto.KasTellerSaldoResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Saldo leaf COA (bank/giro) untuk strip Non Tunai di menu transaksi. */
@RestController
@RequestMapping("/api/transaksi/coa")
public class TransaksiCoaSaldoController {

  private final MasterTransaksiService masterTransaksiService;
  private final MenuAccessService menuAccessService;

  public TransaksiCoaSaldoController(
      MasterTransaksiService masterTransaksiService, MenuAccessService menuAccessService) {
    this.masterTransaksiService = masterTransaksiService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/{coaId}/saldo")
  public ResponseEntity<KasTellerSaldoResponse> saldo(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long coaId) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.TRANSAKSI_PENARIKAN,
        MenuCodes.TRANSAKSI_BIAYA,
        MenuCodes.TRANSAKSI_SETORAN,
        MenuCodes.TRANSAKSI_PENDAPATAN,
        MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    return ResponseEntity.ok(masterTransaksiService.getCoaLeafSaldo(coaId));
  }
}
