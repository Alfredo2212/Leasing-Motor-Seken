package com.motokredit.cabang.service;

import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.web.dto.MasterCabangResponse;
import com.motokredit.cabang.web.dto.UpdateMasterCabangRequest;
import com.motokredit.common.web.ApiException;
import com.motokredit.kehadiran.service.KehadiranPointService;
import com.motokredit.transaksi.service.KasKasanahDenominasiStokService;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Master Operasional → Cabang. PHASE 10.1: seed {@code 001} + slot dari redeem BRANCH. PHASE 10.2:
 * nama / aktif / nonaktif + kunci rename setelah jurnal bertag. PHASE 16.1: sync titik Kehadiran
 * saat slot baru / aktif berubah.
 */
@Service
public class MasterCabangService {

  public static final String KODE_PUSAT = "001";

  private final MasterCabangRepository repository;
  private final CabangJurnalTagProbe jurnalTagProbe;
  private final ObjectProvider<KehadiranPointService> kehadiranPointService;
  private final ObjectProvider<KasKasanahDenominasiStokService> denomStokService;

  @Autowired
  public MasterCabangService(
      MasterCabangRepository repository,
      CabangJurnalTagProbe jurnalTagProbe,
      ObjectProvider<KehadiranPointService> kehadiranPointService,
      ObjectProvider<KasKasanahDenominasiStokService> denomStokService) {
    this.repository = repository;
    this.jurnalTagProbe = jurnalTagProbe;
    this.kehadiranPointService = kehadiranPointService;
    this.denomStokService = denomStokService;
  }

  /** Tes / stub probe tanpa Spring (tanpa hook Kehadiran). */
  public MasterCabangService(MasterCabangRepository repository) {
    this(repository, new CabangJurnalTagProbe(), null, null);
  }

  /** Tes dengan probe jurnal, tanpa hook Kehadiran. */
  public MasterCabangService(
      MasterCabangRepository repository, CabangJurnalTagProbe jurnalTagProbe) {
    this(repository, jurnalTagProbe, null, null);
  }

  /** Kompatibilitas pemanggil lama 3 argumen. */
  public MasterCabangService(
      MasterCabangRepository repository,
      CabangJurnalTagProbe jurnalTagProbe,
      ObjectProvider<KehadiranPointService> kehadiranPointService) {
    this(repository, jurnalTagProbe, kehadiranPointService, null);
  }

