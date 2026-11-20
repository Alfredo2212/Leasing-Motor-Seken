package com.motokredit.otorisasi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgePushOtorisasiClient;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.ConfirmItem;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.ConfirmRequest;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.DecisionAckRequest;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.DecisionExportResponse;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.DecisionItem;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.PendingItem;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.PendingPushRequest;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.RemoveRequest;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.domain.OtorisasiEdgeSync;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiEdgeSyncRepository;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sinkronisasi otorisasi CORE↔Edge — antrian async terpisah dari {@code EdgeSyncWorker}.
 * Race: Core-wins.
 */
@Service
public class OtorisasiEdgeSyncService {

  private static final Logger log = LoggerFactory.getLogger(OtorisasiEdgeSyncService.class);

  private final EdgeFeatureGate edgeFeatureGate;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiEdgeSyncRepository syncRepository;
  private final UserAccountRepository userAccountRepository;
  private final LoanContractRepository loanContractRepository;
  private final MenuAccessService menuAccessService;
  private final EdgePushOtorisasiClient client;
  private final ObjectMapper objectMapper;
  private final OtorisasiInboxService inboxService;
  private final OtorisasiEmailService emailService;
  private final OtorisasiEdgeSyncService self;

  public OtorisasiEdgeSyncService(
      EdgeFeatureGate edgeFeatureGate,
      OtorisasiRequestRepository requestRepository,
      OtorisasiEdgeSyncRepository syncRepository,
      UserAccountRepository userAccountRepository,
      LoanContractRepository loanContractRepository,
      MenuAccessService menuAccessService,
      EdgePushOtorisasiClient client,
      ObjectMapper objectMapper,
      OtorisasiInboxService inboxService,
      OtorisasiEmailService emailService,
      @Lazy OtorisasiEdgeSyncService self) {
    this.edgeFeatureGate = edgeFeatureGate;
    this.requestRepository = requestRepository;
    this.syncRepository = syncRepository;
    this.userAccountRepository = userAccountRepository;
    this.loanContractRepository = loanContractRepository;
    this.menuAccessService = menuAccessService;
    this.client = client;
    this.objectMapper = objectMapper;
    this.inboxService = inboxService;
    this.emailService = emailService;
    this.self = self;
  }

