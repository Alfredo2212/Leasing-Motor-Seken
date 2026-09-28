package com.motokredit.penomoran.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.penomoran.domain.PenomoranSettings;
import com.motokredit.penomoran.repo.PenomoranSettingsRepository;
import com.motokredit.penomoran.web.dto.PenomoranResponse;
import com.motokredit.penomoran.web.dto.UpdatePenomoranRequest;
import java.time.Year;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PenomoranService {

  private static final short SINGLETON_ID = 1;
  private static final Pattern PREFIX_DIGITS = Pattern.compile("^[0-9]+$");

  private final PenomoranSettingsRepository repository;

  public PenomoranService(PenomoranSettingsRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public PenomoranResponse get() {
    return toResponse(requireSettings());
  }

  @Transactional
  public PenomoranResponse update(UpdatePenomoranRequest request) {
    PenomoranSettings settings = requireSettings();

    String kode = request.kodeTengahKontrak().trim();
    String prefix = request.prefixRekening().trim();

    if (!PREFIX_DIGITS.matcher(prefix).matches()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Prefix rekening hanya boleh berisi digit (0–9).");
    }

    boolean kodeChanged = !Objects.equals(settings.getKodeTengahKontrak(), kode);
    boolean prefixChanged = !Objects.equals(settings.getPrefixRekening(), prefix);

    if (kodeChanged && settings.isKontrakPernahTerbit()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Tidak dapat diubah karena sudah ada nomor kontrak yang terpakai.");
    }

    if (prefixChanged && settings.isRekeningPernahTerbit()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Tidak dapat diubah karena sudah ada rekening kredit yang terpakai.");
    }

    settings.setKodeTengahKontrak(kode);
    settings.setPrefixRekening(prefix);
    settings.touchUpdatedAt();
    return toResponse(repository.save(settings));
  }

  private PenomoranSettings requireSettings() {
    return repository.findById(SINGLETON_ID)
        .orElseThrow(() -> new ApiException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Pengaturan penomoran belum di-seed."));
  }

  private PenomoranResponse toResponse(PenomoranSettings s) {
    String kode = s.getKodeTengahKontrak();
    String prefix = s.getPrefixRekening();
    int year = Year.now().getValue();
    return new PenomoranResponse(
        kode,
        prefix,
        s.isKontrakPernahTerbit(),
        s.isRekeningPernahTerbit(),
        s.isKontrakPernahTerbit(),
        s.isRekeningPernahTerbit(),
        "0001/" + kode + "/" + year,
        prefix + "00001");
  }
}
