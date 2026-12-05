package com.motokredit.cabang.web.dto;

import com.motokredit.cabang.domain.MasterCabang;

public record MasterCabangResponse(
    String kodeCabang,
    String nama,
    String pengurus,
    String noSkPengurus,
    String telpKantor,
    String alamat,
    boolean aktif,
    boolean namaTerkunci,
    boolean dapatDinonaktifkan) {

  public static MasterCabangResponse of(MasterCabang row, boolean namaTerkunci) {
    String kode = row.getKodeCabang();
    return new MasterCabangResponse(
        kode,
        row.getNama(),
        row.getPengurus(),
        row.getNoSkPengurus(),
        row.getTelpKantor(),
        row.getAlamat(),
        row.isAktif(),
        namaTerkunci,
        !"001".equals(kode));
  }
}
