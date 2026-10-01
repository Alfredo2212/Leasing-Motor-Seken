package com.motokredit.laporan.nasabah.service;

import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.nasabah.repo.LaporanNasabahRepository;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahListResponse;
import com.motokredit.loan.domain.LoanContractStatus;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanNasabahService {

  private final LaporanNasabahRepository laporanNasabahRepository;
  private final SystemDateService systemDateService;

  public LaporanNasabahService(
      LaporanNasabahRepository laporanNasabahRepository, SystemDateService systemDateService) {
    this.laporanNasabahRepository = laporanNasabahRepository;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public LaporanNasabahListResponse list(String q, Boolean aktif, Boolean hasRekening) {
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    var items =
        laporanNasabahRepository.findNasabahList(
            LoanContractStatus.DRAFT_INPUT, qBlank, like, aktif, hasRekening);
    return new LaporanNasabahListResponse(systemDateService.current(), items);
  }
}
