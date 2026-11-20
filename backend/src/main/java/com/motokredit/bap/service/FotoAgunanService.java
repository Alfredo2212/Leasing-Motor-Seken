package com.motokredit.bap.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.bap.domain.BapFotoAgunan;
import com.motokredit.bap.domain.BapFotoFile;
import com.motokredit.bap.domain.BapRecord;
import com.motokredit.bap.repo.BapFotoAgunanRepository;
import com.motokredit.bap.repo.BapFotoFileRepository;
import com.motokredit.bap.repo.BapRecordRepository;
import com.motokredit.bap.web.dto.FotoAgunanDtos.Detail;
import com.motokredit.bap.web.dto.FotoAgunanDtos.FileItem;
import com.motokredit.bap.web.dto.FotoAgunanDtos.FolderGroup;
import com.motokredit.bap.web.dto.FotoAgunanDtos.ListItem;
import com.motokredit.bap.web.dto.FotoAgunanDtos.PageResponse;
import com.motokredit.branding.domain.CompanyBranding;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.service.CompanyBrandingStorageService;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import com.motokredit.edge.sync.EdgeBapChecksum;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FotoAgunanService {

  static final int MAX_BYTES = 2 * 1024 * 1024;
  static final String MSG_JENIS = "Hanya foto JPEG atau PNG yang diterima.";
  static final String MSG_UKURAN = "Setiap foto maksimal 2 MB.";

  private final BapRecordRepository bapRepository;
  private final BapFotoAgunanRepository paketRepository;
  private final BapFotoFileRepository fileRepository;
  private final UserAccountRepository userRepository;
  private final CompanyBrandingRepository brandingRepository;
  private final CompanyBrandingStorageService brandingStorage;
  private final MenuAccessService menuAccessService;
  private final FotoModelService fotoModelService;
  private final Path storageRoot;

  public FotoAgunanService(
      BapRecordRepository bapRepository,
      BapFotoAgunanRepository paketRepository,
      BapFotoFileRepository fileRepository,
      UserAccountRepository userRepository,
      CompanyBrandingRepository brandingRepository,
      CompanyBrandingStorageService brandingStorage,
      MenuAccessService menuAccessService,
      FotoModelService fotoModelService,
      FileStorageProperties storageProperties) {
    this.bapRepository = bapRepository;
    this.paketRepository = paketRepository;
    this.fileRepository = fileRepository;
    this.userRepository = userRepository;
    this.brandingRepository = brandingRepository;
    this.brandingStorage = brandingStorage;
    this.menuAccessService = menuAccessService;
    this.fotoModelService = fotoModelService;
    this.storageRoot = Path.of(storageProperties.getFileStoragePathBap()).toAbsolutePath().normalize();
  }

  @Transactional(readOnly = true)
  public PageResponse list(
      UserAccount actor,
      String q,
      LocalDate from,
      LocalDate to,
      Long submitterId,
      boolean tampilkanNonaktif,
      String klasifikasi,
      int page,
      int size) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    int safeSize = Math.min(100, Math.max(1, size));
    int safePage = Math.max(0, page);
    Page<BapRecord> result =
        bapRepository.findAll(
            spec(q, from, to, submitterId, tampilkanNonaktif, klasifikasi),
            PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "submittedAt")));
    List<ListItem> items = new ArrayList<>();
    for (BapRecord row : result.getContent()) {
      BapFotoAgunan paket = paketRepository.findById(row.getId()).orElse(null);
      String status = paket == null ? BapFotoAgunan.MENTAH : paket.getKlasifikasi();
      String submitter =
          userRepository
              .findById(row.getCoreUserId())
              .map(UserAccount::getFullName)
              .orElse("User " + row.getCoreUserId());
      items.add(
          new ListItem(
              row.getId(),
              row.getNamaDebitur(),
              row.getSubmittedAt(),
              submitter,
              row.getNomorPolisi(),
              row.isAktif(),
              status,
              paket == null ? 0 : paket.getCekUlangUpaya()));
    }
    return new PageResponse(items, result.getTotalElements(), safePage, safeSize);
  }

  @Transactional(readOnly = true)
  public Detail detail(UserAccount actor, long bapId) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = requireBap(bapId);
    BapFotoAgunan paket = requirePaket(bapId);
    return toDetail(row, paket, fileRepository.findByBapIdOrderByFolderLabelAscIdAsc(bapId));
  }

  @Transactional
  public Detail add(UserAccount actor, long bapId, MultipartFile upload, String folder) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = requireBap(bapId);
    BapFotoAgunan paket = requirePaket(bapId);
    if (upload == null || upload.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "File foto kosong.");
    }
    if (upload.getSize() > MAX_BYTES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_UKURAN);
    }
    String label = normalizeFolder(folder == null ? BapFotoAgunan.FOLDER_MENTAH : folder);
    byte[] bytes = read(upload);
    if (bytes.length > MAX_BYTES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_UKURAN);
    }
    if (!isJpeg(bytes) && !isPng(bytes)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_JENIS);
    }
    String relative = bapId + "/manual/" + UUID.randomUUID() + (isPng(bytes) ? ".png" : ".jpg");
    Path target = resolve(relative);
    try {
      Files.createDirectories(target.getParent());
      Files.write(target, bytes);
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan foto.");
    }
    String name = upload.getOriginalFilename() == null ? "foto" : upload.getOriginalFilename();
    BapFotoFile file =
        new BapFotoFile(bapId, safeName(name), EdgeBapChecksum.sha256(bytes), bytes.length, relative);
    file.setFolderLabel(label);
    if (!BapFotoAgunan.FOLDER_MENTAH.equalsIgnoreCase(label)) {
      file.setHardOverride(true);
      markFinal(paket);
    }
    fileRepository.save(file);
    if (BapFotoAgunan.FOLDER_MENTAH.equalsIgnoreCase(label)) {
      Runnable classify = () -> fotoModelService.onBatchArrived(bapId);
      if (TransactionSynchronizationManager.isSynchronizationActive()) {
        TransactionSynchronizationManager.registerSynchronization(
            new TransactionSynchronization() {
              @Override
              public void afterCommit() {
                classify.run();
              }
            });
      } else {
        classify.run();
      }
    }
    return toDetail(row, paket, fileRepository.findByBapIdOrderByFolderLabelAscIdAsc(bapId));
  }

  @Transactional
  public Detail move(UserAccount actor, long bapId, long fileId, String folder) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = requireBap(bapId);
    BapFotoAgunan paket = requirePaket(bapId);
    BapFotoFile file = requireFile(bapId, fileId);
    String label = normalizeFolder(folder);
    if (!label.equalsIgnoreCase(file.getFolderLabel())) {
      file.setFolderLabel(label);
      file.setHardOverride(true);
      fileRepository.save(file);
      markFinal(paket);
    }
    return toDetail(row, paket, fileRepository.findByBapIdOrderByFolderLabelAscIdAsc(bapId));
  }

  @Transactional
  public Detail delete(UserAccount actor, long bapId, long fileId) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = requireBap(bapId);
    BapFotoAgunan paket = requirePaket(bapId);
    BapFotoFile file = requireFile(bapId, fileId);
    if (file.getRelativePath().contains("/manual/")) {
      try {
        Files.deleteIfExists(resolve(file.getRelativePath()));
      } catch (IOException ignore) {
        // baris tetap dihapus
      }
    }
    fileRepository.delete(file);
    return toDetail(row, paket, fileRepository.findByBapIdOrderByFolderLabelAscIdAsc(bapId));
  }

  @Transactional(readOnly = true)
  public byte[] content(UserAccount actor, long bapId, long fileId) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    requireBap(bapId);
    BapFotoFile file = requireFile(bapId, fileId);
    try {
      return Files.readAllBytes(resolve(file.getRelativePath()));
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
    }
  }

  /** PDF foto tidak menerbitkan nomor BAP dan tidak mengunci nonaktif. */
  @Transactional(readOnly = true)
  public byte[] pdf(UserAccount actor, long bapId) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = requireBap(bapId);
    List<BapFotoFile> files = fileRepository.findByBapIdOrderByFolderLabelAscIdAsc(bapId);
    List<String> allowed = fotoModelService.cetakLabels();
    boolean modelAktif = fotoModelService.modelAktif();
    boolean flat = !modelAktif || FotoAgunanPdfWriter.flatMentah(files);
    if (modelAktif && !flat) {
      List<BapFotoFile> printed = new ArrayList<>();
      for (BapFotoFile file : files) {
        for (String label : allowed) {
          if (label.equalsIgnoreCase(file.getFolderLabel())) {
            printed.add(file);
            break;
          }
        }
      }
      files = printed;
    }
    CompanyBranding branding = brandingRepository.findById(CompanyBranding.SINGLETON_ID).orElse(null);
    return FotoAgunanPdfWriter.write(
        row.getNamaDebitur(),
        files,
        flat,
        branding,
        logo(branding),
        storageRoot);
  }

  private void markFinal(BapFotoAgunan paket) {
    paket.setKlasifikasi(BapFotoAgunan.FINAL);
    paketRepository.save(paket);
  }

  private Detail toDetail(BapRecord row, BapFotoAgunan paket, List<BapFotoFile> files) {
    Map<String, List<FileItem>> grouped = new LinkedHashMap<>();
    for (BapFotoFile file : files) {
      grouped
          .computeIfAbsent(file.getFolderLabel(), key -> new ArrayList<>())
          .add(
              new FileItem(
                  file.getId(), file.getOriginalName(), file.getFolderLabel(), file.isHardOverride()));
    }
    List<FolderGroup> folders = new ArrayList<>();
    for (Map.Entry<String, List<FileItem>> entry : grouped.entrySet()) {
      folders.add(new FolderGroup(entry.getKey(), entry.getValue()));
    }
    if (folders.isEmpty()) {
      folders.add(new FolderGroup(BapFotoAgunan.FOLDER_MENTAH, List.of()));
    }
    return new Detail(
        row.getId(),
        row.getNamaDebitur(),
        row.getSubmittedAt(),
        row.isAktif(),
        paket.getKlasifikasi(),
        paket.getCekUlangUpaya(),
        folders);
  }

  private BapRecord requireBap(long id) {
    return bapRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Paket Foto Agunan tidak ditemukan."));
  }

  private BapFotoAgunan requirePaket(long id) {
    return paketRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Paket Foto Agunan tidak ditemukan."));
  }

  private BapFotoFile requireFile(long bapId, long fileId) {
    BapFotoFile file =
        fileRepository
            .findById(fileId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan."));
    if (!file.getBapId().equals(bapId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
    }
    return file;
  }

  private Path resolve(String relative) {
    Path target = storageRoot.resolve(relative).normalize();
    if (!target.startsWith(storageRoot)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Path foto tidak valid.");
    }
    return target;
  }

  private byte[] logo(CompanyBranding branding) {
    if (branding == null || !branding.isKopSuratAktif() || branding.getLogoPath() == null) {
      return null;
    }
    try {
      Resource resource = brandingStorage.load(branding.getLogoPath());
      return resource.getContentAsByteArray();
    } catch (IOException | RuntimeException ex) {
      return null;
    }
  }

  static String normalizeFolder(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama folder wajib diisi.");
    }
    String text = raw.trim();
    if (text.length() > 120 || text.contains("/") || text.contains("\\")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama folder tidak valid.");
    }
    if (text.equalsIgnoreCase(BapFotoAgunan.FOLDER_MENTAH)) {
      return BapFotoAgunan.FOLDER_MENTAH;
    }
    return text;
  }

  private static byte[] read(MultipartFile upload) {
    try {
      return upload.getBytes();
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Foto tidak bisa dibaca.");
    }
  }

  private static boolean isJpeg(byte[] data) {
    return data.length >= 3
        && (data[0] & 0xFF) == 0xFF
        && (data[1] & 0xFF) == 0xD8
        && (data[2] & 0xFF) == 0xFF;
  }

  private static boolean isPng(byte[] data) {
    byte[] sig = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47};
    if (data.length < 4) {
      return false;
    }
    for (int i = 0; i < 4; i++) {
      if (data[i] != sig[i]) {
        return false;
      }
    }
    return true;
  }

  private static String safeName(String name) {
    String cleaned = name.replace('\\', '/');
    int slash = cleaned.lastIndexOf('/');
    if (slash >= 0) {
      cleaned = cleaned.substring(slash + 1);
    }
    cleaned = cleaned.trim();
    if (cleaned.isEmpty()) {
      return "foto";
    }
    return cleaned.length() > 255 ? cleaned.substring(cleaned.length() - 255) : cleaned;
  }

  private static Specification<BapRecord> spec(
      String q,
      LocalDate from,
      LocalDate to,
      Long submitterId,
      boolean tampilkanNonaktif,
      String klasifikasi) {
    return (root, query, cb) -> {
      List<Predicate> parts = new ArrayList<>();
      if (!tampilkanNonaktif) {
        parts.add(cb.isTrue(root.get("aktif")));
      }
      if (q != null && !q.isBlank()) {
        String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        parts.add(
            cb.or(
                cb.like(cb.lower(root.get("namaDebitur")), like),
                cb.like(cb.lower(cb.coalesce(root.get("nomorPolisi"), "")), like)));
      }
      if (from != null) {
        parts.add(
            cb.greaterThanOrEqualTo(
                root.get("submittedAt"), from.atStartOfDay(BapLaporanService.ZONE_WIB).toInstant()));
      }
      if (to != null) {
        parts.add(
            cb.lessThan(
                root.get("submittedAt"), to.plusDays(1).atStartOfDay(BapLaporanService.ZONE_WIB).toInstant()));
      }
      if (submitterId != null) {
        parts.add(cb.equal(root.get("coreUserId"), submitterId));
      }
      if (klasifikasi != null && !klasifikasi.isBlank()) {
        String status = klasifikasi.trim().toUpperCase(Locale.ROOT);
        Subquery<Long> sub = query.subquery(Long.class);
        Root<BapFotoAgunan> foto = sub.from(BapFotoAgunan.class);
        sub.select(foto.get("bapId"));
        sub.where(cb.equal(foto.get("klasifikasi"), status));
        parts.add(root.get("id").in(sub));
      }
      return cb.and(parts.toArray(Predicate[]::new));
    };
  }
}
