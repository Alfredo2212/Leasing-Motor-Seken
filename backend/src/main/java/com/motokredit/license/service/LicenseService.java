package com.motokredit.license.service;

import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.addon.AddonModules;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.license.LicenseKind;
import com.motokredit.license.LicensePhase;
import com.motokredit.license.LicenseRequestCode;
import com.motokredit.license.LicenseTokenClaims;
import com.motokredit.license.LicenseTokenException;
import com.motokredit.license.LicenseTokenVerifier;
import com.motokredit.license.ModuleLicense;
import com.motokredit.license.domain.LicenseBranchRedeem;
import com.motokredit.license.domain.LicenseState;
import com.motokredit.license.repo.LicenseBranchRedeemRepository;
import com.motokredit.license.repo.LicenseModuleRedeemRepository;
import com.motokredit.license.repo.LicenseModuleRedeemRepository.Redeem;
import com.motokredit.license.repo.LicenseStateRepository;
import com.motokredit.license.web.dto.LicenseStatusResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Status lisensi trial offline + entitlement modul EDGE + redeem BRANCH (seat → slot Master
 * Cabang). Dual lock (OR): 7 Tutup Hari sukses, atau kalender server Asia/Jakarta mencapai hari
 * ke-4 sejak first login. EDGE tanpa trial; ikat MID sama dengan CORE. BRANCH: seat ketat = next
 * slot; nonaktif ≠ refund seat.
 */
@Service
public class LicenseService {

  /** Zona kalender trial — selaras jam dinding lisensi. */
  public static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

  /** Tutup Hari sukses yang memicu LOCKED (inklusif). */
  public static final int TRIAL_EOD_LIMIT = 7;

  /** Hari kalender setelah anchor first-login saat LOCKED dimulai (hari ke-4 = anchor + 3). */
  public static final int TRIAL_CALENDAR_DAYS = 3;

  private final LicenseStateRepository repository;
  private final LicenseBranchRedeemRepository branchRedeemRepository;
  private final MasterCabangService masterCabangService;
  private final HakLimitService hakLimitService;
  private final LaporanScopeService laporanScopeService;
  private final SystemDateService systemDateService;
  private final LicenseTokenVerifier verifier;
  private final LicenseRequestCode requestCode;
  private final FactoryWipeService factoryWipeService;
  private final Clock clock;
  private final LicenseModuleRedeemRepository moduleRedeemRepository;

  @Autowired
  public LicenseService(
      LicenseStateRepository repository,
      LicenseBranchRedeemRepository branchRedeemRepository,
      MasterCabangService masterCabangService,
      HakLimitService hakLimitService,
      LaporanScopeService laporanScopeService,
      SystemDateService systemDateService,
      LicenseTokenVerifier verifier,
      LicenseRequestCode requestCode,
      FactoryWipeService factoryWipeService,
      LicenseModuleRedeemRepository moduleRedeemRepository) {
    this(
        repository,
        branchRedeemRepository,
        masterCabangService,
        hakLimitService,
        laporanScopeService,
        systemDateService,
        verifier,
        requestCode,
        factoryWipeService,
        Clock.system(ZONE),
        moduleRedeemRepository);
  }

  /** Constructor uji: jam dinding kalender bisa diganti. */
  public LicenseService(
      LicenseStateRepository repository,
      LicenseBranchRedeemRepository branchRedeemRepository,
      MasterCabangService masterCabangService,
      HakLimitService hakLimitService,
      LaporanScopeService laporanScopeService,
      SystemDateService systemDateService,
      LicenseTokenVerifier verifier,
      LicenseRequestCode requestCode,
      FactoryWipeService factoryWipeService,
      Clock clock) {
    this(
        repository,
        branchRedeemRepository,
        masterCabangService,
        hakLimitService,
        laporanScopeService,
        systemDateService,
        verifier,
        requestCode,
        factoryWipeService,
        clock,
        LicenseModuleRedeemRepository.NONE);
  }

