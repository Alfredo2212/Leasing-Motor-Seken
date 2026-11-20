package com.xentrix.edge.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "edge.bap")
public class EdgeBapProperties {

  /** Direktori file BAP. Bukan path publik. */
  private String storageDir = "data/edge-bap";

  public String getStorageDir() {
    return storageDir;
  }

  public void setStorageDir(String storageDir) {
    this.storageDir = storageDir;
  }
}
