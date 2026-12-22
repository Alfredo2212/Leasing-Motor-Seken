package com.motokredit.pembukuan.persediaan.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Jurnal baru tambah/jual Lainnya lalu ubah kuantitas dan harga baris yang sama. COA create,
 * jurnal create, dan identitas baris tidak diganti.
 */
@Service
public class PersediaanMutasiPoster {

  private static final String KET_TAMBAH = "Persediaan — tambah stok";
  private static final String KET_JUAL = "Persediaan — jual stok";

  private final TransaksiPersediaanRepository persediaanRepository;
  private final AmorFlatTransaksiSupport amorSupport;
  private final MasterTransaksiService masterTransaksiService;
  private final JurnalService jurnalService;
  private final SystemDateService systemDateService;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final PersediaanJejakService persediaanJejakService;

  public PersediaanMutasiPoster(
      TransaksiPersediaanRepository persediaanRepository,
      AmorFlatTransaksiSupport amorSupport,
      MasterTransaksiService masterTransaksiService,
      JurnalService jurnalService,
      SystemDateService systemDateService,
      CabangTrxJurnalService cabangTrxJurnalService,
      PersediaanJejakService persediaanJejakService) {
    this.persediaanRepository = persediaanRepository;
    this.amorSupport = amorSupport;
    this.masterTransaksiService = masterTransaksiService;
    this.jurnalService = jurnalService;
    this.systemDateService = systemDateService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.persediaanJejakService = persediaanJejakService;
  }

  @Transactional
  public TransaksiPersediaan apply(
      TransaksiPersediaan live,
      String arahRaw,
      Integer kuantitas,
      BigDecimal hargaTotal,
      Long coaLawanId,
      Long createdByUserId,
      Long authorizedByUserId) {
    if (live == null || live.getId() == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan.");
    }
    if (!PersediaanJenis.LAINNYA.name().equals(live.getJenis())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Posting tambah/jual hanya untuk Persediaan Lainnya.");
    }
    if (!PersediaanStatus.AKTIF.equals(live.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Hanya Persediaan AKTIF yang dapat diposting.");
    }
    PersediaanLainnyaMutasi.Arah arah = PersediaanLainnyaMutasi.parseArah(arahRaw);
    Integer qtySebelum = live.getKuantitas();
    BigDecimal hargaSebelum = live.getHarga();
    PersediaanLainnyaMutasi.Hasil hasil =
        PersediaanLainnyaMutasi.hitung(qtySebelum, hargaSebelum, arah, kuantitas, hargaTotal);
    ChartOfAccount lawan = amorSupport.requireFreeLeaf(coaLawanId, "lawan");
    if (Objects.equals(lawan.getId(), live.getCoaDebetId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA lawan tidak boleh sama dengan COA Persediaan.");
    }
    Long debetId = arah == PersediaanLainnyaMutasi.Arah.TAMBAH ? live.getCoaDebetId() : lawan.getId();
    Long kreditId = arah == PersediaanLainnyaMutasi.Arah.TAMBAH ? lawan.getId() : live.getCoaDebetId();
    BigDecimal nominal = hargaTotal.stripTrailingZeros().setScale(0, RoundingMode.UNNECESSARY);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        createdByUserId, debetId, nominal, BigDecimal.ZERO);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        createdByUserId, kreditId, BigDecimal.ZERO, nominal);

    String kodeCabang = live.getKodeCabang() == null ? "" : live.getKodeCabang().trim();
    if (kodeCabang.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Cabang Persediaan kosong.");
    }
    cabangTrxJurnalService.assertCabangSiapUntukTag(kodeCabang);

    boolean tambah = arah == PersediaanLainnyaMutasi.Arah.TAMBAH;
    String ketUser = ketUser(live);
    JournalEntry entry =
        jurnalService.postPair(
            systemDateService.current(),
            JournalEventTypes.PERSEDIAAN_MUTASI,
            tambah ? KET_TAMBAH : KET_JUAL,
            ketUser,
            debetId,
            kreditId,
            nominal,
            JournalEventTypes.SRC_PERSEDIAAN_MUTASI,
            live.getId(),
            null,
            null,
            createdByUserId,
            authorizedByUserId,
            false,
            kodeCabang);
    if (entry == null) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal posting jurnal Persediaan.");
    }
    live.setKuantitas(hasil.kuantitas());
    live.setHarga(hasil.harga());
    live.touchUpdatedAt();
    TransaksiPersediaan saved = persediaanRepository.save(live);
    persediaanJejakService.catatMutasi(
        saved,
        arah.name(),
        kuantitas,
        nominal,
        qtySebelum,
        hargaSebelum,
        hasil.kuantitas(),
        hasil.harga(),
        entry.getId(),
        createdByUserId);
    return saved;
  }

  private static String ketUser(TransaksiPersediaan live) {
    String ket = live.getKeterangan();
    if (ket == null || ket.isBlank()) {
      return "Persediaan #" + live.getId();
    }
    return ket.trim();
  }
}
