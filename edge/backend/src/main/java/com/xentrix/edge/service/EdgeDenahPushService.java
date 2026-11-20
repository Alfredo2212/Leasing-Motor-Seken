package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeDenahTitik;
import com.xentrix.edge.repo.EdgeDenahTitikRepository;
import com.xentrix.edge.web.dto.EdgeDenahPushItem;
import com.xentrix.edge.web.dto.EdgeDenahPushRequest;
import java.time.Instant;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeDenahPushService {

  private final EdgeDenahTitikRepository repository;

  public EdgeDenahPushService(EdgeDenahTitikRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public int upsertAll(EdgeDenahPushRequest request) {
    List<EdgeDenahPushItem> points =
        request == null || request.points() == null ? List.of() : request.points();
    Set<String> keep = new HashSet<>();
    int count = 0;
    Instant now = Instant.now();
    for (EdgeDenahPushItem item : points) {
      if (item == null
          || item.ref() == null
          || item.ref().isBlank()
          || item.debiturId() == null
          || item.cif() == null
          || item.cif().isBlank()
          || item.label() == null
          || item.label().isBlank()
          || item.lat() == null
          || item.lng() == null) {
        continue;
      }
      String ref = item.ref().trim();
      EdgeDenahTitik row = repository.findByRef(ref).orElseGet(EdgeDenahTitik::new);
      row.setRef(ref);
      row.setDebiturId(item.debiturId());
      row.setCif(item.cif().trim());
      row.setLabel(item.label().trim());
      row.setLat(item.lat());
      row.setLng(item.lng());
      row.setFoto(decodeFoto(item.fotoBase64()));
      row.setPushedAt(now);
      repository.save(row);
      keep.add(ref);
      count++;
    }
    for (EdgeDenahTitik existing : repository.findAll()) {
      if (!keep.contains(existing.getRef())) {
        repository.delete(existing);
      }
    }
    return count;
  }

  private static byte[] decodeFoto(String base64) {
    if (base64 == null || base64.isBlank()) {
      return null;
    }
    try {
      return Base64.getDecoder().decode(base64.trim());
    } catch (IllegalArgumentException ex) {
      return null;
    }
  }
}
