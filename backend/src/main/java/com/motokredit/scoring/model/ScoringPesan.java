package com.motokredit.scoring.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Pesan validasi.
 *
 * @param field path input yang bermasalah (mis. {@code konsumsi.usulanPlafon},
 *     {@code character[2].skala}); {@code null} bila tidak terkait satu field
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScoringPesan(SeverityPesan severity, String field, String pesan) {

  public static ScoringPesan blocking(String field, String pesan) {
    return new ScoringPesan(SeverityPesan.BLOCKING, field, pesan);
  }

  public static ScoringPesan warning(String field, String pesan) {
    return new ScoringPesan(SeverityPesan.WARNING, field, pesan);
  }

  @JsonIgnore
  public boolean isBlocking() {
    return severity == SeverityPesan.BLOCKING;
  }
}
