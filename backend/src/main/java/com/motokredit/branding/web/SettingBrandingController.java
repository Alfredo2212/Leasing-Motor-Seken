package com.motokredit.branding.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.branding.service.CompanyBrandingService;
import com.motokredit.branding.web.dto.BrandingMutationResponse;
import com.motokredit.branding.web.dto.BrandingResponse;
import com.motokredit.branding.web.dto.UpdateBrandingRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/setting/branding")
public class SettingBrandingController {

  private final CompanyBrandingService brandingService;
  private final MenuAccessService menuAccessService;

  public SettingBrandingController(
      CompanyBrandingService brandingService, MenuAccessService menuAccessService) {
    this.brandingService = brandingService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping
  public ResponseEntity<BrandingResponse> get(
      @AuthenticationPrincipal AppUserDetails principal) {
    requireAccess(principal);
    return ResponseEntity.ok(brandingService.get());
  }

  @PutMapping
  public ResponseEntity<BrandingMutationResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateBrandingRequest request) {
    requireAccess(principal);
    BrandingResponse updated = brandingService.update(request);
    return ResponseEntity.ok(
        new BrandingMutationResponse("Pengaturan sistem disimpan.", updated));
  }

  @PostMapping("/logo")
  public ResponseEntity<BrandingMutationResponse> uploadLogo(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart("logo") MultipartFile logo) {
    requireAccess(principal);
    BrandingResponse updated = brandingService.uploadLogo(logo);
    return ResponseEntity.ok(
        new BrandingMutationResponse("Logo berhasil diunggah.", updated));
  }

  @DeleteMapping("/logo")
  public ResponseEntity<BrandingMutationResponse> deleteLogo(
      @AuthenticationPrincipal AppUserDetails principal) {
    requireAccess(principal);
    BrandingResponse updated = brandingService.deleteLogo();
    return ResponseEntity.ok(
        new BrandingMutationResponse("Logo dihapus. Tampilan kembali ke default.", updated));
  }

  @PostMapping("/login-background")
  public ResponseEntity<BrandingMutationResponse> uploadLoginBackground(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart("loginBackground") MultipartFile loginBackground) {
    requireAccess(principal);
    BrandingResponse updated = brandingService.uploadLoginBackground(loginBackground);
    return ResponseEntity.ok(
        new BrandingMutationResponse("Gambar latar login berhasil diunggah.", updated));
  }

  @DeleteMapping("/login-background")
  public ResponseEntity<BrandingMutationResponse> deleteLoginBackground(
      @AuthenticationPrincipal AppUserDetails principal) {
    requireAccess(principal);
    BrandingResponse updated = brandingService.deleteLoginBackground();
    return ResponseEntity.ok(
        new BrandingMutationResponse(
            "Gambar latar login dihapus. Tampilan kembali ke default.", updated));
  }

  private void requireAccess(AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.SETTING_SISTEM);
  }
}