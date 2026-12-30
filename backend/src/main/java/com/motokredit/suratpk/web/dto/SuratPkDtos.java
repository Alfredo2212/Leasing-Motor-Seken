package com.motokredit.suratpk.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** DTO Surat PK. */
public final class SuratPkDtos {

  private SuratPkDtos() {}

  public record KreditItem(
      Long id,
      String noReferensi,
      String nomorKontrak,
      String cif,
      String namaNasabah,
      String kodeProduk,
      String status,
      String kodeCabang) {}

  /**
   * @param agunanId agunan yang dipakai, null bila tidak ada atau belum dipilih
   * @param versi 0 bila belum pernah disimpan
   * @param bolehSimpan false untuk user dari cabang lain
   */
  public record Detail(
      KreditItem kredit,
      LocalDate tanggalSistem,
      int jumlahAgunan,
      Long agunanId,
      List<AgunanPilihan> agunan,
      Long nasabahId,
      long versi,
      boolean bolehSimpan,
      String disimpanOleh,
      Instant disimpanPada,
      List<String> pemberitahuan,
      List<Bagian> bagian) {}

  public record AgunanPilihan(Long id, String merkTipe, String nomorPolisi, String nomorBpkb) {}

  public record Bagian(String kode, String label, List<Field> fields) {}

  /**
   * @param nilai bentuk teks baku (angka bertitik desimal, tanggal ISO), null bila kosong
   * @param rumus true bila sel mempertahankan rumus template dan {@code nilai} adalah hasilnya
   * @param nilaiAsli nilai yang dipakai bila overwrite dikembalikan
   * @param asliRumus true bila nilai asli adalah hasil rumus salin Alamat KTP
   * @param ikutTanggal true bila nilai asli diturunkan dari field Tanggal
   * @param diubah true bila ada nilai tersimpan
   * @param manual true bila field tidak punya sumber otomatis
   * @param terkunci true bila field kendaraan menunggu pemilihan agunan
   * @param asliBerubah true bila nilai asli berubah sejak overwrite disimpan
   * @param nilaiAsliLama nilai asli saat overwrite disimpan
   */
  public record Field(
      String kode,
      String label,
      String sel,
      String tipe,
      String jenis,
      String nilai,
      String sumber,
      boolean rumus,
      String nilaiAsli,
      boolean asliRumus,
      boolean ikutTanggal,
      boolean diubah,
      boolean manual,
      boolean wajib,
      boolean kendaraan,
      boolean terkunci,
      boolean asliBerubah,
      String nilaiAsliLama) {}

  /**
   * Hanya field yang diubah di layar yang dikirim.
   *
   * @param nasabahId nasabah yang tampil saat form dimuat
   * @param agunanId agunan yang tampil saat form dimuat
   */
  public record SimpanRequest(
      Long versi, Long nasabahId, Long agunanId, List<Perubahan> perubahan) {}

  /** @param nilai null atau kosong berarti sengaja dikosongkan */
  public record Perubahan(String kode, String nilai, boolean revert) {}

  public record HariTanggal(String teks) {}
}
