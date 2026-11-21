package com.motokredit.kehadiran.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.sync.EdgeKehadiranPushTrigger;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.repo.KehadiranPointRepository;
import com.motokredit.kehadiran.web.dto.KehadiranPointMutationResponse;
import com.motokredit.kehadiran.web.dto.KehadiranPointResponse;
import com.motokredit.kehadiran.web.dto.UpdateKehadiranPointRequest;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Master Operasional → Kehadiran. PHASE 16.1: multi-titik per cabang aktif; push semua titik unit
 * AKTIF berkoordinat (EDGE §2.14); cabang NONAKTIF → titik dinonaktifkan + reconcile Edge.
 */
@Service
public class KehadiranPointService {

  public static final String DEFAULT_KODE_CABANG = "001";

  private final KehadiranPointRepository repository;
  private final MenuAccessService menuAccessService;
  private final MasterCabangService masterCabangService;
  private final EdgeKehadiranPushTrigger pushTrigger;

  public KehadiranPointService(
      KehadiranPointRepository repository,
      MenuAccessService menuAccessService,
      @Lazy MasterCabangService masterCabangService,
      @Lazy EdgeKehadiranPushTrigger pushTrigger) {
    this.repository = repository;
    this.menuAccessService = menuAccessService;
    this.masterCabangService = masterCabangService;
    this.pushTrigger = pushTrigger;
  }

  @Transactional
  public List<KehadiranPointResponse> list(UserAccount actor) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_OPERASIONAL_KEHADIRAN);
    return masterCabangService.listAll().stream()
        .filter(MasterCabang::isAktif)
        .map(c -> toResponse(ensurePoint(c.getKodeCabang(), true)))
        .toList();
  }

  @Transactional
  public KehadiranPointResponse get(UserAccount actor, String kodeCabang) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_OPERASIONAL_KEHADIRAN);
    String kode = requireAktifCabang(kodeCabang).getKodeCabang();
    return toResponse(ensurePoint(kode, true));
  }

  @Transactional
  public KehadiranPointResponse getDefault(UserAccount actor) {
    return get(actor, DEFAULT_KODE_CABANG);
  }

  @Transactional
  public KehadiranPointMutationResponse update(
      UserAccount actor, String kodeCabang, UpdateKehadiranPointRequest request) {
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_OPERASIONAL_KEHADIRAN);
    validateRequest(request);
    String kode = requireAktifCabang(kodeCabang).getKodeCabang();
    KehadiranPoint point =
        repository.findById(kode).orElseGet(() -> new KehadiranPoint(kode));
    point.setJamMasuk(request.jamMasuk());
    point.setJamPulang(request.jamPulang());
    point.setLat(request.lat());
    point.setLng(request.lng());
    point.setRadiusM(request.radiusM());
    if (request.aktif() != null) {
      point.setAktif(request.aktif());
    } else if (!point.isAktif()) {
      // Cabang AKTIF: simpan titik menghidupkan lagi bila sebelumnya di-disable saat nonaktif.
      point.setAktif(true);
    }
    KehadiranPoint saved = repository.save(point);
    pushTrigger.requestPushSoon();
    String msg =
        saved.hasCoordinates() && saved.isAktif()
            ? "Titik kehadiran " + kode + " disimpan. Push ke Edge dijadwalkan."
            : "Titik kehadiran "
                + kode
                + " disimpan tanpa koordinat/aktif — absen GPS di titik ini ditolak sampai siap.";
    return new KehadiranPointMutationResponse(msg, toResponse(saved));
  }

  @Transactional
  public KehadiranPointMutationResponse updateDefault(
      UserAccount actor, UpdateKehadiranPointRequest request) {
    return update(actor, DEFAULT_KODE_CABANG, request);
  }

  /**
   * Titik pushable: kehadiran.aktif + berkoordinat + master_cabang.aktif (EDGE §2.14).
   */
  @Transactional(readOnly = true)
  public List<KehadiranPoint> listPushable() {
    Set<String> aktifCabang =
        masterCabangService.listAll().stream()
            .filter(MasterCabang::isAktif)
            .map(MasterCabang::getKodeCabang)
            .collect(Collectors.toSet());
    return repository.findByAktifTrueOrderByKodeCabangAsc().stream()
        .filter(KehadiranPoint::hasCoordinates)
        .filter(p -> aktifCabang.contains(p.getKodeCabang()))
        .toList();
  }

  /** Seed default saat redeem BRANCH (slot baru NONAKTIF → titik nonaktif sampai cabang diaktifkan). */
  @Transactional
  public void onBranchSlotCreated(String kodeBaru) {
    ensurePoint(normalizeKode(kodeBaru), false);
  }

  /**
   * Saat Master Cabang diaktifkan/nonaktifkan: sync flag titik + trigger reconcile Edge agar absen
   * tidak bisa masuk di cabang nonaktif.
   */
  @Transactional
  public void onCabangAktifChanged(String kodeCabang, boolean cabangAktif) {
    KehadiranPoint point = ensurePoint(normalizeKode(kodeCabang), cabangAktif);
    if (point.isAktif() != cabangAktif) {
      point.setAktif(cabangAktif);
      repository.save(point);
    }
    pushTrigger.requestPushSoon();
  }

  private MasterCabang requireAktifCabang(String kodeCabang) {
    MasterCabang cabang = masterCabangService.require(normalizeKode(kodeCabang));
    if (!cabang.isAktif()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Cabang "
              + cabang.getKodeCabang()
              + " nonaktif. Aktifkan di Master Operasional → Cabang sebelum mengatur titik kehadiran.");
    }
    return cabang;
  }

  private KehadiranPoint ensurePoint(String kode, boolean aktif) {
    return repository
        .findById(kode)
        .orElseGet(
            () -> {
              KehadiranPoint created = new KehadiranPoint(kode);
              created.setAktif(aktif);
              return repository.save(created);
            });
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

  private static String normalizeKode(String kode) {
    if (kode == null || kode.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang wajib diisi.");
    }
    String trimmed = kode.trim();
    if (!trimmed.matches("^[0-9]{3}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang harus 3 digit numerik.");
    }
    return trimmed;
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
