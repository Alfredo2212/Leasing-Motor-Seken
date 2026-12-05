package com.motokredit.pembukuan.persediaan.service;

import com.motokredit.common.web.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;

/**
 * Aturan stok Lainnya untuk tambah / jual. Nominal jurnal = harga total yang diketik, bukan
 * kuantitas × harga satuan lama.
 */
public final class PersediaanLainnyaMutasi {

  public enum Arah {
    TAMBAH,
    JUAL
  }

  public record Hasil(int kuantitas, BigDecimal harga) {}

  private PersediaanLainnyaMutasi() {}

  public static Arah parseArah(String raw) {
    String v = raw == null ? "" : raw.trim().toUpperCase();
    if ("TAMBAH".equals(v)) {
      return Arah.TAMBAH;
    }
    if ("JUAL".equals(v)) {
      return Arah.JUAL;
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, "Arah posting harus Tambah atau Jual.");
  }

  /** Kosong = wajib otorisasi. Sama dengan limit = masih dalam limit. */
  public static boolean wajibOtorisasi(BigDecimal limit, BigDecimal hargaTotal) {
    if (limit == null) {
      return true;
    }
    return hargaTotal.compareTo(limit) > 0;
  }

  public static Hasil hitung(
      Integer qtyNowRaw, BigDecimal hargaNowRaw, Arah arah, Integer qtyDelta, BigDecimal hargaTotal) {
    if (arah == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Arah posting harus Tambah atau Jual.");
    }
    if (qtyDelta == null || qtyDelta < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kuantitas wajib diisi (minimal 1).");
    }
    BigDecimal delta = requireHargaTotal(hargaTotal);
    int qtyNow = qtyNowRaw == null ? 0 : qtyNowRaw;
    BigDecimal hargaNow = hargaNowRaw == null ? BigDecimal.ZERO : hargaNowRaw;
    if (arah == Arah.JUAL && qtyNow <= 0 && hargaNow.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Stok dan harga sudah habis. Hanya penambahan yang dapat dilakukan.");
    }
    if (arah == Arah.TAMBAH) {
      return new Hasil(qtyNow + qtyDelta, scale(hargaNow.add(delta)));
    }
    if (qtyDelta > qtyNow) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kuantitas jual melebihi stok.");
    }
    if (delta.compareTo(hargaNow) > 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Harga jual melebihi harga stok.");
    }
    int nextQty = qtyNow - qtyDelta;
    BigDecimal nextHarga = hargaNow.subtract(delta);
    if (nextQty == 0 && nextHarga.compareTo(BigDecimal.ZERO) != 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Penjualan seluruh stok harus memakai seluruh sisa harga.");
    }
    if (nextQty > 0 && nextHarga.compareTo(BigDecimal.valueOf(nextQty)) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Sisa harga minimal Rp 1 per barang yang tersisa.");
    }
    return new Hasil(nextQty, scale(nextHarga));
  }

  private static BigDecimal requireHargaTotal(BigDecimal nominal) {
    if (nominal == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Harga total wajib diisi.");
    }
    if (nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Harga total harus lebih dari 0.");
    }
    if (nominal.stripTrailingZeros().scale() > 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Harga total harus bilangan bulat (tanpa sen).");
    }
    return nominal.setScale(0, RoundingMode.UNNECESSARY);
  }

  private static BigDecimal scale(BigDecimal value) {
    return value.setScale(2, RoundingMode.UNNECESSARY);
  }
}
