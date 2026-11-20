package com.xentrix.edge.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.domain.EdgeCollectorPool;
import com.xentrix.edge.repo.EdgeCollectorPoolRepository;
import com.xentrix.edge.web.dto.EdgeCollectorPoolPushItem;
import com.xentrix.edge.web.dto.EdgeCollectorPoolPushRequest;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeCollectorPoolPushService {

  private final EdgeCollectorPoolRepository repository;
  private final ObjectMapper objectMapper;

  public EdgeCollectorPoolPushService(
      EdgeCollectorPoolRepository repository, ObjectMapper objectMapper) {
    this.repository = repository;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public int upsertAll(EdgeCollectorPoolPushRequest request) {
    List<EdgeCollectorPoolPushItem> items =
        request == null || request.items() == null ? List.of() : request.items();
    Set<String> keep = new HashSet<>();
    Instant now = Instant.now();
    int count = 0;
    for (EdgeCollectorPoolPushItem item : items) {
      if (item == null || item.cif() == null || item.cif().isBlank() || item.debiturId() == null) {
        continue;
      }
      String cif = item.cif().trim();
      EdgeCollectorPool row = repository.findById(cif).orElseGet(EdgeCollectorPool::new);
      row.setCif(cif);
      row.setDebiturId(item.debiturId());
      row.setNama(item.nama() == null ? cif : item.nama().trim());
      List<String> aktif = item.norekAktif() == null ? List.of() : item.norekAktif();
      row.setNorekAktif(String.join(" ", aktif));
      try {
        row.setNorekPoolJson(objectMapper.writeValueAsString(item.norekPool() == null ? List.of() : item.norekPool()));
      } catch (JsonProcessingException ex) {
        row.setNorekPoolJson("[]");
      }
      row.setPushedAt(now);
      repository.save(row);
      keep.add(cif);
      count++;
    }
    for (EdgeCollectorPool existing : repository.findAll()) {
      if (!keep.contains(existing.getCif())) {
        repository.delete(existing);
      }
    }
    return count;
  }
}
