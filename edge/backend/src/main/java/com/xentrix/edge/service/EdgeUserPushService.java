package com.xentrix.edge.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.domain.EdgeUser;
import com.xentrix.edge.repo.EdgeFaceEmbeddingRepository;
import com.xentrix.edge.repo.EdgeUserRepository;
import com.xentrix.edge.web.dto.EdgeUserPushItem;
import com.xentrix.edge.web.dto.EdgeUserPushRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeUserPushService {

  private final EdgeUserRepository repository;
  private final EdgeFaceEmbeddingRepository faceRepository;
  private final ObjectMapper objectMapper;
  private final EdgeSessionInvalidator sessionInvalidator;

  public EdgeUserPushService(
      EdgeUserRepository repository,
      EdgeFaceEmbeddingRepository faceRepository,
      ObjectMapper objectMapper,
      EdgeSessionInvalidator sessionInvalidator) {
    this.repository = repository;
    this.faceRepository = faceRepository;
    this.objectMapper = objectMapper;
    this.sessionInvalidator = sessionInvalidator;
  }

  @Transactional
  public int upsertAll(EdgeUserPushRequest request) {
    if (request == null || request.users() == null) {
      return 0;
    }
    int count = 0;
    List<Long> revoked = new ArrayList<>();
    for (EdgeUserPushItem item : request.users()) {
      if (item == null || item.coreUserId() == null || item.username() == null) {
        continue;
      }
      EdgeUser row = repository.findById(item.coreUserId()).orElseGet(EdgeUser::new);
      boolean wasAllowed = row.getCoreUserId() != null && row.isEdgeAccess() && row.isAccountActive();

      row.setCoreUserId(item.coreUserId());
      row.setUsername(item.username().trim());
      row.setPasswordHash(item.passwordHash() == null ? "" : item.passwordHash());
      row.setFullName(item.fullName() == null ? item.username().trim() : item.fullName().trim());
      row.setJabatan(item.jabatan());
      row.setRoleLabel(item.roleLabel());
      boolean edgeAccess = item.edgeAccess() == null || item.edgeAccess();
      boolean accountActive = item.accountActive() == null || item.accountActive();
      row.setEdgeAccess(edgeAccess);
      row.setAccountActive(accountActive);
      row.setEdgeMenuCodes(toJsonArray(item.edgeMenuCodes()));
      row.setHomeBranch(item.homeBranch());
      long resetToken = item.faceResetToken() == null ? 0L : item.faceResetToken();
      long previousToken = row.getFaceResetToken();
      row.setFaceResetToken(resetToken);
      row.setCoreUpdatedAt(item.updatedAt());
      row.setPushedAt(Instant.now());
      repository.save(row);
      if (resetToken > previousToken) {
        faceRepository.deleteById(item.coreUserId());
      }
      count++;

      boolean nowAllowed = edgeAccess && accountActive;
      if (wasAllowed && !nowAllowed) {
        revoked.add(item.coreUserId());
      }
    }
    for (Long coreUserId : revoked) {
      sessionInvalidator.invalidateUser(coreUserId);
    }
    return count;
  }

  private String toJsonArray(List<String> codes) {
    try {
      return objectMapper.writeValueAsString(codes == null ? List.of() : codes);
    } catch (JsonProcessingException ex) {
      return "[]";
    }
  }
}
