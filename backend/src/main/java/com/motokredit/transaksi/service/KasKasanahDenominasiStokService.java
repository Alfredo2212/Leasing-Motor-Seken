package com.motokredit.transaksi.service;

import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.KasKasanahDenominasiStok;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.KasKasanahDenominasiStokRepository;
import com.motokredit.transaksi.web.dto.KasKasanahDenominasiQtyResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stok denominasi Kas Kasanah per cabang. Pecahan global; qty per vault cabang. Baris stok yang
 * belum ada diperlakukan qty 0. Invariant total stok = saldo GL slice cabang, kecuali caller Set
 * Denominasi.
 */
@Service
public class KasKasanahDenominasiStokService {

  public static final String MSG_STOK_TIDAK_KLOP =
      "Total denominasi harus sama dengan saldo Kas Kasanah.";

  public static final String MSG_DENOMINASI_TIDAK_VALID = "Jumlah denominasi tidak valid";

  private final KasKasanahDenominasiRepository denominasiRepository;
  private final KasKasanahDenominasiStokRepository stokRepository;
  private final MasterCabangService masterCabangService;
  private final CoaService coaService;
  private final JournalLineRepository journalLineRepository;

  public KasKasanahDenominasiStokService(
      KasKasanahDenominasiRepository denominasiRepository,
      KasKasanahDenominasiStokRepository stokRepository,
      MasterCabangService masterCabangService,
      CoaService coaService,
      JournalLineRepository journalLineRepository) {
    this.denominasiRepository = denominasiRepository;
    this.stokRepository = stokRepository;
    this.masterCabangService = masterCabangService;
    this.coaService = coaService;
    this.journalLineRepository = journalLineRepository;
  }

  /**
   * Qty tiap pecahan global di vault cabang. Pecahan tanpa baris stok = 0. Daftar pecahan kosong →
   * list kosong.
   */
  @Transactional(readOnly = true)
  public List<KasKasanahDenominasiQtyResponse> bacaQtyCabang(String kodeCabang) {
    String kode = requireKodeCabangAda(kodeCabang);
    Map<Long, Integer> qtyByDenominasi = qtyMap(kode);
    List<KasKasanahDenominasiQtyResponse> out = new ArrayList<>();
    for (KasKasanahDenominasi pecahan : denominasiRepository.findAllByOrderByNilaiDesc()) {
      int qty = qtyByDenominasi.getOrDefault(pecahan.getId(), 0);
      out.add(new KasKasanahDenominasiQtyResponse(pecahan.getId(), pecahan.getNilai(), qty));
    }
    return out;
  }

  /** Qty satu pecahan di cabang. Tidak ada baris stok → 0. */
  @Transactional(readOnly = true)
  public int bacaQtyCabang(String kodeCabang, long denominasiId) {
    String kode = requireKodeCabangAda(kodeCabang);
    return stokRepository
        .findByKodeCabangAndDenominasiId(kode, denominasiId)
        .map(KasKasanahDenominasiStok::getQty)
        .orElse(0);
  }

  /** Total rupiah stok cabang = Σ (qty × nilai pecahan). Belum ada data → 0. */
  @Transactional(readOnly = true)
  public BigDecimal totalRupiahStokCabang(String kodeCabang) {
    BigDecimal total = BigDecimal.ZERO;
    for (KasKasanahDenominasiQtyResponse row : bacaQtyCabang(kodeCabang)) {
      total =
          total.add(BigDecimal.valueOf(row.nilai()).multiply(BigDecimal.valueOf(row.qty())));
    }
    return total;
  }

