package com.motokredit.otorisasi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanFoto;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanFotoRepository;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.agunan.service.AgunanFileStorageService;
import com.motokredit.agunan.web.dto.CreateAgunanRequest;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.domain.DebiturKontakDarurat;
import com.motokredit.debitur.domain.Wilayah;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.debitur.repo.WilayahRepository;
import com.motokredit.debitur.service.FileStorageService;
import com.motokredit.debitur.service.Koordinat;
import com.motokredit.debitur.web.dto.KontakDaruratDto;
import com.motokredit.denah.domain.DenahJenis;
import com.motokredit.denah.service.DenahLokasiService;
import com.motokredit.debitur.web.dto.UpdateDebiturRequest;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Pengkinian data COMPLETE (nasabah dan agunan). Bukan transaksi: tidak menyentuh status
 * kredit, jurnal, atau limit.
 */
@Service
public class OtorisasiPengkinianService {

  public static final String SUBJEK_NASABAH = "NASABAH";
  public static final String SUBJEK_AGUNAN = "AGUNAN";

  private static final String MSG_DROPPING =
      "Nasabah ini memiliki kredit yang menunggu otorisasi dropping. Pengkinian data tidak dapat diproses.";
  private static final String MSG_SUDAH_MENUNGGU =
      "Nasabah ini sudah memiliki pengkinian data yang menunggu otorisasi.";
  private static final String MSG_BUKAN_NASABAH =
      "Pengkinian selain nasabah belum dapat diproses.";
  private static final String MSG_DROPPING_AGUNAN =
      "Agunan ini terikat kredit yang menunggu otorisasi dropping. Pengkinian data tidak dapat diproses.";
  private static final String MSG_SUDAH_MENUNGGU_AGUNAN =
      "Agunan ini sudah memiliki pengkinian data yang menunggu otorisasi.";

  private final DebiturRepository debiturRepository;
  private final WilayahRepository wilayahRepository;
  private final LoanContractRepository loanContractRepository;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final OtorisasiKandidatService kandidatService;
  private final PasswordAuthGuard passwordAuthGuard;
  private final FileStorageService fileStorageService;
  private final AgunanRepository agunanRepository;
  private final AgunanFotoRepository agunanFotoRepository;
  private final AgunanFileStorageService agunanFileStorageService;
  private final ObjectMapper objectMapper;
  private final DenahLokasiService denahLokasiService;
  private final OtorisasiEmailService otorisasiEmailService;

  public OtorisasiPengkinianService(
      DebiturRepository debiturRepository,
      WilayahRepository wilayahRepository,
      LoanContractRepository loanContractRepository,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      OtorisasiKandidatService kandidatService,
      PasswordAuthGuard passwordAuthGuard,
      FileStorageService fileStorageService,
      AgunanRepository agunanRepository,
      AgunanFotoRepository agunanFotoRepository,
      AgunanFileStorageService agunanFileStorageService,
      ObjectMapper objectMapper,
      DenahLokasiService denahLokasiService,
      OtorisasiEmailService otorisasiEmailService) {
    this.debiturRepository = debiturRepository;
    this.wilayahRepository = wilayahRepository;
    this.loanContractRepository = loanContractRepository;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.kandidatService = kandidatService;
    this.passwordAuthGuard = passwordAuthGuard;
    this.fileStorageService = fileStorageService;
    this.agunanRepository = agunanRepository;
    this.agunanFotoRepository = agunanFotoRepository;
    this.agunanFileStorageService = agunanFileStorageService;
    this.objectMapper = objectMapper;
    this.denahLokasiService = denahLokasiService;
    this.otorisasiEmailService = otorisasiEmailService;
  }

  public record AjukanResult(String message, Long otorisasiRequestId) {}

  public record ListIdentity(Long debiturId, String cif, String label) {}

  @Transactional(readOnly = true)
  public boolean isMenungguNasabah(Long debiturId) {
    if (debiturId == null) {
      return false;
    }
    return requestRepository.existsByDebiturIdAndJenisAndStatus(
        debiturId, HakOtorisasiCodes.PENGKINIAN_DATA, OtorisasiRequestStatus.MENUNGGU);
  }

  @Transactional(readOnly = true)
  public boolean isMenungguAgunan(Long agunanId) {
    if (agunanId == null) {
      return false;
    }
    return requestRepository.existsByAgunanIdAndJenisAndStatus(
        agunanId, HakOtorisasiCodes.PENGKINIAN_DATA, OtorisasiRequestStatus.MENUNGGU);
  }

  /** Caption list saat tidak ada kontrak: nasabah {@code CIF 00001 — Nama}, agunan pakai label. */
  @Transactional(readOnly = true)
  public String listCaption(OtorisasiRequest req) {
    if (req == null || req.getSnapshotRingkas() == null || req.getSnapshotRingkas().isBlank()) {
      return null;
    }
    try {
      JsonNode n = objectMapper.readTree(req.getSnapshotRingkas());
      if (SUBJEK_AGUNAN.equals(text(n, "subjek"))) {
        String label = textOrNull(n, "label");
        return label == null ? "Agunan" : label;
      }
    } catch (Exception ignored) {
      return null;
    }
    ListIdentity idn = readIdentity(req);
    if (idn == null) {
      return null;
    }
    String cif = idn.cif() == null || idn.cif().isBlank() ? "-" : idn.cif().trim();
    String nama = idn.label() == null || idn.label().isBlank() ? "-" : idn.label().trim();
    return "CIF " + cif + " — " + nama;
  }

  @Transactional(readOnly = true)
  public ListIdentity readIdentity(OtorisasiRequest req) {
    if (req == null || req.getSnapshotRingkas() == null || req.getSnapshotRingkas().isBlank()) {
      return null;
    }
    try {
      JsonNode n = objectMapper.readTree(req.getSnapshotRingkas());
      Long debiturId = n.path("debiturId").isNumber() ? n.get("debiturId").longValue() : req.getDebiturId();
      return new ListIdentity(debiturId, textOrNull(n, "cif"), textOrNull(n, "label"));
    } catch (Exception e) {
      return null;
    }
  }

  @Transactional(readOnly = true)
  public boolean isSubjekNasabah(OtorisasiRequest req) {
    return SUBJEK_NASABAH.equals(text(readRequired(req), "subjek"));
  }

  @Transactional(readOnly = true)
  public boolean isSubjekAgunan(OtorisasiRequest req) {
    return SUBJEK_AGUNAN.equals(text(readRequired(req), "subjek"));
  }

  /**
   * COMPLETE + simpan final. Tidak menulis baris debitur kecuali jalur MEJA (setuju langsung).
   */
  @Transactional
  public AjukanResult ajukan(
      Debitur live,
      UpdateDebiturRequest request,
      MultipartFile fotoNasabah,
      MultipartFile fotoKtp,
      MultipartFile fotoNpwp,
      MultipartFile fotoLokasiKtp,
      MultipartFile fotoLokasiDom,
      MultipartFile fotoLokasiKantor,
      UserAccount pengaju) {
    if (pengaju == null || pengaju.getId() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Sesi login tidak valid.");
    }
    String nik = requireNik(request.nik());
    String nama = blankToNull(request.namaLengkap());
    if (nama == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama lengkap wajib diisi.");
    }
    debiturRepository
        .findByNikAndIdNot(nik, live.getId())
        .ifPresent(
            existing -> {
              throw new ApiException(
                  HttpStatus.CONFLICT,
                  "NIK sudah terdaftar dengan nomor CIF " + existing.getCif());
            });

    fileStorageService.assertUploadableImage(fotoNasabah);
    fileStorageService.assertUploadableImage(fotoKtp);
    fileStorageService.assertUploadableImage(fotoNpwp);
    fileStorageService.assertLokasiImage(fotoLokasiKtp);
    fileStorageService.assertLokasiImage(fotoLokasiDom);
    fileStorageService.assertLokasiImage(fotoLokasiKantor);

    List<Map<String, Object>> perubahan = new ArrayList<>();
    collectPerubahan(perubahan, live, request, nik, nama);
    List<Map<String, Object>> foto = new ArrayList<>();
    addFotoIfPresent(foto, "nasabah", live.getFotoNasabahPath(), fotoNasabah);
    addFotoIfPresent(foto, "ktp", live.getFotoKtpPath(), fotoKtp);
    addFotoIfPresent(foto, "npwp", live.getFotoNpwpPath(), fotoNpwp);
    addFotoIfPresent(foto, "lokasi-ktp", live.getFotoLokasiKtpPath(), fotoLokasiKtp);
    addFotoIfPresent(foto, "lokasi-dom", live.getFotoLokasiDomPath(), fotoLokasiDom);
    addFotoIfPresent(foto, "lokasi-kantor", live.getFotoLokasiKantorPath(), fotoLokasiKantor);
    if (perubahan.isEmpty() && foto.isEmpty()) {
      return new AjukanResult("Tidak ada perubahan data.", null);
    }

    if (isMenungguNasabah(live.getId())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_MENUNGGU);
    }
    assertTidakAdaDroppingMenunggu(live.getId());

