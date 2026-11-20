package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeOtorisasiPending;
import com.xentrix.edge.repo.EdgeOtorisasiPendingRepository;
import com.xentrix.edge.web.dto.EdgeOtorisasiDecisionAckRequest;
import com.xentrix.edge.web.dto.EdgeOtorisasiDecisionExportItem;
import com.xentrix.edge.web.dto.EdgeOtorisasiDecisionExportResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeOtorisasiDecisionExportService {

  private final EdgeOtorisasiPendingRepository repository;

  public EdgeOtorisasiDecisionExportService(EdgeOtorisasiPendingRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public EdgeOtorisasiDecisionExportResponse export() {
    List<EdgeOtorisasiDecisionExportItem> items = new ArrayList<>();
    for (EdgeOtorisasiPending row :
        repository.findByLocalStatusOrderByDecidedAtAsc(EdgeOtorisasiPending.STATUS_DECIDED)) {
      if (row.getDecidedAksi() == null || row.getDecidedAksi().isBlank()) {
        continue;
      }
      items.add(
          new EdgeOtorisasiDecisionExportItem(
              row.getCoreRequestId(),
              row.getAssigneeUserId(),
              row.getDecidedAksi(),
              row.getDecidedKeterangan(),
              row.getDecidedAt()));
    }
    return new EdgeOtorisasiDecisionExportResponse(items);
  }

  /**
   * Ack setelah Core menarik putusan — baris tetap DECIDED sampai push confirm (loading UI).
   * No-op untuk idempotensi; Core memakai confirm untuk membersihkan.
   */
  @Transactional
  public int acknowledge(EdgeOtorisasiDecisionAckRequest request) {
    List<Long> ids =
        request == null || request.coreRequestIds() == null ? List.of() : request.coreRequestIds();
    int n = 0;
    for (Long id : ids) {
      if (id == null) {
        continue;
      }
      if (repository.findById(id).isPresent()) {
        n++;
      }
    }
    return n;
  }
}
