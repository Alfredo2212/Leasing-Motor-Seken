package com.motokredit.collection.web.dto;

/** Mode sumber data list JTO berdasarkan as-of vs tanggal sistem. */
public final class JtoAsOfMode {

  public static final String LIVE = "LIVE";
  public static final String PROJECTION = "PROJECTION";
  public static final String SNAPSHOT = "SNAPSHOT";

  private JtoAsOfMode() {}
}
