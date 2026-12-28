package com.motokredit.scoring.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.scoring.service.ScoringCalculator;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Seed jsonb di V158 harus sama dengan {@link ScoringParameterDefaults}, dan model jsonb harus
 * bolak-balik lewat Jackson (dipakai Hibernate untuk kolom jsonb).
 */
class ScoringParameterSeedTest {

  private static final String MIGRASI = "db/migration/V158__scoring_kredit.sql";
  private static final String TANDA = "$scoring_param$";

  private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

  @Test
  void seedMigrasiSamaDenganDefault() throws Exception {
    String sql;
    try (InputStream in = getClass().getClassLoader().getResourceAsStream(MIGRASI)) {
      sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    int awal = sql.indexOf(TANDA);
    int akhir = sql.indexOf(TANDA, awal + TANDA.length());
    assertTrue(awal >= 0 && akhir > awal, "Blok seed parameter tidak ditemukan");
    String json = sql.substring(awal + TANDA.length(), akhir);

    ScoringParameterData seed = mapper.readValue(json, ScoringParameterData.class);
    assertEquals(ScoringParameterDefaults.create(), seed);
  }

  @Test
  void modelJsonbBolakBalik() throws Exception {
    ScoringParameterData param = ScoringParameterDefaults.create();
    ScoringInput input =
        new ScoringInput(
            new ScoringInput.DataPemohonInput(
                "Budiman",
                Pekerjaan.PENGUSAHA,
                JenisPemohon.BADAN_USAHA,
                JenisKredit.KONSUMSI,
                new BigDecimal("13000000"),
                "BPKB",
                KepemilikanAgunan.MILIK_PIHAK_LAIN,
                SkemaKredit.KTA),
            null,
            null,
            null,
            List.of(new ScoringInput.IndikatorInput(3, "Lengkap")),
            null,
            null,
            null,
            null);
    ScoringHasil hasil = new ScoringCalculator().hitung(input, param);

    assertEquals(
        param, mapper.readValue(mapper.writeValueAsString(param), ScoringParameterData.class));
    assertEquals(input, mapper.readValue(mapper.writeValueAsString(input), ScoringInput.class));
    assertEquals(hasil, mapper.readValue(mapper.writeValueAsString(hasil), ScoringHasil.class));
  }
}
