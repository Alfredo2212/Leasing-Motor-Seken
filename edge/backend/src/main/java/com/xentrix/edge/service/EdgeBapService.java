package com.xentrix.edge.service;

import com.xentrix.edge.config.EdgeBapProperties;
import com.xentrix.edge.domain.EdgeBap;
import com.xentrix.edge.domain.EdgeBapFile;
import com.xentrix.edge.repo.EdgeBapFileRepository;
import com.xentrix.edge.repo.EdgeBapRepository;
import com.xentrix.edge.web.dto.BapListResponse;
import com.xentrix.edge.web.dto.BapListResponse.Item;
import com.xentrix.edge.web.dto.BapMutationResponse;
import com.xentrix.edge.web.dto.BapSubmitRequest;
import com.xentrix.edge.web.dto.EdgeSessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EdgeBapService {

  static final String MSG_NAMA = "Nama Debitur wajib diisi.";
  static final String MSG_EDIT =
      "BAP yang sudah dikirim tidak bisa diubah. Kirim BAP baru jika ada koreksi.";
  static final String MSG_NOT_FOUND = "BAP tidak ditemukan.";
  static final String MSG_MENU = "Anda tidak punya akses menu BAP.";
  static final String MSG_FACE = "Verifikasi wajah wajib sebelum mengisi BAP.";
  static final String MSG_TOO_LONG = "Isian terlalu panjang.";
  static final String MSG_DATE = "Tanggal tidak valid.";
  static final String MSG_MONEY = "Nilai taksasi harus berupa angka.";
  static final String MSG_MONEY_NEG = "Nilai taksasi tidak boleh negatif.";

  private final EdgeBapRepository bapRepository;
  private final EdgeBapFileRepository fileRepository;
  private final EdgeAuthService authService;
  private final EdgeFaceService faceService;
  private final EdgeBapProperties properties;

  public EdgeBapService(
      EdgeBapRepository bapRepository,
      EdgeBapFileRepository fileRepository,
      EdgeAuthService authService,
      EdgeFaceService faceService,
      EdgeBapProperties properties) {
    this.bapRepository = bapRepository;
    this.fileRepository = fileRepository;
    this.authService = authService;
    this.faceService = faceService;
    this.properties = properties;
  }

  @Transactional(readOnly = true)
  public BapListResponse listMine(HttpServletRequest request) {
    long userId = requireAccess(request);
    List<Item> items =
        bapRepository.findByCoreUserIdOrderBySubmittedAtDesc(userId).stream()
            .map(
                row ->
                    new Item(
                        row.getId(),
                        row.getNamaDebitur(),
                        row.getSubmittedAt(),
                        row.getSyncStatus()))
            .toList();
    return new BapListResponse(items);
  }

  /**
   * Satu permintaan = satu batch selesai. Validasi semua foto dulu. Gagal atau batal sebelum
   * commit tidak meninggalkan baris SUBMITTED maupun file.
   */
  @Transactional
  public BapMutationResponse submit(
      BapSubmitRequest body, List<MultipartFile> files, HttpServletRequest request) {
    long userId = requireAccess(request);
    if (body == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data BAP tidak lengkap.");
    }
    String nama = requireText(body.namaDebitur(), 160, MSG_NAMA);
    List<PreparedFile> prepared = readAll(files);

    EdgeBap row = new EdgeBap(userId, nama, Instant.now());
    row.setJenisKendaraan(optional(body.jenisKendaraan(), 64));
    row.setMerk(optional(body.merk(), 64));
    row.setType(optional(body.type(), 64));
    row.setTahunPembuatan(optional(body.tahunPembuatan(), 16));
    row.setNomorPolisi(optional(body.nomorPolisi(), 32));
    row.setNomorMesin(optional(body.nomorMesin(), 64));
    row.setNomorRangka(optional(body.nomorRangka(), 64));
    row.setWarna(optional(body.warna(), 32));
    row.setNomorStnk(optional(body.nomorStnk(), 64));
    row.setTanggalBerlakuStnkMulai(optionalDate(body.tanggalBerlakuStnkMulai()));
    row.setTanggalBerlakuStnkAkhir(optionalDate(body.tanggalBerlakuStnkAkhir()));
    row.setBpkbAtasNama(optional(body.bpkbAtasNama(), 160));
    row.setBpkbNomor(optional(body.bpkbNomor(), 64));
    row.setBpkbTanggalDikeluarkan(optionalDate(body.bpkbTanggalDikeluarkan()));
    row.setPemilik(optional(body.pemilik(), 160));
    row.setNilaiTaksasiHargaPasar(optionalMoney(body.nilaiTaksasiHargaPasar()));
    row.setNilaiTaksasiInternet(optionalMoney(body.nilaiTaksasiInternet()));
    row.setNilaiTaksasiShowroom(optionalMoney(body.nilaiTaksasiShowroom()));
    row.setNamaShowroom(optional(body.namaShowroom(), 160));
    row.setNilaiTaksasiPenjual(optionalMoney(body.nilaiTaksasiPenjual()));
    row.setKeteranganLainnya(optional(body.keteranganLainnya(), 4000));
    row.setSyncStatus(EdgeBap.SYNC_SUBMITTED);

    List<Path> written = new ArrayList<>();
    try {
      EdgeBap saved = bapRepository.save(row);
      List<EdgeBapFile> fileRows = new ArrayList<>();
      Path root = storageRoot();
      for (PreparedFile file : prepared) {
        String relative = userId + "/" + UUID.randomUUID() + ".jpg";
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
          throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST, "Nama file foto tidak valid.");
        }
        Files.createDirectories(target.getParent());
        Files.write(target, file.bytes());
        written.add(target);
        fileRows.add(
            new EdgeBapFile(
                saved, file.originalName(), file.sha256(), file.bytes().length, relative));
      }
      if (!fileRows.isEmpty()) {
        fileRepository.saveAll(fileRows);
      }
      return new BapMutationResponse(
          "BAP berhasil dikirim.",
          saved.getId() == null ? 0L : saved.getId(),
          saved.getNamaDebitur(),
          saved.getSubmittedAt());
    } catch (ResponseStatusException ex) {
      deleteQuietly(written);
      throw ex;
    } catch (Exception ex) {
      deleteQuietly(written);
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan BAP. Coba kirim lagi.", ex);
    }
  }

  /** Setelah SUBMITTED tidak ada edit. Koreksi = kirim BAP baru. */
  public void rejectUpdate(long id, HttpServletRequest request) {
    long userId = requireAccess(request);
    bapRepository
        .findByIdAndCoreUserId(id, userId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, MSG_NOT_FOUND));
    throw new ResponseStatusException(HttpStatus.CONFLICT, MSG_EDIT);
  }

  private List<PreparedFile> readAll(List<MultipartFile> files) {
    if (files == null || files.isEmpty()) {
      return List.of();
    }
    List<PreparedFile> prepared = new ArrayList<>();
    for (MultipartFile file : files) {
      if (file == null || file.isEmpty()) {
        continue;
      }
      byte[] bytes = readLimited(file);
      EdgeBapFileRules.assertAcceptable(file.getOriginalFilename(), file.getContentType(), bytes);
      prepared.add(new PreparedFile(safeName(file.getOriginalFilename()), sha256(bytes), bytes));
    }
    return prepared;
  }

  private static byte[] readLimited(MultipartFile file) {
    if (file.getSize() > EdgeBapFileRules.MAX_BYTES) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EdgeBapFileRules.MSG_OVERSIZE);
    }
    try (InputStream in = file.getInputStream()) {
      byte[] data = in.readNBytes(EdgeBapFileRules.MAX_BYTES + 1);
      if (data.length > EdgeBapFileRules.MAX_BYTES) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EdgeBapFileRules.MSG_OVERSIZE);
      }
      return data;
    } catch (IOException ex) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Foto tidak bisa dibaca. Pilih file lain.");
    }
  }

  private Path storageRoot() throws IOException {
    Path root = Path.of(properties.getStorageDir()).toAbsolutePath().normalize();
    Files.createDirectories(root);
    return root;
  }

  private long requireAccess(HttpServletRequest request) {
    EdgeSessionResponse session = authService.currentSession(request);
    if (!session.authenticated() || session.coreUserId() == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir.");
    }
    List<String> menus = session.edgeMenuCodes() == null ? List.of() : session.edgeMenuCodes();
    if (!menus.contains("EDGE_BAP")) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_MENU);
    }
    if (!faceService.isFaceOkToday(request)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_FACE);
    }
    return session.coreUserId();
  }

  private static String requireText(String raw, int max, String requiredMessage) {
    String text = blankToNull(raw);
    if (text == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, requiredMessage);
    }
    if (text.length() > max) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_TOO_LONG);
    }
    return text;
  }

  private static String optional(String raw, int max) {
    String text = blankToNull(raw);
    if (text == null) {
      return null;
    }
    if (text.length() > max) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_TOO_LONG);
    }
    return text;
  }

  private static LocalDate optionalDate(String raw) {
    String text = blankToNull(raw);
    if (text == null) {
      return null;
    }
    try {
      return LocalDate.parse(text);
    } catch (DateTimeParseException ex) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_DATE);
    }
  }

  private static BigDecimal optionalMoney(String raw) {
    String text = blankToNull(raw);
    if (text == null) {
      return null;
    }
    String normalized = text.replace(" ", "").replace("Rp", "").replace("rp", "");
    if (!normalized.matches("\\d+(\\.\\d{1,2})?")) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_MONEY);
    }
    BigDecimal value = new BigDecimal(normalized);
    if (value.signum() < 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_MONEY_NEG);
    }
    return value;
  }

  private static String blankToNull(String raw) {
    if (raw == null) {
      return null;
    }
    String text = raw.trim();
    return text.isEmpty() ? null : text;
  }

  private static String safeName(String original) {
    String name = original == null ? "" : original.replace('\\', '/');
    int slash = name.lastIndexOf('/');
    if (slash >= 0) {
      name = name.substring(slash + 1);
    }
    name = name.trim();
    if (name.isEmpty()) {
      return "foto.jpg";
    }
    if (name.length() > 255) {
      return name.substring(name.length() - 255);
    }
    return name;
  }

  private static String sha256(byte[] data) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
      return HexFormat.of().formatHex(digest).toLowerCase(Locale.ROOT);
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException("SHA-256 tidak tersedia.", ex);
    }
  }

  private static void deleteQuietly(List<Path> paths) {
    for (Path path : paths) {
      try {
        Files.deleteIfExists(path);
      } catch (IOException ignore) {
        // batch gagal; sisa file dibersihkan sebisa mungkin
      }
    }
  }

  private record PreparedFile(String originalName, String sha256, byte[] bytes) {}
}
