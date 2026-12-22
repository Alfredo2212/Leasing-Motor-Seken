package com.motokredit.eod.service;

import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.eod.domain.KasKasanahDenominasiEodSnapshot;
import com.motokredit.eod.repo.KasKasanahDenominasiEodSnapshotRepository;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.KasKasanahDenominasiStok;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.KasKasanahDenominasiStokRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * PHASE 5 — Bekukan posisi qty denominasi Kas Kasanah per cabang pada tanggal bisnis yang ditutup
 * EOD. Snapshot immutable; transaksi hari berikutnya hanya mengubah stok live.
 *
 * <p>Cabang tanpa baris stok → qty 0. Cabang {@code 000} tidak di-snapshot (bukan vault). Persist
 * hanya dipanggil di jalur sukses EOD dalam transaksi yang sama; gagal/rollback tidak
 * meninggalkan baris parsial.
 */
@Service
public class KasKasanahDenominasiEodSnapshotService {

  private final MasterCabangRepository cabangRepository;
  private final KasKasanahDenominasiRepository denominasiRepository;
  private final KasKasanahDenominasiStokRepository stokRepository;
  private final KasKasanahDenominasiEodSnapshotRepository snapshotRepository;

  public KasKasanahDenominasiEodSnapshotService(
      MasterCabangRepository cabangRepository,
      KasKasanahDenominasiRepository denominasiRepository,
      KasKasanahDenominasiStokRepository stokRepository,
      KasKasanahDenominasiEodSnapshotRepository snapshotRepository) {
    this.cabangRepository = cabangRepository;
    this.denominasiRepository = denominasiRepository;
    this.stokRepository = stokRepository;
    this.snapshotRepository = snapshotRepository;
  }

  public record Result(int cabang, int pecahan, int rows, List<KasKasanahDenominasiEodSnapshot> pending) {

    public String stepsToken() {
      return "DENOM_SNAP=OK cabang=" + cabang + " pecahan=" + pecahan + " rows=" + rows;
    }
  }

  /**
   * Bangun snapshot in-memory dari stok live saat ini. Tidak menulis DB — biar persist di jalur
   * sukses setelah gate/neraca agar gagal EOD tidak menyisakan baris.
   */
  public Result run(LocalDate businessDate) {
    List<KasKasanahDenominasi> pecahan = denominasiRepository.findAllByOrderByNilaiDesc();
    List<String> cabangs =
        cabangRepository.findAllByOrderByKodeCabangAsc().stream()
            .map(MasterCabang::getKodeCabang)
            .filter(kode -> kode != null && !"000".equals(kode))
            .toList();

    Map<String, Integer> qtyByCabangPecahanId = loadQtyIndex();
    List<KasKasanahDenominasiEodSnapshot> pending = new ArrayList<>();

    for (String kodeCabang : cabangs) {
      for (KasKasanahDenominasi row : pecahan) {
        int qty =
            qtyByCabangPecahanId.getOrDefault(qtyKey(kodeCabang, row.getId()), 0);
        KasKasanahDenominasiEodSnapshot snap = new KasKasanahDenominasiEodSnapshot();
        snap.setBusinessDate(businessDate);
        snap.setKodeCabang(kodeCabang);
        snap.setPecahan(row.getNilai());
        snap.setQty(qty);
        pending.add(snap);
      }
    }

    return new Result(cabangs.size(), pecahan.size(), pending.size(), pending);
  }

  /** Tulis snapshot. Hanya dipanggil setelah EOD lulus gate/neraca, dalam TX hari yang sama. */
  public void persist(Result result) {
    if (result == null || result.pending() == null || result.pending().isEmpty()) {
      return;
    }
    snapshotRepository.saveAll(result.pending());
  }

  private Map<String, Integer> loadQtyIndex() {
    Map<String, Integer> map = new HashMap<>();
    for (KasKasanahDenominasiStok stok : stokRepository.findAll()) {
      if (stok == null || stok.getKodeCabang() == null || stok.getDenominasiId() == null) {
        continue;
      }
      map.put(qtyKey(stok.getKodeCabang(), stok.getDenominasiId()), stok.getQty());
    }
    return map;
  }

  private static String qtyKey(String kodeCabang, Long denominasiId) {
    return kodeCabang + "|" + denominasiId;
  }
}
