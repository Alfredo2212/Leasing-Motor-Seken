package com.motokredit.auth.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.service.DashboardChatRealtimeHub;
import com.motokredit.auth.service.DashboardChatService;
import com.motokredit.auth.web.dto.ChatMessageMutationResponse;
import com.motokredit.auth.web.dto.ChatMessageResponse;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.auth.web.dto.SendChatMessageRequest;
import com.motokredit.common.web.ApiException;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/me/chat")
public class MeChatController {

  private final DashboardChatService chatService;
  private final DashboardChatRealtimeHub realtimeHub;

  public MeChatController(DashboardChatService chatService, DashboardChatRealtimeHub realtimeHub) {
    this.chatService = chatService;
    this.realtimeHub = realtimeHub;
  }

  @GetMapping("/messages")
  public ResponseEntity<?> listMessages(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant since) {
    if (requireUserId(principal) == null) {
      return unauthorized();
    }
    return ResponseEntity.ok(chatService.listHistory(since));
  }

  @PostMapping("/messages")
  public ResponseEntity<?> sendMessage(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody SendChatMessageRequest request) {
    Long userId = requireUserId(principal);
    if (userId == null) {
      return unauthorized();
    }
    ChatMessageResponse data = chatService.send(userId, request.body());
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new ChatMessageMutationResponse("Pesan terkirim", data));
  }

  @DeleteMapping("/messages/{id}")
  public ResponseEntity<?> deleteMessage(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable("id") long id) {
    Long userId = requireUserId(principal);
    if (userId == null) {
      return unauthorized();
    }
    chatService.deleteOwn(userId, id);
    return ResponseEntity.ok(new MessageResponse("Pesan dihapus"));
  }

  @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(@AuthenticationPrincipal AppUserDetails principal) {
    if (requireUserId(principal) == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir");
    }
    return realtimeHub.subscribe();
  }

  private static Long requireUserId(AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      return null;
    }
    return principal.getUser().getId();
  }

  private static ResponseEntity<MessageResponse> unauthorized() {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(new MessageResponse("Belum login atau sesi berakhir"));
  }
}
