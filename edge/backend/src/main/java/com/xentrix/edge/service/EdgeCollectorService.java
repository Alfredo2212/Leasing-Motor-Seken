package com.xentrix.edge.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.domain.EdgeCollectorAngsuran;
import com.xentrix.edge.domain.EdgeCollectorFeedback;
import com.xentrix.edge.domain.EdgeCollectorPantau;
import com.xentrix.edge.domain.EdgeCollectorPantauSettings;
import com.xentrix.edge.domain.EdgeCollectorPool;
import com.xentrix.edge.domain.EdgeDenahTitik;
import com.xentrix.edge.repo.EdgeCollectorAngsuranRepository;
import com.xentrix.edge.repo.EdgeCollectorFeedbackRepository;
import com.xentrix.edge.repo.EdgeCollectorPantauRepository;
import com.xentrix.edge.repo.EdgeCollectorPantauSettingsRepository;
import com.xentrix.edge.repo.EdgeCollectorPoolRepository;
import com.xentrix.edge.repo.EdgeDenahTitikRepository;
import com.xentrix.edge.web.dto.EdgeCollectorAngsuranSection;
import com.xentrix.edge.web.dto.EdgeSessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EdgeCollectorService {

  public static final String MSG_MENU = "Anda tidak punya akses menu Collector.";
  public static final String MSG_FACE = "Verifikasi wajah wajib sebelum memakai Collector.";
  public static final String MSG_KETERANGAN = "Keterangan wajib diisi.";
  public static final String MSG_JENIS = "Jenis feedback wajib: Telepon, Kunjungan, atau SP.";
  public static final String MSG_CIF = "CIF tidak ada di pool Collector.";
  public static final String MSG_EDIT =
      "Feedback yang sudah dikirim tidak bisa diubah. Kirim feedback baru jika ada koreksi.";

  private static final List<String> DENAH_ORDER =
      List.of("DOMISILI", "TEMPAT TINGGAL", "TEMPAT KERJA");

  private final EdgeAuthService authService;
  private final EdgeFaceService faceService;
  private final EdgeCollectorPoolRepository poolRepository;
  private final EdgeCollectorFeedbackRepository feedbackRepository;
  private final EdgeCollectorAngsuranRepository angsuranRepository;
  private final EdgeCollectorPantauRepository pantauRepository;
  private final EdgeCollectorPantauSettingsRepository pantauSettingsRepository;
  private final EdgeDenahTitikRepository denahRepository;
  private final ObjectMapper objectMapper;

  public EdgeCollectorService(
      EdgeAuthService authService,
      EdgeFaceService faceService,
      EdgeCollectorPoolRepository poolRepository,
      EdgeCollectorFeedbackRepository feedbackRepository,
      EdgeCollectorAngsuranRepository angsuranRepository,
      EdgeCollectorPantauRepository pantauRepository,
      EdgeCollectorPantauSettingsRepository pantauSettingsRepository,
      EdgeDenahTitikRepository denahRepository,
      ObjectMapper objectMapper) {
    this.authService = authService;
    this.faceService = faceService;
    this.poolRepository = poolRepository;
    this.feedbackRepository = feedbackRepository;
    this.angsuranRepository = angsuranRepository;
    this.pantauRepository = pantauRepository;
    this.pantauSettingsRepository = pantauSettingsRepository;
    this.denahRepository = denahRepository;
    this.objectMapper = objectMapper;
  }

  public record PoolListItem(String cif, String nama, String norekAktif, String label) {}

  public record LatestFeedback(
      String jenis, String keterangan, java.time.Instant submittedAt, String submitterName, boolean hasFoto) {}

  public record CifDetail(
      String cif,
      String nama,
      String norekAktif,
      LatestFeedback latest,
      boolean hasDenah,
      boolean hasAngsuran) {}

  public record DenahPoint(String label, double lat, double lng, boolean hasFoto) {}

  public record AngsuranView(
      String cif, String nama, String noHp, String alamat, String asOf, List<EdgeCollectorAngsuranSection> sections) {}

  public record PantauFlags(boolean setoranOn, boolean nplOn) {}

  public record PantauRow(String cif, String nama, String norek, int hariTunggak, String saldoTitipan) {}

  @Transactional(readOnly = true)
  public List<PoolListItem> listPool(HttpServletRequest request, String q) {
    requireAccess(request);
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    List<PoolListItem> out = new ArrayList<>();
    for (EdgeCollectorPool row : poolRepository.findAllByOrderByNamaAsc()) {
      String label = row.getNama() + " - " + nullToEmpty(row.getNorekAktif());
      if (!needle.isEmpty()) {
        String hay = (row.getNama() + " " + nullToEmpty(row.getNorekAktif()) + " " + row.getCif())
            .toLowerCase(Locale.ROOT);
        if (!hay.contains(needle)) {
          continue;
        }
      }
      out.add(new PoolListItem(row.getCif(), row.getNama(), row.getNorekAktif(), label));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public CifDetail detail(HttpServletRequest request, String cif) {
    requireAccess(request);
    EdgeCollectorPool pool = requirePool(cif);
    List<EdgeCollectorFeedback> history = feedbackRepository.findByCifOrderBySubmittedAtDesc(cif);
    LatestFeedback latest = null;
    if (!history.isEmpty()) {
      EdgeCollectorFeedback row = history.get(0);
      latest =
          new LatestFeedback(
              row.getJenis(),
              row.getKeterangan(),
              row.getSubmittedAt(),
              row.getSubmitterName(),
              row.getFoto() != null && row.getFoto().length > 0);
    }
    boolean hasDenah = !listDenahPoints(cif).isEmpty();
    boolean hasAngsuran = angsuranRepository.findById(cif).isPresent();
    return new CifDetail(pool.getCif(), pool.getNama(), pool.getNorekAktif(), latest, hasDenah, hasAngsuran);
  }

  @Transactional
  public void submit(
      HttpServletRequest request, String cif, String jenisRaw, String keteranganRaw, MultipartFile foto) {
    EdgeSessionResponse session = requireAccess(request);
    requirePool(cif);
    String jenis = normalizeJenis(jenisRaw);
    String keterangan = keteranganRaw == null ? "" : keteranganRaw.trim();
    if (keterangan.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_KETERANGAN);
    }
    if (keterangan.length() > 500) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Keterangan maksimal 500 karakter.");
    }
    byte[] fotoBytes = readFoto(foto);
    EdgeCollectorFeedback row = new EdgeCollectorFeedback();
    row.setCif(cif.trim());
    row.setJenis(jenis);
    row.setKeterangan(keterangan);
    row.setFoto(fotoBytes);
    row.setSubmittedAt(java.time.Instant.now());
    row.setSubmitterUserId(session.coreUserId());
    row.setSubmitterName(
        session.fullName() == null || session.fullName().isBlank()
            ? session.username()
            : session.fullName());
    row.setSynced(false);
    feedbackRepository.save(row);
  }

  public void rejectUpdate(HttpServletRequest request) {
    requireAccess(request);
    throw new ResponseStatusException(HttpStatus.CONFLICT, MSG_EDIT);
  }

  @Transactional(readOnly = true)
  public List<DenahPoint> denah(HttpServletRequest request, String cif) {
    requireAccess(request);
    requirePool(cif);
    return listDenahPoints(cif);
  }

  @Transactional(readOnly = true)
  public byte[] denahFoto(HttpServletRequest request, String cif, String label) {
    requireAccess(request);
    requirePool(cif);
    for (EdgeDenahTitik titik : denahRepository.findByCifOrderByIdAsc(cif)) {
      if (titik.getLabel() != null && titik.getLabel().equals(label) && validCoord(titik.getLat(), titik.getLng())) {
        if (titik.getFoto() == null || titik.getFoto().length == 0) {
          throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto lokasi tidak ada.");
        }
        return titik.getFoto();
      }
    }
    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Titik lokasi tidak ditemukan.");
  }

  @Transactional(readOnly = true)
  public byte[] latestFoto(HttpServletRequest request, String cif) {
    requireAccess(request);
    requirePool(cif);
    List<EdgeCollectorFeedback> history = feedbackRepository.findByCifOrderBySubmittedAtDesc(cif);
    if (history.isEmpty() || history.get(0).getFoto() == null || history.get(0).getFoto().length == 0) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback terbaru tidak punya foto.");
    }
    return history.get(0).getFoto();
  }

  @Transactional(readOnly = true)
  public AngsuranView angsuran(HttpServletRequest request, String cif) {
    requireAccess(request);
    requirePool(cif);
    EdgeCollectorAngsuran row =
        angsuranRepository
            .findById(cif)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tidak ada angsuran jatuh tempo/tunggak"));
    List<EdgeCollectorAngsuranSection> sections;
    try {
      sections =
          objectMapper.readValue(row.getPayload(), new TypeReference<List<EdgeCollectorAngsuranSection>>() {});
    } catch (Exception ex) {
      sections = List.of();
    }
    return new AngsuranView(row.getCif(), row.getNama(), row.getNoHp(), row.getAlamat(), row.getAsOf(), sections);
  }

  @Transactional(readOnly = true)
  public PantauFlags pantauFlags(HttpServletRequest request) {
    requireAccess(request);
    EdgeCollectorPantauSettings settings =
        pantauSettingsRepository.findById(EdgeCollectorPantauSettings.SINGLETON_ID).orElse(null);
    if (settings == null) {
      return new PantauFlags(false, false);
    }
    return new PantauFlags(settings.isSetoranOn(), settings.isNplOn());
  }

  @Transactional(readOnly = true)
  public List<PantauRow> pantau(HttpServletRequest request, String mode) {
    requireAccess(request);
    String normalized = mode == null ? "" : mode.trim().toUpperCase(Locale.ROOT);
    if (!"SETORAN".equals(normalized) && !"NPL".equals(normalized)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mode Pantau tidak valid.");
    }
    List<PantauRow> out = new ArrayList<>();
    for (EdgeCollectorPantau row : pantauRepository.findByModeOrderByNamaAscNorekAsc(normalized)) {
      out.add(
          new PantauRow(
              row.getCif(),
              row.getNama(),
              row.getNorek(),
              row.getHariTunggak(),
              (row.getSaldoTitipan() == null ? BigDecimal.ZERO : row.getSaldoTitipan()).toPlainString()));
    }
    return out;
  }

  private List<DenahPoint> listDenahPoints(String cif) {
    List<DenahPoint> points = new ArrayList<>();
    for (EdgeDenahTitik titik : denahRepository.findByCifOrderByIdAsc(cif)) {
      if (!validCoord(titik.getLat(), titik.getLng())) {
        continue;
      }
      points.add(
          new DenahPoint(
              titik.getLabel(),
              titik.getLat(),
              titik.getLng(),
              titik.getFoto() != null && titik.getFoto().length > 0));
    }
    points.sort(
        Comparator.comparingInt((DenahPoint p) -> denahRank(p.label())).thenComparing(DenahPoint::label));
    return points;
  }

  private static int denahRank(String label) {
    String key = label == null ? "" : label.trim().toUpperCase(Locale.ROOT);
    int idx = DENAH_ORDER.indexOf(key);
    return idx < 0 ? DENAH_ORDER.size() : idx;
  }

  static boolean validCoord(double lat, double lng) {
    if (Double.isNaN(lat) || Double.isNaN(lng)) {
      return false;
    }
    return !(Math.abs(lat) < 1e-9 && Math.abs(lng) < 1e-9);
  }

  private EdgeCollectorPool requirePool(String cif) {
    if (cif == null || cif.isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_CIF);
    }
    return poolRepository
        .findById(cif.trim())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MSG_CIF));
  }

  private EdgeSessionResponse requireAccess(HttpServletRequest request) {
    EdgeSessionResponse session = authService.currentSession(request);
    if (!session.authenticated() || session.coreUserId() == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir.");
    }
    List<String> menus = session.edgeMenuCodes() == null ? List.of() : session.edgeMenuCodes();
    if (!menus.contains("EDGE_COLLECTOR")) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_MENU);
    }
    if (!faceService.isFaceOkToday(request)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_FACE);
    }
    return session;
  }

  static String normalizeJenis(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_JENIS);
    }
    String value = raw.trim().toUpperCase(Locale.ROOT);
    if ("TELEPON".equals(value) || "KUNJUNGAN".equals(value) || "SP".equals(value)) {
      return value;
    }
    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_JENIS);
  }

  private static byte[] readFoto(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    if (file.getSize() > EdgeCollectorFileRules.MAX_BYTES) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EdgeCollectorFileRules.MSG_OVERSIZE);
    }
    byte[] data;
    try {
      data = file.getBytes();
    } catch (IOException ex) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EdgeCollectorFileRules.MSG_NOT_IMAGE);
    }
    EdgeCollectorFileRules.assertAcceptable(file.getOriginalFilename(), file.getContentType(), data);
    return data;
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
