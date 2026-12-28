package com.motokredit.scoring.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.scoring.model.ScoringPesan;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Penolakan validasi Scoring (400). Body respons: {@code message} seperti {@link ApiException}
 * ditambah {@code pesan} (daftar {@link ScoringPesan} BLOCKING) agar UI bisa menandai field.
 */
public class ScoringValidasiException extends ApiException {

  private final List<ScoringPesan> pesan;

  public ScoringValidasiException(String judul, List<ScoringPesan> pesan) {
    super(HttpStatus.BAD_REQUEST, ringkas(judul, pesan));
    this.pesan = List.copyOf(pesan);
  }

  public List<ScoringPesan> getPesan() {
    return pesan;
  }

  private static String ringkas(String judul, List<ScoringPesan> pesan) {
    if (pesan.isEmpty()) {
      return judul;
    }
    String pertama = judul + ": " + pesan.get(0).pesan();
    return pesan.size() == 1 ? pertama : pertama + " (+" + (pesan.size() - 1) + " pesan lain)";
  }
}
