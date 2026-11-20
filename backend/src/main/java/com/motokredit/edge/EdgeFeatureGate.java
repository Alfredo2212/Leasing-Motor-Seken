package com.motokredit.edge;

import com.motokredit.common.web.ApiException;
import com.motokredit.license.service.LicenseService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Gerbang fitur yang membutuhkan lisensi EDGE. Pesan UI/API Bahasa Indonesia.
 */
@Component
public class EdgeFeatureGate implements EdgeLicenseCheck {

  public static final String MESSAGE_NOT_LICENSED =
      "Lisensi EDGE belum aktif. Aktifkan di Pengaturan → Lisensi.";

  private final LicenseService licenseService;

  public EdgeFeatureGate(LicenseService licenseService) {
    this.licenseService = licenseService;
  }

  @Override
  public boolean isEdgeLicensed() {
    return licenseService.isEdgeLicensed();
  }

  public void requireEdgeLicensed() {
    if (!isEdgeLicensed()) {
      throw new ApiException(HttpStatus.FORBIDDEN, MESSAGE_NOT_LICENSED);
    }
  }
}
