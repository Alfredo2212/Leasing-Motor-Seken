package com.motokredit.loan.service;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.web.dto.DroppingPreflightResponse;
import com.motokredit.master.domain.Product;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.parameter.service.KolektibilitasPpkaService;
import com.motokredit.master.repo.ProductRepository;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.web.dto.OtorisasiKandidatItemResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phase 3.2.1 — preflight Ajukan Dropping (gate PPKA + kandidat).
 * Minta Otorisasi / otor langsung = Phase 3.2.2.
 */
@Service
public class LoanDroppingService {

  private static final String MSG_COA_POKOK =
      "COA Belum diatur — lengkapi COA Pokok (arah drop) di Master Produk.";

  private final LoanContractRepository loanContractRepository;
  private final KolektibilitasPpkaService ppkaService;
  private final MasterKreditJenisBiayaService jenisBiayaService;
  private final MasterTransaksiService masterTransaksiService;
  private final OtorisasiKandidatService kandidatService;
  private final ProductRepository productRepository;

  public LoanDroppingService(
      LoanContractRepository loanContractRepository,
      KolektibilitasPpkaService ppkaService,
      MasterKreditJenisBiayaService jenisBiayaService,
      MasterTransaksiService masterTransaksiService,
      OtorisasiKandidatService kandidatService,
      ProductRepository productRepository) {
    this.loanContractRepository = loanContractRepository;
    this.ppkaService = ppkaService;
    this.jenisBiayaService = jenisBiayaService;
    this.masterTransaksiService = masterTransaksiService;
    this.kandidatService = kandidatService;
    this.productRepository = productRepository;
  }

  /**
   * Cek siap buka window otor: status DRAFT_INPUT + mapping PPKA lengkap.
   * Tanpa PPKA → 400 "COA Belum diatur …".
   */
  @Transactional(readOnly = true)
  public DroppingPreflightResponse preflight(Long loanId) {
    LoanContract loan =
        loanContractRepository
            .findById(loanId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));

    if (!LoanContractStatus.DRAFT_INPUT.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Ajukan Dropping hanya untuk kredit status DRAFT_INPUT (status sekarang: "
              + loan.getStatus()
              + ").");
    }

    requireProductPokokCoa(loan);
    ppkaService.requireCompleteForDropping();
    jenisBiayaService.requireCompleteForLoanBiaya(loan.getId());
    masterTransaksiService.requireTitipanNasabahCoaId();

    List<OtorisasiKandidatItemResponse> kandidat =
        kandidatService.listKandidat(HakOtorisasiCodes.DROPPING_KREDIT);

    return new DroppingPreflightResponse(
        loan.getId(),
        loan.getNoReferensiInternal(),
        loan.getStatus(),
        true,
        "Siap ajukan dropping. Pilih tukang otor.",
        kandidat);
  }

  private void requireProductPokokCoa(LoanContract loan) {
    if (loan.getProductId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Produk kredit wajib terisi sebelum ajukan dropping.");
    }
    Product product =
        productRepository
            .findById(loan.getProductId())
            .orElseThrow(
                () -> new ApiException(HttpStatus.BAD_REQUEST, "Produk kredit tidak ditemukan."));
    if (!product.isPokokCoaLengkap()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_POKOK);
    }
  }
}
