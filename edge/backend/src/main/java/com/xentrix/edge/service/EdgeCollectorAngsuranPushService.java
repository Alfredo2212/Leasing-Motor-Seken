package com.xentrix.edge.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.domain.EdgeCollectorAngsuran;
import com.xentrix.edge.repo.EdgeCollectorAngsuranRepository;
import com.xentrix.edge.web.dto.EdgeCollectorAngsuranItem;
import com.xentrix.edge.web.dto.EdgeCollectorAngsuranPushRequest;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeCollectorAngsuranPushService {

  private final EdgeCollectorAngsuranRepository repository;
  private final ObjectMapper objectMapper;

  public EdgeCollectorAngsuranPushService(
      EdgeCollectorAngsuranRepository repository, ObjectMapper objectMapper) {
    this.repository = repository;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public int upsertAll(EdgeCollectorAngsuranPushRequest request) {
    List<EdgeCollectorAngsuranItem> items =
        request == null || request.items() == null ? List.of() : request.items();
    Set<String> keep = new HashSet<>();
    Instant now = Instant.now();
    int count = 0;
    for (EdgeCollectorAngsuranItem item : items) {
      if (item == null || item.cif() == null || item.cif().isBlank()) {
        continue;
      }
      String cif = item.cif().trim();
      EdgeCollectorAngsuran row = repository.findById(cif).orElseGet(EdgeCollectorAngsuran::new);
      row.setCif(cif);
      row.setNama(item.nama() == null ? cif : item.nama());
      row.setNoHp(item.noHp());
      row.setAlamat(item.alamat());
      row.setAsOf(item.asOf());
      try {
        row.setPayload(objectMapper.writeValueAsString(item.sections() == null ? List.of() : item.sections()));
      } catch (JsonProcessingException ex) {
        row.setPayload("[]");
      }
      row.setPushedAt(now);
      repository.save(row);
      keep.add(cif);
      count++;
    }
    for (EdgeCollectorAngsuran existing : repository.findAll()) {
      if (!keep.contains(existing.getCif())) {
        repository.delete(existing);
      }
    }
    return count;
  }
}
