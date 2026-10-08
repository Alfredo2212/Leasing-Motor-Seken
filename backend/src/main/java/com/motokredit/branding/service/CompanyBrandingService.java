package com.motokredit.branding.service;

import com.motokredit.branding.domain.CompanyBranding;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.web.dto.BrandingResponse;
import com.motokredit.branding.web.dto.UpdateBrandingRequest;
import com.motokredit.common.web.ApiException;
import java.util.regex.Pattern;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CompanyBrandingService {

  public static final String PUBLIC_LOGO_URL = "/api/public/branding/logo";
  public static final String PUBLIC_LOGIN_BG_URL = "/api/public/branding/login-background";

  private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

  private final CompanyBrandingRepository repository;
  private final CompanyBrandingStorageService storageService;

  public CompanyBrandingService(
      CompanyBrandingRepository repository,
      CompanyBrandingStorageService storageService) {
    this.repository = repository;
    this.storageService = storageService;
  }

  @Transactional(readOnly = true)
  public BrandingResponse get() {
    return toResponse(requireSettings());
  }

  @Transactional
  public BrandingResponse update(UpdateBrandingRequest request) {
    CompanyBranding row = requireSettings();
    row.setNamaSistem(blankToNull(request.namaSistem()));
    row.setNamaPdf(blankToNull(request.namaPdf()));
    row.setTagline(blankToNull(request.tagline()));
    row.setColorPrimary(normalizeColor(request.colorPrimary(), "Warna primer harus format #RRGGBB"));
    row.setColorSidebar(normalizeColor(request.colorSidebar(), "Warna sidebar harus format #RRGGBB"));
    row.setAlamat(blankToNull(request.alamat()));
    row.setTelepon(blankToNull(request.telepon()));
    row.setEmailPerusahaan(blankToNull(request.emailPerusahaan()));
    row.setEmailIt(blankToNull(request.emailIt()));
    if (request.kopSuratAktif() != null) {
      row.setKopSuratAktif(request.kopSuratAktif());
    }
    row.touchUpdatedAt();
    return toResponse(repository.save(row));
  }

  @Transactional
  public BrandingResponse uploadLogo(MultipartFile file) {
    CompanyBranding row = requireSettings();
    String oldPath = row.getLogoPath();
    String newPath = storageService.storeLogo(file);
    row.setLogoPath(newPath);
    row.touchUpdatedAt();
    BrandingResponse response = toResponse(repository.save(row));
    if (oldPath != null && !oldPath.equals(newPath)) {
      storageService.deleteFile(oldPath);
    }
    return response;
  }

  @Transactional
  public BrandingResponse deleteLogo() {
    CompanyBranding row = requireSettings();
    String oldPath = row.getLogoPath();
    row.setLogoPath(null);
    row.touchUpdatedAt();
    BrandingResponse response = toResponse(repository.save(row));
    storageService.deleteFile(oldPath);
    return response;
  }

  @Transactional
  public BrandingResponse uploadLoginBackground(MultipartFile file) {
    CompanyBranding row = requireSettings();
    String oldPath = row.getLoginBgPath();
    String newPath = storageService.storeLoginBackground(file);
    row.setLoginBgPath(newPath);
    row.touchUpdatedAt();
    BrandingResponse response = toResponse(repository.save(row));
    if (oldPath != null && !oldPath.equals(newPath)) {
      storageService.deleteFile(oldPath);
    }
    return response;
  }

  @Transactional
  public BrandingResponse deleteLoginBackground() {
    CompanyBranding row = requireSettings();
    String oldPath = row.getLoginBgPath();
    row.setLoginBgPath(null);
    row.touchUpdatedAt();
    BrandingResponse response = toResponse(repository.save(row));
    storageService.deleteFile(oldPath);
    return response;
  }

  @Transactional(readOnly = true)
  public Resource loadLogo() {
    CompanyBranding row = requireSettings();
    return storageService.load(row.getLogoPath());
  }

  @Transactional(readOnly = true)
  public String logoPathOrNull() {
    return requireSettings().getLogoPath();
  }

  @Transactional(readOnly = true)
  public Resource loadLoginBackground() {
    CompanyBranding row = requireSettings();
    return storageService.load(row.getLoginBgPath());
  }

  @Transactional(readOnly = true)
  public String loginBgPathOrNull() {
    return requireSettings().getLoginBgPath();
  }

  private CompanyBranding requireSettings() {
    return repository
        .findById(CompanyBranding.SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Pengaturan branding belum di-seed."));
  }

  private BrandingResponse toResponse(CompanyBranding row) {
    boolean hasLogo = row.getLogoPath() != null && !row.getLogoPath().isBlank();
    boolean hasLoginBg = row.getLoginBgPath() != null && !row.getLoginBgPath().isBlank();
    return new BrandingResponse(
        row.getNamaSistem(),
        row.getNamaPdf(),
        row.getTagline(),
        row.getColorPrimary(),
        row.getColorSidebar(),
        row.getAlamat(),
        row.getTelepon(),
        row.getEmailPerusahaan(),
        row.getEmailIt(),
        row.isKopSuratAktif(),
        hasLogo,
        hasLoginBg,
        hasLogo ? PUBLIC_LOGO_URL : null,
        hasLoginBg ? PUBLIC_LOGIN_BG_URL : null,
        row.getUpdatedAt());
  }

  private static String blankToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private static String normalizeColor(String color, String invalidMessage) {
    String trimmed = blankToNull(color);
    if (trimmed == null) {
      return null;
    }
    String upper = trimmed.toUpperCase();
    if (!HEX_COLOR.matcher(upper).matches()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, invalidMessage);
    }
    return upper;
  }
}