    String jalur = normalizeJalur(request.pengkinianJalur());
    UserAccount assignee = requireAssignee(request.pengkinianAssigneeUserId(), pengaju);
    boolean meja = OtorisasiJalur.MEJA.equals(jalur);
    if (meja) {
      passwordAuthGuard.requirePassword(
          assignee,
          request.pengkinianPassword(),
          "Password tukang otor wajib diisi.",
          "Password tukang otor salah.");
    }

    Instant now = Instant.now();
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.PENGKINIAN_DATA);
    req.setStatus(meja ? OtorisasiRequestStatus.DISETUJUI : OtorisasiRequestStatus.MENUNGGU);
    req.setJalur(jalur);
    req.setLoanContractId(null);
    req.setDebiturId(live.getId());
    req.setAgunanId(null);
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(writeSnapshot(live, nama, perubahan, foto));
    if (meja) {
      req.setDecidedAt(now);
    }

    OtorisasiRequest saved;
    try {
      saved = requestRepository.saveAndFlush(req);
    } catch (DataIntegrityViolationException ex) {
      if (isMenungguNasabah(live.getId())) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_MENUNGGU);
      }
      throw ex;
    }

    if (!foto.isEmpty()) {
      storeStagedFoto(
          saved.getId(),
          foto,
          fotoNasabah,
          fotoKtp,
          fotoNpwp,
          fotoLokasiKtp,
          fotoLokasiDom,
          fotoLokasiKantor);
      saved.setSnapshotRingkas(writeSnapshot(live, nama, perubahan, foto));
      saved.touchUpdatedAt();
      requestRepository.save(saved);
    }

    if (meja) {
      writeKeputusanSnapshot(saved, pengaju.getId(), assignee.getId(), null);
      applyNasabah(saved);
      otorisasiEmailService.sendStatusCore(saved);
      return new AjukanResult("Perubahan nasabah disetujui dan diterapkan.", saved.getId());
    }
    otorisasiEmailService.sendRequestCore(saved);
    return new AjukanResult("Perubahan nasabah menunggu otorisasi.", saved.getId());
  }

  /** Setuju: tulis field, pindahkan foto staged, baru hapus berkas live yang terganti. */
  @Transactional
  public void applyNasabah(OtorisasiRequest req) {
    JsonNode root = readRequired(req);
    if (!SUBJEK_NASABAH.equals(text(root, "subjek"))) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_BUKAN_NASABAH);
    }
    Long debiturId = root.path("debiturId").isNumber() ? root.get("debiturId").longValue() : req.getDebiturId();
    if (debiturId == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pengkinian tidak memuat debitur.");
    }
    Debitur d =
        debiturRepository
            .findById(debiturId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Debitur tidak ditemukan."));
    if (!"COMPLETE".equals(d.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Nasabah bukan COMPLETE. Pengkinian tidak diterapkan.");
    }
    assertTidakAdaDroppingMenunggu(d.getId());

    JsonNode perubahan = root.get("perubahan");
    if (perubahan != null && perubahan.isArray()) {
      for (JsonNode row : perubahan) {
        applyScalar(d, text(row, "field"), text(row, "sesudah"));
      }
      applyKontak(d, perubahan);
    }
    debiturRepository
        .findByNikAndIdNot(d.getNik(), d.getId())
        .ifPresent(
            existing -> {
              throw new ApiException(
                  HttpStatus.CONFLICT,
                  "NIK sudah terdaftar dengan nomor CIF " + existing.getCif());
            });

    List<String> liveLama = new ArrayList<>();
    JsonNode fotos = root.get("foto");
    if (fotos != null && fotos.isArray()) {
      for (JsonNode row : fotos) {
        String aksi = text(row, "aksi");
        if ("TETAP".equals(aksi) || aksi.isEmpty()) {
          continue;
        }
        String slot = text(row, "slot");
        String current = liveFoto(d, slot);
        if ("HAPUS".equals(aksi)) {
          setLiveFoto(d, slot, null);
          if (current != null) {
            liveLama.add(current);
          }
          continue;
        }
        if (!"GANTI".equals(aksi)) {
          throw new ApiException(HttpStatus.CONFLICT, "Aksi foto pengkinian tidak dikenal.");
        }
        String staged = text(row, "stagedPath");
        if (!isStagedPath(req.getId(), staged)) {
          throw new ApiException(HttpStatus.CONFLICT, "Berkas foto pengkinian tidak valid.");
        }
        String neu = fileStorageService.copyStagedToDebiturFoto(d.getCif(), slot, staged);
        setLiveFoto(d, slot, neu);
        if (current != null && !current.equals(neu)) {
          liveLama.add(current);
        }
      }
    }

    if (!d.isDomisiliBerbedaKtp()) {
      d.setFotoLokasiDomPath(d.getFotoLokasiKtpPath());
    }
    d.touchUpdatedAt();
    debiturRepository.saveAndFlush(d);
    for (String old : liveLama) {
      if (old != null && !old.startsWith("pengkinian/")) {
        fileStorageService.deleteStoredFile(old);
      }
    }
    if (req.getId() != null) {
      fileStorageService.deletePengkinianDirectory(req.getId());
    }
  }

  /** Tolak, Revisi, cabut: hapus berkas staged saja. Baris live tidak disentuh. */
  @Transactional
  public void discardStagedFiles(OtorisasiRequest req) {
    if (isSubjekAgunan(req)) {
      discardAgunanStagedFiles(req);
      return;
    }
    if (!isSubjekNasabah(req)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_BUKAN_NASABAH);
    }
    JsonNode fotos = readRequired(req).get("foto");
    if (fotos != null && fotos.isArray()) {
      for (JsonNode row : fotos) {
        String staged = text(row, "stagedPath");
        if (isStagedPath(req.getId(), staged)) {
          fileStorageService.deleteStoredFile(staged);
        }
      }
    }
    if (req.getId() != null) {
      fileStorageService.deletePengkinianDirectory(req.getId());
    }
  }

  /**
   * COMPLETE + simpan final agunan. Tidak menulis baris agunan atau menghapus foto live
   * kecuali jalur MEJA (setuju langsung).
   */
  @Transactional
  public AjukanResult ajukanAgunan(
      Agunan live,
      CreateAgunanRequest request,
      MultipartFile[] fotos,
      List<Long> hapusFotoIds,
      UserAccount pengaju) {
    if (pengaju == null || pengaju.getId() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Sesi login tidak valid.");
    }
    if (live == null || live.getId() == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Agunan tidak ditemukan.");
    }
    if (!AgunanStatus.COMPLETE.equals(live.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Agunan bukan COMPLETE. Pengkinian tidak dibuat.");
    }
    if (request.loanContractId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Kredit terkait wajib dipilih untuk status Complete.");
    }
    if (!loanContractRepository.existsById(request.loanContractId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kredit tidak ditemukan.");
    }
    if (fotos != null) {
      for (MultipartFile file : fotos) {
        agunanFileStorageService.assertUploadableImage(file);
      }
    }

    List<AgunanFoto> hapusRows = resolveHapusFotos(live.getId(), hapusFotoIds);
    List<MultipartFile> baru = nonEmptyFotos(fotos);
    List<Map<String, Object>> perubahan = new ArrayList<>();
    collectAgunanPerubahan(perubahan, live, request);
    List<Map<String, Object>> foto = new ArrayList<>();
    for (AgunanFoto row : hapusRows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("slot", "hapus" + row.getId());
      item.put("aksi", "HAPUS");
      item.put("livePath", row.getFilePath());
      item.put("stagedPath", null);
      item.put("namaFile", row.getOriginalFilename());
      foto.add(item);
    }
    int urutBaru = 1;
    for (MultipartFile file : baru) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("slot", "baru" + urutBaru);
      item.put("aksi", "GANTI");
      item.put("livePath", null);
      item.put("stagedPath", null);
      item.put("namaFile", file.getOriginalFilename());
      foto.add(item);
      urutBaru++;
    }
    if (perubahan.isEmpty() && foto.isEmpty()) {
      return new AjukanResult("Tidak ada perubahan data.", null);
    }

    if (isMenungguAgunan(live.getId())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_MENUNGGU_AGUNAN);
    }
    assertAgunanLoanTidakDropping(live.getLoanContractId());

    String jalur = normalizeJalur(request.pengkinianJalur());
    UserAccount assignee = requireAssignee(request.pengkinianAssigneeUserId(), pengaju);
    boolean meja = OtorisasiJalur.MEJA.equals(jalur);
    if (meja) {
      passwordAuthGuard.requirePassword(
          assignee,
          request.pengkinianPassword(),
          "Password tukang otor wajib diisi.",
          "Password tukang otor salah.");
    }

    String cif = cifOfLoan(request.loanContractId());
    String label = agunanLabel(live, request);
    Instant now = Instant.now();
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.PENGKINIAN_DATA);
    req.setStatus(meja ? OtorisasiRequestStatus.DISETUJUI : OtorisasiRequestStatus.MENUNGGU);
    req.setJalur(jalur);
    req.setLoanContractId(live.getLoanContractId());
    req.setDebiturId(null);
    req.setAgunanId(live.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(writeAgunanSnapshot(live, cif, label, perubahan, foto));
    if (meja) {
      req.setDecidedAt(now);
    }

    OtorisasiRequest saved;
    try {
      saved = requestRepository.saveAndFlush(req);
    } catch (DataIntegrityViolationException ex) {
      if (isMenungguAgunan(live.getId())) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_MENUNGGU_AGUNAN);
      }
      throw ex;
    }

    if (!baru.isEmpty()) {
      storeStagedAgunanFoto(saved.getId(), foto, baru);
      saved.setSnapshotRingkas(writeAgunanSnapshot(live, cif, label, perubahan, foto));
      saved.touchUpdatedAt();
      requestRepository.save(saved);
    }

    if (meja) {
      writeKeputusanSnapshot(saved, pengaju.getId(), assignee.getId(), null);
      applyAgunan(saved);
      otorisasiEmailService.sendStatusCore(saved);
      return new AjukanResult("Perubahan agunan disetujui dan diterapkan.", saved.getId());
    }
    otorisasiEmailService.sendRequestCore(saved);
    return new AjukanResult("Perubahan agunan menunggu otorisasi.", saved.getId());
  }

  /** Setuju agunan: tulis field, tambah foto staged, baru hapus berkas live yang ditandai HAPUS. */
  @Transactional
  public void applyAgunan(OtorisasiRequest req) {
    JsonNode root = readRequired(req);
    if (!SUBJEK_AGUNAN.equals(text(root, "subjek"))) {
      throw new ApiException(HttpStatus.CONFLICT, "Pengkinian ini bukan agunan.");
    }
    Long agunanId = root.path("agunanId").isNumber() ? root.get("agunanId").longValue() : req.getAgunanId();
    if (agunanId == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pengkinian tidak memuat agunan.");
    }
    Agunan a =
        agunanRepository
            .findById(agunanId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Agunan tidak ditemukan."));
    if (!AgunanStatus.COMPLETE.equals(a.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Agunan bukan COMPLETE. Pengkinian tidak diterapkan.");
    }
    assertAgunanLoanTidakDropping(a.getLoanContractId());

    JsonNode perubahan = root.get("perubahan");
    if (perubahan != null && perubahan.isArray()) {
      for (JsonNode row : perubahan) {
        applyAgunanScalar(a, text(row, "field"), text(row, "sesudah"));
      }
    }

    List<AgunanFoto> hapus = new ArrayList<>();
    List<AgunanFotoAdd> tambah = new ArrayList<>();
    JsonNode fotos = root.get("foto");
    if (fotos != null && fotos.isArray()) {
      Set<Long> seenHapus = new LinkedHashSet<>();
      for (JsonNode row : fotos) {
        String aksi = text(row, "aksi");
        if ("TETAP".equals(aksi) || aksi.isEmpty()) {
          continue;
        }
        if ("HAPUS".equals(aksi)) {
          Long fotoId = parseHapusSlot(text(row, "slot"));
          if (!seenHapus.add(fotoId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Foto agunan duplikat pada snapshot.");
          }
          AgunanFoto liveFoto =
              agunanFotoRepository
                  .findByIdAndAgunanId(fotoId, a.getId())
                  .orElseThrow(
                      () ->
                          new ApiException(
                              HttpStatus.CONFLICT, "Foto agunan pada snapshot tidak ditemukan."));
          String livePath = text(row, "livePath");
          if (livePath.isBlank() || !livePath.equals(liveFoto.getFilePath())) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Berkas foto agunan sudah berubah. Pengkinian tidak diterapkan.");
          }
          hapus.add(liveFoto);
          continue;
        }
        if (!"GANTI".equals(aksi)) {
          throw new ApiException(HttpStatus.CONFLICT, "Aksi foto pengkinian tidak dikenal.");
        }
        String staged = text(row, "stagedPath");
        if (!isStagedPath(req.getId(), staged)) {
          throw new ApiException(HttpStatus.CONFLICT, "Berkas foto pengkinian tidak valid.");
        }
        tambah.add(new AgunanFotoAdd(staged, namaFileOrDefault(textOrNull(row, "namaFile"))));
      }
    }

    a.touchUpdatedAt();
    agunanRepository.saveAndFlush(a);

    int urutan = (int) agunanFotoRepository.countByAgunanId(a.getId());
    for (AgunanFotoAdd add : tambah) {
      String livePath = agunanFileStorageService.copyStagedToAgunanFoto(a.getId(), add.stagedPath());
      AgunanFoto foto = new AgunanFoto();
      foto.setAgunanId(a.getId());
      foto.setFilePath(livePath);
      foto.setOriginalFilename(add.namaFile());
      foto.setUrutan(urutan++);
      agunanFotoRepository.save(foto);
    }
    agunanFotoRepository.flush();

    List<String> liveLama = new ArrayList<>();
    for (AgunanFoto foto : hapus) {
      String path = foto.getFilePath();
      agunanFotoRepository.delete(foto);
      if (path != null && !path.startsWith("pengkinian/")) {
        liveLama.add(path);
      }
    }
    agunanFotoRepository.flush();
    for (String old : liveLama) {
      agunanFileStorageService.deleteFotoFile(old);
    }
    if (req.getId() != null) {
      agunanFileStorageService.deletePengkinianDirectory(req.getId());
    }
  }

  private void discardAgunanStagedFiles(OtorisasiRequest req) {
    JsonNode fotos = readRequired(req).get("foto");
    if (fotos != null && fotos.isArray()) {
      for (JsonNode row : fotos) {
        String staged = text(row, "stagedPath");
        if (isStagedPath(req.getId(), staged)) {
          agunanFileStorageService.deleteStagedFile(staged);
        }
      }
    }
    if (req.getId() != null) {
      agunanFileStorageService.deletePengkinianDirectory(req.getId());
    }
  }

  private void assertAgunanLoanTidakDropping(Long loanId) {
    if (loanId == null) {
      return;
    }
    LoanContract loan = loanContractRepository.findById(loanId).orElse(null);
    if (loan != null && LoanContractStatus.MENUNGGU_OTORISASI_DROPPING.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_DROPPING_AGUNAN);
    }
  }

  private List<AgunanFoto> resolveHapusFotos(Long agunanId, List<Long> hapusFotoIds) {
    List<AgunanFoto> out = new ArrayList<>();
    if (hapusFotoIds == null || hapusFotoIds.isEmpty()) {
      return out;
    }
    Set<Long> seen = new LinkedHashSet<>();
    for (Long fotoId : hapusFotoIds) {
      if (fotoId == null || !seen.add(fotoId)) {
        continue;
      }
      AgunanFoto foto =
          agunanFotoRepository
              .findByIdAndAgunanId(fotoId, agunanId)
              .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan."));
      out.add(foto);
    }
    return out;
  }

  private static List<MultipartFile> nonEmptyFotos(MultipartFile[] fotos) {
    List<MultipartFile> out = new ArrayList<>();
    if (fotos == null) {
      return out;
    }
    for (MultipartFile file : fotos) {
      if (file != null && !file.isEmpty()) {
        out.add(file);
      }
    }
    return out;
  }

  private void storeStagedAgunanFoto(
      Long requestId, List<Map<String, Object>> foto, List<MultipartFile> baru) {
    int idx = 0;
    for (Map<String, Object> row : foto) {
      if (!"GANTI".equals(String.valueOf(row.get("aksi")))) {
        continue;
      }
      if (idx >= baru.size()) {
        throw new ApiException(HttpStatus.CONFLICT, "Berkas foto pengkinian tidak lengkap.");
      }
      String slot = String.valueOf(row.get("slot"));
      String staged = agunanFileStorageService.storePengkinianFoto(requestId, slot, baru.get(idx));
      idx++;
      if (staged == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Berkas foto pengkinian kosong.");
      }
      row.put("stagedPath", staged);
    }
    if (idx != baru.size()) {
      throw new ApiException(HttpStatus.CONFLICT, "Berkas foto pengkinian tidak lengkap.");
    }
  }

  private String writeAgunanSnapshot(
      Agunan live,
      String cif,
      String label,
      List<Map<String, Object>> perubahan,
      List<Map<String, Object>> foto) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.PENGKINIAN_DATA);
    map.put("subjek", SUBJEK_AGUNAN);
    map.put("debiturId", null);
    map.put("agunanId", live.getId());
    map.put("cif", cif);
    map.put("label", label);
    map.put("perubahan", perubahan);
    map.put("foto", foto);
    try {
      return objectMapper.writeValueAsString(map);
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyusun snapshot pengkinian data.");
    }
  }

  private void collectAgunanPerubahan(
      List<Map<String, Object>> out, Agunan live, CreateAgunanRequest r) {
    addLoan(out, live.getLoanContractId(), r.loanContractId());
    addText(out, "jenisKendaraan", "Jenis kendaraan", live.getJenisKendaraan(), blankToNull(r.jenisKendaraan()));
    addText(out, "merk", "Merk", live.getMerk(), blankToNull(r.merk()));
    addText(out, "tipe", "Tipe", live.getTipe(), blankToNull(r.tipe()));
    addText(out, "tahunPembuatan", "Tahun pembuatan", intStr(live.getTahunPembuatan()), intStr(r.tahunPembuatan()));
    addText(out, "nomorPolisi", "Nomor polisi", live.getNomorPolisi(), blankToNull(r.nomorPolisi()));
    addText(out, "nomorMesin", "Nomor mesin", live.getNomorMesin(), blankToNull(r.nomorMesin()));
    addText(out, "nomorRangka", "Nomor rangka", live.getNomorRangka(), blankToNull(r.nomorRangka()));
    addText(out, "warna", "Warna", live.getWarna(), blankToNull(r.warna()));
    addText(out, "stnkNomor", "Nomor STNK", live.getStnkNomor(), blankToNull(r.stnkNomor()));
    addText(out, "stnkBerlakuMulai", "STNK berlaku mulai", dateStr(live.getStnkBerlakuMulai()), dateStr(r.stnkBerlakuMulai()));
    addText(out, "stnkBerlakuSampai", "STNK berlaku sampai", dateStr(live.getStnkBerlakuSampai()), dateStr(r.stnkBerlakuSampai()));
    addText(out, "bpkbAtasNama", "BPKB atas nama", live.getBpkbAtasNama(), blankToNull(r.bpkbAtasNama()));
    addText(out, "bpkbNomor", "Nomor BPKB", live.getBpkbNomor(), blankToNull(r.bpkbNomor()));
    addText(out, "bpkbTanggalDikeluarkan", "Tanggal BPKB", dateStr(live.getBpkbTanggalDikeluarkan()), dateStr(r.bpkbTanggalDikeluarkan()));
    addText(out, "bpkbPemilik", "Pemilik BPKB", live.getBpkbPemilik(), blankToNull(r.bpkbPemilik()));
    addMoney(out, "nilaiTaksasi", "Nilai taksasi", live.getNilaiTaksasi(), r.nilaiTaksasi());
    addText(out, "keterangan", "Keterangan", live.getKeterangan(), blankToNull(r.keterangan()));
  }

  private void applyAgunanScalar(Agunan a, String field, String sesudah) {
    String v = blankToNull(sesudah);
    switch (field) {
      case "loanContractId" -> {
        Long id = parseRefId(sesudah);
        if (id == null) {
          throw new ApiException(HttpStatus.CONFLICT, "Kredit terkait pada snapshot pengkinian kosong.");
        }
        if (!loanContractRepository.existsById(id)) {
          throw new ApiException(HttpStatus.CONFLICT, "Kredit pada snapshot pengkinian tidak ditemukan.");
        }
        a.setLoanContractId(id);
      }
      case "jenisKendaraan" -> a.setJenisKendaraan(v);
      case "merk" -> a.setMerk(v);
      case "tipe" -> a.setTipe(v);
      case "tahunPembuatan" -> a.setTahunPembuatan(parseInt(v));
      case "nomorPolisi" -> a.setNomorPolisi(v);
      case "nomorMesin" -> a.setNomorMesin(v);
      case "nomorRangka" -> a.setNomorRangka(v);
      case "warna" -> a.setWarna(v);
      case "stnkNomor" -> a.setStnkNomor(v);
      case "stnkBerlakuMulai" -> a.setStnkBerlakuMulai(parseDate(v));
      case "stnkBerlakuSampai" -> a.setStnkBerlakuSampai(parseDate(v));
      case "bpkbAtasNama" -> a.setBpkbAtasNama(v);
      case "bpkbNomor" -> a.setBpkbNomor(v);
      case "bpkbTanggalDikeluarkan" -> a.setBpkbTanggalDikeluarkan(parseDate(v));
      case "bpkbPemilik" -> a.setBpkbPemilik(v);
      case "nilaiTaksasi" -> a.setNilaiTaksasi(parseMoney(v));
      case "keterangan" -> a.setKeterangan(v);
      default -> throw new ApiException(
          HttpStatus.CONFLICT, "Field pengkinian tidak dikenal: " + field + ".");
    }
  }

  private void addLoan(List<Map<String, Object>> out, Long liveId, Long proposedId) {
    String sebelum = loanToken(liveId);
    String sesudah = loanToken(proposedId);
    if (wilayahId(sebelum).equals(wilayahId(sesudah))) {
      return;
    }
    addText(out, "loanContractId", "Kredit terkait", sebelum, sesudah);
  }

  private String loanToken(Long id) {
    if (id == null) {
      return "";
    }
    return loanContractRepository
        .findById(id)
        .map(
            loan -> {
              String ref = loan.getNoReferensiInternal();
              if (ref == null || ref.isBlank()) {
                return id.toString();
              }
              return id + "|" + ref.trim();
            })
        .orElse(id.toString());
  }

  private String cifOfLoan(Long loanId) {
    if (loanId == null) {
      return null;
    }
    return loanContractRepository
        .findById(loanId)
        .flatMap(loan -> debiturRepository.findById(loan.getDebtorId()))
        .map(Debitur::getCif)
        .orElse(null);
  }

  private static String agunanLabel(Agunan live, CreateAgunanRequest request) {
    String nopol = firstNonBlank(blankToNull(request.nomorPolisi()), live.getNomorPolisi());
    String merk = firstNonBlank(blankToNull(request.merk()), live.getMerk());
    String tipe = firstNonBlank(blankToNull(request.tipe()), live.getTipe());
    String kendaraan = joinNonBlank(" ", merk, tipe);
    String label = joinNonBlank(" — ", nopol, kendaraan);
    if (label != null) {
      return label;
    }
    return "Agunan #" + live.getId();
  }

  private static String firstNonBlank(String a, String b) {
    if (a != null && !a.isBlank()) {
      return a.trim();
    }
    if (b != null && !b.isBlank()) {
      return b.trim();
    }
    return null;
  }

  private static String joinNonBlank(String sep, String... parts) {
    StringBuilder sb = new StringBuilder();
    for (String part : parts) {
      if (part == null || part.isBlank()) {
        continue;
      }
      if (!sb.isEmpty()) {
        sb.append(sep);
      }
      sb.append(part.trim());
    }
    return sb.isEmpty() ? null : sb.toString();
  }

  private static Long parseHapusSlot(String slot) {
    if (slot == null || !slot.startsWith("hapus")) {
      throw new ApiException(HttpStatus.CONFLICT, "Slot foto pengkinian tidak valid.");
    }
    try {
      return Long.valueOf(slot.substring("hapus".length()));
    } catch (NumberFormatException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Slot foto pengkinian tidak valid.");
    }
  }

  private static Long parseRefId(String raw) {
    String id = wilayahId(raw);
    if (id.isEmpty()) {
      return null;
    }
    try {
      return Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Nilai kredit pada snapshot pengkinian tidak valid.");
    }
  }

  private static String namaFileOrDefault(String raw) {
    if (raw == null || raw.isBlank()) {
      return "foto.jpg";
    }
    String t = raw.trim().replace('\\', '/');
    int slash = t.lastIndexOf('/');
    if (slash >= 0) {
      t = t.substring(slash + 1);
    }
    if (t.isBlank()) {
      return "foto.jpg";
    }
    return t.length() > 255 ? t.substring(0, 255) : t;
  }

  private record AgunanFotoAdd(String stagedPath, String namaFile) {}

  private void assertTidakAdaDroppingMenunggu(Long debiturId) {
    boolean blocked =
        loanContractRepository.findByDebtorIdOrderByIdAsc(debiturId).stream()
            .anyMatch(l -> LoanContractStatus.MENUNGGU_OTORISASI_DROPPING.equals(l.getStatus()));
    if (blocked) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_DROPPING);
    }
  }

  private UserAccount requireAssignee(Long assigneeUserId, UserAccount pengaju) {
    if (assigneeUserId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Pilih petugas otorisasi terlebih dahulu.");
    }
    if (assigneeUserId.equals(pengaju.getId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Pengaju tidak dapat menyetujui pengajuan sendiri.");
    }
    boolean ok =
        kandidatService.listKandidat(HakOtorisasiCodes.PENGKINIAN_DATA).stream()
            .anyMatch(k -> k.userId().equals(assigneeUserId));
    if (!ok) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "User bukan kandidat otorisasi Pengkinian Data.");
    }
    return userAccountRepository
        .findById(assigneeUserId)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "User assignee tidak ditemukan."));
  }

  private static String normalizeJalur(String jalur) {
    String v = jalur == null ? "" : jalur.trim().toUpperCase();
    if (!OtorisasiJalur.REMOTE.equals(v) && !OtorisasiJalur.MEJA.equals(v)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jalur otorisasi tidak valid. Gunakan REMOTE atau MEJA.");
    }
    return v;
  }

  private void writeKeputusanSnapshot(
      OtorisasiRequest req, Long pengajuId, Long otorId, String catatan) {
    OtorisasiSnapshot snap = new OtorisasiSnapshot();
    snap.setOtorisasiRequestId(req.getId());
    snap.setKeputusan(OtorisasiKeputusan.SETUJU);
    snap.setUserPengajuId(pengajuId);
    snap.setUserOtorId(otorId);
    snap.setCatatan(catatan);
    snap.setPayloadJson(req.getSnapshotRingkas() != null ? req.getSnapshotRingkas() : "{}");
    snapshotRepository.save(snap);
  }

  private void storeStagedFoto(
      Long requestId,
      List<Map<String, Object>> foto,
      MultipartFile fotoNasabah,
      MultipartFile fotoKtp,
      MultipartFile fotoNpwp,
      MultipartFile fotoLokasiKtp,
      MultipartFile fotoLokasiDom,
      MultipartFile fotoLokasiKantor) {
    for (Map<String, Object> row : foto) {
      String slot = String.valueOf(row.get("slot"));
      MultipartFile file =
          switch (slot) {
            case "nasabah" -> fotoNasabah;
            case "ktp" -> fotoKtp;
            case "npwp" -> fotoNpwp;
            case "lokasi-ktp" -> fotoLokasiKtp;
            case "lokasi-dom" -> fotoLokasiDom;
            case "lokasi-kantor" -> fotoLokasiKantor;
            default -> null;
          };
      String staged = fileStorageService.storePengkinianFoto(requestId, slot, file);
      if (staged == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Berkas foto pengkinian kosong.");
      }
      row.put("stagedPath", staged);
    }
  }

  private String writeSnapshot(
      Debitur live, String label, List<Map<String, Object>> perubahan, List<Map<String, Object>> foto) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.PENGKINIAN_DATA);
    map.put("subjek", SUBJEK_NASABAH);
    map.put("debiturId", live.getId());
    map.put("agunanId", null);
    map.put("cif", live.getCif());
    map.put("label", label);
    map.put("perubahan", perubahan);
    map.put("foto", foto);
    try {
      return objectMapper.writeValueAsString(map);
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyusun snapshot pengkinian data.");
    }
  }

  private void collectPerubahan(
      List<Map<String, Object>> out, Debitur live, UpdateDebiturRequest r, String nik, String nama) {
    addText(out, "nik", "NIK", live.getNik(), nik);
    addText(out, "nomorKk", "Nomor KK", live.getNomorKk(), blankToNull(r.nomorKk()));
    addText(out, "namaLengkap", "Nama lengkap", live.getNamaLengkap(), nama);
    addText(out, "namaPanggilan", "Nama panggilan", live.getNamaPanggilan(), blankToNull(r.namaPanggilan()));
    addText(out, "tempatLahir", "Tempat lahir", live.getTempatLahir(), blankToNull(r.tempatLahir()));
    addText(out, "tanggalLahir", "Tanggal lahir", dateStr(live.getTanggalLahir()), dateStr(r.tanggalLahir()));
    addText(out, "jenisKelamin", "Jenis kelamin", live.getJenisKelamin(), blankToNull(r.jenisKelamin()));
    addText(out, "statusPerkawinan", "Status perkawinan", live.getStatusPerkawinan(), blankToNull(r.statusPerkawinan()));
    addText(out, "kewarganegaraan", "Kewarganegaraan", live.getKewarganegaraan(), blankToNull(r.kewarganegaraan()));
    addText(out, "namaGadisIbuKandung", "Nama gadis ibu kandung", live.getNamaGadisIbuKandung(), blankToNull(r.namaGadisIbuKandung()));
    addText(out, "agama", "Agama", live.getAgama(), blankToNull(r.agama()));
    addText(out, "pendidikanTerakhir", "Pendidikan terakhir", live.getPendidikanTerakhir(), blankToNull(r.pendidikanTerakhir()));
    addText(out, "npwpPribadi", "NPWP pribadi", live.getNpwpPribadi(), blankToNull(r.npwpPribadi()));
    addText(out, "email", "Email", live.getEmail(), blankToNull(r.email()));
    addText(out, "nomorHandphone", "Nomor handphone", live.getNomorHandphone(), blankToNull(r.nomorHandphone()));

    addWilayah(out, "ktpProvinsi", "Provinsi KTP", live.getKtpProvinsi(), r.ktpProvinsiId());
    addWilayah(out, "ktpKabkota", "Kabupaten/Kota KTP", live.getKtpKabkota(), r.ktpKabkotaId());
    addWilayah(out, "ktpKecamatan", "Kecamatan KTP", live.getKtpKecamatan(), r.ktpKecamatanId());
    addWilayah(out, "ktpKelurahan", "Kelurahan KTP", live.getKtpKelurahan(), r.ktpKelurahanId());
    addText(out, "ktpKodePos", "Kode pos KTP", live.getKtpKodePos(), blankToNull(r.ktpKodePos()));
    addText(out, "ktpRt", "RT KTP", live.getKtpRt(), blankToNull(r.ktpRt()));
    addText(out, "ktpRw", "RW KTP", live.getKtpRw(), blankToNull(r.ktpRw()));
    addText(out, "ktpAlamatLengkap", "Alamat KTP", live.getKtpAlamatLengkap(), blankToNull(r.ktpAlamatLengkap()));
    Koordinat.Pair ktp = Koordinat.normalize(r.ktpLat(), r.ktpLng());
    Koordinat.Pair kantor = Koordinat.normalize(r.kantorLat(), r.kantorLng());
    addText(out, "ktpLat", "Latitude KTP", Koordinat.teks(live.getKtpLat()), Koordinat.teks(ktp.lat()));
    addText(out, "ktpLng", "Longitude KTP", Koordinat.teks(live.getKtpLng()), Koordinat.teks(ktp.lng()));

    boolean beda = Boolean.TRUE.equals(r.domisiliBerbedaKtp());
    addText(out, "domisiliBerbedaKtp", "Domisili berbeda dengan KTP", yaTidak(live.isDomisiliBerbedaKtp()), yaTidak(beda));
    Long domProv = beda ? r.domProvinsiId() : r.ktpProvinsiId();
    Long domKab = beda ? r.domKabkotaId() : r.ktpKabkotaId();
    Long domKec = beda ? r.domKecamatanId() : r.ktpKecamatanId();
    Long domKel = beda ? r.domKelurahanId() : r.ktpKelurahanId();
    String domPos = beda ? blankToNull(r.domKodePos()) : blankToNull(r.ktpKodePos());
    String domRt = beda ? blankToNull(r.domRt()) : blankToNull(r.ktpRt());
    String domRw = beda ? blankToNull(r.domRw()) : blankToNull(r.ktpRw());
    String domAlamat = beda ? blankToNull(r.domAlamatLengkap()) : blankToNull(r.ktpAlamatLengkap());
    Koordinat.Pair dom = beda ? Koordinat.normalize(r.domLat(), r.domLng()) : ktp;
    addWilayah(out, "domProvinsi", "Provinsi domisili", live.getDomProvinsi(), domProv);
    addWilayah(out, "domKabkota", "Kabupaten/Kota domisili", live.getDomKabkota(), domKab);
    addWilayah(out, "domKecamatan", "Kecamatan domisili", live.getDomKecamatan(), domKec);
    addWilayah(out, "domKelurahan", "Kelurahan domisili", live.getDomKelurahan(), domKel);
    addText(out, "domKodePos", "Kode pos domisili", live.getDomKodePos(), domPos);
    addText(out, "domRt", "RT domisili", live.getDomRt(), domRt);
    addText(out, "domRw", "RW domisili", live.getDomRw(), domRw);
    addText(out, "domAlamatLengkap", "Alamat domisili", live.getDomAlamatLengkap(), domAlamat);
    addText(out, "domLat", "Latitude domisili", Koordinat.teks(live.getDomLat()), Koordinat.teks(dom.lat()));
    addText(out, "domLng", "Longitude domisili", Koordinat.teks(live.getDomLng()), Koordinat.teks(dom.lng()));

    addText(out, "statusKepemilikanRumah", "Status kepemilikan rumah", live.getStatusKepemilikanRumah(), blankToNull(r.statusKepemilikanRumah()));
    addText(out, "lamaTinggalTahun", "Lama tinggal (tahun)", intStr(live.getLamaTinggalTahun()), intStr(r.lamaTinggalTahun()));
    addText(out, "lamaTinggalBulan", "Lama tinggal (bulan)", intStr(live.getLamaTinggalBulan()), intStr(r.lamaTinggalBulan()));
    addText(out, "teleponRumah", "Telepon rumah", live.getTeleponRumah(), blankToNull(r.teleponRumah()));
    addText(out, "statusPekerjaan", "Status pekerjaan", live.getStatusPekerjaan(), blankToNull(r.statusPekerjaan()));
    addText(out, "namaPerusahaan", "Nama perusahaan", live.getNamaPerusahaan(), blankToNull(r.namaPerusahaan()));
    addText(out, "bidangUsaha", "Bidang usaha", live.getBidangUsaha(), blankToNull(r.bidangUsaha()));
    addText(out, "jabatan", "Jabatan", live.getJabatan(), blankToNull(r.jabatan()));
    addText(out, "tanggalMasukKerja", "Tanggal masuk kerja", dateStr(live.getTanggalMasukKerja()), dateStr(r.tanggalMasukKerja()));
    addText(out, "statusKepegawaian", "Status kepegawaian", live.getStatusKepegawaian(), blankToNull(r.statusKepegawaian()));
    addText(out, "teleponKantor", "Telepon kantor", live.getTeleponKantor(), blankToNull(r.teleponKantor()));
    addText(out, "npwpPerusahaan", "NPWP perusahaan", live.getNpwpPerusahaan(), blankToNull(r.npwpPerusahaan()));
    addText(out, "alamatKantor", "Alamat kantor", live.getAlamatKantor(), blankToNull(r.alamatKantor()));
    addText(out, "kantorLat", "Latitude kantor", Koordinat.teks(live.getKantorLat()), Koordinat.teks(kantor.lat()));
    addText(out, "kantorLng", "Longitude kantor", Koordinat.teks(live.getKantorLng()), Koordinat.teks(kantor.lng()));

    addMoney(out, "penghasilanPokok", "Penghasilan pokok", live.getPenghasilanPokok(), r.penghasilanPokok());
    addMoney(out, "tunjanganTetap", "Tunjangan tetap", live.getTunjanganTetap(), r.tunjanganTetap());
    addMoney(out, "tunjanganTidakTetap", "Tunjangan tidak tetap", live.getTunjanganTidakTetap(), r.tunjanganTidakTetap());
    addMoney(out, "penghasilanLainnya", "Penghasilan lainnya", live.getPenghasilanLainnya(), r.penghasilanLainnya());
    addMoney(out, "biayaRumahTangga", "Biaya rumah tangga", live.getBiayaRumahTangga(), r.biayaRumahTangga());
    addMoney(out, "cicilanKreditLain", "Cicilan kredit lain", live.getCicilanKreditLain(), r.cicilanKreditLain());
    addMoney(out, "biayaPendidikan", "Biaya pendidikan", live.getBiayaPendidikan(), r.biayaPendidikan());
    addMoney(out, "biayaLainnya", "Biaya lainnya", live.getBiayaLainnya(), r.biayaLainnya());

    boolean aktifBaru = r.aktif() == null ? live.isAktif() : r.aktif();
    addText(out, "aktif", "Status aktif", aktifLabel(live.isAktif()), aktifLabel(aktifBaru));

    List<KontakDaruratDto> proposed = normalizeKontak(r.kontakDarurat());
    addKontak(out, 1, liveKontak(live, 1), slot(proposed, 0));
    addKontak(out, 2, liveKontak(live, 2), slot(proposed, 1));
  }

  private void addKontak(
      List<Map<String, Object>> out, int urutan, KontakDaruratDto live, KontakDaruratDto next) {
    String p = "kontak" + urutan;
    String label = "Kontak darurat " + urutan;
    addText(out, p + "Nama", label + " — Nama", live.nama(), next.nama());
    addText(out, p + "Hubungan", label + " — Hubungan", live.hubungan(), next.hubungan());
    addText(out, p + "NomorHp", label + " — Nomor HP", live.nomorHp(), next.nomorHp());
  }

  private void setKoordinatPengkinian(Debitur d, DenahJenis jenis, boolean lat, Double value) {
    Double latLama =
        switch (jenis) {
          case TEMPAT_TINGGAL -> d.getKtpLat();
          case DOMISILI -> d.getDomLat();
          case TEMPAT_KERJA -> d.getKantorLat();
          case TAMBAHAN -> null;
        };
    Double lngLama =
        switch (jenis) {
          case TEMPAT_TINGGAL -> d.getKtpLng();
          case DOMISILI -> d.getDomLng();
          case TEMPAT_KERJA -> d.getKantorLng();
          case TAMBAHAN -> null;
        };
    Double latBaru = lat ? value : latLama;
    Double lngBaru = lat ? lngLama : value;
    if (Koordinat.changed(latLama, lngLama, latBaru, lngBaru)) {
      denahLokasiService.clearSlotMap(d.getId(), jenis);
    }
    switch (jenis) {
      case TEMPAT_TINGGAL -> {
        d.setKtpLat(latBaru);
        d.setKtpLng(lngBaru);
      }
      case DOMISILI -> {
        d.setDomLat(latBaru);
        d.setDomLng(lngBaru);
      }
      case TEMPAT_KERJA -> {
        d.setKantorLat(latBaru);
        d.setKantorLng(lngBaru);
      }
      case TAMBAHAN -> {}
    }
  }

  private void applyScalar(Debitur d, String field, String sesudah) {
    if (field.startsWith("kontak")) {
      return;
    }
    String v = blankToNull(sesudah);
    switch (field) {
      case "nik" -> d.setNik(requireNik(v));
      case "nomorKk" -> d.setNomorKk(v);
      case "namaLengkap" -> {
        if (v == null) {
          throw new ApiException(HttpStatus.CONFLICT, "Nama lengkap pada snapshot pengkinian kosong.");
        }
        d.setNamaLengkap(v);
      }
      case "namaPanggilan" -> d.setNamaPanggilan(v);
      case "tempatLahir" -> d.setTempatLahir(v);
      case "tanggalLahir" -> d.setTanggalLahir(parseDate(v));
      case "jenisKelamin" -> d.setJenisKelamin(v);
      case "statusPerkawinan" -> d.setStatusPerkawinan(v);
      case "kewarganegaraan" -> d.setKewarganegaraan(v);
      case "namaGadisIbuKandung" -> d.setNamaGadisIbuKandung(v);
      case "agama" -> d.setAgama(v);
      case "pendidikanTerakhir" -> d.setPendidikanTerakhir(v);
      case "npwpPribadi" -> d.setNpwpPribadi(v);
      case "email" -> d.setEmail(v);
      case "nomorHandphone" -> d.setNomorHandphone(v);
      case "ktpProvinsi" -> d.setKtpProvinsi(resolveWilayah(parseWilayahId(v)));
      case "ktpKabkota" -> d.setKtpKabkota(resolveWilayah(parseWilayahId(v)));
      case "ktpKecamatan" -> d.setKtpKecamatan(resolveWilayah(parseWilayahId(v)));
      case "ktpKelurahan" -> d.setKtpKelurahan(resolveWilayah(parseWilayahId(v)));
      case "ktpKodePos" -> d.setKtpKodePos(v);
      case "ktpRt" -> d.setKtpRt(v);
      case "ktpRw" -> d.setKtpRw(v);
      case "ktpAlamatLengkap" -> d.setKtpAlamatLengkap(v);
      case "ktpLat" -> setKoordinatPengkinian(d, DenahJenis.TEMPAT_TINGGAL, true, Koordinat.parse(v));
      case "ktpLng" -> setKoordinatPengkinian(d, DenahJenis.TEMPAT_TINGGAL, false, Koordinat.parse(v));
      case "domLat" -> setKoordinatPengkinian(d, DenahJenis.DOMISILI, true, Koordinat.parse(v));
      case "domLng" -> setKoordinatPengkinian(d, DenahJenis.DOMISILI, false, Koordinat.parse(v));
      case "kantorLat" -> setKoordinatPengkinian(d, DenahJenis.TEMPAT_KERJA, true, Koordinat.parse(v));
      case "kantorLng" -> setKoordinatPengkinian(d, DenahJenis.TEMPAT_KERJA, false, Koordinat.parse(v));
      case "domisiliBerbedaKtp" -> d.setDomisiliBerbedaKtp("Ya".equalsIgnoreCase(sesudah == null ? "" : sesudah.trim()));
      case "domProvinsi" -> d.setDomProvinsi(resolveWilayah(parseWilayahId(v)));
      case "domKabkota" -> d.setDomKabkota(resolveWilayah(parseWilayahId(v)));
      case "domKecamatan" -> d.setDomKecamatan(resolveWilayah(parseWilayahId(v)));
      case "domKelurahan" -> d.setDomKelurahan(resolveWilayah(parseWilayahId(v)));
      case "domKodePos" -> d.setDomKodePos(v);
      case "domRt" -> d.setDomRt(v);
      case "domRw" -> d.setDomRw(v);
      case "domAlamatLengkap" -> d.setDomAlamatLengkap(v);
      case "statusKepemilikanRumah" -> d.setStatusKepemilikanRumah(v);
      case "lamaTinggalTahun" -> d.setLamaTinggalTahun(parseInt(v));
      case "lamaTinggalBulan" -> d.setLamaTinggalBulan(parseInt(v));
      case "teleponRumah" -> d.setTeleponRumah(v);
      case "statusPekerjaan" -> d.setStatusPekerjaan(v);
      case "namaPerusahaan" -> d.setNamaPerusahaan(v);
      case "bidangUsaha" -> d.setBidangUsaha(v);
      case "jabatan" -> d.setJabatan(v);
      case "tanggalMasukKerja" -> d.setTanggalMasukKerja(parseDate(v));
      case "statusKepegawaian" -> d.setStatusKepegawaian(v);
      case "teleponKantor" -> d.setTeleponKantor(v);
      case "npwpPerusahaan" -> d.setNpwpPerusahaan(v);
      case "alamatKantor" -> d.setAlamatKantor(v);
      case "penghasilanPokok" -> d.setPenghasilanPokok(parseMoney(v));
      case "tunjanganTetap" -> d.setTunjanganTetap(parseMoney(v));
      case "tunjanganTidakTetap" -> d.setTunjanganTidakTetap(parseMoney(v));
      case "penghasilanLainnya" -> d.setPenghasilanLainnya(parseMoney(v));
      case "biayaRumahTangga" -> d.setBiayaRumahTangga(parseMoney(v));
      case "cicilanKreditLain" -> d.setCicilanKreditLain(parseMoney(v));
      case "biayaPendidikan" -> d.setBiayaPendidikan(parseMoney(v));
      case "biayaLainnya" -> d.setBiayaLainnya(parseMoney(v));
      case "aktif" -> d.setAktif("Aktif".equalsIgnoreCase(sesudah == null ? "" : sesudah.trim()));
      default -> throw new ApiException(
          HttpStatus.CONFLICT, "Field pengkinian tidak dikenal: " + field + ".");
    }
  }

  private void applyKontak(Debitur d, JsonNode perubahan) {
    boolean any = false;
    String[] nama = new String[] {blankToNull(liveKontak(d, 1).nama()), blankToNull(liveKontak(d, 2).nama())};
    String[] hubungan = new String[] {blankToNull(liveKontak(d, 1).hubungan()), blankToNull(liveKontak(d, 2).hubungan())};
    String[] hp = new String[] {blankToNull(liveKontak(d, 1).nomorHp()), blankToNull(liveKontak(d, 2).nomorHp())};
    for (JsonNode row : perubahan) {
      String field = text(row, "field");
      if (!field.startsWith("kontak")) {
        continue;
      }
      any = true;
      String value = blankToNull(text(row, "sesudah"));
      int idx = field.startsWith("kontak2") ? 1 : 0;
      if (field.endsWith("Nama")) {
        nama[idx] = value;
      } else if (field.endsWith("Hubungan")) {
        hubungan[idx] = value;
      } else if (field.endsWith("NomorHp")) {
        hp[idx] = value;
      }
    }
    if (!any) {
      return;
    }
    d.getKontakDarurat().clear();
    short urutan = 1;
    for (int i = 0; i < 2; i++) {
      if (nama[i] == null) {
        continue;
      }
      DebiturKontakDarurat k = new DebiturKontakDarurat();
      k.setDebitur(d);
      k.setNama(nama[i]);
      k.setHubungan(hubungan[i]);
      k.setNomorHp(hp[i]);
      k.setUrutan(urutan++);
      d.getKontakDarurat().add(k);
    }
  }

  private KontakDaruratDto liveKontak(Debitur d, int urutan) {
    for (DebiturKontakDarurat k : d.getKontakDarurat()) {
      if (k.getUrutan() == urutan) {
        return new KontakDaruratDto(k.getNama(), k.getHubungan(), k.getNomorHp());
      }
    }
    return new KontakDaruratDto(null, null, null);
  }

  private static KontakDaruratDto slot(List<KontakDaruratDto> rows, int index) {
    if (index < 0 || index >= rows.size()) {
      return new KontakDaruratDto(null, null, null);
    }
    return rows.get(index);
  }

  private static List<KontakDaruratDto> normalizeKontak(List<KontakDaruratDto> rows) {
    List<KontakDaruratDto> out = new ArrayList<>();
    if (rows == null) {
      return out;
    }
    for (KontakDaruratDto row : rows) {
      if (row == null) {
        continue;
      }
      String nama = blankToNull(row.nama());
      if (nama == null) {
        continue;
      }
      if (out.size() >= 2) {
        break;
      }
      out.add(new KontakDaruratDto(nama, blankToNull(row.hubungan()), blankToNull(row.nomorHp())));
    }
    return out;
  }

  private void addFotoIfPresent(
      List<Map<String, Object>> foto, String slot, String livePath, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return;
    }
    Map<String, Object> row = new LinkedHashMap<>();
    row.put("slot", slot);
    row.put("aksi", "GANTI");
    row.put("livePath", livePath);
    row.put("stagedPath", null);
    foto.add(row);
  }

  private void addText(List<Map<String, Object>> out, String field, String label, String sebelum, String sesudah) {
    String a = sebelum == null ? "" : sebelum;
    String b = sesudah == null ? "" : sesudah;
    if (a.equals(b)) {
      return;
    }
    Map<String, Object> row = new LinkedHashMap<>();
    row.put("field", field);
    row.put("label", label);
    row.put("sebelum", a);
    row.put("sesudah", b);
    out.add(row);
  }

  private void addWilayah(
      List<Map<String, Object>> out, String field, String label, Wilayah live, Long proposedId) {
    String sebelum = wilayahToken(live);
    String sesudah = wilayahToken(proposedId);
    if (wilayahId(sebelum).equals(wilayahId(sesudah))) {
      return;
    }
    addText(out, field, label, sebelum, sesudah);
  }

  private void addMoney(
      List<Map<String, Object>> out, String field, String label, BigDecimal live, BigDecimal proposed) {
    if (moneyEq(live, proposed)) {
      return;
    }
    addText(out, field, label, moneyStr(live), moneyStr(proposed));
  }

  private String wilayahToken(Wilayah w) {
    if (w == null || w.getId() == null) {
      return "";
    }
    String nama = w.getNama() == null ? "" : w.getNama().trim();
    return nama.isEmpty() ? w.getId().toString() : w.getId() + "|" + nama;
  }

  private String wilayahToken(Long id) {
    if (id == null) {
      return "";
    }
    return wilayahToken(resolveWilayah(id));
  }

  private Wilayah resolveWilayah(Long id) {
    if (id == null) {
      return null;
    }
    return wilayahRepository
        .findById(id)
        .orElseThrow(
            () -> new ApiException(HttpStatus.BAD_REQUEST, "Wilayah id=" + id + " tidak ditemukan."));
  }

  private static String wilayahId(String token) {
    if (token == null || token.isBlank()) {
      return "";
    }
    int bar = token.indexOf('|');
    return bar >= 0 ? token.substring(0, bar) : token.trim();
  }

  private static Long parseWilayahId(String raw) {
    String id = wilayahId(raw);
    if (id.isEmpty()) {
      return null;
    }
    try {
      return Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Nilai wilayah pada snapshot pengkinian tidak valid.");
    }
  }

  private static boolean moneyEq(BigDecimal a, BigDecimal b) {
    if (a == null && b == null) {
      return true;
    }
    if (a == null || b == null) {
      return false;
    }
    return a.compareTo(b) == 0;
  }

  private static String moneyStr(BigDecimal v) {
    if (v == null) {
      return "";
    }
    return v.stripTrailingZeros().toPlainString();
  }

  private static String intStr(Integer v) {
    return v == null ? "" : v.toString();
  }

  private static Integer parseInt(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      return Integer.valueOf(raw.trim());
    } catch (NumberFormatException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Nilai angka pada snapshot pengkinian tidak valid.");
    }
  }

  private static BigDecimal parseMoney(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      return new BigDecimal(raw.trim());
    } catch (NumberFormatException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Nilai nominal pada snapshot pengkinian tidak valid.");
    }
  }

  private static LocalDate parseDate(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      return LocalDate.parse(raw.trim());
    } catch (DateTimeParseException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Nilai tanggal pada snapshot pengkinian tidak valid.");
    }
  }

  private static String dateStr(LocalDate v) {
    return v == null ? "" : v.toString();
  }

  private static String yaTidak(boolean v) {
    return v ? "Ya" : "Tidak";
  }

  private static String aktifLabel(boolean v) {
    return v ? "Aktif" : "Nonaktif";
  }

  private static String liveFoto(Debitur d, String slot) {
    return switch (slot) {
      case "nasabah" -> d.getFotoNasabahPath();
      case "ktp" -> d.getFotoKtpPath();
      case "npwp" -> d.getFotoNpwpPath();
      case "lokasi-ktp" -> d.getFotoLokasiKtpPath();
      case "lokasi-dom" -> d.getFotoLokasiDomPath();
      case "lokasi-kantor" -> d.getFotoLokasiKantorPath();
      default -> throw new ApiException(HttpStatus.CONFLICT, "Slot foto pengkinian tidak valid.");
    };
  }

  private static void setLiveFoto(Debitur d, String slot, String path) {
    switch (slot) {
      case "nasabah" -> d.setFotoNasabahPath(path);
      case "ktp" -> d.setFotoKtpPath(path);
      case "npwp" -> d.setFotoNpwpPath(path);
      case "lokasi-ktp" -> d.setFotoLokasiKtpPath(path);
      case "lokasi-dom" -> d.setFotoLokasiDomPath(path);
      case "lokasi-kantor" -> d.setFotoLokasiKantorPath(path);
      default -> throw new ApiException(HttpStatus.CONFLICT, "Slot foto pengkinian tidak valid.");
    }
  }

  private static boolean isStagedPath(Long requestId, String relative) {
    if (requestId == null || relative == null || relative.isBlank() || relative.contains("..")) {
      return false;
    }
    String norm = relative.replace('\\', '/');
    return norm.startsWith("pengkinian/" + requestId + "/");
  }

  private JsonNode readRequired(OtorisasiRequest req) {
    if (req == null || req.getSnapshotRingkas() == null || req.getSnapshotRingkas().isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pengkinian data tidak valid.");
    }
    try {
      return objectMapper.readTree(req.getSnapshotRingkas());
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pengkinian data tidak valid.");
    }
  }

  private static String text(JsonNode node, String field) {
    if (node == null || node.get(field) == null || node.get(field).isNull()) {
      return "";
    }
    return node.get(field).asText("");
  }

  private static String textOrNull(JsonNode node, String field) {
    String v = text(node, field);
    return v.isBlank() ? null : v;
  }

  private static String requireNik(String nikRaw) {
    String nik = blankToNull(nikRaw);
    if (nik == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "NIK wajib diisi.");
    }
    if (!nik.matches("\\d{16}")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "NIK harus 16 digit angka.");
    }
    return nik;
  }

  private static String blankToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
