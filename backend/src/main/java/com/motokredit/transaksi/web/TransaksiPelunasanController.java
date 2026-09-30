package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.transaksi.service.TransaksiPelunasanService;
import com.motokredit.transaksi.web.dto.CreateTransaksiPelunasanRequest;
import com.motokredit.transaksi.web.dto.TransaksiPelunasanMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiPelunasanPreviewResponse;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transaksi/pelunasan")
public class TransaksiPelunasanController {

  private final MenuAccessService menuAccessService;
  private final TransaksiPelunasanService pelunasanService;

  public TransaksiPelunasanController(
      MenuAccessService menuAccessService, TransaksiPelunasanService pelunasanService) {
    this.menuAccessService = menuAccessService;
    this.pelunasanService = pelunasanService;
  }

  @GetMapping("/preview")
  public ResponseEntity<TransaksiPelunasanPreviewResponse> preview(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam String norek,
      @RequestParam(required = false) BigDecimal penaltyPct) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PELUNASAN_DIPERCEPAT);
    return ResponseEntity.ok(pelunasanService.preview(norek, penaltyPct));
  }

  @PostMapping
  public ResponseEntity<TransaksiPelunasanMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTransaksiPelunasanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PELUNASAN_DIPERCEPAT);
    return ResponseEntity.ok(pelunasanService.create(principal.getUser(), request));
  }
}
