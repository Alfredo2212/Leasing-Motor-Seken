package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeOtorisasiPending;
import com.xentrix.edge.domain.EdgeUser;
import com.xentrix.edge.repo.EdgeOtorisasiPendingRepository;
import com.xentrix.edge.repo.EdgeUserRepository;
import com.xentrix.edge.web.dto.EdgeSessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EdgeOtorisasiService {

  public static final String MSG_MENU = "Anda tidak punya akses menu Otorisasi.";
  public static final String MSG_FACE = "Verifikasi wajah wajib sebelum memakai Otorisasi.";
  public static final String MSG_PASSWORD = "Password wajib diisi.";
  public static final String MSG_PASSWORD_SALAH = "Password salah.";
  public static final String MSG_KETERANGAN = "Keterangan wajib untuk Tolak dan Revisi.";
  public static final String MSG_AKSI = "Aksi tidak dikenal. Gunakan SETUJU / TOLAK / REVISI.";
  public static final String MSG_BUKAN_ASSIGNEE = "Hanya assignee yang ditunjuk yang boleh memutus.";
  public static final String MSG_SUDAH = "Request sudah diputus atau tidak menunggu.";

  private final EdgeAuthService authService;
  private final EdgeFaceService faceService;
  private final EdgeOtorisasiPendingRepository pendingRepository;
  private final EdgeUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public EdgeOtorisasiService(
      EdgeAuthService authService,
      EdgeFaceService faceService,
      EdgeOtorisasiPendingRepository pendingRepository,
      EdgeUserRepository userRepository,
      PasswordEncoder passwordEncoder) {
    this.authService = authService;
    this.faceService = faceService;
    this.pendingRepository = pendingRepository;
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  public record PendingItem(
      long coreRequestId,
      String jenis,
      String pengajuNama,
      String assigneeNama,
      Long loanContractId,
      String noReferensi,
      String plafon,
      String snapshotRingkas,
      Instant createdAtCore,
      String localStatus,
      String decidedAksi,
      String confirmMessage,
      Boolean confirmOk) {}

  public record PutusanResult(
      long coreRequestId, String localStatus, String message) {}

  @Transactional(readOnly = true)
  public List<PendingItem> listPending(HttpServletRequest request) {
    EdgeSessionResponse session = requireAccess(request);
    long uid = session.coreUserId();
    List<PendingItem> out = new ArrayList<>();
    for (EdgeOtorisasiPending row :
        pendingRepository.findByAssigneeUserIdAndLocalStatusInOrderByCreatedAtCoreAsc(
            uid,
            List.of(
                EdgeOtorisasiPending.STATUS_PENDING,
                EdgeOtorisasiPending.STATUS_DECIDED,
                EdgeOtorisasiPending.STATUS_CONFIRMED))) {
      out.add(toItem(row));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public PendingItem detail(HttpServletRequest request, long coreRequestId) {
    EdgeSessionResponse session = requireAccess(request);
    EdgeOtorisasiPending row =
        pendingRepository
            .findById(coreRequestId)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Permintaan otorisasi tidak ditemukan di Edge."));
    if (row.getAssigneeUserId() != session.coreUserId()) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_BUKAN_ASSIGNEE);
    }
    return toItem(row);
  }

  @Transactional
  public PutusanResult putusan(
      HttpServletRequest request,
      long coreRequestId,
      String aksiRaw,
      String password,
      String keterangan) {
    EdgeSessionResponse session = requireAccess(request);
    EdgeOtorisasiPending row =
        pendingRepository
            .findById(coreRequestId)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Permintaan otorisasi tidak ditemukan di Edge."));
    if (row.getAssigneeUserId() != session.coreUserId()) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_BUKAN_ASSIGNEE);
    }
    if (!EdgeOtorisasiPending.STATUS_PENDING.equals(row.getLocalStatus())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, MSG_SUDAH);
    }

    String aksi = aksiRaw == null ? "" : aksiRaw.trim().toUpperCase(Locale.ROOT);
    if (!"SETUJU".equals(aksi) && !"TOLAK".equals(aksi) && !"REVISI".equals(aksi)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_AKSI);
    }
    if (password == null || password.isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_PASSWORD);
    }
    EdgeUser user =
        userRepository
            .findById(session.coreUserId())
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir."));
    if (!passwordEncoder.matches(password, user.getPasswordHash())) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, MSG_PASSWORD_SALAH);
    }

    String ket = keterangan == null ? "" : keterangan.trim();
    if (("TOLAK".equals(aksi) || "REVISI".equals(aksi)) && ket.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_KETERANGAN);
    }

    row.setDecidedAksi(aksi);
    row.setDecidedKeterangan(ket.isEmpty() ? null : ket);
    row.setDecidedAt(Instant.now());
    row.setLocalStatus(EdgeOtorisasiPending.STATUS_DECIDED);
    row.touchUpdatedAt();
    pendingRepository.save(row);

    return new PutusanResult(
        coreRequestId,
        EdgeOtorisasiPending.STATUS_DECIDED,
        "Putusan dicatat. Menunggu konfirmasi CORE…");
  }

  private EdgeSessionResponse requireAccess(HttpServletRequest request) {
    EdgeSessionResponse session = authService.currentSession(request);
    if (!session.authenticated() || session.coreUserId() == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir.");
    }
    List<String> menus = session.edgeMenuCodes() == null ? List.of() : session.edgeMenuCodes();
    if (!menus.contains("EDGE_OTORISASI")) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_MENU);
    }
    if (!faceService.isFaceOkToday(request)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, MSG_FACE);
    }
    return session;
  }

  private static PendingItem toItem(EdgeOtorisasiPending row) {
    BigDecimal plafon = row.getPlafon();
    return new PendingItem(
        row.getCoreRequestId(),
        row.getJenis(),
        row.getPengajuNama(),
        row.getAssigneeNama(),
        row.getLoanContractId(),
        row.getNoReferensi(),
        plafon == null ? null : plafon.toPlainString(),
        row.getSnapshotRingkas(),
        row.getCreatedAtCore(),
        row.getLocalStatus(),
        row.getDecidedAksi(),
        row.getConfirmMessage(),
        row.getConfirmOk());
  }
}
