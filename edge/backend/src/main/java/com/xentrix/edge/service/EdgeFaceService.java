package com.xentrix.edge.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.domain.EdgeFaceEmbedding;
import com.xentrix.edge.domain.EdgeUser;
import com.xentrix.edge.repo.EdgeFaceEmbeddingRepository;
import com.xentrix.edge.repo.EdgeUserRepository;
import com.xentrix.edge.web.dto.EdgeFaceDescriptorRequest;
import com.xentrix.edge.web.dto.EdgeFaceStatusResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EdgeFaceService {

  public static final String SESSION_FACE_OK_DATE = "edgeFaceOkDateWib";
  public static final ZoneId ZONE_WIB = ZoneId.of("Asia/Jakarta");
  /** Threshold Euclidean longgar (face-api default ~0.6; lebih tinggi = lebih longgar). */
  public static final double MATCH_THRESHOLD = 0.68;

  private final EdgeUserRepository userRepository;
  private final EdgeFaceEmbeddingRepository faceRepository;
  private final ObjectMapper objectMapper;

  public EdgeFaceService(
      EdgeUserRepository userRepository,
      EdgeFaceEmbeddingRepository faceRepository,
      ObjectMapper objectMapper) {
    this.userRepository = userRepository;
    this.faceRepository = faceRepository;
    this.objectMapper = objectMapper;
  }

  public EdgeFaceStatusResponse status(HttpServletRequest request) {
    Long coreUserId = requireCoreUserId(request);
    refreshMidnight(request);
    boolean enrolled = hasValidEmbedding(coreUserId);
    boolean verified = isFaceOkToday(request);
    return new EdgeFaceStatusResponse(
        enrolled,
        verified,
        todayWib().toString(),
        enrolled
            ? (verified ? "Wajah sesi OK." : "Wajib verifikasi wajah untuk membuka fitur.")
            : "Belum enroll wajah. Daftarkan wajah terlebih dahulu.");
  }

  @Transactional
  public EdgeFaceStatusResponse enroll(EdgeFaceDescriptorRequest body, HttpServletRequest request) {
    Long coreUserId = requireCoreUserId(request);
    float[] descriptor = requireDescriptor(body);
    EdgeUser user = requireUser(coreUserId);

    EdgeFaceEmbedding row = faceRepository.findById(coreUserId).orElseGet(EdgeFaceEmbedding::new);
    Instant now = Instant.now();
    row.setCoreUserId(coreUserId);
    row.setDescriptorJson(writeDescriptor(descriptor));
    row.setFaceResetToken(user.getFaceResetToken());
    if (row.getEnrolledAt() == null) {
      row.setEnrolledAt(now);
    }
    row.setUpdatedAt(now);
    faceRepository.save(row);

    markFaceOk(request);
    return new EdgeFaceStatusResponse(
        true, true, todayWib().toString(), "Enroll wajah berhasil. Fitur Edge terbuka.");
  }

  @Transactional(readOnly = true)
  public EdgeFaceStatusResponse verify(EdgeFaceDescriptorRequest body, HttpServletRequest request) {
    Long coreUserId = requireCoreUserId(request);
    float[] probe = requireDescriptor(body);
    if (!hasValidEmbedding(coreUserId)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Belum enroll wajah. Daftarkan wajah terlebih dahulu.");
    }
    EdgeFaceEmbedding stored =
        faceRepository
            .findById(coreUserId)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Belum enroll wajah. Daftarkan wajah terlebih dahulu."));
    float[] enrolled = readDescriptor(stored.getDescriptorJson());
    double distance = euclidean(probe, enrolled);
    if (distance > MATCH_THRESHOLD) {
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED, "Wajah tidak cocok. Coba lagi.");
    }
    markFaceOk(request);
    return new EdgeFaceStatusResponse(
        true, true, todayWib().toString(), "Verifikasi wajah berhasil.");
  }

  public void refreshMidnight(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session == null) {
      return;
    }
    Object stored = session.getAttribute(SESSION_FACE_OK_DATE);
    if (stored == null) {
      return;
    }
    if (!todayWib().toString().equals(String.valueOf(stored))) {
      session.removeAttribute(SESSION_FACE_OK_DATE);
    }
  }

  public boolean isFaceOkToday(HttpServletRequest request) {
    refreshMidnight(request);
    HttpSession session = request.getSession(false);
    if (session == null) {
      return false;
    }
    Object stored = session.getAttribute(SESSION_FACE_OK_DATE);
    return stored != null && todayWib().toString().equals(String.valueOf(stored));
  }

  private void markFaceOk(HttpServletRequest request) {
    HttpSession session = request.getSession(true);
    session.setAttribute(SESSION_FACE_OK_DATE, todayWib().toString());
  }

  private boolean hasValidEmbedding(Long coreUserId) {
    EdgeUser user = userRepository.findById(coreUserId).orElse(null);
    if (user == null) {
      return false;
    }
    return faceRepository
        .findById(coreUserId)
        .filter(row -> row.getFaceResetToken() >= user.getFaceResetToken())
        .isPresent();
  }

  private EdgeUser requireUser(Long coreUserId) {
    return userRepository
        .findById(coreUserId)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesi Edge tidak valid."));
  }

  private Long requireCoreUserId(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login ke Edge.");
    }
    Object id = session.getAttribute(EdgeAuthService.SESSION_CORE_USER_ID);
    if (!(id instanceof Long coreUserId)) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login ke Edge.");
    }
    return coreUserId;
  }

  private float[] requireDescriptor(EdgeFaceDescriptorRequest body) {
    if (body == null || body.descriptor() == null || body.descriptor().isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Descriptor wajah wajib dikirim.");
    }
    List<Double> list = body.descriptor();
    if (list.size() < 64) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Descriptor wajah tidak valid.");
    }
    float[] out = new float[list.size()];
    for (int i = 0; i < list.size(); i++) {
      Double v = list.get(i);
      if (v == null || !Double.isFinite(v)) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Descriptor wajah tidak valid.");
      }
      out[i] = v.floatValue();
    }
    return out;
  }

  private String writeDescriptor(float[] descriptor) {
    try {
      return objectMapper.writeValueAsString(descriptor);
    } catch (Exception ex) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan wajah.");
    }
  }

  private float[] readDescriptor(String json) {
    try {
      List<Double> list = objectMapper.readValue(json, new TypeReference<List<Double>>() {});
      float[] out = new float[list.size()];
      for (int i = 0; i < list.size(); i++) {
        out[i] = list.get(i).floatValue();
      }
      return out;
    } catch (Exception ex) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Data wajah rusak.");
    }
  }

  private static double euclidean(float[] a, float[] b) {
    int n = Math.min(a.length, b.length);
    double sum = 0;
    for (int i = 0; i < n; i++) {
      double d = a[i] - b[i];
      sum += d * d;
    }
    return Math.sqrt(sum);
  }

  public static LocalDate todayWib() {
    return LocalDate.now(ZONE_WIB);
  }
}
