package com.motokredit.otorisasi.service;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.otorisasi.web.dto.OtorisasiKandidatItemResponse;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OtorisasiKandidatService {

  private final UserAccountRepository userAccountRepository;
  private final HakLimitService hakLimitService;

  public OtorisasiKandidatService(
      UserAccountRepository userAccountRepository, HakLimitService hakLimitService) {
    this.userAccountRepository = userAccountRepository;
    this.hakLimitService = hakLimitService;
  }

  /**
   * Dropping / pelunasan: HAK saja tanpa limit. Self-authorize boleh.
   * Online/offline stub: selalu online sampai ada presence realtime.
   */
  @Transactional(readOnly = true)
  public List<OtorisasiKandidatItemResponse> listKandidat(String jenis) {
    return listKandidat(jenis, null);
  }

  /**
   * OTOR_TELLER / OTOR_REVERSAL: wajib {@code nominal}; filter HAK + limit jenis ≥ nominal.
   * Limit NULL atau kurang → tidak muncul. Self-authorize boleh jika lolos filter.
   */
  @Transactional(readOnly = true)
  public List<OtorisasiKandidatItemResponse> listKandidat(String jenis, BigDecimal nominal) {
    String normalized = normalizeJenis(jenis);

    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(normalized)
        || HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(normalized)) {
      return mapOnline(userAccountRepository.findKandidatOtorisasiTanpaLimit(normalized));
    }

    if (HakOtorisasiCodes.OTOR_TELLER.equals(normalized)
        || HakOtorisasiCodes.OTOR_REVERSAL.equals(normalized)) {
      BigDecimal n = requireNominal(nominal, normalized);
      List<UserAccount> users = userAccountRepository.findKandidatOtorisasiTanpaLimit(normalized);
      return mapOnline(
          users.stream().filter(u -> limitMencukupi(u.getId(), normalized, n)).toList());
    }

    throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis otorisasi tidak dikenal: " + jenis);
  }

  /** True jika user aktif, punya HAK (atau SA), dan limit jenis ≥ nominal. */
  @Transactional(readOnly = true)
  public boolean isKandidatDenganLimit(Long userId, String jenis, BigDecimal nominal) {
    if (userId == null || nominal == null) {
      return false;
    }
    return listKandidat(jenis, nominal).stream().anyMatch(k -> k.userId().equals(userId));
  }

  private boolean limitMencukupi(Long userId, String jenis, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(userId);
    BigDecimal limit =
        HakOtorisasiCodes.OTOR_TELLER.equals(jenis) ? lim.limitTeller() : lim.limitReversal();
    return limit != null && limit.compareTo(nominal) >= 0;
  }

  private BigDecimal requireNominal(BigDecimal nominal, String jenis) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Parameter nominal wajib (> 0) untuk jenis " + jenis + ".");
    }
    return nominal;
  }

  private List<OtorisasiKandidatItemResponse> mapOnline(List<UserAccount> users) {
    return users.stream()
        .map(
            u ->
                new OtorisasiKandidatItemResponse(
                    u.getId(), u.getUsername(), u.getFullName(), true))
        .toList();
  }

  private String normalizeJenis(String jenis) {
    if (jenis == null || jenis.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter jenis wajib diisi.");
    }
    return jenis.trim();
  }
}
