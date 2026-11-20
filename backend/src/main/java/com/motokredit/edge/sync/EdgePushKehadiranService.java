package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgePushKehadiranClient.EdgeKehadiranPushItem;
import com.motokredit.edge.sync.EdgePushKehadiranClient.EdgeKehadiranPushRequest;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.service.KehadiranPointService;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgePushKehadiranService {

  private static final Logger log = LoggerFactory.getLogger(EdgePushKehadiranService.class);

  private final KehadiranPointService kehadiranPointService;
  private final EdgePushUserClient healthClient;
  private final EdgePushKehadiranClient client;
  private final ObjectMapper objectMapper;

  public EdgePushKehadiranService(
      KehadiranPointService kehadiranPointService,
      EdgePushUserClient healthClient,
      EdgePushKehadiranClient client,
      ObjectMapper objectMapper) {
    this.kehadiranPointService = kehadiranPointService;
    this.healthClient = healthClient;
    this.client = client;
    this.objectMapper = objectMapper;
  }

  @Transactional(readOnly = true)
  public String pushAll(EdgeConnectionSettings settings) throws Exception {
    EdgeHttpResult health =
        healthClient.getCoreHealth(settings.getBaseUrl(), settings.getApiKey());
    if (!health.ok()) {
      throw new IllegalStateException(
          "Health Edge gagal — " + EdgePushUserClient.describeFailure(health));
    }

    List<KehadiranPoint> points = kehadiranPointService.listPushable();
    List<EdgeKehadiranPushItem> items = new ArrayList<>();
    for (KehadiranPoint p : points) {
      items.add(
          new EdgeKehadiranPushItem(
              p.getKodeCabang(),
              p.getJamMasuk(),
              p.getJamPulang(),
              p.getLat(),
              p.getLng(),
              p.getRadiusM(),
              p.getUpdatedAt()));
    }

    String json = objectMapper.writeValueAsString(new EdgeKehadiranPushRequest(items));
    EdgeHttpResult result = client.pushPoints(settings.getBaseUrl(), settings.getApiKey(), json);
    if (!result.ok()) {
      throw new IllegalStateException(
          "Push kehadiran gagal — " + EdgePushUserClient.describeFailure(result));
    }
    log.info("Push kehadiran Edge selesai: {} titik", items.size());
    return "Push kehadiran Edge OK (" + items.size() + " titik).";
  }
}
