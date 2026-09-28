package com.motokredit.collection.service;

import com.motokredit.collection.repo.CollectionJtoRepository;
import com.motokredit.collection.web.dto.JtoListResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContractStatus;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectionJtoService {

  private final CollectionJtoRepository collectionJtoRepository;
  private final SystemDateService systemDateService;

  public CollectionJtoService(
      CollectionJtoRepository collectionJtoRepository, SystemDateService systemDateService) {
    this.collectionJtoRepository = collectionJtoRepository;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public JtoListResponse list(
      LocalDate tglFrom, LocalDate tglTo, Integer minHariTunggak, Short kol) {
    if (tglFrom != null && tglTo != null && tglFrom.isAfter(tglTo)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Rentang tanggal JTO tidak valid (dari > sampai).");
    }
    if (minHariTunggak != null && minHariTunggak < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Minimal hari tunggak tidak boleh negatif.");
    }
    if (kol != null && (kol < 1 || kol > 5)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "KOL harus antara 1–5.");
    }

    LocalDate asOf = systemDateService.currentBusinessDate();
    var items =
        collectionJtoRepository.findJtoList(
            LoanContractStatus.ACTIVE,
            InstallmentStatus.PAID,
            asOf,
            tglFrom,
            tglTo,
            minHariTunggak,
            kol);
    return new JtoListResponse(asOf, items);
  }
}
