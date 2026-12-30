package com.xentrix.hq.service;

import com.xentrix.hq.domain.HqCompany;
import com.xentrix.hq.domain.HqPackageRequest;
import com.xentrix.hq.domain.HqUser;
import com.xentrix.hq.repo.HqCompanyRepository;
import com.xentrix.hq.repo.HqLicenseIssueRepository;
import com.xentrix.hq.repo.HqPackageRequestRepository;
import com.xentrix.hq.service.HqPackageArchiveCatalog.AddonEntry;
import com.xentrix.hq.service.HqPackageArchiveCatalog.ArchiveEntry;
import com.xentrix.hq.web.dto.HqAddonCatalogResponse;
import com.xentrix.hq.web.dto.HqPackageCatalogResponse;
import com.xentrix.hq.web.dto.HqPackageHistoryResponse;
import com.xentrix.hq.web.dto.HqPackageRequestDto;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.file.Files;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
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
  private final HqLicenseIssueRepository licenseRepository;
  private final HqAddonArchive addonArchive;

  public HqPackageService(
      HqPackageArchiveCatalog catalog,
      HqPackageRequestRepository requestRepository,
      HqCompanyRepository companyRepository,
      HqAuthService authService) {
    this(catalog, requestRepository, companyRepository, authService, null, null);
  }

  @Autowired
  public HqPackageService(
      HqPackageArchiveCatalog catalog,
      HqPackageRequestRepository requestRepository,
      HqCompanyRepository companyRepository,
      HqAuthService authService,
      HqLicenseIssueRepository licenseRepository,
      HqAddonArchive addonArchive) {
    this.licenseRepository = licenseRepository;
    this.addonArchive = addonArchive;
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

  /** Hanya paket yang sudah punya lisensi MODULE untuk perusahaan ini. */
  @Transactional(readOnly = true)
  public HqAddonCatalogResponse addonCatalog(HttpServletRequest request, Long companyId) {
    authService.requireUser(request);
    if (companyId == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Perusahaan wajib dipilih.");
    }
    List<String> licensed = licenseRepository.findLicensedAddons(companyId);
    if (licensed.isEmpty()) {
      return new HqAddonCatalogResponse(List.of(), List.of());
    }
    List<HqAddonCatalogResponse.Item> items =
        catalog.listAddon().stream()
            .filter(e -> licensed.contains(e.paket()))
            .map(
                e -> {
                  try {
                    HqAddonArchive.Verified v = addonArchive.verify(e);
                    return new HqAddonCatalogResponse.Item(
                        e.paket(), e.versi(), v.minXentrix(), v.fitur(), e.filename(), null);
                  } catch (ResponseStatusException ex) {
                    return new HqAddonCatalogResponse.Item(
                        e.paket(), e.versi(), null, List.of(), e.filename(), ex.getReason());
                  }
                })
            .toList();
    return new HqAddonCatalogResponse(licensed, items);
  }

  private PackageDownload downloadAddon(HqUser issuer, HqCompany company, HqPackageRequestDto body) {
    String paket = HqAddonCatalog.normalizePaket(body.paket());
    String versi = body.versionLabel() == null ? "" : body.versionLabel().trim();
    if (versi.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Versi paket add-on wajib dipilih.");
    }
    if (!licenseRepository.findLicensedAddons(company.getId()).contains(paket)) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          "Perusahaan ini belum punya lisensi MODULE untuk paket " + paket + ".");
    }
    AddonEntry entry = catalog.findAddon(paket, versi);
    if (entry == null) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Arsip paket add-on " + paket + " " + versi + " belum tersedia di mesin HQ.");
    }
    HqAddonArchive.Verified verified = addonArchive.verify(entry);

    HqPackageRequest row = new HqPackageRequest();
    row.setCompany(company);
    row.setKind("ADDON");
    row.setAddonPaket(paket);
    row.setVersionLabel(versi);
    row.setArtifactName(entry.filename());
    row.setIssuedAt(OffsetDateTime.now(ZoneOffset.UTC));
    row.setIssuedBy(issuer);
    row.setNotes(HqCompanyService.normalizeNotes(body.notes()));
    HqPackageRequest saved = requestRepository.save(row);
    return new PackageDownload(
        entry.filename(),
        verified.bytes(),
        "Pasang tanpa diekstrak di Setting → Lisensi, tab Add-on. Minimal Xentrix "
            + verified.minXentrix()
            + ".",
        saved.getId(),
        "ADDON",
        null,
        versi,
        paket + " " + versi);
  }

  public record PackageDownload(
      String filename,
      byte[] bytes,
      String instruction,
      Long requestId,
      String resolvedKind,
      String fromVersion,
      String versionLabel,
      String rangeLabel) {}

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

    if (body.kind() != null && body.kind().trim().equalsIgnoreCase("ADDON")) {
      return downloadAddon(issuer, company, body);
    }

    ResolvedPackage resolved = resolveRequest(body);
    byte[] bytes = materialize(resolved.entry());
    String filename = resolved.filename();
    String instruction = resolved.instruction();

    HqPackageRequest row = new HqPackageRequest();
    row.setCompany(company);
    row.setKind(resolved.kind());
    row.setVersionLabel(resolved.toVersion());
    row.setFromVersion(resolved.fromVersion());
    row.setArtifactName(filename);
    row.setIssuedAt(OffsetDateTime.now(ZoneOffset.UTC));
    row.setIssuedBy(issuer);
    row.setNotes(HqCompanyService.normalizeNotes(body.notes()));
    HqPackageRequest saved = requestRepository.save(row);

    return new PackageDownload(
        filename,
        bytes,
        instruction,
        saved.getId(),
        resolved.kind(),
        resolved.fromVersion(),
        resolved.toVersion(),
        resolved.rangeLabel());
  }

  record ResolvedPackage(
      String kind,
      String fromVersion,
      String toVersion,
      String filename,
      String instruction,
      String rangeLabel,
      ArchiveEntry entry) {}

  ResolvedPackage resolveRequest(HqPackageRequestDto body) {
    String kindRaw = body.kind() == null ? "" : body.kind().trim().toUpperCase();
    String to =
        body.versionLabel() == null ? "" : body.versionLabel().trim();
    String from =
        body.fromVersion() == null || body.fromVersion().isBlank()
            ? null
            : body.fromVersion().trim();

    if (to.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Versi tujuan (To) wajib dipilih.");
    }

    if (kindRaw.equals("UPDATE")) {
      return resolveUpdate(from, to);
    }
    if (kindRaw.equals("DELTA")) {
      return resolveLegacyDelta(from, to);
    }
    if (kindRaw.equals("FULL")) {
      return resolveFull(from, to, from != null);
    }
    throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Jenis package harus UPDATE, FULL, atau DELTA.");
  }

  private ResolvedPackage resolveUpdate(String from, String to) {
    if (from == null || from.isBlank()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Update From→To wajib memilih versi From.");
    }
    if (from.equals(to)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Versi From dan To tidak boleh sama.");
    }

    ArchiveEntry delta = catalog.findDelta(to);
    if (delta != null && HqPackageArchiveCatalog.fromHintAllows(delta.fromHint(), from)) {
      return new ResolvedPackage(
          "DELTA",
          from,
          to,
          "Xentrix-update-" + to + ".zip",
          "Buyer: extract lalu jalankan Xentrix-update.bat. Satu tangga: "
              + from
              + " → "
              + to
              + ".",
          from + " → " + to,
          delta);
    }

    ArchiveEntry full = catalog.findFull(to);
    if (full != null) {
      String range = from + " → " + to;
      String instruction =
          "Loncat/update via FULL "
              + range
              + ". Unduhan = Xentrix.zip (extract ke C:\\ → folder Xentrix). "
              + FULL_INSTRUCTION;
      return new ResolvedPackage("FULL", from, to, "Xentrix.zip", instruction, range, full);
    }

    if (delta != null) {
      String expected =
          delta.fromHint() == null || delta.fromHint().isBlank()
              ? "(from di manifest tidak terbaca)"
              : delta.fromHint();
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Delta "
              + to
              + " hanya untuk from "
              + expected
              + ", bukan "
              + from
              + ". Loncat butuh arsip Full: Xentrix-full-"
              + to
              + ".zip di releases/patches/archive/.");
    }
    throw new ResponseStatusException(
        HttpStatus.NOT_FOUND,
        "Tidak ada Delta cocok maupun Full @ "
            + to
            + ". Siapkan arsip update atau Xentrix-full-"
            + to
            + ".zip.");
  }

  private ResolvedPackage resolveLegacyDelta(String from, String to) {
    ArchiveEntry entry = catalog.findDelta(to);
    if (entry == null) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Arsip delta versi " + to + " belum tersedia di mesin HQ.");
    }
    String fromStored =
        from != null
            ? from
            : (entry.fromHint() == null || entry.fromHint().isBlank()
                ? null
                : entry.fromHint().split(",")[0].trim());
    String range = fromStored == null ? to : fromStored + " → " + to;
    return new ResolvedPackage(
        "DELTA",
        fromStored,
        to,
        "Xentrix-update-" + to + ".zip",
        "Buyer: extract lalu jalankan Xentrix-update.bat. Satu zip = satu tangga versi"
            + (fromStored == null ? "." : ": " + range + "."),
        range,
        entry);
  }

  private ResolvedPackage resolveFull(String from, String to, boolean loncatLabel) {
    ArchiveEntry entry = catalog.findFull(to);
    if (entry == null) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Arsip full versi "
              + to
              + " belum tersedia di mesin HQ. Simpan Xentrix-full-"
              + to
              + ".zip ke releases/patches/archive/.");
    }
    String range = from == null ? to : from + " → " + to;
    String instruction =
        loncatLabel && from != null
            ? "FULL " + range + ". " + FULL_INSTRUCTION
            : FULL_INSTRUCTION;
    // Nama unduhan buyer selalu Xentrix.zip agar Extract All → folder Xentrix
    return new ResolvedPackage("FULL", from, to, "Xentrix.zip", instruction, range, entry);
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
