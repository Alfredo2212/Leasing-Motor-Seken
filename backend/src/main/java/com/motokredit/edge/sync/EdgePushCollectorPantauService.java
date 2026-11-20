package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.collector.domain.CollectorSettings;
import com.motokredit.collector.service.CollectorNorekRow;
import com.motokredit.collector.service.CollectorPoolFilter;
import com.motokredit.collector.service.CollectorPoolQuery;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgePushCollectorClient.PantauItem;
import com.motokredit.edge.sync.EdgePushCollectorClient.PantauPushRequest;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgePushCollectorPantauService {

  public static final String MODE_SETORAN = "SETORAN";
  public static final String MODE_NPL = "NPL";

  private static final Logger log = LoggerFactory.getLogger(EdgePushCollectorPantauService.class);

  private final CollectorPoolQuery poolQuery;
  private final EdgePushUserClient healthClient;
  private final EdgePushCollectorClient client;
  private final ObjectMapper objectMapper;

  public EdgePushCollectorPantauService(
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
    CollectorSettings collector = poolQuery.requireSettings();
    List<CollectorNorekRow> rows = poolQuery.loadActiveNorek();
    List<PantauItem> items = new ArrayList<>();
    if (collector.isSetoranOn()) {
      for (CollectorNorekRow row : rows) {
        if (CollectorPoolFilter.matchesSetoran(row, collector)) {
          items.add(
              new PantauItem(
                  MODE_SETORAN,
                  row.cif(),
                  row.nama(),
                  row.norek(),
                  row.hariTunggak(),
                  nz(row.saldoTitipan()).toPlainString()));
        }
      }
    }
    if (collector.isNplOn()) {
      for (CollectorNorekRow row : rows) {
        if (CollectorPoolFilter.matchesNpl(row, collector)) {
          items.add(
              new PantauItem(
                  MODE_NPL,
                  row.cif(),
                  row.nama(),
                  row.norek(),
                  row.hariTunggak(),
                  nz(row.saldoTitipan()).toPlainString()));
        }
      }
    }
    String json =
        objectMapper.writeValueAsString(
            new PantauPushRequest(collector.isSetoranOn(), collector.isNplOn(), items));
    EdgeHttpResult result = client.pushPantau(settings.getBaseUrl(), settings.getApiKey(), json);
    if (!result.ok()) {
      throw new IllegalStateException(
          "Push Pantau Collector gagal — " + EdgePushUserClient.describeFailure(result));
    }
    log.info("Push Pantau Collector selesai: {} baris", items.size());
    return "Push Pantau Collector OK (" + items.size() + " baris).";
  }

  private static BigDecimal nz(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }
}
