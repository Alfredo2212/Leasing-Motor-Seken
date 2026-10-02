package com.motokredit.auth.service;

import com.motokredit.auth.domain.DashboardChatMessage;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.DashboardChatMessageRepository;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.web.dto.ChatMessageResponse;
import com.motokredit.auth.web.dto.ChatMessagesResponse;
import com.motokredit.auth.web.dto.ChatRealtimeEvent;
import com.motokredit.common.web.ApiException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardChatService {

  public static final int HISTORY_DAYS = 30;
  private static final int MAX_BODY_LENGTH = 2000;

  private final DashboardChatMessageRepository messageRepository;
  private final UserAccountRepository userAccountRepository;
  private final DashboardChatRealtimeHub realtimeHub;

  public DashboardChatService(
      DashboardChatMessageRepository messageRepository,
      UserAccountRepository userAccountRepository,
      DashboardChatRealtimeHub realtimeHub) {
    this.messageRepository = messageRepository;
    this.userAccountRepository = userAccountRepository;
    this.realtimeHub = realtimeHub;
  }

  @Transactional(readOnly = true)
  public ChatMessagesResponse listHistory(Instant since) {
    Instant effectiveSince = resolveSince(since);
    List<DashboardChatMessage> rows = messageRepository.findVisibleSince(effectiveSince);
    Map<Long, UserAccount> usersById = loadUsers(rows);
    List<ChatMessageResponse> messages =
        rows.stream().map(m -> toResponse(m, usersById.get(m.getUserId()))).toList();
    return new ChatMessagesResponse(messages);
  }

  @Transactional
  public ChatMessageResponse send(Long userId, String rawBody) {
    String body = normalizeBody(rawBody);
    if (body.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Pesan tidak boleh kosong");
    }
    if (body.length() > MAX_BODY_LENGTH) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Pesan maksimal 2000 karakter");
    }
    DashboardChatMessage saved = messageRepository.save(new DashboardChatMessage(userId, body));
    UserAccount user = userAccountRepository.findById(userId).orElse(null);
    ChatMessageResponse response = toResponse(saved, user);
    realtimeHub.broadcast(ChatRealtimeEvent.created(response));
    return response;
  }

  @Transactional
  public void deleteOwn(Long userId, long messageId) {
    DashboardChatMessage message =
        messageRepository
            .findById(messageId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Pesan tidak ditemukan"));
    if (!message.getUserId().equals(userId)) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Anda hanya dapat menghapus pesan sendiri");
    }
    if (message.isDeleted()) {
      return;
    }
    message.softDelete();
    messageRepository.save(message);
    realtimeHub.broadcast(ChatRealtimeEvent.deleted(messageId));
  }

  private Instant resolveSince(Instant since) {
    Instant floor = Instant.now().minus(HISTORY_DAYS, ChronoUnit.DAYS);
    if (since == null) {
      return floor;
    }
    // Never widen the UI window beyond 30 days.
    return since.isBefore(floor) ? floor : since;
  }

  private Map<Long, UserAccount> loadUsers(List<DashboardChatMessage> rows) {
    Set<Long> ids =
        rows.stream().map(DashboardChatMessage::getUserId).collect(Collectors.toSet());
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<Long, UserAccount> map = new HashMap<>();
    for (UserAccount user : userAccountRepository.findAllById(ids)) {
      map.put(user.getId(), user);
    }
    return map;
  }

  private static ChatMessageResponse toResponse(DashboardChatMessage message, UserAccount user) {
    String username = user != null ? user.getUsername() : "unknown";
    String displayName;
    if (user == null) {
      displayName = "Pengguna";
    } else if (user.getFullName() != null && !user.getFullName().isBlank()) {
      displayName = user.getFullName().trim();
    } else {
      displayName = username;
    }
    return new ChatMessageResponse(
        message.getId(),
        message.getUserId(),
        username,
        displayName,
        message.getBody(),
        message.getCreatedAt());
  }

  private static String normalizeBody(String body) {
    return body == null ? "" : body.trim();
  }
}
