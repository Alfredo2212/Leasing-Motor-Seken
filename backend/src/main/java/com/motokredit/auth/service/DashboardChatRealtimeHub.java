package com.motokredit.auth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.auth.web.dto.ChatRealtimeEvent;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * In-memory SSE fan-out for the common dashboard chat room.
 */
@Component
public class DashboardChatRealtimeHub {

  private static final Logger log = LoggerFactory.getLogger(DashboardChatRealtimeHub.class);

  /** No timeout — clients disconnect when leaving the Dashboard. */
  private static final long EMITTER_TIMEOUT_MS = 0L;

  private final ObjectMapper objectMapper;
  private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

  public DashboardChatRealtimeHub(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  public SseEmitter subscribe() {
    SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
    emitters.add(emitter);
    emitter.onCompletion(() -> emitters.remove(emitter));
    emitter.onTimeout(() -> emitters.remove(emitter));
    emitter.onError(ex -> emitters.remove(emitter));
    try {
      emitter.send(SseEmitter.event().name("ready").data("ok"));
    } catch (IOException ex) {
      emitters.remove(emitter);
      emitter.completeWithError(ex);
    }
    return emitter;
  }

  public void broadcast(ChatRealtimeEvent event) {
    if (emitters.isEmpty()) {
      return;
    }
    String json;
    try {
      json = objectMapper.writeValueAsString(event);
    } catch (IOException ex) {
      log.warn("Gagal serialisasi event chat: {}", ex.getMessage());
      return;
    }
    for (SseEmitter emitter : emitters) {
      try {
        // Send pre-serialized JSON as plain data (avoid double-encoding as a JSON string).
        emitter.send(SseEmitter.event().name("chat").data(json));
      } catch (Exception ex) {
        emitters.remove(emitter);
        try {
          emitter.complete();
        } catch (Exception ignored) {
          // already closed
        }
      }
    }
  }

  /** Keep-alive comments so proxies do not idle-close the stream. */
  @Scheduled(fixedRate = 15000)
  public void heartbeat() {
    for (SseEmitter emitter : emitters) {
      try {
        emitter.send(SseEmitter.event().comment("ping"));
      } catch (Exception ex) {
        emitters.remove(emitter);
        try {
          emitter.complete();
        } catch (Exception ignored) {
          // already closed
        }
      }
    }
  }
}
