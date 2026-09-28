package com.motokredit.access.service;

import com.motokredit.access.HakOtorisasiCodes;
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
    return limitsRepository.findById(userId)
        .map(row -> new UserLimitsDto(row.getLimitTeller(), row.getLimitReversal()))
        .orElseGet(() -> new UserLimitsDto(null, null));
  }

  /**
   * Replace HAK. Cabut jenis X diblok jika masih ada otorisasi MENUNGGU
   * (hook → {@link PendingOtorisasiChecker}; stub false sampai Module 3).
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
          throw new ApiException(HttpStatus.BAD_REQUEST,
              "Jenis HAK OTORISASI tidak dikenal: " + jenis);
        }
        desired.add(jenis);
      }
    }

    List<String> current = hakRepository.findByUserId(userId).stream()
        .map(UserHakOtorisasi::getJenisOtorisasi)
        .toList();

    for (String existing : current) {
      if (!desired.contains(existing)
          && pendingOtorisasiChecker.hasPendingForAssignee(userId, existing)) {
        throw new ApiException(HttpStatus.BAD_REQUEST,
            "Tidak dapat mencabut HAK " + existing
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
  public UserLimitsDto upsertLimits(Long userId, BigDecimal limitTeller, BigDecimal limitReversal) {
    if (limitTeller != null && limitTeller.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Limit teller tidak boleh negatif");
    }
    if (limitReversal != null && limitReversal.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Limit reversal tidak boleh negatif");
    }

    UserLimits row = limitsRepository.findById(userId).orElseGet(() -> new UserLimits(userId));
    row.setLimitTeller(limitTeller);
    row.setLimitReversal(limitReversal);
    row.touchUpdatedAt();
    UserLimits saved = limitsRepository.save(row);
    return new UserLimitsDto(saved.getLimitTeller(), saved.getLimitReversal());
  }
}