  /** True jika masih ada kerja Edge otor yang butuh loop. */
  @Transactional(readOnly = true)
  public boolean hasActiveWork() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return false;
    }
    if (!syncRepository
        .findByStateIn(
            List.of(
                OtorisasiEdgeSync.NEED_PUSH,
                OtorisasiEdgeSync.ON_EDGE,
                OtorisasiEdgeSync.NEED_REMOVE,
                OtorisasiEdgeSync.NEED_CONFIRM))
        .isEmpty()) {
      return true;
    }
    for (OtorisasiRequest req :
        requestRepository.findByStatusAndJalurOrderByCreatedAtAsc(
            OtorisasiRequestStatus.MENUNGGU, OtorisasiJalur.REMOTE)) {
      if (!syncRepository.existsByRequestId(req.getId()) && isEdgeAssignee(req)) {
        return true;
      }
    }
    return false;
  }

  @Transactional
  public void discoverAndEnqueue() {
    for (OtorisasiRequest req :
        requestRepository.findByStatusAndJalurOrderByCreatedAtAsc(
            OtorisasiRequestStatus.MENUNGGU, OtorisasiJalur.REMOTE)) {
      emailService.sendRequestCore(req);
      if (syncRepository.existsByRequestId(req.getId())) {
        continue;
      }
      if (!isEdgeAssignee(req)) {
        continue;
      }
      OtorisasiEdgeSync sync = new OtorisasiEdgeSync();
      sync.setRequestId(req.getId());
      sync.setState(OtorisasiEdgeSync.NEED_PUSH);
      sync.touchUpdatedAt();
      syncRepository.save(sync);
    }
  }

  @Transactional
  public void reconcileCoreFinalized() {
    for (OtorisasiEdgeSync sync :
        syncRepository.findByStateIn(List.of(OtorisasiEdgeSync.ON_EDGE, OtorisasiEdgeSync.NEED_PUSH))) {
      OtorisasiRequest req = requestRepository.findById(sync.getRequestId()).orElse(null);
      if (req == null) {
        sync.setState(OtorisasiEdgeSync.DONE);
        sync.touchUpdatedAt();
        syncRepository.save(sync);
        continue;
      }
      if (!OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
        sync.setConfirmOk(true);
        sync.setConfirmMessage(
            req.isViaEdge()
                ? "Otorisasi diterapkan via Edge."
                : "Otorisasi diputus di Core; pending Edge dibersihkan.");
        // Konfirmasi sekaligus membersihkan antrian Edge (tanpa remove terpisah dulu).
        sync.setState(OtorisasiEdgeSync.NEED_CONFIRM);
        sync.touchUpdatedAt();
        syncRepository.save(sync);
      }
    }
  }

  public void processNeedPush(EdgeConnectionSettings settings) {
    List<OtorisasiEdgeSync> rows =
        syncRepository.findByStateIn(List.of(OtorisasiEdgeSync.NEED_PUSH));
    if (rows.isEmpty()) {
      return;
    }
    // Reconcile nyangkut dulu (NEED_CONFIRM / NEED_REMOVE) sebelum push baru — spek §5.5.
    if (!syncRepository
        .findByStateIn(List.of(OtorisasiEdgeSync.NEED_REMOVE, OtorisasiEdgeSync.NEED_CONFIRM))
        .isEmpty()) {
      return;
    }

    List<PendingItem> items = new ArrayList<>();
    List<OtorisasiEdgeSync> batch = new ArrayList<>();
    for (OtorisasiEdgeSync sync : rows) {
      OtorisasiRequest req = requestRepository.findById(sync.getRequestId()).orElse(null);
      if (req == null || !OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
        continue;
      }
      items.add(toPendingItem(req));
      batch.add(sync);
    }
    if (items.isEmpty()) {
      return;
    }
    try {
      String json = objectMapper.writeValueAsString(new PendingPushRequest(items));
      EdgeHttpResult result =
          client.pushPending(settings.getBaseUrl(), settings.getApiKey(), json);
      if (result.statusCode() < 200 || result.statusCode() >= 300) {
        log.warn("Push pending otor gagal HTTP {}: {}", result.statusCode(), result.body());
        for (OtorisasiEdgeSync sync : batch) {
          sync.setLastError("Push HTTP " + result.statusCode());
          sync.touchUpdatedAt();
          syncRepository.save(sync);
        }
        return;
      }
      for (OtorisasiEdgeSync sync : batch) {
        sync.setState(OtorisasiEdgeSync.ON_EDGE);
        sync.setLastError(null);
        sync.touchUpdatedAt();
        syncRepository.save(sync);
        requestRepository
            .findById(sync.getRequestId())
            .ifPresent(emailService::sendRequestEdge);
      }
    } catch (Exception ex) {
      log.warn("Push pending otor gagal: {}", ex.toString());
      for (OtorisasiEdgeSync sync : batch) {
        sync.setLastError(ex.toString());
        sync.touchUpdatedAt();
        syncRepository.save(sync);
      }
    }
  }

  public void processOnEdgeDecisions(EdgeConnectionSettings settings) {
    List<OtorisasiEdgeSync> onEdge =
        syncRepository.findByStateIn(List.of(OtorisasiEdgeSync.ON_EDGE));
    if (onEdge.isEmpty()) {
      return;
    }
    try {
      EdgeHttpResult result =
          client.exportDecisions(settings.getBaseUrl(), settings.getApiKey());
      if (result.statusCode() < 200 || result.statusCode() >= 300) {
        log.warn("Export putusan Edge gagal HTTP {}", result.statusCode());
        return;
      }
      DecisionExportResponse exported =
          objectMapper.readValue(result.body(), DecisionExportResponse.class);
      List<DecisionItem> decisions =
          exported == null || exported.items() == null ? List.of() : exported.items();
      List<Long> ackIds = new ArrayList<>();
      OtorisasiEdgeSyncService applyTarget = self != null ? self : this;
      for (DecisionItem d : decisions) {
        if (d == null) {
          continue;
        }
        applyTarget.applyEdgeDecision(d);
        ackIds.add(d.coreRequestId());
      }
      if (!ackIds.isEmpty()) {
        client.ackDecisions(
            settings.getBaseUrl(),
            settings.getApiKey(),
            objectMapper.writeValueAsString(new DecisionAckRequest(ackIds)));
      }
    } catch (Exception ex) {
      log.warn("Poll putusan Edge gagal: {}", ex.toString());
    }
  }

  @Transactional
  public void applyEdgeDecision(DecisionItem d) {
    OtorisasiEdgeSync sync = syncRepository.findById(d.coreRequestId()).orElse(null);
    OtorisasiRequest req = requestRepository.findById(d.coreRequestId()).orElse(null);
    if (req == null) {
      return;
    }
    // Core-wins: sudah final di Core.
    if (!OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
      if (sync != null) {
        sync.setConfirmOk(false);
        sync.setConfirmMessage("Otorisasi Gagal: sudah diputus di Core.");
        sync.setState(OtorisasiEdgeSync.NEED_CONFIRM);
        sync.touchUpdatedAt();
        syncRepository.save(sync);
      }
      emailService.sendStatusEdge(req, "Otorisasi sudah diputus di Core; putusan Edge diabaikan.");
      return;
    }
    try {
      inboxService.putusanDariEdge(d.coreRequestId(), d.aksi(), d.keterangan(), d.assigneeUserId());
      OtorisasiEdgeSync s =
          sync != null
              ? sync
              : syncRepository.findById(d.coreRequestId()).orElseGet(OtorisasiEdgeSync::new);
      s.setRequestId(d.coreRequestId());
      s.setConfirmOk(true);
      s.setConfirmMessage("Otorisasi berhasil diterapkan via Edge.");
      s.setState(OtorisasiEdgeSync.NEED_CONFIRM);
      s.touchUpdatedAt();
      syncRepository.save(s);
    } catch (ApiException ex) {
      if (ex.getStatus() == HttpStatus.CONFLICT) {
        if (sync != null) {
          sync.setConfirmOk(false);
          sync.setConfirmMessage("Otorisasi Gagal: sudah diputus di Core.");
          sync.setState(OtorisasiEdgeSync.NEED_CONFIRM);
          sync.touchUpdatedAt();
          syncRepository.save(sync);
        }
        emailService.sendStatusEdge(req, "Otorisasi sudah diputus di Core; putusan Edge diabaikan.");
      } else {
        log.warn("Gagal terapkan putusan Edge #{}: {}", d.coreRequestId(), ex.getMessage());
      }
    }
  }

  public void processNeedRemove(EdgeConnectionSettings settings) {
    List<OtorisasiEdgeSync> rows =
        syncRepository.findByStateIn(List.of(OtorisasiEdgeSync.NEED_REMOVE));
    // Tahan ~1 siklus agar UI Edge sempat baca CONFIRMED sebelum baris dihapus.
    Instant cutoff = Instant.now().minusSeconds(8);
    rows =
        rows.stream()
            .filter(s -> s.getUpdatedAt() != null && s.getUpdatedAt().isBefore(cutoff))
            .toList();
    if (rows.isEmpty()) {
      return;
    }
    List<Long> ids = rows.stream().map(OtorisasiEdgeSync::getRequestId).toList();
    try {
      String json = objectMapper.writeValueAsString(new RemoveRequest(ids));
      EdgeHttpResult result =
          client.removePending(settings.getBaseUrl(), settings.getApiKey(), json);
      if (result.statusCode() < 200 || result.statusCode() >= 300) {
        log.warn("Remove pending otor gagal HTTP {}", result.statusCode());
        return;
      }
      for (OtorisasiEdgeSync sync : rows) {
        sync.setState(OtorisasiEdgeSync.DONE);
        sync.setLastError(null);
        sync.touchUpdatedAt();
        syncRepository.save(sync);
      }
    } catch (Exception ex) {
      log.warn("Remove pending otor gagal: {}", ex.toString());
    }
  }

  public void processNeedConfirm(EdgeConnectionSettings settings) {
    List<OtorisasiEdgeSync> rows =
        syncRepository.findByStateIn(List.of(OtorisasiEdgeSync.NEED_CONFIRM));
    if (rows.isEmpty()) {
      return;
    }
    List<ConfirmItem> items = new ArrayList<>();
    for (OtorisasiEdgeSync sync : rows) {
      boolean ok = sync.getConfirmOk() == null || Boolean.TRUE.equals(sync.getConfirmOk());
      String msg =
          sync.getConfirmMessage() == null
              ? (ok ? "Sinkron OK" : "Otorisasi Gagal")
              : sync.getConfirmMessage();
      items.add(new ConfirmItem(sync.getRequestId(), ok, msg));
    }
    try {
      String json = objectMapper.writeValueAsString(new ConfirmRequest(items));
      EdgeHttpResult result = client.confirm(settings.getBaseUrl(), settings.getApiKey(), json);
      if (result.statusCode() < 200 || result.statusCode() >= 300) {
        log.warn("Confirm otor gagal HTTP {}", result.statusCode());
        return;
      }
      // Tick berikutnya menghapus baris CONFIRMED (beri waktu UI Edge baca pesan).
      for (OtorisasiEdgeSync sync : rows) {
        sync.setState(OtorisasiEdgeSync.NEED_REMOVE);
        sync.setLastError(null);
        sync.touchUpdatedAt();
        syncRepository.save(sync);
      }
    } catch (Exception ex) {
      log.warn("Confirm otor gagal: {}", ex.toString());
    }
  }

  private boolean isEdgeAssignee(OtorisasiRequest req) {
    UserAccount assignee = userAccountRepository.findById(req.getAssigneeUserId()).orElse(null);
    if (assignee == null || !assignee.isAksesEdge()) {
      return false;
    }
    return menuAccessService.hasMenu(assignee, MenuCodes.EDGE_OTORISASI);
  }

  private PendingItem toPendingItem(OtorisasiRequest req) {
    UserAccount pengaju = userAccountRepository.findById(req.getUserPengajuId()).orElse(null);
    UserAccount assignee = userAccountRepository.findById(req.getAssigneeUserId()).orElse(null);
    LoanContract loan =
        req.getLoanContractId() == null
            ? null
            : loanContractRepository.findById(req.getLoanContractId()).orElse(null);
    return new PendingItem(
        req.getId(),
        req.getAssigneeUserId(),
        req.getJenis(),
        pengaju != null ? pengaju.getFullName() : "-",
        assignee != null ? assignee.getFullName() : "-",
        req.getLoanContractId(),
        loan != null ? loan.getNoReferensiInternal() : null,
        loan != null ? loan.getPlafon() : null,
        req.getSnapshotRingkas(),
        req.getCreatedAt());
  }
}
