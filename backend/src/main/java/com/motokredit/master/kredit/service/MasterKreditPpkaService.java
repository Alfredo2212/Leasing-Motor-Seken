package com.motokredit.master.kredit.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.kredit.domain.MasterKreditPpkaCoa;
import com.motokredit.master.kredit.repo.MasterKreditPpkaCoaRepository;
import com.motokredit.master.kredit.web.dto.MasterKreditPpkaResponse;
import com.motokredit.master.kredit.web.dto.UpdateMasterKreditPpkaRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MasterKreditPpkaService {

  public static final String MSG_COA_BELUM_DIATUR =
      "COA Belum diatur (mapping PPKA Master Kredit belum lengkap)";

  private final MasterKreditPpkaCoaRepository ppkaRepository;
  private final ChartOfAccountRepository coaRepository;

  public MasterKreditPpkaService(
      MasterKreditPpkaCoaRepository ppkaRepository, ChartOfAccountRepository coaRepository) {
    this.ppkaRepository = ppkaRepository;
    this.coaRepository = coaRepository;
  }

  @Transactional(readOnly = true)
  public MasterKreditPpkaResponse get() {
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
  public MasterKreditPpkaResponse update(UpdateMasterKreditPpkaRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request mapping PPKA wajib diisi.");
    }

    MasterKreditPpkaCoa row = requireSingleton();
    row.setCoaAsetPencadanganId(resolveLeafOrNull(request.coaAsetPencadanganId(), "Aset Pencadangan PPKA"));
    row.setCoaBebanPencadanganId(
        resolveLeafOrNull(request.coaBebanPencadanganId(), "Beban Pencadangan PPKA"));
    row.setCoaPendapatanPemulihanId(
        resolveLeafOrNull(request.coaPendapatanPemulihanId(), "Pendapatan Pemulihan PPKA"));
    row.touchUpdatedAt();

    markUsedIfPresent(row.getCoaAsetPencadanganId());
    markUsedIfPresent(row.getCoaBebanPencadanganId());
    markUsedIfPresent(row.getCoaPendapatanPemulihanId());

    return toResponse(ppkaRepository.save(row));
  }

  private MasterKreditPpkaCoa requireSingleton() {
    return ppkaRepository
        .findById(MasterKreditPpkaCoa.SINGLETON_ID)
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
    ChartOfAccount coa =
        coaRepository
            .findById(coaId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.BAD_REQUEST, "COA " + label + " tidak ditemukan."));
    if (coa.isRootLocked()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA " + label + " tidak boleh root terkunci.");
    }
    if (coaRepository.existsByParentId(coa.getId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA " + label + " harus leaf (bukan parent).");
    }
    return coa.getId();
  }

  private void markUsedIfPresent(Long coaId) {
    if (coaId == null) {
      return;
    }
    ChartOfAccount coa = coaRepository.findById(coaId).orElse(null);
    if (coa != null && !coa.isUsedFlag()) {
      coa.setUsedFlag(true);
      coa.touchUpdatedAt();
      coaRepository.save(coa);
    }
  }

  private MasterKreditPpkaResponse toResponse(MasterKreditPpkaCoa row) {
    return new MasterKreditPpkaResponse(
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
