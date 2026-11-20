package com.motokredit.otorisasi.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.otorisasi.service.OtorisasiEmailSettingsService;
import com.motokredit.otorisasi.web.dto.OtorisasiEmailSettingsResponse;
import com.motokredit.otorisasi.web.dto.UpdateOtorisasiEmailSettingsRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/otorisasi/email-settings")
public class OtorisasiEmailSettingsController {

  private final OtorisasiEmailSettingsService service;

  public OtorisasiEmailSettingsController(OtorisasiEmailSettingsService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<OtorisasiEmailSettingsResponse> get(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.get(principal.getUser()));
  }

  @PutMapping
  public ResponseEntity<OtorisasiEmailSettingsResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateOtorisasiEmailSettingsRequest request) {
    return ResponseEntity.ok(service.update(principal.getUser(), request));
  }
}
