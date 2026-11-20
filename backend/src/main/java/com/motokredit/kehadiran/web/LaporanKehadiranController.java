package com.motokredit.kehadiran.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.kehadiran.service.LaporanKehadiranService;
import com.motokredit.kehadiran.web.dto.LaporanKehadiranResponse;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pelaporan/kehadiran")
public class LaporanKehadiranController {

  private final LaporanKehadiranService service;

  public LaporanKehadiranController(LaporanKehadiranService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<LaporanKehadiranResponse> query(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(defaultValue = "hari_kerja") String mode,
      @RequestParam(required = false) Long userId) {
    return ResponseEntity.ok(service.query(principal.getUser(), from, to, mode, userId));
  }
}
