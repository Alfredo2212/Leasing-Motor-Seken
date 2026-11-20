package com.motokredit.otorisasi.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.repo.EdgeConnectionSettingsRepository;
import com.motokredit.integration.service.SmtpMailSender;
import com.motokredit.otorisasi.domain.OtorisasiEmailLog;
import com.motokredit.otorisasi.domain.OtorisasiEmailSettings;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.repo.OtorisasiEmailLogRepository;
import com.motokredit.otorisasi.repo.OtorisasiEmailSettingsRepository;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class OtorisasiEmailService {

  private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
  private static final DateTimeFormatter FMT =
      DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm").withZone(ZONE);

  private final OtorisasiEmailSettingsRepository settingsRepository;
  private final OtorisasiEmailLogRepository logRepository;
  private final UserAccountRepository userAccountRepository;
  private final MenuAccessService menuAccessService;
  private final EdgeConnectionSettingsRepository connectionSettingsRepository;
  private final SmtpMailSender mailSender;

  public OtorisasiEmailService(
      OtorisasiEmailSettingsRepository settingsRepository,
      OtorisasiEmailLogRepository logRepository,
      UserAccountRepository userAccountRepository,
      MenuAccessService menuAccessService,
      EdgeConnectionSettingsRepository connectionSettingsRepository,
      SmtpMailSender mailSender) {
    this.settingsRepository = settingsRepository;
    this.logRepository = logRepository;
    this.userAccountRepository = userAccountRepository;
    this.menuAccessService = menuAccessService;
    this.connectionSettingsRepository = connectionSettingsRepository;
    this.mailSender = mailSender;
  }

  @Transactional
  public void sendRequestCore(OtorisasiRequest req) {
    if (!enabled(s -> s.isRequestCore())) {
      return;
    }
    sendOnce(req, OtorisasiEmailLog.REQUEST_CORE, "Permintaan otorisasi baru", buildRequestBody(req, false));
  }

  @Transactional
  public void sendRequestEdge(OtorisasiRequest req) {
    if (!enabled(s -> s.isRequestEdge())) {
      return;
    }
    UserAccount assignee = userAccountRepository.findById(req.getAssigneeUserId()).orElse(null);
    if (assignee == null || !menuAccessService.hasMenu(assignee, MenuCodes.EDGE_OTORISASI)) {
      return;
    }
    sendOnce(req, OtorisasiEmailLog.REQUEST_EDGE, "Otorisasi menunggu di Edge", buildRequestBody(req, true));
  }

  @Transactional
  public void sendStatusCore(OtorisasiRequest req) {
    if (!enabled(s -> s.isStatusCore())) {
      return;
    }
    sendOnce(req, OtorisasiEmailLog.STATUS_CORE, "Status otorisasi (Core)", buildStatusBody(req, false));
  }

  @Transactional
  public void sendStatusEdge(OtorisasiRequest req, String extraNote) {
    if (!enabled(s -> s.isStatusEdge())) {
      return;
    }
    UserAccount assignee = userAccountRepository.findById(req.getAssigneeUserId()).orElse(null);
    if (assignee == null || !menuAccessService.hasMenu(assignee, MenuCodes.EDGE_OTORISASI)) {
      return;
    }
    String body = buildStatusBody(req, true);
    if (extraNote != null && !extraNote.isBlank()) {
      body = body + "<p>" + escape(extraNote) + "</p>";
    }
    sendOnce(req, OtorisasiEmailLog.STATUS_EDGE, "Status otorisasi (Edge)", body);
  }

  private boolean enabled(java.util.function.Predicate<OtorisasiEmailSettings> child) {
    OtorisasiEmailSettings s =
        settingsRepository.findById(OtorisasiEmailSettings.SINGLETON_ID).orElse(null);
    if (s == null || !s.isMasterOn()) {
      return false;
    }
    return child.test(s);
  }

  private void sendOnce(OtorisasiRequest req, String kind, String subject, String html) {
    if (req == null || req.getId() == null) {
      return;
    }
    if (logRepository.existsByRequestIdAndKind(req.getId(), kind)) {
      return;
    }
    UserAccount assignee = userAccountRepository.findById(req.getAssigneeUserId()).orElse(null);
    if (assignee == null || assignee.getEmail() == null || assignee.getEmail().isBlank()) {
      return;
    }
    Long requestId = req.getId();
    String to = assignee.getEmail().trim();
    String fullSubject = subject + " #" + requestId;
    String body = html;
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCommit() {
              deliver(requestId, kind, to, fullSubject, body);
            }
          });
      return;
    }
    deliver(requestId, kind, to, fullSubject, body);
  }

  private void deliver(Long requestId, String kind, String to, String subject, String html) {
    if (logRepository.existsByRequestIdAndKind(requestId, kind)) {
      return;
    }
    boolean ok = mailSender.sendHtml(to, subject, html);
    if (ok) {
      OtorisasiEmailLog row = new OtorisasiEmailLog();
      row.setRequestId(requestId);
      row.setKind(kind);
      logRepository.save(row);
    }
  }

  private String buildRequestBody(OtorisasiRequest req, boolean edgeLink) {
    StringBuilder sb = new StringBuilder();
    sb.append("<p>Ada permintaan otorisasi menunggu keputusan Anda.</p>");
    sb.append("<ul>");
    sb.append("<li>ID: ").append(req.getId()).append("</li>");
    sb.append("<li>Jenis: ").append(escape(req.getJenis())).append("</li>");
    sb.append("<li>Dibuat: ").append(FMT.format(req.getCreatedAt())).append(" WIB</li>");
    sb.append("</ul>");
    if (edgeLink) {
      String url = edgeDeepLink();
      if (url != null) {
        sb.append("<p><a href=\"")
            .append(escape(url))
            .append("\">Buka Edge Otorisasi</a> (wajib verifikasi wajah dulu).</p>");
      }
    }
    return sb.toString();
  }

  private String buildStatusBody(OtorisasiRequest req, boolean viaEdgeLabel) {
    StringBuilder sb = new StringBuilder();
    sb.append("<p>Status otorisasi diperbarui.</p>");
    sb.append("<ul>");
    sb.append("<li>ID: ").append(req.getId()).append("</li>");
    sb.append("<li>Jenis: ").append(escape(req.getJenis())).append("</li>");
    sb.append("<li>Status: ").append(escape(req.getStatus())).append("</li>");
    if (viaEdgeLabel || req.isViaEdge()) {
      sb.append("<li>Jalur: via Edge</li>");
    }
    if (req.getDecidedAt() != null) {
      sb.append("<li>Jam Core: ").append(FMT.format(req.getDecidedAt())).append(" WIB</li>");
    }
    if (req.getKeterangan() != null && !req.getKeterangan().isBlank()) {
      sb.append("<li>Keterangan: ").append(escape(req.getKeterangan())).append("</li>");
    }
    sb.append("</ul>");
    return sb.toString();
  }

  private String edgeDeepLink() {
    EdgeConnectionSettings row =
        connectionSettingsRepository.findById(EdgeConnectionSettings.SINGLETON_ID).orElse(null);
    if (row == null || row.getBaseUrl() == null || row.getBaseUrl().isBlank()) {
      return null;
    }
    String base = row.getBaseUrl().trim();
    while (base.endsWith("/")) {
      base = base.substring(0, base.length() - 1);
    }
    return base + "/?tab=EDGE_OTORISASI";
  }

  private static String escape(String raw) {
    if (raw == null) {
      return "";
    }
    return raw.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;");
  }
}
