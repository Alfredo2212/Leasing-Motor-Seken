package com.motokredit.cabang.web.dto;

import com.motokredit.cabang.domain.MasterCabang;

public record MasterCabangResponse(
    String kodeCabang,
    String nama,
    boolean aktif,
    boolean namaTerkunci,
    boolean dapatDinonaktifkan) {

  public static MasterCabangResponse of(MasterCabang row, boolean namaTerkunci) {
    String kode = row.getKodeCabang();
    return new MasterCabangResponse(
        kode, row.getNama(), row.isAktif(), namaTerkunci, !"001".equals(kode));
  }
}
