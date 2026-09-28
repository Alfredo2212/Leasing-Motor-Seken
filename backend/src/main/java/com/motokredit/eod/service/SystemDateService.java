package com.motokredit.eod.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.SystemBusinessDate;
import com.motokredit.eod.repo.SystemBusinessDateRepository;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tanggal sistem bisnis (bukan kalender server mentah). Dipakai teller, aktivasi, EOD.
 */
@Service
public class SystemDateService {

  private static final short SINGLETON_ID = 1;

  private final SystemBusinessDateRepository repository;

  public SystemDateService(SystemBusinessDateRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public LocalDate current() {
    return requireRow().getBusinessDate();
  }

  /** Maju D → D+1 setelah EOD sukses. */
  @Transactional
  public LocalDate advanceOneDay() {
    SystemBusinessDate row = requireRow();
    LocalDate next = row.getBusinessDate().plusDays(1);
    row.setBusinessDate(next);
    row.touchUpdatedAt();
    repository.save(row);
    return next;
  }

  private SystemBusinessDate requireRow() {
    return repository
        .findById(SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tanggal sistem belum diinisialisasi. Jalankan migrasi V22."));
  }
}
