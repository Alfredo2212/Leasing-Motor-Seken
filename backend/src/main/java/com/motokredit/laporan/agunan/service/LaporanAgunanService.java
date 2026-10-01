package com.motokredit.laporan.agunan.service;

import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.agunan.repo.LaporanAgunanRepository;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanListResponse;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanAgunanService {

  private final LaporanAgunanRepository laporanAgunanRepository;
  private final SystemDateService systemDateService;

  public LaporanAgunanService(
      LaporanAgunanRepository laporanAgunanRepository, SystemDateService systemDateService) {
    this.laporanAgunanRepository = laporanAgunanRepository;
    this.systemDateService = systemDateService;
  }

  /**
   * Layer 1 console: 1 baris = 1 agunan COMPLETE. DRAFT diabaikan. COMPLETE tanpa loan tetap
   * ikut.
   */
  @Transactional(readOnly = true)
  public LaporanAgunanListResponse list(String q) {
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    var items = laporanAgunanRepository.findAgunanList(qBlank, like);
    return new LaporanAgunanListResponse(systemDateService.current(), items);
  }
}
