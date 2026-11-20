package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeCollectorFeedback;
import com.xentrix.edge.repo.EdgeCollectorFeedbackRepository;
import com.xentrix.edge.web.dto.EdgeCollectorFeedbackAckRequest;
import com.xentrix.edge.web.dto.EdgeCollectorFeedbackExportItem;
import com.xentrix.edge.web.dto.EdgeCollectorFeedbackExportResponse;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeCollectorFeedbackExportService {

  private final EdgeCollectorFeedbackRepository repository;

  public EdgeCollectorFeedbackExportService(EdgeCollectorFeedbackRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public EdgeCollectorFeedbackExportResponse export() {
    List<EdgeCollectorFeedbackExportItem> items = new ArrayList<>();
    for (EdgeCollectorFeedback row : repository.findBySyncedFalseOrderBySubmittedAtAsc()) {
      String foto =
          row.getFoto() == null || row.getFoto().length == 0
              ? null
              : Base64.getEncoder().encodeToString(row.getFoto());
      items.add(
          new EdgeCollectorFeedbackExportItem(
              row.getId(),
              row.getCif(),
              row.getJenis(),
              row.getKeterangan(),
              row.getSubmittedAt(),
              row.getSubmitterUserId(),
              row.getSubmitterName(),
              foto));
    }
    return new EdgeCollectorFeedbackExportResponse(items);
  }

  @Transactional
  public int acknowledge(EdgeCollectorFeedbackAckRequest request) {
    List<Long> ids = request == null || request.importedIds() == null ? List.of() : request.importedIds();
    Set<Long> imported = new HashSet<>();
    for (Long id : ids) {
      if (id == null) {
        continue;
      }
      EdgeCollectorFeedback row = repository.findById(id).orElse(null);
      if (row == null) {
        continue;
      }
      row.setSynced(true);
      repository.save(row);
      imported.add(id);
    }
    retainLatestPerCif();
    return imported.size();
  }

  /**
   * Setelah pull: hapus yang sudah di-pull kecuali latest per CIF. Baris belum synced tetap
   * menunggu tarikan berikutnya.
   */
  void retainLatestPerCif() {
    List<EdgeCollectorFeedback> all = repository.findAll();
    Map<String, EdgeCollectorFeedback> latest = new HashMap<>();
    for (EdgeCollectorFeedback row : all) {
      EdgeCollectorFeedback current = latest.get(row.getCif());
      if (current == null
          || row.getSubmittedAt().isAfter(current.getSubmittedAt())
          || (row.getSubmittedAt().equals(current.getSubmittedAt())
              && row.getId() > current.getId())) {
        latest.put(row.getCif(), row);
      }
    }
    for (EdgeCollectorFeedback row : all) {
      EdgeCollectorFeedback keep = latest.get(row.getCif());
      if (keep != null && keep.getId().equals(row.getId())) {
        continue;
      }
      if (!row.isSynced()) {
        continue;
      }
      repository.delete(row);
    }
  }
}
