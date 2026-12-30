package com.motokredit.suratpk.service;

import com.motokredit.suratpk.model.SuratPkMappingTersimpan;
import com.motokredit.suratpk.repo.SuratPkMappingRepository;
import java.util.List;

class MemoriSuratPkMappingRepository implements SuratPkMappingRepository {

  SuratPkMappingTersimpan isi = SuratPkMappingTersimpan.KOSONG;
  boolean disalip;

  @Override
  public SuratPkMappingTersimpan baca() {
    return isi;
  }

  @Override
  public boolean simpan(SuratPkMappingTersimpan d, long versiLama) {
    if (disalip || isi.versi() != versiLama) {
      return false;
    }
    isi =
        new SuratPkMappingTersimpan(
            versiLama + 1, d.penyimpanId(), d.disimpanPada(), List.copyOf(d.baris()));
    return true;
  }
}
