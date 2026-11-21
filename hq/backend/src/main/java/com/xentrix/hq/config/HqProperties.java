package com.xentrix.hq.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "hq")
public class HqProperties {

  /** Path private key PEM (hanya mesin HQ). */
  private String licensePrivateKey = "../../tools/license/private.pem";

  /** Folder arsip patch / full (PHASE 17.3). */
  private String packageArchiveDir = "../../releases/patches";

  public String getLicensePrivateKey() {
    return licensePrivateKey;
  }

  public void setLicensePrivateKey(String licensePrivateKey) {
    this.licensePrivateKey = licensePrivateKey;
  }

  public String getPackageArchiveDir() {
    return packageArchiveDir;
  }

  public void setPackageArchiveDir(String packageArchiveDir) {
    this.packageArchiveDir = packageArchiveDir;
  }
}
