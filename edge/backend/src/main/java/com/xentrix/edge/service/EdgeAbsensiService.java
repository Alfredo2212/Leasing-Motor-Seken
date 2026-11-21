package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeAbsensi;
import com.xentrix.edge.domain.EdgeKehadiranPoint;
import com.xentrix.edge.repo.EdgeAbsensiRepository;
import com.xentrix.edge.repo.EdgeKehadiranPointRepository;
import com.xentrix.edge.web.dto.AbsensiGpsRequest;
import com.xentrix.edge.web.dto.AbsensiMutationResponse;
import com.xentrix.edge.web.dto.AbsensiTodayResponse;
import com.xentrix.edge.web.dto.AbsensiTodayResponse.KehadiranPointView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EdgeAbsensiService {

  public static final ZoneId ZONE_WIB = ZoneId.of("Asia/Jakarta");

  private final EdgeAbsensiRepository absensiRepository;
  private final EdgeKehadiranPointRepository kehadiranRepository;
  private final EdgeAuthService authService;
  private final EdgeFaceService faceService;

  public EdgeAbsensiService(
      EdgeAbsensiRepository absensiRepository,
      EdgeKehadiranPointRepository kehadiranRepository,
      EdgeAuthService authService,
      EdgeFaceService faceService) {
    this.absensiRepository = absensiRepository;
    this.kehadiranRepository = kehadiranRepository;
    this.authService = authService;
    this.faceService = faceService;
  }

  @Transactional(readOnly = true)
  public AbsensiTodayResponse today(HttpServletRequest request) {
    Long userId = requireUserId(request);
    requireFaceOk(request);
    return buildToday(userId);
  }

  @Transactional
  public AbsensiMutationResponse masuk(AbsensiGpsRequest body, HttpServletRequest request) {
    Long userId = requireUserId(request);
    requireFaceOk(request);
    double lat = requireLat(body);
    double lng = requireLng(body);
    LocalDate today = todayWib();
    EdgeAbsensi row =
        absensiRepository
            .findByCoreUserIdAndTanggal(userId, today)
            .orElseGet(() -> new EdgeAbsensi(userId, today));
    if (row.getMasukAt() != null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Anda sudah absen masuk hari ini.");
    }
    Match match = matchPoint(lat, lng);
    Instant now = Instant.now();
    row.setMasukAt(now);
    row.setKodeCabangMasuk(match.kodeCabang());
    row.setMasukLat(lat);
    row.setMasukLng(lng);
    row.setSyncStatus(EdgeAbsensi.SYNC_SUBMITTED);
    absensiRepository.save(row);
    return new AbsensiMutationResponse(
        "Absen masuk berhasil dicatat.", buildToday(userId));
  }

  @Transactional
  public AbsensiMutationResponse pulang(AbsensiGpsRequest body, HttpServletRequest request) {
    Long userId = requireUserId(request);
    requireFaceOk(request);
    double lat = requireLat(body);
    double lng = requireLng(body);
    LocalDate today = todayWib();
    EdgeAbsensi row =
        absensiRepository
            .findByCoreUserIdAndTanggal(userId, today)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Belum absen masuk hari ini."));
    if (row.getMasukAt() == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Belum absen masuk hari ini.");
    }
    Match match = matchPoint(lat, lng);
    Instant now = Instant.now();
    row.setPulangAt(now);
    row.setKodeCabangPulang(match.kodeCabang());
    row.setPulangLat(lat);
    row.setPulangLng(lng);
    row.setSyncStatus(EdgeAbsensi.SYNC_SUBMITTED);
    absensiRepository.save(row);
    return new AbsensiMutationResponse(
        "Absen pulang berhasil dicatat.", buildToday(userId));
  }

  private AbsensiTodayResponse buildToday(Long userId) {
    LocalDate today = todayWib();
    EdgeAbsensi row =
        absensiRepository.findByCoreUserIdAndTanggal(userId, today).orElse(null);
    String state = "BELUM_MASUK";
    if (row != null && row.getMasukAt() != null && row.getPulangAt() != null) {
      state = "SUDAH_PULANG";
    } else if (row != null && row.getMasukAt() != null) {
      state = "SUDAH_MASUK";
    }
    List<KehadiranPointView> points =
        kehadiranRepository.findAll().stream()
            .sorted(Comparator.comparing(EdgeKehadiranPoint::getKodeCabang))
            .map(
                p ->
                    new KehadiranPointView(
                        p.getKodeCabang(),
                        p.getLat(),
                        p.getLng(),
                        p.getRadiusM(),
                        p.getJamMasuk().toString(),
                        p.getJamPulang().toString()))
            .toList();
    return new AbsensiTodayResponse(
        today,
        state,
        row == null ? null : row.getMasukAt(),
        row == null ? null : row.getPulangAt(),
        row == null ? null : row.getKodeCabangMasuk(),
        row == null ? null : row.getKodeCabangPulang(),
        points);
  }

  private Match matchPoint(double lat, double lng) {
    return matchPoint(kehadiranRepository.findAll(), lat, lng);
  }

  /**
   * Any-office: GPS dalam radius salah satu titik → nearest; tie → kode cabang lebih kecil (EDGE
   * §2.14).
   */
  static Match matchPoint(List<EdgeKehadiranPoint> points, double lat, double lng) {
    if (points == null || points.isEmpty()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Titik kehadiran belum tersedia di Edge. Simpan koordinat di CORE lalu push.");
    }
    EdgeKehadiranPoint best = null;
    double bestDistance = Double.MAX_VALUE;
    for (EdgeKehadiranPoint p : points) {
      double distance = haversineMeters(lat, lng, p.getLat(), p.getLng());
      if (distance > p.getRadiusM()) {
        continue;
      }
      if (best == null
          || distance < bestDistance
          || (distance == bestDistance
              && p.getKodeCabang().compareTo(best.getKodeCabang()) < 0)) {
        best = p;
        bestDistance = distance;
      }
    }
    if (best == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Lokasi di luar radius titik kehadiran.");
    }
    return new Match(best.getKodeCabang(), bestDistance);
  }

  private Long requireUserId(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir.");
    }
    // refresh kill-switch / midnight via session endpoint path
    var sessionDto = authService.currentSession(request);
    if (!sessionDto.authenticated() || sessionDto.coreUserId() == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir.");
    }
    return sessionDto.coreUserId();
  }

  private void requireFaceOk(HttpServletRequest request) {
    if (!faceService.isFaceOkToday(request)) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Verifikasi wajah wajib sebelum absen.");
    }
  }

  private static double requireLat(AbsensiGpsRequest body) {
    if (body == null || body.lat() == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Lokasi GPS wajib. Izinkan akses lokasi di browser.");
    }
    if (body.lat() < -90 || body.lat() > 90) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Latitude tidak valid.");
    }
    return body.lat();
  }

  private static double requireLng(AbsensiGpsRequest body) {
    if (body == null || body.lng() == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Lokasi GPS wajib. Izinkan akses lokasi di browser.");
    }
    if (body.lng() < -180 || body.lng() > 180) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Longitude tidak valid.");
    }
    return body.lng();
  }

  public static LocalDate todayWib() {
    return LocalDate.now(ZONE_WIB);
  }

  /** Haversine distance in meters. */
  public static double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
    double r = 6371000.0;
    double dLat = Math.toRadians(lat2 - lat1);
    double dLng = Math.toRadians(lng2 - lng1);
    double a =
        Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2)
                * Math.sin(dLng / 2);
    return 2 * r * Math.asin(Math.sqrt(a));
  }

  record Match(String kodeCabang, double distanceM) {}
}