  @Transactional(readOnly = true)
  public List<MasterCabangResponse> listResponses() {
    return repository.findAllByOrderByKodeCabangAsc().stream()
        .map(this::toResponse)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<MasterCabang> listAll() {
    return repository.findAllByOrderByKodeCabangAsc();
  }

  /** Unit aktif yang sudah ber-nama — untuk assign home user (PHASE 10.3). */
  @Transactional(readOnly = true)
  public List<MasterCabang> listAktifBerNama() {
    return repository.findAllByOrderByKodeCabangAsc().stream()
        .filter(MasterCabang::isAktif)
        .filter(c -> hasNama(c.getNama()))
        .toList();
  }

  @Transactional(readOnly = true)
  public MasterCabang require(String kodeCabang) {
    return repository
        .findById(normalizeKode(kodeCabang))
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.NOT_FOUND, "Cabang " + kodeCabang + " tidak ditemukan."));
  }

  @Transactional(readOnly = true)
  public long slotCount() {
    return repository.count();
  }

  /** Seat berikutnya yang boleh di-redeem (= max kode numerik + 1; minimal 2). */
  @Transactional(readOnly = true)
  public int nextSeat() {
    Integer max = repository.findMaxKodeAsInt();
    int m = max == null ? 1 : max;
    return Math.max(m + 1, 2);
  }

  @Transactional(readOnly = true)
  public boolean hasAdditionalBranch() {
    return slotCount() > 1;
  }

  /**
   * Setelah redeem BRANCH sukses: buat slot {@code kode=seat} (3 digit), nama kosong, NONAKTIF.
   * Pemanggil sudah memvalidasi {@code seat == nextSeat()}.
   */
  @Transactional
  public MasterCabang createInactiveSlot(int seat) {
    if (seat < 2) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor seat cabang tidak valid.");
    }
    int expected = nextSeat();
    if (seat != expected) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Seat token harus "
              + formatSeat(expected)
              + " (slot berikutnya). Seat token: "
              + formatSeat(seat)
              + ".");
    }
    String kode = formatSeat(seat);
    if (repository.existsById(kode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Slot cabang " + kode + " sudah ada.");
    }
    MasterCabang row = new MasterCabang(kode, null, false);
    MasterCabang saved = repository.save(row);
    notifyDenomStokQtyMulaiNol(saved.getKodeCabang());
    notifyKehadiranSlotCreated(saved.getKodeCabang());
    return saved;
  }

  @Transactional
  public MasterCabangResponse update(String kodeCabang, UpdateMasterCabangRequest request) {
    if (request == null || !hasPerubahan(request)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tidak ada perubahan yang dikirim.");
    }
    MasterCabang row = require(kodeCabang);

    if (request.nama() != null) {
      applyNama(row, request.nama());
    }
    if (request.pengurus() != null) {
      row.setPengurus(normalizeText(request.pengurus()));
    }
    if (request.noSkPengurus() != null) {
      row.setNoSkPengurus(normalizeText(request.noSkPengurus()));
    }
    if (request.telpKantor() != null) {
      row.setTelpKantor(normalizeText(request.telpKantor()));
    }
    if (request.alamat() != null) {
      row.setAlamat(normalizeText(request.alamat()));
    }
    if (request.aktif() != null) {
      applyAktif(row, request.aktif());
    }
    row.touchUpdatedAt();
    return toResponse(repository.save(row));
  }

  /**
   * Tolak posting jurnal baru ke cabang NONAKTIF. Gate RAK lengkap = {@link RakGateService}
   * (PHASE 12.1).
   */
  @Transactional(readOnly = true)
  public void assertAktifUntukJurnal(String kodeCabang) {
    MasterCabang row = require(kodeCabang);
    if (!row.isAktif()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Cabang "
              + row.getKodeCabang()
              + " nonaktif. Jurnal baru tidak diizinkan. Aktifkan cabang di Master Operasional → Cabang.");
    }
  }

  /**
   * Assign / reassign home: hanya unit AKTIF yang sudah ber-nama (Cabang §6 no.71–72).
   */
  @Transactional(readOnly = true)
  public MasterCabang requireAktifBerNama(String kodeCabang) {
    MasterCabang row = require(kodeCabang);
    if (!row.isAktif() || !hasNama(row.getNama())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Home cabang harus unit AKTIF yang sudah ber-nama. Pilih cabang lain di Master Operasional → Cabang.");
    }
    return row;
  }

  /** Login ditolak jika home menunjuk cabang NONAKTIF (Cabang §6 no.76). */
  @Transactional(readOnly = true)
  public void assertHomeBranchAllowsLogin(String homeBranch) {
    MasterCabang row = require(homeBranch);
    if (!row.isAktif()) {
      throw new ApiException(
          HttpStatus.UNAUTHORIZED,
          "Home cabang Anda ("
              + row.getKodeCabang()
              + ") nonaktif. Minta Security Administrator memindahkan home cabang Anda, atau aktifkan cabang tersebut.");
    }
  }

  private void applyNama(MasterCabang row, String rawNama) {
    String next = normalizeNama(rawNama);
    String current = normalizeNama(row.getNama());
    if (java.util.Objects.equals(current, next)) {
      return;
    }
    if (jurnalTagProbe.hasJurnalBertag(row.getKodeCabang())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Nama cabang "
              + row.getKodeCabang()
              + " terkunci karena sudah ada jurnal bertag kode ini.");
    }
    row.setNama(next);
  }

  private void applyAktif(MasterCabang row, boolean nextAktif) {
    if (row.isAktif() == nextAktif) {
      return;
    }
    if (!nextAktif) {
      if (KODE_PUSAT.equals(row.getKodeCabang())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Cabang pusat (001) tidak boleh dinonaktifkan.");
      }
      row.setAktif(false);
      notifyKehadiranAktifChanged(row.getKodeCabang(), false);
      return;
    }
    if (!profilLengkap(row)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Cabang "
              + row.getKodeCabang()
              + " belum lengkap. Isi nama, pengurus, no SK pengurus, telp kantor, dan alamat"
              + " sebelum mengaktifkan.");
    }
    row.setAktif(true);
    notifyKehadiranAktifChanged(row.getKodeCabang(), true);
  }

  private void notifyKehadiranSlotCreated(String kodeCabang) {
    KehadiranPointService svc = kehadiranOrNull();
    if (svc != null) {
      svc.onBranchSlotCreated(kodeCabang);
    }
  }

  /** Slot baru: stok denominasi mulai 0, tidak menyalin qty cabang lain. */
  private void notifyDenomStokQtyMulaiNol(String kodeCabang) {
    KasKasanahDenominasiStokService svc = denomStokOrNull();
    if (svc != null) {
      svc.pastikanQtyMulaiNol(kodeCabang);
    }
  }

  private KasKasanahDenominasiStokService denomStokOrNull() {
    if (denomStokService == null) {
      return null;
    }
    return denomStokService.getIfAvailable();
  }

  private void notifyKehadiranAktifChanged(String kodeCabang, boolean aktif) {
    KehadiranPointService svc = kehadiranOrNull();
    if (svc != null) {
      svc.onCabangAktifChanged(kodeCabang, aktif);
    }
  }

  private KehadiranPointService kehadiranOrNull() {
    if (kehadiranPointService == null) {
      return null;
    }
    return kehadiranPointService.getIfAvailable();
  }

  private MasterCabangResponse toResponse(MasterCabang row) {
    return MasterCabangResponse.of(row, jurnalTagProbe.hasJurnalBertag(row.getKodeCabang()));
  }

  private static boolean hasPerubahan(UpdateMasterCabangRequest request) {
    return request.nama() != null
        || request.aktif() != null
        || request.pengurus() != null
        || request.noSkPengurus() != null
        || request.telpKantor() != null
        || request.alamat() != null;
  }

  private static boolean profilLengkap(MasterCabang row) {
    return hasNama(row.getNama())
        && hasNama(row.getPengurus())
        && hasNama(row.getNoSkPengurus())
        && hasNama(row.getTelpKantor())
        && hasNama(row.getAlamat());
  }

  private static boolean hasNama(String nama) {
    return nama != null && !nama.isBlank();
  }

  private static String normalizeNama(String raw) {
    return normalizeText(raw);
  }

  private static String normalizeText(String raw) {
    if (raw == null) {
      return null;
    }
    String trimmed = raw.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private static String normalizeKode(String kode) {
    if (kode == null || kode.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang wajib diisi.");
    }
    String trimmed = kode.trim();
    if (!trimmed.matches("^[0-9]{3}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang harus 3 digit numerik.");
    }
    return trimmed;
  }

  public static String formatSeat(int seat) {
    if (seat < 0 || seat > 999) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor seat cabang di luar rentang.");
    }
    return String.format("%03d", seat);
  }
}