  /**
   * Invariant: total stok denominasi = saldo GL Kas Kasanah slice cabang. Caller Set Denominasi
   * boleh sementara tidak klop selama proses set; setelah simpan, Set sendiri menolak jika tidak
   * klop.
   */
  @Transactional(readOnly = true)
  public void requireStokKlopDenganSaldoGl(String kodeCabang, boolean callerSetDenominasi) {
    if (callerSetDenominasi) {
      return;
    }
    String kode = requireKodeCabangAda(kodeCabang);
    BigDecimal stok = totalRupiahStokCabang(kode);
    BigDecimal saldo = saldoGlKasKasanahCabang(kode);
    if (stok.compareTo(saldo) != 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_STOK_TIDAK_KLOP);
    }
  }

  /**
   * Cabang baru: qty mulai 0. Tidak menyalin stok cabang lain. Baris stok tidak di-insert; baca
   * memperlakukan pecahan tanpa baris sebagai 0.
   */
  @Transactional
  public void pastikanQtyMulaiNol(String kodeCabang) {
    String kode = requireKodeCabangAda(kodeCabang);
    stokRepository.deleteByKodeCabang(kode);
  }

  /** Saldo nature leaf Khasanah hanya dari jurnal bertag cabang ini. */
  @Transactional(readOnly = true)
  public BigDecimal saldoGlKasKasanahCabang(String kodeCabang) {
    String kode = requireKodeCabangAda(kodeCabang);
    ChartOfAccount coa = coaService.requireKhasanahLeaf();
    BigDecimal[] dk = sumDebetKreditCurrentForCabang(coa.getId(), kode);
    return NeracaService.natureNet(NeracaService.rootDigit(coa.getKode()), dk[0], dk[1]);
  }

  /**
   * Vault harus punya qty ≥ diminta untuk setiap pecahan. Jika kurang → Jumlah denominasi tidak
   * valid.
   */
  @Transactional(readOnly = true)
  public void requireVaultCukup(String kodeCabang, Map<Long, Integer> qtyByDenominasiId) {
    String kode = requireKodeCabangAda(kodeCabang);
    if (qtyByDenominasiId == null || qtyByDenominasiId.isEmpty()) {
      return;
    }
    Map<Long, Integer> stok = qtyMap(kode);
    for (Map.Entry<Long, Integer> e : qtyByDenominasiId.entrySet()) {
      int butuh = e.getValue() == null ? 0 : e.getValue();
      if (butuh <= 0) {
        continue;
      }
      int punya = stok.getOrDefault(e.getKey(), 0);
      if (punya < butuh) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DENOMINASI_TIDAK_VALID);
      }
    }
  }

  /** Kurangi qty vault (Penerimaan). Gagal jika stok kurang. */
  @Transactional
  public void kurangiQty(String kodeCabang, long denominasiId, int qty) {
    if (qty <= 0) {
      return;
    }
    String kode = requireKodeCabangAda(kodeCabang);
    int punya = bacaQtyCabang(kode, denominasiId);
    if (punya < qty) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DENOMINASI_TIDAK_VALID);
    }
    upsertQty(kode, denominasiId, punya - qty);
  }

  /** Tambah qty vault (Pengembalian). Tidak mengecek pecahan teller. */
  @Transactional
  public void tambahQty(String kodeCabang, long denominasiId, int qty) {
    if (qty <= 0) {
      return;
    }
    String kode = requireKodeCabangAda(kodeCabang);
    int punya = bacaQtyCabang(kode, denominasiId);
    upsertQty(kode, denominasiId, punya + qty);
  }

  private void upsertQty(String kodeCabang, Long denominasiId, int qty) {
    KasKasanahDenominasiStok row =
        stokRepository
            .findByKodeCabangAndDenominasiId(kodeCabang, denominasiId)
            .orElseGet(KasKasanahDenominasiStok::new);
    row.setKodeCabang(kodeCabang);
    row.setDenominasiId(denominasiId);
    row.setQty(Math.max(qty, 0));
    row.touchUpdatedAt();
    stokRepository.save(row);
  }

  private Map<Long, Integer> qtyMap(String kodeCabang) {
    Map<Long, Integer> map = new HashMap<>();
    for (KasKasanahDenominasiStok row : stokRepository.findByKodeCabang(kodeCabang)) {
      if (row.getDenominasiId() != null) {
        map.put(row.getDenominasiId(), Math.max(row.getQty(), 0));
      }
    }
    return map;
  }

  private String requireKodeCabangAda(String kodeCabang) {
    if (kodeCabang == null || kodeCabang.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang wajib diisi.");
    }
    String kode = kodeCabang.trim();
    masterCabangService.require(kode);
    return kode;
  }

  private BigDecimal[] sumDebetKreditCurrentForCabang(Long coaId, String cabang) {
    if (coaId == null || cabang == null || cabang.isBlank()) {
      return new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
    }
    List<Object[]> rows = journalLineRepository.sumDebetKreditCurrentForCabang(coaId, cabang);
    if (rows == null || rows.isEmpty() || rows.get(0) == null) {
      return new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
    }
    Object[] row = rows.get(0);
    return new BigDecimal[] {toBigDecimal(row[0]), toBigDecimal(row[1])};
  }

  private static BigDecimal toBigDecimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    if (value instanceof BigDecimal bd) {
      return bd;
    }
    if (value instanceof Number n) {
      return new BigDecimal(n.toString());
    }
    return new BigDecimal(String.valueOf(value));
  }
}
