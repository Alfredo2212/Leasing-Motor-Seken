package com.motokredit.access.service;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.domain.UserHakOtorisasi;
import com.motokredit.access.domain.UserLimits;
import com.motokredit.access.repo.UserHakOtorisasiRepository;
import com.motokredit.access.repo.UserLimitsRepository;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HakLimitService {

  private final UserHakOtorisasiRepository hakRepository;
  private final UserLimitsRepository limitsRepository;
  private final PendingOtorisasiChecker pendingOtorisasiChecker;

  public HakLimitService(
      UserHakOtorisasiRepository hakRepository,
      UserLimitsRepository limitsRepository,
      PendingOtorisasiChecker pendingOtorisasiChecker) {
    this.hakRepository = hakRepository;
    this.limitsRepository = limitsRepository;
    this.pendingOtorisasiChecker = pendingOtorisasiChecker;
  }

  @Transactional(readOnly = true)
  public List<String> resolveHak(UserAccount user) {
    if (user == null) {
      return List.of();
    }
    if (user.isSa()) {
      return List.copyOf(HakOtorisasiCodes.ALL);
    }
    return hakRepository.findByUserId(user.getId()).stream()
        .map(UserHakOtorisasi::getJenisOtorisasi)
        .sorted()
        .toList();
  }

  @Transactional(readOnly = true)
  public UserLimitsDto resolveLimits(Long userId) {
    return limitsRepository
        .findById(userId)
        .map(this::toDto)
        .orElseGet(
            () ->
                new UserLimitsDto(
                    null, null, null, null, null, null, null, null, null, null));
  }

  @Transactional(readOnly = true)
  public BigDecimal resolveLimitByJenis(Long userId, String limitJenis) {
    UserLimitsDto lim = resolveLimits(userId);
    String key = limitJenis == null ? "" : limitJenis.trim().toUpperCase();
    return switch (key) {
      case LimitJenisCodes.SETORAN -> lim.limitSetoran();
      case LimitJenisCodes.PENARIKAN -> lim.limitPenarikan();
      case LimitJenisCodes.PEMINDAHBUKUAN -> lim.limitPemindahbukuan();
      case LimitJenisCodes.PENDAPATAN -> lim.limitPendapatan();
      case LimitJenisCodes.BIAYA -> lim.limitBiaya();
      case LimitJenisCodes.KAS_KASANAH -> lim.limitKasKasanah();
      case LimitJenisCodes.LEDGER -> lim.limitLedger();
      case LimitJenisCodes.REVERSAL -> lim.limitReversal();
      case LimitJenisCodes.INVENTARIS -> lim.limitInventaris();
      case LimitJenisCodes.BDD -> lim.limitBdd();
      default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis limit tidak dikenal: " + limitJenis);
    };
  }

  /**
   * Replace HAK. Cabut jenis X diblok jika masih ada otorisasi MENUNGGU
   * (via {@link PendingOtorisasiChecker}).
   */
  @Transactional
  public List<String> replaceHak(Long userId, List<String> jenisList) {
    Set<String> desired = new LinkedHashSet<>();
    if (jenisList != null) {
      for (String raw : jenisList) {
        if (raw == null || raw.isBlank()) {
          continue;
        }
        String jenis = raw.trim();
        if (!HakOtorisasiCodes.isValid(jenis)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Jenis HAK OTORISASI tidak dikenal: " + jenis);
        }
        desired.add(jenis);
      }
    }

    List<String> current =
        hakRepository.findByUserId(userId).stream()
            .map(UserHakOtorisasi::getJenisOtorisasi)
            .toList();

    for (String existing : current) {
      if (!desired.contains(existing)
          && pendingOtorisasiChecker.hasPendingForAssignee(userId, existing)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Tidak dapat mencabut HAK "
                + existing
                + " karena masih ada otorisasi MENUNGGU untuk user ini");
      }
    }

    hakRepository.deleteByUserId(userId);
    hakRepository.flush();
    List<UserHakOtorisasi> rows = new ArrayList<>();
    for (String jenis : desired) {
      rows.add(new UserHakOtorisasi(userId, jenis));
    }
    hakRepository.saveAll(rows);
    return List.copyOf(desired);
  }

  @Transactional
  public UserLimitsDto upsertLimits(Long userId, UserLimitsDto limits) {
    UserLimitsDto src =
        limits == null
            ? new UserLimitsDto(null, null, null, null, null, null, null, null, null, null)
            : limits;
    validateNonNegative(src.limitSetoran(), "Limit setoran");
    validateNonNegative(src.limitPenarikan(), "Limit penarikan");
    validateNonNegative(src.limitPemindahbukuan(), "Limit pemindahbukuan");
    validateNonNegative(src.limitPendapatan(), "Limit pendapatan");
    validateNonNegative(src.limitBiaya(), "Limit biaya");
    validateNonNegative(src.limitKasKasanah(), "Limit Kas Kasanah");
    validateNonNegative(src.limitLedger(), "Limit Ledger");
    validateNonNegative(src.limitReversal(), "Limit reversal");
    validateNonNegative(src.limitInventaris(), "Limit inventaris");
    validateNonNegative(src.limitBdd(), "Limit BDD");

    UserLimits row = limitsRepository.findById(userId).orElseGet(() -> new UserLimits(userId));
    row.setLimitSetoran(src.limitSetoran());
    row.setLimitPenarikan(src.limitPenarikan());
    row.setLimitPemindahbukuan(src.limitPemindahbukuan());
    row.setLimitPendapatan(src.limitPendapatan());
    row.setLimitBiaya(src.limitBiaya());
    row.setLimitKasKasanah(src.limitKasKasanah());
    row.setLimitLedger(src.limitLedger());
    row.setLimitReversal(src.limitReversal());
    row.setLimitInventaris(src.limitInventaris());
    row.setLimitBdd(src.limitBdd());
    row.touchUpdatedAt();
    return toDto(limitsRepository.save(row));
  }

  private void validateNonNegative(BigDecimal value, String label) {
    if (value != null && value.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, label + " tidak boleh negatif");
    }
  }

  private UserLimitsDto toDto(UserLimits row) {
    return new UserLimitsDto(
        row.getLimitSetoran(),
        row.getLimitPenarikan(),
        row.getLimitPemindahbukuan(),
        row.getLimitPendapatan(),
        row.getLimitBiaya(),
        row.getLimitKasKasanah(),
        row.getLimitLedger(),
        row.getLimitReversal(),
        row.getLimitInventaris(),
        row.getLimitBdd());
  }
}
