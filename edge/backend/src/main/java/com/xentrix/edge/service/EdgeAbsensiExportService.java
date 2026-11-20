package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeAbsensi;
import com.xentrix.edge.repo.EdgeAbsensiRepository;
import com.xentrix.edge.web.dto.EdgeAbsensiAckRequest;
import com.xentrix.edge.web.dto.EdgeAbsensiExportItem;
import com.xentrix.edge.web.dto.EdgeAbsensiExportResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeAbsensiExportService {

  private final EdgeAbsensiRepository repository;

  public EdgeAbsensiExportService(EdgeAbsensiRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public EdgeAbsensiExportResponse exportPending() {
    List<EdgeAbsensi> rows =
        repository.findBySyncStatusInOrderByUpdatedAtAsc(
            List.of(EdgeAbsensi.SYNC_SUBMITTED, EdgeAbsensi.SYNC_IMPORT_FAILED));
    List<EdgeAbsensiExportItem> items =
        rows.stream()
            .map(
                r ->
                    new EdgeAbsensiExportItem(
                        r.getId(),
                        r.getCoreUserId(),
                        r.getTanggal(),
                        r.getMasukAt(),
                        r.getPulangAt(),
                        r.getKodeCabangMasuk(),
                        r.getKodeCabangPulang(),
                        r.getSyncStatus(),
                        r.getUpdatedAt()))
            .toList();
    return new EdgeAbsensiExportResponse(items);
  }

  @Transactional
  public int acknowledge(EdgeAbsensiAckRequest request) {
    int n = 0;
    if (request != null && request.importedIds() != null) {
      for (Long id : request.importedIds()) {
        if (id == null) continue;
        EdgeAbsensi row = repository.findById(id).orElse(null);
        if (row == null) continue;
        row.setSyncStatus(EdgeAbsensi.SYNC_IMPORTED);
        repository.save(row);
        n++;
      }
    }
    if (request != null && request.failedIds() != null) {
      for (Long id : request.failedIds()) {
        if (id == null) continue;
        EdgeAbsensi row = repository.findById(id).orElse(null);
        if (row == null) continue;
        row.setSyncStatus(EdgeAbsensi.SYNC_IMPORT_FAILED);
        repository.save(row);
        n++;
      }
    }
    return n;
  }
}
