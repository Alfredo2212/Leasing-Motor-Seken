package com.motokredit.license.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.license.LicenseKind;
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
 * Status lisensi trial offline + entitlement modul EDGE. Dual lock (OR): 7 Tutup Hari sukses, atau
 * kalender server Asia/Jakarta mencapai hari ke-4 sejak first login. EDGE tanpa trial; ikat MID
 * sama dengan CORE. Jendela token memakai jam dinding server lewat {@link LicenseTokenVerifier}.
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
   * Redeem token sesuai {@code kind}. CORE: unlock + factory wipe (perilaku lama). EDGE: hanya
   * entitlement (tanpa trial, tanpa wipe). BRANCH: belum didukung.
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
      case BRANCH ->
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Redeem lisensi Cabang (BRANCH) belum tersedia.");
    };
  }

  private LicenseStatusResponse unlockCore(LicenseTokenClaims claims, String localCode) {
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
    if (claims.nonce().equals(state.getEdgeRedeemedNonce())
        || claims.nonce().equals(state.getRedeemedNonce())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Token lisensi sudah pernah digunakan.");
    }
    state.setEdgeUnlockedAt(Instant.now(clock));
    state.setEdgeRedeemedNonce(claims.nonce());
    repository.save(state);
    return toStatus(state);
  }

  private LicenseTokenClaims verify(String token) {
    try {
      return verifier.verify(token);
    } catch (LicenseTokenException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
  }

  private LicenseStatusResponse toStatus(LicenseState state) {
    return LicenseStatusResponse.of(phase(state), requestCode.display(), edgeLicensed(state));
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
