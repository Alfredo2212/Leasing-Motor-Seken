package com.motokredit.otorisasi.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.common.web.ApiException;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Pasangan Dr/Cr dry-run Persediaan dari snapshot otor. Tidak menulis jurnal.
 *
 * <p>Arah sama dengan posting Setuju: tambah/jual ({@code PersediaanMutasiPoster}), Δ harga dan
 * convert ({@code OtorisasiPersediaanService}).
 */
final class PersediaanJurnalPreviewPlan {

  static final String GROUP_KEY = "PERSEDIAAN";
  static final String KET_TAMBAH = "Persediaan — tambah stok";
  static final String KET_JUAL = "Persediaan — jual stok";
  static final String KET_ADJUST = "Persediaan — penyesuaian harga";
  static final String KET_CONVERT = "Persediaan — convert ke Agunan";
  static final String NONE_TANPA_DELTA =
      "Pengkinian Persediaan tanpa perubahan harga — tidak ada jurnal Δ.";

  private PersediaanJurnalPreviewPlan() {}

  record Pair(
      Long debetId,
      Long kreditId,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser,
      String eventType) {}

  record Outcome(Pair pair, String noneMessage) {
    static Outcome ofPair(Pair pair) {
      return new Outcome(pair, null);
    }

    static Outcome none(String message) {
      return new Outcome(null, message);
    }

    boolean hasPair() {
      return pair != null;
    }
  }

  /**
   * @param mutasiKeterangan keterangan baris hidup; kosong → {@code Persediaan #id}
   */
  static Outcome fromSnapshot(Map<String, Object> map, String mutasiKeterangan) {
    if (map == null || map.isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot otorisasi Persediaan tidak valid.");
    }
    String subjek = map.get("subjek") == null ? "" : String.valueOf(map.get("subjek")).trim();
    return switch (subjek) {
      case "PERSEDIAAN_MUTASI" -> mutasi(map, mutasiKeterangan);
      case "PERSEDIAAN_CONVERT" -> convert(map);
      case "PERSEDIAAN" -> adjust(map);
      default ->
          Outcome.none(
              "Preview jurnal Persediaan tidak tersedia untuk snapshot ini.");
    };
  }

  private static Outcome mutasi(Map<String, Object> map, String mutasiKeterangan) {
    Long coaPersediaanId = toLong(map.get("coaPersediaanId"));
    Long lawanId = toLong(map.get("coaLawanId"));
    boolean jual = "JUAL".equalsIgnoreCase(text(map.get("arah")));
    Long debetId = jual ? lawanId : coaPersediaanId;
    Long kreditId = jual ? coaPersediaanId : lawanId;
    BigDecimal nominal = requireNominal(map.get("hargaTotal"), "Snapshot posting stok tidak memuat harga.");
    Long id = toLong(map.get("persediaanId"));
    String ketUser = keteranganUser(mutasiKeterangan, id);
    return Outcome.ofPair(
        new Pair(
            debetId,
            kreditId,
            nominal,
            jual ? KET_JUAL : KET_TAMBAH,
            ketUser,
            JournalEventTypes.PERSEDIAAN_MUTASI));
  }

  private static Outcome convert(Map<String, Object> map) {
    Long debetId = toLong(map.get("coaTitipanId"));
    if (debetId == null) {
      debetId = toLong(map.get("coaDebetKeluarId"));
    }
    Long kreditId = toLong(map.get("coaKreditPersediaanId"));
    BigDecimal nominal = requireNominal(map.get("harga"), "Snapshot convert tidak memuat harga stok.");
    Long id = toLong(map.get("persediaanId"));
    String ketUser = "Convert Persediaan #" + (id == null ? "" : id) + " → Agunan";
    return Outcome.ofPair(
        new Pair(
            debetId,
            kreditId,
            nominal,
            KET_CONVERT,
            ketUser,
            JournalEventTypes.PERSEDIAAN_CONVERT));
  }

  private static Outcome adjust(Map<String, Object> map) {
    BigDecimal lama = toBd(map.get("hargaLama"));
    BigDecimal baru = toBd(map.get("hargaBaru"));
    if (lama == null || baru == null || lama.compareTo(baru) == 0) {
      return Outcome.none(NONE_TANPA_DELTA);
    }
    BigDecimal delta = baru.subtract(lama);
    boolean naik = delta.signum() > 0;
    Long coaDebet = toLong(map.get("coaDebetId"));
    Long coaKredit = toLong(map.get("coaKreditId"));
    Long debetId = naik ? coaDebet : coaKredit;
    Long kreditId = naik ? coaKredit : coaDebet;
    Long id = toLong(map.get("persediaanId"));
    return Outcome.ofPair(
        new Pair(
            debetId,
            kreditId,
            delta.abs(),
            KET_ADJUST,
            "Δ harga Persediaan #" + (id == null ? "" : id),
            JournalEventTypes.PERSEDIAAN_ADJUST));
  }

  static String keteranganUser(String keterangan, Long persediaanId) {
    if (keterangan != null && !keterangan.isBlank()) {
      return keterangan.trim();
    }
    return persediaanId == null ? "Persediaan" : "Persediaan #" + persediaanId;
  }

  private static BigDecimal requireNominal(Object raw, String message) {
    BigDecimal nominal = toBd(raw);
    if (nominal == null || nominal.signum() <= 0) {
      throw new ApiException(HttpStatus.CONFLICT, message);
    }
    return nominal;
  }

  static Long toLong(Object v) {
    if (v == null) {
      return null;
    }
    if (v instanceof Number n) {
      return n.longValue();
    }
    String text = String.valueOf(v).trim();
    if (text.isEmpty()) {
      return null;
    }
    try {
      return Long.valueOf(text);
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private static BigDecimal toBd(Object v) {
    if (v == null) {
      return null;
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    if (v instanceof Number n) {
      return new BigDecimal(n.toString());
    }
    String text = String.valueOf(v).trim();
    if (text.isEmpty()) {
      return null;
    }
    try {
      return new BigDecimal(text);
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private static String text(Object v) {
    return v == null ? "" : String.valueOf(v).trim();
  }
}
