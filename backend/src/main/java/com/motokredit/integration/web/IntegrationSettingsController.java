package com.motokredit.integration.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.integration.service.IntegrationSettingsService;
import com.motokredit.integration.web.dto.IntegrationSettingsResponse;
import com.motokredit.integration.web.dto.UpdateIntegrationSettingsRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings/integration")
public class IntegrationSettingsController {

  private final IntegrationSettingsService service;

  public IntegrationSettingsController(IntegrationSettingsService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<IntegrationSettingsResponse> get(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.get(principal.getUser()));
  }

  @PutMapping
  public ResponseEntity<IntegrationSettingsResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateIntegrationSettingsRequest request) {
    return ResponseEntity.ok(service.update(principal.getUser(), request));
  }
}
