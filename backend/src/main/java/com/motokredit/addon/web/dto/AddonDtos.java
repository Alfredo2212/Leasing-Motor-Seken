package com.motokredit.addon.web.dto;

import java.time.Instant;
import java.util.List;

public final class AddonDtos {

  private AddonDtos() {}

  public record Ringkasan(boolean bolehKelola, List<Paket> paket) {}

  /** {@code diaktifkanPada} null bila tanpa lisensi; {@code versi} null bila belum dipasang. */
  public record Paket(
      String nama,
      Instant diaktifkanPada,
      String versi,
      Instant dipasangPada,
      String dipasangOleh,
      List<Fitur> fitur) {}

  public record Fitur(String kode, String label, boolean aktif, String alasan) {}

  public record AktivasiRequest(String token) {}

  public record Hasil(String pesan, Ringkasan ringkasan) {}
}
