package com.motokredit.otorisasi.service;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.otorisasi.web.dto.OtorisasiKandidatItemResponse;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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

  @Transactional(readOnly = true)
  public List<OtorisasiKandidatItemResponse> listKandidat(String jenis) {
    return listKandidat(jenis, null, null);
  }

  @Transactional(readOnly = true)
  public List<OtorisasiKandidatItemResponse> listKandidat(String jenis, BigDecimal nominal) {
    return listKandidat(jenis, nominal, null);
  }

  /**
   * OTOR_TRANSAKSI: wajib {@code nominal} + {@code limitJenis}
   * (SETORAN/PENARIKAN/PEMINDAHBUKUAN/PENDAPATAN/BIAYA/KAS_KASANAH/LEDGER).
   * OTOR_REVERSAL: wajib {@code nominal}; limit = Limit Reversal.
   *
   * <p>Filter hak/limit di <strong>home pengaju</strong> (Cabang §14.4). Requestor selalu
   * di-exclude.
   */
  @Transactional(readOnly = true)
  public List<OtorisasiKandidatItemResponse> listKandidat(
      String jenis, BigDecimal nominal, String limitJenis) {
    String normalized = normalizeJenis(jenis);
    String homePengaju = resolveHomePengaju();

    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(normalized)
        || HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(normalized)
        || HakOtorisasiCodes.PENGKINIAN_DATA.equals(normalized)
        || HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(normalized)) {
      return mapOnline(
          userAccountRepository.findKandidatOtorisasiTanpaLimit(normalized, homePengaju));
    }

    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(normalized)) {
      BigDecimal n = requireNominal(nominal, normalized);
      List<UserAccount> users =
          userAccountRepository.findKandidatOtorisasiTanpaLimit(normalized, homePengaju);
      return mapOnline(
          users.stream()
              .filter(u -> limitMencukupi(u.getId(), LimitJenisCodes.REVERSAL, n, homePengaju))
              .toList());
    }

    if (HakOtorisasiCodes.OTOR_TRANSAKSI.equals(normalized)) {
      BigDecimal n = requireNominal(nominal, normalized);
      String limKey = normalizeLimitJenisForTransaksi(limitJenis);
      List<UserAccount> users =
          userAccountRepository.findKandidatOtorisasiTanpaLimit(normalized, homePengaju);
      return mapOnline(
          users.stream()
              .filter(u -> limitMencukupi(u.getId(), limKey, n, homePengaju))
              .toList());
    }

    throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis otorisasi tidak dikenal: " + jenis);
  }

  @Transactional(readOnly = true)
  public boolean isKandidatDenganLimit(Long userId, String jenis, BigDecimal nominal) {
    return isKandidatDenganLimit(userId, jenis, nominal, null);
  }

  @Transactional(readOnly = true)
  public boolean isKandidatDenganLimit(
      Long userId, String jenis, BigDecimal nominal, String limitJenis) {
    if (userId == null || nominal == null) {
      return false;
    }
    return listKandidat(jenis, nominal, limitJenis).stream()
        .anyMatch(k -> k.userId().equals(userId));
  }

  private boolean limitMencukupi(
      Long userId, String limitJenis, BigDecimal nominal, String kodeCabang) {
    BigDecimal limit = hakLimitService.resolveLimitByJenis(userId, limitJenis, kodeCabang);
    return limit != null && limit.compareTo(nominal) >= 0;
  }

  private String normalizeLimitJenisForTransaksi(String limitJenis) {
    if (limitJenis == null || limitJenis.isBlank()) {
      return LimitJenisCodes.SETORAN;
    }
    String key = limitJenis.trim().toUpperCase();
    if (!LimitJenisCodes.isValid(key) || LimitJenisCodes.REVERSAL.equals(key)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Parameter limitJenis wajib salah satu: SETORAN, PENARIKAN, PEMINDAHBUKUAN, PENDAPATAN, BIAYA, KAS_KASANAH, LEDGER, INVENTARIS, BDD.");
    }
    return key;
  }

  private BigDecimal requireNominal(BigDecimal nominal, String jenis) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Parameter nominal wajib (> 0) untuk jenis " + HakOtorisasiCodes.labelOf(jenis) + ".");
    }
    return nominal;
  }

  private List<OtorisasiKandidatItemResponse> mapOnline(List<UserAccount> users) {
    Long excludeUserId = currentUserIdOrNull();
    return users.stream()
        .filter(u -> excludeUserId == null || !excludeUserId.equals(u.getId()))
        .map(
            u ->
                new OtorisasiKandidatItemResponse(
                    u.getId(), u.getUsername(), u.getFullName(), true))
        .toList();
  }

  private String resolveHomePengaju() {
    UserAccount pengaju = currentUserOrNull();
    if (pengaju == null || pengaju.getHomeBranch() == null || pengaju.getHomeBranch().isBlank()) {
      return MasterCabangService.KODE_PUSAT;
    }
    return pengaju.getHomeBranch().trim();
  }

  private UserAccount currentUserOrNull() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null) {
      return null;
    }
    Object principal = auth.getPrincipal();
    if (principal instanceof AppUserDetails details) {
      return details.getUser();
    }
    return null;
  }

  private Long currentUserIdOrNull() {
    UserAccount u = currentUserOrNull();
    return u == null ? null : u.getId();
  }

  private String normalizeJenis(String jenis) {
    if (jenis == null || jenis.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter jenis wajib diisi.");
    }
    return jenis.trim();
  }
}
