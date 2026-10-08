package com.motokredit.branding.web;

import com.motokredit.branding.service.CompanyBrandingService;
import com.motokredit.branding.web.dto.BrandingResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ImageMediaTypes;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/branding")
public class PublicBrandingController {

  private final CompanyBrandingService brandingService;

  public PublicBrandingController(CompanyBrandingService brandingService) {
    this.brandingService = brandingService;
  }

  @GetMapping
  public ResponseEntity<BrandingResponse> get() {
    return ResponseEntity.ok(brandingService.get());
  }

  @GetMapping("/logo")
  public ResponseEntity<Resource> logo() {
    String path = brandingService.logoPathOrNull();
    if (path == null || path.isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Logo belum diunggah");
    }
    Resource resource = brandingService.loadLogo();
    return ResponseEntity.ok()
        .contentType(ImageMediaTypes.fromPathOrFilename(path))
        .body(resource);
  }

  @GetMapping("/login-background")
  public ResponseEntity<Resource> loginBackground() {
    String path = brandingService.loginBgPathOrNull();
    if (path == null || path.isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Gambar latar login belum diunggah");
    }
    Resource resource = brandingService.loadLoginBackground();
    return ResponseEntity.ok()
        .contentType(ImageMediaTypes.fromPathOrFilename(path))
        .body(resource);
  }
}
