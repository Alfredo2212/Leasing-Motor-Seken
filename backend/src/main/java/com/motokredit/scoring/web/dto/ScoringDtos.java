package com.motokredit.scoring.web.dto;

import com.motokredit.scoring.model.ScoringHasil;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringPesan;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * DTO Scoring Kredit. Body POST/PUT/hitung adalah {@link ScoringInput}; body PUT parameter adalah
 * {@link ScoringParameterData}.
 */
public final class ScoringDtos {

  private ScoringDtos() {}

  /** {@code totalSkor} dan {@code kesimpulan} null selama Rekap belum lengkap. */
  public record ListItem(
      long id,
      String nomorScoring,
      String status,
      String namaPemohon,
      BigDecimal nominalPermohonan,
      BigDecimal totalSkor,
      String kesimpulan,
      String kodeCabang,
      Long createdByUserId,
      String createdByName,
      Instant createdAt,
      Instant updatedAt,
      Instant finalizedAt) {}

  public record PageResponse(List<ListItem> items, long total, int page, int size) {}

  /**
   * @param parameter salinan parameter milik record (bukan parameter global saat ini)
   * @param pesan hasil validasi level final atas data tersimpan (untuk tampilan live)
   */
  public record Detail(
      long id,
      String nomorScoring,
      String status,
      String namaPemohon,
      BigDecimal nominalPermohonan,
      BigDecimal totalSkor,
      String kesimpulan,
      String kodeCabang,
      Long createdByUserId,
      String createdByName,
      Instant createdAt,
      Instant updatedAt,
      Instant finalizedAt,
      ScoringInput input,
      ScoringParameterData parameter,
      ScoringHasil hasil,
      List<ScoringPesan> pesan) {}

  /** @param bisaDifinalkan tidak ada pesan BLOCKING */
  public record HitungResponse(
      ScoringHasil hasil, List<ScoringPesan> pesan, boolean bisaDifinalkan) {}

  public record ParameterResponse(
      ScoringParameterData data, Long updatedBy, String updatedByName, Instant updatedAt) {}
}
