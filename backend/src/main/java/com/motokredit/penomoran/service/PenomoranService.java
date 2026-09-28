package com.motokredit.penomoran.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.penomoran.domain.PenomoranSettings;
import com.motokredit.penomoran.repo.PenomoranSettingsRepository;
import com.motokredit.penomoran.web.dto.PenomoranResponse;
import com.motokredit.penomoran.web.dto.UpdatePenomoranRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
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

  @PersistenceContext
  private EntityManager entityManager;

  public PenomoranService(PenomoranSettingsRepository repository) {
    this.repository = repository;
  }

  /**
   * Generate nomor kontrak {@code XXXX/{KODE}/YYYY} + kunci edit kode tengah.
   * Sequence global per tahun kalender.
   */
  @Transactional
  public String generateNomorKontrak() {
    PenomoranSettings settings = requireSettings();
    int year = Year.now().getValue();
    ensureKontrakSeq(year);
    Number next =
        (Number)
            entityManager
                .createNativeQuery(
                    "UPDATE penomoran_kontrak_seq SET next_value = next_value + 1"
                        + " WHERE tahun = :tahun RETURNING next_value - 1")
                .setParameter("tahun", year)
                .getSingleResult();
    long value = next.longValue();
    if (value < 1 || value > 9999) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Sequence nomor kontrak tahun " + year + " habis / tidak valid.");
    }
    if (!settings.isKontrakPernahTerbit()) {
      settings.setKontrakPernahTerbit(true);
      settings.touchUpdatedAt();
      repository.save(settings);
    }
    return String.format("%04d/%s/%d", value, settings.getKodeTengahKontrak(), year);
  }

  /**
   * Generate rekening kredit {@code {PREFIX}{YYYYY}} + kunci edit prefix.
   * Sequence global seumur hidup 5 digit.
   */
  @Transactional
  public String generateNomorRekening() {
    PenomoranSettings settings = requireSettings();
    Number next =
        (Number)
            entityManager
                .createNativeQuery(
                    "UPDATE penomoran_rekening_seq SET next_value = next_value + 1"
                        + " WHERE id = 1 RETURNING next_value - 1")
                .getSingleResult();
    long value = next.longValue();
    if (value < 1 || value > 99999) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Sequence rekening kredit habis / tidak valid.");
    }
    if (!settings.isRekeningPernahTerbit()) {
      settings.setRekeningPernahTerbit(true);
      settings.touchUpdatedAt();
      repository.save(settings);
    }
    return settings.getPrefixRekening() + String.format("%05d", value);
  }

  private void ensureKontrakSeq(int year) {
    entityManager
        .createNativeQuery(
            "INSERT INTO penomoran_kontrak_seq (tahun, next_value) VALUES (:tahun, 1)"
                + " ON CONFLICT (tahun) DO NOTHING")
        .setParameter("tahun", year)
        .executeUpdate();
    entityManager.flush();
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
