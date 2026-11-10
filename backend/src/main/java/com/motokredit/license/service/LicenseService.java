package com.motokredit.license.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.license.LicensePhase;
import com.motokredit.license.LicenseRequestCode;
import com.motokredit.license.LicenseTokenClaims;
import com.motokredit.license.LicenseTokenException;
import com.motokredit.license.LicenseTokenVerifier;
import com.motokredit.license.domain.LicenseState;
import com.motokredit.license.repo.LicenseStateRepository;
import com.motokredit.license.web.dto.LicenseStatusResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Status lisensi trial offline. Dual lock (OR): 7 Tutup Hari sukses, atau kalender server
 * Asia/Jakarta mencapai hari ke-4 sejak first login. Jendela token memakai jam dinding server lewat
 * {@link LicenseTokenVerifier}. Expire wipe / unlock wipe dijalankan lewat {@link FactoryWipeService}.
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
  private final SystemDateService systemDateService;
  private final LicenseTokenVerifier verifier;
  private final LicenseRequestCode requestCode;
  private final FactoryWipeService factoryWipeService;
  private final Clock clock;

  @Autowired
  public LicenseService(
      LicenseStateRepository repository,
      SystemDateService systemDateService,
      LicenseTokenVerifier verifier,
      LicenseRequestCode requestCode,
      FactoryWipeService factoryWipeService) {
    this(repository, systemDateService, verifier, requestCode, factoryWipeService, Clock.system(ZONE));
  }

  /** Constructor uji: jam dinding kalender bisa diganti. */
  public LicenseService(
      LicenseStateRepository repository,
      SystemDateService systemDateService,
      LicenseTokenVerifier verifier,
      LicenseRequestCode requestCode,
      FactoryWipeService factoryWipeService,
      Clock clock) {
    this.repository = repository;
    this.systemDateService = systemDateService;
    this.verifier = verifier;
    this.requestCode = requestCode;
    this.factoryWipeService = factoryWipeService;
    this.clock = clock;
  }

  /**
   * Baca status; jika trial sudah expire (EOD/kalender) jalankan expire wipe sekali (idempotent).
   */
  @Transactional
  public LicenseStatusResponse status() {
    LicenseState state = requireRow();
    maybeExpireWipe(state);
    return toStatus(state);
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
   * pemanggil. Tidak menjalankan expire wipe di sini — wipe ditunda sampai seluruh request EOD
   * (termasuk cascade) commit, lewat {@link #expireTrialIfNeeded()}, supaya EOD ke-7 dan cascade
   * tetap sukses sebelum LOCKED.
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
   * Jalankan expire wipe bila penghitung EOD / kalender sudah LOCKED. Dipanggil setelah pipeline
   * EOD+cascade selesai (bukan di dalam transaksi Tutup Hari), dan juga dari {@link #status()}.
   */
  @Transactional
  public void expireTrialIfNeeded() {
    maybeExpireWipe(requireRow());
  }

  /**
   * Terima token versi 2 untuk kode mesin PC ini, lalu buka kunci. Sudah terbuka untuk kode yang
   * sama tetap sukses tanpa mengubah baris. Buka kunci PC lain tidak dihitung. Nonce yang sama
   * saat PC ini masih terkunci ditolak. Unlock sukses (TRIAL maupun LOCKED) menjalankan unlock
   * wipe + seed SA.
   */
  @Transactional
  public LicenseStatusResponse unlock(String token) {
    String raw = token == null ? "" : token.trim();
    LicenseTokenClaims claims = verify(raw);
    String localCode = requestCode.canonical();
    if (!localCode.equals(claims.mid())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi tidak untuk komputer ini.");
    }
    LicenseState state = requireRow();
    if (state.getUnlockedAt() != null && localCode.equals(state.getBoundMachineCode())) {
      return toStatus(state);
    }
    if (claims.nonce().equals(state.getRedeemedNonce())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi sudah pernah digunakan.");
    }
    state.setUnlockedAt(Instant.now(clock));
    state.setRedeemedNonce(claims.nonce());
    state.setBoundMachineCode(localCode);
    repository.save(state);
    factoryWipeService.wipeForLicenseUnlocked();
    return toStatus(state);
  }

  /**
   * Wipe bisnis saat trial expire lewat EOD atau kalender. Tidak dijalankan untuk LOCKED karena
   * mesin lain (unlockedAt sudah terisi).
   */
  private void maybeExpireWipe(LicenseState state) {
    if (!isTrialExpiredLocked(state)) {
      return;
    }
    factoryWipeService.wipeForLicenseExpired();
  }

  private boolean isTrialExpiredLocked(LicenseState state) {
    if (state.getUnlockedAt() != null) {
      return false;
    }
    if (state.getFirstLoginAt() == null || state.getFirstLoginBusinessDate() == null) {
      return false;
    }
    return state.getSuccessfulEodCount() >= TRIAL_EOD_LIMIT
        || calendarLocked(state.getFirstLoginAt());
  }

  private LicenseTokenClaims verify(String token) {
    try {
      return verifier.verify(token);
    } catch (LicenseTokenException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
  }

  private LicenseStatusResponse toStatus(LicenseState state) {
    return LicenseStatusResponse.of(phase(state), requestCode.display());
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
