package com.motokredit.debitur.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class FileStorageProperties {

  private String fileStoragePath = "./data/uploads";

  public String getFileStoragePath() {
    return fileStoragePath;
  }

  public void setFileStoragePath(String fileStoragePath) {
    this.fileStoragePath = fileStoragePath;
  }
}
