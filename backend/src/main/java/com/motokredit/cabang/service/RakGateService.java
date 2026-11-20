package com.motokredit.cabang.service;

import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * PHASE 12.1 — Gate RAK lengkap (Cabang §3.1). Setiap unit aktif wajib pasangan leaf RAK aktiva
 * (1xxxxx) + passiva (2xxxxx) sebelum posting jurnal / EOD.
 */
@Service
public class RakGateService {

  public static final String MSG_PREFIX = "RAK belum lengkap";

  private final MasterCabangRepository cabangRepository;
  private final ChartOfAccountRepository coaRepository;

  public RakGateService(
      MasterCabangRepository cabangRepository, ChartOfAccountRepository coaRepository) {
    this.cabangRepository = cabangRepository;
    this.coaRepository = coaRepository;
  }

  /** Tolak jika ada unit aktif tanpa pasangan RAK lengkap. */
  @Transactional(readOnly = true)
  public void requireSemuaUnitAktifLengkap() {
    List<String> problems = new ArrayList<>();
    for (MasterCabang unit : cabangRepository.findAllByOrderByKodeCabangAsc()) {
      if (!unit.isAktif()) {
        continue;
      }
      String detail = describeKekurangan(unit.getKodeCabang());
      if (detail != null) {
        problems.add("Cabang " + unit.getKodeCabang() + ": " + detail);
      }
    }
    if (!problems.isEmpty()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, MSG_PREFIX + ". " + String.join(" ", problems) + ".");
    }
  }

  @Transactional(readOnly = true)
  public boolean isLengkap(String kodeCabang) {
    return describeKekurangan(kodeCabang) == null;
  }

  /**
   * @return null jika lengkap; teks kekurangan jika belum
   */
  @Transactional(readOnly = true)
  public String describeKekurangan(String kodeCabang) {
    if (kodeCabang == null || kodeCabang.isBlank()) {
      return "kode cabang kosong";
    }
    String kode = kodeCabang.trim();
    boolean aktiva =
        coaRepository
            .findFirstByRakTrueAndRakKodeCabangAndAktifTrueAndKodeStartingWith(kode, "1")
            .isPresent();
    boolean passiva =
        coaRepository
            .findFirstByRakTrueAndRakKodeCabangAndAktifTrueAndKodeStartingWith(kode, "2")
            .isPresent();
    if (aktiva && passiva) {
      return null;
    }
    List<String> missing = new ArrayList<>();
    if (!aktiva) {
      missing.add("belum ada RAK aktiva (1xxxxx)");
    }
    if (!passiva) {
      missing.add("belum ada RAK passiva (2xxxxx)");
    }
    return String.join(" dan ", missing);
  }

  @Transactional(readOnly = true)
  public ChartOfAccount requireRakAktiva(String kodeCabang) {
    return coaRepository
        .findFirstByRakTrueAndRakKodeCabangAndAktifTrueAndKodeStartingWith(kodeCabang, "1")
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.BAD_REQUEST,
                    MSG_PREFIX
                        + " untuk cabang "
                        + kodeCabang
                        + ": belum ada RAK aktiva (1xxxxx)."));
  }

  @Transactional(readOnly = true)
  public ChartOfAccount requireRakPassiva(String kodeCabang) {
    return coaRepository
        .findFirstByRakTrueAndRakKodeCabangAndAktifTrueAndKodeStartingWith(kodeCabang, "2")
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.BAD_REQUEST,
                    MSG_PREFIX
                        + " untuk cabang "
                        + kodeCabang
                        + ": belum ada RAK passiva (2xxxxx)."));
  }
}
