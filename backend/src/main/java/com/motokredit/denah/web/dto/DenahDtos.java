package com.motokredit.denah.web.dto;

import java.time.Instant;
import java.util.List;

public final class DenahDtos {

  private DenahDtos() {}

  public record ListItem(long debiturId, String cif, String namaLengkap, boolean aktif) {}

  public record SlotView(
      String jenis,
      String label,
      String alamat,
      Double lat,
      Double lng,
      boolean punyaFoto,
      boolean aktif,
      boolean punyaMap,
      Instant mapGeneratedAt,
      Long titikId) {}

  public record TambahanView(
      long id,
      String label,
      String alamatTeks,
      Double lat,
      Double lng,
      boolean punyaFoto,
      boolean aktif,
      boolean punyaMap,
      Instant mapGeneratedAt) {}

  public record Detail(
      long debiturId, String cif, String namaLengkap, List<SlotView> slot, List<TambahanView> tambahan) {}

  public record AktifRequest(Boolean aktif) {}

  public record TambahanRequest(String label, String alamatTeks, Double lat, Double lng, Boolean aktif) {}

  public record GenerateResult(String message, int dibuat, int dilewati, int tanpaKoordinat) {}

  public record PushPoint(
      String ref, long debiturId, String cif, String label, double lat, double lng, String fotoBase64) {}
}
