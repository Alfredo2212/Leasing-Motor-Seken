package com.motokredit.cabang.web.dto;

import jakarta.validation.constraints.Size;

/** Nama, profil cabang, dan/atau status aktif. Field null = tidak diubah. */
public record UpdateMasterCabangRequest(
    @Size(max = 128, message = "Nama cabang maksimal 128 karakter") String nama,
    Boolean aktif,
    @Size(max = 128, message = "Nama pengurus maksimal 128 karakter") String pengurus,
    @Size(max = 64, message = "No SK pengurus maksimal 64 karakter") String noSkPengurus,
    @Size(max = 100, message = "Telp kantor maksimal 100 karakter") String telpKantor,
    @Size(max = 300, message = "Alamat maksimal 300 karakter") String alamat) {

  /** Pembaruan parsial: hanya nama dan/atau status aktif. */
  public UpdateMasterCabangRequest(String nama, Boolean aktif) {
    this(nama, aktif, null, null, null, null);
  }
}
