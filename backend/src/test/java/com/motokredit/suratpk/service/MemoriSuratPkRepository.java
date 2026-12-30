package com.motokredit.suratpk.service;

import com.motokredit.suratpk.model.SuratPkTersimpan;
import com.motokredit.suratpk.repo.SuratPkRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pengganti repository dengan aturan versi yang sama. */
class MemoriSuratPkRepository implements SuratPkRepository {

  final Map<Long, SuratPkTersimpan> isi = new HashMap<>();
  /** Meniru simpanan lain yang masuk di antara pembacaan dan penulisan. */
  boolean disalip;

  @Override
  public Optional<SuratPkTersimpan> cari(long kreditId) {
    return Optional.ofNullable(isi.get(kreditId));
  }

  @Override
  public boolean simpan(SuratPkTersimpan d, long versiLama) {
    SuratPkTersimpan lama = isi.get(d.kreditId());
    if (disalip || (lama == null ? 0 : lama.versi()) != versiLama) {
      return false;
    }
    isi.put(
        d.kreditId(),
        new SuratPkTersimpan(
            d.kreditId(), d.nasabahId(), d.agunanId(), d.nasabahDiganti(), versiLama + 1,
            d.penyimpanId(), d.disimpanPada(), List.copyOf(d.nilai())));
    return true;
  }

  @Override
  public void buangNilaiNasabah(
      long kreditId, long versiLama, long nasabahBaru, Collection<String> kode) {
    SuratPkTersimpan d = isi.get(kreditId);
    if (d == null || d.versi() != versiLama) {
      return;
    }
    isi.put(
        kreditId,
        new SuratPkTersimpan(
            kreditId, nasabahBaru, d.agunanId(), true, versiLama + 1, d.penyimpanId(),
            d.disimpanPada(), d.nilai().stream().filter(n -> !kode.contains(n.kode())).toList()));
  }
}
