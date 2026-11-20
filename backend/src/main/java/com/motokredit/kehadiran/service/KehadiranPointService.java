package com.motokredit.kehadiran.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.sync.EdgeKehadiranPushTrigger;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.repo.KehadiranPointRepository;
import com.motokredit.kehadiran.web.dto.KehadiranPointMutationResponse;
import com.motokredit.kehadiran.web.dto.KehadiranPointResponse;
import com.motokredit.kehadiran.web.dto.UpdateKehadiranPointRequest;
import java.util.List;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KehadiranPointService {

  public static final String DEFAULT_KODE_CABANG = "001";

  private final KehadiranPointRepository repository;
  private final MenuAccessService menuAccessService;
  private final EdgeKehadiranPushTrigger pushTrigger;

  public KehadiranPointService(
      KehadiranPointRepository repository,
      MenuAccessService menuAccessService,
      @Lazy EdgeKehadiranPushTrigger pushTrigger) {
    this.repository = repository;
    this.menuAccessService = menuAccessService;
    this.pushTrigger = pushTrigger;
  }

  @Transactional(readOnly = true)
  public List<KehadiranPointResponse> list(UserAccount actor) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_OPERASIONAL_KEHADIRAN);
    return repository.findAll().stream().map(this::toResponse).toList();
  }

  @Transactional(readOnly = true)
  public KehadiranPointResponse getDefault(UserAccount actor) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_OPERASIONAL_KEHADIRAN);
    return toResponse(requirePoint(DEFAULT_KODE_CABANG));
  }

  @Transactional
  public KehadiranPointMutationResponse updateDefault(
      UserAccount actor, UpdateKehadiranPointRequest request) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_OPERASIONAL_KEHADIRAN);
    validateRequest(request);
    KehadiranPoint point =
        repository
            .findById(DEFAULT_KODE_CABANG)
            .orElseGet(() -> new KehadiranPoint(DEFAULT_KODE_CABANG));
    point.setJamMasuk(request.jamMasuk());
    point.setJamPulang(request.jamPulang());
    point.setLat(request.lat());
    point.setLng(request.lng());
    point.setRadiusM(request.radiusM());
    if (request.aktif() != null) {
      point.setAktif(request.aktif());
    }
    KehadiranPoint saved = repository.save(point);
    pushTrigger.requestPushSoon();
    String msg =
        saved.hasCoordinates()
            ? "Titik kehadiran disimpan. Push ke Edge dijadwalkan."
            : "Titik kehadiran disimpan tanpa koordinat — absen GPS akan ditolak sampai koordinat diisi.";
    return new KehadiranPointMutationResponse(msg, toResponse(saved));
  }

  /** Titik aktif berkoordinat untuk push Edge. */
  @Transactional(readOnly = true)
  public List<KehadiranPoint> listPushable() {
    return repository.findByAktifTrueOrderByKodeCabangAsc().stream()
        .filter(KehadiranPoint::hasCoordinates)
        .toList();
  }

  private KehadiranPoint requirePoint(String kode) {
    return repository
        .findById(kode)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.NOT_FOUND, "Titik kehadiran " + kode + " belum ada."));
  }

  private void validateRequest(UpdateKehadiranPointRequest request) {
    boolean hasLat = request.lat() != null;
    boolean hasLng = request.lng() != null;
    if (hasLat != hasLng) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Latitude dan longitude harus diisi berpasangan.");
    }
    if (hasLat) {
      if (request.lat() < -90 || request.lat() > 90) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Latitude tidak valid.");
      }
      if (request.lng() < -180 || request.lng() > 180) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Longitude tidak valid.");
      }
    }
    if (request.jamPulang().equals(request.jamMasuk())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jam pulang tidak boleh sama dengan jam masuk.");
    }
  }

  private KehadiranPointResponse toResponse(KehadiranPoint point) {
    return new KehadiranPointResponse(
        point.getKodeCabang(),
        point.getJamMasuk(),
        point.getJamPulang(),
        point.getLat(),
        point.getLng(),
        point.getRadiusM(),
        point.isAktif(),
        point.hasCoordinates(),
        point.getUpdatedAt());
  }
}
