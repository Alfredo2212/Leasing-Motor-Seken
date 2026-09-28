package com.motokredit.collection.service;

import com.motokredit.collection.repo.CollectionKolekRepository;
import com.motokredit.collection.web.dto.KolekListResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContractStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectionKolekService {

  private final CollectionKolekRepository collectionKolekRepository;
  private final SystemDateService systemDateService;

  public CollectionKolekService(
      CollectionKolekRepository collectionKolekRepository, SystemDateService systemDateService) {
    this.collectionKolekRepository = collectionKolekRepository;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public KolekListResponse list(Short kol, Integer minHariTunggak) {
    if (minHariTunggak != null && minHariTunggak < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Minimal hari tunggak tidak boleh negatif.");
    }
    if (kol != null && (kol < 1 || kol > 5)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "KOL harus antara 1–5.");
    }

    var asOf = systemDateService.currentBusinessDate();
    var items =
        collectionKolekRepository.findKolekList(
            LoanContractStatus.ACTIVE, InstallmentStatus.PAID, kol, minHariTunggak);
    return new KolekListResponse(asOf, items);
  }
}
