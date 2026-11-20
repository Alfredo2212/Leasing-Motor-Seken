package com.motokredit.laporan.agunan.service;

import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanFoto;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanFotoRepository;
import com.motokredit.agunan.service.AgunanFileStorageService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.agunan.repo.LaporanAgunanRepository;
import com.motokredit.laporan.common.LaporanCabangSlice;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanDetailResponse;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanFotoItemResponse;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanListResponse;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.repo.LoanContractRepository;
import java.util.List;
import java.util.List;
import java.util.Locale;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanAgunanService {

  private final LaporanAgunanRepository laporanAgunanRepository;
  private final AgunanFotoRepository agunanFotoRepository;
  private final LoanContractRepository loanContractRepository;
  private final AgunanFileStorageService agunanFileStorageService;
  private final SystemDateService systemDateService;

  public LaporanAgunanService(
      LaporanAgunanRepository laporanAgunanRepository,
      AgunanFotoRepository agunanFotoRepository,
      LoanContractRepository loanContractRepository,
      AgunanFileStorageService agunanFileStorageService,
      SystemDateService systemDateService) {
    this.laporanAgunanRepository = laporanAgunanRepository;
    this.agunanFotoRepository = agunanFotoRepository;
    this.loanContractRepository = loanContractRepository;
    this.agunanFileStorageService = agunanFileStorageService;
    this.systemDateService = systemDateService;
  }

  /**
   * Layer 1 console: 1 baris = 1 agunan COMPLETE. DRAFT diabaikan. COMPLETE tanpa loan tetap
   * ikut.
   */
  @Transactional(readOnly = true)
  public LaporanAgunanListResponse list(String q, String cabangFilter, List<String> mlScope) {
    if (mlScope == null || mlScope.isEmpty()) {
      return new LaporanAgunanListResponse(systemDateService.current(), List.of());
    }
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    List<String> cabangs = LaporanCabangSlice.concreteBranches(cabangFilter, mlScope);
    boolean cabangBlank = cabangs.isEmpty();
    java.util.Collection<String> cabangParam = cabangBlank ? List.of("") : cabangs;

    var items = laporanAgunanRepository.findAgunanList(qBlank, like, cabangBlank, cabangParam);
    return new LaporanAgunanListResponse(systemDateService.current(), items);
  }

  /**
   * Layer 2 detail: hanya COMPLETE. Field agunan + norek ringkas + metadata foto. DRAFT /
   * tidak ada → 404.
   */
  @Transactional(readOnly = true)
  public LaporanAgunanDetailResponse detail(Long id) {
    Agunan a = requireCompleteAgunan(id);
    String norek = resolveNomorRekeningKredit(a.getLoanContractId());
    List<LaporanAgunanFotoItemResponse> foto = toFotoItems(a.getId());
    return new LaporanAgunanDetailResponse(
        a.getId(),
        a.getStatus(),
        norek,
        a.getJenisKendaraan(),
        a.getMerk(),
        a.getTipe(),
        a.getTahunPembuatan(),
        a.getNomorPolisi(),
        a.getNomorMesin(),
        a.getNomorRangka(),
        a.getWarna(),
        a.getStnkNomor(),
        a.getStnkBerlakuMulai(),
        a.getStnkBerlakuSampai(),
        a.getBpkbAtasNama(),
        a.getBpkbNomor(),
        a.getBpkbTanggalDikeluarkan(),
        a.getBpkbPemilik(),
        a.getNilaiTaksasi(),
        a.getKeterangan(),
        foto,
        a.getCreatedAt(),
        a.getUpdatedAt());
  }

  /** Binary foto read-only untuk user laporan; agunan wajib COMPLETE. */
  @Transactional(readOnly = true)
  public Resource loadFotoResource(Long agunanId, Long fotoId) {
    requireCompleteAgunan(agunanId);
    AgunanFoto foto =
        agunanFotoRepository
            .findByIdAndAgunanId(fotoId, agunanId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan."));
    return agunanFileStorageService.loadFoto(foto.getFilePath());
  }

  @Transactional(readOnly = true)
  public String fotoOriginalFilename(Long agunanId, Long fotoId) {
    requireCompleteAgunan(agunanId);
    return agunanFotoRepository
        .findByIdAndAgunanId(fotoId, agunanId)
        .map(AgunanFoto::getOriginalFilename)
        .orElse(null);
  }

  @Transactional(readOnly = true)
  public String fotoFilePath(Long agunanId, Long fotoId) {
    requireCompleteAgunan(agunanId);
    return agunanFotoRepository
        .findByIdAndAgunanId(fotoId, agunanId)
        .map(AgunanFoto::getFilePath)
        .orElse(null);
  }

  private Agunan requireCompleteAgunan(Long id) {
    Agunan a =
        laporanAgunanRepository
            .findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Agunan tidak ditemukan."));
    if (!AgunanStatus.COMPLETE.equalsIgnoreCase(a.getStatus())) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Agunan tidak ditemukan.");
    }
    return a;
  }

  private String resolveNomorRekeningKredit(Long loanContractId) {
    if (loanContractId == null) {
      return null;
    }
    return loanContractRepository
        .findById(loanContractId)
        .map(LoanContract::getNomorRekeningKredit)
        .orElse(null);
  }

  private List<LaporanAgunanFotoItemResponse> toFotoItems(Long agunanId) {
    return agunanFotoRepository.findByAgunanIdOrderByUrutanAscIdAsc(agunanId).stream()
        .map(
            f ->
                new LaporanAgunanFotoItemResponse(
                    f.getId(),
                    f.getOriginalFilename(),
                    f.getUrutan(),
                    f.getCreatedAt(),
                    "/api/laporan/agunan/" + agunanId + "/foto/" + f.getId()))
        .toList();
  }
}
