package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.collector.service.CollectorNorekRow;
import com.motokredit.collector.service.CollectorPoolQuery;
import com.motokredit.collector.service.CollectorPoolQuery.PoolCif;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgePushCollectorClient.PoolItem;
import com.motokredit.edge.sync.EdgePushCollectorClient.PoolNorekMeta;
import com.motokredit.edge.sync.EdgePushCollectorClient.PoolPushRequest;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgePushCollectorPoolService {

  private static final Logger log = LoggerFactory.getLogger(EdgePushCollectorPoolService.class);

  private final CollectorPoolQuery poolQuery;
  private final EdgePushUserClient healthClient;
  private final EdgePushCollectorClient client;
  private final ObjectMapper objectMapper;

  public EdgePushCollectorPoolService(
      CollectorPoolQuery poolQuery,
      EdgePushUserClient healthClient,
      EdgePushCollectorClient client,
      ObjectMapper objectMapper) {
    this.poolQuery = poolQuery;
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
    List<PoolCif> pool = poolQuery.loadPool();
    List<PoolItem> items = new ArrayList<>();
    for (PoolCif cif : pool) {
      List<PoolNorekMeta> meta = new ArrayList<>();
      for (CollectorNorekRow row : cif.norekPool()) {
        meta.add(new PoolNorekMeta(row.norek(), row.hariTunggak(), row.kol()));
      }
      items.add(new PoolItem(cif.debiturId(), cif.cif(), cif.nama(), cif.norekAktif(), meta));
    }
    String json = objectMapper.writeValueAsString(new PoolPushRequest(items));
    EdgeHttpResult result = client.pushPool(settings.getBaseUrl(), settings.getApiKey(), json);
    if (!result.ok()) {
      throw new IllegalStateException(
          "Push pool Collector gagal — " + EdgePushUserClient.describeFailure(result));
    }
    log.info("Push pool Collector selesai: {} CIF", items.size());
    return "Push pool Collector OK (" + items.size() + " CIF).";
  }
}
