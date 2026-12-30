package com.motokredit.suratpk.model;

import com.motokredit.common.web.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

/**
 * Nilai yang akan ditulis ke sheet Inputan, sudah divalidasi sesuai tipe field. Bentuk teks
 * bakunya: angka desimal bertitik ({@code 1500000.50}) dan tanggal ISO ({@code 2026-05-25}).
 */
public final class SuratPkIsian {

  public static final int MAKS_TEKS = 32_767;
  /** Excel hanya menyimpan 15 digit signifikan, sama dengan batas rumus terbilang template. */
  private static final BigDecimal BATAS_ANGKA = new BigDecimal("1000000000000000");

  private static final Pattern POLA_ANGKA = Pattern.compile("-?\\d{1,15}(\\.\\d{1,10})?");
  private static final LocalDate TANGGAL_MIN = LocalDate.of(1900, 3, 1);
  private static final LocalDate TANGGAL_MAKS = LocalDate.of(9999, 12, 31);

  /** Nilai: String, BigDecimal, LocalDate, atau null untuk isian kosong. */
  private final Map<SuratPkField, Object> nilai = new EnumMap<>(SuratPkField.class);

  /** Mengisi dari bentuk teks baku. {@code null} atau kosong berarti field dikosongkan. */
  public SuratPkIsian isi(SuratPkField field, String teks) {
    String bersih = teks == null ? "" : teks.strip();
    if (bersih.isEmpty()) {
      return kosongkan(field);
    }
    switch (field.tipe()) {
      case TEKS -> {
        if (bersih.length() > MAKS_TEKS) {
          throw salah(field, "terlalu panjang.");
        }
        nilai.put(field, bersih);
      }
      case ANGKA -> {
        if (!POLA_ANGKA.matcher(bersih).matches()) {
          throw salah(field, "harus berupa angka.");
        }
        nilai.put(field, new BigDecimal(bersih));
      }
      case TANGGAL -> {
        try {
          isi(field, LocalDate.parse(bersih));
        } catch (DateTimeParseException ex) {
          throw salah(field, "harus berupa tanggal yang valid.");
        }
      }
    }
    return this;
  }

  public SuratPkIsian isi(SuratPkField field, BigDecimal angka) {
    wajibTipe(field, SuratPkTipe.ANGKA);
    if (angka == null) {
      return kosongkan(field);
    }
    if (angka.abs().compareTo(BATAS_ANGKA) >= 0) {
      throw salah(field, "terlalu besar.");
    }
    nilai.put(field, angka);
    return this;
  }

  public SuratPkIsian isi(SuratPkField field, Integer angka) {
    return isi(field, angka == null ? null : BigDecimal.valueOf(angka));
  }

  public SuratPkIsian isi(SuratPkField field, LocalDate tanggal) {
    wajibTipe(field, SuratPkTipe.TANGGAL);
    if (tanggal == null) {
      return kosongkan(field);
    }
    if (tanggal.isBefore(TANGGAL_MIN) || tanggal.isAfter(TANGGAL_MAKS)) {
      throw salah(field, "di luar rentang tanggal yang didukung Excel.");
    }
    nilai.put(field, tanggal);
    return this;
  }

  /** Menandai field sengaja kosong. Untuk {@code J18} ini menimpa rumus salin Alamat KTP. */
  public SuratPkIsian kosongkan(SuratPkField field) {
    nilai.put(field, null);
    return this;
  }

  /** True bila field diisi atau sengaja dikosongkan. */
  public boolean ada(SuratPkField field) {
    return nilai.containsKey(field);
  }

  public boolean terisi(SuratPkField field) {
    return nilai.get(field) != null;
  }

  public String teks(SuratPkField field) {
    wajibTipe(field, SuratPkTipe.TEKS);
    return (String) nilai.get(field);
  }

  public BigDecimal angka(SuratPkField field) {
    wajibTipe(field, SuratPkTipe.ANGKA);
    return (BigDecimal) nilai.get(field);
  }

  public LocalDate tanggal(SuratPkField field) {
    wajibTipe(field, SuratPkTipe.TANGGAL);
    return (LocalDate) nilai.get(field);
  }

  /** Nilai dalam bentuk teks baku, atau null bila kosong. */
  public String bentukBaku(SuratPkField field) {
    Object v = nilai.get(field);
    if (v == null) {
      return null;
    }
    if (v instanceof BigDecimal angka) {
      return angka.stripTrailingZeros().toPlainString();
    }
    return v.toString();
  }

  private static void wajibTipe(SuratPkField field, SuratPkTipe tipe) {
    if (field.tipe() != tipe) {
      throw new IllegalArgumentException(
          "Field " + field.kode() + " bertipe " + field.tipe() + ", bukan " + tipe + ".");
    }
  }

  private static ApiException salah(SuratPkField field, String pesan) {
    return new ApiException(HttpStatus.BAD_REQUEST, field.label() + " " + pesan);
  }
}
