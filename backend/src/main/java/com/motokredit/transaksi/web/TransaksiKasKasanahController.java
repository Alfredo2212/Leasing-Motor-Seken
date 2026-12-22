package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.master.transaksi.web.dto.KasTellerSaldoResponse;
import com.motokredit.transaksi.service.TransaksiKasKasanahService;
import com.motokredit.transaksi.web.dto.CreateTransaksiKasKasanahRequest;
import com.motokredit.transaksi.web.dto.KasKasanahVaultResponse;
import com.motokredit.transaksi.web.dto.TransaksiKasKasanahMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiKasKasanahResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transaksi/kas-kasanah")
public class TransaksiKasKasanahController {

  private final TransaksiKasKasanahService tellerKasKasanahService;
  private final MasterTransaksiService masterTransaksiService;
  private final MenuAccessService menuAccessService;

  public TransaksiKasKasanahController(
      TransaksiKasKasanahService tellerKasKasanahService,
      MasterTransaksiService masterTransaksiService,
      MenuAccessService menuAccessService) {
    this.tellerKasKasanahService = tellerKasKasanahService;
    this.masterTransaksiService = masterTransaksiService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/saldo")
  public ResponseEntity<KasTellerSaldoResponse> saldo(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_KAS_KASANAH);
    return ResponseEntity.ok(
        masterTransaksiService.getKasKasanahSaldo(principal.getUser().getId()));
  }

  @GetMapping("/vault")
  public ResponseEntity<KasKasanahVaultResponse> vault(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_KAS_KASANAH);
    return ResponseEntity.ok(tellerKasKasanahService.vaultHome(principal.getUser()));
  }

  @GetMapping
  public ResponseEntity<List<TransaksiKasKasanahResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_KAS_KASANAH);
    return ResponseEntity.ok(
        tellerKasKasanahService.listHistori(principal.getUser().getId()));
  }

  @PostMapping
  public ResponseEntity<TransaksiKasKasanahMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTransaksiKasKasanahRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_KAS_KASANAH);
    TransaksiKasKasanahMutationResponse body =
        tellerKasKasanahService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
