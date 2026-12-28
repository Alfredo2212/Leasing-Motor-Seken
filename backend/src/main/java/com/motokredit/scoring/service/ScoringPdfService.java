package com.motokredit.scoring.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.branding.domain.CompanyBranding;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.service.CompanyBrandingStorageService;
import com.motokredit.common.web.ApiException;
import com.motokredit.scoring.domain.ScoringKredit;
import com.motokredit.scoring.repo.ScoringKreditRepository;
import com.motokredit.scoring.service.ScoringPdfWriter.Jenis;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cetak laporan Scoring (Nilai Agunan, Konsumsi, Rekap 5C). Hanya record FINAL. */
@Service
public class ScoringPdfService {

  static final String MSG_HARUS_FINAL = "Scoring harus final sebelum dicetak";
  static final String MSG_JENIS_TIDAK_DIKENAL = "Jenis laporan tidak dikenal";

  public record ScoringPdf(String filename, byte[] isi) {}

  private final ScoringKreditRepository repository;
  private final CompanyBrandingRepository brandingRepository;
  private final CompanyBrandingStorageService brandingStorage;
  private final MenuAccessService menuAccessService;
  private final Clock clock;

  @Autowired
  public ScoringPdfService(
      ScoringKreditRepository repository,
      CompanyBrandingRepository brandingRepository,
      CompanyBrandingStorageService brandingStorage,
      MenuAccessService menuAccessService) {
    this(
        repository,
        brandingRepository,
        brandingStorage,
        menuAccessService,
        Clock.system(ScoringService.ZONE_WIB));
  }

  ScoringPdfService(
      ScoringKreditRepository repository,
      CompanyBrandingRepository brandingRepository,
      CompanyBrandingStorageService brandingStorage,
      MenuAccessService menuAccessService,
      Clock clock) {
    this.repository = repository;
    this.brandingRepository = brandingRepository;
    this.brandingStorage = brandingStorage;
    this.menuAccessService = menuAccessService;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public ScoringPdf pdf(UserAccount actor, long id, String jenisSlug) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);
    Jenis jenis = Jenis.fromSlug(jenisSlug);
    if (jenis == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_JENIS_TIDAK_DIKENAL);
    }
    ScoringKredit row =
        repository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, ScoringService.MSG_TIDAK_DITEMUKAN));
    if (!row.isFinal()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_HARUS_FINAL);
    }
    CompanyBranding branding =
        brandingRepository.findById(CompanyBranding.SINGLETON_ID).orElse(null);
    byte[] isi =
        ScoringPdfWriter.write(jenis, row, branding, logoBytes(branding), LocalDate.now(clock));
    return new ScoringPdf(ScoringPdfWriter.filename(row.getNomorScoring(), jenis), isi);
  }

  private byte[] logoBytes(CompanyBranding branding) {
    if (branding == null || !branding.isKopSuratAktif()) {
      return null;
    }
    if (branding.getLogoPath() == null || branding.getLogoPath().isBlank()) {
      return null;
    }
    try {
      Resource resource = brandingStorage.load(branding.getLogoPath());
      return resource.getContentAsByteArray();
    } catch (IOException | RuntimeException ex) {
      return null;
    }
  }
}
