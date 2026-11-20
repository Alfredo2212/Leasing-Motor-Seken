package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.collection.repo.CollectionJtoRepository;
import com.motokredit.collection.web.dto.JtoListItemResponse;
import com.motokredit.collector.service.CollectorNorekRow;
import com.motokredit.collector.service.CollectorPoolQuery;
import com.motokredit.collector.service.CollectorPoolQuery.PoolCif;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgePushCollectorClient.AngsuranItem;
import com.motokredit.edge.sync.EdgePushCollectorClient.AngsuranPushRequest;
import com.motokredit.edge.sync.EdgePushCollectorClient.AngsuranRow;
import com.motokredit.edge.sync.EdgePushCollectorClient.AngsuranSection;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContractStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgePushCollectorAngsuranService {

  private static final Logger log = LoggerFactory.getLogger(EdgePushCollectorAngsuranService.class);

  private final CollectorPoolQuery poolQuery;
  private final CollectionJtoRepository jtoRepository;
  private final DebiturRepository debiturRepository;
  private final SystemDateService systemDateService;
  private final EdgePushUserClient healthClient;
  private final EdgePushCollectorClient client;
  private final ObjectMapper objectMapper;

  public EdgePushCollectorAngsuranService(
      CollectorPoolQuery poolQuery,
      CollectionJtoRepository jtoRepository,
      DebiturRepository debiturRepository,
      SystemDateService systemDateService,
      EdgePushUserClient healthClient,
      EdgePushCollectorClient client,
      ObjectMapper objectMapper) {
    this.poolQuery = poolQuery;
    this.jtoRepository = jtoRepository;
    this.debiturRepository = debiturRepository;
    this.systemDateService = systemDateService;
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
    LocalDate asOf = systemDateService.current();
    List<JtoListItemResponse> jto =
        jtoRepository.findJtoList(
            LoanContractStatus.ACTIVE,
            InstallmentStatus.PAID,
            asOf,
            null,
            null,
            null,
            null,
            null,
            true,
            List.of(""));
    Map<String, List<JtoListItemResponse>> byNorek = new HashMap<>();
    for (JtoListItemResponse row : jto) {
      if (row.nomorRekeningKredit() == null || row.nomorRekeningKredit().isBlank()) {
        continue;
      }
      byNorek
          .computeIfAbsent(row.nomorRekeningKredit(), key -> new ArrayList<>())
          .add(row);
    }

    List<PoolCif> pool = poolQuery.loadPool();
    List<AngsuranItem> items = new ArrayList<>();
    for (PoolCif cif : pool) {
      Debitur debitur = debiturRepository.findById(cif.debiturId()).orElse(null);
      String noHp = debitur == null ? "" : nullToEmpty(debitur.getNomorHandphone());
      String alamat = alamatDomisili(debitur);
      List<AngsuranSection> sections = new ArrayList<>();
      for (CollectorNorekRow norek : cif.norekPool()) {
        List<JtoListItemResponse> rows = byNorek.getOrDefault(norek.norek(), List.of());
        List<AngsuranRow> mapped = new ArrayList<>();
        for (JtoListItemResponse row : rows) {
          mapped.add(toRow(row));
        }
        sections.add(new AngsuranSection(norek.norek(), mapped));
      }
      items.add(new AngsuranItem(cif.cif(), cif.nama(), noHp, alamat, asOf.toString(), sections));
    }

    String json = objectMapper.writeValueAsString(new AngsuranPushRequest(items));
    EdgeHttpResult result = client.pushAngsuran(settings.getBaseUrl(), settings.getApiKey(), json);
    if (!result.ok()) {
      throw new IllegalStateException(
          "Push angsuran Collector gagal — " + EdgePushUserClient.describeFailure(result));
    }
    log.info("Push angsuran Collector selesai: {} CIF", items.size());
    return "Push angsuran Collector OK (" + items.size() + " CIF).";
  }

  private static AngsuranRow toRow(JtoListItemResponse row) {
    BigDecimal pokok = nz(row.sisaPokok());
    BigDecimal bunga = nz(row.sisaBunga());
    BigDecimal denda = nz(row.denda());
    return new AngsuranRow(
        row.nomorRekeningKredit(),
        row.noAngsuran(),
        row.tglJatuhTempo() == null ? null : row.tglJatuhTempo().toString(),
        row.hariTunggak(),
        pokok.toPlainString(),
        bunga.toPlainString(),
        denda.toPlainString(),
        pokok.add(bunga).add(denda).toPlainString(),
        row.kolSaatIni(),
        row.kolCif(),
        row.status());
  }

  private static String alamatDomisili(Debitur debitur) {
    if (debitur == null) {
      return "";
    }
    String dom = blankToNull(debitur.getDomAlamatLengkap());
    if (dom != null) {
      return dom;
    }
    return nullToEmpty(debitur.getKtpAlamatLengkap());
  }

  private static BigDecimal nz(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }

  private static String blankToNull(String value) {
    if (value == null) {
      return null;
    }
    String text = value.trim();
    return text.isEmpty() ? null : text;
  }
}
