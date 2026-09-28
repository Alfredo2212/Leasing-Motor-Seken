package com.motokredit.otorisasi.service;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.otorisasi.web.dto.OtorisasiKandidatItemResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OtorisasiKandidatService {

  private final UserAccountRepository userAccountRepository;

  public OtorisasiKandidatService(UserAccountRepository userAccountRepository) {
    this.userAccountRepository = userAccountRepository;
  }

  /**
   * Dropping / pelunasan: HAK saja tanpa limit. Self-authorize boleh.
   * Online/offline stub: selalu online sampai ada presence realtime.
   */
  @Transactional(readOnly = true)
  public List<OtorisasiKandidatItemResponse> listKandidat(String jenis) {
    String normalized = normalizeJenis(jenis);
    if (!HakOtorisasiCodes.DROPPING_KREDIT.equals(normalized)
        && !HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(normalized)) {
      // Overlimit teller/reversal (dengan limit) = phase teller nanti
      if (HakOtorisasiCodes.OTOR_TELLER.equals(normalized)
          || HakOtorisasiCodes.OTOR_REVERSAL.equals(normalized)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Filter limit untuk jenis " + normalized + " belum tersedia di phase ini.");
      }
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis otorisasi tidak dikenal: " + jenis);
    }

    List<UserAccount> users = userAccountRepository.findKandidatOtorisasiTanpaLimit(normalized);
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
