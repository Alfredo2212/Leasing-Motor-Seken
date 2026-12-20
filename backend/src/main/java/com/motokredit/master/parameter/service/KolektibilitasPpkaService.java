package com.motokredit.master.parameter.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.parameter.domain.KolektibilitasPpkaCoa;
import com.motokredit.master.parameter.repo.KolektibilitasPpkaCoaRepository;
import com.motokredit.master.parameter.web.dto.KolektibilitasPpkaResponse;
import com.motokredit.master.parameter.web.dto.UpdateKolektibilitasPpkaRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KolektibilitasPpkaService {

  public static final String MSG_COA_BELUM_DIATUR =
      "COA Belum diatur (mapping PPKA Kolektabilitas belum lengkap)";

  private final KolektibilitasPpkaCoaRepository ppkaRepository;
  private final ChartOfAccountRepository coaRepository;
  private final CoaService coaService;

  public KolektibilitasPpkaService(
      KolektibilitasPpkaCoaRepository ppkaRepository,
      ChartOfAccountRepository coaRepository,
      CoaService coaService) {
    this.ppkaRepository = ppkaRepository;
    this.coaRepository = coaRepository;
    this.coaService = coaService;
  }

  @Transactional(readOnly = true)
  public KolektibilitasPpkaResponse get() {
    return toResponse(requireSingleton());
  }

  @Transactional(readOnly = true)
  public boolean isComplete() {
    return requireSingleton().isComplete();
  }

  /**
   * Gate dropping / Setuju / EOD PPKA — blueprint §0 no.51c / 52e.
   * Pesan wajib mengandung "COA Belum diatur".
   */
  @Transactional(readOnly = true)
  public void requireCompleteForDropping() {
    if (!isComplete()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
  }

  @Transactional
  public KolektibilitasPpkaResponse update(UpdateKolektibilitasPpkaRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request mapping PPKA wajib diisi.");
    }

    KolektibilitasPpkaCoa row = requireSingleton();
    row.setCoaAsetPencadanganId(resolveLeafOrNull(request.coaAsetPencadanganId(), "Aset Pencadangan PPKA"));
    row.setCoaBebanPencadanganId(
        resolveLeafOrNull(request.coaBebanPencadanganId(), "Beban Pencadangan PPKA"));
    row.setCoaPendapatanPemulihanId(
        resolveLeafOrNull(request.coaPendapatanPemulihanId(), "Pendapatan Pemulihan PPKA"));
    row.touchUpdatedAt();

    coaService.markUsed(row.getCoaAsetPencadanganId());
    coaService.markUsed(row.getCoaBebanPencadanganId());
    coaService.markUsed(row.getCoaPendapatanPemulihanId());

    return toResponse(ppkaRepository.save(row));
  }

  private KolektibilitasPpkaCoa requireSingleton() {
    return ppkaRepository
        .findById(KolektibilitasPpkaCoa.SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Konfigurasi mapping PPKA belum diinisialisasi."));
  }

  private Long resolveLeafOrNull(Long coaId, String label) {
    if (coaId == null) {
      return null;
    }
    return coaService.requireLeafForMapping(coaId, label).getId();
  }

  private KolektibilitasPpkaResponse toResponse(KolektibilitasPpkaCoa row) {
    return new KolektibilitasPpkaResponse(
        row.getCoaAsetPencadanganId(),
        labelOf(row.getCoaAsetPencadanganId()),
        row.getCoaBebanPencadanganId(),
        labelOf(row.getCoaBebanPencadanganId()),
        row.getCoaPendapatanPemulihanId(),
        labelOf(row.getCoaPendapatanPemulihanId()),
        row.isComplete(),
        row.getUpdatedAt());
  }

  private String labelOf(Long coaId) {
    if (coaId == null) {
      return null;
    }
    return coaRepository
        .findById(coaId)
        .map(c -> c.getKode() + " — " + c.getNama())
        .orElse(null);
  }
}
