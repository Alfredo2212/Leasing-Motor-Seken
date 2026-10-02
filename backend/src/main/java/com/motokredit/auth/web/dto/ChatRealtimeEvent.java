package com.motokredit.auth.web.dto;

/**
 * SSE payload for the common dashboard chat room.
 * type = NEW | DELETED
 */
public record ChatRealtimeEvent(
    String type,
    ChatMessageResponse message,
    Long messageId
) {
  public static ChatRealtimeEvent created(ChatMessageResponse message) {
    return new ChatRealtimeEvent("NEW", message, message.id());
  }

  public static ChatRealtimeEvent deleted(long messageId) {
    return new ChatRealtimeEvent("DELETED", null, messageId);
  }
}