  public LicenseService(
      LicenseStateRepository repository,
      LicenseBranchRedeemRepository branchRedeemRepository,
      MasterCabangService masterCabangService,
      HakLimitService hakLimitService,
      LaporanScopeService laporanScopeService,
      SystemDateService systemDateService,
      LicenseTokenVerifier verifier,
      LicenseRequestCode requestCode,
      FactoryWipeService factoryWipeService,
      Clock clock,
      LicenseModuleRedeemRepository moduleRedeemRepository) {
    this.moduleRedeemRepository = moduleRedeemRepository;
    this.repository = repository;
    this.branchRedeemRepository = branchRedeemRepository;
    this.masterCabangService = masterCabangService;
    this.hakLimitService = hakLimitService;
    this.laporanScopeService = laporanScopeService;
    this.systemDateService = systemDateService;
    this.verifier = verifier;
    this.requestCode = requestCode;
    this.factoryWipeService = factoryWipeService;
    this.clock = clock;
  }

  /** Baca status. Trial yang sudah expire menjadi LOCKED tanpa menghapus data atau user. */
  @Transactional(readOnly = true)
  public LicenseStatusResponse status() {
    return toStatus(requireRow());
  }

  /** True jika EDGE sudah di-redeem untuk MID lokal. */
  @Transactional(readOnly = true)
  public boolean isEdgeLicensed() {
    return edgeLicensed(requireRow());
  }

  /**
   * Anchor trial sekali. Kolom yang sudah terisi tidak digeser. Baris yang hanya terisi
   * separuh dilengkapi, supaya tidak tertahan di PRE_TRIAL.
   */
  @Transactional
  public void stampFirstLogin() {
    LicenseState state = requireRow();
    if (state.getFirstLoginAt() != null && state.getFirstLoginBusinessDate() != null) {
      return;
    }
    if (state.getFirstLoginAt() == null) {
      state.setFirstLoginAt(Instant.now(clock));
    }
    if (state.getFirstLoginBusinessDate() == null) {
      state.setFirstLoginBusinessDate(systemDateService.current());
    }
    repository.save(state);
  }

  /**
   * Naikkan penghitung Tutup Hari sukses (termasuk tiap hari cascade libur) dalam transaksi
   * pemanggil. Tidak menghapus data. Fase LOCKED dibaca dari penghitung / kalender pada
   * {@link #status()}.
   */
  @Transactional
  public void recordSuccessfulEod() {
    LicenseState state = requireRow();
    if (state.getUnlockedAt() != null) {
      return;
    }
    int next = state.getSuccessfulEodCount() + 1;
    if (next < 0) {
      next = Integer.MAX_VALUE;
    }
    state.setSuccessfulEodCount(next);
    repository.save(state);
  }

  /**
   * Redeem token sesuai {@code kind}. CORE: unlock + factory wipe. EDGE: entitlement. BRANCH: +1
   * slot Master Cabang (seat = next).
   */
  @Transactional
  public LicenseStatusResponse unlock(String token) {
    String raw = token == null ? "" : token.trim();
    LicenseTokenClaims claims = verify(raw);
    String localCode = requestCode.canonical();
    if (!localCode.equals(claims.mid())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi tidak untuk komputer ini.");
    }
    return switch (claims.kind()) {
      case CORE -> unlockCore(claims, localCode);
      case EDGE -> unlockEdge(claims, localCode);
      case BRANCH -> unlockBranch(claims, localCode);
      // Jalur ini publik; token MODULE hanya lewat redeemModule yang dijaga superadmin.
      case MODULE ->
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Token lisensi modul hanya bisa diaktifkan superadmin di Setting → Lisensi, tab Add-on.");
    };
  }

