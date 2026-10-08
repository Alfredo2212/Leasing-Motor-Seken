package com.motokredit.transaksi.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.transaksi.service.ManualDebetService;
import com.motokredit.transaksi.web.dto.ManualDebetExecuteRequest;
import com.motokredit.transaksi.web.dto.ManualDebetExecuteResponse;
import com.motokredit.transaksi.web.dto.ManualDebetListResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/proses/manual-debet")
public class ManualDebetController {

  private final MenuAccessService menuAccessService;
  private final ManualDebetService manualDebetService;

  public ManualDebetController(
      MenuAccessService menuAccessService, ManualDebetService manualDebetService) {
    this.menuAccessService = menuAccessService;
    this.manualDebetService = manualDebetService;
  }

  @GetMapping
  public ResponseEntity<ManualDebetListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate tglFrom,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate tglTo,
      @RequestParam(required = false) Integer minHariTunggak,
      @RequestParam(required = false) Short kol,
      @RequestParam(required = false) Short kolCif) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MANUAL_DEBET_ANGSURAN);
    return ResponseEntity.ok(
        manualDebetService.listEligible(search, tglFrom, tglTo, minHariTunggak, kol, kolCif));
  }

  @PostMapping("/execute")
  public ResponseEntity<ManualDebetExecuteResponse> execute(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody ManualDebetExecuteRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MANUAL_DEBET_ANGSURAN);
    return ResponseEntity.ok(
        manualDebetService.execute(request.scheduleIds(), principal.getUser().getId()));
  }
}
