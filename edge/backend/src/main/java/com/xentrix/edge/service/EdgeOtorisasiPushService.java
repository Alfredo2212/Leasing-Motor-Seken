package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeOtorisasiPending;
import com.xentrix.edge.repo.EdgeOtorisasiPendingRepository;
import com.xentrix.edge.web.dto.EdgeOtorisasiConfirmItem;
import com.xentrix.edge.web.dto.EdgeOtorisasiConfirmRequest;
import com.xentrix.edge.web.dto.EdgeOtorisasiPendingPushItem;
import com.xentrix.edge.web.dto.EdgeOtorisasiPendingPushRequest;
import com.xentrix.edge.web.dto.EdgeOtorisasiRemoveRequest;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeOtorisasiPushService {

  private final EdgeOtorisasiPendingRepository repository;

  public EdgeOtorisasiPushService(EdgeOtorisasiPendingRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public int upsertPending(EdgeOtorisasiPendingPushRequest request) {
    List<EdgeOtorisasiPendingPushItem> items =
        request == null || request.items() == null ? List.of() : request.items();
    int n = 0;
    for (EdgeOtorisasiPendingPushItem item : items) {
      if (item == null) {
        continue;
      }
      EdgeOtorisasiPending row =
          repository.findById(item.coreRequestId()).orElseGet(EdgeOtorisasiPending::new);
      // Jangan timpa putusan lokal yang sudah DECIDED / CONFIRMED.
      if (EdgeOtorisasiPending.STATUS_DECIDED.equals(row.getLocalStatus())
          || EdgeOtorisasiPending.STATUS_CONFIRMED.equals(row.getLocalStatus())) {
        continue;
      }
      row.setCoreRequestId(item.coreRequestId());
      row.setAssigneeUserId(item.assigneeUserId());
      row.setJenis(nullToEmpty(item.jenis()));
      row.setPengajuNama(nullToEmpty(item.pengajuNama()));
      row.setAssigneeNama(nullToEmpty(item.assigneeNama()));
      row.setLoanContractId(item.loanContractId());
      row.setNoReferensi(blankToNull(item.noReferensi()));
      row.setPlafon(item.plafon());
      row.setSnapshotRingkas(item.snapshotRingkas());
      row.setCreatedAtCore(item.createdAtCore() == null ? Instant.now() : item.createdAtCore());
      row.setLocalStatus(EdgeOtorisasiPending.STATUS_PENDING);
      row.touchUpdatedAt();
      repository.save(row);
      n++;
    }
    return n;
  }

  @Transactional
  public int removePending(EdgeOtorisasiRemoveRequest request) {
    List<Long> ids =
        request == null || request.coreRequestIds() == null ? List.of() : request.coreRequestIds();
    int n = 0;
    for (Long id : ids) {
      if (id == null) {
        continue;
      }
      if (repository.existsById(id)) {
        repository.deleteById(id);
        n++;
      }
    }
    return n;
  }

  @Transactional
  public int confirm(EdgeOtorisasiConfirmRequest request) {
    List<EdgeOtorisasiConfirmItem> items =
        request == null || request.items() == null ? List.of() : request.items();
    int n = 0;
    Instant now = Instant.now();
    for (EdgeOtorisasiConfirmItem item : items) {
      if (item == null) {
        continue;
      }
      EdgeOtorisasiPending row = repository.findById(item.coreRequestId()).orElse(null);
      if (row == null) {
        // Sudah terhapus (race remove) — anggap OK.
        n++;
        continue;
      }
      row.setConfirmOk(item.ok());
      row.setConfirmMessage(blankToNull(item.message()));
      row.setConfirmedAt(now);
      row.setLocalStatus(EdgeOtorisasiPending.STATUS_CONFIRMED);
      row.touchUpdatedAt();
      repository.save(row);
      // Tetap di DB sebentar agar UI Edge (loading) sempat baca confirm_ok / message;
      // CORE menyusul push /pending/remove.
      n++;
    }
    return n;
  }

  private static String nullToEmpty(String v) {
    return v == null ? "" : v.trim();
  }

  private static String blankToNull(String v) {
    if (v == null || v.isBlank()) {
      return null;
    }
    return v.trim();
  }
}
