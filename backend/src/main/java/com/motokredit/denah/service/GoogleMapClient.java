package com.motokredit.denah.service;

/** Outbound Google Routes + Maps Static. Routes boleh gagal; Static wajib untuk simpan PNG. */
public interface GoogleMapClient {

  /** Null bila Routes gagal atau tidak mengembalikan polyline. */
  String encodedPolyline(String apiKey, double alat, double alng, double blat, double blng);

  byte[] staticMapPng(
      String apiKey, double alat, double alng, double blat, double blng, String encodedPath);
}
