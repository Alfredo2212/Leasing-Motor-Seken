package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeKehadiranPoint;
import com.xentrix.edge.repo.EdgeKehadiranPointRepository;
import com.xentrix.edge.web.dto.EdgeKehadiranPushItem;
import com.xentrix.edge.web.dto.EdgeKehadiranPushRequest;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeKehadiranPushService {

  private final EdgeKehadiranPointRepository repository;

  public EdgeKehadiranPushService(EdgeKehadiranPointRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public int upsertAll(EdgeKehadiranPushRequest request) {
    List<EdgeKehadiranPushItem> points =
        request == null || request.points() == null ? List.of() : request.points();
    Set<String> keep = new HashSet<>();
    int count = 0;
    Instant now = Instant.now();
    for (EdgeKehadiranPushItem item : points) {
      if (item == null
          || item.kodeCabang() == null
          || item.kodeCabang().isBlank()
          || item.jamMasuk() == null
          || item.jamPulang() == null
          || item.lat() == null
          || item.lng() == null
          || item.radiusM() == null) {
        continue;
      }
      String kode = item.kodeCabang().trim();
      EdgeKehadiranPoint row = repository.findById(kode).orElseGet(EdgeKehadiranPoint::new);
      row.setKodeCabang(kode);
      row.setJamMasuk(item.jamMasuk());
      row.setJamPulang(item.jamPulang());
      row.setLat(item.lat());
      row.setLng(item.lng());
      row.setRadiusM(item.radiusM());
      row.setCoreUpdatedAt(item.updatedAt());
      row.setPushedAt(now);
      repository.save(row);
      keep.add(kode);
      count++;
    }
    for (EdgeKehadiranPoint existing : repository.findAll()) {
      if (!keep.contains(existing.getKodeCabang())) {
        repository.delete(existing);
      }
    }
    return count;
  }
}
