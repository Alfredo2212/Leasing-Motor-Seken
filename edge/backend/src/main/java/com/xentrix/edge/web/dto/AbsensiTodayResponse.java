package com.xentrix.edge.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AbsensiTodayResponse(
    LocalDate tanggal,
    String state,
    Instant masukAt,
    Instant pulangAt,
    String kodeCabangMasuk,
    String kodeCabangPulang,
    List<KehadiranPointView> points) {

  public record KehadiranPointView(
      String kodeCabang,
      double lat,
      double lng,
      int radiusM,
      String jamMasuk,
      String jamPulang) {}
}
