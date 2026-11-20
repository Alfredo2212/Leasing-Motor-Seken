package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.denah.service.DenahLokasiService;
import com.motokredit.denah.web.dto.DenahDtos.PushPoint;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgePushDenahClient.EdgeDenahPushItem;
import com.motokredit.edge.sync.EdgePushDenahClient.EdgeDenahPushRequest;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgePushDenahService {

  private static final Logger log = LoggerFactory.getLogger(EdgePushDenahService.class);

  private final DenahLokasiService denahLokasiService;
  private final EdgePushUserClient healthClient;
  private final EdgePushDenahClient client;
  private final ObjectMapper objectMapper;

  public EdgePushDenahService(
      DenahLokasiService denahLokasiService,
      EdgePushUserClient healthClient,
      EdgePushDenahClient client,
      ObjectMapper objectMapper) {
    this.denahLokasiService = denahLokasiService;
    this.healthClient = healthClient;
    this.client = client;
    this.objectMapper = objectMapper;
  }

  @Transactional(readOnly = true)
  public String pushAll(EdgeConnectionSettings settings) throws Exception {
    EdgeHttpResult health = healthClient.getCoreHealth(settings.getBaseUrl(), settings.getApiKey());
    if (!health.ok()) {
      throw new IllegalStateException("Health Edge gagal — " + EdgePushUserClient.describeFailure(health));
    }
    List<PushPoint> points = denahLokasiService.collectPush();
    List<EdgeDenahPushItem> items = new ArrayList<>();
    for (PushPoint point : points) {
      items.add(
          new EdgeDenahPushItem(
              point.ref(),
              point.debiturId(),
              point.cif(),
              point.label(),
              point.lat(),
              point.lng(),
              point.fotoBase64()));
    }
    String json = objectMapper.writeValueAsString(new EdgeDenahPushRequest(items));
    EdgeHttpResult result = client.pushPoints(settings.getBaseUrl(), settings.getApiKey(), json);
    if (!result.ok()) {
      throw new IllegalStateException("Push denah gagal — " + EdgePushUserClient.describeFailure(result));
    }
    log.info("Push denah Edge selesai: {} titik", items.size());
    return "Push denah Edge OK (" + items.size() + " titik).";
  }
}