  /**
   * Menukar token MODULE. Token yang lebih baru untuk paket yang sama menggantikan daftar
   * fiturnya. Pemanggil sudah memastikan pelakunya superadmin.
   */
  @Transactional
  public ModuleLicense redeemModule(String token) {
    String raw = token == null ? "" : token.trim();
    if (raw.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi wajib diisi");
    }
    LicenseTokenClaims claims = verify(raw);
    String localCode = requestCode.canonical();
    if (!localCode.equals(claims.mid())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi tidak untuk komputer ini.");
    }
    if (claims.kind() != LicenseKind.MODULE) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Token ini untuk lisensi " + claims.kind() + ". Gunakan tab " + claims.kind() + ".");
    }
    LicenseState state = requireRow();
    if (phase(state) != LicensePhase.UNLOCKED) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Aktifkan lisensi CORE terlebih dahulu sebelum mengaktifkan lisensi modul.");
    }
    if (!localCode.equals(state.getBoundMachineCode())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi tidak untuk komputer ini.");
    }
    for (String fitur : claims.fitur()) {
      if (!AddonModules.dikenal(fitur)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Fitur " + fitur + " belum dikenal versi Xentrix ini. Perbarui Xentrix terlebih dahulu.");
      }
    }
    if (nonceAlreadyUsed(claims.nonce(), state)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi sudah pernah digunakan.");
    }
    for (ModuleLicense aktif : moduleLicenses()) {
      if (aktif.paket().equals(claims.paket()) && claims.notBefore().isBefore(aktif.issuedAt())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Token lisensi ini lebih lama dari lisensi " + claims.paket() + " yang sedang aktif.");
      }
    }
    Instant now = Instant.now(clock);
    moduleRedeemRepository.save(new Redeem(claims.paket(), localCode, claims.nonce(), raw, now));
    return new ModuleLicense(claims.paket(), claims.fitur(), claims.notBefore(), now);
  }

  /**
   * Lisensi modul yang berlaku di mesin ini. Kosong bila CORE belum aktif di mesin ini. Isi
   * diambil dari token bertanda tangan, jadi catatan yang diubah di database diabaikan.
   */
  @Transactional(readOnly = true)
  public List<ModuleLicense> moduleLicenses() {
    String localCode = requestCode.canonical();
    List<Redeem> rows = moduleRedeemRepository.latestPerPaket(localCode);
    if (rows.isEmpty()) {
      return List.of();
    }
    LicenseState state = repository.findById(LicenseState.SINGLETON_ID).orElse(null);
    if (state == null
        || state.getUnlockedAt() == null
        || !localCode.equals(state.getBoundMachineCode())) {
      return List.of();
    }
    List<ModuleLicense> hasil = new ArrayList<>();
    for (Redeem row : rows) {
      try {
        LicenseTokenClaims claims = verifier.verifyRedeemed(row.token());
        if (claims.kind() == LicenseKind.MODULE
            && localCode.equals(claims.mid())
            && claims.paket().equals(row.paket())) {
          hasil.add(
              new ModuleLicense(
                  claims.paket(), claims.fitur(), claims.notBefore(), row.redeemedAt()));
        }
      } catch (LicenseTokenException ignored) {
        // Catatan rusak hanya mematikan paket itu.
      }
    }
    return hasil;
  }

  private LicenseStatusResponse unlockCore(LicenseTokenClaims claims, String localCode) {
    LicenseState state = requireRow();
    if (state.getUnlockedAt() != null && localCode.equals(state.getBoundMachineCode())) {
      return toStatus(state);
    }
    if (nonceAlreadyUsed(claims.nonce(), state)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi sudah pernah digunakan.");
    }
    state.setUnlockedAt(Instant.now(clock));
    state.setRedeemedNonce(claims.nonce());
    state.setBoundMachineCode(localCode);
    repository.save(state);
    factoryWipeService.wipeForLicenseUnlocked();
    return toStatus(state);
  }

  private LicenseStatusResponse unlockEdge(LicenseTokenClaims claims, String localCode) {
    LicenseState state = requireRow();
    if (phase(state) != LicensePhase.UNLOCKED) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Aktifkan lisensi CORE terlebih dahulu sebelum redeem lisensi EDGE.");
    }
    if (!localCode.equals(state.getBoundMachineCode())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi tidak untuk komputer ini.");
    }
    if (state.getEdgeUnlockedAt() != null) {
      // Sudah aktif → no-op sukses (HQ §2.3)
      return toStatus(state);
    }
    if (nonceAlreadyUsed(claims.nonce(), state)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi sudah pernah digunakan.");
    }
    state.setEdgeUnlockedAt(Instant.now(clock));
    state.setEdgeRedeemedNonce(claims.nonce());
    repository.save(state);
    return toStatus(state);
  }

  private LicenseStatusResponse unlockBranch(LicenseTokenClaims claims, String localCode) {
    LicenseState state = requireRow();
    if (phase(state) != LicensePhase.UNLOCKED) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Aktifkan lisensi CORE terlebih dahulu sebelum redeem lisensi Cabang (BRANCH).");
    }
    if (!localCode.equals(state.getBoundMachineCode())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi tidak untuk komputer ini.");
    }
    Integer seatObj = claims.seat();
    if (seatObj == null || seatObj < 2) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor seat cabang pada token tidak valid.");
    }
    int seat = seatObj;
    int expected = masterCabangService.nextSeat();
    if (seat != expected) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Seat token harus "
              + MasterCabangService.formatSeat(expected)
              + " (slot berikutnya). Seat token: "
              + MasterCabangService.formatSeat(seat)
              + ".");
    }
    if (nonceAlreadyUsed(claims.nonce(), state)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi sudah pernah digunakan.");
    }
    if (branchRedeemRepository.existsBySeat(seat)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Seat "
              + MasterCabangService.formatSeat(seat)
              + " sudah pernah di-redeem. Nonaktif cabang tidak mengembalikan seat.");
    }

    MasterCabang slot = masterCabangService.createInactiveSlot(seat);
    branchRedeemRepository.save(
        new LicenseBranchRedeem(seat, claims.nonce(), slot.getKodeCabang(), Instant.now(clock)));

    // PHASE 14.1: hak otor — SA auto-centang kode baru; user biasa kosong.
    // PHASE 15.2: Master Laporan scope — SA auto-centang kode baru; user biasa kosong.
    hakLimitService.onBranchSlotCreated(slot.getKodeCabang());
    laporanScopeService.onBranchSlotCreated(slot.getKodeCabang());

    return toStatus(state);
  }

  private boolean nonceAlreadyUsed(String nonce, LicenseState state) {
    if (nonce.equals(state.getRedeemedNonce()) || nonce.equals(state.getEdgeRedeemedNonce())) {
      return true;
    }
    return branchRedeemRepository.existsByNonce(nonce)
        || moduleRedeemRepository.existsByNonce(nonce);
  }

  private LicenseTokenClaims verify(String token) {
    try {
      return verifier.verify(token);
    } catch (LicenseTokenException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
  }

  private LicenseStatusResponse toStatus(LicenseState state) {
    long slots = masterCabangService.slotCount();
    int slotCount = slots > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) slots;
    // Seed 001 wajib ada setelah V127; jika kosong, UI tetap asumsikan pusat.
    if (slotCount < 1) {
      slotCount = 1;
    }
    int nextSeat = masterCabangService.nextSeat();
    boolean branchLicensed = masterCabangService.hasAdditionalBranch();
    return LicenseStatusResponse.of(
        phase(state),
        requestCode.display(),
        edgeLicensed(state),
        branchLicensed,
        slotCount,
        nextSeat);
  }

  private boolean edgeLicensed(LicenseState state) {
    if (state.getEdgeUnlockedAt() == null) {
      return false;
    }
    String bound = state.getBoundMachineCode();
    return bound != null && bound.equals(requestCode.canonical());
  }

  private LicensePhase phase(LicenseState state) {
    String bound = state.getBoundMachineCode();
    if (bound != null && !bound.equals(requestCode.canonical())) {
      return LicensePhase.LOCKED;
    }
    if (state.getUnlockedAt() != null) {
      return LicensePhase.UNLOCKED;
    }
    if (state.getFirstLoginAt() == null || state.getFirstLoginBusinessDate() == null) {
      return LicensePhase.PRE_TRIAL;
    }
    if (state.getSuccessfulEodCount() >= TRIAL_EOD_LIMIT || calendarLocked(state.getFirstLoginAt())) {
      return LicensePhase.LOCKED;
    }
    return LicensePhase.TRIAL;
  }

  /**
   * Day 0 = tanggal kalender first login (Asia/Jakarta). Day 1–2 masih TRIAL. Day 3 (anchor + 3)
   * = awal hari ke-4 → LOCKED.
   */
  private boolean calendarLocked(Instant firstLoginAt) {
    LocalDate anchor = firstLoginAt.atZone(ZONE).toLocalDate();
    LocalDate today = LocalDate.now(clock);
    return !today.isBefore(anchor.plusDays(TRIAL_CALENDAR_DAYS));
  }

  private LicenseState requireRow() {
    return repository
        .findById(LicenseState.SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Status lisensi belum diinisialisasi. Jalankan migrasi V97."));
  }
}
