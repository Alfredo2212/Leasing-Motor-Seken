package com.motokredit.master.coa.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.coa.service.CoaWarnaService;
import com.motokredit.master.coa.web.dto.CoaWarnaResponse;
import com.motokredit.master.coa.web.dto.UpdateCoaWarnaRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/coa/warna")
public class CoaWarnaController {

  private final CoaWarnaService coaWarnaService;
  private final MenuAccessService menuAccessService;

  public CoaWarnaController(CoaWarnaService coaWarnaService, MenuAccessService menuAccessService) {
    this.coaWarnaService = coaWarnaService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping
  public ResponseEntity<CoaWarnaResponse> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    // Read-only: master editor + laporan yang menampilkan warna akun
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.MASTER_PEMBUKUAN,
        MenuCodes.LAPORAN_NERACA,
        MenuCodes.LAPORAN_LABA_RUGI);
    return ResponseEntity.ok(coaWarnaService.list());
  }

  @PutMapping
  public ResponseEntity<?> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateCoaWarnaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    CoaWarnaResponse data = coaWarnaService.update(request);
    return ResponseEntity.ok(Map.of("message", "Warna COA berhasil disimpan.", "data", data));
  }

  @PostMapping("/reset")
  public ResponseEntity<?> resetDefaults(@AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    CoaWarnaResponse data = coaWarnaService.resetDefaults();
    return ResponseEntity.ok(
        Map.of("message", "Warna COA dikembalikan ke default.", "data", data));
  }
}
