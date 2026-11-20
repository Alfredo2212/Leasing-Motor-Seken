package com.motokredit.debitur.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class FileStorageProperties {

  private String fileStoragePathNasabah = "./data/uploads/nasabah";
  private String fileStoragePathAgunan = "./data/uploads/agunan";
  private String fileStoragePathAvatar = "./data/uploads/avatar";
  private String fileStoragePathCompany = "./data/uploads/company";
  private String fileStoragePathAudit = "./data/audit";
  private String fileStoragePathBap = "./data/uploads/bap";
  private String fileStoragePathDenah = "./data/uploads/denah";
  private String fileStoragePathCollector = "./data/uploads/collector";
  private String fileStoragePathPersediaan = "./data/uploads/persediaan";
  private String fotoModelPython = "python";
  private String fotoModelScript = "";

  public String getFileStoragePathNasabah() {
    return fileStoragePathNasabah;
  }

  public void setFileStoragePathNasabah(String fileStoragePathNasabah) {
    this.fileStoragePathNasabah = fileStoragePathNasabah;
  }

  public String getFileStoragePathAgunan() {
    return fileStoragePathAgunan;
  }

  public void setFileStoragePathAgunan(String fileStoragePathAgunan) {
    this.fileStoragePathAgunan = fileStoragePathAgunan;
  }

  public String getFileStoragePathAvatar() {
    return fileStoragePathAvatar;
  }

  public void setFileStoragePathAvatar(String fileStoragePathAvatar) {
    this.fileStoragePathAvatar = fileStoragePathAvatar;
  }

  public String getFileStoragePathCompany() {
    return fileStoragePathCompany;
  }

  public void setFileStoragePathCompany(String fileStoragePathCompany) {
    this.fileStoragePathCompany = fileStoragePathCompany;
  }

  public String getFileStoragePathAudit() {
    return fileStoragePathAudit;
  }

  public void setFileStoragePathAudit(String fileStoragePathAudit) {
    this.fileStoragePathAudit = fileStoragePathAudit;
  }

  public String getFileStoragePathBap() {
    return fileStoragePathBap;
  }

  public void setFileStoragePathBap(String fileStoragePathBap) {
    this.fileStoragePathBap = fileStoragePathBap;
  }

  public String getFileStoragePathDenah() {
    return fileStoragePathDenah;
  }

  public void setFileStoragePathDenah(String fileStoragePathDenah) {
    this.fileStoragePathDenah = fileStoragePathDenah;
  }

  public String getFileStoragePathCollector() {
    return fileStoragePathCollector;
  }

  public void setFileStoragePathCollector(String fileStoragePathCollector) {
    this.fileStoragePathCollector = fileStoragePathCollector;
  }

  public String getFileStoragePathPersediaan() {
    return fileStoragePathPersediaan;
  }

  public void setFileStoragePathPersediaan(String fileStoragePathPersediaan) {
    this.fileStoragePathPersediaan = fileStoragePathPersediaan;
  }

  public String getFotoModelPython() {
    return fotoModelPython;
  }

  public void setFotoModelPython(String fotoModelPython) {
    this.fotoModelPython = fotoModelPython;
  }

  public String getFotoModelScript() {
    return fotoModelScript;
  }

  public void setFotoModelScript(String fotoModelScript) {
    this.fotoModelScript = fotoModelScript;
  }
}
