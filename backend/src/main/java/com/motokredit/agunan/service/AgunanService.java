package com.motokredit.agunan.service;

import com.motokredit.access.service.OperasionalListCabangSupport;
import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanFoto;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanFotoRepository;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.agunan.web.dto.AgunanFotoItemResponse;
import com.motokredit.agunan.web.dto.AgunanGandaCheckResponse;
import com.motokredit.agunan.web.dto.AgunanGandaMatchResponse;
import com.motokredit.agunan.web.dto.AgunanListItemResponse;
import com.motokredit.agunan.web.dto.AgunanMutationResponse;
import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.agunan.web.dto.CreateAgunanRequest;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.otorisasi.service.OtorisasiPengkinianService;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.PeringatanKreditSettings;
import com.motokredit.master.parameter.repo.PeringatanKreditSettingsRepository;
import com.motokredit.loan.web.dto.LoanAgunanRingkasDto;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AgunanService {

  private static final short PERINGATAN_KREDIT_ID = 1;
  private static final int GANDA_TAMPIL_MAKS = 3;

  private final AgunanRepository agunanRepository;
  private final AgunanFotoRepository fotoRepository;
  private final AgunanFileStorageService fileStorageService;
  private final LoanContractRepository loanContractRepository;
  private final DebiturRepository debiturRepository;
  private final OtorisasiPengkinianService pengkinianService;
  private final PeringatanKreditSettingsRepository peringatanKreditRepo;
  private final UserAccountRepository userAccountRepository;

  public AgunanService(
      AgunanRepository agunanRepository,
      AgunanFotoRepository fotoRepository,
      AgunanFileStorageService fileStorageService,
      LoanContractRepository loanContractRepository,
      DebiturRepository debiturRepository,
      OtorisasiPengkinianService pengkinianService,
      PeringatanKreditSettingsRepository peringatanKreditRepo,
      UserAccountRepository userAccountRepository) {
    this.agunanRepository = agunanRepository;
    this.fotoRepository = fotoRepository;
    this.fileStorageService = fileStorageService;
    this.loanContractRepository = loanContractRepository;
    this.debiturRepository = debiturRepository;
    this.pengkinianService = pengkinianService;
    this.peringatanKreditRepo = peringatanKreditRepo;
    this.userAccountRepository = userAccountRepository;
  }

  @Transactional(readOnly = true)
  public List<AgunanListItemResponse> list(
      Long loanContractId, String cabangFilter, List<String> mlScope) {
    if (mlScope == null || mlScope.isEmpty()) {
      return List.of();
    }
    List<Agunan> rows =
        loanContractId == null
            ? agunanRepository.findAllByOrderByCreatedAtDesc()
            : agunanRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId);
    Map<Long, LoanContract> loansById = loadLoansForAgunan(rows);
    Map<Long, UserAccount> creators = loadCreators(loansById.values());
    return rows.stream()
        .map(a -> toListItem(a, loansById, creators))
        .filter(
            item ->
                item.listCabang() != null
                    && OperasionalListCabangSupport.matchesCabangFilter(
                        item.listCabang(), cabangFilter, mlScope))
        .toList();
  }

  @Transactional(readOnly = true)
  public AgunanResponse get(Long id) {
    return toResponse(requireAgunan(id));
  }

  /**
   * Baca saja sebelum simpan. Sakelar mati atau nomor belum lengkap: tidak ada konflik dan
   * tidak mencari duplikat. Tidak menolak simpan.
   */
  @Transactional(readOnly = true)
  public AgunanGandaCheckResponse cekGanda(
      String nomorRangka, String nomorMesin, String bpkbNomor, Long excludeId) {
    if (!peringatanAgunanGandaAktif()) {
      return AgunanGandaCheckResponse.tidakAda();
    }
    String rangka = blankToNull(nomorRangka);
    String mesin = blankToNull(nomorMesin);
    String bpkb = blankToNull(bpkbNomor);
    if (rangka == null || mesin == null || bpkb == null) {
      return AgunanGandaCheckResponse.tidakAda();
    }
    List<AgunanGandaMatchResponse> rows =
        agunanRepository.findGandaPadaKreditAktif(
            rangka, mesin, bpkb, excludeId, LoanContractStatus.ACTIVE);
    if (rows.isEmpty()) {
      return AgunanGandaCheckResponse.tidakAda();
    }
    List<AgunanGandaMatchResponse> shown =
        rows.stream().limit(GANDA_TAMPIL_MAKS).map(AgunanService::tampilGanda).toList();
    return new AgunanGandaCheckResponse(true, rows.size(), shown);
  }

  @Transactional(readOnly = true)
  public List<LoanAgunanRingkasDto> listRingkasByLoan(Long loanContractId) {
    return agunanRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId).stream()
        .map(this::toRingkas)
        .toList();
  }

  /**
   * LTV (%) = Plafon / Σ Nilai Taksasi × 100. Null jika belum ada taksasi valid atau plafon kosong.
   * Hanya agunan COMPLETE.
   */
  @Transactional(readOnly = true)
  public BigDecimal computeLtvPercent(Long loanContractId, BigDecimal plafon) {
    if (plafon == null || plafon.compareTo(BigDecimal.ZERO) <= 0) {
      return null;
    }
    BigDecimal sum = agunanRepository.sumNilaiTaksasiByLoan(loanContractId);
    if (sum == null || sum.compareTo(BigDecimal.ZERO) <= 0) {
      return null;
    }
    return plafon
        .multiply(BigDecimal.valueOf(100))
        .divide(sum, 2, RoundingMode.HALF_UP);
  }

  @Transactional
  public AgunanResponse create(
      CreateAgunanRequest request, MultipartFile[] fotos, boolean asDraft, UserAccount actor) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Payload tidak valid.");
    }
    String status = asDraft ? AgunanStatus.DRAFT : AgunanStatus.COMPLETE;
    Long loanId = resolveLoanContractId(request.loanContractId(), status);
    if (loanId != null) {
      assertMutasiHomeOnLoan(loanId, actor);
    }

    Agunan a = new Agunan();
    a.setLoanContractId(loanId);
    a.setStatus(status);
    applyFields(a, request);
    a = agunanRepository.save(a);

    saveFotos(a.getId(), fotos);
    return toResponse(a);
  }

  @Transactional
  public AgunanMutationResponse update(
      Long id,
      CreateAgunanRequest request,
      MultipartFile[] fotos,
      List<Long> hapusFotoIds,
      boolean asDraft,
      UserAccount actor) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Payload tidak valid.");
    }
    Agunan a = requireAgunan(id);
    assertMutasiHomeOnAgunan(a, actor);
    if (AgunanStatus.COMPLETE.equals(a.getStatus())) {
      if (asDraft) {
        throw new ApiException(
            HttpStatus.CONFLICT, "Data COMPLETE tidak dapat disimpan sebagai draft.");
      }
      OtorisasiPengkinianService.AjukanResult pengkinian =
          pengkinianService.ajukanAgunan(a, request, fotos, hapusFotoIds, actor);
      return new AgunanMutationResponse(
          pengkinian.message(), toResponse(a), pengkinian.otorisasiRequestId());
    }

    String status = asDraft ? AgunanStatus.DRAFT : AgunanStatus.COMPLETE;
    Long loanId = resolveLoanContractId(request.loanContractId(), status);
    if (loanId != null) {
      assertMutasiHomeOnLoan(loanId, actor);
    }

    a.setLoanContractId(loanId);
    a.setStatus(status);
    applyFields(a, request);
    a = agunanRepository.save(a);

    deleteFotos(a.getId(), hapusFotoIds);
    saveFotos(a.getId(), fotos);
    String msg = asDraft ? "Draft agunan diperbarui." : "Agunan berhasil diubah.";
    return new AgunanMutationResponse(msg, toResponse(a));
  }

  @Transactional
  public void deleteFoto(Long agunanId, Long fotoId) {
    Agunan agunan = requireAgunan(agunanId);
    if (AgunanStatus.COMPLETE.equals(agunan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Hapus foto agunan COMPLETE dilakukan dari form edit agar masuk pengajuan pengkinian.");
    }
    AgunanFoto foto =
        fotoRepository
            .findByIdAndAgunanId(fotoId, agunanId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan."));
    fileStorageService.deleteFotoFile(foto.getFilePath());
    fotoRepository.delete(foto);
  }

  @Transactional(readOnly = true)
  public Resource loadFotoResource(Long agunanId, Long fotoId) {
    requireAgunan(agunanId);
    AgunanFoto foto =
        fotoRepository
            .findByIdAndAgunanId(fotoId, agunanId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan."));
    return fileStorageService.loadFoto(foto.getFilePath());
  }

  @Transactional(readOnly = true)
  public String fotoOriginalFilename(Long agunanId, Long fotoId) {
    return fotoRepository
        .findByIdAndAgunanId(fotoId, agunanId)
        .map(AgunanFoto::getOriginalFilename)
        .orElse(null);
  }

  @Transactional(readOnly = true)
  public String fotoFilePath(Long agunanId, Long fotoId) {
    return fotoRepository
        .findByIdAndAgunanId(fotoId, agunanId)
        .map(AgunanFoto::getFilePath)
        .orElse(null);
  }

  private Long resolveLoanContractId(Long loanContractId, String status) {
    if (AgunanStatus.COMPLETE.equals(status)) {
      if (loanContractId == null) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Kredit terkait wajib dipilih untuk status Complete.");
      }
    }
    if (loanContractId == null) {
      return null;
    }
    if (!loanContractRepository.existsById(loanContractId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kredit tidak ditemukan.");
    }
    return loanContractId;
  }

  private void deleteFotos(Long agunanId, List<Long> hapusFotoIds) {
    if (hapusFotoIds == null || hapusFotoIds.isEmpty()) {
      return;
    }
    for (Long fotoId : hapusFotoIds) {
      if (fotoId == null) {
        continue;
      }
      fotoRepository
          .findByIdAndAgunanId(fotoId, agunanId)
          .ifPresent(
              foto -> {
                fileStorageService.deleteFotoFile(foto.getFilePath());
                fotoRepository.delete(foto);
              });
    }
  }

  private void saveFotos(Long agunanId, MultipartFile[] fotos) {
    if (fotos == null || fotos.length == 0) {
      return;
    }
    int urutan = (int) fotoRepository.countByAgunanId(agunanId);
    for (MultipartFile file : fotos) {
      if (file == null || file.isEmpty()) {
        continue;
      }
      String path = fileStorageService.storeFoto(agunanId, file);
      if (path == null) {
        continue;
      }
      AgunanFoto foto = new AgunanFoto();
      foto.setAgunanId(agunanId);
      foto.setFilePath(path);
      foto.setOriginalFilename(file.getOriginalFilename());
      foto.setUrutan(urutan++);
      fotoRepository.save(foto);
    }
  }

  private void applyFields(Agunan a, CreateAgunanRequest request) {
    a.setJenisKendaraan(blankToNull(request.jenisKendaraan()));
    a.setMerk(blankToNull(request.merk()));
    a.setTipe(blankToNull(request.tipe()));
    a.setTahunPembuatan(request.tahunPembuatan());
    a.setNomorPolisi(blankToNull(request.nomorPolisi()));
    a.setNomorMesin(blankToNull(request.nomorMesin()));
    a.setNomorRangka(blankToNull(request.nomorRangka()));
    a.setWarna(blankToNull(request.warna()));
    a.setStnkNomor(blankToNull(request.stnkNomor()));
    a.setStnkBerlakuMulai(request.stnkBerlakuMulai());
    a.setStnkBerlakuSampai(request.stnkBerlakuSampai());
    a.setBpkbAtasNama(blankToNull(request.bpkbAtasNama()));
    a.setBpkbNomor(blankToNull(request.bpkbNomor()));
    a.setBpkbTanggalDikeluarkan(request.bpkbTanggalDikeluarkan());
    a.setBpkbPemilik(blankToNull(request.bpkbPemilik()));
    a.setNilaiTaksasi(request.nilaiTaksasi());
    a.setKeterangan(blankToNull(request.keterangan()));
    a.touchUpdatedAt();
  }

  private Agunan requireAgunan(Long id) {
    return agunanRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Agunan tidak ditemukan."));
  }

  private Map<Long, LoanContract> loadLoansForAgunan(List<Agunan> rows) {
    if (rows == null || rows.isEmpty()) {
      return Map.of();
    }
    List<Long> ids =
        rows.stream()
            .map(Agunan::getLoanContractId)
            .filter(id -> id != null)
            .distinct()
            .toList();
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<Long, LoanContract> map = new HashMap<>();
    for (LoanContract loan : loanContractRepository.findAllById(ids)) {
      map.put(loan.getId(), loan);
    }
    return map;
  }

  private Map<Long, UserAccount> loadCreators(Iterable<LoanContract> loans) {
    List<Long> ids = new java.util.ArrayList<>();
    for (LoanContract loan : loans) {
      if (loan.getCreatedByUserId() != null) {
        ids.add(loan.getCreatedByUserId());
      }
    }
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<Long, UserAccount> map = new HashMap<>();
    for (UserAccount u : userAccountRepository.findAllById(ids)) {
      map.put(u.getId(), u);
    }
    return map;
  }

  private void assertMutasiHomeOnAgunan(Agunan a, UserAccount actor) {
    if (a.getLoanContractId() != null) {
      assertMutasiHomeOnLoan(a.getLoanContractId(), actor);
    }
  }

  private void assertMutasiHomeOnLoan(Long loanId, UserAccount actor) {
    LoanContract loan =
        loanContractRepository
            .findById(loanId)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Kredit tidak ditemukan."));
    UserAccount creator = null;
    if (loan.getCreatedByUserId() != null) {
      creator = userAccountRepository.findById(loan.getCreatedByUserId()).orElse(null);
    }
    OperasionalListCabangSupport.assertMutasiHome(loan, creator, actor);
  }

  private String dimensiCabang(LoanContract loan, Map<Long, UserAccount> creators) {
    if (loan == null) {
      return null;
    }
    UserAccount creator =
        loan.getCreatedByUserId() == null ? null : creators.get(loan.getCreatedByUserId());
    return OperasionalListCabangSupport.resolveDimensiCabang(
        loan, OperasionalListCabangSupport.resolveCreatorHome(creator));
  }

  private AgunanListItemResponse toListItem(
      Agunan a, Map<Long, LoanContract> loansById, Map<Long, UserAccount> creators) {
    LoanContract loan =
        a.getLoanContractId() == null ? null : loansById.get(a.getLoanContractId());
    Debitur d =
        loan == null ? null : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    int jumlahFoto = (int) fotoRepository.countByAgunanId(a.getId());
    return new AgunanListItemResponse(
        a.getId(),
        a.getLoanContractId(),
        a.getStatus(),
        loan != null ? loan.getNoReferensiInternal() : null,
        loan != null ? loan.getNomorKontrak() : null,
        d != null ? d.getCif() : null,
        d != null ? d.getNamaLengkap() : null,
        loan != null ? loan.getStatus() : null,
        a.getJenisKendaraan(),
        a.getMerk(),
        a.getTipe(),
        a.getNomorPolisi(),
        a.getNilaiTaksasi(),
        jumlahFoto,
        dimensiCabang(loan, creators),
        a.getCreatedAt());
  }

  private LoanAgunanRingkasDto toRingkas(Agunan a) {
    int jumlahFoto = (int) fotoRepository.countByAgunanId(a.getId());
    return new LoanAgunanRingkasDto(
        a.getId(),
        a.getJenisKendaraan(),
        a.getMerk(),
        a.getTipe(),
        a.getNomorPolisi(),
        a.getNilaiTaksasi(),
        jumlahFoto);
  }

  private AgunanResponse toResponse(Agunan a) {
    LoanContract loan =
        a.getLoanContractId() == null
            ? null
            : loanContractRepository.findById(a.getLoanContractId()).orElse(null);
    Debitur d =
        loan == null ? null : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    List<AgunanFotoItemResponse> foto =
        fotoRepository.findByAgunanIdOrderByUrutanAscIdAsc(a.getId()).stream()
            .map(
                f ->
                    new AgunanFotoItemResponse(
                        f.getId(),
                        f.getFilePath(),
                        f.getOriginalFilename(),
                        f.getUrutan(),
                        f.getCreatedAt()))
            .toList();
    return new AgunanResponse(
        a.getId(),
        a.getLoanContractId(),
        a.getStatus(),
        loan != null ? loan.getNoReferensiInternal() : null,
        loan != null ? loan.getNomorKontrak() : null,
        loan != null ? loan.getNomorRekeningKredit() : null,
        d != null ? d.getCif() : null,
        d != null ? d.getNamaLengkap() : null,
        loan != null ? loan.getStatus() : null,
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
        a.getUpdatedAt(),
        pengkinianService.isMenungguAgunan(a.getId()));
  }

  private boolean peringatanAgunanGandaAktif() {
    return peringatanKreditRepo
        .findById(PERINGATAN_KREDIT_ID)
        .map(PeringatanKreditSettings::isPeringatanAgunanGanda)
        .orElse(true);
  }

  private static AgunanGandaMatchResponse tampilGanda(AgunanGandaMatchResponse row) {
    return new AgunanGandaMatchResponse(
        blankToNull(row.nomorRangka()),
        blankToNull(row.nomorMesin()),
        blankToNull(row.bpkbNomor()),
        blankToNull(row.noReferensiInternal()),
        blankToNull(row.nomorKontrak()),
        blankToNull(row.namaNasabah()));
  }

  private static String blankToNull(String s) {
    if (s == null) {
      return null;
    }
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
