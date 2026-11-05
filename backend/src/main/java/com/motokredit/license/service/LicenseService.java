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
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Status lisensi trial offline. Batas satu bulan memakai tanggal bisnis.
 * Jendela token memakai jam dinding server lewat {@link LicenseTokenVerifier}.
 */
@Service
public class LicenseService {

  private final LicenseStateRepository repository;
  private final SystemDateService systemDateService;
  private final LicenseTokenVerifier verifier;
  private final LicenseRequestCode requestCode;

  public LicenseService(
      LicenseStateRepository repository,
      SystemDateService systemDateService,
      LicenseTokenVerifier verifier,
      LicenseRequestCode requestCode) {
    this.repository = repository;
    this.systemDateService = systemDateService;
    this.verifier = verifier;
    this.requestCode = requestCode;
  }

  @Transactional(readOnly = true)
  public LicenseStatusResponse status() {
    return toStatus(requireRow());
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
      state.setFirstLoginAt(Instant.now());
    }
    if (state.getFirstLoginBusinessDate() == null) {
      state.setFirstLoginBusinessDate(systemDateService.current());
    }
    repository.save(state);
  }

  /**
   * Terima token versi 2 untuk kode mesin PC ini, lalu buka kunci. Sudah terbuka untuk kode yang
   * sama tetap sukses tanpa mengubah baris. Buka kunci PC lain tidak dihitung. Nonce yang sama
   * saat PC ini masih terkunci ditolak.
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
    state.setUnlockedAt(Instant.now());
    state.setRedeemedNonce(claims.nonce());
    state.setBoundMachineCode(localCode);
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
    LocalDate anniversary = state.getFirstLoginBusinessDate().plusMonths(1);
    if (systemDateService.current().isBefore(anniversary)) {
      return LicensePhase.TRIAL;
    }
    return LicensePhase.LOCKED;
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
