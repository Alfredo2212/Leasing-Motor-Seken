package com.motokredit.agunan.web.dto;

import java.util.List;

/**
 * Hasil baca saja sebelum simpan agunan. {@code conflict} false berarti tidak ada dialog.
 * Simpan tidak ditolak dari hasil ini.
 */
public record AgunanGandaCheckResponse(
    boolean conflict, int jumlah, List<AgunanGandaMatchResponse> matches) {

  public static AgunanGandaCheckResponse tidakAda() {
    return new AgunanGandaCheckResponse(false, 0, List.of());
  }
}
