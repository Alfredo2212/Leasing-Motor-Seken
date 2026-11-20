package com.motokredit.collector.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.collector.service.CollectorSettingsService;
import com.motokredit.collector.web.dto.CollectorSettingsResponse;
import com.motokredit.collector.web.dto.UpdateCollectorSettingsRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/collector/settings")
public class CollectorSettingsController {

  private final CollectorSettingsService service;

  public CollectorSettingsController(CollectorSettingsService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<CollectorSettingsResponse> get(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.get(principal.getUser()));
  }

  @PutMapping
  public ResponseEntity<CollectorSettingsResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateCollectorSettingsRequest request) {
    return ResponseEntity.ok(service.update(principal.getUser(), request));
  }
}
