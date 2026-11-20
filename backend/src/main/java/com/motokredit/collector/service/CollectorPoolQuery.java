package com.motokredit.collector.service;

import com.motokredit.collector.domain.CollectorSettings;
import com.motokredit.collector.repo.CollectorPoolRepository;
import com.motokredit.collector.repo.CollectorSettingsRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.LoanContractStatus;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectorPoolQuery {

  private final CollectorPoolRepository poolRepository;
  private final CollectorSettingsRepository settingsRepository;

  public CollectorPoolQuery(
      CollectorPoolRepository poolRepository, CollectorSettingsRepository settingsRepository) {
    this.poolRepository = poolRepository;
    this.settingsRepository = settingsRepository;
  }

  public record PoolCif(
      long debiturId,
      String cif,
      String nama,
      List<String> norekAktif,
      List<CollectorNorekRow> norekPool) {}

  @Transactional(readOnly = true)
  public List<PoolCif> loadPool() {
    return loadPool(requireSettings());
  }

  @Transactional(readOnly = true)
  public CollectorSettings requireSettings() {
    return settingsRepository
        .findById(CollectorSettings.SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Pengaturan Collector belum tersedia."));
  }

  @Transactional(readOnly = true)
  public List<PoolCif> loadPool(CollectorSettings settings) {
    List<CollectorNorekRow> rows = poolRepository.findActiveNorek(LoanContractStatus.ACTIVE);
    Map<String, List<CollectorNorekRow>> byCif = new LinkedHashMap<>();
    for (CollectorNorekRow row : rows) {
      if (row.cif() == null || row.cif().isBlank()) {
        continue;
      }
      byCif.computeIfAbsent(row.cif().trim(), key -> new ArrayList<>()).add(row);
    }
    List<PoolCif> out = new ArrayList<>();
    for (List<CollectorNorekRow> group : byCif.values()) {
      List<CollectorNorekRow> matching =
          group.stream().filter(row -> CollectorPoolFilter.matchesPool(row, settings)).toList();
      if (matching.isEmpty()) {
        continue;
      }
      CollectorNorekRow first = group.get(0);
      List<String> aktif = group.stream().map(CollectorNorekRow::norek).toList();
      out.add(new PoolCif(first.debtorId(), first.cif().trim(), first.nama(), aktif, matching));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public List<CollectorNorekRow> loadActiveNorek() {
    return poolRepository.findActiveNorek(LoanContractStatus.ACTIVE);
  }
}
