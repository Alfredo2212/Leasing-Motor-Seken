package com.motokredit.license.web;

import com.motokredit.license.service.LicenseService;
import com.motokredit.license.web.dto.LicenseStatusResponse;
import com.motokredit.license.web.dto.UnlockLicenseRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/license")
public class PublicLicenseController {

  private final LicenseService licenseService;

  public PublicLicenseController(LicenseService licenseService) {
    this.licenseService = licenseService;
  }

  @GetMapping("/status")
  public ResponseEntity<LicenseStatusResponse> status() {
    return ResponseEntity.ok(licenseService.status());
  }

  @PostMapping("/unlock")
  public ResponseEntity<LicenseStatusResponse> unlock(@Valid @RequestBody UnlockLicenseRequest request) {
    return ResponseEntity.ok(licenseService.unlock(request.token()));
  }
}
