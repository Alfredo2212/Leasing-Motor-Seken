package com.xentrix.hq.service;

import com.xentrix.hq.domain.HqCompany;
import com.xentrix.hq.domain.HqPackageRequest;
import com.xentrix.hq.domain.HqUser;
import com.xentrix.hq.repo.HqCompanyRepository;
import com.xentrix.hq.repo.HqPackageRequestRepository;
import com.xentrix.hq.service.HqPackageArchiveCatalog.ArchiveEntry;
import com.xentrix.hq.web.dto.HqPackageCatalogResponse;
import com.xentrix.hq.web.dto.HqPackageHistoryResponse;
import com.xentrix.hq.web.dto.HqPackageRequestDto;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.file.Files;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HqPackageService {

  public static final String FULL_INSTRUCTION =
      "Init / loncat / repair = paket FULL. Unduhan selalu Xentrix.zip — extract ke C:\\ "
          + "(folder hasil = Xentrix). Saat diminta replace: OK to all. .env tidak ikut zip "
          + "(password aman). installers WSL+Docker ikut supaya init pertama lengkap. "
          + "Lalu jalankan Xentrix-init.bat. Update rutin berikutnya = Delta + "
          + "Xentrix-update.bat (bukan Full). Loncat versi: pakai FULL, jangan rantai delta.";

  private final HqPackageArchiveCatalog catalog;
  private final HqPackageRequestRepository requestRepository;
  private final HqCompanyRepository companyRepository;
  private final HqAuthService authService;

  public HqPackageService(
      HqPackageArchiveCatalog catalog,
      HqPackageRequestRepository requestRepository,
      HqCompanyRepository companyRepository,
      HqAuthService authService) {
    this.catalog = catalog;
    this.requestRepository = requestRepository;
    this.companyRepository = companyRepository;
    this.authService = authService;
  }

  @Transactional(readOnly = true)
  public HqPackageCatalogResponse catalog(HttpServletRequest request) {
    authService.requireUser(request);
    List<HqPackageCatalogResponse.Item> delta =
        catalog.listDelta().stream()
            .map(
                e ->
                    new HqPackageCatalogResponse.Item(
                        e.versionLabel(),
                        e.source(),
                        e.fromHint(),
                        "Xentrix-update-" + e.versionLabel() + ".zip"))
            .toList();
    List<HqPackageCatalogResponse.Item> full =
        catalog.listFull().stream()
            .map(
                e ->
                    new HqPackageCatalogResponse.Item(
                        e.versionLabel(),
                        e.source(),
                        null,
                        "Xentrix-full-" + e.versionLabel() + ".zip"))
            .toList();
    return new HqPackageCatalogResponse(delta, full);
  }

  public record PackageDownload(String filename, byte[] bytes, String instruction, Long requestId) {}

  @Transactional
  public PackageDownload download(HttpServletRequest request, HqPackageRequestDto body) {
    HqUser issuer = authService.requireUser(request);
    if (body == null || body.companyId() == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Perusahaan wajib dipilih.");
    }
    HqCompany company =
        companyRepository
            .findById(body.companyId())
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Perusahaan tidak ditemukan."));
    if (!company.isAktif()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Perusahaan nonaktif tidak bisa request package.");
    }

    String kind = body.kind() == null ? "" : body.kind().trim().toUpperCase();
    if (!kind.equals("DELTA") && !kind.equals("FULL")) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Jenis package harus DELTA atau FULL.");
    }
    String version =
        body.versionLabel() == null ? "" : body.versionLabel().trim();
    if (version.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Versi package wajib dipilih.");
    }

    byte[] bytes;
    String filename;
    String instruction = null;
    if (kind.equals("DELTA")) {
      ArchiveEntry entry = catalog.findDelta(version);
      if (entry == null) {
        throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Arsip delta versi " + version + " belum tersedia di mesin HQ.");
      }
      filename = "Xentrix-update-" + version + ".zip";
      bytes = materialize(entry);
      instruction =
          "Buyer: extract lalu jalankan Xentrix-update.bat. Satu zip = satu tangga versi.";
    } else {
      ArchiveEntry entry = catalog.findFull(version);
      if (entry == null) {
        throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Arsip full versi "
                + version
                + " belum tersedia di mesin HQ. Simpan Xentrix-full-"
                + version
                + ".zip ke releases/patches/archive/.");
      }
      // Nama unduhan buyer selalu Xentrix.zip agar Extract All → folder Xentrix
      // (arsip di disk tetap Xentrix-full-{ver}.zip untuk katalog HQ).
      filename = "Xentrix.zip";
      bytes = materialize(entry);
      instruction = FULL_INSTRUCTION;
    }

    HqPackageRequest row = new HqPackageRequest();
    row.setCompany(company);
    row.setKind(kind);
    row.setVersionLabel(version);
    row.setArtifactName(filename);
    row.setIssuedAt(OffsetDateTime.now(ZoneOffset.UTC));
    row.setIssuedBy(issuer);
    row.setNotes(HqCompanyService.normalizeNotes(body.notes()));
    HqPackageRequest saved = requestRepository.save(row);

    return new PackageDownload(filename, bytes, instruction, saved.getId());
  }

  @Transactional(readOnly = true)
  public List<HqPackageHistoryResponse> history(
      HttpServletRequest request,
      Long companyId,
      String kind,
      String versionLabel,
      OffsetDateTime fromAt,
      OffsetDateTime toAt) {
    authService.requireUser(request);
    String kindFilter = kind == null || kind.isBlank() ? null : kind.trim().toUpperCase();
    String verFilter =
        versionLabel == null || versionLabel.isBlank() ? null : versionLabel.trim();
    return requestRepository.search(companyId, kindFilter, verFilter, fromAt, toAt).stream()
        .map(HqPackageHistoryResponse::from)
        .toList();
  }

  private static byte[] materialize(ArchiveEntry entry) {
    if ("archive-zip".equals(entry.source()) && Files.isRegularFile(entry.path())) {
      return HqZipSupport.readFile(entry.path());
    }
    if ("staging".equals(entry.source()) && Files.isDirectory(entry.path())) {
      return HqZipSupport.zipDirectory(entry.path());
    }
    throw new ResponseStatusException(
        HttpStatus.NOT_FOUND, "Sumber arsip package tidak dapat dibaca.");
  }
}
