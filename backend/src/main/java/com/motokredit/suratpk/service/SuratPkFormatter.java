package com.motokredit.suratpk.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Menyusun teks gabungan untuk sheet Inputan. Nama hari dan bulan ditulis tetap agar tidak
 * bergantung pada locale server. Semua method mengembalikan {@code null} bila tidak ada data.
 */
public final class SuratPkFormatter {

  private static final String[] HARI = {
    "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
  };
  private static final String[] BULAN = {
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
  };
  private static final String[] SATUAN = {
    "nol", "satu", "dua", "tiga", "empat", "lima",
    "enam", "tujuh", "delapan", "sembilan", "sepuluh", "sebelas"
  };

  /** Tanggal jatuh tempo yang dipecah untuk AD8, AF8, dan AJ8. */
  public record JatuhTempo(int hari, String bulan, String tahun) {}

  private SuratPkFormatter() {}

  /** Contoh: {@code Senin tanggal dua puluh lima bulan Mei tahun dua ribu dua puluh enam}. */
  public static String hariTanggal(LocalDate tanggal) {
    if (tanggal == null) {
      return null;
    }
    return HARI[tanggal.getDayOfWeek().getValue() - 1]
        + " tanggal "
        + terbilang(tanggal.getDayOfMonth())
        + " bulan "
        + namaBulan(tanggal)
        + " tahun "
        + terbilang(tanggal.getYear());
  }

  /** Contoh: {@code 06 Maret 1964}. */
  public static String tanggalPanjang(LocalDate tanggal) {
    if (tanggal == null) {
      return null;
    }
    int hari = tanggal.getDayOfMonth();
    return (hari < 10 ? "0" : "") + hari + " " + namaBulan(tanggal) + " " + tanggal.getYear();
  }

  /** Contoh: {@code Tanjung, 06 Maret 1964}. */
  public static String tempatTanggalLahir(String tempat, LocalDate tanggal) {
    return gabung(", ", bersih(tempat), tanggalPanjang(tanggal));
  }

  /**
   * Contoh: {@code JL. Mawar RT/RW : 001/006 Kelurahan/Desa Ranai Kota Kecamatan Bunguran Timur
   * Kabupaten Natuna}. {@code kabKota} sudah memuat awalan Kabupaten/Kota dari master wilayah.
   * Bagian yang kosong dilewati.
   */
  public static String alamat(
      String alamat, String rt, String rw, String kelurahan, String kecamatan, String kabKota) {
    String rtBersih = bersih(rt);
    String rwBersih = bersih(rw);
    String rtRw =
        rtBersih == null && rwBersih == null
            ? null
            : "RT/RW : " + atauStrip(rtBersih) + "/" + atauStrip(rwBersih);
    return gabung(
        " ",
        bersih(alamat),
        rtRw,
        awali("Kelurahan/Desa ", kelurahan),
        awali("Kecamatan ", kecamatan),
        bersih(kabKota));
  }

  public static String merkTipe(String merk, String tipe) {
    return gabung(" ", bersih(merk), bersih(tipe));
  }

  /** Contoh: {@code Wirausaha - Perdagangan}. */
  public static String pekerjaan(String status, String bidang) {
    return gabung(" - ", bersih(status), bersih(bidang));
  }

  public static JatuhTempo jatuhTempo(LocalDate tanggal) {
    if (tanggal == null) {
      return null;
    }
    return new JatuhTempo(
        tanggal.getDayOfMonth(), namaBulan(tanggal), String.valueOf(tanggal.getYear()));
  }

  static String terbilang(int n) {
    if (n < 0 || n > 999_999) {
      throw new IllegalArgumentException("Angka di luar rentang terbilang: " + n);
    }
    if (n < 12) {
      return SATUAN[n];
    }
    if (n < 20) {
      return SATUAN[n - 10] + " belas";
    }
    if (n < 100) {
      return kelompok(n, 10, SATUAN[n / 10] + " puluh");
    }
    if (n < 200) {
      return kelompok(n, 100, "seratus");
    }
    if (n < 1000) {
      return kelompok(n, 100, SATUAN[n / 100] + " ratus");
    }
    if (n < 2000) {
      return kelompok(n, 1000, "seribu");
    }
    return kelompok(n, 1000, terbilang(n / 1000) + " ribu");
  }

  private static String kelompok(int n, int pembagi, String depan) {
    int sisa = n % pembagi;
    return sisa == 0 ? depan : depan + " " + terbilang(sisa);
  }

  private static String namaBulan(LocalDate tanggal) {
    return BULAN[tanggal.getMonthValue() - 1];
  }

  private static String awali(String awalan, String nilai) {
    String b = bersih(nilai);
    return b == null ? null : awalan + b;
  }

  private static String atauStrip(String nilai) {
    return nilai == null ? "-" : nilai;
  }

  private static String gabung(String pemisah, String... bagian) {
    List<String> ada = new ArrayList<>();
    for (String b : bagian) {
      if (b != null) {
        ada.add(b);
      }
    }
    return ada.isEmpty() ? null : String.join(pemisah, ada);
  }

  private static String bersih(String nilai) {
    if (nilai == null) {
      return null;
    }
    String b = nilai.strip().replaceAll("\\s+", " ");
    return b.isEmpty() ? null : b;
  }
}
